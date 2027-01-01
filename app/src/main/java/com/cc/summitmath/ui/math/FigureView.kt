package com.cc.summitmath.ui.math

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.cc.summitmath.content.Figure
import com.cc.summitmath.content.FigureLine
import com.cc.summitmath.ui.theme.Card
import com.cc.summitmath.ui.theme.Coral
import com.cc.summitmath.ui.theme.Good
import com.cc.summitmath.ui.theme.Ink
import com.cc.summitmath.ui.theme.Line
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy
import com.cc.summitmath.ui.theme.Teal
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun LessonFigure(figure: Figure, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(6.dp),
    ) {
        when (figure.type) {
            "number-line" -> NumberLineCanvas(figure)
            "bar" -> BarCanvas(figure, touching = false)
            "histogram" -> BarCanvas(figure, touching = true)
            "line-graph" -> LineGraphCanvas(figure)
            "circle" -> CircleCanvas(figure)
            "scatter" -> ScatterCanvas(figure)
            "geometry" -> GeometryCanvas(figure)
            else -> CoordinateCanvas(figure)
        }
        if (!figure.caption.isNullOrBlank()) {
            MathText(
                figure.caption,
                textSizeSp = 13,
                textColor = "#5C6778",
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
            )
        }
    }
}

@Composable
private fun CoordinateCanvas(figure: Figure) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
    ) {
        val plot = equalPlot(figure)
        drawGrid(figure, plot)
        drawAxes(figure, plot)
        figure.lines.forEach { drawLineSpec(it, figure, plot) }
        figure.verticalGuides.forEach { x ->
            val top = plot.toScreen(x, figure.yMax)
            val bottom = plot.toScreen(x, figure.yMin)
            drawLine(
                color = Coral,
                start = top,
                end = bottom,
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
            )
        }
        figure.segments.forEach { segment ->
            drawLine(
                color = colorNamed(segment.color, Coral),
                start = plot.toScreen(segment.x1, segment.y1),
                end = plot.toScreen(segment.x2, segment.y2),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
                pathEffect = if (segment.dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
            )
        }
        figure.rightAngles.forEach { mark ->
            drawRightAngleMark(
                plot.toScreen(mark.x, mark.y),
                plot.toScreen(mark.x1, mark.y1),
                plot.toScreen(mark.x2, mark.y2),
                Coral,
            )
        }
        figure.riseRun?.let { rise ->
            val start = plot.toScreen(rise.x1, rise.y1)
            val corner = plot.toScreen(rise.x2, rise.y1)
            val end = plot.toScreen(rise.x2, rise.y2)
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            drawLine(Coral, start, corner, 3.5f, StrokeCap.Round, dash)
            drawLine(Teal, corner, end, 3.5f, StrokeCap.Round, dash)
        }
        figure.points.forEach { point ->
            val pos = plot.toScreen(point.x, point.y)
            drawCircle(colorNamed(point.color, Navy), radius = 8f, center = pos)
            drawCircle(Card, radius = 3.5f, center = pos)
        }
        drawAxesLabels(figure, plot)
        figure.lines.forEach { drawLineSpecLabels(it, figure, plot) }
        figure.riseRun?.let { rise ->
            val start = plot.toScreen(rise.x1, rise.y1)
            val corner = plot.toScreen(rise.x2, rise.y1)
            val end = plot.toScreen(rise.x2, rise.y2)
            drawLabel("run", Offset((start.x + corner.x) / 2f, start.y + 28f), Coral, clamp = true)
            drawLabel("rise", Offset(corner.x + 28f, (corner.y + end.y) / 2f), Teal, clamp = true)
        }
        val occupied = mutableListOf<FigureLabelBox>()
        figure.points.forEach { point ->
            val pos = plot.toScreen(point.x, point.y)
            occupied += FigureLabelBox(pos.x - 12f, pos.y - 12f, pos.x + 12f, pos.y + 12f)
        }
        val strokes = coordinateLabelStrokes(figure, plot)
        figure.points.forEach { point ->
            val pos = plot.toScreen(point.x, point.y)
            if (!point.label.isNullOrBlank()) {
                val placed = placeCoordinatePointLabel(point.label, pos, strokes, occupied)
                drawLabel(
                    point.label,
                    placed.first,
                    Ink,
                    align = placed.second,
                    clamp = true,
                )
                occupied += measureFigureLabel(point.label, placed.first, placed.second, 26f)
            }
        }
    }
}

