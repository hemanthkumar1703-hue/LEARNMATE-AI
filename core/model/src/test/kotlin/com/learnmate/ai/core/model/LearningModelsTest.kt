package com.learnmate.ai.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningModelsTest {

    @Test
    fun `onboarding track provides valid categories and level options`() {
        assertEquals(listOf(EducationCategory.SCHOOL), OnboardingTrack.SCHOOL.supportedCategories())
        assertTrue(OnboardingTrack.COLLEGE.supportedCategories().contains(EducationCategory.ENGINEERING_TECH))
        assertTrue(OnboardingTrack.COMPETITIVE_EXAMS.academicLevelOptions().contains("JEE Main"))
        assertTrue(OnboardingTrack.COMPETITIVE_EXAMS.academicLevelOptions().contains("NEET UG"))
    }

    @Test
    fun `subject suggestions adapt to track and exam`() {
        val neetSubjects = OnboardingTrack.COMPETITIVE_EXAMS.subjectSuggestions(
            EducationCategory.COMPETITIVE_EXAMS,
            "NEET UG"
        )
        assertTrue(neetSubjects.contains("Biology"))

        val engSubjects = OnboardingTrack.COLLEGE.subjectSuggestions(
            EducationCategory.ENGINEERING_TECH,
            "2nd Year (Sem 3–4)"
        )
        assertTrue(engSubjects.contains("Data Structures"))
    }

    @Test
    fun `learning progress completion fraction clamps between zero and one`() {
        val item = LearningProgressSummary(
            id = "math_alg",
            studentId = 1L,
            subject = "Mathematics",
            topicTitle = "Algebraic Foundations",
            completedLessons = 3,
            totalLessons = 4,
            masteryPercent = 75,
            lastStudiedEpochMs = 1000L
        )
        assertEquals(0.75f, item.completionFraction, 0.001f)

        val zeroTotal = item.copy(totalLessons = 0)
        assertEquals(0f, zeroTotal.completionFraction, 0.001f)
    }
}
