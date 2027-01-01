package com.cc.summitmath.ui.math

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cc.summitmath.content.Figure
import com.cc.summitmath.content.GeometryShape
import com.cc.summitmath.ui.theme.Card
import com.cc.summitmath.ui.theme.Coral
import com.cc.summitmath.ui.theme.Ink
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy
import com.cc.summitmath.ui.theme.Teal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
internal fun GeometryCanvas(figure: Figure) {
    val planeOnly = figure.shapes.isNotEmpty() && figure.shapes.none { it.kind in SOLID_KINDS }
    val solidsOnly = figure.shapes.isNotEmpty() && figure.shapes.all { it.kind in SOLID_KINDS }
    val tall = figure.shapes.any { it.kind in SOLID_KINDS } || figure.shapes.size >= 6
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val canvasHeight = when {
            planeOnly -> planeCanvasHeight(figure.shapes, maxWidth, tightY = true)
            solidsOnly -> solidCanvasHeight(figure.shapes, maxWidth)
            tall -> 300.dp
            else -> 260.dp
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeight),
        ) {
            if (figure.shapes.isEmpty()) return@Canvas
            val scene = GeoScene()
            activeGeoScene = scene
            try {
                val solids = figure.shapes.filter { it.kind in SOLID_KINDS }
                val planes = figure.shapes.filter { it.kind !in SOLID_KINDS }
                if (planes.isNotEmpty()) {
                    val map = geometryMap(planes, tightY = planeOnly)
                    planes.forEach { drawPlaneShape(it, map) }
                }
                if (solids.isNotEmpty()) {
                    if (planes.isEmpty()) {
                        drawSolidsTight(solids)
                    } else {
                        solids.forEachIndexed { index, shape ->
                            if (solids.size == 1) {
                                drawSolid(shape, Offset(size.width / 2f, size.height / 2f), min(size.width, size.height) * 0.38f)
                            } else {
                                val slot = size.height / solids.size
                                drawSolid(shape, Offset(size.width / 2f, slot * index + slot / 2f), min(size.width, slot) * 0.38f)
                            }
                        }
                    }
                }
                flushGeoLabels(scene)
            } finally {
                activeGeoScene = null
            }
        }
    }
}

private val SOLID_KINDS = setOf("rectangular-prism", "cylinder", "cone", "pyramid", "sphere")

private var activeGeoScene: GeoScene? = null

private data class GeoStroke(val a: Offset, val b: Offset)

private data class PendingGeoLabel(
    val text: String,
    val at: Offset,
    val color: Color,
    val align: Paint.Align,
    val prefer: Offset,
    val stayOnPrefer: Boolean = false,
    val sideA: Offset? = null,
    val sideB: Offset? = null,
    val segmentMid: Offset? = null,
)

private class GeoScene {
    val strokes = mutableListOf<GeoStroke>()
    val labels = mutableListOf<PendingGeoLabel>()

    fun addStroke(a: Offset, b: Offset) {
        strokes += GeoStroke(a, b)
    }

    fun addCircle(center: Offset, radius: Float, steps: Int = 48) {
        var prev = Offset(center.x + radius, center.y)
        for (i in 1..steps) {
            val ang = (2.0 * PI * i / steps).toFloat()
            val next = Offset(center.x + radius * cos(ang), center.y + radius * sin(ang))
            addStroke(prev, next)
            prev = next
        }
    }

    fun addArc(center: Offset, radius: Float, startDeg: Float, sweepDeg: Float, steps: Int = 24) {
        val count = max(6, steps)
        var prevAngle = Math.toRadians(startDeg.toDouble())
        var prev = Offset(
            center.x + radius * cos(prevAngle).toFloat(),
            center.y + radius * sin(prevAngle).toFloat(),
        )
        for (i in 1..count) {
            val ang = Math.toRadians((startDeg + sweepDeg * i / count).toDouble())
            val next = Offset(
                center.x + radius * cos(ang).toFloat(),
                center.y + radius * sin(ang).toFloat(),
            )
            addStroke(prev, next)
            prev = next
        }
    }

    fun addOval(center: Offset, rx: Float, ry: Float, steps: Int = 40) {
        var prev = Offset(center.x + rx, center.y)
        for (i in 1..steps) {
            val ang = (2.0 * PI * i / steps).toFloat()
            val next = Offset(center.x + rx * cos(ang), center.y + ry * sin(ang))
            addStroke(prev, next)
            prev = next
        }
    }

    fun addPolyline(points: List<Offset>, closed: Boolean) {
        if (points.size < 2) return
        for (i in 0 until points.lastIndex) {
            addStroke(points[i], points[i + 1])
        }
        if (closed) addStroke(points.last(), points.first())
    }
}

private fun DrawScope.inkLine(
    color: Color,
    start: Offset,
    end: Offset,
    strokeWidth: Float,
    cap: StrokeCap = StrokeCap.Butt,
    pathEffect: PathEffect? = null,
) {
    drawLine(color, start, end, strokeWidth, cap, pathEffect)
    activeGeoScene?.addStroke(start, end)
}

private fun segmentHitsBox(a: Offset, b: Offset, box: FigureLabelBox, pad: Float): Boolean {
    val left = box.left - pad
    val top = box.top - pad
    val right = box.right + pad
    val bottom = box.bottom + pad
    if (max(a.x, b.x) < left || min(a.x, b.x) > right || max(a.y, b.y) < top || min(a.y, b.y) > bottom) {
        return false
    }
    fun inside(p: Offset) = p.x in left..right && p.y in top..bottom
    if (inside(a) || inside(b)) return true
    fun crosses(p1: Offset, p2: Offset, p3: Offset, p4: Offset): Boolean {
        val d = (p2.x - p1.x) * (p4.y - p3.y) - (p2.y - p1.y) * (p4.x - p3.x)
        if (abs(d) < 1e-5f) return false
        val t = ((p3.x - p1.x) * (p4.y - p3.y) - (p3.y - p1.y) * (p4.x - p3.x)) / d
        val u = ((p3.x - p1.x) * (p2.y - p1.y) - (p3.y - p1.y) * (p2.x - p1.x)) / d
        return t in 0f..1f && u in 0f..1f
    }
    val tl = Offset(left, top)
    val tr = Offset(right, top)
    val br = Offset(right, bottom)
    val bl = Offset(left, bottom)
    return crosses(a, b, tl, tr) || crosses(a, b, tr, br) || crosses(a, b, br, bl) || crosses(a, b, bl, tl)
}

private fun DrawScope.flushGeoLabels(scene: GeoScene) {
    val placed = mutableListOf<FigureLabelBox>()
    scene.labels.forEach { label ->
        val chosen = placeGeoLabel(label, scene.strokes, placed)
        drawLabel(label.text, chosen, label.color, label.align, GEO_LABEL_SIZE, halo = false, clamp = true)
        placed += measureFigureLabel(label.text, chosen, label.align, GEO_LABEL_SIZE)
    }
}