@Composable
private fun NumberLineCanvas(figure: Figure) {
    val line = figure.numberLine ?: return
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
    ) {
        val left = 28f
        val right = size.width - 28f
        val y = size.height * 0.42f
        fun xOf(value: Double): Float {
            val span = (line.max - line.min).coerceAtLeast(1.0)
            return left + ((value - line.min) / span).toFloat() * (right - left)
        }
        drawLine(Ink, Offset(left, y), Offset(right, y), 3.5f, StrokeCap.Round)
        val startTick = ceil(line.min).toInt()
        val endTick = floor(line.max).toInt()
        for (tick in startTick..endTick) {
            val x = xOf(tick.toDouble())
            drawLine(Ink, Offset(x, y - 10f), Offset(x, y + 10f), 2.5f)
            drawLabel(tick.toString(), Offset(x, y + 32f), Muted)
        }
        line.rays.forEach { ray ->
            val from = xOf(ray.from)
            val to = if (ray.direction == "left") left else right
            drawLine(Navy, Offset(from, y), Offset(to, y), 8f, StrokeCap.Round)
            val arrow = if (ray.direction == "left") -1f else 1f
            val tip = Offset(to, y)
            drawLine(Navy, tip, Offset(to - arrow * 16f, y - 10f), 5f, StrokeCap.Round)
            drawLine(Navy, tip, Offset(to - arrow * 16f, y + 10f), 5f, StrokeCap.Round)
            val circleX = xOf(ray.from)
            if (ray.open) {
                drawCircle(Card, 11f, Offset(circleX, y))
                drawCircle(Navy, 11f, Offset(circleX, y), style = Stroke(width = 4f))
            } else {
                drawCircle(Navy, 11f, Offset(circleX, y))
            }
        }
        line.marks.forEach { mark ->
            val x = xOf(mark.value)
            if (mark.open) {
                drawCircle(Card, 10f, Offset(x, y))
                drawCircle(Navy, 10f, Offset(x, y), style = Stroke(width = 4f))
            } else {
                drawCircle(Navy, 10f, Offset(x, y))
            }
            if (!mark.label.isNullOrBlank()) {
                drawLabel(mark.label, Offset(x, y - 22f), Ink)
            }
        }
    }
}

@Composable
private fun BarCanvas(figure: Figure, touching: Boolean) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
    ) {
        if (figure.bars.isEmpty()) return@Canvas
        val left = 42f
        val right = size.width - 16f
        val top = 18f
        val bottom = size.height - 42f
        val maxValue = figure.bars.maxOf { it.value }.coerceAtLeast(1.0)
        val yMax = niceMax(maxValue)
        drawLine(Ink, Offset(left, top), Offset(left, bottom), 3f)
        drawLine(Ink, Offset(left, bottom), Offset(right, bottom), 3f)
        val ticks = 4
        for (i in 0..ticks) {
            val value = yMax * i / ticks
            val y = bottom - ((value / yMax) * (bottom - top)).toFloat()
            drawLine(Line, Offset(left, y), Offset(right, y), 2f)
            drawLabel(formatTick(value), Offset(left - 8f, y + 5f), Muted, align = Paint.Align.RIGHT)
        }
        val gap = if (touching) 0f else 14f
        val slot = (right - left) / figure.bars.size
        figure.bars.forEachIndexed { index, bar ->
            val barWidth = (slot - gap).coerceAtLeast(8f)
            val x = left + index * slot + gap / 2f
            val height = ((bar.value / yMax) * (bottom - top)).toFloat()
            drawRect(
                color = if (index % 2 == 0) Navy else Teal,
                topLeft = Offset(x, bottom - height),
                size = Size(barWidth, height),
            )
            drawLabel(bar.label, Offset(x + barWidth / 2f, bottom + 22f), Ink)
        }
    }
}

