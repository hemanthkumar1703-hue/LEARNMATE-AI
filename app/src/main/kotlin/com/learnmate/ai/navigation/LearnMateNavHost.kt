package com.learnmate.ai.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.learnmate.ai.AppContainer
import com.learnmate.ai.core.designsystem.components.LearnMateCard
import com.learnmate.ai.core.designsystem.components.LearnMateSecondaryButton
import com.learnmate.ai.core.designsystem.components.LearnMateStatusPill
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.LearningPreferences
import com.learnmate.ai.feature.home.HomeRoute
import com.learnmate.ai.feature.home.HomeViewModel
import com.learnmate.ai.feature.onboarding.OnboardingRoute
import com.learnmate.ai.feature.onboarding.OnboardingViewModel

enum class LearnMateRoute(
    val route: String,
    val label: String,
    val icon: ImageVector? = null
) {
    ONBOARDING("onboarding", "Onboarding"),
    HOME("home", "Home", Icons.Rounded.Home),
    TUTOR("tutor", "Tutor", Icons.Rounded.AutoAwesome),
    PATHWAYS("pathways", "Pathways", Icons.Rounded.Route),
    ASSESSMENTS("assessments", "Assess", Icons.Rounded.Quiz),
    NOTES("notes", "Notes", Icons.Rounded.MenuBook),
    ANALYTICS("analytics", "Analytics");

    companion object {
        val topLevelTabs = listOf(HOME, TUTOR, PATHWAYS, ASSESSMENTS, NOTES)
    }
}

@Composable
fun LearnMateAppShell(
    appContainer: AppContainer,
    preferences: LearningPreferences?,
    deviceLabel: String,
    memoryTier: DeviceMemoryTier,
    modifier: Modifier = Modifier
) {
    if (preferences == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = if (preferences.onboardingCompleted) {
        LearnMateRoute.HOME.route
    } else {
        LearnMateRoute.ONBOARDING.route
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = preferences.onboardingCompleted &&
        currentDestination?.route != LearnMateRoute.ONBOARDING.route

    val navigateToTopLevel: (LearnMateRoute) -> Unit = { target ->
        navController.navigate(target.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    LearnMateRoute.topLevelTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTopLevel(tab) },
                            icon = {
                                tab.icon?.let { Icon(imageVector = it, contentDescription = tab.label) }
                            },
                            label = {
                                Text(text = tab.label, style = MaterialTheme.typography.labelSmall)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            composable(LearnMateRoute.ONBOARDING.route) {
                val onboardingVm: OnboardingViewModel = viewModel(
                    factory = OnboardingViewModel.Factory(appContainer.studentRepository)
                )
                OnboardingRoute(
                    viewModel = onboardingVm,
                    onCompleted = {
                        navController.navigate(LearnMateRoute.HOME.route) {
                            popUpTo(LearnMateRoute.ONBOARDING.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(LearnMateRoute.HOME.route) {
                val homeVm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(appContainer.studentRepository)
                )
                HomeRoute(
                    viewModel = homeVm,
                    onOpenTutor = { navigateToTopLevel(LearnMateRoute.TUTOR) },
                    onOpenPathways = { navigateToTopLevel(LearnMateRoute.PATHWAYS) },
                    onOpenAssessments = { navigateToTopLevel(LearnMateRoute.ASSESSMENTS) },
                    onOpenAnalytics = { navController.navigate(LearnMateRoute.ANALYTICS.route) },
                    onOpenNotes = { navigateToTopLevel(LearnMateRoute.NOTES) },
                    contentPadding = innerPadding
                )
            }

            composable(LearnMateRoute.TUTOR.route) {
                val inventory = remember { appContainer.tutorRepository.inspectDeviceAndModels() }
                val snap = inventory.deviceSnapshot
                val modelStatus = if (inventory.discoveredConfigs.isEmpty()) {
                    "No .pte model installed yet.\nExpected folder: ${inventory.modelsDirectoryPath}"
                } else {
                    "Discovered ${inventory.discoveredConfigs.size} local model(s): " +
                        inventory.discoveredConfigs.joinToString { it.displayName }
                }
                MilestoneModulePlaceholderScreen(
                    title = "Offline AI Tutor Engine Ready",
                    milestoneTag = "Milestone 3 Verified",
                    description = "ExecuTorch 1.5.1 Llama engine integrated.\n\nDevice: $deviceLabel (${snap.primaryAbi})\nRAM: ${snap.availableRamMb} MB free / ${snap.totalRamMb} MB total\nRecommended Preset: ${inventory.recommendedPreset.displayName}\nMax Context: ${snap.memoryTier.recommendedMaxSeqLen} tokens\n\n$modelStatus\n\nFull interactive AI Tutor screen arrives in Milestone 4.",
                    contentPadding = innerPadding,
                    onBackHome = { navigateToTopLevel(LearnMateRoute.HOME) }
                )
            }

            composable(LearnMateRoute.PATHWAYS.route) {
                MilestoneModulePlaceholderScreen(
                    title = "Personalized Learning Pathways",
                    milestoneTag = "Milestone 5",
                    description = "Prerequisite-aware topic graph and lesson sequencing will live here, linked to your saved subjects.",
                    contentPadding = innerPadding,
                    onBackHome = { navigateToTopLevel(LearnMateRoute.HOME) }
                )
            }

            composable(LearnMateRoute.ASSESSMENTS.route) {
                MilestoneModulePlaceholderScreen(
                    title = "Adaptive Assessments",
                    milestoneTag = "Milestone 5",
                    description = "Adaptive difficulty quizzes and prerequisite gap detection will appear here.",
                    contentPadding = innerPadding,
                    onBackHome = { navigateToTopLevel(LearnMateRoute.HOME) }
                )
            }

            composable(LearnMateRoute.NOTES.route) {
                MilestoneModulePlaceholderScreen(
                    title = "Notes & Study Material",
                    milestoneTag = "Milestone 6",
                    description = "Offline saved tutor explanations and local study pack imports will live here.",
                    contentPadding = innerPadding,
                    onBackHome = { navigateToTopLevel(LearnMateRoute.HOME) }
                )
            }

            composable(LearnMateRoute.ANALYTICS.route) {
                MilestoneModulePlaceholderScreen(
                    title = "Learning Analytics Dashboard",
                    milestoneTag = "Milestone 6",
                    description = "Mastery heatmaps, knowledge gaps, and study streak analytics will be available here.",
                    contentPadding = innerPadding,
                    onBackHome = { navigateToTopLevel(LearnMateRoute.HOME) }
                )
            }
        }
    }
}

@Composable
private fun MilestoneModulePlaceholderScreen(
    title: String,
    milestoneTag: String,
    description: String,
    contentPadding: PaddingValues,
    onBackHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LearnMateStatusPill(label = milestoneTag)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        LearnMateCard {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LearnMateSecondaryButton(
            text = "Back to Home",
            onClick = onBackHome
        )
    }
}
