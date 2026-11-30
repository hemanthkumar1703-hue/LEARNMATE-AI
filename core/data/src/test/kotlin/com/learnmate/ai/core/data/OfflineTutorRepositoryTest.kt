package com.learnmate.ai.core.data

import com.learnmate.ai.core.ai.DeviceCapabilityProfiler
import com.learnmate.ai.core.ai.MemoryAssessment
import com.learnmate.ai.core.ai.MockAIEngine
import com.learnmate.ai.core.ai.ModelManager
import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.DeviceMemorySnapshot
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.DifficultyLevel
import com.learnmate.ai.core.model.EducationCategory
import com.learnmate.ai.core.model.HomeDashboardData
import com.learnmate.ai.core.model.LearningPreferences
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.OnboardingSubmission
import com.learnmate.ai.core.model.OnboardingTrack
import com.learnmate.ai.core.model.StudentProfile
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OfflineTutorRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `tutor repository enriches prompts with student profile language, level, and styles`() = runTest {
        val modelsDir = tempFolder.newFolder("tutor_models")
        File(modelsDir, "llama3_2_1b_spinquant.pte").writeBytes(ByteArray(1024))
        File(modelsDir, "tokenizer.model").writeBytes(ByteArray(256))

        val mockEngine = MockAIEngine(tokenDelayMs = 0L, dispatcher = Dispatchers.Unconfined)
        val modelManager = ModelManager(modelsDir, fakeProfiler())
        val studentRepo = FakeStudentRepo(
            academicLevel = "Class 11 · CBSE",
            language = SupportedLanguage.KANNADA,
            difficulty = DifficultyLevel.INTERMEDIATE,
            styles = setOf(LearningStyle.VISUAL, LearningStyle.STEP_BY_STEP)
        )
        val tutorRepo = OfflineTutorRepository(studentRepo, mockEngine, modelManager)

        val events = tutorRepo.explainStepByStep(
            problemOrTopic = "Derivation of kinetic energy",
            subject = "Physics"
        ).toList()

        val completed = events.last() as LlmStreamEvent.Completed
        assertTrue(completed.fullText.contains("[ಕನ್ನಡ]"))
        assertTrue(completed.fullText.contains("Step-by-Step Guide"))
        val builtPrompt = mockEngine.lastBuiltPrompt.orEmpty()
        assertTrue(builtPrompt.contains("Class 11 · CBSE"))
        assertTrue(builtPrompt.contains("Kannada (ಕನ್ನಡ)"))
        assertTrue(builtPrompt.contains("Visual learning"))
    }

    @Test
    fun `returns MODEL_NOT_FOUND cleanly when no local pte files exist`() = runTest {
        val emptyDir = tempFolder.newFolder("empty_models")
        val mockEngine = MockAIEngine(tokenDelayMs = 0L, dispatcher = Dispatchers.Unconfined)
        val tutorRepo = OfflineTutorRepository(
            studentRepository = FakeStudentRepo(),
            aiEngine = mockEngine,
            modelManager = ModelManager(emptyDir, fakeProfiler())
        )

        val events = tutorRepo.answerQuestion("What is gravity?").toList()
        assertEquals(1, events.size)
        val failed = events.single() as LlmStreamEvent.Failed
        assertEquals(AiErrorCode.MODEL_NOT_FOUND, failed.error.code)
    }

    private fun fakeProfiler() = object : DeviceCapabilityProfiler {
        private val snap = DeviceMemorySnapshot(
            totalRamMb = 12288,
            availableRamMb = 6400,
            isLowMemory = false,
            memoryTier = DeviceMemoryTier.HIGH_12GB,
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a")
        )
        override fun snapshot() = snap
        override fun canLoadSafely(config: LlamaModelConfig) = MemoryAssessment(true, 6400, 2400)
        override fun tuneConfigForDevice(config: LlamaModelConfig) = config
    }

    private class FakeStudentRepo(
        academicLevel: String = "Class 10 · CBSE",
        language: SupportedLanguage = SupportedLanguage.ENGLISH,
        difficulty: DifficultyLevel = DifficultyLevel.BEGINNER,
        styles: Set<LearningStyle> = setOf(LearningStyle.STEP_BY_STEP)
    ) : StudentRepository {
        private val prefs = LearningPreferences(
            onboardingCompleted = true,
            activeStudentId = 1L,
            preferredLanguage = language,
            preferredDifficulty = difficulty,
            preferredLearningStyles = styles
        )
        private val profile = StudentProfile(
            id = 1L,
            displayName = "Divya",
            educationTrack = OnboardingTrack.SCHOOL,
            educationCategory = EducationCategory.SCHOOL,
            academicLevel = academicLevel,
            selectedSubjects = listOf("Physics"),
            preferredLanguage = language,
            learningStyles = styles,
            dailyGoalMinutes = 25,
            learningGoalFocus = "Concept clarity",
            xp = 40,
            streakDays = 2,
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L
        )
        override val preferences: Flow<LearningPreferences> = MutableStateFlow(prefs)
        override fun observeDashboard(): Flow<HomeDashboardData?> = MutableStateFlow(
            HomeDashboardData(profile, prefs, 25, null, emptyList())
        )
        override suspend fun completeOnboarding(submission: OnboardingSubmission) = 1L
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
