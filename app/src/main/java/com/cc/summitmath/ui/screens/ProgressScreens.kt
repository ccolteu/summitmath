package com.cc.summitmath.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cc.summitmath.content.Lesson
import com.cc.summitmath.progress.CourseProgress
import com.cc.summitmath.progress.LessonProgress
import com.cc.summitmath.progress.dailyCorrectToday
import com.cc.summitmath.progress.dailyCountToday
import com.cc.summitmath.progress.daysPracticedThisWeek
import com.cc.summitmath.progress.thisWeekDays
import com.cc.summitmath.progress.lessonCompletion
import com.cc.summitmath.progress.lessonStarted
import com.cc.summitmath.progress.nextBadgeLine
import com.cc.summitmath.progress.practiceReady
import com.cc.summitmath.progress.practicedOn
import com.cc.summitmath.progress.unitFinished
import com.cc.summitmath.ui.SummitViewModel
import com.cc.summitmath.ui.components.BadgeShelf
import com.cc.summitmath.ui.components.ProgressBar
import com.cc.summitmath.ui.components.SpacerH
import com.cc.summitmath.ui.components.SummitButton
import com.cc.summitmath.ui.components.SummitCard
import com.cc.summitmath.ui.components.TwoStats
import com.cc.summitmath.ui.components.UnitDot
import com.cc.summitmath.ui.components.WeekStrip
import com.cc.summitmath.ui.components.unitLook
import com.cc.summitmath.ui.theme.Cream
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    viewModel: SummitViewModel,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val loaded = course ?: return
    val weekDays = thisWeekDays()
    val practicedDays = weekDays.map { it.first }.filter { practicedOn(progress, it) }.toSet()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Progress") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SummitCard {
                    Text("This week", style = MaterialTheme.typography.titleLarge)
                    SpacerH(8)
                    Text("${daysPracticedThisWeek(progress)} of 7 days practiced", color = Muted)
                    SpacerH(12)
                    WeekStrip(weekDays, practicedDays)
                }
            }
            item {
                BadgeShelf(
                    units = loaded.units.map { unit ->
                        Triple(unit.id, badgeLabel(unit.id, unit.title), unitFinished(unit, loaded, progress))
                    },
                    nextLine = nextBadgeLine(loaded, progress),
                )
            }
            loaded.units.forEach { unit ->
                val look = unitLook(unit.id)
                item {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UnitDot(look = look, filled = true, size = 18, label = "")
                        Text(unit.title, style = MaterialTheme.typography.titleMedium, color = look.color)
                    }
                }
                items(loaded.lessons.filter { it.unitId == unit.id }) { lessonRef ->
                    val lessonProgress = progress.lessons[lessonRef.id]
                    SummitCard(onClick = { onOpenLesson(lessonRef.id) }) {
                        Text("${lessonRef.number}. ${lessonRef.title}", style = MaterialTheme.typography.titleMedium)
                        SpacerH(8)
                        ProgressBar(lessonCompletion(lessonProgress), color = look.color)
                        SpacerH(6)
                        Text(lessonMarks(lessonProgress), color = Muted)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentScreen(
    viewModel: SummitViewModel,
    onBack: () -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    var lessons by remember { mutableStateOf<List<Lesson>>(emptyList()) }
    var unlocked by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val loaded = course ?: return
    val needsSetup = progress.parentPin.isNullOrBlank()

    LaunchedEffect(loaded.id) {
        lessons = runCatching { viewModel.allLessons() }.getOrDefault(emptyList())
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Parent check-in") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        if (!unlocked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummitCard {
                    Text(
                        if (needsSetup) "Set a 4-digit parent PIN" else "Enter the parent PIN",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    SpacerH(8)
                    Text(
                        if (needsSetup) {
                            "This keeps the parent view separate from the student screens."
                        } else {
                            "This view shows practice, scores, and topics that keep coming back."
                        },
                        color = Muted,
                    )
                    SpacerH(12)
                    PinField(value = pin, onValueChange = { pin = it; error = null }, label = "PIN")
                    if (needsSetup) {
                        SpacerH(10)
                        PinField(value = confirm, onValueChange = { confirm = it; error = null }, label = "Confirm PIN")
                    }
                    if (error != null) {
                        SpacerH(8)
                        Text(error!!, color = MaterialTheme.colorScheme.error)
                    }
                    SpacerH(14)
                    SummitButton(
                        text = if (needsSetup) "Save PIN" else "Open check-in",
                        onClick = {
                            if (pin.length != 4) {
                                error = "Use 4 digits."
                            } else if (needsSetup && pin != confirm) {
                                error = "The two PINs do not match."
                            } else if (needsSetup) {
                                viewModel.setParentPin(pin)
                                unlocked = true
                            } else if (pin == progress.parentPin) {
                                unlocked = true
                            } else {
                                error = "That PIN did not match."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            return
        }

        val started = loaded.lessons.count { lessonStarted(progress.lessons[it.id]) }
        val ready = loaded.lessons.count { practiceReady(progress.lessons[it.id]) }
        val missTopics = progress.missed
            .groupBy { it.lessonId }
            .map { (lessonId, misses) ->
                val title = loaded.lessons.firstOrNull { it.id == lessonId }?.title ?: lessonId
                Triple(title, misses.size, progress.recoveredByLesson[lessonId] ?: 0)
            }
            .sortedByDescending { it.second }
        val lastTest = progress.tests.firstOrNull()

        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SummitCard {
                    Text("This week", style = MaterialTheme.typography.titleLarge)
                    SpacerH(8)
                    Text("${daysPracticedThisWeek(progress)} of 7 days practiced")
                    SpacerH(6)
                    Text(todayAnswerLine(progress), color = Muted)
                }
            }
            item {
                SummitCard {
                    Text("Questions", style = MaterialTheme.typography.titleLarge)
                    SpacerH(10)
                    if (progress.totalAnswered == 0 && dailyCountToday(progress) > 0) {
                        Text("Answered and correct totals start with the next question.", color = Muted)
                    } else {
                        TwoStats(
                            "Answered",
                            progress.totalAnswered.toString(),
                            "Correct",
                            progress.totalCorrect.toString(),
                        )
                    }
                }
            }
            item {
                SummitCard {
                    Text("Lessons", style = MaterialTheme.typography.titleLarge)
                    SpacerH(10)
                    TwoStats(
                        "Started",
                        "$started / ${loaded.lessons.size}",
                        "9/12 or better",
                        ready.toString(),
                    )
                }
            }
            item {
                SummitCard {
                    Text("Last timed test", style = MaterialTheme.typography.titleLarge)
                    SpacerH(8)
                    if (lastTest == null) {
                        Text("No timed test yet.", color = Muted)
                    } else {
                        Text("${lastTest.score} / ${lastTest.total}", style = MaterialTheme.typography.titleMedium)
                        Text(formatParentDate(lastTest.date), color = Muted)
                    }
                }
            }
            item {
                SummitCard {
                    Text("Topics that keep coming back", style = MaterialTheme.typography.titleLarge)
                    SpacerH(8)
                    if (missTopics.isEmpty()) {
                        Text("No saved misses right now.", color = Muted)
                    } else {
                        missTopics.forEach { (title, misses, recovered) ->
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (recovered > 0) {
                                    "$misses still open · came back to $recovered earlier miss${if (recovered == 1) "" else "es"}"
                                } else {
                                    "$misses still open · not retried yet"
                                },
                                color = Muted,
                            )
                            SpacerH(8)
                        }
                    }
                }
            }
            if (lessons.isNotEmpty()) {
                val weakest = weakestLessons(lessons, progress)
                if (weakest.isNotEmpty()) {
                    item {
                        SummitCard {
                            Text("Where practice is still low", style = MaterialTheme.typography.titleLarge)
                            SpacerH(8)
                            weakest.forEach { (title, best, total) ->
                                Text("$title · best $best/$total", color = Muted)
                                SpacerH(4)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { next -> onValueChange(next.filter { it.isDigit() }.take(4)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
    )
}

private fun badgeLabel(unitId: String, title: String): String = when (unitId) {
    "fractions-decimals" -> "Fractions"
    "ratios-percent" -> "Ratios"
    "exponents" -> "Exponents"
    "data-probability" -> "Data"
    else -> title
}

private fun todayAnswerLine(progress: CourseProgress): String {
    val answered = dailyCountToday(progress)
    val correct = dailyCorrectToday(progress)
    return if (answered > 0 && progress.totalAnswered == 0) {
        "Answered today: $answered"
    } else {
        "Answered today: $answered · Correct today: $correct"
    }
}

private fun lessonMarks(progress: LessonProgress?): String {
    return buildString {
        append(if (progress?.theoryRead == true) "Learn ✓  " else "Learn  ")
        append(if (progress?.examplesViewed == true) "Examples ✓  " else "Examples  ")
        if ((progress?.practiceTotal ?: 0) > 0) {
            append("Practice ${progress?.practiceBest}/${progress?.practiceTotal}")
            if ((progress?.practiceBest ?: 0) >= (progress?.practiceTotal ?: 0)) {
                append(" ✓")
            }
        } else {
            append("Practice")
        }
    }
}

private fun weakestLessons(lessons: List<Lesson>, progress: CourseProgress): List<Triple<String, Int, Int>> {
    return lessons.mapNotNull { lesson ->
        val lessonProgress = progress.lessons[lesson.id] ?: return@mapNotNull null
        if (lessonProgress.practiceTotal <= 0) return@mapNotNull null
        if (practiceReady(lessonProgress)) return@mapNotNull null
        Triple(lesson.title, lessonProgress.practiceBest, lessonProgress.practiceTotal)
    }.sortedBy { it.second.toFloat() / it.third.coerceAtLeast(1) }.take(4)
}

private fun formatParentDate(time: Long): String {
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(time))
}
