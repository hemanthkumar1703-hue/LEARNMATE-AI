package com.learnmate.ai.feature.home

import com.learnmate.ai.core.data.StudentRepository
import com.learnmate.ai.core.model.EducationCategory
import com.learnmate.ai.core.model.HomeDashboardData
import com.learnmate.ai.core.model.LearningPreferences
import com.learnmate.ai.core.model.LearningProgressSummary
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.OnboardingSubmission
import com.learnmate.ai.core.model.OnboardingTrack
import com.learnmate.ai.core.model.StudentProfile
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun `home view model exposes dashboard data and updates theme and study progress`() = runTest(testDispatcher) {
        val repo = FakeDashboardRepository()
        val vm = HomeViewModel(repo)
        val collectJob = launch { vm.uiState.collect {} }

        advanceUntilIdle()
        val ready = vm.uiState.value
        assertTrue(ready is HomeUiState.Ready)
        assertEquals("Aarav", (ready as HomeUiState.Ready).dashboard.student.displayName)
        assertEquals(25, ready.dashboard.overallProgressPercent)

        vm.toggleDarkTheme(currentDarkTheme = false)
        vm.markContinueLessonCompleted("math_1", currentMastery = 25)
        advanceUntilIdle()

        assertTrue(repo.darkThemeToggled)
        assertEquals("math_1", repo.lastRecordedProgressId)
        collectJob.cancel()
    }

    private class FakeDashboardRepository : StudentRepository {
        var darkThemeToggled = false
        var lastRecordedProgressId: String? = null

        private val dashboardFlow = MutableStateFlow<HomeDashboardData?>(
            HomeDashboardData(
                student = StudentProfile(
                    id = 1L,
                    displayName = "Aarav",
                    educationTrack = OnboardingTrack.SCHOOL,
                    educationCategory = EducationCategory.SCHOOL,
                    academicLevel = "Class 10 · CBSE",
                    selectedSubjects = listOf("Mathematics"),
                    preferredLanguage = SupportedLanguage.ENGLISH,
                    learningStyles = setOf(LearningStyle.VISUAL),
                    dailyGoalMinutes = 20,
                    learningGoalFocus = "Concept clarity",
                    xp = 20,
                    streakDays = 1,
                    createdAtEpochMs = 1000L,
                    updatedAtEpochMs = 1000L
                ),
                preferences = LearningPreferences(onboardingCompleted = true, activeStudentId = 1L),
                overallProgressPercent = 25,
                continueLearning = LearningProgressSummary(
                    id = "math_1",
                    studentId = 1L,
                    subject = "Mathematics",
                    topicTitle = "Algebraic Foundations",
                    completedLessons = 1,
                    totalLessons = 4,
                    masteryPercent = 25,
                    lastStudiedEpochMs = 1000L
                ),
                progressItems = emptyList()
            )
        )

        override val preferences: Flow<LearningPreferences> = MutableStateFlow(LearningPreferences())
        override fun observeDashboard(): Flow<HomeDashboardData?> = dashboardFlow
        override suspend fun completeOnboarding(submission: OnboardingSubmission): Long = 1L
        override suspend fun updatePreferredLanguage(language: SupportedLanguage) {}
        override suspend fun setDarkTheme(enabled: Boolean) {
            darkThemeToggled = enabled
        }
        override suspend fun recordStudyProgress(
            progressId: String,
            completedLessonsDelta: Int,
            masteryPercent: Int,
            xpEarned: Int
        ) {
            lastRecordedProgressId = progressId
        }
        override suspend fun resetOnboarding() {}
    }
}
