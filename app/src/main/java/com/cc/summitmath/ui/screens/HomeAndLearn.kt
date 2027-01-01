package com.cc.summitmath.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cc.summitmath.progress.DAILY_GOAL
import com.cc.summitmath.progress.dailyCountToday
import com.cc.summitmath.progress.daysPracticedThisWeek
import com.cc.summitmath.progress.freezeUsedThisWeek
import com.cc.summitmath.progress.thisWeekDays
import com.cc.summitmath.progress.lessonCompletion
import com.cc.summitmath.progress.lessonStarted
import com.cc.summitmath.progress.practiceReady
import com.cc.summitmath.progress.practicedOn
import com.cc.summitmath.ui.SummitViewModel
import com.cc.summitmath.ui.components.NumberBadge
import com.cc.summitmath.ui.components.ProgressBar
import com.cc.summitmath.ui.components.SectionLabel
import com.cc.summitmath.ui.components.SpacerH
import com.cc.summitmath.ui.components.SummitButton
import com.cc.summitmath.ui.components.StudentAvatar
import com.cc.summitmath.ui.components.SummitCard
import com.cc.summitmath.ui.components.TwoStats
import com.cc.summitmath.ui.components.WeekStrip
import com.cc.summitmath.ui.theme.Cream
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy

@Composable
fun HomeScreen(
    viewModel: SummitViewModel,
    onOpenLearn: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenWarmup: () -> Unit,
    onOpenTest: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenParent: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()

    if (loading) {
        CenterMessage { CircularProgressIndicator() }
        return
    }
    if (error != null || course == null) {
        CenterMessage {
            Text(error ?: "Content is missing.")
            SummitButton(text = "Try again", onClick = { viewModel.refresh() })
        }
        return
    }

    val loaded = course!!
    val completion = if (loaded.lessons.isEmpty()) 0f else {
        loaded.lessons.map { lessonCompletion(progress.lessons[it.id]) }.average().toFloat()
    }
    val continueId = progress.lastLessonId ?: loaded.lessons.firstOrNull()?.id
    val continueLesson = loaded.lessons.firstOrNull { it.id == continueId }
    val todayCount = dailyCountToday(progress)
    val goalProgress = (todayCount.toFloat() / DAILY_GOAL).coerceIn(0f, 1f)
    val weekDays = thisWeekDays()
    val practicedDays = weekDays.map { it.first }.filter { practicedOn(progress, it) }.toSet()
    val startedLessons = loaded.lessons.count { lessonStarted(progress.lessons[it.id]) }
    val readyLessons = loaded.lessons.count { practiceReady(progress.lessons[it.id]) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfile),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StudentAvatar(progress.avatarId)
                Column {
                    Text("Summit - Math", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (progress.studentName.isNotBlank()) "Hi, ${progress.studentName}" else "Add your name",
                        color = Muted,
                    )
                }
            }
        }
        item {
            SummitCard {
                Text("Today", style = MaterialTheme.typography.titleLarge)
                SpacerH(8)
                Text("Daily goal: $DAILY_GOAL questions")
                SpacerH(6)
                Text("Answered today: $todayCount")
                SpacerH(10)
                ProgressBar(goalProgress)
                if (todayCount >= DAILY_GOAL) {
                    SpacerH(8)
                    Text("Goal reached", color = Navy)
                }
                SpacerH(10)
                Text(
                    if (progress.streakDays > 0 && todayCount > 0) {
                        "${progress.streakDays}-day streak"
                    } else if (progress.streakDays > 0) {
                        "Answer a question to keep your ${progress.streakDays}-day streak"
                    } else {
                        "Answer a question to start a streak"
                    },
                    color = Muted,
                )
                if (freezeUsedThisWeek(progress)) {
                    SpacerH(6)
                    Text("A freeze day is holding this week's streak.", color = Navy)
                }
            }
        }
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
            SummitCard(onClick = onOpenProgress) {
                Text("Course map", style = MaterialTheme.typography.titleLarge)
                SpacerH(8)
                Text("${loaded.units.size} units · ${loaded.lessons.size} lessons")
                SpacerH(6)
                Text("$startedLessons started · $readyLessons at 9/12 or better", color = Muted)
                SpacerH(10)
                ProgressBar(completion)
                SpacerH(14)
                TwoStats(
                    "Lessons done",
                    "${progress.lessons.count { lessonCompletion(it.value) >= 1f }}/${loaded.lessons.size}",
                    "Timed tests",
                    progress.tests.size.toString(),
                )
            }
        }
        item {
            SummitCard(onClick = { continueLesson?.let { onOpenLesson(it.id) } ?: onOpenLearn() }) {
                SectionLabel("Continue")
                Text(continueLesson?.title ?: "Start with lesson 1", style = MaterialTheme.typography.titleLarge)
                SpacerH(6)
                Text("Read the idea, follow the example, then try the questions.", color = Muted)
            }
        }
        item {
            SummitCard(onClick = onOpenWarmup) {
                Text("Warm-up", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (progress.missed.isNotEmpty()) "5 questions from recent misses" else "5 questions to start",
                    color = Muted,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                SummitCard(modifier = Modifier.weight(1f), onClick = onOpenPractice) {
                    Text("Quiz", style = MaterialTheme.typography.titleMedium)
                    Text("12 questions", color = Muted)
                }
                SummitCard(modifier = Modifier.weight(1f), onClick = onOpenTest) {
                    Text("Timed test", style = MaterialTheme.typography.titleMedium)
                    Text("34 questions · 45 min", color = Muted)
                }
            }
        }
        item {
            SummitButton(
                text = "Check your progress",
                onClick = onOpenProgress,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            SummitButton(
                text = "Parent check-in",
                onClick = onOpenParent,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    viewModel: SummitViewModel,
    onOpenUnit: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    var query by remember { mutableStateOf("") }
    val loaded = course ?: return

    val matches = loaded.lessons.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true)
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Learn") },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search lessons") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                )
            }
            if (query.isNotBlank()) {
                items(matches) { lesson ->
                    LessonRow(
                        number = lesson.number,
                        title = lesson.title,
                        done = lessonCompletion(progress.lessons[lesson.id]) >= 1f,
                        onClick = { onOpenLesson(lesson.id) },
                    )
                }
            } else {
                items(loaded.units) { unit ->
                    val unitLessons = loaded.lessons.filter { it.unitId == unit.id }
                    val unitProgress = if (unitLessons.isEmpty()) 0f else {
                        unitLessons.map { lessonCompletion(progress.lessons[it.id]) }.average().toFloat()
                    }
                    SummitCard(onClick = { onOpenUnit(unit.id) }) {
                        Text(unit.title, style = MaterialTheme.typography.titleLarge)
                        SpacerH(4)
                        Text(unit.description, color = Muted)
                        SpacerH(10)
                        ProgressBar(unitProgress)
                        SpacerH(6)
                        Text("${unitLessons.size} lessons", color = Navy)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitScreen(
    viewModel: SummitViewModel,
    unitId: String,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val loaded = course ?: return
    val unit = loaded.units.firstOrNull { it.id == unitId } ?: return
    val lessons = loaded.lessons.filter { it.unitId == unitId }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(unit.title) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(unit.description, color = Muted) }
            items(lessons) { lesson ->
                LessonRow(
                    number = lesson.number,
                    title = lesson.title,
                    done = lessonCompletion(progress.lessons[lesson.id]) >= 1f,
                    onClick = { onOpenLesson(lesson.id) },
                )
            }
        }
    }
}

@Composable
private fun LessonRow(number: Int, title: String, done: Boolean, onClick: () -> Unit) {
    SummitCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberBadge(number, done)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(if (done) "Completed" else "Learn, examples, practice", color = Muted)
            }
        }
    }
}

@Composable
fun CenterMessage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}
