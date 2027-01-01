package com.cc.summitmath.content

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Loads course packs from a replaceable content root.
 *
 * Packs currently ship in assets. A later cloud download can write the same
 * folder layout into [downloadedRoot] and the app will prefer those files.
 */
class ContentRepository(context: Context) {
    private val appContext = context.applicationContext
    private val downloadedRoot = File(appContext.filesDir, "content")
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private var catalogCache: Catalog? = null
    private val courseCache = mutableMapOf<String, Course>()
    private val lessonCache = mutableMapOf<String, Lesson>()

    fun downloadedPackPresent(): Boolean = File(downloadedRoot, "catalog.json").exists()

    suspend fun loadCatalog(): Catalog {
        catalogCache?.let { return it }
        val catalog = json.decodeFromString<Catalog>(readText("catalog.json"))
        catalogCache = catalog
        return catalog
    }

    suspend fun loadCourse(courseId: String): Course {
        courseCache[courseId]?.let { return it }
        val catalog = loadCatalog()
        val card = catalog.courses.firstOrNull { it.id == courseId }
            ?: error("Course $courseId is not in the catalog.")
        val path = card.path ?: error("Course $courseId is not available yet.")
        val course = json.decodeFromString<Course>(readText(path))
        courseCache[courseId] = course
        return course
    }

    suspend fun loadLesson(courseId: String, lessonId: String): Lesson {
        val key = "$courseId/$lessonId"
        lessonCache[key]?.let { return it }
        val course = loadCourse(courseId)
        val ref = course.lessons.firstOrNull { it.id == lessonId }
            ?: error("Lesson $lessonId was not found.")
        val catalog = loadCatalog()
        val card = catalog.courses.first { it.id == courseId }
        val courseDir = card.path?.substringBeforeLast('/') ?: courseId
        val lesson = json.decodeFromString<Lesson>(readText("$courseDir/${ref.file}"))
        lessonCache[key] = lesson
        return lesson
    }

    suspend fun loadAllLessons(courseId: String): List<Lesson> {
        val course = loadCourse(courseId)
        return course.lessons.map { loadLesson(courseId, it.id) }
    }

    suspend fun loadPracticeItems(courseId: String): List<PracticeItem> {
        return loadAllLessons(courseId).flatMap { lesson ->
            lesson.exercises.map { exercise ->
                PracticeItem(
                    courseId = courseId,
                    lessonId = lesson.id,
                    lessonTitle = lesson.title,
                    unitId = lesson.unitId,
                    exercise = exercise,
                )
            }
        }
    }

    fun clearCache() {
        catalogCache = null
        courseCache.clear()
        lessonCache.clear()
    }

    private fun readText(relativePath: String): String {
        val downloaded = File(downloadedRoot, relativePath)
        if (downloaded.exists()) {
            return downloaded.readText()
        }
        return appContext.assets.open("content/$relativePath").bufferedReader().use { it.readText() }
    }
}