private fun labelStrokePad(): Float = GEO_LABEL_CLEARANCE

private fun DrawScope.placeGeoLabel(
    label: PendingGeoLabel,
    strokes: List<GeoStroke>,
    placed: List<FigureLabelBox>,
): Offset {
    val originBox = measureFigureLabel(label.text, label.at, label.align, GEO_LABEL_SIZE)
    val reach = max(originBox.right - originBox.left, originBox.bottom - originBox.top) + 36f
    val candidates = mutableListOf(label.at)
    val preferLen = hypot(label.prefer.x, label.prefer.y)
    val ux = if (preferLen > 0.1f) label.prefer.x / preferLen else 0f
    val uy = if (preferLen > 0.1f) label.prefer.y / preferLen else 0f
    if (label.segmentMid != null) {
        val mid = label.segmentMid
        val baseDist = hypot(label.at.x - mid.x, label.at.y - mid.y)
        candidates += Offset(mid.x - ux * baseDist, mid.y - uy * baseDist)
        if (preferLen > 0.1f) {
            var extra = 8f
            while (extra <= 32f) {
                candidates += Offset(label.at.x + ux * extra, label.at.y + uy * extra)
                candidates += Offset(mid.x - ux * (baseDist + extra), mid.y - uy * (baseDist + extra))
                extra += 8f
            }
        }
    } else if (preferLen > 0.1f) {
        var dist = 8f
        val maxPrefer = if (label.stayOnPrefer) reach + 48f else reach + 72f
        while (dist <= maxPrefer) {
            candidates += Offset(label.at.x + ux * dist, label.at.y + uy * dist)
            dist += 8f
        }
    }
    if (!label.stayOnPrefer && label.segmentMid == null) {
        var dist = 10f
        while (dist <= reach + 56f) {
            for (step in 0 until 16) {
                val ang = step * (PI / 8.0)
                candidates += Offset(
                    label.at.x + (dist * cos(ang)).toFloat(),
                    label.at.y + (dist * sin(ang)).toFloat(),
                )
            }
            dist += 10f
        }
    }
    val origin = clampFigureLabelAt(label.text, label.at, label.align, GEO_LABEL_SIZE, size.width, size.height)
    val originHitsStroke = strokes.any {
        segmentHitsBox(it.a, it.b, measureFigureLabel(label.text, origin, label.align, GEO_LABEL_SIZE), labelStrokePad())
    }
    var best = origin
    var bestHits = Int.MAX_VALUE
    var bestMove = Float.MAX_VALUE
    fun staysOutsideSide(at: Offset): Boolean {
        val a = label.sideA ?: return true
        val b = label.sideB ?: return true
        val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
        val len = hypot(label.prefer.x, label.prefer.y)
        if (len < 0.1f) return true
        return ((at.x - mid.x) * label.prefer.x + (at.y - mid.y) * label.prefer.y) / len > 8f
    }
    fun consider(candidate: Offset): Offset? {
        val clamped = clampFigureLabelAt(label.text, candidate, label.align, GEO_LABEL_SIZE, size.width, size.height)
        val box = measureFigureLabel(label.text, clamped, label.align, GEO_LABEL_SIZE)
        val strokeHits = strokes.count { segmentHitsBox(it.a, it.b, box, labelStrokePad()) }
        val labelHits = placed.count { box.overlaps(it, 4f) }
        val crossedStroke = label.segmentMid == null && !originHitsStroke && strokes.any { segmentCrossesSegment(origin, clamped, it.a, it.b) }
        val outside = staysOutsideSide(clamped)
        // A label must not cut a side.
        if (strokeHits == 0 && labelHits == 0 && !crossedStroke && outside) return clamped
        val hits = strokeHits + labelHits + (if (crossedStroke) 1 else 0) + (if (outside) 0 else 1)
        val move = hypot(clamped.x - origin.x, clamped.y - origin.y)
        if (hits < bestHits || (hits == bestHits && move < bestMove)) {
            best = clamped
            bestHits = hits
            bestMove = move
        }
        return null
    }
    candidates.forEach { candidate ->
        consider(candidate)?.let { return it }
    }
    if (label.segmentMid == null && preferLen > 0.1f) {
        var dist = reach + 80f
        while (dist <= reach + 160f) {
            consider(Offset(label.at.x + ux * dist, label.at.y + uy * dist))?.let { return it }
            dist += 8f
        }
    }
    return best
}

private fun segmentCrossesSegment(a: Offset, b: Offset, c: Offset, d: Offset): Boolean {
    val d1 = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
    val d2 = (b.x - a.x) * (d.y - a.y) - (b.y - a.y) * (d.x - a.x)
    val d3 = (d.x - c.x) * (a.y - c.y) - (d.y - c.y) * (a.x - c.x)
    val d4 = (d.x - c.x) * (b.y - c.y) - (d.y - c.y) * (b.x - c.x)
    return d1 * d2 < 0f && d3 * d4 < 0f
}

