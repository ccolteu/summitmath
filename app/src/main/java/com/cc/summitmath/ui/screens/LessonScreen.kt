package com.cc.summitmath.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.cc.summitmath.content.Exercise
import com.cc.summitmath.content.Figure
import com.cc.summitmath.content.Lesson
import com.cc.summitmath.content.WorkedExample
import com.cc.summitmath.ui.SummitViewModel
import com.cc.summitmath.progress.lessonCompletion
import com.cc.summitmath.progress.previousPracticeScore
import com.cc.summitmath.ui.components.CorrectCelebration
import com.cc.summitmath.ui.components.DifficultyChip
import com.cc.summitmath.ui.components.GradeChip
import com.cc.summitmath.ui.components.KindChip
import com.cc.summitmath.ui.components.LessonFinishedBanner
import com.cc.summitmath.ui.components.ScoreCard
import com.cc.summitmath.ui.components.ScoreSlice
import com.cc.summitmath.ui.components.SpacerH
import com.cc.summitmath.ui.components.SummitButton
import com.cc.summitmath.ui.components.SummitCard
import com.cc.summitmath.ui.components.difficultyRank
import com.cc.summitmath.ui.components.rememberShortCelebration
import com.cc.summitmath.ui.components.scoreDetail
import com.cc.summitmath.ui.components.unitLook
import com.cc.summitmath.ui.math.LessonFigure
import com.cc.summitmath.ui.math.MathText
import com.cc.summitmath.ui.math.containsMathMarkup
import com.cc.summitmath.ui.theme.Bad
import com.cc.summitmath.ui.theme.Card
import com.cc.summitmath.ui.theme.Cream
import com.cc.summitmath.ui.theme.Good
import com.cc.summitmath.ui.theme.Line
import com.cc.summitmath.ui.theme.Muted
import com.cc.summitmath.ui.theme.Navy
import com.cc.summitmath.ui.theme.SoftNavy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonScreen(
    viewModel: SummitViewModel,
    lessonId: String,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val course by viewModel.course.collectAsState()
    val progress by viewModel.progress.collectAsState()
    var lesson by remember { mutableStateOf<Lesson?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    val learnScroll = remember(lessonId) { ScrollState(0) }
    val examplesScroll = remember(lessonId) { ScrollState(0) }
    val practiceScroll = remember(lessonId) { ScrollState(0) }

    LaunchedEffect(lessonId) {
        try {
            lesson = viewModel.lesson(lessonId)
            viewModel.markVisit(lessonId)
        } catch (ex: Exception) {
            error = ex.message
        }
    }

    val loaded = lesson
    val look = unitLook(loaded?.unitId ?: course?.lessons?.firstOrNull { it.id == lessonId }?.unitId.orEmpty())
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(loaded?.title ?: "Lesson", color = look.color) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        when {
            error != null -> CenterMessage { Text(error!!) }
            loaded == null -> CenterMessage { CircularProgressIndicator() }
            else -> {
                val lessonProgress = progress.lessons[loaded.id]
                val practiceDone = (lessonProgress?.practiceTotal ?: 0) > 0 &&
                    (lessonProgress?.practiceBest ?: 0) >= (lessonProgress?.practiceTotal ?: 0)
                TabRow(selectedTabIndex = tab, containerColor = Cream) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(if (lessonProgress?.theoryRead == true) "Learn ✓" else "Learn") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(if (lessonProgress?.examplesViewed == true) "Examples ✓" else "Examples") })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(if (practiceDone) "Practice ✓" else "Practice") })
                }
                when (tab) {
                    0 -> LearnTab(loaded, learnScroll) {
                        viewModel.markTheoryRead(loaded.id)
                        tab = 1
                    }
                    1 -> ExamplesTab(loaded, examplesScroll) {
                        viewModel.markExamplesViewed(loaded.id)
                        tab = 2
                    }
                    else -> PracticeTab(
                        loaded,
                        viewModel,
                        course?.lessons.orEmpty().map { it.id },
                        practiceScroll,
                        alreadyComplete = lessonCompletion(progress.lessons[loaded.id]) >= 1f,
                        onOpenLesson,
                    )
                }
            }
        }
    }
}

