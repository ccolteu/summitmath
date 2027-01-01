package com.cc.summitmath.progress

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale

private val Context.progressDataStore by preferencesDataStore("summit_progress")

@Serializable
data class LessonProgress(
    val theoryRead: Boolean = false,
    val examplesViewed: Boolean = false,
    val practiceBest: Int = 0,
    val practiceLast: Int = 0,
    val practiceTotal: Int = 0,
    val practiceAttempts: Int = 0,
    val lastVisited: Long = 0L,
    val masteredIds: List<String> = emptyList(),
)

@Serializable
data class TestAttempt(
    val date: Long,
    val score: Int,
    val total: Int,
    val seconds: Int,
)

@Serializable
data class MissedQuestion(
    val lessonId: String,
    val exerciseId: String,
)

@Serializable
data class SetScore(
    val score: Int,
    val total: Int,
)

@Serializable
data class DayScore(
    val answered: Int = 0,
    val correct: Int = 0,
)

@Serializable
data class CourseProgress(
    val lessons: Map<String, LessonProgress> = emptyMap(),
    val tests: List<TestAttempt> = emptyList(),
    val lastLessonId: String? = null,
    val dailyDate: String? = null,
    val dailyCount: Int = 0,
    val dailyCorrect: Int = 0,
    val streakDays: Int = 0,
    val lastActiveDate: String? = null,
    val missed: List<MissedQuestion> = emptyList(),
    val practiceDays: List<String> = emptyList(),
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0,
    val freezeWeek: String? = null,
    val parentPin: String? = null,
    val recoveredByLesson: Map<String, Int> = emptyMap(),
    val studentName: String = "",
    val avatarId: String = "star",
    val profileComplete: Boolean = false,
    val lastSets: Map<String, SetScore> = emptyMap(),
    val dailyHistory: Map<String, DayScore> = emptyMap(),
    val unitAnswers: Map<String, List<Boolean>> = emptyMap(),
)

const val DAILY_GOAL = 8
const val UNIT_ANSWER_WINDOW = 20

class ProgressStore(context: Context) {
    private val dataStore = context.applicationContext.progressDataStore
    private val json = Json { ignoreUnknownKeys = true }

    fun courseProgress(courseId: String): Flow<CourseProgress> {
        val key = stringPreferencesKey("course_$courseId")
        return dataStore.data.map { prefs ->
            prefs[key]?.let { json.decodeFromString<CourseProgress>(it) } ?: CourseProgress()
        }
    }

    suspend fun markVisit(courseId: String, lessonId: String) {
        updateLesson(courseId, lessonId) { it.copy(lastVisited = System.currentTimeMillis()) }
    }

    suspend fun markTheoryRead(courseId: String, lessonId: String) {
        updateLesson(courseId, lessonId) { it.copy(theoryRead = true, lastVisited = System.currentTimeMillis()) }
    }

    suspend fun markExamplesViewed(courseId: String, lessonId: String) {
        updateLesson(courseId, lessonId) { it.copy(examplesViewed = true, lastVisited = System.currentTimeMillis()) }
    }