private data class GeoMap(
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

private data class PlaneBounds(
    val xMin: Double,
    val xMax: Double,
    val yMin: Double,
    val yMax: Double,
) {
    val xSpan: Double get() = (xMax - xMin).coerceAtLeast(1.0)
    val ySpan: Double get() = (yMax - yMin).coerceAtLeast(1.0)
}

private const val GEO_PAD_LEFT = 44f
private const val GEO_PAD_RIGHT = 44f
private const val GEO_PAD_TOP = 50f
private const val GEO_PAD_BOTTOM = 54f
private const val GEO_LABEL_SIZE = 32f
private const val GEO_LABEL_CLEARANCE = 8f
private const val SOLID_PAD_LEFT = 52f
private const val SOLID_PAD_RIGHT = 60f
private const val SOLID_PAD_TOP = 32f
private const val SOLID_PAD_BOTTOM = 48f
private const val SOLID_STACK_GAP = 56f
private const val SOLID_LABEL_ROOM = 44f
private const val SOLID_MAX_WIDTH_FRACTION = 0.72f

private fun planeBounds(shapes: List<GeometryShape>, tightY: Boolean = false): PlaneBounds {
    val xs = mutableListOf<Double>()
    val ys = mutableListOf<Double>()
    fun add(x: Double?, y: Double?) {
        if (x != null && y != null) {
            xs += x
            ys += y
        }
    }
    shapes.forEach { shape ->
        when (shape.kind) {
            "parallel-transversal", "crossing-lines", "pythagorean-square", "right-triangle" -> {
                xs += 0.0
                xs += 10.0
                ys += 0.0
                ys += 8.0
            }
            "circle", "sector", "arc" -> {
                val r = shape.radius ?: 1.0
                add((shape.x ?: 0.0) - r, (shape.y ?: 0.0) - r)
                add((shape.x ?: 0.0) + r, (shape.y ?: 0.0) + r)
            }
            "polygon" -> shape.vertices.forEach { add(it.x, it.y) }
            else -> {
                add(shape.x, shape.y)
                add(shape.x1, shape.y1)
                add(shape.x2, shape.y2)
                add(shape.x3, shape.y3)
            }
        }
    }
    if (xs.isEmpty()) {
        xs += 0.0
        xs += 10.0
        ys += 0.0
        ys += 8.0
    }
    var xMin = xs.min()
    var xMax = xs.max()
    var yMin = ys.min()
    var yMax = ys.max()
    if (xMax - xMin < 1.0) {
        xMin -= 0.5
        xMax += 0.5
    }
    if (yMax - yMin < 1.0) {
        yMin -= 0.5
        yMax += 0.5
    }
    val padX = (xMax - xMin) * if (tightY) 0.10 else 0.16
    val padY = (yMax - yMin) * if (tightY) 0.08 else 0.18
    return PlaneBounds(xMin - padX, xMax + padX, yMin - padY, yMax + padY)
}

@Composable
private fun planeCanvasHeight(shapes: List<GeometryShape>, width: Dp, tightY: Boolean): Dp {
    val density = LocalDensity.current
    val widthPx = with(density) { width.toPx() }.coerceAtLeast(1f)
    val bounds = planeBounds(shapes, tightY)
    val availW = (widthPx - GEO_PAD_LEFT - GEO_PAD_RIGHT).coerceAtLeast(1f)
    val scale = availW / bounds.xSpan.toFloat()
    val heightPx = scale * bounds.ySpan.toFloat() + GEO_PAD_TOP + GEO_PAD_BOTTOM
    return with(density) { heightPx.toDp() }.coerceAtLeast(148.dp)
}

private fun solidHalfWidth(kind: String): Float = when (kind) {
    "rectangular-prism" -> 1.15f / 2f + 0.55f
    "cylinder" -> 0.85f
    "cone" -> 0.90f
    "pyramid" -> 1.20f / 2f + 0.45f
    "sphere" -> 0.95f
    else -> 1f
}

private fun solidTop(kind: String): Float = when (kind) {
    "rectangular-prism" -> 0.85f / 2f + 0.55f
    "cylinder" -> 1.15f / 2f + 0.52f
    "cone" -> 0.85f
    "pyramid" -> 0.85f
    "sphere" -> 0.95f
    else -> 1f
}

private fun solidBottom(kind: String): Float = when (kind) {
    "rectangular-prism" -> 0.85f / 2f
    "cylinder" -> 1.15f / 2f + 0.52f
    "cone" -> 0.55f + 0.28f
    "pyramid" -> 0.45f
    "sphere" -> 0.95f
    else -> 1f
}

private fun solidBottomPx(shape: GeometryShape, scale: Float): Float {
    val drawn = solidBottom(shape.kind) * scale
    val labelRoom = if (shape.kind == "pyramid" && shape.labels.isNotEmpty()) SOLID_LABEL_ROOM else 0f
    return drawn + labelRoom
}

private fun solidDrawHeight(shape: GeometryShape, scale: Float): Float =
    solidTop(shape.kind) * scale + solidBottomPx(shape, scale)

private fun solidScale(shapes: List<GeometryShape>, widthPx: Float): Float {
    val maxHalfW = shapes.maxOf { solidHalfWidth(it.kind) }.coerceAtLeast(0.1f)
    val avail = min(widthPx - SOLID_PAD_LEFT - SOLID_PAD_RIGHT, widthPx * SOLID_MAX_WIDTH_FRACTION).coerceAtLeast(1f)
    return (avail / (maxHalfW * 2f)).coerceAtLeast(1f)
}

@Composable
private fun solidCanvasHeight(shapes: List<GeometryShape>, width: Dp): Dp {
    val density = LocalDensity.current
    val widthPx = with(density) { width.toPx() }.coerceAtLeast(1f)
    val scale = solidScale(shapes, widthPx)
    val drawH = shapes.sumOf { (solidDrawHeight(it, scale)).toDouble() }.toFloat()
    val gap = if (shapes.size > 1) SOLID_STACK_GAP * (shapes.size - 1) else 0f
    val heightPx = SOLID_PAD_TOP + SOLID_PAD_BOTTOM + drawH + gap
    return with(density) { heightPx.toDp() }
}

private fun DrawScope.drawSolidsTight(solids: List<GeometryShape>) {
    val scale = solidScale(solids, size.width)
    var y = SOLID_PAD_TOP
    solids.forEachIndexed { index, shape ->
        val top = solidTop(shape.kind) * scale
        val bot = solidBottomPx(shape, scale)
        drawSolid(shape, Offset(size.width / 2f, y + top), scale)
        y += top + bot
        if (index < solids.lastIndex) y += SOLID_STACK_GAP
    }
}

private fun DrawScope.geometryMap(shapes: List<GeometryShape>, tightY: Boolean = false): GeoMap {
    val bounds = planeBounds(shapes, tightY)
    val availW = size.width - GEO_PAD_LEFT - GEO_PAD_RIGHT
    val availH = size.height - GEO_PAD_TOP - GEO_PAD_BOTTOM
    val scale = min(availW / bounds.xSpan.toFloat(), availH / bounds.ySpan.toFloat())
    val plotW = scale * bounds.xSpan.toFloat()
    val plotH = scale * bounds.ySpan.toFloat()
    val left = GEO_PAD_LEFT + (availW - plotW) / 2f
    val top = GEO_PAD_TOP + (availH - plotH) / 2f
    return GeoMap(left, top, plotW, plotH, bounds.xMin, bounds.xMax, bounds.yMin, bounds.yMax)
}

private fun DrawScope.drawPlaneShape(shape: GeometryShape, map: GeoMap) {
    val color = colorNamed(shape.color, Navy)
    when (shape.kind) {
        "point" -> {
            val pos = map.toScreen(shape.x ?: 0.0, shape.y ?: 0.0)
            drawCircle(color, 7f, pos)
            drawCircle(Card, 3f, pos)
            shape.label?.let { drawGeoLabel(it, Offset(pos.x + 16f, pos.y - 16f), Ink, Paint.Align.LEFT, Offset(1f, -1f)) }
        }
        "segment" -> drawSegmentShape(shape, map, color, extendStart = false, extendEnd = false, arrowEnd = false)
        "ray" -> drawSegmentShape(shape, map, color, extendStart = false, extendEnd = true, arrowEnd = true)
        "line" -> drawSegmentShape(shape, map, color, extendStart = true, extendEnd = true, arrowEnd = true)
        "angle" -> drawAngleShape(shape, map, color)
        "polygon" -> drawPolygonShape(shape, map, color)
        "circle" -> drawCircleShape(shape, map, color)
        "sector" -> drawSectorShape(shape, map, color, fill = true)
        "arc" -> drawSectorShape(shape, map, color, fill = false)
        "label" -> {
            val pos = map.toScreen(shape.x ?: 0.0, shape.y ?: 0.0)
            shape.label?.let { drawGeoLabel(it, pos, colorNamed(shape.color, Ink)) }
        }
        "parallel-transversal" -> drawParallelTransversal(shape)
        "crossing-lines" -> drawCrossingLines(shape)
        "right-triangle" -> drawRightTrianglePreset(shape)
        "pythagorean-square" -> drawPythagoreanSquare(shape)
    }
}

private fun DrawScope.drawSegmentShape(
    shape: GeometryShape,
    map: GeoMap,
    color: Color,
    extendStart: Boolean,
    extendEnd: Boolean,
    arrowEnd: Boolean,
) {
    val a = map.toScreen(shape.x1 ?: 0.0, shape.y1 ?: 0.0)
    val b = map.toScreen(shape.x2 ?: 1.0, shape.y2 ?: 0.0)
    val start = if (extendStart) extendPoint(b, a, 42f) else a
    val end = if (extendEnd) extendPoint(a, b, 42f) else b
    val dash = if (shape.dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
    inkLine(color, start, end, 4f, StrokeCap.Round, dash)
    if (extendStart || shape.arrows) drawArrowHead(start, b, color)
    if (arrowEnd || shape.arrows) drawArrowHead(end, a, color)
    if (!extendStart) drawCircle(color, 6f, a)
    if (!extendEnd) drawCircle(color, 6f, b)
    if (shape.ticks > 0) drawTicks(a, b, shape.ticks, color)
    shape.label?.let {
        val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
        val n = normal(a, b)
        drawGeoLabel(it, Offset(mid.x + n.x * 26f, mid.y + n.y * 26f + 6f), Ink, prefer = n, stayOnPrefer = true)
    }
}

private fun DrawScope.drawAngleShape(shape: GeometryShape, map: GeoMap, color: Color) {
    val v = map.toScreen(shape.x ?: 0.0, shape.y ?: 0.0)
    val p1 = map.toScreen(shape.x1 ?: 1.0, shape.y1 ?: 0.0)
    val p2 = map.toScreen(shape.x2 ?: 0.0, shape.y2 ?: 1.0)
    if (shape.rays) {
        inkLine(color, v, extendPoint(v, p1, 8f), 4f, StrokeCap.Round)
        inkLine(color, v, extendPoint(v, p2, 8f), 4f, StrokeCap.Round)
        drawCircle(color, 6f, v)
    }
    if (shape.rightAngle) {
        drawRightAngleMark(v, p1, p2, Coral)
    } else {
        drawAngleArc(v, p1, p2, 28f, Coral)
    }
    val bis = bisector(v, p1, p2)
    val labelColor = colorNamed(shape.color, Coral)
    shape.measure?.let { drawGeoLabel(it, Offset(v.x + bis.x * 58f, v.y + bis.y * 58f + 8f), Coral, prefer = bis, stayOnPrefer = true) }
    shape.label?.let {
        val minDist = if (shape.measure != null) 86f else 82f
        val dist = angleLabelDistance(v, p1, p2, it, minDist)
        drawGeoLabel(it, Offset(v.x + bis.x * dist, v.y + bis.y * dist + 8f), labelColor, prefer = bis, stayOnPrefer = true)
    }
}

private fun DrawScope.angleLabelDistance(
    v: Offset,
    p1: Offset,
    p2: Offset,
    text: String,
    minDist: Float,
): Float {
    val bis = bisector(v, p1, p2)
    val ray1 = extendPoint(v, p1, 480f)
    val ray2 = extendPoint(v, p2, 480f)
    var dist = minDist
    repeat(18) {
        val at = Offset(v.x + bis.x * dist, v.y + bis.y * dist + 8f)
        val box = measureFigureLabel(text, at, Paint.Align.CENTER, 32f)
        val hitsSide = segmentHitsBox(v, ray1, box, 10f) || segmentHitsBox(v, ray2, box, 10f)
        if (!hitsSide) return dist + 8f
        dist += 14f
    }
    return dist
}

private fun DrawScope.drawGeoLabel(
    text: String,
    at: Offset,
    color: Color,
    align: Paint.Align = Paint.Align.CENTER,
    prefer: Offset = Offset.Zero,
    stayOnPrefer: Boolean = false,
    sideA: Offset? = null,
    sideB: Offset? = null,
    segmentMid: Offset? = null,
) {
    val scene = activeGeoScene
    if (scene != null) {
        scene.labels += PendingGeoLabel(text, at, color, align, prefer, stayOnPrefer, sideA, sideB, segmentMid)
    } else {
        drawLabel(text, at, color, align, 32f, halo = false, clamp = true)
    }
}

private fun DrawScope.drawPolygonShape(shape: GeometryShape, map: GeoMap, color: Color) {
    if (shape.vertices.size < 2) return
    val pts = shape.vertices.map { map.toScreen(it.x, it.y) }
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        pts.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    if (shape.fill) {
        drawPath(path, color.copy(alpha = 0.16f))
    }
    drawPath(path, color, style = Stroke(width = 4f, cap = StrokeCap.Round))
    activeGeoScene?.addPolyline(pts, closed = true)
    val centroid = Offset(pts.map { it.x }.average().toFloat(), pts.map { it.y }.average().toFloat())
    shape.vertices.forEachIndexed { index, vertex ->
        val pos = pts[index]
        drawCircle(color, 5.5f, pos)
        vertex.label?.let {
            val dir = Offset(pos.x - centroid.x, pos.y - centroid.y)
            val len = hypot(dir.x, dir.y).coerceAtLeast(1f)
            val outward = Offset(dir.x / len, dir.y / len)
            drawGeoLabel(it, Offset(pos.x + outward.x * 28f, pos.y + outward.y * 28f + 6f), Ink, prefer = outward)
        }
        if (shape.rightAngle && index == 0 && pts.size >= 3) {
            val prev = pts[(index - 1 + pts.size) % pts.size]
            val next = pts[(index + 1) % pts.size]
            drawRightAngleMark(pos, prev, next, Coral)
        }
    }
    shape.sideLabels.forEachIndexed { index, label ->
        if (label.isBlank() || index >= pts.size) return@forEachIndexed
        val a = pts[index]
        val b = pts[(index + 1) % pts.size]
        val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
        val n = outwardNormal(a, b, centroid)
        val box = measureFigureLabel(label, Offset.Zero, Paint.Align.CENTER, GEO_LABEL_SIZE)
        val dist = max(box.right - box.left, box.bottom - box.top) * 0.55f + 22f
        drawGeoLabel(label, Offset(mid.x + n.x * dist, mid.y + n.y * dist + 6f), Teal, prefer = n, sideA = a, sideB = b)
    }
}

private fun DrawScope.drawCircleShape(shape: GeometryShape, map: GeoMap, color: Color) {
    val c = map.toScreen(shape.x ?: 0.0, shape.y ?: 0.0)
    val edge = map.toScreen((shape.x ?: 0.0) + (shape.radius ?: 1.0), shape.y ?: 0.0)
    val r = hypot(edge.x - c.x, edge.y - c.y)
    drawCircle(color, r, c, style = Stroke(width = 4f))
    activeGeoScene?.addCircle(c, r)
    if (shape.showCenter) {
        drawCircle(color, 6f, c)
        drawGeoLabel("O", Offset(c.x - 26f, c.y - 20f), Ink, prefer = Offset(-1f, -1f))
    }
    if (shape.showDiameter) {
        val left = Offset(c.x - r, c.y)
        val right = Offset(c.x + r, c.y)
        inkLine(Teal, left, right, 3.5f, StrokeCap.Round)
        drawGeoLabel(shape.labels.getOrNull(1) ?: "diameter", Offset(c.x, c.y + 36f), Teal, prefer = Offset(0f, 1f))
    }
    if (shape.showRadius) {
        val end = Offset(c.x + r * 0.72f, c.y - r * 0.70f)
        inkLine(Coral, c, end, 3.5f, StrokeCap.Round)
        val mid = Offset((c.x + end.x) / 2f, (c.y + end.y) / 2f)
        val dir = unit(c, end)
        val perp = Offset(-dir.y, dir.x)
        val away = if (perp.y < 0f) perp else Offset(-perp.x, -perp.y)
        drawGeoLabel(
            shape.labels.getOrNull(0) ?: shape.label ?: "r",
            Offset(mid.x + away.x * 28f, mid.y + away.y * 28f + 6f),
            Coral,
            prefer = away,
        )
    } else {
        shape.label?.let { drawGeoLabel(it, Offset(c.x, c.y - r - 16f), Ink, prefer = Offset(0f, -1f)) }
    }
}

private fun DrawScope.drawSectorShape(shape: GeometryShape, map: GeoMap, color: Color, fill: Boolean) {
    val c = map.toScreen(shape.x ?: 0.0, shape.y ?: 0.0)
    val edge = map.toScreen((shape.x ?: 0.0) + (shape.radius ?: 1.0), shape.y ?: 0.0)
    val r = hypot(edge.x - c.x, edge.y - c.y)
    val start = -(shape.startDeg ?: 0.0).toFloat()
    val sweep = -(shape.sweepDeg ?: 60.0).toFloat()
    drawCircle(Muted, r, c, style = Stroke(width = 3f))
    activeGeoScene?.addCircle(c, r)
    activeGeoScene?.addArc(c, r, start, sweep)
    if (fill) {
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = start,
            sweepAngle = sweep,
            useCenter = true,
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(r * 2, r * 2),
        )
    }
    drawArc(
        color = color,
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2, r * 2),
        style = Stroke(width = 5f, cap = StrokeCap.Round),
    )
    val a1 = Math.toRadians((shape.startDeg ?: 0.0))
    val a2 = Math.toRadians((shape.startDeg ?: 0.0) + (shape.sweepDeg ?: 60.0))
    val p1 = Offset(c.x + (r * cos(a1)).toFloat(), c.y - (r * sin(a1)).toFloat())
    val p2 = Offset(c.x + (r * cos(a2)).toFloat(), c.y - (r * sin(a2)).toFloat())
    inkLine(color, c, p1, 3.5f, StrokeCap.Round)
    inkLine(color, c, p2, 3.5f, StrokeCap.Round)
    drawCircle(color, 6f, c)
    shape.measure?.let {
        val mid = Math.toRadians((shape.startDeg ?: 0.0) + (shape.sweepDeg ?: 60.0) / 2.0)
        val along = Offset(cos(mid).toFloat(), -sin(mid).toFloat())
        drawGeoLabel(it, Offset(c.x + (r * 0.42f * cos(mid)).toFloat(), c.y - (r * 0.42f * sin(mid)).toFloat() + 6f), Coral, prefer = along)
    }
    shape.label?.let { drawGeoLabel(it, Offset(c.x, c.y + r + 26f), Ink, prefer = Offset(0f, 1f)) }
}