@Composable
private fun LineGraphCanvas(figure: Figure) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
    ) {
        if (figure.series.isEmpty()) return@Canvas
        val left = 42f
        val right = size.width - 16f
        val top = 18f
        val bottom = size.height - 42f
        val xMin = figure.series.minOf { it.x }
        val xMax = figure.series.maxOf { it.x }.let { if (it == xMin) xMin + 1 else it }
        val yMax = niceMax(figure.series.maxOf { it.y }.coerceAtLeast(1.0))
        fun px(x: Double) = left + ((x - xMin) / (xMax - xMin)).toFloat() * (right - left)
        fun py(y: Double) = bottom - (y / yMax).toFloat() * (bottom - top)
        drawLine(Ink, Offset(left, top), Offset(left, bottom), 3f)
        drawLine(Ink, Offset(left, bottom), Offset(right, bottom), 3f)
        val path = Path()
        figure.series.forEachIndexed { index, point ->
            val pos = Offset(px(point.x), py(point.y))
            if (index == 0) path.moveTo(pos.x, pos.y) else path.lineTo(pos.x, pos.y)
            drawCircle(Navy, 7f, pos)
            drawLabel(point.label ?: formatTick(point.x), Offset(pos.x, bottom + 22f), Ink)
        }
        drawPath(path, Navy, style = Stroke(width = 4f, cap = StrokeCap.Round))
        figure.yLabel?.let { drawLabel(it, Offset(left, 12f), Muted, align = Paint.Align.LEFT) }
    }
}

@Composable
private fun CircleCanvas(figure: Figure) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),
    ) {
        val total = figure.slices.sumOf { it.value }.coerceAtLeast(0.0001)
        val radius = min(size.width, size.height) * 0.32f
        val center = Offset(size.width * 0.38f, size.height * 0.50f)
        var start = -90f
        val palette = listOf(Navy, Teal, Coral, Good, Color(0xFF6C5CE7))
        figure.slices.forEachIndexed { index, slice ->
            val sweep = (slice.value / total * 360.0).toFloat()
            drawArc(
                color = colorNamed(slice.color, palette[index % palette.size]),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
            )
            start += sweep
        }
        figure.slices.forEachIndexed { index, slice ->
            val y = 36f + index * 28f
            val color = colorNamed(slice.color, palette[index % palette.size])
            drawCircle(color, 8f, Offset(size.width * 0.72f, y))
            drawLabel(slice.label, Offset(size.width * 0.76f, y + 5f), Ink, align = Paint.Align.LEFT)
        }
    }
}

@Composable
private fun ScatterCanvas(figure: Figure) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp),
    ) {
        val left = 42f
        val right = size.width - 16f
        val top = 18f
        val bottom = size.height - 42f
        val xMin = figure.xMin
        val xMax = figure.xMax
        val yMin = figure.yMin
        val yMax = figure.yMax
        fun px(x: Double) = left + ((x - xMin) / (xMax - xMin)).toFloat() * (right - left)
        fun py(y: Double) = bottom - ((y - yMin) / (yMax - yMin)).toFloat() * (bottom - top)
        drawLine(Ink, Offset(left, top), Offset(left, bottom), 3f)
        drawLine(Ink, Offset(left, bottom), Offset(right, bottom), 3f)
        figure.fitLine?.let { line ->
            val m = line.m ?: return@let
            val b = line.b ?: 0.0
            drawLine(
                Coral,
                Offset(px(xMin), py(m * xMin + b)),
                Offset(px(xMax), py(m * xMax + b)),
                3.5f,
                StrokeCap.Round,
            )
        }
        figure.series.forEach { point ->
            drawCircle(Navy, 7f, Offset(px(point.x), py(point.y)))
        }
        figure.xLabel?.let { drawLabel(it, Offset((left + right) / 2f, size.height - 8f), Muted) }
        figure.yLabel?.let { drawLabel(it, Offset(left, 12f), Muted, align = Paint.Align.LEFT) }
    }
}

private data class PlotMap(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val xMin: Double,
    val xMax: Double,
    val yMin: Double,
    val yMax: Double,
) {
    fun toScreen(x: Double, y: Double): Offset {
        val px = left + ((x - xMin) / (xMax - xMin)).toFloat() * width
        val py = top + ((yMax - y) / (yMax - yMin)).toFloat() * height
        return Offset(px, py)
    }
}

