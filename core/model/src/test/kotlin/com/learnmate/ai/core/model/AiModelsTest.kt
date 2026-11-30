package com.learnmate.ai.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiModelsTest {

    @Test
    fun `device memory snapshot verifies arm64 and x86_64 abi compatibility`() {
        val motoSnapshot = DeviceMemorySnapshot(
            totalRamMb = 12288,
            availableRamMb = 6400,
            isLowMemory = false,
            memoryTier = DeviceMemoryTier.HIGH_12GB,
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a")
        )
        assertTrue(motoSnapshot.supportsArm64OrX86_64)

        val unsupportedSnapshot = motoSnapshot.copy(
            primaryAbi = "armeabi-v7a",
            supportedAbis = listOf("armeabi-v7a")
        )
        assertFalse(unsupportedSnapshot.supportsArm64OrX86_64)
    }

    @Test
    fun `tutor prompt request defaults match beginner English configuration`() {
        val req = TutorPromptRequest(query = "What is inertia?")
        assertEquals(TutorTaskType.ANSWER_QUESTION, req.taskType)
        assertEquals(DifficultyLevel.BEGINNER, req.difficulty)
        assertEquals(SupportedLanguage.ENGLISH, req.preferredLanguage)
        assertEquals(1, LlamaTokenizerType.LLAMA3_TIKTOKEN.defaultNumBos)
    }
}