private fun DrawScope.drawParallelTransversal(shape: GeometryShape) {
    val left = 36f
    val right = size.width - 36f
    val y1 = size.height * 0.32f
    val y2 = size.height * 0.68f
    val tTop = Offset(size.width * 0.38f, 18f)
    val tBot = Offset(size.width * 0.62f, size.height - 18f)
    inkLine(Navy, Offset(left, y1), Offset(right, y1), 4f, StrokeCap.Round)
    inkLine(Navy, Offset(left, y2), Offset(right, y2), 4f, StrokeCap.Round)
    inkLine(Teal, tTop, tBot, 4f, StrokeCap.Round)
    drawArrowHead(Offset(left, y1), Offset(right, y1), Navy)
    drawArrowHead(Offset(right, y1), Offset(left, y1), Navy)
    drawArrowHead(Offset(left, y2), Offset(right, y2), Navy)
    drawArrowHead(Offset(right, y2), Offset(left, y2), Navy)
    drawGeoLabel(shape.labels.getOrNull(0) ?: "l", Offset(left + 8f, y1 - 18f), Navy, Paint.Align.LEFT, Offset(0f, -1f))
    drawGeoLabel(shape.labels.getOrNull(1) ?: "m", Offset(left + 8f, y2 - 18f), Navy, Paint.Align.LEFT, Offset(0f, -1f))
    val showNumbers = shape.labels.getOrNull(2) != "plain"
    if (showNumbers) {
        val upper = intersection(tTop, tBot, Offset(left, y1), Offset(right, y1))
        val lower = intersection(tTop, tBot, Offset(left, y2), Offset(right, y2))
        val nums = listOf(
            upper to listOf(Offset(-46f, -34f), Offset(46f, -34f), Offset(50f, 40f), Offset(-50f, 40f)),
            lower to listOf(Offset(-46f, -34f), Offset(46f, -34f), Offset(50f, 40f), Offset(-50f, 40f)),
        )
        var n = 1
        nums.forEach { (cross, offsets) ->
            offsets.forEach { off ->
                val text = if (shape.givenIndex == n && !shape.given.isNullOrBlank()) {
                    "$n  ${shape.given}"
                } else {
                    n.toString()
                }
                drawGeoLabel(text, Offset(cross.x + off.x, cross.y + off.y), if (shape.givenIndex == n) Coral else Ink)
                n += 1
            }
        }
    }
}

