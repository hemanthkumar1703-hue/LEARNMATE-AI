package com.learnmate.ai.feature.onboarding

import com.learnmate.ai.core.data.StudentRepository
import com.learnmate.ai.core.model.EducationCategory
import com.learnmate.ai.core.model.HomeDashboardData
import com.learnmate.ai.core.model.LearningPreferences
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.OnboardingSubmission
import com.learnmate.ai.core.model.OnboardingTrack
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `name validation blocks advancing until at least two characters are entered`() {
        val repo = FakeStudentRepository()
        val vm = OnboardingViewModel(repo)

        vm.nextStep() // Welcome -> Profile Name
        assertEquals(OnboardingStep.PROFILE_NAME, vm.uiState.value.currentStep)
        assertFalse(vm.uiState.value.canAdvance)

        vm.nextStep()
        assertEquals(OnboardingStep.PROFILE_NAME, vm.uiState.value.currentStep)
        assertNotNull(vm.uiState.value.errorMessage)

        vm.updateDisplayName("Meera")
        assertTrue(vm.uiState.value.canAdvance)
        vm.nextStep()
        assertEquals(OnboardingStep.EDUCATION_CATEGORY, vm.uiState.value.currentStep)
    }

    @Test
    fun `completing onboarding submits full student profile to repository`() = runTest(testDispatcher) {
        val repo = FakeStudentRepository()
        val vm = OnboardingViewModel(repo)

        vm.nextStep()
        vm.updateDisplayName("Karthik")
        vm.nextStep()
        vm.selectTrack(OnboardingTrack.COMPETITIVE_EXAMS)
        vm.nextStep()
        vm.selectAcademicLevel("NEET UG")
        vm.nextStep()
        vm.selectLanguage(SupportedLanguage.TAMIL)
        vm.nextStep()
        vm.toggleLearningStyle(LearningStyle.VISUAL)
        vm.nextStep()
        vm.selectDailyGoal(45)
        vm.selectGoalFocus("Exam preparation")

        vm.completeOnboarding()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isCompleted)
        val submitted = repo.lastSubmission
        assertNotNull(submitted)
        assertEquals("Karthik", submitted?.displayName)
        assertEquals(OnboardingTrack.COMPETITIVE_EXAMS, submitted?.educationTrack)
        assertEquals(EducationCategory.COMPETITIVE_EXAMS, submitted?.educationCategory)
        assertEquals("NEET UG", submitted?.academicLevel)
        assertEquals(SupportedLanguage.TAMIL, submitted?.preferredLanguage)
        assertEquals(45, submitted?.dailyGoalMinutes)
        assertEquals("Exam preparation", submitted?.learningGoalFocus)
    }

    private class FakeStudentRepository : StudentRepository {
        var lastSubmission: OnboardingSubmission? = null
        override val preferences: Flow<LearningPreferences> = MutableStateFlow(LearningPreferences())
        override fun observeDashboard(): Flow<HomeDashboardData?> = MutableStateFlow(null)
        override suspend fun completeOnboarding(submission: OnboardingSubmission): Long {
            lastSubmission = submission
            return 1L
        }
        override suspend fun updatePreferredLanguage(language: SupportedLanguage) {}
        override suspend fun setDarkTheme(enabled: Boolean) {}
        override suspend fun recordStudyProgress(
            progressId: String,
            completedLessonsDelta: Int,
            masteryPercent: Int,
            xpEarned: Int
        ) {}
        override suspend fun resetOnboarding() {}
    }
}
