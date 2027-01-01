package com.cc.summitmath.ui.components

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cc.summitmath.content.LessonRef
import com.cc.summitmath.content.PracticeItem
import com.cc.summitmath.ui.theme.Card
import com.cc.summitmath.ui.theme.Coral
import com.cc.summitmath.ui.theme.Line
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy
import com.cc.summitmath.ui.theme.SoftCoral
import com.cc.summitmath.ui.theme.SoftNavy
import com.cc.summitmath.ui.theme.SoftTeal
import com.cc.summitmath.ui.theme.Teal

const val PRACTICE_QUESTIONS = 12
const val PRACTICE_EACH_LEVEL = 4

@Composable
fun SummitButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Navy,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = Color.White,
            disabledContainerColor = SoftNavy,
            disabledContentColor = Muted,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(
            text,
            color = if (enabled) Color.White else Muted,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SummitCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    background: Color = Card,
    border: Color = Line,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(18.dp),
    ) {
        content()
    }
}

@Composable
fun KindChip(kind: String) {
    val (label, bg, fg) = when (kind) {
        "definition" -> Triple("Definition", SoftNavy, Navy)
        "property" -> Triple("Property", SoftTeal, Teal)
        "theorem" -> Triple("Theorem", SoftCoral, Coral)
        "proof" -> Triple("Why it is true", SoftNavy, Navy)
        "note" -> Triple("Note", SoftCoral, Coral)
        else -> Triple("Idea", SoftNavy, Navy)
    }
    Text(
        text = label,
        color = fg,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

fun difficultyRank(difficulty: String): Int = when (difficulty.lowercase()) {
    "easy" -> 0
    "medium" -> 1
    "hard" -> 2
    else -> 1
}

fun balancedPracticeSet(items: List<PracticeItem>): List<PracticeItem> {
    fun takeLevel(level: String) = items
        .filter { it.exercise.difficulty.equals(level, ignoreCase = true) }
        .shuffled()
        .take(PRACTICE_EACH_LEVEL)

    val picked = (takeLevel("easy") + takeLevel("medium") + takeLevel("hard")).toMutableList()
    if (picked.size < PRACTICE_QUESTIONS) {
        val used = picked.map { it.lessonId to it.exercise.id }.toSet()
        picked += items
            .filter { (it.lessonId to it.exercise.id) !in used }
            .shuffled()
            .take(PRACTICE_QUESTIONS - picked.size)
    }
    return picked.sortedBy { difficultyRank(it.exercise.difficulty) }
}

fun unitGrades(lessons: List<LessonRef>): List<Int> =
    lessons.flatMap { it.grades }.distinct().sorted()

fun gradeChipLabel(grades: List<Int>): String? {
    val sorted = grades.distinct().sorted()
    if (sorted.isEmpty()) return null
    if (sorted.size == 1) return "Grade ${sorted.first()}"
    val consecutive = sorted.last() - sorted.first() + 1 == sorted.size
    return if (consecutive) {
        "Grades ${sorted.first()}–${sorted.last()}"
    } else {
        "Grades ${sorted.joinToString(", ")}"
    }
}

@Composable
fun GradeChip(grades: List<Int>) {
    val label = gradeChipLabel(grades) ?: return
    Text(
        text = label,
        color = Navy,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SoftNavy)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun DifficultyChip(difficulty: String) {
    val (label, bg, fg) = when (difficulty.lowercase()) {
        "easy" -> Triple("Easy", SoftTeal, Teal)
        "medium" -> Triple("Medium", SoftNavy, Navy)
        "hard" -> Triple("Hard", SoftCoral, Coral)
        else -> Triple(difficulty.replaceFirstChar { it.uppercase() }, SoftNavy, Navy)
    }
    Text(
        text = label,
        color = fg,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun ProgressBar(value: Float, modifier: Modifier = Modifier, color: Color = Teal) {
    LinearProgressIndicator(
        progress = { value.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp)),
        color = color,
        trackColor = SoftNavy,
    )
}

@Composable
fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SoftNavy)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Navy)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun NumberBadge(number: Int, done: Boolean, color: Color = Teal, idle: Color = SoftNavy, idleText: Color = Navy) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (done) color else idle),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            color = if (done) Color.White else idleText,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = Muted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
fun SpacerH(height: Int) {
    Spacer(Modifier.height(height.dp))
}

@Composable
fun SpacerW(width: Int) {
    Spacer(Modifier.width(width.dp))
}

@Composable
fun TwoStats(leftLabel: String, leftValue: String, rightLabel: String, rightValue: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        StatPill(leftLabel, leftValue, Modifier.weight(1f).fillMaxHeight())
        StatPill(rightLabel, rightValue, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
fun WeekStrip(days: List<Pair<String, String>>, practiced: Set<String>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        days.forEach { (date, label) ->
            val done = date in practiced
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (done) Teal else SoftNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (done) "✓" else "",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(label, color = if (done) Navy else Muted, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            }
        }
    }
}

data class StudentAvatarOption(
    val id: String,
    val icon: ImageVector,
    val background: Color,
    val tint: Color,
)

val studentAvatars = listOf(
    StudentAvatarOption("star", Icons.Outlined.Star, SoftNavy, Navy),
    StudentAvatarOption("rocket", Icons.Outlined.RocketLaunch, SoftTeal, Teal),
    StudentAvatarOption("bolt", Icons.Outlined.Bolt, SoftCoral, Coral),
    StudentAvatarOption("pets", Icons.Outlined.Pets, SoftNavy, Navy),
    StudentAvatarOption("sports", Icons.Outlined.SportsSoccer, SoftTeal, Teal),
    StudentAvatarOption("music", Icons.Outlined.MusicNote, SoftCoral, Coral),
    StudentAvatarOption("art", Icons.Outlined.Palette, SoftNavy, Navy),
    StudentAvatarOption("face", Icons.Outlined.Face, SoftTeal, Teal),
    StudentAvatarOption("trophy", Icons.Outlined.EmojiEvents, SoftCoral, Coral),
    StudentAvatarOption("flame", Icons.Outlined.Whatshot, SoftCoral, Coral),
    StudentAvatarOption("spark", Icons.Outlined.AutoAwesome, SoftNavy, Navy),
    StudentAvatarOption("medal", Icons.Outlined.MilitaryTech, SoftTeal, Teal),
)

fun studentAvatar(id: String): StudentAvatarOption {
    return studentAvatars.firstOrNull { it.id == id } ?: studentAvatars.first()
}

@Composable
fun StudentAvatar(
    avatarId: String,
    size: Int = 52,
    selected: Boolean = false,
    locked: Boolean = false,
    showLockBadge: Boolean = locked,
) {
    val option = studentAvatar(avatarId)
    Box(modifier = Modifier.size(size.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(if (locked) SoftNavy else option.background)
                .border(if (selected) 2.dp else 1.dp, if (selected) Navy else Line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = if (locked) Muted else option.tint,
                modifier = Modifier.size((size * 0.52f).dp),
            )
        }
        if (showLockBadge) {
            val badge = (size * 0.50f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(badge)
                    .clip(CircleShape)
                    .background(Card)
                    .border(1.dp, Line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Locked",
                    tint = Navy,
                    modifier = Modifier.size((size * 0.28f).dp),
                )
            }
        }
    }
}

fun setResultLine(title: String, score: Int, total: Int, misses: Int): String {
    val missText = when (misses) {
        0 -> "No misses this time."
        1 -> "One miss saved for warm-up."
        else -> "$misses misses saved for warm-up."
    }
    return "$title: $score of $total. $missText"
}