private fun DrawScope.drawCrossingLines(shape: GeometryShape) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val a1 = Offset(28f, size.height * 0.28f)
    val a2 = Offset(size.width - 28f, size.height * 0.72f)
    val b1 = Offset(28f, size.height * 0.72f)
    val b2 = Offset(size.width - 28f, size.height * 0.28f)
    inkLine(Navy, a1, a2, 4f, StrokeCap.Round)
    inkLine(Teal, b1, b2, 4f, StrokeCap.Round)
    val labels = if (shape.labels.size >= 4) shape.labels else listOf("1", "2", "1", "2")
    // Two slanted lines make top, right, bottom, and left angles. Place each
    // label on the bisector of that opening so it sits inside the angle.
    val spots = listOf(
        Offset(c.x, c.y - 72f),
        Offset(c.x + 88f, c.y + 10f),
        Offset(c.x, c.y + 84f),
        Offset(c.x - 88f, c.y + 10f),
    )
    labels.take(4).forEachIndexed { index, label ->
        val text = if (shape.givenIndex == index + 1 && !shape.given.isNullOrBlank()) shape.given else label
        drawGeoLabel(text, spots[index], if (shape.givenIndex == index + 1) Coral else Ink)
    }
}

private fun DrawScope.drawRightTrianglePreset(shape: GeometryShape) {
    val legA = (shape.width ?: 3.0).toFloat()
    val legB = (shape.height ?: 4.0).toFloat()
    val scale = min((size.width - 120f) / max(legA, 1f), (size.height - 110f) / max(legB, 1f))
    val ox = (size.width - legA * scale) / 2f
    val oy = (size.height + legB * scale) / 2f - 8f
    val a = Offset(ox, oy)
    val b = Offset(ox + legA * scale, oy)
    val c = Offset(ox, oy - legB * scale)
    val path = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        close()
    }
    drawPath(path, Navy.copy(alpha = 0.12f))
    drawPath(path, Navy, style = Stroke(width = 4f, cap = StrokeCap.Round))
    activeGeoScene?.addPolyline(listOf(a, b, c), closed = true)
    drawRightAngleMark(a, b, c, Coral)
    val labels = shape.sideLabels.ifEmpty { shape.labels }
    val centroid = Offset((a.x + b.x + c.x) / 3f, (a.y + b.y + c.y) / 3f)
    fun placeSide(label: String, p: Offset, q: Offset, color: Color) {
        val mid = Offset((p.x + q.x) / 2f, (p.y + q.y) / 2f)
        val n = outwardNormal(p, q, centroid)
        val box = measureFigureLabel(label, Offset.Zero, Paint.Align.CENTER, GEO_LABEL_SIZE)
        val dist = max(box.right - box.left, box.bottom - box.top) * 0.55f + 22f
        drawGeoLabel(label, Offset(mid.x + n.x * dist, mid.y + n.y * dist + 6f), color, prefer = n, sideA = p, sideB = q)
    }
    labels.getOrNull(0)?.let { placeSide(it, a, b, Teal) }
    labels.getOrNull(1)?.let { placeSide(it, a, c, Teal) }
    labels.getOrNull(2)?.let { placeSide(it, b, c, Coral) }
    shape.label?.let { drawGeoLabel(it, Offset(size.width / 2f, 22f), Ink) }
}

