package com.learnmate.ai.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.learnmate.ai.core.designsystem.components.LearnMateCard
import com.learnmate.ai.core.designsystem.components.LearnMateChoiceChip
import com.learnmate.ai.core.designsystem.components.LearnMatePrimaryButton
import com.learnmate.ai.core.designsystem.components.LearnMateProgressBar
import com.learnmate.ai.core.designsystem.components.LearnMateSecondaryButton
import com.learnmate.ai.core.designsystem.components.LearnMateSelectableCard
import com.learnmate.ai.core.designsystem.components.LearnMateStatusPill
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.OnboardingTrack
import com.learnmate.ai.core.model.SupportedLanguage

@Composable
fun OnboardingRoute(
    viewModel: OnboardingViewModel,
    onCompleted: (SupportedLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) {
            onCompleted(uiState.preferredLanguage)
        }
    }

    OnboardingScreen(
        state = uiState,
        onNameChange = viewModel::updateDisplayName,
        onSelectTrack = viewModel::selectTrack,
        onSelectCategory = viewModel::selectCategory,
        onSelectBoard = viewModel::selectBoard,
        onSelectLevel = viewModel::selectAcademicLevel,
        onToggleSubject = viewModel::toggleSubject,
        onSelectLanguage = viewModel::selectLanguage,
        onToggleLearningStyle = viewModel::toggleLearningStyle,
        onSelectDailyGoal = viewModel::selectDailyGoal,
        onSelectGoalFocus = viewModel::selectGoalFocus,
        onNext = viewModel::nextStep,
        onBack = viewModel::previousStep,
        onComplete = viewModel::completeOnboarding,
        modifier = modifier
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onSelectTrack: (OnboardingTrack) -> Unit,
    onSelectCategory: (com.learnmate.ai.core.model.EducationCategory) -> Unit,
    onSelectBoard: (String) -> Unit,
    onSelectLevel: (String) -> Unit,
    onToggleSubject: (String) -> Unit,
    onSelectLanguage: (SupportedLanguage) -> Unit,
    onToggleLearningStyle: (LearningStyle) -> Unit,
    onSelectDailyGoal: (Int) -> Unit,
    onSelectGoalFocus: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.stepIndex > 0) {
                    LearnMateSecondaryButton(
                        text = "Back",
                        onClick = onBack,
                        enabled = !state.isSubmitting,
                        modifier = Modifier.weight(1f)
                    )
                }
                val isLastStep = state.stepIndex == state.totalSteps - 1
                LearnMatePrimaryButton(
                    text = when {
                        state.isSubmitting -> "Saving..."
                        isLastStep -> "Start Learning"
                        state.stepIndex == 0 -> "Get Started"
                        else -> "Continue"
                    },
                    onClick = if (isLastStep) onComplete else onNext,
                    enabled = !state.isSubmitting && state.canAdvance,
                    useAccentColor = isLastStep,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Step ${state.stepIndex + 1} of ${state.totalSteps}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                LearnMateStatusPill(label = "100% Offline Ready")
            }

            LearnMateProgressBar(progress = state.progressFraction)

            Text(
                text = state.currentStep.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            AnimatedContent(
                targetState = state.currentStep,
                label = "onboarding_step_content"
            ) { step ->
                when (step) {
                    OnboardingStep.WELCOME -> WelcomeStepContent()
                    OnboardingStep.PROFILE_NAME -> ProfileNameStepContent(
                        displayName = state.displayName,
                        onNameChange = onNameChange,
                        onNext = onNext
                    )
                    OnboardingStep.EDUCATION_CATEGORY -> EducationCategoryStepContent(
                        selectedTrack = state.educationTrack,
                        selectedCategory = state.educationCategory,
                        onSelectTrack = onSelectTrack,
                        onSelectCategory = onSelectCategory
                    )
                    OnboardingStep.ACADEMIC_LEVEL -> AcademicLevelStepContent(
                        state = state,
                        onSelectBoard = onSelectBoard,
                        onSelectLevel = onSelectLevel,
                        onToggleSubject = onToggleSubject
                    )
                    OnboardingStep.PREFERRED_LANGUAGE -> PreferredLanguageStepContent(
                        selectedLanguage = state.preferredLanguage,
                        onSelectLanguage = onSelectLanguage
                    )
                    OnboardingStep.LEARNING_STYLE -> LearningStyleStepContent(
                        selectedStyles = state.learningStyles,
                        onToggleStyle = onToggleLearningStyle
                    )
                    OnboardingStep.LEARNING_GOALS -> LearningGoalsStepContent(
                        dailyGoalMinutes = state.dailyGoalMinutes,
                        goalFocus = state.goalFocus,
                        onSelectDailyGoal = onSelectDailyGoal,
                        onSelectGoalFocus = onSelectGoalFocus
                    )
                }
            }

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun WelcomeStepContent() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LearnMateCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
            Text(
                text = "Your Personal On-Device AI Study Companion",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "LEARNMATE AI adapts to how you learn, remembers your mastery across topics, and runs Llama tutoring privately on your phone with zero internet dependency.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        LearnMateCard {
            Text("What you get locally", style = MaterialTheme.typography.titleMedium)
            Text("• Personalized study pathways & gap detection", style = MaterialTheme.typography.bodyMedium)
            Text("• Offline Llama AI tutor powered by ExecuTorch", style = MaterialTheme.typography.bodyMedium)
            Text("• Support for English and 8 Indian languages", style = MaterialTheme.typography.bodyMedium)
            Text("• Local study notes & adaptive practice checks", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ProfileNameStepContent(
    displayName: String,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit
) {
    LearnMateCard {
        Text(
            text = "What should your AI tutor call you?",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Your profile stays completely private on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = displayName,
            onValueChange = onNameChange,
            label = { Text("Student Name") },
            placeholder = { Text("e.g., Ananya, Karthik, Aarav") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onNext() }),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EducationCategoryStepContent(
    selectedTrack: OnboardingTrack,
    selectedCategory: com.learnmate.ai.core.model.EducationCategory,
    onSelectTrack: (OnboardingTrack) -> Unit,
    onSelectCategory: (com.learnmate.ai.core.model.EducationCategory) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Choose your current education category",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OnboardingTrack.entries.forEach { track ->
            LearnMateSelectableCard(
                title = track.displayName,
                subtitle = track.subtitle,
                selected = selectedTrack == track,
                onClick = { onSelectTrack(track) }
            )
        }
        val subCategories = selectedTrack.supportedCategories()
        if (subCategories.size > 1) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Select your College stream",
                style = MaterialTheme.typography.titleMedium
            )
            subCategories.forEach { category ->
                LearnMateSelectableCard(
                    title = category.displayName,
                    selected = selectedCategory == category,
                    onClick = { onSelectCategory(category) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademicLevelStepContent(
    state: OnboardingUiState,
    onSelectBoard: (String) -> Unit,
    onSelectLevel: (String) -> Unit,
    onToggleSubject: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (state.educationTrack == OnboardingTrack.SCHOOL) {
            LearnMateCard {
                Text("Board", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("CBSE", "ICSE", "State Board").forEach { board ->
                        LearnMateChoiceChip(
                            label = board,
                            selected = state.selectedBoard == board,
                            onClick = { onSelectBoard(board) }
                        )
                    }
                }
            }
        }

        LearnMateCard {
            val levelHeading = when (state.educationTrack) {
                OnboardingTrack.SCHOOL -> "Select Class"
                OnboardingTrack.COLLEGE -> "Select Year / Semester"
                OnboardingTrack.COMPETITIVE_EXAMS -> "Select Target Examination"
            }
            Text(levelHeading, style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.availableLevels.forEach { level ->
                    LearnMateChoiceChip(
                        label = level,
                        selected = state.selectedLevel == level,
                        onClick = { onSelectLevel(level) }
                    )
                }
            }
        }

        LearnMateCard {
            Text("Pick Priority Subjects", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Your starter learning pathway will be generated offline for these subjects.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.availableSubjects.forEach { subject ->
                    LearnMateChoiceChip(
                        label = subject,
                        selected = subject in state.selectedSubjects,
                        onClick = { onToggleSubject(subject) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferredLanguageStepContent(
    selectedLanguage: SupportedLanguage,
    onSelectLanguage: (SupportedLanguage) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Choose your preferred study & AI tutor language",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SupportedLanguage.entries.forEach { language ->
            LearnMateSelectableCard(
                title = language.nativeName,
                subtitle = language.englishName,
                selected = selectedLanguage == language,
                onClick = { onSelectLanguage(language) }
            )
        }
    }
}

@Composable
private fun LearningStyleStepContent(
    selectedStyles: Set<LearningStyle>,
    onToggleStyle: (LearningStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Select one or more ways you understand concepts fastest",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LearningStyle.entries.forEach { style ->
            LearnMateSelectableCard(
                title = style.displayName,
                selected = style in selectedStyles,
                onClick = { onToggleStyle(style) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearningGoalsStepContent(
    dailyGoalMinutes: Int,
    goalFocus: String,
    onSelectDailyGoal: (Int) -> Unit,
    onSelectGoalFocus: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LearnMateCard {
            Text("Daily Study Commitment", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10, 20, 30, 45, 60).forEach { minutes ->
                    LearnMateChoiceChip(
                        label = "$minutes min/day",
                        selected = dailyGoalMinutes == minutes,
                        onClick = { onSelectDailyGoal(minutes) }
                    )
                }
            }
        }

        LearnMateCard {
            Text("Primary Learning Goal", style = MaterialTheme.typography.titleMedium)
            val focusOptions = listOf(
                "Concept clarity",
                "Exam preparation",
                "Master fundamentals",
                "Daily study streak"
            )
            focusOptions.forEach { option ->
                LearnMateSelectableCard(
                    title = option,
                    selected = goalFocus == option,
                    onClick = { onSelectGoalFocus(option) }
                )
            }
        }
    }
}