private fun DrawScope.equalPlot(figure: Figure): PlotMap {
    val padLeft = 36f
    val padRight = 18f
    val padTop = 16f
    val padBottom = 56f
    val availW = size.width - padLeft - padRight
    val availH = size.height - padTop - padBottom
    val xSpan = (figure.xMax - figure.xMin).coerceAtLeast(1.0)
    val ySpan = (figure.yMax - figure.yMin).coerceAtLeast(1.0)
    val scale = min(availW / xSpan.toFloat(), availH / ySpan.toFloat())
    val plotW = scale * xSpan.toFloat()
    val plotH = scale * ySpan.toFloat()
    val left = padLeft + (availW - plotW) / 2f
    val top = padTop + (availH - plotH) / 2f
    return PlotMap(left, top, plotW, plotH, figure.xMin, figure.xMax, figure.yMin, figure.yMax)
}

private fun DrawScope.drawGrid(figure: Figure, plot: PlotMap) {
    val xStart = ceil(figure.xMin).toInt()
    val xEnd = floor(figure.xMax).toInt()
    val yStart = ceil(figure.yMin).toInt()
    val yEnd = floor(figure.yMax).toInt()
    for (x in xStart..xEnd) {
        val a = plot.toScreen(x.toDouble(), figure.yMin)
        val b = plot.toScreen(x.toDouble(), figure.yMax)
        drawLine(Line, a, b, 2f)
    }
    for (y in yStart..yEnd) {
        val a = plot.toScreen(figure.xMin, y.toDouble())
        val b = plot.toScreen(figure.xMax, y.toDouble())
        drawLine(Line, a, b, 2f)
    }
}

private fun DrawScope.drawAxes(figure: Figure, plot: PlotMap) {
    val originX = figure.xMin <= 0.0 && figure.xMax >= 0.0
    val originY = figure.yMin <= 0.0 && figure.yMax >= 0.0
    if (originY) {
        drawLine(Ink, plot.toScreen(figure.xMin, 0.0), plot.toScreen(figure.xMax, 0.0), 3.5f, StrokeCap.Round)
    }
    if (originX) {
        drawLine(Ink, plot.toScreen(0.0, figure.yMin), plot.toScreen(0.0, figure.yMax), 3.5f, StrokeCap.Round)
    }
    val xStart = ceil(figure.xMin).toInt()
    val xEnd = floor(figure.xMax).toInt()
    val yStart = ceil(figure.yMin).toInt()
    val yEnd = floor(figure.yMax).toInt()
    val step = if (figure.xMax - figure.xMin > 12) 2 else 1
    if (originY) {
        for (x in xStart..xEnd step step) {
            if (x == 0) continue
            val pos = plot.toScreen(x.toDouble(), 0.0)
            drawLine(Ink, Offset(pos.x, pos.y - 6f), Offset(pos.x, pos.y + 6f), 2.5f)
        }
    }
    if (originX) {
        for (y in yStart..yEnd step step) {
            if (y == 0) continue
            val pos = plot.toScreen(0.0, y.toDouble())
            drawLine(Ink, Offset(pos.x - 6f, pos.y), Offset(pos.x + 6f, pos.y), 2.5f)
        }
    }
}

