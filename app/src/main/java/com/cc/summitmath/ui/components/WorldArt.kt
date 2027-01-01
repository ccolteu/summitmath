package com.cc.summitmath.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.max
import com.cc.summitmath.ui.theme.Card
import com.cc.summitmath.ui.theme.Line
import com.cc.summitmath.ui.theme.Muted

fun worldTitle(unitId: String): String = when (unitId) {
    "number-sense" -> "Numbers World"
    "fractions-decimals" -> "Fractions World"
    "integers" -> "Integers World"
    "ratios-percent" -> "Ratios World"
    "exponents" -> "Exponents World"
    "algebra" -> "Algebra World"
    "geometry" -> "Geometry World"
    "data-probability" -> "Data World"
    else -> "Math World"
}

@Composable
fun ChallengeBanner(
    modifier: Modifier = Modifier,
    height: Int = 108,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        drawChallengeScene()
    }
}

@Composable
fun TodayBanner(
    modifier: Modifier = Modifier,
    height: Int = 108,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        drawTodayScene()
    }
}

@Composable
fun WeekBanner(
    modifier: Modifier = Modifier,
    height: Int = 108,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        drawWeekScene()
    }
}

@Composable
fun WarmupBanner(
    modifier: Modifier = Modifier,
    height: Int = 108,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        drawWarmupScene()
    }
}

@Composable
fun QuizBanner(
    modifier: Modifier = Modifier,
    height: Int = 108,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        drawQuizScene()
    }
}

@Composable
fun MathWorldBanner(
    modifier: Modifier = Modifier,
    height: Int = 132,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        drawMathWorldScene()
    }
}

@Composable
fun WorldBanner(
    unitId: String,
    modifier: Modifier = Modifier,
    height: Int = 156,
    rounded: Boolean = true,
) {
    val look = unitLook(unitId)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .then(if (rounded) Modifier.clip(RoundedCornerShape(22.dp)) else Modifier),
    ) {
        drawWorldScene(unitId, look.color, look.soft)
    }
}

@Composable
fun WorldMapStop(
    unitId: String,
    title: String,
    subtitle: String,
    progress: Float,
    done: Boolean,
    here: Boolean,
    alignEnd: Boolean,
    grades: List<Int>,
    onClick: () -> Unit,
) {
    val look = unitLook(unitId)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(22.dp))
                .background(Card)
                .border(if (here) 2.dp else 1.dp, if (here) look.color else Line, RoundedCornerShape(22.dp))
                .clickable(onClick = onClick),
        ) {
            WorldBanner(unitId = unitId, height = 112, rounded = false)
            Column(Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        color = look.color,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (done) {
                        Text("Cleared", color = look.color, style = MaterialTheme.typography.labelLarge)
                    } else if (here) {
                        Text("You are here", color = look.color, style = MaterialTheme.typography.labelLarge)
                    }
                }
                SpacerH(4)
                Text(subtitle, color = Muted)
                if (grades.isNotEmpty()) {
                    SpacerH(8)
                    GradeChip(grades)
                }
                SpacerH(10)
                ProgressBar(progress, color = look.color)
            }
        }
    }
}

@Composable
fun WorldPathJoin(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(color.copy(alpha = 0.45f)),
        )
    }
}

@Composable
fun SkillPath(
    worlds: List<SkillWorld>,
    onOpenLesson: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        worlds.forEach { world ->
            val look = unitLook(world.unitId)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(world.title, color = look.color, style = MaterialTheme.typography.titleMedium)
                SkillWorldTrail(
                    lessons = world.lessons,
                    look = look,
                    onOpenLesson = onOpenLesson,
                )
            }
        }
    }
}

