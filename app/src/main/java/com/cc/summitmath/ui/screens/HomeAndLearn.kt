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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cc.summitmath.progress.DAILY_GOAL
import com.cc.summitmath.content.weekYearLabel
import com.cc.summitmath.progress.currentDisplayWeekYear
import com.cc.summitmath.progress.dailyCountToday
import com.cc.summitmath.progress.lessonsLeftInUnit
import com.cc.summitmath.progress.daysPracticedThisWeek
import com.cc.summitmath.progress.freezeUsedThisWeek
import com.cc.summitmath.progress.thisWeekDays
import com.cc.summitmath.progress.weeklyTestCountdownLine
import com.cc.summitmath.progress.lessonCompletion
import com.cc.summitmath.progress.practicedOn
import com.cc.summitmath.ui.SummitViewModel
import com.cc.summitmath.ui.components.CoursePathStop
import com.cc.summitmath.ui.components.GradeChip
import com.cc.summitmath.ui.components.NumberBadge
import com.cc.summitmath.ui.components.ProgressBar
import com.cc.summitmath.ui.components.SectionLabel
import com.cc.summitmath.ui.components.SpacerH
import com.cc.summitmath.ui.components.SummitButton
import com.cc.summitmath.ui.components.StudentAvatar
import com.cc.summitmath.ui.components.SummitCard
import com.cc.summitmath.ui.components.TwoStats
import com.cc.summitmath.ui.components.UnitPathStrip
import com.cc.summitmath.ui.components.WeekStrip
import com.cc.summitmath.ui.components.ChallengeBanner
import com.cc.summitmath.ui.components.MathWorldBanner
import com.cc.summitmath.ui.components.QuizBanner
import com.cc.summitmath.ui.components.TodayBanner
import com.cc.summitmath.ui.components.WarmupBanner
import com.cc.summitmath.ui.components.WeekBanner
import com.cc.summitmath.ui.components.WorldBanner
import com.cc.summitmath.ui.components.WorldMapStop
import com.cc.summitmath.ui.components.WorldPathJoin
import com.cc.summitmath.ui.components.unitGrades
import com.cc.summitmath.ui.components.unitLook
import com.cc.summitmath.ui.components.worldTitle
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
    onOpenAbout: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val weeklyTest by viewModel.weeklyTest.collectAsState()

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
    val continueLook = unitLook(continueLesson?.unitId ?: loaded.units.firstOrNull()?.id.orEmpty())
    val unitPath = loaded.units.map { unit ->
        val unitLessons = loaded.lessons.filter { it.unitId == unit.id }
        val done = unitLessons.isNotEmpty() && unitLessons.all { lessonCompletion(progress.lessons[it.id]) >= 1f }
        unit.id to done
    }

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
                    Text("Summit Math", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (progress.studentName.isNotBlank()) "Hi, ${progress.studentName}" else "Add your name",
                        color = Muted,
                    )
                }
            }
        }
        item {
            val remaining = (DAILY_GOAL - todayCount).coerceAtLeast(0)
            val name = progress.studentName.trim()
            val unit = loaded.units.firstOrNull { it.id == continueLesson?.unitId }
            val leftInUnit = unit?.let { lessonsLeftInUnit(it, loaded, progress) } ?: 0
            val headline = when {
                remaining > 0 && name.isNotBlank() && remaining == 1 -> "$name, 1 question left for today's goal"
                remaining > 0 && name.isNotBlank() -> "$name, $remaining questions left for today's goal"
                remaining > 0 && remaining == 1 -> "1 question left for today's goal"
                remaining > 0 -> "$remaining questions left for today's goal"
                else -> continueLesson?.title ?: "Lesson 1"
            }
            val continueUnitId = continueLesson?.unitId ?: loaded.units.firstOrNull()?.id.orEmpty()
            val unitTitle = unit?.let { worldTitle(it.id) } ?: "Numbers World"
            val unitLine = when (leftInUnit) {
                1 -> "$unitTitle (1 lesson left)"
                else -> "$unitTitle ($leftInUnit lessons left)"
            }
            SummitCard(
                onClick = { continueLesson?.let { onOpenLesson(it.id) } ?: onOpenLearn() },
                background = continueLook.soft,
                border = continueLook.color,
            ) {
                SectionLabel("Next")
                WorldBanner(unitId = continueUnitId, height = 108)
                SpacerH(12)
                Text(headline, style = MaterialTheme.typography.titleLarge)
                SpacerH(6)
                Text(unitLine, color = continueLook.color)
                SpacerH(12)
                SummitButton(
                    text = "Start",
                    onClick = { continueLesson?.let { onOpenLesson(it.id) } ?: onOpenLearn() },
                    modifier = Modifier.fillMaxWidth(),
                    color = continueLook.color,
                )
            }
        }
        item {
            val lastTest = progress.tests.firstOrNull()
            val weekLabel = weeklyTest?.weekYearLabel() ?: currentDisplayWeekYear().let { (week, year) ->
                "Week $week, $year"
            }
            SummitCard(onClick = onOpenTest) {
                SectionLabel("New test every week")
                ChallengeBanner()
                SpacerH(12)
                Text(weekLabel, style = MaterialTheme.typography.titleLarge)
                SpacerH(6)
                Text(weeklyTestCountdownLine(), color = Muted)
                if (lastTest != null) {
                    SpacerH(6)
                    Text("Last score: ${lastTest.score}/${lastTest.total}", color = Muted)
                }
                SpacerH(12)
                SummitButton(
                    text = "Start test",
                    onClick = onOpenTest,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            SummitCard {
                Text("Today", style = MaterialTheme.typography.titleLarge)
                SpacerH(10)
                TodayBanner()
                SpacerH(10)
                if (todayCount >= DAILY_GOAL) {
                    Text("$todayCount answered · goal reached")
                } else {
                    Text("Daily goal: $DAILY_GOAL questions")
                    SpacerH(6)
                    Text("Answered today: $todayCount")
                }
                SpacerH(10)
                ProgressBar(goalProgress)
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
                SpacerH(10)
                WeekBanner()
                SpacerH(10)
                Text("${daysPracticedThisWeek(progress)} of 7 days practiced", color = Muted)
                SpacerH(12)
                WeekStrip(weekDays, practicedDays)
            }
        }
        item {
            SummitCard(onClick = onOpenProgress) {
                Text("Progress", style = MaterialTheme.typography.titleLarge)
                SpacerH(10)
                MathWorldBanner()
                SpacerH(12)
                Text("${loaded.units.size} worlds · ${loaded.lessons.size} lessons")
                SpacerH(10)
                ProgressBar(completion)
                SpacerH(12)
                UnitPathStrip(unitPath)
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
            SummitCard(onClick = onOpenWarmup) {
                Text("Warm-up", style = MaterialTheme.typography.titleLarge)
                SpacerH(10)
                WarmupBanner()
                SpacerH(10)
                Text(
                    if (progress.missed.isNotEmpty()) "From recent misses" else "A short set to start",
                    color = Muted,
                )
            }
        }
        item {
            val lastQuiz = progress.lastSets["all"]
            SummitCard(onClick = onOpenPractice) {
                Text("Quiz", style = MaterialTheme.typography.titleLarge)
                SpacerH(10)
                QuizBanner()
                SpacerH(10)
                Text(
                    if (lastQuiz != null) "Last score: ${lastQuiz.score}/${lastQuiz.total}" else "12 questions",
                    color = Muted,
                )
            }
        }
        item {
            SummitButton(
                text = "Parent check-in",
                onClick = onOpenParent,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            SummitButton(
                text = "About",
                onClick = onOpenAbout,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val description = remember {
        runCatching {
            context.assets.open("full_description.txt").bufferedReader().use { it.readText() }.trim()
        }.getOrDefault("")
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("About") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            description.split(Regex("\\n\\s*\\n")).forEach { block ->
                val lines = block.trim().lines()
                val heading = lines.size == 1 && lines[0] == lines[0].uppercase() && lines[0].any { it.isLetter() }
                Text(
                    text = block.trim(),
                    style = if (heading) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                    color = if (heading) Navy else MaterialTheme.colorScheme.onBackground,
                )
            }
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
                        unitId = lesson.unitId,
                        grades = lesson.grades,
                        onClick = { onOpenLesson(lesson.id) },
                    )
                }
            } else {
                val continueId = progress.lastLessonId ?: loaded.lessons.firstOrNull()?.id
                val hereUnitId = loaded.lessons.firstOrNull { it.id == continueId }?.unitId
                items(loaded.units.size) { index ->
                    val unit = loaded.units[index]
                    val look = unitLook(unit.id)
                    val unitLessons = loaded.lessons.filter { it.unitId == unit.id }
                    val unitProgress = if (unitLessons.isEmpty()) 0f else {
                        unitLessons.map { lessonCompletion(progress.lessons[it.id]) }.average().toFloat()
                    }
                    val done = unitLessons.isNotEmpty() && unitLessons.all { lessonCompletion(progress.lessons[it.id]) >= 1f }
                    val lessonRange = unitLessons.minOfOrNull { it.number }?.let { first ->
                        val last = unitLessons.maxOf { it.number }
                        if (first == last) "Lesson $first" else "Lessons $first-$last"
                    } ?: "No lessons"
                    Column {
                        WorldMapStop(
                            unitId = unit.id,
                            title = worldTitle(unit.id),
                            subtitle = "$lessonRange · ${unit.description}",
                            progress = unitProgress,
                            done = done,
                            here = unit.id == hereUnitId,
                            alignEnd = index % 2 == 1,
                            grades = unitGrades(unitLessons),
                            onClick = { onOpenUnit(unit.id) },
                        )
                        if (index != loaded.units.lastIndex) {
                            WorldPathJoin(look.color)
                        }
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
    val look = unitLook(unit.id)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(worldTitle(unit.id), color = look.color) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item {
                WorldBanner(unitId = unit.id)
                SpacerH(14)
                Text(unit.description, color = Muted, modifier = Modifier.padding(bottom = 16.dp))
            }
            items(lessons.size) { index ->
                val lesson = lessons[index]
                val done = lessonCompletion(progress.lessons[lesson.id]) >= 1f
                CoursePathStop(
                    look = look,
                    marker = lesson.number.toString(),
                    title = lesson.title,
                    subtitle = if (done) "Completed" else "Learn, examples, practice",
                    progress = lessonCompletion(progress.lessons[lesson.id]),
                    done = done,
                    last = index == lessons.lastIndex,
                    grades = lesson.grades,
                    onClick = { onOpenLesson(lesson.id) },
                )
            }
        }
    }
}

@Composable
private fun LessonRow(number: Int, title: String, done: Boolean, unitId: String, grades: List<Int>, onClick: () -> Unit) {
    val look = unitLook(unitId)
    SummitCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberBadge(number, done, color = look.color, idle = look.soft, idleText = look.color)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(if (done) "Completed" else "Learn, examples, practice", color = Muted)
                if (grades.isNotEmpty()) {
                    SpacerH(8)
                    GradeChip(grades)
                }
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