private fun DrawScope.drawPythagoreanSquare(shape: GeometryShape) {
    val side = min(size.width, size.height) * 0.62f
    val left = (size.width - side) / 2f
    val top = (size.height - side) / 2f
    val a = (shape.width ?: 3.0).toFloat()
    val b = (shape.height ?: 4.0).toFloat()
    val t = a / (a + b)
    val p1 = Offset(left + side * t, top)
    val p2 = Offset(left + side, top + side * t)
    val p3 = Offset(left + side * (1 - t), top + side)
    val p4 = Offset(left, top + side * (1 - t))
    drawRect(Navy, Offset(left, top), Size(side, side), style = Stroke(width = 4f))
    activeGeoScene?.addPolyline(
        listOf(
            Offset(left, top),
            Offset(left + side, top),
            Offset(left + side, top + side),
            Offset(left, top + side),
        ),
        closed = true,
    )
    val inner = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }
    drawPath(inner, Teal.copy(alpha = 0.16f))
    drawPath(inner, Teal, style = Stroke(width = 3.5f))
    activeGeoScene?.addPolyline(listOf(p1, p2, p3, p4), closed = true)
    drawGeoLabel(shape.labels.getOrNull(0) ?: "a", Offset(left - 16f, top + side * t / 2f + 6f), Ink, Paint.Align.RIGHT, Offset(-1f, 0f))
    drawGeoLabel(shape.labels.getOrNull(1) ?: "b", Offset(left + side * t / 2f, top + side + 28f), Ink, prefer = Offset(0f, 1f))
    drawGeoLabel(shape.labels.getOrNull(2) ?: "c", Offset(size.width / 2f, size.height / 2f + 6f), Coral)
}

private fun DrawScope.drawSolid(shape: GeometryShape, center: Offset, scale: Float) {
    when (shape.kind) {
        "rectangular-prism" -> drawPrism(shape, center, scale)
        "cylinder" -> drawCylinder(shape, center, scale)
        "cone" -> drawCone(shape, center, scale)
        "pyramid" -> drawPyramid(shape, center, scale)
        "sphere" -> drawSphere(shape, center, scale)
    }
}

private fun DrawScope.drawPrism(shape: GeometryShape, center: Offset, scale: Float) {
    val w = scale * 1.15f
    val h = scale * 0.85f
    val d = scale * 0.55f
    val fl = Offset(center.x - w / 2f, center.y + h / 2f)
    val fr = Offset(center.x + w / 2f, center.y + h / 2f)
    val ftr = Offset(center.x + w / 2f, center.y - h / 2f)
    val ftl = Offset(center.x - w / 2f, center.y - h / 2f)
    val bl = Offset(fl.x + d, fl.y - d)
    val br = Offset(fr.x + d, fr.y - d)
    val btr = Offset(ftr.x + d, ftr.y - d)
    val btl = Offset(ftl.x + d, ftl.y - d)
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 7f))
    inkLine(Muted, fl, bl, 3f, pathEffect = dash)
    inkLine(Muted, bl, br, 3f, pathEffect = dash)
    inkLine(Muted, bl, btl, 3f, pathEffect = dash)
    drawRect(Navy.copy(alpha = 0.10f), Offset(ftl.x, ftl.y), Size(w, h))
    inkLine(Navy, fl, fr, 4f, StrokeCap.Round)
    inkLine(Navy, fr, ftr, 4f, StrokeCap.Round)
    inkLine(Navy, ftr, ftl, 4f, StrokeCap.Round)
    inkLine(Navy, ftl, fl, 4f, StrokeCap.Round)
    inkLine(Navy, fr, br, 4f, StrokeCap.Round)
    inkLine(Navy, ftr, btr, 4f, StrokeCap.Round)
    inkLine(Navy, ftl, btl, 4f, StrokeCap.Round)
    inkLine(Navy, br, btr, 4f, StrokeCap.Round)
    inkLine(Navy, btr, btl, 4f, StrokeCap.Round)
    shape.labels.getOrNull(0)?.let { drawGeoLabel(it, Offset((fl.x + fr.x) / 2f, fl.y + 28f), Teal, prefer = Offset(0f, 1f)) }
    shape.labels.getOrNull(1)?.let {
        val heightMid = Offset(br.x, (br.y + btr.y) / 2f)
        drawGeoLabel(it, Offset(heightMid.x + 28f, heightMid.y), Teal, prefer = Offset(1f, 0f), stayOnPrefer = true, segmentMid = heightMid)
    }
    shape.labels.getOrNull(2)?.let { drawGeoLabel(it, Offset((fr.x + br.x) / 2f + 16f, (fr.y + br.y) / 2f + 22f), Teal, prefer = Offset(1f, 1f)) }
    if (shape.showDiameter) {
        inkLine(Coral, fl, btr, 3f, StrokeCap.Round, dash)
        val mid = Offset((fl.x + btr.x) / 2f, (fl.y + btr.y) / 2f)
        val dir = unit(fl, btr)
        val perp = Offset(-dir.y, dir.x)
        val text = shape.label ?: "space diagonal"
        val box = measureFigureLabel(text, Offset.Zero, Paint.Align.CENTER, GEO_LABEL_SIZE)
        val dist = (box.right - box.left) / 2f * abs(perp.x) + (box.bottom - box.top) / 2f * abs(perp.y) + GEO_LABEL_CLEARANCE + 4f
        drawGeoLabel(text, Offset(mid.x + perp.x * dist, mid.y + perp.y * dist), Coral, prefer = perp, stayOnPrefer = true, segmentMid = mid)
    } else {
        shape.label?.let { drawGeoLabel(it, Offset(center.x, center.y - h / 2f - d - 14f), Ink, prefer = Offset(0f, -1f)) }
    }
}

