package com.fittrack.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fittrack.FitTrackApplication
import com.fittrack.domain.model.PlanTemplate
import com.fittrack.ui.screens.ai.AiScreen
import com.fittrack.ui.screens.history.HistoryScreen
import com.fittrack.ui.screens.settings.SettingsScreen
import com.fittrack.ui.screens.train.TrainTab
import com.fittrack.ui.screens.training.TrainingScreen

sealed class Screen(val route: String, val label: String) {
    data object Train : Screen("train", "训练")
    data object Ai : Screen("ai", "分析")
    data object Training : Screen("training/{templateId}", "训练中") {
        fun createRoute(templateId: Int) = "training/$templateId"
    }
    data object History : Screen("history", "历史")
    data object Settings : Screen("settings", "设置")
}

@Composable
fun FitTrackNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val mainTabs = listOf(
        Screen.Train.route,
        Screen.Ai.route,
        Screen.History.route,
        Screen.Settings.route
    )
    val showBottomBar = currentRoute in mainTabs

    // Synchronous cache: set by TrainTab before navigatation,
    // so TrainingScreen gets template data on frame 1 (no pop-in)
    var pendingTrainingTemplate by remember { mutableStateOf<PlanTemplate?>(null) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val items = listOf(
                        Triple(Screen.Train, Icons.Default.FitnessCenter, "训练"),
                        Triple(Screen.Ai, Icons.Default.AutoAwesome, "分析"),
                        Triple(Screen.History, Icons.Default.History, "历史"),
                        Triple(Screen.Settings, Icons.Default.Settings, "设置")
                    )
                    items.forEach { (screen, icon, label) ->
                        NavigationBarItem(
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Screen.Train.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Screen.Train.route) {
                val context = LocalContext.current
                val app = context.applicationContext as FitTrackApplication
                TrainTab(
                    repository = app.repository,
                    onStartTraining = { template ->
                        // Store template synchronously before navigate —
                        // Training route reads it from this cache on frame 1
                        pendingTrainingTemplate = template
                        navController.navigate(Screen.Training.createRoute(template.id))
                    }
                )
            }

            composable(Screen.Ai.route) {
                AiScreen()
            }

            composable(
                route = Screen.Training.route,
                arguments = listOf(navArgument("templateId") { type = NavType.IntType }),
                enterTransition = {
                    fadeIn(animationSpec = tween(300, delayMillis = 50))
                },
                exitTransition = { fadeOut(animationSpec = tween(150)) }
            ) { backStackEntry ->
                val context = LocalContext.current
                val app = context.applicationContext as FitTrackApplication
                val templateId = backStackEntry.arguments?.getInt("templateId") ?: 0

                // Read template synchronously from pendingTrainingTemplate
                // (set by TrainTab before navigatation — available from frame 1)
                val template = remember(templateId) {
                    pendingTrainingTemplate.takeIf { it?.id == templateId }
                }

                if (template != null) {
                    TrainingScreen(
                        templateName = template.name,
                        exercises = template.exercises,
                        repository = app.repository,
                        onTrainingComplete = {
                            navController.popBackStack(Screen.Train.route, inclusive = false)
                        },
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable(Screen.History.route) {
                HistoryScreen()
            }

            composable(Screen.Settings.route) {
                SettingsScreen()
            }
        }
    }
}
