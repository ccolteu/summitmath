package com.cc.summitmath.progress

import com.cc.summitmath.content.Course
import com.cc.summitmath.content.Unit

fun unitFinished(unit: Unit, course: Course, progress: CourseProgress): Boolean {
    val lessons = course.lessons.filter { it.unitId == unit.id }
    return lessons.isNotEmpty() && lessons.all { lessonCompletion(progress.lessons[it.id]) >= 1f }
}

fun finishedUnitCount(course: Course, progress: CourseProgress): Int {
    return course.units.count { unitFinished(it, course, progress) }
}

fun lessonsLeftInUnit(unit: Unit, course: Course, progress: CourseProgress): Int {
    return course.lessons.count { it.unitId == unit.id && lessonCompletion(progress.lessons[it.id]) < 1f }
}

fun nextBadgeLine(course: Course, progress: CourseProgress): String {
    val next = course.units.firstOrNull { !unitFinished(it, course, progress) }
        ?: return "Every unit badge is earned."
    val left = lessonsLeftInUnit(next, course, progress)
    return if (left == 1) "1 lesson left in ${next.title}" else "$left lessons left in ${next.title}"
}

fun avatarUnlocked(avatarId: String, course: Course?, progress: CourseProgress): Boolean {
    val units = if (course == null) 0 else finishedUnitCount(course, progress)
    return when (avatarId) {
        "trophy" -> units >= 1
        "flame" -> progress.streakDays >= 3
        "spark" -> units >= 3
        "medal" -> progress.tests.isNotEmpty()
        else -> true
    }
}

fun avatarUnlockHint(avatarId: String): String? = when (avatarId) {
    "trophy" -> "Finish 1 unit"
    "flame" -> "Keep a 3-day streak"
    "spark" -> "Finish 3 units"
    "medal" -> "Finish a timed test"
    else -> null
}