private fun coordinateLabelStrokes(figure: Figure, plot: PlotMap): List<Pair<Offset, Offset>> {
    val strokes = mutableListOf<Pair<Offset, Offset>>()
    figure.lines.forEach { line ->
        if (line.x != null) {
            strokes += plot.toScreen(line.x, figure.yMin) to plot.toScreen(line.x, figure.yMax)
        } else {
            val m = line.m ?: return@forEach
            val b = line.b ?: 0.0
            val clipped = clipLine(m, b, figure.xMin, figure.xMax, figure.yMin, figure.yMax) ?: return@forEach
            strokes += plot.toScreen(clipped.first.first, clipped.first.second) to
                plot.toScreen(clipped.second.first, clipped.second.second)
        }
    }
    figure.verticalGuides.forEach { x ->
        strokes += plot.toScreen(x, figure.yMax) to plot.toScreen(x, figure.yMin)
    }
    figure.segments.forEach { segment ->
        strokes += plot.toScreen(segment.x1, segment.y1) to plot.toScreen(segment.x2, segment.y2)
    }
    figure.riseRun?.let { rise ->
        strokes += plot.toScreen(rise.x1, rise.y1) to plot.toScreen(rise.x2, rise.y1)
        strokes += plot.toScreen(rise.x2, rise.y1) to plot.toScreen(rise.x2, rise.y2)
    }
    figure.rightAngles.forEach { mark ->
        val v = plot.toScreen(mark.x, mark.y)
        val p1 = plot.toScreen(mark.x1, mark.y1)
        val p2 = plot.toScreen(mark.x2, mark.y2)
        val u1 = coordinateUnit(v, p1)
        val u2 = coordinateUnit(v, p2)
        val s = 16f
        val a = Offset(v.x + u1.x * s, v.y + u1.y * s)
        val b = Offset(v.x + (u1.x + u2.x) * s, v.y + (u1.y + u2.y) * s)
        val c = Offset(v.x + u2.x * s, v.y + u2.y * s)
        strokes += a to b
        strokes += b to c
    }
    if (figure.yMin <= 0.0 && figure.yMax >= 0.0) {
        strokes += plot.toScreen(figure.xMin, 0.0) to plot.toScreen(figure.xMax, 0.0)
    }
    if (figure.xMin <= 0.0 && figure.xMax >= 0.0) {
        strokes += plot.toScreen(0.0, figure.yMin) to plot.toScreen(0.0, figure.yMax)
    }
    return strokes
}

private fun coordinateUnit(from: Offset, to: Offset): Offset {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    return Offset(dx / len, dy / len)
}

private fun DrawScope.placeCoordinatePointLabel(
    text: String,
    pos: Offset,
    strokes: List<Pair<Offset, Offset>>,
    occupied: List<FigureLabelBox>,
): Pair<Offset, Paint.Align> {
    val candidates = listOf(
        Offset(pos.x + 16f, pos.y - 18f) to Paint.Align.LEFT,
        Offset(pos.x + 16f, pos.y + 24f) to Paint.Align.LEFT,
        Offset(pos.x - 16f, pos.y - 18f) to Paint.Align.RIGHT,
        Offset(pos.x - 16f, pos.y + 24f) to Paint.Align.RIGHT,
        Offset(pos.x + 22f, pos.y + 6f) to Paint.Align.LEFT,
        Offset(pos.x - 22f, pos.y + 6f) to Paint.Align.RIGHT,
        Offset(pos.x, pos.y - 28f) to Paint.Align.CENTER,
        Offset(pos.x, pos.y + 34f) to Paint.Align.CENTER,
        Offset(pos.x + 28f, pos.y - 28f) to Paint.Align.LEFT,
        Offset(pos.x - 28f, pos.y - 28f) to Paint.Align.RIGHT,
        Offset(pos.x + 28f, pos.y + 32f) to Paint.Align.LEFT,
        Offset(pos.x - 28f, pos.y + 32f) to Paint.Align.RIGHT,
        Offset(pos.x + 40f, pos.y - 36f) to Paint.Align.LEFT,
        Offset(pos.x - 40f, pos.y - 36f) to Paint.Align.RIGHT,
        Offset(pos.x + 40f, pos.y + 40f) to Paint.Align.LEFT,
        Offset(pos.x - 40f, pos.y + 40f) to Paint.Align.RIGHT,
        Offset(pos.x, pos.y - 42f) to Paint.Align.CENTER,
        Offset(pos.x, pos.y + 46f) to Paint.Align.CENTER,
    )
    var best = candidates.first()
    var bestScore = Float.POSITIVE_INFINITY
    candidates.forEach { candidate ->
        val at = clampFigureLabelAt(text, candidate.first, candidate.second, 26f, size.width, size.height)
        val box = measureFigureLabel(text, at, candidate.second, 26f)
        val hitsStroke = strokes.any { segmentHitsBox(it.first, it.second, box, 8f) }
        val hitsLabel = occupied.any { it.overlaps(box, 6f) }
        val dist = hypot(at.x - candidate.first.x, at.y - candidate.first.y)
        val score = (if (hitsStroke) 1000f else 0f) + (if (hitsLabel) 400f else 0f) + dist
        if (score < bestScore) {
            bestScore = score
            best = at to candidate.second
        }
        if (!hitsStroke && !hitsLabel && dist < 1f) {
            return at to candidate.second
        }
    }
    return best
}

