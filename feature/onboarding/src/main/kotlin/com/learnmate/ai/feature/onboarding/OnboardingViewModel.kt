package com.learnmate.ai.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.learnmate.ai.core.data.StudentRepository
import com.learnmate.ai.core.model.EducationCategory
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.OnboardingSubmission
import com.learnmate.ai.core.model.OnboardingTrack
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnboardingStep(val title: String) {
    WELCOME("Welcome to LEARNMATE AI"),
    PROFILE_NAME("Student Profile"),
    EDUCATION_CATEGORY("Education Track"),
    ACADEMIC_LEVEL("Class, Year or Exam"),
    PREFERRED_LANGUAGE("Preferred Language"),
    LEARNING_STYLE("How You Learn Best"),
    LEARNING_GOALS("Daily Learning Goals")
}

data class OnboardingUiState(
    val stepIndex: Int = 0,
    val displayName: String = "",
    val educationTrack: OnboardingTrack = OnboardingTrack.SCHOOL,
    val educationCategory: EducationCategory = EducationCategory.SCHOOL,
    val selectedBoard: String = "CBSE",
    val selectedLevel: String = "Class 10",
    val selectedSubjects: List<String> = listOf("Mathematics", "Physics"),
    val preferredLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
    val learningStyles: Set<LearningStyle> = setOf(LearningStyle.STEP_BY_STEP),
    val dailyGoalMinutes: Int = 20,
    val goalFocus: String = "Concept clarity",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val isCompleted: Boolean = false
) {
    val totalSteps: Int get() = OnboardingStep.entries.size
    val currentStep: OnboardingStep get() = OnboardingStep.entries[stepIndex.coerceIn(0, totalSteps - 1)]
    val progressFraction: Float get() = (stepIndex + 1).toFloat() / totalSteps.toFloat()

    val availableLevels: List<String>
        get() = educationTrack.academicLevelOptions()

    val availableSubjects: List<String>
        get() = educationTrack.subjectSuggestions(educationCategory, selectedLevel)

    val canAdvance: Boolean
        get() = when (currentStep) {
            OnboardingStep.PROFILE_NAME -> displayName.trim().length >= 2
            OnboardingStep.ACADEMIC_LEVEL -> selectedLevel.isNotBlank() && selectedSubjects.isNotEmpty()
            OnboardingStep.LEARNING_STYLE -> learningStyles.isNotEmpty()
            else -> true
        }
}

class OnboardingViewModel(
    private val studentRepository: StudentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun updateDisplayName(name: String) {
        _uiState.update { it.copy(displayName = name, errorMessage = null) }
    }

    fun selectTrack(track: OnboardingTrack) {
        val defaultCategory = track.supportedCategories().first()
        val defaultLevel = track.academicLevelOptions().first()
        val defaultSubjects = track.subjectSuggestions(defaultCategory, defaultLevel).take(2)
        _uiState.update {
            it.copy(
                educationTrack = track,
                educationCategory = defaultCategory,
                selectedLevel = defaultLevel,
                selectedSubjects = defaultSubjects,
                errorMessage = null
            )
        }
    }

    fun selectCategory(category: EducationCategory) {
        _uiState.update { state ->
            val updatedSubjects = state.educationTrack
                .subjectSuggestions(category, state.selectedLevel)
                .take(2)
            state.copy(
                educationCategory = category,
                selectedSubjects = updatedSubjects,
                errorMessage = null
            )
        }
    }

    fun selectBoard(board: String) {
        _uiState.update { it.copy(selectedBoard = board) }
    }

    fun selectAcademicLevel(level: String) {
        _uiState.update { state ->
            val suggestions = state.educationTrack.subjectSuggestions(state.educationCategory, level)
            val kept = state.selectedSubjects.filter { it in suggestions }.ifEmpty { suggestions.take(2) }
            state.copy(
                selectedLevel = level,
                selectedSubjects = kept,
                errorMessage = null
            )
        }
    }

    fun toggleSubject(subject: String) {
        _uiState.update { state ->
            val next = if (subject in state.selectedSubjects) {
                state.selectedSubjects - subject
            } else {
                state.selectedSubjects + subject
            }
            state.copy(selectedSubjects = next, errorMessage = null)
        }
    }

    fun selectLanguage(language: SupportedLanguage) {
        _uiState.update { it.copy(preferredLanguage = language, errorMessage = null) }
    }

    fun toggleLearningStyle(style: LearningStyle) {
        _uiState.update { state ->
            val next = if (style in state.learningStyles) {
                state.learningStyles - style
            } else {
                state.learningStyles + style
            }
            state.copy(learningStyles = next, errorMessage = null)
        }
    }

    fun selectDailyGoal(minutes: Int) {
        _uiState.update { it.copy(dailyGoalMinutes = minutes.coerceIn(5, 180)) }
    }

    fun selectGoalFocus(focus: String) {
        _uiState.update { it.copy(goalFocus = focus) }
    }

    fun nextStep() {
        val current = _uiState.value
        if (!current.canAdvance) {
            val validationError = when (current.currentStep) {
                OnboardingStep.PROFILE_NAME -> "Please enter at least 2 characters for your name."
                OnboardingStep.ACADEMIC_LEVEL -> "Please select at least one subject."
                OnboardingStep.LEARNING_STYLE -> "Choose at least one learning preference."
                else -> "Please complete this step to continue."
            }
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }
        if (current.stepIndex < current.totalSteps - 1) {
            _uiState.update { it.copy(stepIndex = it.stepIndex + 1, errorMessage = null) }
        }
    }

    fun previousStep() {
        _uiState.update {
            it.copy(
                stepIndex = (it.stepIndex - 1).coerceAtLeast(0),
                errorMessage = null
            )
        }
    }

    fun completeOnboarding() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val resolvedLevel = if (state.educationTrack == OnboardingTrack.SCHOOL) {
            "${state.selectedLevel} · ${state.selectedBoard}"
        } else {
            state.selectedLevel
        }

        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                studentRepository.completeOnboarding(
                    OnboardingSubmission(
                        displayName = state.displayName.trim(),
                        educationTrack = state.educationTrack,
                        educationCategory = state.educationCategory,
                        academicLevel = resolvedLevel,
                        selectedSubjects = state.selectedSubjects,
                        preferredLanguage = state.preferredLanguage,
                        learningStyles = state.learningStyles,
                        dailyGoalMinutes = state.dailyGoalMinutes,
                        learningGoalFocus = state.goalFocus
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(isSubmitting = false, isCompleted = true) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.message ?: "Unable to save your profile locally."
                    )
                }
            }
        }
    }

    class Factory(
        private val studentRepository: StudentRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnboardingViewModel(studentRepository) as T
        }
    }
}
