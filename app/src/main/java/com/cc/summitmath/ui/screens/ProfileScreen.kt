package com.cc.summitmath.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cc.summitmath.progress.avatarUnlockHint
import com.cc.summitmath.progress.avatarUnlocked
import com.cc.summitmath.progress.lessonCompletion
import com.cc.summitmath.ui.SummitViewModel
import com.cc.summitmath.ui.components.SkillLesson
import com.cc.summitmath.ui.components.SkillPath
import com.cc.summitmath.ui.components.SkillWorld
import com.cc.summitmath.ui.components.SpacerH
import com.cc.summitmath.ui.components.StudentAvatar
import com.cc.summitmath.ui.components.SummitButton
import com.cc.summitmath.ui.components.studentAvatars
import com.cc.summitmath.ui.components.worldTitle
import com.cc.summitmath.ui.theme.Cream
import com.cc.summitmath.ui.theme.Muted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: SummitViewModel,
    firstRun: Boolean,
    onDone: () -> Unit,
    onOpenLesson: ((String) -> Unit)? = null,
) {
    val progress by viewModel.progress.collectAsState()
    val course by viewModel.course.collectAsState()
    var name by remember(progress.studentName) { mutableStateOf(progress.studentName) }
    var avatarId by remember(progress.avatarId) { mutableStateOf(progress.avatarId.ifBlank { "star" }) }
    val cleaned = name.trim()
    val selectedUnlocked = avatarUnlocked(avatarId, course, progress)
    var tab by rememberSaveable { mutableStateOf(0) }
    val showTabs = !firstRun && onOpenLesson != null

    Column(
        Modifier
            .fillMaxSize()
            .background(Cream)
            .then(if (firstRun) Modifier.navigationBarsPadding() else Modifier),
    ) {
        TopAppBar(
            title = { Text(if (firstRun) "Welcome" else "Profile") },
            navigationIcon = {
                if (!firstRun) {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream),
        )
        if (showTabs) {
            TabRow(selectedTabIndex = tab, containerColor = Cream) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Name") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Skill tree") })
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!showTabs || tab == 0) {
                Text(
                    if (firstRun) "What should we call you?" else "Change your name",
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Text("Pick an avatar", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    studentAvatars.forEach { option ->
                        val unlocked = avatarUnlocked(option.id, course, progress)
                        Box(
                            Modifier.clickable(enabled = unlocked) { avatarId = option.id },
                        ) {
                            StudentAvatar(option.id, size = 64, selected = avatarId == option.id, locked = !unlocked)
                        }
                    }
                }
                studentAvatars.filter { !avatarUnlocked(it.id, course, progress) }.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StudentAvatar(option.id, size = 52, locked = true, showLockBadge = false)
                        Text(avatarUnlockHint(option.id).orEmpty(), color = Muted)
                    }
                }
                SpacerH(8)
                SummitButton(
                    text = "Save",
                    onClick = {
                        viewModel.saveProfile(cleaned, avatarId)
                        onDone()
                    },
                    enabled = cleaned.isNotEmpty() && selectedUnlocked,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (firstRun) {
                    TextButton(
                        onClick = {
                            viewModel.skipProfile()
                            onDone()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Skip")
                    }
                }
            } else {
                val loaded = course
                val openLesson = onOpenLesson
                if (loaded != null && openLesson != null) {
                    SkillPath(
                        worlds = loaded.units.map { unit ->
                            SkillWorld(
                                unitId = unit.id,
                                title = worldTitle(unit.id),
                                lessons = loaded.lessons.filter { it.unitId == unit.id }.map { lesson ->
                                    SkillLesson(
                                        id = lesson.id,
                                        number = lesson.number,
                                        done = lessonCompletion(progress.lessons[lesson.id]) >= 1f,
                                    )
                                },
                            )
                        },
                        onOpenLesson = openLesson,
                    )
                }
            }
        }
    }
}
