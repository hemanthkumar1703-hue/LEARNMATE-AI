package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.AiEngineState
import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.SupportedLanguage
import com.learnmate.ai.core.model.TutorPromptRequest
import com.learnmate.ai.core.model.TutorTaskType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MockAIEngineTest {

    private val testConfig = LlamaModelConfig(
        id = "mock-1b",
        displayName = "Llama 3.2 1B Mock",
        modelFilePath = "/mock/model.pte",
        tokenizerFilePath = "/mock/tokenizer.model",
        estimatedMemoryMb = 1200
    )

    @Test
    fun `mock engine loads model, streams educational response, and unloads cleanly`() = runTest {
        val engine = MockAIEngine(tokenDelayMs = 0L, dispatcher = Dispatchers.Unconfined)
        val loadResult = engine.loadModel(testConfig)
        assertTrue(loadResult.isSuccess)
        assertTrue(engine.state.value is AiEngineState.Ready)

        val events = engine.generateStream(
            TutorPromptRequest(
                query = "Quadratic formula",
                taskType = TutorTaskType.GENERATE_EXAMPLE,
                subject = "Mathematics",
                preferredLanguage = SupportedLanguage.HINDI
            )
        ).toList()

        assertTrue(events.first() is LlmStreamEvent.Started)
        val completed = events.last() as LlmStreamEvent.Completed
        assertTrue(completed.fullText.contains("[हिन्दी]"))
        assertTrue(completed.fullText.contains("Worked Example"))

        engine.unloadModel()
        assertEquals(AiEngineState.Uninitialized, engine.state.value)
    }

    @Test
    fun `mock engine rejects model exceeding memory and supports cancellation`() = runTest {
        val constrainedEngine = MockAIEngine(simulatedAvailableMemoryMb = 800L)
        val failResult = constrainedEngine.loadModel(testConfig)
        assertTrue(failResult.isFailure)
        val errState = constrainedEngine.state.value as AiEngineState.Error
        assertEquals(AiErrorCode.INSUFFICIENT_MEMORY, errState.error.code)

        val slowEngine = MockAIEngine(tokenDelayMs = 50L, dispatcher = Dispatchers.Default)
        slowEngine.loadModel(testConfig)
        val events = mutableListOf<LlmStreamEvent>()
        val job = launch {
            slowEngine.generateStream(TutorPromptRequest(query = "Explain osmosis"))
                .collect { event ->
                    events.add(event)
                    if (event is LlmStreamEvent.Token) {
                        slowEngine.stopGeneration()
                    }
                }
        }
        job.join()
        assertTrue(events.any { it is LlmStreamEvent.Cancelled })
    }
}