@Composable
private fun SkillWorldTrail(
    lessons: List<SkillLesson>,
    look: UnitLook,
    onOpenLesson: (String) -> Unit,
) {
    val readyId = lessons.firstOrNull { !it.done }?.id
    val node = 36.dp
    val gapX = 18.dp
    val gapY = 20.dp
    val pad = 7.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = max(1, ((maxWidth - pad * 2 + gapX) / (node + gapX)).toInt())
        val rows = if (lessons.isEmpty()) 0 else (lessons.size + cols - 1) / cols
        val trailHeight = if (rows == 0) 0.dp else pad * 2 + node * rows + gapY * (rows - 1)
        Box(
            Modifier
                .fillMaxWidth()
                .height(trailHeight),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val nodePx = node.toPx()
                val gapXPx = gapX.toPx()
                val gapYPx = gapY.toPx()
                val padPx = pad.toPx()
                fun center(index: Int): Offset {
                    val col = index % cols
                    val row = index / cols
                    return Offset(
                        padPx + col * (nodePx + gapXPx) + nodePx / 2f,
                        padPx + row * (nodePx + gapYPx) + nodePx / 2f,
                    )
                }
                for (index in 0 until lessons.lastIndex) {
                    val from = center(index)
                    val to = center(index + 1)
                    val lit = lessons[index].done
                    val color = if (lit) look.color else look.color.copy(alpha = 0.28f)
                    val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    if (index / cols == (index + 1) / cols) {
                        drawLine(color, from, to, strokeWidth = stroke.width, cap = StrokeCap.Round)
                    } else {
                        val midY = (from.y + to.y) / 2f
                        val path = Path().apply {
                            moveTo(from.x, from.y)
                            lineTo(from.x, midY)
                            lineTo(to.x, midY)
                            lineTo(to.x, to.y)
                        }
                        drawPath(path, color, style = stroke)
                    }
                }
                lessons.forEachIndexed { index, lesson ->
                    if (lesson.id == readyId) {
                        val c = center(index)
                        drawCircle(look.color.copy(alpha = 0.20f), radius = nodePx / 2f + 6.dp.toPx(), center = c)
                        drawCircle(
                            look.color.copy(alpha = 0.55f),
                            radius = nodePx / 2f + 3.dp.toPx(),
                            center = c,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
            }
            lessons.forEachIndexed { index, lesson ->
                val col = index % cols
                val row = index / cols
                val ready = lesson.id == readyId
                Box(
                    modifier = Modifier
                        .offset(x = pad + (node + gapX) * col, y = pad + (node + gapY) * row)
                        .size(node)
                        .clip(CircleShape)
                        .background(if (lesson.done) look.color else look.soft)
                        .then(if (ready) Modifier.border(2.dp, look.color, CircleShape) else Modifier)
                        .clickable { onOpenLesson(lesson.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        lesson.number.toString(),
                        color = if (lesson.done) Color.White else look.color,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

data class SkillWorld(
    val unitId: String,
    val title: String,
    val lessons: List<SkillLesson>,
)

data class SkillLesson(
    val id: String,
    val number: Int,
    val done: Boolean,
)

private fun DrawScope.drawChallengeScene() {
    drawRect(Color(0xFFFBEADF))
    drawCircle(Color.White.copy(alpha = 0.70f), radius = size.minDimension * 0.18f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    drawCircle(Color(0xFFF8F0D8), radius = size.minDimension * 0.11f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    val farHill = Path().apply {
        moveTo(0f, size.height * 0.64f)
        quadraticTo(size.width * 0.26f, size.height * 0.42f, size.width * 0.52f, size.height * 0.62f)
        quadraticTo(size.width * 0.76f, size.height * 0.80f, size.width, size.height * 0.54f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(farHill, Color(0xFFE07A3D).copy(alpha = 0.55f))
    val nearHill = Path().apply {
        moveTo(0f, size.height * 0.80f)
        quadraticTo(size.width * 0.32f, size.height * 0.60f, size.width * 0.60f, size.height * 0.82f)
        quadraticTo(size.width * 0.82f, size.height * 0.98f, size.width, size.height * 0.72f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(nearHill, Color(0xFF1F4E79))

    val clock = Offset(size.width * 0.30f, size.height * 0.46f)
    val radius = size.minDimension * 0.26f
    drawCircle(Color.White, radius + 6f, clock)
    drawCircle(Color(0xFF1F4E79), radius, clock, style = Stroke(6f))
    drawRoundRect(
        Color(0xFF1F4E79),
        topLeft = Offset(clock.x - 10f, clock.y - radius - 16f),
        size = Size(20f, 16f),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawLine(Color(0xFFE07A3D), clock, Offset(clock.x, clock.y - radius * 0.55f), 6f, StrokeCap.Round)
    drawLine(Color(0xFF1F4E79), clock, Offset(clock.x + radius * 0.42f, clock.y + radius * 0.18f), 5f, StrokeCap.Round)
    drawCircle(Color(0xFFE07A3D), 6f, clock)

    val flagX = size.width * 0.62f
    val flagTop = size.height * 0.22f
    drawLine(Color(0xFF1F4E79), Offset(flagX, flagTop), Offset(flagX, size.height * 0.70f), 6f, StrokeCap.Round)
    val flag = Path().apply {
        moveTo(flagX, flagTop)
        lineTo(flagX + size.width * 0.18f, flagTop + size.height * 0.10f)
        lineTo(flagX, flagTop + size.height * 0.20f)
        close()
    }
    drawPath(flag, Color.White)
    drawPath(flag, Color(0xFFE07A3D), style = Stroke(4f))
    drawCircle(Color(0xFFF8F0D8), 7f, Offset(flagX + size.width * 0.07f, flagTop + size.height * 0.10f))
}

private fun DrawScope.drawTodayScene() {
    drawRect(Color(0xFFE5F4EF))
    drawCircle(Color.White.copy(alpha = 0.70f), radius = size.minDimension * 0.18f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    drawCircle(Color(0xFFF8F0D8), radius = size.minDimension * 0.11f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    val farHill = Path().apply {
        moveTo(0f, size.height * 0.64f)
        quadraticTo(size.width * 0.26f, size.height * 0.42f, size.width * 0.52f, size.height * 0.62f)
        quadraticTo(size.width * 0.76f, size.height * 0.80f, size.width, size.height * 0.54f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(farHill, Color(0xFF1F8A70).copy(alpha = 0.55f))
    val nearHill = Path().apply {
        moveTo(0f, size.height * 0.80f)
        quadraticTo(size.width * 0.32f, size.height * 0.60f, size.width * 0.60f, size.height * 0.82f)
        quadraticTo(size.width * 0.82f, size.height * 0.98f, size.width, size.height * 0.72f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(nearHill, Color(0xFF1F4E79))

    val target = Offset(size.width * 0.30f, size.height * 0.46f)
    val radius = size.minDimension * 0.26f
    drawCircle(Color.White, radius + 6f, target)
    drawCircle(Color(0xFF1F8A70), radius, target)
    drawCircle(Color.White, radius * 0.68f, target)
    drawCircle(Color(0xFFE07A3D), radius * 0.40f, target)
    drawCircle(Color.White, radius * 0.16f, target)

    val flameX = size.width * 0.64f
    val flameTop = size.height * 0.18f
    val flame = Path().apply {
        moveTo(flameX, flameTop)
        cubicTo(
            flameX + size.width * 0.10f,
            flameTop + size.height * 0.16f,
            flameX + size.width * 0.09f,
            size.height * 0.62f,
            flameX,
            size.height * 0.70f,
        )
        cubicTo(
            flameX - size.width * 0.09f,
            size.height * 0.62f,
            flameX - size.width * 0.10f,
            flameTop + size.height * 0.16f,
            flameX,
            flameTop,
        )
        close()
    }
    drawPath(flame, Color(0xFFE07A3D))
    val inner = Path().apply {
        moveTo(flameX, flameTop + size.height * 0.18f)
        cubicTo(
            flameX + size.width * 0.05f,
            flameTop + size.height * 0.28f,
            flameX + size.width * 0.04f,
            size.height * 0.60f,
            flameX,
            size.height * 0.64f,
        )
        cubicTo(
            flameX - size.width * 0.04f,
            size.height * 0.60f,
            flameX - size.width * 0.05f,
            flameTop + size.height * 0.28f,
            flameX,
            flameTop + size.height * 0.18f,
        )
        close()
    }
    drawPath(inner, Color(0xFFF8F0D8))
}

private fun DrawScope.drawWeekScene() {
    drawRect(Color(0xFFE7EEF5))
    drawCircle(Color.White.copy(alpha = 0.70f), radius = size.minDimension * 0.18f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    drawCircle(Color(0xFFF8F0D8), radius = size.minDimension * 0.11f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    val farHill = Path().apply {
        moveTo(0f, size.height * 0.64f)
        quadraticTo(size.width * 0.26f, size.height * 0.42f, size.width * 0.52f, size.height * 0.62f)
        quadraticTo(size.width * 0.76f, size.height * 0.80f, size.width, size.height * 0.54f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(farHill, Color(0xFF2B6CB0).copy(alpha = 0.45f))
    val nearHill = Path().apply {
        moveTo(0f, size.height * 0.80f)
        quadraticTo(size.width * 0.32f, size.height * 0.60f, size.width * 0.60f, size.height * 0.82f)
        quadraticTo(size.width * 0.82f, size.height * 0.98f, size.width, size.height * 0.72f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(nearHill, Color(0xFF1F4E79))

    val trail = Path().apply {
        moveTo(size.width * 0.10f, size.height * 0.52f)
        quadraticTo(size.width * 0.28f, size.height * 0.30f, size.width * 0.46f, size.height * 0.50f)
        quadraticTo(size.width * 0.64f, size.height * 0.70f, size.width * 0.90f, size.height * 0.42f)
    }
    drawPath(trail, Color.White.copy(alpha = 0.90f), style = Stroke(width = 8f, cap = StrokeCap.Round))
    val stops = listOf(
        0.12f to 0.50f,
        0.24f to 0.41f,
        0.36f to 0.42f,
        0.48f to 0.52f,
        0.60f to 0.58f,
        0.74f to 0.55f,
        0.88f to 0.44f,
    )
    stops.forEach { (x, y) ->
        val center = Offset(size.width * x, size.height * y)
        drawCircle(Color.White, 13f, center)
        drawCircle(Color(0xFF1F8A70), 9f, center)
    }
}

private fun DrawScope.drawWarmupScene() {
    drawRect(Color(0xFFF8F0D8))
    drawCircle(Color.White.copy(alpha = 0.70f), radius = size.minDimension * 0.18f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    drawCircle(Color(0xFFFFF6D8), radius = size.minDimension * 0.11f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    val farHill = Path().apply {
        moveTo(0f, size.height * 0.64f)
        quadraticTo(size.width * 0.26f, size.height * 0.42f, size.width * 0.52f, size.height * 0.62f)
        quadraticTo(size.width * 0.76f, size.height * 0.80f, size.width, size.height * 0.54f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(farHill, Color(0xFFE07A3D).copy(alpha = 0.45f))
    val nearHill = Path().apply {
        moveTo(0f, size.height * 0.80f)
        quadraticTo(size.width * 0.32f, size.height * 0.60f, size.width * 0.60f, size.height * 0.82f)
        quadraticTo(size.width * 0.82f, size.height * 0.98f, size.width, size.height * 0.72f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(nearHill, Color(0xFF1F4E79))

    val cardW = size.width * 0.16f
    val cardH = size.height * 0.42f
    listOf(
        Triple(0.16f, 0.28f, Color(0xFFE07A3D)),
        Triple(0.30f, 0.22f, Color(0xFF1F8A70)),
        Triple(0.44f, 0.28f, Color(0xFF1F4E79)),
    ).forEach { (x, y, color) ->
        drawRoundRect(
            Color.White,
            topLeft = Offset(size.width * x, size.height * y),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10f, 10f),
        )
        drawRoundRect(
            color,
            topLeft = Offset(size.width * x, size.height * y),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(4f),
        )
        drawCircle(color, 7f, Offset(size.width * x + cardW * 0.50f, size.height * y + cardH * 0.38f))
        drawRoundRect(
            color.copy(alpha = 0.35f),
            topLeft = Offset(size.width * x + cardW * 0.22f, size.height * y + cardH * 0.62f),
            size = Size(cardW * 0.56f, 7f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }
}

private fun DrawScope.drawQuizScene() {
    drawRect(Color(0xFFEDE7F5))
    drawCircle(Color.White.copy(alpha = 0.70f), radius = size.minDimension * 0.18f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    drawCircle(Color(0xFFF8F0D8), radius = size.minDimension * 0.11f, center = Offset(size.width * 0.86f, size.height * 0.22f))
    val farHill = Path().apply {
        moveTo(0f, size.height * 0.64f)
        quadraticTo(size.width * 0.26f, size.height * 0.42f, size.width * 0.52f, size.height * 0.62f)
        quadraticTo(size.width * 0.76f, size.height * 0.80f, size.width, size.height * 0.54f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(farHill, Color(0xFF6B4C9A).copy(alpha = 0.45f))
    val nearHill = Path().apply {
        moveTo(0f, size.height * 0.80f)
        quadraticTo(size.width * 0.32f, size.height * 0.60f, size.width * 0.60f, size.height * 0.82f)
        quadraticTo(size.width * 0.82f, size.height * 0.98f, size.width, size.height * 0.72f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(nearHill, Color(0xFF1F4E79))

    val board = Offset(size.width * 0.18f, size.height * 0.18f)
    val boardW = size.width * 0.34f
    val boardH = size.height * 0.58f
    drawRoundRect(Color.White, board, Size(boardW, boardH), CornerRadius(12f, 12f))
    drawRoundRect(Color(0xFF6B4C9A), board, Size(boardW, boardH), CornerRadius(12f, 12f), style = Stroke(4f))
    drawRoundRect(
        Color(0xFF6B4C9A),
        topLeft = Offset(board.x + boardW * 0.32f, board.y - 8f),
        size = Size(boardW * 0.36f, 16f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    listOf(0.28f, 0.48f, 0.68f).forEachIndexed { index, y ->
        val cy = board.y + boardH * y
        drawCircle(if (index < 2) Color(0xFF1F8A70) else Color(0xFFD5DCE6), 8f, Offset(board.x + boardW * 0.22f, cy))
        drawRoundRect(
            Color(0xFF6B4C9A).copy(alpha = 0.28f),
            topLeft = Offset(board.x + boardW * 0.36f, cy - 4f),
            size = Size(boardW * 0.46f, 8f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }

    val pencilX = size.width * 0.64f
    drawRoundRect(
        Color(0xFFE07A3D),
        topLeft = Offset(pencilX, size.height * 0.22f),
        size = Size(18f, size.height * 0.42f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    val tip = Path().apply {
        moveTo(pencilX, size.height * 0.64f)
        lineTo(pencilX + 9f, size.height * 0.74f)
        lineTo(pencilX + 18f, size.height * 0.64f)
        close()
    }
    drawPath(tip, Color(0xFFF8F0D8))
    drawRect(Color(0xFF1F4E79), Offset(pencilX, size.height * 0.22f), Size(18f, 12f))
}

private fun DrawScope.drawMathWorldScene() {
    drawRect(Color(0xFFE7EEF5))
    drawCircle(Color.White.copy(alpha = 0.70f), radius = size.minDimension * 0.18f, center = Offset(size.width * 0.84f, size.height * 0.24f))
    drawCircle(Color(0xFFF8F0D8), radius = size.minDimension * 0.11f, center = Offset(size.width * 0.84f, size.height * 0.24f))
    val farHill = Path().apply {
        moveTo(0f, size.height * 0.62f)
        quadraticTo(size.width * 0.24f, size.height * 0.38f, size.width * 0.50f, size.height * 0.58f)
        quadraticTo(size.width * 0.76f, size.height * 0.78f, size.width, size.height * 0.50f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(farHill, Color(0xFF1F8A70).copy(alpha = 0.55f))
    val nearHill = Path().apply {
        moveTo(0f, size.height * 0.78f)
        quadraticTo(size.width * 0.30f, size.height * 0.58f, size.width * 0.58f, size.height * 0.80f)
        quadraticTo(size.width * 0.80f, size.height * 0.96f, size.width, size.height * 0.70f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(nearHill, Color(0xFF1F4E79))
    val path = Path().apply {
        moveTo(size.width * 0.08f, size.height * 0.78f)
        quadraticTo(size.width * 0.22f, size.height * 0.58f, size.width * 0.36f, size.height * 0.72f)
        quadraticTo(size.width * 0.50f, size.height * 0.86f, size.width * 0.64f, size.height * 0.66f)
        quadraticTo(size.width * 0.78f, size.height * 0.48f, size.width * 0.92f, size.height * 0.62f)
    }
    drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(width = 8f, cap = StrokeCap.Round))
    val stops = listOf(
        0.10f to 0.75f,
        0.22f to 0.67f,
        0.34f to 0.71f,
        0.46f to 0.77f,
        0.58f to 0.71f,
        0.70f to 0.59f,
        0.82f to 0.55f,
        0.91f to 0.61f,
    )
    val colors = listOf(
        Color(0xFF1F4E79),
        Color(0xFF1F8A70),
        Color(0xFFE07A3D),
        Color(0xFF6B4C9A),
        Color(0xFFB8860B),
        Color(0xFF2B6CB0),
        Color(0xFF2F7D4A),
        Color(0xFFB44A6A),
    )
    stops.forEachIndexed { index, (x, y) ->
        val center = Offset(size.width * x, size.height * y)
        drawCircle(Color.White, 11f, center)
        drawCircle(colors[index], 8f, center)
    }
}

private fun DrawScope.drawWorldScene(unitId: String, color: Color, soft: Color) {
    drawRect(soft)
    drawCircle(
        Color.White.copy(alpha = 0.62f),
        radius = size.minDimension * 0.18f,
        center = Offset(size.width * 0.84f, size.height * 0.22f),
    )
    drawCircle(
        Color.White.copy(alpha = 0.28f),
        radius = size.minDimension * 0.08f,
        center = Offset(size.width * 0.72f, size.height * 0.16f),
    )
    val hill = Path().apply {
        moveTo(0f, size.height * 0.72f)
        quadraticTo(size.width * 0.22f, size.height * 0.50f, size.width * 0.48f, size.height * 0.70f)
        quadraticTo(size.width * 0.74f, size.height * 0.90f, size.width, size.height * 0.62f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(hill, color.copy(alpha = 0.90f))
    val front = Path().apply {
        moveTo(0f, size.height * 0.86f)
        quadraticTo(size.width * 0.34f, size.height * 0.70f, size.width * 0.62f, size.height * 0.88f)
        quadraticTo(size.width * 0.82f, size.height * 1.00f, size.width, size.height * 0.80f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(front, color)
    when (unitId) {
        "number-sense" -> drawNumberScene(color)
        "fractions-decimals" -> drawFractionScene(color)
        "integers" -> drawIntegerScene(color)
        "ratios-percent" -> drawRatioScene(color)
        "exponents" -> drawExponentScene(color)
        "algebra" -> drawAlgebraScene(color)
        "geometry" -> drawGeometryScene(color)
        else -> drawDataScene(color)
    }
}

private fun DrawScope.drawNumberScene(color: Color) {
    val baseY = size.height * 0.62f
    listOf(0.16f to 0.18f, 0.32f to 0.28f, 0.48f to 0.38f).forEach { (x, hFrac) ->
        val h = size.height * hFrac
        val w = size.width * 0.12f
        drawRoundRect(Color.White, Offset(size.width * x, baseY - h), Size(w, h), CornerRadius(12f, 12f))
        drawRoundRect(color, Offset(size.width * x, baseY - h), Size(w, h), CornerRadius(12f, 12f), style = Stroke(4f))
        drawCircle(color, 5f, Offset(size.width * x + w / 2f, baseY - h + 16f))
    }
}

private fun DrawScope.drawFractionScene(color: Color) {
    val center = Offset(size.width * 0.34f, size.height * 0.40f)
    val radius = size.minDimension * 0.24f
    drawCircle(Color.White, radius, center)
    drawArc(
        color,
        startAngle = -90f,
        sweepAngle = 150f,
        useCenter = true,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
    )
    drawCircle(color, radius, center, style = Stroke(5f))
    drawLine(Color.White, center, Offset(center.x, center.y - radius), 4f, StrokeCap.Round)
    drawLine(color, center, Offset(center.x + radius * 0.86f, center.y + radius * 0.50f), 4f, StrokeCap.Round)
}

private fun DrawScope.drawIntegerScene(color: Color) {
    val y = size.height * 0.38f
    val left = size.width * 0.12f
    val right = size.width * 0.64f
    drawLine(Color.White, Offset(left, y), Offset(right, y), 10f, StrokeCap.Round)
    drawLine(color, Offset(left, y), Offset(right, y), 4f, StrokeCap.Round)
    val zero = (left + right) / 2f
    drawCircle(Color.White, 12f, Offset(zero, y))
    drawCircle(color, 12f, Offset(zero, y), style = Stroke(3f))
    drawCircle(color, 9f, Offset(left + 22f, y))
    drawCircle(Color.White, 9f, Offset(right - 22f, y))
    drawCircle(color, 9f, Offset(right - 22f, y), style = Stroke(3f))
}

private fun DrawScope.drawRatioScene(color: Color) {
    val cx = size.width * 0.34f
    val top = size.height * 0.18f
    drawLine(color, Offset(cx, top), Offset(cx, size.height * 0.58f), 7f, StrokeCap.Round)
    drawLine(color, Offset(cx - 62f, top + 22f), Offset(cx + 62f, top + 22f), 7f, StrokeCap.Round)
    drawRoundRect(Color.White, Offset(cx - 78f, top + 34f), Size(40f, 30f), CornerRadius(8f, 8f))
    drawRoundRect(color, Offset(cx - 78f, top + 34f), Size(40f, 30f), CornerRadius(8f, 8f), style = Stroke(3f))
    drawRoundRect(color, Offset(cx + 38f, top + 34f), Size(40f, 30f), CornerRadius(8f, 8f))
}

private fun DrawScope.drawExponentScene(color: Color) {
    drawRoundRect(
        Color.White,
        Offset(size.width * 0.14f, size.height * 0.28f),
        Size(size.width * 0.22f, size.height * 0.32f),
        CornerRadius(14f, 14f),
    )
    drawRoundRect(
        color,
        Offset(size.width * 0.14f, size.height * 0.28f),
        Size(size.width * 0.22f, size.height * 0.32f),
        CornerRadius(14f, 14f),
        style = Stroke(4f),
    )
    drawRoundRect(
        color.copy(alpha = 0.92f),
        Offset(size.width * 0.30f, size.height * 0.16f),
        Size(size.width * 0.16f, size.height * 0.24f),
        CornerRadius(12f, 12f),
    )
    drawCircle(Color.White, 14f, Offset(size.width * 0.50f, size.height * 0.18f))
    drawCircle(color, 14f, Offset(size.width * 0.50f, size.height * 0.18f), style = Stroke(3f))
}

private fun DrawScope.drawAlgebraScene(color: Color) {
    val left = size.width * 0.14f
    val y = size.height * 0.38f
    drawRoundRect(Color.White, Offset(left, y - 22f), Size(52f, 44f), CornerRadius(12f, 12f))
    drawRoundRect(color, Offset(left, y - 22f), Size(52f, 44f), CornerRadius(12f, 12f), style = Stroke(4f))
    drawLine(color, Offset(left + 68f, y - 12f), Offset(left + 96f, y - 12f), 6f, StrokeCap.Round)
    drawLine(color, Offset(left + 68f, y + 12f), Offset(left + 96f, y + 12f), 6f, StrokeCap.Round)
    drawRoundRect(color, Offset(left + 112f, y - 22f), Size(44f, 44f), CornerRadius(12f, 12f))
}

private fun DrawScope.drawGeometryScene(color: Color) {
    val triangle = Path().apply {
        moveTo(size.width * 0.16f, size.height * 0.58f)
        lineTo(size.width * 0.32f, size.height * 0.18f)
        lineTo(size.width * 0.50f, size.height * 0.58f)
        close()
    }
    drawPath(triangle, Color.White)
    drawPath(triangle, color, style = Stroke(5f))
    drawCircle(Color.White, size.minDimension * 0.13f, Offset(size.width * 0.62f, size.height * 0.38f))
    drawCircle(color, size.minDimension * 0.13f, Offset(size.width * 0.62f, size.height * 0.38f), style = Stroke(5f))
}

private fun DrawScope.drawDataScene(color: Color) {
    val bars = listOf(0.16f, 0.28f, 0.20f, 0.34f)
    bars.forEachIndexed { index, h ->
        val x = size.width * (0.14f + index * 0.11f)
        val height = size.height * h
        drawRoundRect(
            if (index % 2 == 0) Color.White else color.copy(alpha = 0.92f),
            topLeft = Offset(x, size.height * 0.58f - height),
            size = Size(size.width * 0.08f, height),
            cornerRadius = CornerRadius(8f, 8f),
        )
    }
    val cx = size.width * 0.70f
    val cy = size.height * 0.34f
    val r = size.minDimension * 0.15f
    drawCircle(Color.White, r, Offset(cx, cy))
    drawArc(color, -50f, 160f, true, Offset(cx - r, cy - r), Size(r * 2, r * 2))
    drawCircle(color, r, Offset(cx, cy), style = Stroke(3f))
}