private fun DrawScope.drawCylinder(shape: GeometryShape, center: Offset, scale: Float) {
    val rx = scale * 0.85f
    val ry = scale * 0.52f
    val h = scale * 1.15f
    val top = center.y - h / 2f
    val bot = center.y + h / 2f
    drawOval(Navy.copy(alpha = 0.10f), Offset(center.x - rx, top - ry), Size(rx * 2, ry * 2))
    drawOval(Navy, Offset(center.x - rx, top - ry), Size(rx * 2, ry * 2), style = Stroke(width = 4f))
    activeGeoScene?.addOval(Offset(center.x, top), rx, ry)
    inkLine(Navy, Offset(center.x - rx, top), Offset(center.x - rx, bot), 4f)
    inkLine(Navy, Offset(center.x + rx, top), Offset(center.x + rx, bot), 4f)
    drawArc(Navy, 0f, 180f, false, Offset(center.x - rx, bot - ry), Size(rx * 2, ry * 2), style = Stroke(width = 4f))
    drawArc(Muted, 180f, 180f, false, Offset(center.x - rx, bot - ry), Size(rx * 2, ry * 2), style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f))))
    activeGeoScene?.addOval(Offset(center.x, bot), rx, ry)
    val topCenter = Offset(center.x, top)
    val radiusEnd = Offset(center.x + rx, top)
    inkLine(Coral, topCenter, radiusEnd, 3.5f, StrokeCap.Round)
    drawCircle(Navy, 5f, topCenter)
    shape.labels.getOrNull(0)?.let {
        val radiusMid = Offset(center.x + rx / 2f, top)
        val box = measureFigureLabel(it, Offset.Zero, Paint.Align.CENTER, GEO_LABEL_SIZE)
        val dist = max((box.bottom - box.top) * 0.55f + GEO_LABEL_CLEARANCE, 22f)
        drawGeoLabel(it, Offset(radiusMid.x, radiusMid.y - dist), Coral, prefer = Offset(0f, -1f), stayOnPrefer = true, segmentMid = radiusMid)
    }
    shape.labels.getOrNull(1)?.let {
        val heightMid = Offset(center.x + rx, center.y)
        drawGeoLabel(it, Offset(heightMid.x + 28f, heightMid.y), Teal, prefer = Offset(1f, 0f), stayOnPrefer = true, segmentMid = heightMid)
    }
    shape.label?.let { drawGeoLabel(it, Offset(center.x, top - ry - 18f), Ink, prefer = Offset(0f, -1f)) }
}

private fun DrawScope.drawCone(shape: GeometryShape, center: Offset, scale: Float) {
    val rx = scale * 0.9f
    val ry = scale * 0.28f
    val apex = Offset(center.x, center.y - scale * 0.85f)
    val base = Offset(center.x, center.y + scale * 0.55f)
    inkLine(Navy, apex, Offset(center.x - rx, base.y), 4f, StrokeCap.Round)
    inkLine(Navy, apex, Offset(center.x + rx, base.y), 4f, StrokeCap.Round)
    drawOval(Navy, Offset(center.x - rx, base.y - ry), Size(rx * 2, ry * 2), style = Stroke(width = 4f))
    activeGeoScene?.addOval(base, rx, ry)
    inkLine(Coral, apex, base, 3f, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(8f, 7f)))
    inkLine(Teal, base, Offset(center.x + rx, base.y), 3f, StrokeCap.Round)
    drawRightAngleMark(base, apex, Offset(center.x + rx, base.y), Coral)
    shape.labels.getOrNull(0)?.let { drawGeoLabel(it, Offset(center.x + rx / 2f, base.y + 28f), Teal, prefer = Offset(0f, 1f)) }
    shape.labels.getOrNull(1)?.let {
        val heightMid = Offset(center.x, (apex.y + base.y) / 2f)
        drawGeoLabel(it, Offset(heightMid.x - 28f, heightMid.y), Coral, prefer = Offset(-1f, 0f), stayOnPrefer = true, segmentMid = heightMid)
    }
    val slantEnd = Offset(center.x + rx, base.y)
    val slantMid = Offset((apex.x + slantEnd.x) / 2f, (apex.y + slantEnd.y) / 2f)
    val slantDir = unit(apex, slantEnd)
    val slantAway = Offset(-slantDir.y, slantDir.x).let { if (it.x >= 0f) it else Offset(-it.x, -it.y) }
    shape.labels.getOrNull(2)?.let { drawGeoLabel(it, Offset(slantMid.x + slantAway.x * 26f, slantMid.y + slantAway.y * 26f), Ink, prefer = slantAway) }
    shape.label?.let { drawGeoLabel(it, Offset(center.x, apex.y - 18f), Ink, prefer = Offset(0f, -1f)) }
}

