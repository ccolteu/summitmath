package com.cc.summitmath.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cc.summitmath.ui.theme.Card
import com.cc.summitmath.ui.theme.Good
import com.cc.summitmath.ui.theme.Line
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy
import com.cc.summitmath.ui.theme.SoftNavy
import kotlinx.coroutines.delay

data class UnitLook(
    val color: Color,
    val soft: Color,
)

private val unitLooks = mapOf(
    "number-sense" to UnitLook(Color(0xFF1F4E79), Color(0xFFE7EEF5)),
    "fractions-decimals" to UnitLook(Color(0xFF1F8A70), Color(0xFFE5F4EF)),
    "integers" to UnitLook(Color(0xFFE07A3D), Color(0xFFFBEADF)),
    "ratios-percent" to UnitLook(Color(0xFF6B4C9A), Color(0xFFF0EAF7)),
    "exponents" to UnitLook(Color(0xFFB8860B), Color(0xFFF8F0D8)),
    "algebra" to UnitLook(Color(0xFF2B6CB0), Color(0xFFE6F0FA)),
    "geometry" to UnitLook(Color(0xFF2F7D4A), Color(0xFFE6F3EA)),
    "data-probability" to UnitLook(Color(0xFFB44A6A), Color(0xFFF8E8EE)),
)

fun unitLook(unitId: String): UnitLook = unitLooks[unitId] ?: UnitLook(Navy, SoftNavy)

@Composable
fun UnitDot(
    look: UnitLook,
    filled: Boolean,
    label: String? = null,
    size: Int = 28,
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(if (filled) look.color else look.soft)
            .border(1.dp, Line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val text = label ?: if (filled) "✓" else null
        if (text != null) {
            Text(
                text = text,
                color = if (filled) Color.White else look.color,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
fun UnitPathStrip(
    units: List<Pair<String, Boolean>>,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        units.forEachIndexed { index, (unitId, done) ->
            val look = unitLook(unitId)
            UnitDot(
                look = look,
                filled = done,
                size = 22,
            )
            if (index != units.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .padding(horizontal = 3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (done) look.color.copy(alpha = 0.45f) else Line),
                )
            }
        }
    }
}

@Composable
fun CoursePathStop(
    look: UnitLook,
    marker: String? = null,
    title: String,
    subtitle: String,
    progress: Float,
    done: Boolean,
    last: Boolean,
    grades: List<Int> = emptyList(),
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(bottom = if (last) 0.dp else 4.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            UnitDot(look = look, filled = done, label = marker, size = 36)
            if (!last) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .weight(1f)
                        .background(if (done) look.color.copy(alpha = 0.45f) else Line),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Card)
                .border(1.dp, Line, RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = look.color,
                    modifier = Modifier.weight(1f),
                )
                if (done) {
                    Text("✓", color = look.color, style = MaterialTheme.typography.titleMedium)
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

@Composable
fun CorrectCelebration(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.86f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Good.copy(alpha = 0.14f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("✓", color = Good, style = MaterialTheme.typography.titleLarge)
            Text("Nice", color = Good, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun LessonFinishedBanner(visible: Boolean, lessonTitle: String) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Good.copy(alpha = 0.12f))
                .padding(16.dp),
        ) {
            Text("Lesson finished", color = Good, style = MaterialTheme.typography.titleLarge)
            SpacerH(4)
            Text(lessonTitle, color = Navy)
        }
    }
}

@Composable
fun rememberShortCelebration(trigger: Any?, durationMs: Long = 1400): Boolean {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(trigger) {
        if (trigger != null && trigger != false) {
            visible = true
            delay(durationMs)
            visible = false
        } else {
            visible = false
        }
    }
    return visible
}

data class ScoreSlice(
    val label: String,
    val correct: Int,
    val total: Int,
)

@Composable
fun ScoreCard(
    title: String,
    score: Int,
    total: Int,
    detail: String,
    timeText: String? = null,
    slices: List<ScoreSlice> = emptyList(),
    accent: Color = Navy,
    lastScore: Int? = null,
    lastTotal: Int? = null,
) {
    val safeTotal = total.coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Muted)
        SpacerH(8)
        Text(
            text = score.toString(),
            color = accent,
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 56.sp,
        )
        Text("of $total", color = Muted, style = MaterialTheme.typography.titleMedium)
        if (lastScore != null && lastTotal != null && lastTotal > 0) {
            SpacerH(8)
            Text("Last time $lastScore/$lastTotal. This time $score/$total.", color = Navy)
        }
        SpacerH(12)
        ProgressBar(score.toFloat() / safeTotal, color = accent)
        if (slices.isNotEmpty()) {
            SpacerH(14)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                slices.forEach { slice ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SoftNavy)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${slice.correct}/${slice.total}", style = MaterialTheme.typography.titleMedium, color = accent)
                        Text(slice.label, color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        SpacerH(12)
        Text(detail, color = Navy)
        if (!timeText.isNullOrBlank()) {
            SpacerH(4)
            Text(timeText, color = Muted)
        }
    }
}

@Composable
fun BadgeShelf(
    units: List<Triple<String, String, Boolean>>,
    nextLine: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Text("Badges", style = MaterialTheme.typography.titleLarge)
        SpacerH(6)
        Text(nextLine, color = Muted)
        SpacerH(12)
        units.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (unitId, title, earned) ->
                    val look = unitLook(unitId)
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UnitDot(look = look, filled = earned, size = 28, label = if (earned) "✓" else "")
                        Text(
                            title,
                            color = if (earned) look.color else Muted,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            SpacerH(10)
        }
    }
}

fun scoreDetail(misses: Int, saveMisses: Boolean): String {
    if (!saveMisses) {
        return if (misses == 0) "No misses this time." else "$misses missed."
    }
    return when (misses) {
        0 -> "No misses this time."
        1 -> "One miss saved for warm-up."
        else -> "$misses misses saved for warm-up."
    }
}