    suspend fun recordAnswer(courseId: String, lessonId: String, exerciseId: String, correct: Boolean, unitId: String? = null) {
        val today = todayStamp()
        val yesterday = yesterdayStamp()
        val twoDaysAgo = dayStamp(-2)
        val week = weekStamp()
        updateCourse(courseId) { current ->
            val sameDay = current.dailyDate == today
            val priorDaily = if (sameDay) current.dailyCount else 0
            val dailyCount = priorDaily + 1
            val dailyCorrect = (if (sameDay) current.dailyCorrect else 0) + if (correct) 1 else 0
            val priorAnswered = if (current.totalAnswered == 0) priorDaily else current.totalAnswered
            val usedFreeze = current.lastActiveDate == twoDaysAgo && current.freezeWeek != week
            val streak = when (current.lastActiveDate) {
                today -> current.streakDays.coerceAtLeast(1)
                yesterday -> current.streakDays + 1
                twoDaysAgo -> if (usedFreeze) current.streakDays.coerceAtLeast(1) else 1
                else -> 1
            }
            val wasMissed = current.missed.any { it.lessonId == lessonId && it.exerciseId == exerciseId }
            val without = current.missed.filterNot { it.lessonId == lessonId && it.exerciseId == exerciseId }
            val missed = if (correct) without else (without + MissedQuestion(lessonId, exerciseId)).takeLast(20)
            val recovered = if (correct && wasMissed) {
                current.recoveredByLesson + (lessonId to ((current.recoveredByLesson[lessonId] ?: 0) + 1))
            } else {
                current.recoveredByLesson
            }
            val days = (current.practiceDays + today).distinct().takeLast(60)
            val history = current.dailyHistory.toMutableMap()
            current.dailyDate?.let { previous ->
                if (previous != today && previous !in history && current.dailyCount > 0) {
                    history[previous] = DayScore(current.dailyCount, current.dailyCorrect)
                }
            }
            val todayScore = history[today] ?: if (sameDay) {
                DayScore(current.dailyCount, current.dailyCorrect)
            } else {
                DayScore()
            }
            history[today] = DayScore(
                answered = todayScore.answered + 1,
                correct = todayScore.correct + if (correct) 1 else 0,
            )
            val trimmedHistory = history.entries
                .sortedBy { it.key }
                .takeLast(60)
                .associate { it.key to it.value }
            current.copy(
                dailyDate = today,
                dailyCount = dailyCount,
                dailyCorrect = dailyCorrect,
                streakDays = streak,
                lastActiveDate = today,
                missed = missed,
                practiceDays = days,
                totalAnswered = priorAnswered + 1,
                totalCorrect = current.totalCorrect + if (correct) 1 else 0,
                freezeWeek = if (usedFreeze) week else current.freezeWeek,
                recoveredByLesson = recovered,
                dailyHistory = trimmedHistory,
                unitAnswers = if (unitId.isNullOrBlank()) {
                    current.unitAnswers
                } else {
                    current.unitAnswers + (unitId to ((current.unitAnswers[unitId] ?: emptyList()) + correct).takeLast(UNIT_ANSWER_WINDOW))
                },
            )
        }
        updateLesson(courseId, lessonId) { lesson ->
            val mastered = if (correct) (lesson.masteredIds + exerciseId).distinct() else lesson.masteredIds
            lesson.copy(masteredIds = mastered, lastVisited = System.currentTimeMillis())
        }
    }

    suspend fun recordPractice(courseId: String, lessonId: String, score: Int, total: Int) {
        updateLesson(courseId, lessonId) {
            it.copy(
                practiceBest = maxOf(it.practiceBest, score),
                practiceLast = score,
                practiceTotal = total,
                practiceAttempts = it.practiceAttempts + 1,
                lastVisited = System.currentTimeMillis(),
            )
        }
    }

    suspend fun recordSet(courseId: String, setId: String, score: Int, total: Int) {
        updateCourse(courseId) { current ->
            current.copy(lastSets = current.lastSets + (setId to SetScore(score, total)))
        }
    }

    suspend fun recordTest(courseId: String, score: Int, total: Int, seconds: Int) {
        updateCourse(courseId) { current ->
            current.copy(
                tests = listOf(
                    TestAttempt(System.currentTimeMillis(), score, total, seconds),
                ) + current.tests.take(11),
            )
        }
    }

    suspend fun setParentPin(courseId: String, pin: String) {
        updateCourse(courseId) { it.copy(parentPin = pin) }
    }

    suspend fun saveProfile(courseId: String, name: String, avatarId: String) {
        updateCourse(courseId) {
            it.copy(
                studentName = name.trim().take(20),
                avatarId = avatarId,
                profileComplete = true,
            )
        }
    }

    suspend fun skipProfile(courseId: String) {
        updateCourse(courseId) { it.copy(profileComplete = true) }
    }

    suspend fun seedUnitAnswers(courseId: String, lessonUnits: Map<String, String>) {
        updateCourse(courseId) { current ->
            if (current.unitAnswers.values.any { it.isNotEmpty() }) {
                current
            } else {
                current.copy(unitAnswers = reconstructedUnitAnswers(current, lessonUnits))
            }
        }
    }