private fun xAxisLabelBaseline(axisY: Float): Float {
    val metrics = figureLabelPaint(Muted, Paint.Align.CENTER, 26f).fontMetrics
    return axisY + 6f + 8f - metrics.ascent
}

private fun DrawScope.drawAxesLabels(figure: Figure, plot: PlotMap) {
    val originX = figure.xMin <= 0.0 && figure.xMax >= 0.0
    val originY = figure.yMin <= 0.0 && figure.yMax >= 0.0
    val xStart = ceil(figure.xMin).toInt()
    val xEnd = floor(figure.xMax).toInt()
    val yStart = ceil(figure.yMin).toInt()
    val yEnd = floor(figure.yMax).toInt()
    val step = if (figure.xMax - figure.xMin > 12) 2 else 1
    if (originY) {
        for (x in xStart..xEnd step step) {
            if (x == 0) continue
            val pos = plot.toScreen(x.toDouble(), 0.0)
            drawLabel(x.toString(), Offset(pos.x, xAxisLabelBaseline(pos.y)), Muted, clamp = true)
        }
    }
    if (originX) {
        for (y in yStart..yEnd step step) {
            if (y == 0) continue
            val pos = plot.toScreen(0.0, y.toDouble())
            drawLabel(y.toString(), Offset(pos.x - 14f, pos.y + 5f), Muted, align = Paint.Align.RIGHT, clamp = true)
        }
    }
    if (originX && originY) {
        val origin = plot.toScreen(0.0, 0.0)
        drawLabel("0", Offset(origin.x - 14f, xAxisLabelBaseline(origin.y)), Muted, align = Paint.Align.RIGHT, clamp = true)
    }
    drawLabel(figure.xLabel ?: "x", plot.toScreen(figure.xMax, 0.0).let { Offset(it.x - 4f, it.y - 16f) }, Ink, clamp = true)
    drawLabel(figure.yLabel ?: "y", plot.toScreen(0.0, figure.yMax).let { Offset(it.x + 16f, it.y + 14f) }, Ink, clamp = true)
}

private fun DrawScope.drawLineSpec(line: FigureLine, figure: Figure, plot: PlotMap) {
    val color = colorNamed(line.color, Navy)
    if (line.x != null) {
        drawLine(
            color,
            plot.toScreen(line.x, figure.yMin),
            plot.toScreen(line.x, figure.yMax),
            4f,
            StrokeCap.Round,
        )
        return
    }
    val m = line.m ?: return
    val b = line.b ?: 0.0
    val clipped = clipLine(m, b, figure.xMin, figure.xMax, figure.yMin, figure.yMax) ?: return
    drawLine(
        color,
        plot.toScreen(clipped.first.first, clipped.first.second),
        plot.toScreen(clipped.second.first, clipped.second.second),
        4f,
        StrokeCap.Round,
    )
}

private fun DrawScope.drawLineSpecLabels(line: FigureLine, figure: Figure, plot: PlotMap) {
    val color = colorNamed(line.color, Navy)
    if (line.x != null) {
        line.label?.let {
            val pos = plot.toScreen(line.x, figure.yMax)
            drawLabel(it, Offset(pos.x + 12f, pos.y + 20f), color, align = Paint.Align.LEFT, clamp = true)
        }
        return
    }
    val m = line.m ?: return
    val b = line.b ?: 0.0
    val clipped = clipLine(m, b, figure.xMin, figure.xMax, figure.yMin, figure.yMax) ?: return
    line.label?.let { label ->
        val midX = (clipped.first.first + clipped.second.first) / 2.0
        val midY = (clipped.first.second + clipped.second.second) / 2.0
        val pos = plot.toScreen(midX, midY)
        drawLabel(label, Offset(pos.x + 14f, pos.y - 16f), color, align = Paint.Align.LEFT, clamp = true)
    }
}

private fun clipLine(
    m: Double,
    b: Double,
    xMin: Double,
    xMax: Double,
    yMin: Double,
    yMax: Double,
): Pair<Pair<Double, Double>, Pair<Double, Double>>? {
    val points = mutableListOf<Pair<Double, Double>>()
    fun add(x: Double, y: Double) {
        if (x in (xMin - 1e-6)..(xMax + 1e-6) && y in (yMin - 1e-6)..(yMax + 1e-6)) {
            if (points.none { abs(it.first - x) < 1e-6 && abs(it.second - y) < 1e-6 }) {
                points += x to y
            }
        }
    }
    add(xMin, m * xMin + b)
    add(xMax, m * xMax + b)
    if (m != 0.0) {
        add((yMin - b) / m, yMin)
        add((yMax - b) / m, yMax)
    } else if (b in yMin..yMax) {
        add(xMin, b)
        add(xMax, b)
    }
    if (points.size < 2) return null
    return points[0] to points[1]
}

