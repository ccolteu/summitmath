package com.cc.summitmath.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class WeeklyTest(
    val weekId: String,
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
        }.getOrNull()
    }

    private fun download(): WeeklyTest {
        val connection = (URL(CURRENT_URL).openConnection() as HttpURLConnection).apply {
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
            return json.decodeFromString<WeeklyTest>(text).also { validate(it) }
        } finally {
            connection.disconnect()
        }
    }

    private fun validate(test: WeeklyTest) {
        require(test.weekId.isNotBlank()) { "Weekly test is missing a week id." }
        require(test.questions.isNotEmpty()) { "Weekly test has no questions." }
        test.questions.forEach { question ->
            require(question.choices.size == 4) { "Question ${question.id} needs 4 choices." }
            require(question.choices.any { it.id == question.answerId }) {
                "Question ${question.id} has an answer that is not one of the choices."
            }
        }
    }

    companion object {
        const val CURRENT_URL = "https://ccolteu.github.io/summitmath/tests/current.json"
    }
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
                prompt = question.prompt,
                choices = question.choices,
                answerId = question.answerId,
                explanation = question.explanation,
                figure = question.figure,
            ),
        )
    }
}