    private suspend fun updateLesson(
        courseId: String,
        lessonId: String,
        transform: (LessonProgress) -> LessonProgress,
    ) {
        updateCourse(courseId) { current ->
            val existing = current.lessons[lessonId] ?: LessonProgress()
            current.copy(
                lastLessonId = lessonId,
                lessons = current.lessons + (lessonId to transform(existing)),
            )
        }
    }

    private suspend fun updateCourse(courseId: String, transform: (CourseProgress) -> CourseProgress) {
        val key = stringPreferencesKey("course_$courseId")
        dataStore.edit { prefs ->
            val current = prefs[key]?.let { json.decodeFromString<CourseProgress>(it) } ?: CourseProgress()
            prefs[key] = json.encodeToString(CourseProgress.serializer(), transform(current))
        }
    }
}

fun todayStamp(): String = dayStamp(0)

fun yesterdayStamp(): String = dayStamp(-1)

fun dayStamp(offsetDays: Int): String {
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.DAY_OF_YEAR, offsetDays)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
}

fun weekStamp(): String {
    val calendar = Calendar.getInstance()
    calendar.firstDayOfWeek = Calendar.SUNDAY
    calendar.minimalDaysInFirstWeek = 1
    return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.WEEK_OF_YEAR)}"
}

fun thisWeekDays(): List<Pair<String, String>> {
    val label = SimpleDateFormat("EEEEE", Locale.US)
    val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val calendar = Calendar.getInstance()
    calendar.firstDayOfWeek = Calendar.SUNDAY
    val daysFromSunday = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
    calendar.add(Calendar.DAY_OF_YEAR, -daysFromSunday)
    return (0..6).map {
        val day = stamp.format(calendar.time) to label.format(calendar.time)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        day
    }
}

fun sundayOnOrBefore(day: LocalDate): LocalDate {
    val daysFromSunday = day.dayOfWeek.value % 7
    return day.minusDays(daysFromSunday.toLong())
}

fun currentDisplayWeekYear(today: LocalDate = LocalDate.now()): Pair<Int, Int> {
    val start = sundayOnOrBefore(today)
    val year = start.plusDays(6).year
    val week1Start = sundayOnOrBefore(LocalDate.of(year, 1, 1))
    val week = ChronoUnit.WEEKS.between(week1Start, start).toInt() + 1
    return week to year
}

fun weeklyTestCountdownLine(today: LocalDate = LocalDate.now()): String {
    return when (today.dayOfWeek) {
        DayOfWeek.SUNDAY -> "New test this week · 6 days left · Next test Sunday"
        DayOfWeek.SATURDAY -> "Last day for this test · New test tomorrow"
        else -> {
            val daysLeft = DayOfWeek.SATURDAY.value - today.dayOfWeek.value
            val unit = if (daysLeft == 1) "day" else "days"
            "$daysLeft $unit left · Next test Sunday"
        }
    }
}

fun dailyCountToday(progress: CourseProgress): Int {
    return if (progress.dailyDate == todayStamp()) progress.dailyCount else 0
}

fun dailyCorrectToday(progress: CourseProgress): Int {
    return if (progress.dailyDate == todayStamp()) progress.dailyCorrect else 0
}

fun unitProficiency(
    progress: CourseProgress,
    unitId: String,
    lessonUnits: Map<String, String> = emptyMap(),
): Float {
    val stored = progress.unitAnswers[unitId].orEmpty()
    val answers = stored.ifEmpty { reconstructedUnitAnswers(progress, lessonUnits)[unitId].orEmpty() }
    if (answers.isEmpty()) return 0f
    return answers.count { it }.toFloat() / answers.size
}

