package com.learnmate.ai.core.data

import com.learnmate.ai.core.model.HomeDashboardData
import com.learnmate.ai.core.model.LearningPreferences
import com.learnmate.ai.core.model.OnboardingSubmission
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.flow.Flow

interface StudentRepository {
    val preferences: Flow<LearningPreferences>

    fun observeDashboard(): Flow<HomeDashboardData?>

    suspend fun completeOnboarding(submission: OnboardingSubmission): Long

    suspend fun updatePreferredLanguage(language: SupportedLanguage)

    suspend fun setDarkTheme(enabled: Boolean)

    suspend fun recordStudyProgress(
        progressId: String,
        completedLessonsDelta: Int,
        masteryPercent: Int,
        xpEarned: Int
    )

    suspend fun resetOnboarding()
}
