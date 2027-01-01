package com.cc.summitmath.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.cc.summitmath.progress.thisWeekDays
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class WeeklyTest(
    val weekId: String,
    val week: Int = 0,
    val year: Int = 0,
    val minutes: Int = 45,
    val questions: List<WeeklyQuestion>,
)

@Serializable
data class WeeklyQuestion(
    val id: String,
    val lessonId: String,
    val lessonTitle: String,
    val unitId: String,
    val difficulty: String,
    val grades: List<Int> = emptyList(),
    val prompt: String,
    val choices: List<Choice>,
    val answerId: String,
    val explanation: String,
    val figure: Figure? = null,
)

class WeeklyTestStore(context: Context) {
    private val cacheFile = File(context.applicationContext.filesDir, "weekly-test.json")
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun load(): WeeklyTest? = withContext(Dispatchers.IO) {
        val downloaded = runCatching { download() }.getOrNull()
        if (downloaded != null) {
            cacheFile.writeText(json.encodeToString(WeeklyTest.serializer(), downloaded))
            return@withContext downloaded
        }
        cached()
    }

    fun cached(): WeeklyTest? {
        if (!cacheFile.exists()) return null
        return runCatching {
            json.decodeFromString<WeeklyTest>(cacheFile.readText()).also { validate(it) }
        }.getOrNull()?.takeIf { it.weekId == currentWeekId() }
    }

    private fun download(): WeeklyTest {
        val connection = (URL(urlForCurrentWeek()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            if (connection.responseCode !in 200..299) {
                error("Weekly test download failed: ${connection.responseCode}")
            }
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            return json.decodeFromString<WeeklyTest>(text).also {
                validate(it)
                require(it.weekId == currentWeekId()) { "Weekly test is for a different week." }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun validate(test: WeeklyTest) {
        require(test.weekId.isNotBlank()) { "Weekly test is missing a week id." }
        require(test.questions.isNotEmpty()) { "Weekly test has no questions." }
        if (test.week != 0 || test.year != 0) {
            require(test.week in 1..53) { "Weekly test week must be between 1 and 53." }
            require(test.year in 2000..2100) { "Weekly test year is missing." }
        }
        test.questions.forEach { question ->
            require(question.choices.size == 4) { "Question ${question.id} needs 4 choices." }
            require(question.choices.any { it.id == question.answerId }) {
                "Question ${question.id} has an answer that is not one of the choices."
            }
            require(question.unitId.isNotBlank()) { "Question ${question.id} is missing a unit." }
        }
    }

    companion object {
        const val BASE_URL = "https://ccolteu.github.io/summitmath/tests"

        fun currentWeekId(): String = thisWeekDays().first().first

        fun urlForCurrentWeek(): String = "$BASE_URL/${currentWeekId()}.json"
    }
}

fun WeeklyTest.weekYearLabel(): String? {
    val resolvedWeek: Int
    val resolvedYear: Int
    if (week in 1..53 && year in 2000..2100) {
        resolvedWeek = week
        resolvedYear = year
    } else {
        val iso = Regex("""^(\d{4})-W(\d{1,2})$""", RegexOption.IGNORE_CASE).matchEntire(weekId)
        val stamp = Regex("""^(\d{4})-(\d{1,2})$""").matchEntire(weekId)
        val match = iso ?: stamp ?: return null
        resolvedYear = match.groupValues[1].toInt()
        resolvedWeek = match.groupValues[2].toInt()
        if (resolvedWeek !in 1..53) return null
    }
    return "Week $resolvedWeek, $resolvedYear"
}

fun WeeklyTest.toPracticeItems(courseId: String): List<PracticeItem> {
    return questions.map { question ->
        PracticeItem(
            courseId = courseId,
            lessonId = question.lessonId,
            lessonTitle = question.lessonTitle,
            unitId = question.unitId,
            exercise = Exercise(
                id = question.id,
                type = "multiple-choice",
                difficulty = question.difficulty,
                grades = question.grades,
                prompt = question.prompt,
                choices = question.choices,
                answerId = question.answerId,
                explanation = question.explanation,
                figure = question.figure,
            ),
        )
    }
}