fun reconstructedUnitAnswers(
    progress: CourseProgress,
    lessonUnits: Map<String, String>,
): Map<String, List<Boolean>> {
    if (lessonUnits.isEmpty()) return emptyMap()
    val byUnit = linkedMapOf<String, MutableList<Boolean>>()
    val lessonsByRecent = lessonUnits.keys.sortedByDescending { progress.lessons[it]?.lastVisited ?: 0L }
    for (lessonId in lessonsByRecent) {
        val unitId = lessonUnits[lessonId] ?: continue
        val answers = byUnit.getOrPut(unitId) { mutableListOf() }
        if (answers.size >= UNIT_ANSWER_WINDOW) continue
        val lessonProgress = progress.lessons[lessonId] ?: LessonProgress()
        val mastered = lessonProgress.masteredIds.map { normalizeExerciseId(lessonId, it) }.toSet()
        val missed = progress.missed
            .filter { it.lessonId == lessonId }
            .map { normalizeExerciseId(lessonId, it.exerciseId) }
            .filter { it !in mastered }
            .distinct()
        missed.forEach { answers.add(false) }
        mastered.forEach { answers.add(true) }
    }
    return byUnit.mapValues { (_, answers) -> answers.take(UNIT_ANSWER_WINDOW) }
        .filterValues { it.isNotEmpty() }
}

private fun normalizeExerciseId(lessonId: String, exerciseId: String): String {
    val prefix = "$lessonId-"
    return if (exerciseId.startsWith(prefix)) exerciseId.removePrefix(prefix) else exerciseId
}

fun dailyScoreOn(progress: CourseProgress, date: String): DayScore? {
    progress.dailyHistory[date]?.let { return it }
    if (progress.dailyDate == date && progress.dailyCount > 0) {
        return DayScore(progress.dailyCount, progress.dailyCorrect)
    }
    return null
}

fun recentCorrectPercents(progress: CourseProgress, days: Int = 14): List<Pair<String, Float?>> {
    val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val label = SimpleDateFormat("M/d", Locale.US)
    val points = ((days - 1) downTo 0).map { offset ->
        val date = dayStamp(-offset)
        val score = dailyScoreOn(progress, date)
        val percent = if (score != null && score.answered > 0) {
            score.correct.toFloat() / score.answered
        } else {
            null
        }
        val shown = stamp.parse(date)?.let { label.format(it) } ?: date
        shown to percent
    }
    val first = points.indexOfFirst { it.second != null }
    return if (first <= 0) points else points.drop(first)
}

fun practicedToday(progress: CourseProgress): Boolean {
    return practicedOn(progress, todayStamp())
}

fun practicedOn(progress: CourseProgress, date: String): Boolean {
    return date in progress.practiceDays ||
        progress.lastActiveDate == date ||
        (progress.dailyDate == date && progress.dailyCount > 0)
}

fun daysPracticedThisWeek(progress: CourseProgress): Int {
    return thisWeekDays().count { practicedOn(progress, it.first) }
}

fun freezeUsedThisWeek(progress: CourseProgress): Boolean {
    return progress.freezeWeek == weekStamp()
}

fun lessonStarted(progress: LessonProgress?): Boolean {
    if (progress == null) return false
    return progress.theoryRead ||
        progress.examplesViewed ||
        progress.practiceAttempts > 0 ||
        progress.masteredIds.isNotEmpty() ||
        progress.lastVisited > 0L
}

fun lessonCompletion(progress: LessonProgress?): Float {
    if (progress == null) return 0f
    var done = 0
    if (progress.theoryRead) done += 1
    if (progress.examplesViewed) done += 1
    if (progress.practiceTotal > 0 && progress.practiceBest.toFloat() / progress.practiceTotal >= 0.7f) {
        done += 1
    }
    return done / 3f
}

fun practiceReady(progress: LessonProgress?): Boolean {
    if (progress == null || progress.practiceTotal <= 0) return false
    return progress.practiceBest >= 9 || progress.practiceBest.toFloat() / progress.practiceTotal >= 0.75f
}

fun previousPracticeScore(progress: LessonProgress?): SetScore? {
    if (progress == null || progress.practiceAttempts <= 0 || progress.practiceTotal <= 0) return null
    val score = if (progress.practiceLast > 0 || progress.practiceBest == 0) progress.practiceLast else progress.practiceBest
    return SetScore(score, progress.practiceTotal)
}