@Composable
private fun LearnTab(lesson: Lesson, scrollState: ScrollState, onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val leadFigure = lessonLeadFigure(lesson)
        if (leadFigure != null) {
            SummitCard {
                Text("See the idea", style = MaterialTheme.typography.titleMedium)
                SpacerH(8)
                LessonFigure(leadFigure)
            }
        }
        MathText(lesson.summary)
        SpacerH(8)
        if (lesson.grades.isNotEmpty()) {
            GradeChip(lesson.grades)
            SpacerH(8)
        }
        Text("About ${lesson.estimatedMinutes} minutes", color = Navy)
        if (lesson.objectives.isNotEmpty()) {
            SummitCard {
                Text("You will be able to", style = MaterialTheme.typography.titleMedium)
                SpacerH(8)
                lesson.objectives.forEach { MathText(it) }
            }
        }
        lesson.theory.forEachIndexed { index, block ->
            key(lesson.id, "theory", index, block.title, block.body) {
                SummitCard {
                    KindChip(block.kind)
                    if (!block.title.isNullOrBlank()) {
                        SpacerH(8)
                        LessonHeading(block.title)
                    }
                    SpacerH(8)
                    MathText(block.body)
                    block.figure?.takeIf { it != leadFigure }?.let { figure ->
                        SpacerH(10)
                        LessonFigure(figure)
                    }
                }
            }
        }
        SummitButton(
            text = "See worked examples",
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ExamplesTab(lesson: Lesson, scrollState: ScrollState, onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        lesson.examples.forEachIndexed { index, example ->
            key(example.id) {
                SummitCard {
                    Text("Example ${index + 1}", color = Navy, style = MaterialTheme.typography.labelLarge)
                    val heading = exampleTitleIfDistinct(example.title, example.prompt)
                    if (heading != null) {
                        SpacerH(4)
                        LessonHeading(heading)
                    }
                    SpacerH(8)
                    MathText(example.prompt)
                    example.figure?.let { figure ->
                        SpacerH(10)
                        LessonFigure(figure)
                    }
                    SpacerH(8)
                    example.steps.forEachIndexed { stepIndex, step ->
                        Text("Step ${stepIndex + 1}", color = Muted, style = MaterialTheme.typography.labelLarge)
                        MathText(step)
                        SpacerH(6)
                    }
                    Text("Answer", color = Good, style = MaterialTheme.typography.labelLarge)
                    MathText(example.answer)
                }
            }
        }
        SummitButton(
            text = "Try practice questions",
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PracticeTab(
    lesson: Lesson,
    viewModel: SummitViewModel,
    lessonIds: List<String>,
    scrollState: ScrollState,
    alreadyComplete: Boolean,
    onOpenLesson: (String) -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<String?>(null) }
    var checked by remember { mutableStateOf(false) }
    var attempts by remember { mutableIntStateOf(0) }
    var firstWrongId by remember { mutableStateOf<String?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var missedIds by remember { mutableStateOf(setOf<String>()) }
    var retryIds by remember { mutableStateOf<Set<String>?>(null) }
    val startedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var finishedSeconds by remember { mutableIntStateOf(0) }
    val startedComplete = remember(lesson.id) { alreadyComplete }
    val progress by viewModel.progress.collectAsState()
    val previousScore = remember(lesson.id) { previousPracticeScore(progress.lessons[lesson.id]) }
    val allExercises = remember(lesson.id, lesson.exercises) {
        lesson.exercises.sortedBy { difficultyRank(it.difficulty) }
    }
    val exercises = remember(allExercises, retryIds) {
        val retry = retryIds
        if (retry == null) allExercises else allExercises.filter { it.id in retry }
    }
    if (allExercises.isEmpty()) {
        CenterMessage { Text("Practice questions for this lesson are still being added.") }
        return
    }

    val exercise = exercises.getOrNull(index)
    val hintStep = remember(lesson.id, exercise?.id) { exercise?.let { hintStepFor(it) } }
    LaunchedEffect(index, attempts, checked, finished) {
        if (finished) return@LaunchedEffect
        if (attempts == 0) {
            scrollState.scrollTo(0)
        } else {
            delay(280)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    if (finished) {
        val nextId = lessonIds.getOrNull(lessonIds.indexOf(lesson.id) + 1)
        val missedCount = missedIds.size
        val look = unitLook(lesson.unitId)
        val lessonProgress = progress.lessons[lesson.id]
        val lessonFinished = !startedComplete &&
            retryIds == null &&
            lessonProgress?.theoryRead == true &&
            lessonProgress.examplesViewed &&
            score.toFloat() / exercises.size.coerceAtLeast(1) >= 0.7f
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LessonFinishedBanner(visible = lessonFinished, lessonTitle = lesson.title)
            ScoreCard(
                title = if (retryIds == null) "Practice complete" else "Retry complete",
                score = score,
                total = exercises.size,
                detail = scoreDetail(missedCount, saveMisses = true),
                timeText = formatPracticeTime(finishedSeconds),
                slices = practiceSlices(exercises, missedIds),
                accent = look.color,
                lastScore = if (retryIds == null) previousScore?.score else null,
                lastTotal = if (retryIds == null) previousScore?.total else null,
            )
            if (missedCount > 0) {
                SummitButton(
                    text = if (missedCount == 1) "Retry the 1 you missed" else "Retry the $missedCount you missed",
                    onClick = {
                        retryIds = missedIds
                        missedIds = emptySet()
                        index = 0
                        selected = null
                        checked = false
                        attempts = 0
                        firstWrongId = null
                        score = 0
                        finished = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (nextId != null) {
                SummitButton(
                    text = "Next lesson",
                    onClick = { onOpenLesson(nextId) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }

    val current = exercise ?: return
    fun goToNextQuestion() {
        if (index == exercises.lastIndex) {
            if (retryIds == null) {
                viewModel.recordPractice(lesson.id, score, exercises.size)
            }
            finishedSeconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
            finished = true
        } else {
            index += 1
            selected = null
            checked = false
            attempts = 0
            firstWrongId = null
        }
    }
    val answeredCorrect = checked && selected == current.answerId
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Question ${index + 1} of ${exercises.size}", color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GradeChip(current.grades.ifEmpty { lesson.grades })
                DifficultyChip(current.difficulty)
            }
        }
        if (retryIds != null) {
            Text(
                "Retry · ${exercises.size} ${if (exercises.size == 1) "question" else "questions"}",
                color = Navy,
            )
        }
        SpacerH(8)
        MathText(current.prompt, textSizeSp = 18)
        current.figure?.let { figure ->
            SpacerH(10)
            LessonFigure(figure)
        }
        current.choices.forEach { choice ->
            key(current.id, choice.id) {
                ChoiceRow(
                    letter = choice.id.uppercase(),
                    text = choice.text,
                    selected = selected == choice.id,
                    checked = checked,
                    correct = choice.id == current.answerId,
                    wrong = choice.id == firstWrongId,
                    revealCorrect = checked,
                    onClick = { if (!checked) selected = choice.id },
                )
            }
        }
        CorrectCelebration(visible = rememberShortCelebration(if (answeredCorrect) current.id else null))
        if (attempts > 0) {
            val correct = selected == current.answerId
            SummitCard {
                Text(
                    if (checked && correct) "Correct" else "Not quite",
                    color = if (checked && correct) Good else Bad,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (!checked && hintStep != null) {
                    SpacerH(8)
                    Text("First step", color = Navy, style = MaterialTheme.typography.labelLarge)
                    MathText(hintStep)
                }
                if (checked) {
                    SpacerH(8)
                    MathText(current.explanation)
                }
            }
        }
        if (!checked) {
            SummitButton(
                text = "Check answer",
                onClick = {
                    val correct = selected == current.answerId
                    val nextAttempts = attempts + 1
                    attempts = nextAttempts
                    if (correct) {
                        checked = true
                        score += 1
                        missedIds = missedIds - current.id
                        viewModel.recordAnswer(lesson.id, current.id, true, lesson.unitId)
                    } else if (nextAttempts == 1) {
                        firstWrongId = selected
                        selected = null
                        viewModel.recordAnswer(lesson.id, current.id, false, lesson.unitId)
                    } else {
                        checked = true
                        missedIds = missedIds + current.id
                        viewModel.recordAnswer(lesson.id, current.id, false, lesson.unitId)
                    }
                },
                enabled = selected != null && selected != firstWrongId,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            SummitButton(
                text = if (index == exercises.lastIndex) "See results" else "Next question",
                onClick = { goToNextQuestion() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ChoiceRow(
    letter: String,
    text: String,
    selected: Boolean,
    checked: Boolean,
    correct: Boolean,
    wrong: Boolean = false,
    revealCorrect: Boolean = true,
    onClick: () -> Unit,
) {
    val showCorrect = checked && revealCorrect && correct
    val showWrong = wrong || (checked && revealCorrect && selected && !correct)
    val border = when {
        showCorrect -> Good
        showWrong -> Bad
        selected -> Navy
        else -> Line
    }
    val background = when {
        showCorrect -> Good.copy(alpha = 0.12f)
        showWrong -> Bad.copy(alpha = 0.12f)
        selected -> SoftNavy
        else -> Card
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .border(1.5.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(letter, color = Navy, style = MaterialTheme.typography.titleMedium)
        MathText(text, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun LessonHeading(text: String) {
    if (containsMathMarkup(text)) {
        MathText(text, textSizeSp = 16, fontWeight = 600)
    } else {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

private fun lessonLeadFigure(lesson: Lesson): Figure? {
    return lesson.theory.firstOrNull { it.figure != null }?.figure
        ?: lesson.examples.firstOrNull { it.figure != null }?.figure
}

private fun hintStepFor(exercise: Exercise): String? {
    return firstSentence(exercise.explanation)
}

private fun hintFigureFor(lesson: Lesson, exercise: Exercise): Figure? {
    if (exercise.figure != null) return null
    bestMatchingExample(lesson, exercise)?.figure?.let { return it }
    val query = contentTokens(exercise.prompt)
    val theoryFigure = lesson.theory
        .mapNotNull { block ->
            val figure = block.figure ?: return@mapNotNull null
            val score = query.intersect(contentTokens((block.title ?: "") + " " + block.body + " " + (figure.caption ?: ""))).size
            if (score >= 2) figure to score else null
        }
        .maxByOrNull { it.second }
        ?.first
    return theoryFigure ?: lessonLeadFigure(lesson)
}

private fun bestMatchingExample(lesson: Lesson, exercise: Exercise): WorkedExample? {
    val query = contentTokens(exercise.prompt)
    return lesson.examples
        .map { example ->
            val haystack = contentTokens(example.title + " " + example.prompt)
            example to query.intersect(haystack).size
        }
        .filter { it.second >= 2 }
        .maxByOrNull { it.second }
        ?.first
}

private fun firstSentence(text: String): String? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val match = Regex("""^(.+?[.!?])(\s|$)""").find(trimmed)
    return match?.groupValues?.get(1) ?: trimmed
}

private fun restAfterFirstSentence(text: String): String {
    val trimmed = text.trim()
    val first = firstSentence(trimmed) ?: return trimmed
    return trimmed.removePrefix(first).trim().ifBlank { trimmed }
}

private fun contentTokens(text: String): Set<String> {
    val stop = setOf(
        "the", "and", "for", "that", "with", "from", "this", "which", "what", "when",
        "then", "than", "into", "your", "have", "has", "are", "was", "were", "will",
        "must", "true", "find", "show", "each", "also", "only", "same", "does", "did",
        "not", "but", "one", "two", "its", "you", "can", "how", "why", "who",
        "after", "change", "match", "they", "about", "here", "check", "statement",
        "figure", "figures", "triangle", "triangles", "angle", "angles", "side", "sides",
        "point", "points", "image", "equal",
    )
    return normalizeExampleText(text)
        .split(" ")
        .filter { it.length >= 3 && it !in stop }
        .toSet()
}

private fun practiceSlices(exercises: List<Exercise>, missedIds: Set<String>): List<ScoreSlice> {
    return listOf("easy" to "Easy", "medium" to "Medium", "hard" to "Hard").mapNotNull { (level, label) ->
        val group = exercises.filter { it.difficulty.equals(level, ignoreCase = true) }
        if (group.isEmpty()) return@mapNotNull null
        ScoreSlice(label, group.count { it.id !in missedIds }, group.size)
    }
}

private fun formatPracticeTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (minutes == 0) "$seconds sec" else "$minutes min $seconds sec"
}

private fun exampleTitleIfDistinct(title: String, prompt: String): String? {
    val heading = title.trim()
    if (heading.isEmpty()) return null
    val normalizedTitle = normalizeExampleText(heading)
    val normalizedPrompt = normalizeExampleText(prompt)
    if (normalizedTitle.isEmpty()) return null
    if (normalizedTitle == normalizedPrompt) return null
    if (normalizedPrompt.contains(normalizedTitle) || normalizedTitle.contains(normalizedPrompt)) return null
    val titleTokens = normalizedTitle.split(" ").filter { it.length > 1 || it.first().isDigit() }
    if (titleTokens.isEmpty()) return null
    val promptTokens = normalizedPrompt.split(" ").toSet()
    val overlap = titleTokens.count { it in promptTokens }.toFloat() / titleTokens.size
    if (overlap >= 0.75f) return null
    return heading.replace(Regex("""^Example\s+\d+[.:]?\s*""", RegexOption.IGNORE_CASE), "").ifBlank { null }
}

private fun normalizeExampleText(text: String): String {
    return text
        .lowercase()
        .replace(Regex("""^example\s+\d+[.:]?\s*"""), "")
        .replace("$", "")
        .replace("\\times", "x")
        .replace("×", "x")
        .replace("\\div", " ")
        .replace("÷", " ")
        .replace("−", "-")
        .replace(Regex("""\\[a-zA-Z]+"""), " ")
        .replace(Regex("""[{}\\]"""), " ")
        .replace(Regex("""[^a-z0-9]+"""), " ")
        .trim()
        .replace(Regex("""\s+"""), " ")
}
