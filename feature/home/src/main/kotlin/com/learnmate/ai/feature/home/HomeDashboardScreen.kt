package com.learnmate.ai.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.learnmate.ai.core.designsystem.components.LearnMateCard
import com.learnmate.ai.core.designsystem.components.LearnMatePrimaryButton
import com.learnmate.ai.core.designsystem.components.LearnMateProgressBar
import com.learnmate.ai.core.designsystem.components.LearnMateSecondaryButton
import com.learnmate.ai.core.designsystem.components.LearnMateStatusPill
import com.learnmate.ai.core.model.HomeDashboardData

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenTutor: () -> Unit,
    onOpenPathways: () -> Unit,
    onOpenAssessments: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenNotes: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        HomeUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        HomeUiState.Empty -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                LearnMateCard {
                    Text(
                        text = "Student profile unavailable",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Please complete onboarding to set up your local learning workspace.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is HomeUiState.Ready -> {
            HomeDashboardScreen(
                data = state.dashboard,
                onToggleTheme = { viewModel.toggleDarkTheme(state.dashboard.preferences.darkTheme) },
                onContinueTopic = {
                    val current = state.dashboard.continueLearning
                    if (current != null) {
                        viewModel.markContinueLessonCompleted(current.id, current.masteryPercent)
                    }
                    onOpenPathways()
                },
                onOpenTutor = onOpenTutor,
                onOpenPathways = onOpenPathways,
                onOpenAssessments = onOpenAssessments,
                onOpenAnalytics = onOpenAnalytics,
                onOpenNotes = onOpenNotes,
                contentPadding = contentPadding,
                modifier = modifier
            )
        }
    }
}

@Composable
fun HomeDashboardScreen(
    data: HomeDashboardData,
    onToggleTheme: () -> Unit,
    onContinueTopic: () -> Unit,
    onOpenTutor: () -> Unit,
    onOpenPathways: () -> Unit,
    onOpenAssessments: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenNotes: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val student = data.student
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Welcome, ${student.displayName}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${student.academicLevel} · ${student.preferredLanguage.nativeName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LearnMateStatusPill(label = "Offline Ready")
                IconButton(onClick = onToggleTheme) {
                    Icon(
                        imageVector = if (data.preferences.darkTheme) {
                            Icons.Rounded.Brightness7
                        } else {
                            Icons.Rounded.Brightness4
                        },
                        contentDescription = "Toggle theme",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Continue Learning Section
        val continueTopic = data.continueLearning
        LearnMateCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Continue Learning",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                LearnMateStatusPill(label = student.learningGoalFocus)
            }
            if (continueTopic != null) {
                Text(
                    text = continueTopic.topicTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${continueTopic.subject} · ${continueTopic.completedLessons}/${continueTopic.totalLessons} lessons · ${continueTopic.masteryPercent}% mastery",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LearnMateProgressBar(progress = continueTopic.completionFraction)
                Spacer(modifier = Modifier.height(4.dp))
                LearnMatePrimaryButton(
                    text = "Resume ${continueTopic.subject}",
                    onClick = onContinueTopic,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Explore your personalized study pathway to start your first lesson.",
                    style = MaterialTheme.typography.bodyMedium
                )
                LearnMatePrimaryButton(
                    text = "Open Learning Pathway",
                    onClick = onOpenPathways,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Learning Progress Section
        LearnMateCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Learning Progress",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${data.overallProgressPercent}%",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LearnMateProgressBar(progress = data.overallProgressPercent / 100f)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    label = "Streak",
                    value = "${student.streakDays} day",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Total XP",
                    value = "${student.xp}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Daily Goal",
                    value = "${student.dailyGoalMinutes} min",
                    modifier = Modifier.weight(1f)
                )
            }
            if (data.progressItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Active Subjects",
                    style = MaterialTheme.typography.titleMedium
                )
                data.progressItems.take(3).forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.subject,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${item.masteryPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Core Module Entry Points
        Text(
            text = "Study Workspace",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        EntryPointCard(
            title = "AI Learning Assistant",
            description = "Ask questions offline with on-device Llama tutoring in ${student.preferredLanguage.nativeName}.",
            buttonLabel = "Open AI Tutor",
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            useAccent = true,
            onClick = onOpenTutor
        )

        EntryPointCard(
            title = "Personalized Learning Pathway",
            description = "Structured topic roadmap for ${student.academicLevel} with prerequisite tracking.",
            buttonLabel = "Explore Pathways",
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            onClick = onOpenPathways
        )

        EntryPointCard(
            title = "Adaptive Assessments",
            description = "Short diagnostic checks that adapt difficulty and uncover concept gaps.",
            buttonLabel = "Start Assessment",
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Quiz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            onClick = onOpenAssessments
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LearnMateSecondaryButton(
                text = "Analytics",
                onClick = onOpenAnalytics,
                modifier = Modifier.weight(1f)
            )
            LearnMateSecondaryButton(
                text = "Smart Notes",
                onClick = onOpenNotes,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    LearnMateCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EntryPointCard(
    title: String,
    description: String,
    buttonLabel: String,
    icon: @Composable () -> Unit,
    useAccent: Boolean = false,
    onClick: () -> Unit
) {
    LearnMateCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            icon()
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LearnMatePrimaryButton(
            text = buttonLabel,
            onClick = onClick,
            useAccentColor = useAccent,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
