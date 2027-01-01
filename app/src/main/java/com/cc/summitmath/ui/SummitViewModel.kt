package com.cc.summitmath.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cc.summitmath.content.Catalog
import com.cc.summitmath.content.ContentRepository
import com.cc.summitmath.content.Course
import com.cc.summitmath.content.Lesson
import com.cc.summitmath.content.PracticeItem
import com.cc.summitmath.content.WeeklyTest
import com.cc.summitmath.content.WeeklyTestStore
import com.cc.summitmath.content.toPracticeItems
import com.cc.summitmath.progress.CourseProgress
import com.cc.summitmath.progress.ProgressStore
import com.cc.summitmath.ui.components.difficultyRank
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SummitViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ContentRepository(application)
    private val weeklyTestStore = WeeklyTestStore(application)
    private val progressStore = ProgressStore(application)
    val weeklyTest = MutableStateFlow(weeklyTestStore.cached())

    val catalog = MutableStateFlow<Catalog?>(null)
    val course = MutableStateFlow<Course?>(null)
    val error = MutableStateFlow<String?>(null)
    val loading = MutableStateFlow(true)

    val progress: StateFlow<CourseProgress> = progressStore
        .courseProgress("math")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourseProgress())

    val progressLoaded = MutableStateFlow(false)

    init {
        refresh()
        viewModelScope.launch { refreshWeeklyTest() }
        viewModelScope.launch {
            progressStore.courseProgress("math").collect {
                progressLoaded.value = true
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            try {
                repository.clearCache()
                val loadedCatalog = repository.loadCatalog()
                catalog.value = loadedCatalog
                val loadedCourse = repository.loadCourse(loadedCatalog.defaultCourseId)
                course.value = loadedCourse
                progressStore.seedUnitAnswers(
                    loadedCourse.id,
                    loadedCourse.lessons.associate { it.id to it.unitId },
                )
            } catch (ex: Exception) {
                error.value = ex.message ?: "Could not load course content."
            } finally {
                loading.value = false
            }
        }
    }

    suspend fun lesson(lessonId: String): Lesson {
        val courseId = course.value?.id ?: "math"
        return repository.loadLesson(courseId, lessonId)
    }

    suspend fun allLessons(): List<Lesson> {
        val courseId = course.value?.id ?: "math"
        return repository.loadAllLessons(courseId)
    }

    suspend fun practiceItems(): List<PracticeItem> {
        val courseId = course.value?.id ?: "math"
        return repository.loadPracticeItems(courseId)
    }

    suspend fun refreshWeeklyTest(): WeeklyTest? {
        val loaded = weeklyTestStore.load()
        weeklyTest.value = loaded
        return loaded
    }

    suspend fun timedTestItems(): List<PracticeItem> {
        val weekly = refreshWeeklyTest()
        if (weekly != null) {
            val lessons = repository.loadAllLessons(courseId()).associateBy { it.id }
            return weekly.toPracticeItems(courseId()).map { item ->
                val lesson = lessons[item.lessonId]
                val unitId = item.unitId.ifBlank { lesson?.unitId.orEmpty() }
                val grades = if (item.exercise.grades.isNotEmpty()) {
                    item.exercise.grades
                } else {
                    val match = lesson?.exercises?.firstOrNull {
                        item.exercise.id == it.id || item.exercise.id == "${item.lessonId}-${it.id}"
                    }
                    match?.grades?.takeIf { it.isNotEmpty() } ?: lesson?.grades.orEmpty()
                }
                item.copy(unitId = unitId, exercise = item.exercise.copy(grades = grades))
            }
        }
        val questionCount = course.value?.testInfo?.questions ?: 34
        return practiceItems().shuffled().take(questionCount)
    }

    fun markVisit(lessonId: String) {
        viewModelScope.launch { progressStore.markVisit(courseId(), lessonId) }
    }

    fun markTheoryRead(lessonId: String) {
        viewModelScope.launch { progressStore.markTheoryRead(courseId(), lessonId) }
    }

    fun markExamplesViewed(lessonId: String) {
        viewModelScope.launch { progressStore.markExamplesViewed(courseId(), lessonId) }
    }

    fun recordAnswer(lessonId: String, exerciseId: String, correct: Boolean, unitId: String? = null) {
        val resolvedUnitId = unitId?.takeIf { it.isNotBlank() }
            ?: course.value?.lessons?.firstOrNull { it.id == lessonId }?.unitId
        viewModelScope.launch { progressStore.recordAnswer(courseId(), lessonId, exerciseId, correct, resolvedUnitId) }
    }

    fun recordPractice(lessonId: String, score: Int, total: Int) {
        viewModelScope.launch { progressStore.recordPractice(courseId(), lessonId, score, total) }
    }

    fun recordSet(setId: String, score: Int, total: Int) {
        viewModelScope.launch { progressStore.recordSet(courseId(), setId, score, total) }
    }

    suspend fun warmupItems(): List<PracticeItem> {
        val all = practiceItems()
        val missed = progress.value.missed
        val fromMisses = missed.mapNotNull { miss ->
            all.firstOrNull { it.lessonId == miss.lessonId && it.exercise.id == miss.exerciseId }
        }.distinctBy { it.lessonId to it.exercise.id }
        if (fromMisses.isNotEmpty()) {
            return fromMisses.sortedBy { difficultyRank(it.exercise.difficulty) }.take(5)
        }
        val lessonId = progress.value.lastLessonId ?: course.value?.lessons?.firstOrNull()?.id
        val fromLesson = all.filter { lessonId == null || it.lessonId == lessonId }
        return fromLesson.shuffled().take(5).sortedBy { difficultyRank(it.exercise.difficulty) }
            .ifEmpty { all.shuffled().take(5).sortedBy { difficultyRank(it.exercise.difficulty) } }
    }

    fun recordTest(score: Int, total: Int, seconds: Int) {
        viewModelScope.launch { progressStore.recordTest(courseId(), score, total, seconds) }
    }

    fun setParentPin(pin: String) {
        viewModelScope.launch { progressStore.setParentPin(courseId(), pin) }
    }

    fun saveProfile(name: String, avatarId: String) {
        viewModelScope.launch { progressStore.saveProfile(courseId(), name, avatarId) }
    }

    fun skipProfile() {
        viewModelScope.launch { progressStore.skipProfile(courseId()) }
    }

    private fun courseId(): String = course.value?.id ?: "math"
}
