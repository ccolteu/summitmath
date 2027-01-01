package com.cc.summitmath.content

import kotlinx.serialization.Serializable

@Serializable
data class Catalog(
    val schemaVersion: Int,
    val appName: String,
    val defaultCourseId: String,
    val courses: List<CourseCard>,
)

@Serializable
data class CourseCard(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val status: String,
    val path: String? = null,
)

@Serializable
data class Course(
    val schemaVersion: Int,
    val id: String,
    val subject: String,
    val title: String,
    val description: String,
    val source: String? = null,
    val testInfo: TestInfo? = null,
    val units: List<Unit>,
    val lessons: List<LessonRef>,
)

@Serializable
data class TestInfo(
    val questions: Int,
    val minutes: Int,
    val choices: Int,
    val scoredQuestions: Int? = null,
)

@Serializable
data class Unit(
    val id: String,
    val title: String,
    val description: String,
    val lessonIds: List<String>,
)

@Serializable
data class LessonRef(
    val id: String,
    val number: Int,
    val title: String,
    val unitId: String,
    val grades: List<Int> = emptyList(),
    val file: String,
)

@Serializable
data class Lesson(
    val id: String,
    val number: Int,
    val title: String,
    val unitId: String,
    val grades: List<Int> = emptyList(),
    val summary: String,
    val estimatedMinutes: Int,
    val objectives: List<String> = emptyList(),
    val theory: List<TheoryBlock> = emptyList(),
    val examples: List<WorkedExample> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
)

@Serializable
data class TheoryBlock(
    val kind: String,
    val title: String? = null,
    val body: String,
    val figure: Figure? = null,
)

@Serializable
data class WorkedExample(
    val id: String,
    val title: String,
    val prompt: String,
    val steps: List<String>,
    val answer: String,
    val figure: Figure? = null,
)

@Serializable
data class Exercise(
    val id: String,
    val type: String,
    val difficulty: String,
    val grades: List<Int> = emptyList(),
    val prompt: String,
    val choices: List<Choice>,
    val answerId: String,
    val explanation: String,
    val figure: Figure? = null,
)

@Serializable
data class Figure(
    val type: String,
    val caption: String? = null,
    val xMin: Double = -6.0,
    val xMax: Double = 6.0,
    val yMin: Double = -6.0,
    val yMax: Double = 6.0,
    val xLabel: String? = null,
    val yLabel: String? = null,
    val points: List<FigurePoint> = emptyList(),
    val lines: List<FigureLine> = emptyList(),
    val segments: List<FigureSegment> = emptyList(),
    val rightAngles: List<FigureRightAngle> = emptyList(),
    val riseRun: FigureRiseRun? = null,
    val verticalGuides: List<Double> = emptyList(),
    val numberLine: FigureNumberLine? = null,
    val bars: List<FigureBar> = emptyList(),
    val series: List<FigureSeriesPoint> = emptyList(),
    val slices: List<FigureSlice> = emptyList(),
    val fitLine: FigureLine? = null,
    val shapes: List<GeometryShape> = emptyList(),
)

@Serializable
data class FigurePoint(
    val x: Double,
    val y: Double,
    val label: String? = null,
    val color: String? = null,
)

@Serializable
data class FigureLine(
    val m: Double? = null,
    val b: Double? = null,
    val x: Double? = null,
    val label: String? = null,
    val color: String? = null,
)

@Serializable
data class FigureSegment(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
    val dashed: Boolean = false,
    val color: String? = null,
)

@Serializable
data class FigureRightAngle(
    val x: Double,
    val y: Double,
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
)

@Serializable
data class FigureRiseRun(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
)

@Serializable
data class FigureNumberLine(
    val min: Double = -8.0,
    val max: Double = 8.0,
    val marks: List<FigureMark> = emptyList(),
    val rays: List<FigureRay> = emptyList(),
)

@Serializable
data class FigureMark(
    val value: Double,
    val label: String? = null,
    val open: Boolean = false,
)

@Serializable
data class FigureRay(
    val from: Double,
    val direction: String,
    val open: Boolean = true,
)

@Serializable
data class FigureBar(
    val label: String,
    val value: Double,
)

@Serializable
data class FigureSeriesPoint(
    val x: Double,
    val y: Double,
    val label: String? = null,
)

@Serializable
data class FigureSlice(
    val label: String,
    val value: Double,
    val color: String? = null,
)

@Serializable
data class GeometryShape(
    val kind: String,
    val x: Double? = null,
    val y: Double? = null,
    val x1: Double? = null,
    val y1: Double? = null,
    val x2: Double? = null,
    val y2: Double? = null,
    val x3: Double? = null,
    val y3: Double? = null,
    val vertices: List<FigurePoint> = emptyList(),
    val radius: Double? = null,
    val startDeg: Double? = null,
    val sweepDeg: Double? = null,
    val label: String? = null,
    val labels: List<String> = emptyList(),
    val sideLabels: List<String> = emptyList(),
    val color: String? = null,
    val fill: Boolean = false,
    val dashed: Boolean = false,
    val arrows: Boolean = false,
    val rightAngle: Boolean = false,
    val ticks: Int = 0,
    val rays: Boolean = true,
    val measure: String? = null,
    val width: Double? = null,
    val height: Double? = null,
    val depth: Double? = null,
    val showRadius: Boolean = false,
    val showDiameter: Boolean = false,
    val showCenter: Boolean = true,
    val given: String? = null,
    val givenIndex: Int? = null,
)

@Serializable
data class Choice(
    val id: String,
    val text: String,
)

data class PracticeItem(
    val courseId: String,
    val lessonId: String,
    val lessonTitle: String,
    val unitId: String,
    val exercise: Exercise,
)