internal data class FigureLabelBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun overlaps(other: FigureLabelBox, pad: Float = 0f): Boolean {
        return left - pad < other.right &&
            right + pad > other.left &&
            top - pad < other.bottom &&
            bottom + pad > other.top
    }
}

internal fun figureLabelPaint(
    color: Color,
    align: Paint.Align,
    textSize: Float,
): Paint = Paint().apply {
    this.color = color.toArgb()
    this.textSize = textSize
    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    textAlign = align
    isAntiAlias = true
}

internal fun measureFigureLabel(
    text: String,
    at: Offset,
    align: Paint.Align,
    textSize: Float,
): FigureLabelBox {
    val shown = plainFigureLabel(text)
    val paint = figureLabelPaint(Color.Black, align, textSize)
    val width = paint.measureText(shown)
    val metrics = paint.fontMetrics
    val left = when (align) {
        Paint.Align.LEFT -> at.x
        Paint.Align.RIGHT -> at.x - width
        else -> at.x - width / 2f
    }
    return FigureLabelBox(
        left = left,
        top = at.y + metrics.ascent,
        right = left + width,
        bottom = at.y + metrics.descent,
    )
}

internal fun clampFigureLabelAt(
    text: String,
    at: Offset,
    align: Paint.Align,
    textSize: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    pad: Float = 6f,
): Offset {
    val box = measureFigureLabel(text, at, align, textSize)
    var dx = 0f
    var dy = 0f
    if (box.left < pad) dx = pad - box.left
    if (box.right + dx > canvasWidth - pad) dx = canvasWidth - pad - box.right
    if (box.top < pad) dy = pad - box.top
    if (box.bottom + dy > canvasHeight - pad) dy = canvasHeight - pad - box.bottom
    return Offset(at.x + dx, at.y + dy)
}

internal fun DrawScope.drawLabel(
    text: String,
    at: Offset,
    color: Color,
    align: Paint.Align = Paint.Align.CENTER,
    textSize: Float = 26f,
    clamp: Boolean = false,
) {
    val shown = plainFigureLabel(text)
    val placed = if (clamp) {
        clampFigureLabelAt(shown, at, align, textSize, size.width, size.height)
    } else {
        at
    }
    val paint = figureLabelPaint(color, align, textSize)
    drawContext.canvas.nativeCanvas.drawText(shown, placed.x, placed.y, paint)
}

internal fun plainFigureLabel(text: String): String {
    var label = text
        .replace("$$", "")
        .replace("$", "")
    label = FRAC_PATTERN.replace(label) { match ->
        "${match.groupValues[1]}/${match.groupValues[2]}"
    }
    return label
        .replace("^{\\circ}", "°")
        .replace("^\\circ", "°")
        .replace("\\circ", "°")
        .replace("\\times", "×")
        .replace("\\div", "÷")
        .replace("\\pi", "π")
        .replace("\\ldots", "…")
        .replace("{", "")
        .replace("}", "")
        .replace("\\", "")
}

private val FRAC_PATTERN = Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}""")

internal fun colorNamed(name: String?, fallback: Color): Color = when (name) {
    "teal" -> Teal
    "coral" -> Coral
    "good" -> Good
    "muted" -> Muted
    "navy" -> Navy
    else -> fallback
}

private fun niceMax(value: Double): Double {
    val exp = floor(kotlin.math.log10(value)).toInt()
    val base = Math.pow(10.0, exp.toDouble())
    val n = value / base
    val nice = when {
        n <= 1 -> 1.0
        n <= 2 -> 2.0
        n <= 5 -> 5.0
        else -> 10.0
    }
    return nice * base
}

private fun formatTick(value: Double): String {
    return if (abs(value - value.toInt()) < 1e-6) value.toInt().toString() else "%.1f".format(value)
}
