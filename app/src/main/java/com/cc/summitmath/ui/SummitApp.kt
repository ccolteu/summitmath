package com.cc.summitmath.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cc.summitmath.ui.screens.AboutScreen
import com.cc.summitmath.ui.screens.HomeScreen
import com.cc.summitmath.ui.screens.LearnScreen
import com.cc.summitmath.ui.screens.LessonScreen
import com.cc.summitmath.ui.screens.ParentScreen
import com.cc.summitmath.ui.screens.PracticeHubScreen
import com.cc.summitmath.ui.screens.PracticeSessionScreen
import com.cc.summitmath.ui.screens.ProfileScreen
import com.cc.summitmath.ui.screens.ProgressScreen
import com.cc.summitmath.ui.screens.TestRunScreen
import com.cc.summitmath.ui.screens.TestScreen
import com.cc.summitmath.ui.screens.UnitScreen
import com.cc.summitmath.ui.theme.Cream

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = route != "home"
    }
}

@Composable
fun SummitApp(viewModel: SummitViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()
    val tabs = listOf(
        Tab("home", "Home", Icons.Outlined.Home),
        Tab("learn", "Learn", Icons.AutoMirrored.Outlined.MenuBook),
        Tab("practice", "Quiz", Icons.Outlined.Quiz),
        Tab("test", "Test", Icons.Outlined.Timer),
    )
    val progress by viewModel.progress.collectAsState()
    val progressLoaded by viewModel.progressLoaded.collectAsState()
    val showBar = progressLoaded && progress.profileComplete && (tabs.any { currentRoute == it.route } || currentRoute == "progress")

    if (!progressLoaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    if (!progress.profileComplete) {
        ProfileScreen(
            viewModel = viewModel,
            firstRun = true,
            onDone = {},
        )
        return
    }

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = Cream) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenLearn = { navController.navigateToTab("learn") },
                    onOpenLesson = { navController.navigate("lesson/$it") },
                    onOpenPractice = { navController.navigateToTab("practice") },
                    onOpenWarmup = { navController.navigate("practice/session/warmup") },
                    onOpenTest = { navController.navigateToTab("test") },
                    onOpenProgress = { navController.navigate("progress") },
                    onOpenParent = { navController.navigate("parent") },
                    onOpenAbout = { navController.navigate("about") },
                    onOpenProfile = { navController.navigate("profile") },
                )
            }
            composable("learn") {
                LearnScreen(
                    viewModel = viewModel,
                    onOpenUnit = { navController.navigate("unit/$it") },
                    onOpenLesson = { navController.navigate("lesson/$it") },
                )
            }
            composable(
                "unit/{unitId}",
                arguments = listOf(navArgument("unitId") { type = NavType.StringType }),
            ) { entry ->
                UnitScreen(
                    viewModel = viewModel,
                    unitId = entry.arguments?.getString("unitId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenLesson = { navController.navigate("lesson/$it") },
                )
            }
            composable(
                "lesson/{lessonId}",
                arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
            ) { entry ->
                LessonScreen(
                    viewModel = viewModel,
                    lessonId = entry.arguments?.getString("lessonId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenLesson = { id ->
                        navController.navigate("lesson/$id") {
                            popUpTo("lesson/${entry.arguments?.getString("lessonId")}") { inclusive = true }
                        }
                    },
                )
            }
            composable("practice") {
                PracticeHubScreen(
                    viewModel = viewModel,
                    onStart = { unitId -> navController.navigate("practice/session/${unitId ?: "all"}") },
                )
            }
            composable(
                "practice/session/{unitId}",
                arguments = listOf(navArgument("unitId") { type = NavType.StringType }),
            ) { entry ->
                PracticeSessionScreen(
                    viewModel = viewModel,
                    unitId = entry.arguments?.getString("unitId").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable("test") {
                TestScreen(
                    viewModel = viewModel,
                    onStart = { navController.navigate("test/run") },
                )
            }
            composable("test/run") {
                TestRunScreen(
                    viewModel = viewModel,
                    onFinished = {
                        navController.navigate("test") {
                            popUpTo("test") { inclusive = true }
                        }
                    },
                )
            }
            composable("progress") {
                ProgressScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenLesson = { navController.navigate("lesson/$it") },
                )
            }
            composable("parent") {
                ParentScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("about") {
                AboutScreen(onBack = { navController.popBackStack() })
            }
            composable("profile") {
                ProfileScreen(
                    viewModel = viewModel,
                    firstRun = false,
                    onDone = { navController.popBackStack() },
                    onOpenLesson = { navController.navigate("lesson/$it") },
                )
            }
        }
    }
}
