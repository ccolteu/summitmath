package com.cc.summitmath.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cc.summitmath.content.PracticeItem
import com.cc.summitmath.content.weekYearLabel
import com.cc.summitmath.progress.currentDisplayWeekYear
import com.cc.summitmath.progress.weeklyTestCountdownLine
import com.cc.summitmath.ui.SummitViewModel
import com.cc.summitmath.ui.components.DifficultyChip
import com.cc.summitmath.ui.components.GradeChip
import com.cc.summitmath.ui.components.ChallengeBanner
import com.cc.summitmath.ui.components.QuizBanner
import com.cc.summitmath.ui.components.ScoreCard
import com.cc.summitmath.ui.components.ScoreSlice
import com.cc.summitmath.ui.components.SpacerH
import com.cc.summitmath.ui.components.SummitButton
import com.cc.summitmath.ui.components.SummitCard
import com.cc.summitmath.ui.components.WarmupBanner
import com.cc.summitmath.ui.components.balancedPracticeSet
import com.cc.summitmath.ui.components.scoreDetail
import com.cc.summitmath.ui.components.unitLook
import com.cc.summitmath.ui.math.LessonFigure
import com.cc.summitmath.ui.math.MathText
import com.cc.summitmath.ui.theme.Bad
import com.cc.summitmath.ui.theme.Cream
import com.cc.summitmath.ui.theme.Good
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeHubScreen(
    viewModel: SummitViewModel,
    onStart: (String?) -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val loaded = course ?: return
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Quiz") },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                QuizBanner()
            }
            item {
                val last = progress.lastSets["all"]
                SummitCard(onClick = { onStart(null) }) {
                    Text("Mixed quiz", style = MaterialTheme.typography.titleLarge)
                    Text("From every unit, easier ones first", color = Muted)
                    if (last != null) {
                        Text("Last score: ${last.score}/${last.total}", color = Navy)
                    }
                }
            }
            items(loaded.units) { unit ->
                val look = unitLook(unit.id)
                val last = progress.lastSets[unit.id]
                SummitCard(onClick = { onStart(unit.id) }) {
                    Text(unit.title, style = MaterialTheme.typography.titleMedium, color = look.color)
                    Text(unit.description, color = Muted)
                    if (last != null) {
                        Text("Last score: ${last.score}/${last.total}", color = look.color)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeSessionScreen(
    viewModel: SummitViewModel,
    unitId: String,
    onBack: () -> Unit,
) {
    var items by remember { mutableStateOf<List<PracticeItem>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val previousSet = remember(unitId) { progress.lastSets[unitId] }
    val resultTitle = when (unitId) {
        "warmup" -> "Warm-up"
        "all" -> "Mixed quiz"
        else -> course?.units?.firstOrNull { it.id == unitId }?.title ?: "Quiz set"
    }

    LaunchedEffect(unitId) {
        try {
            items = if (unitId == "warmup") {
                viewModel.warmupItems()
            } else {
                val all = viewModel.practiceItems()
                val filtered = if (unitId == "all") all else all.filter { it.unitId == unitId }
                balancedPracticeSet(filtered)
            }
        } catch (ex: Exception) {
            error = ex.message
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (unitId == "warmup") "Warm-up" else "Quiz set") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        if (unitId == "warmup") {
            WarmupBanner(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
        when {
            error != null -> CenterMessage { Text(error!!) }
            items == null -> CenterMessage { CircularProgressIndicator() }
            items!!.isEmpty() -> CenterMessage { Text("No practice questions are available yet.") }
            else -> QuestionSession(
                items = items!!,
                timedSeconds = null,
                setLabel = null,
                onAnswer = { item, correct ->
                    viewModel.recordAnswer(item.lessonId, item.exercise.id, correct, item.unitId)
                },
                resultTitle = resultTitle,
                saveMissesForWarmup = unitId != "warmup",
                lastScore = previousSet?.score,
                lastTotal = previousSet?.total,
                onFinished = { score, total, _ ->
                    viewModel.recordSet(unitId, score, total)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestScreen(
    viewModel: SummitViewModel,
    onStart: () -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val weeklyTest by viewModel.weeklyTest.collectAsState()
    val minutes = weeklyTest?.minutes ?: course?.testInfo?.minutes ?: 45
    val questionCount = weeklyTest?.questions?.size ?: course?.testInfo?.questions ?: 34

    LaunchedEffect(Unit) {
        viewModel.refreshWeeklyTest()
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Timed test") },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ChallengeBanner()
            }
            item {
                val last = progress.tests.firstOrNull()
                val weekLabel = weeklyTest?.weekYearLabel() ?: currentDisplayWeekYear().let { (week, year) ->
                    "Week $week, $year"
                }
                SummitCard {
                    Text(weekLabel, style = MaterialTheme.typography.titleLarge)
                    SpacerH(8)
                    Text(weeklyTestCountdownLine(), color = Muted)
                    SpacerH(8)
                    Text("$questionCount questions · $minutes minutes · 4 choices each", color = Muted)
                    SpacerH(8)
                    Text("Work at a steady pace. There is no penalty for guessing, so answer every question.")
                    if (last != null) {
                        SpacerH(8)
                        Text("Last score: ${last.score}/${last.total}", color = Navy)
                    }
                    SpacerH(16)
                    SummitButton(
                        text = "Start test",
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (progress.tests.isNotEmpty()) {
                item { Text("Recent scores", style = MaterialTheme.typography.titleMedium) }
                items(progress.tests) { attempt ->
                    SummitCard {
                        Text("${attempt.score} / ${attempt.total}", style = MaterialTheme.typography.titleLarge)
                        Text(formatDate(attempt.date), color = Muted)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestRunScreen(
    viewModel: SummitViewModel,
    onFinished: () -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val weeklyTest by viewModel.weeklyTest.collectAsState()
    val previousTest = remember { progress.tests.firstOrNull() }
    var items by remember { mutableStateOf<List<PracticeItem>?>(null) }
    val minutes = weeklyTest?.minutes ?: course?.testInfo?.minutes ?: 45

    LaunchedEffect(Unit) {
        items = viewModel.timedTestItems()
    }

    val weekLabel = weeklyTest?.weekYearLabel() ?: currentDisplayWeekYear().let { (week, year) ->
        "Week $week, $year"
    }
    Column(Modifier.fillMaxSize()) {
        val loaded = items
        when {
            loaded == null -> {
                TopAppBar(
                    title = { Text(weekLabel) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
                )
                CenterMessage { CircularProgressIndicator() }
            }
            loaded.isEmpty() -> {
                TopAppBar(
                    title = { Text(weekLabel) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
                )
                CenterMessage { Text("Add lesson practice questions before taking a test.") }
            }
            else -> QuestionSession(
                items = loaded,
                timedSeconds = minutes * 60,
                setLabel = null,
                headerTitle = weekLabel,
                onAnswer = { item, correct ->
                    viewModel.recordAnswer(item.lessonId, item.exercise.id, correct, item.unitId)
                },
                resultTitle = weeklyTest?.weekYearLabel() ?: "Timed test",
                lastScore = previousTest?.score,
                lastTotal = previousTest?.total,
                onFinished = { score, total, seconds ->
                    viewModel.recordTest(score, total, seconds)
                },
            )
        }
    }
}

@Composable
private fun QuestionSession(
    items: List<PracticeItem>,
    timedSeconds: Int?,
    setLabel: String? = null,
    headerTitle: String? = null,
    resultTitle: String = "This set",
    saveMissesForWarmup: Boolean = true,
    lastScore: Int? = null,
    lastTotal: Int? = null,
    onAnswer: (PracticeItem, Boolean) -> Unit = { _, _ -> },
    onFinished: (score: Int, total: Int, seconds: Int) -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<String?>(null) }
    var answers by remember { mutableStateOf(mapOf<Int, String>()) }
    var finished by remember { mutableStateOf(false) }
    var remaining by remember { mutableIntStateOf(timedSeconds ?: 0) }
    val startedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val resultsScroll = rememberScrollState()
    var resultsSaved by remember { mutableStateOf(false) }
    var recorded by remember { mutableStateOf(setOf<Int>()) }
    val reviewing = timedSeconds == null

    fun recordQuestion(questionIndex: Int, choice: String?) {
        if (questionIndex in recorded) return
        val item = items[questionIndex]
        recorded = recorded + questionIndex
        if (choice != null) {
            answers = answers + (questionIndex to choice)
            onAnswer(item, choice == item.exercise.answerId)
        } else if (timedSeconds != null) {
            onAnswer(item, false)
        }
    }

    LaunchedEffect(timedSeconds) {
        if (timedSeconds != null) {
            while (remaining > 0 && !finished) {
                delay(1000)
                remaining -= 1
            }
            if (!finished) {
                items.indices.forEach { questionIndex ->
                    val choice = answers[questionIndex] ?: if (questionIndex == index) selected else null
                    recordQuestion(questionIndex, choice)
                }
                finished = true
            }
        }
    }

    if (finished) {
        val score = items.indices.count { answers[it] == items[it].exercise.answerId }
        val seconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
        LaunchedEffect(Unit) {
            if (!resultsSaved) {
                resultsSaved = true
                onFinished(score, items.size, seconds)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(resultsScroll)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val misses = items.size - score
            ScoreCard(
                title = resultTitle,
                score = score,
                total = items.size,
                detail = scoreDetail(misses, saveMissesForWarmup),
                timeText = formatPracticeSeconds(seconds),
                slices = difficultySlices(items, answers),
                accent = Navy,
                lastScore = lastScore,
                lastTotal = lastTotal,
            )
            items.forEachIndexed { i, item ->
                key(item.lessonId, item.exercise.id) {
                    val chosen = answers[i]
                    val correct = chosen == item.exercise.answerId
                    SummitCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.lessonTitle, color = Muted, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                GradeChip(item.exercise.grades)
                                DifficultyChip(item.exercise.difficulty)
                            }
                        }
                        SpacerH(6)
                        MathText(item.exercise.prompt)
                        item.exercise.figure?.let { figure ->
                            SpacerH(8)
                            LessonFigure(figure)
                        }
                        SpacerH(6)
                        Text(
                            if (correct) "Correct" else "Your answer: ${chosen?.uppercase() ?: "blank"} · Correct: ${item.exercise.answerId.uppercase()}",
                            color = if (correct) Good else Bad,
                        )
                        SpacerH(6)
                        MathText(item.exercise.explanation)
                    }
                }
            }
        }
        return
    }

    val item = items[index]
    Column(Modifier.fillMaxSize()) {
        if (!headerTitle.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    headerTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (timedSeconds != null) {
                    Text(
                        formatTime(remaining),
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Question ${index + 1} of ${items.size}", color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GradeChip(item.exercise.grades)
                    DifficultyChip(item.exercise.difficulty)
                }
            }
            if (!setLabel.isNullOrBlank()) {
                Text(setLabel, color = Navy)
            }
            SpacerH(8)
            MathText(item.exercise.prompt, textSizeSp = 18)
            item.exercise.figure?.let { figure ->
                SpacerH(10)
                LessonFigure(figure)
            }
        }
        itemsIndexed(item.exercise.choices) { _, choice ->
            ChoiceRow(
                letter = choice.id.uppercase(),
                text = choice.text,
                selected = selected == choice.id,
                checked = false,
                correct = false,
                onClick = { selected = choice.id },
            )
        }
        item {
            SummitButton(
                text = if (index == items.lastIndex) "Finish" else "Next",
                onClick = {
                    recordQuestion(index, selected)
                    if (index == items.lastIndex) {
                        if (timedSeconds != null) {
                            items.indices.forEach { questionIndex ->
                                recordQuestion(questionIndex, answers[questionIndex])
                            }
                        }
                        finished = true
                    } else {
                        index += 1
                        selected = answers[index]
                    }
                },
                enabled = selected != null || timedSeconds != null,
                modifier = Modifier.fillMaxWidth(),
            )
            if (reviewing) {
                // Practice sessions still move one question at a time, then review at the end.
            }
        }
        }
    }
}

private fun formatTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

private fun formatPracticeSeconds(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (minutes == 0) "$seconds sec" else "$minutes min $seconds sec"
}

private fun difficultySlices(items: List<PracticeItem>, answers: Map<Int, String>): List<ScoreSlice> {
    return listOf("easy" to "Easy", "medium" to "Medium", "hard" to "Hard").mapNotNull { (level, label) ->
        val indexed = items.withIndex().filter { it.value.exercise.difficulty.equals(level, ignoreCase = true) }
        if (indexed.isEmpty()) return@mapNotNull null
        val correct = indexed.count { answers[it.index] == it.value.exercise.answerId }
        ScoreSlice(label, correct, indexed.size)
    }
}

private fun formatDate(time: Long): String {
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(time))
}