private fun DrawScope.drawPyramid(shape: GeometryShape, center: Offset, scale: Float) {
    val w = scale * 1.2f
    val d = scale * 0.45f
    val baseShift = d / 2f
    val apex = Offset(center.x, center.y - scale * 0.85f)
    val fl = Offset(center.x - w / 2f - baseShift, center.y + scale * 0.45f)
    val fr = Offset(center.x + w / 2f - baseShift, center.y + scale * 0.45f)
    val br = Offset(fr.x + d, fr.y - d)
    val bl = Offset(fl.x + d, fl.y - d)
    val baseCenter = Offset(center.x, (fl.y + br.y) / 2f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 7f))
    inkLine(Muted, fl, bl, 3f, pathEffect = dash)
    inkLine(Muted, bl, br, 3f, pathEffect = dash)
    inkLine(Muted, apex, bl, 3f, pathEffect = dash)
    inkLine(Navy, fl, fr, 4f, StrokeCap.Round)
    inkLine(Navy, fr, br, 4f, StrokeCap.Round)
    inkLine(Navy, apex, fl, 4f, StrokeCap.Round)
    inkLine(Navy, apex, fr, 4f, StrokeCap.Round)
    inkLine(Navy, apex, br, 4f, StrokeCap.Round)
    inkLine(Coral, apex, baseCenter, 3f, StrokeCap.Round, dash)
    shape.labels.getOrNull(0)?.let { drawGeoLabel(it, Offset((fl.x + fr.x) / 2f, fl.y + 28f), Teal, prefer = Offset(0f, 1f)) }
    shape.labels.getOrNull(1)?.let {
        val heightMid = Offset(center.x, (apex.y + baseCenter.y) / 2f)
        drawGeoLabel(it, Offset(heightMid.x + 28f, heightMid.y), Coral, prefer = Offset(1f, 0f), stayOnPrefer = true, segmentMid = heightMid)
    }
    shape.label?.let { drawGeoLabel(it, Offset(center.x, apex.y - 18f), Ink, prefer = Offset(0f, -1f)) }
}

private fun DrawScope.drawSphere(shape: GeometryShape, center: Offset, scale: Float) {
    val r = scale * 0.95f
    drawCircle(Navy.copy(alpha = 0.10f), r, center)
    drawCircle(Navy, r, center, style = Stroke(width = 4f))
    activeGeoScene?.addCircle(center, r)
    drawOval(Muted, Offset(center.x - r, center.y - r * 0.28f), Size(r * 2, r * 0.56f), style = Stroke(width = 3f))
    activeGeoScene?.addOval(center, r, r * 0.28f)
    inkLine(Coral, center, Offset(center.x + r, center.y), 3.5f, StrokeCap.Round)
    drawCircle(Navy, 5f, center)
    shape.labels.getOrNull(0)?.let {
        val radiusMid = Offset(center.x + r / 2f, center.y)
        val box = measureFigureLabel(it, Offset.Zero, Paint.Align.CENTER, GEO_LABEL_SIZE)
        val dist = max((box.bottom - box.top) * 0.55f + GEO_LABEL_CLEARANCE, 22f)
        drawGeoLabel(it, Offset(radiusMid.x, radiusMid.y - dist), Coral, prefer = Offset(0f, -1f), stayOnPrefer = true, segmentMid = radiusMid)
    }
    shape.label?.let { drawGeoLabel(it, Offset(center.x, center.y - r - 18f), Ink, prefer = Offset(0f, -1f)) }
}

private fun DrawScope.drawArrowHead(tip: Offset, from: Offset, color: Color) {
    val dx = tip.x - from.x
    val dy = tip.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux
    val left = Offset(tip.x - ux * 16f + px * 8f, tip.y - uy * 16f + py * 8f)
    val right = Offset(tip.x - ux * 16f - px * 8f, tip.y - uy * 16f - py * 8f)
    inkLine(color, tip, left, 4f, StrokeCap.Round)
    inkLine(color, tip, right, 4f, StrokeCap.Round)
}

private fun DrawScope.drawTicks(a: Offset, b: Offset, count: Int, color: Color) {
    val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
    val n = normal(a, b)
    val dir = Offset(b.x - a.x, b.y - a.y)
    val len = hypot(dir.x, dir.y).coerceAtLeast(1f)
    val ux = dir.x / len
    val uy = dir.y / len
    val start = -(count - 1) * 5f
    for (i in 0 until count) {
        val shift = start + i * 10f
        val c = Offset(mid.x + ux * shift, mid.y + uy * shift)
        inkLine(color, Offset(c.x - n.x * 8f, c.y - n.y * 8f), Offset(c.x + n.x * 8f, c.y + n.y * 8f), 3f)
    }
}

private fun DrawScope.drawRightAngleMark(v: Offset, p1: Offset, p2: Offset, color: Color) {
    val u1 = unit(v, p1)
    val u2 = unit(v, p2)
    val s = 16f
    val a = Offset(v.x + u1.x * s, v.y + u1.y * s)
    val b = Offset(v.x + (u1.x + u2.x) * s, v.y + (u1.y + u2.y) * s)
    val c = Offset(v.x + u2.x * s, v.y + u2.y * s)
    inkLine(color, a, b, 3f)
    inkLine(color, b, c, 3f)
}

private fun DrawScope.drawAngleArc(v: Offset, p1: Offset, p2: Offset, radius: Float, color: Color) {
    val a1 = atan2(p1.y - v.y, p1.x - v.x)
    var a2 = atan2(p2.y - v.y, p2.x - v.x)
    var sweep = a2 - a1
    while (sweep <= -PI) sweep += (2 * PI).toFloat()
    while (sweep > PI) sweep -= (2 * PI).toFloat()
    val startAngle = Math.toDegrees(a1.toDouble()).toFloat()
    val sweepAngle = Math.toDegrees(sweep.toDouble()).toFloat()
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(v.x - radius, v.y - radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(width = 3f),
    )
    activeGeoScene?.addArc(v, radius, startAngle, sweepAngle)
}

private fun extendPoint(from: Offset, through: Offset, extra: Float): Offset {
    val dx = through.x - from.x
    val dy = through.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    return Offset(through.x + dx / len * extra, through.y + dy / len * extra)
}

private fun normal(a: Offset, b: Offset): Offset {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    return Offset(-dy / len, dx / len)
}

private fun outwardNormal(a: Offset, b: Offset, centroid: Offset): Offset {
    val n = normal(a, b)
    val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
    val toCenter = Offset(centroid.x - mid.x, centroid.y - mid.y)
    return if (n.x * toCenter.x + n.y * toCenter.y > 0) Offset(-n.x, -n.y) else n
}

private fun unit(from: Offset, to: Offset): Offset {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    return Offset(dx / len, dy / len)
}

private fun bisector(v: Offset, p1: Offset, p2: Offset): Offset {
    val u1 = unit(v, p1)
    val u2 = unit(v, p2)
    val bx = u1.x + u2.x
    val by = u1.y + u2.y
    val len = hypot(bx, by)
    return if (len < 0.15f) Offset(-u1.y, u1.x) else Offset(bx / len, by / len)
}

private fun intersection(a1: Offset, a2: Offset, b1: Offset, b2: Offset): Offset {
    val d = (a1.x - a2.x) * (b1.y - b2.y) - (a1.y - a2.y) * (b1.x - b2.x)
    if (abs(d) < 1e-4f) return Offset((a1.x + a2.x) / 2f, (a1.y + a2.y) / 2f)
    val t = ((a1.x - b1.x) * (b1.y - b2.y) - (a1.y - b1.y) * (b1.x - b2.x)) / d
    return Offset(a1.x + t * (a2.x - a1.x), a1.y + t * (a2.y - a1.y))
}
