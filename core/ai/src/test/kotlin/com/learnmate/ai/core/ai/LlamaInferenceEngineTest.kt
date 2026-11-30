package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.AiEngineError
import com.learnmate.ai.core.model.AiEngineState
import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.DeviceMemorySnapshot
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.TutorPromptRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LlamaInferenceEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `returns MODEL_NOT_FOUND and TOKENIZER_MISSING before touching native loader`() = runTest {
        val loader = FakeModelLoader()
        val engine = LlamaInferenceEngine(
            capabilityProfiler = fixedProfiler(availMb = 6000),
            modelLoader = loader,
            inferenceDispatcher = Dispatchers.Unconfined
        )

        val missingModelRes = engine.loadModel(
            LlamaModelConfig("m1", "Missing", "/does/not/exist.pte", "/missing/tok.model", estimatedMemoryMb = 1200)
        )
        assertTrue(missingModelRes.isFailure)
        assertEquals(AiErrorCode.MODEL_NOT_FOUND, (engine.state.value as AiEngineState.Error).error.code)
        assertEquals(0, loader.loadCalls)

        val modelFile = tempFolder.newFile("valid.pte").apply { writeBytes(ByteArray(128)) }
        val missingTokRes = engine.loadModel(
            LlamaModelConfig("m1", "NoTok", modelFile.absolutePath, "/missing/tok.model", estimatedMemoryMb = 1200)
        )
        assertTrue(missingTokRes.isFailure)
        assertEquals(AiErrorCode.TOKENIZER_MISSING, (engine.state.value as AiEngineState.Error).error.code)
        assertEquals(0, loader.loadCalls)
    }

    @Test
    fun `blocks model exceeding free RAM and reports INSUFFICIENT_MEMORY`() = runTest {
        val modelFile = tempFolder.newFile("llama3_3b.pte").apply { writeBytes(ByteArray(256)) }
        val tokFile = tempFolder.newFile("tokenizer.model").apply { writeBytes(ByteArray(64)) }
        val loader = FakeModelLoader()
        val engine = LlamaInferenceEngine(
            capabilityProfiler = fixedProfiler(availMb = 2000),
            modelLoader = loader,
            inferenceDispatcher = Dispatchers.Unconfined
        )

        val result = engine.loadModel(
            LlamaModelConfig("3b", "Llama 3B", modelFile.absolutePath, tokFile.absolutePath, estimatedMemoryMb = 2800)
        )
        assertTrue(result.isFailure)
        assertEquals(AiErrorCode.INSUFFICIENT_MEMORY, (engine.state.value as AiEngineState.Error).error.code)
        assertEquals(0, loader.loadCalls)
    }

    @Test
    fun `streams tokens, parses TPS stats, resets context, and closes native session on unload`() = runTest {
        val modelFile = tempFolder.newFile("llama3_1b.pte").apply { writeBytes(ByteArray(256)) }
        val tokFile = tempFolder.newFile("tokenizer.bin").apply { writeBytes(ByteArray(64)) }
        val fakeSession = FakeSession(
            tokens = listOf("Force ", "equals ", "mass times acceleration."),
            statsJson = """{"tokens_per_second": 21.5}"""
        )
        val loader = FakeModelLoader(sessionToReturn = fakeSession)
        val engine = LlamaInferenceEngine(
            capabilityProfiler = fixedProfiler(availMb = 6000),
            modelLoader = loader,
            inferenceDispatcher = Dispatchers.Unconfined
        )

        assertTrue(
            engine.loadModel(
                LlamaModelConfig("1b", "Llama 1B", modelFile.absolutePath, tokFile.absolutePath, estimatedMemoryMb = 1200)
            ).isSuccess
        )

        val events = engine.generateStream(TutorPromptRequest(query = "State F=ma")).toList()
        assertTrue(events.first() is LlmStreamEvent.Started)
        val completed = events.last() as LlmStreamEvent.Completed
        assertEquals("Force equals mass times acceleration.", completed.fullText)
        assertEquals(21.5f, completed.tokensPerSecond ?: 0f, 0.01f)
        assertTrue(fakeSession.resetCalled)

        engine.unloadModel()
        assertTrue(fakeSession.closed)
        assertEquals(AiEngineState.Uninitialized, engine.state.value)
    }

    @Test
    fun `stopGeneration triggers session stop and emits Cancelled`() = runTest {
        val modelFile = tempFolder.newFile("llama_stop.pte").apply { writeBytes(ByteArray(256)) }
        val tokFile = tempFolder.newFile("tokenizer.model").apply { writeBytes(ByteArray(64)) }
        var engineRef: LlamaInferenceEngine? = null
        val fakeSession = FakeSession(
            tokens = listOf("First ", "Second "),
            onAfterFirstToken = { engineRef?.let { kotlinx.coroutines.runBlocking { it.stopGeneration() } } }
        )
        val engine = LlamaInferenceEngine(
            capabilityProfiler = fixedProfiler(availMb = 6000),
            modelLoader = FakeModelLoader(sessionToReturn = fakeSession),
            inferenceDispatcher = Dispatchers.Unconfined
        )
        engineRef = engine

        engine.loadModel(
            LlamaModelConfig("1b", "Llama 1B", modelFile.absolutePath, tokFile.absolutePath, estimatedMemoryMb = 1200)
        )
        val events = engine.generateStream(TutorPromptRequest(query = "Explain mitosis")).toList()
        assertTrue(fakeSession.stopCalled)
        assertTrue(events.any { it is LlmStreamEvent.Cancelled })
    }

    @Test
    fun `executorch exception mapper maps OOM and missing model codes accurately`() {
        val oom = ExecuTorchModelLoader.mapExecutorchErrorCode(
            errorCode = ExecuTorchModelLoader.ET_MEMORY_ALLOCATION_FAILED,
            detail = "Out of mem"
        )
        assertEquals(AiErrorCode.INSUFFICIENT_MEMORY, oom.code)

        val notFound = ExecuTorchModelLoader.mapExecutorchErrorCode(
            errorCode = ExecuTorchModelLoader.ET_NOT_FOUND,
            detail = "Missing file"
        )
        assertEquals(AiErrorCode.MODEL_NOT_FOUND, notFound.code)
    }

    private fun fixedProfiler(availMb: Long): DeviceCapabilityProfiler = object : DeviceCapabilityProfiler {
        private val snap = DeviceMemorySnapshot(
            totalRamMb = 12288,
            availableRamMb = availMb,
            isLowMemory = false,
            memoryTier = DeviceMemoryTier.HIGH_12GB,
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a")
        )
        override fun snapshot() = snap
        override fun canLoadSafely(config: LlamaModelConfig): MemoryAssessment {
            val req = config.estimatedMemoryMb.toLong() + 1024L
            val ok = availMb >= req
            return MemoryAssessment(ok, availMb, req, if (ok) null else "Low RAM")
        }
        override fun tuneConfigForDevice(config: LlamaModelConfig) = config
    }

    private class FakeModelLoader(
        private val sessionToReturn: LoadedModelSession = FakeSession(),
        private val errorToReturn: AiEngineError? = null
    ) : ModelLoader {
        var loadCalls = 0
        override fun load(config: LlamaModelConfig): Result<LoadedModelSession> {
            loadCalls++
            return if (errorToReturn != null) {
                Result.failure(ModelLoadException(errorToReturn))
            } else {
                Result.success(sessionToReturn)
            }
        }
        override fun registeredBackends(): List<String> = listOf("XNNPACK")
    }

    private class FakeSession(
        private val tokens: List<String> = listOf("Hello"),
        private val statsJson: String = """{"tokens_per_second": 15.0}""",
        private val onAfterFirstToken: (() -> Unit)? = null
    ) : LoadedModelSession {
        var stopCalled = false
        var resetCalled = false
        var closed = false

        override fun generate(
            prompt: String,
            maxNewTokens: Int,
            seqLen: Int,
            temperature: Float,
            numBos: Int,
            numEos: Int,
            listener: TokenGenerationListener
        ) {
            for ((idx, tok) in tokens.withIndex()) {
                if (stopCalled) break
                listener.onToken(tok)
                if (idx == 0) onAfterFirstToken?.invoke()
            }
            if (!stopCalled) listener.onStats(statsJson)
        }

        override fun stop() {
            stopCalled = true
        }

        override fun resetContext() {
            resetCalled = true
        }

        override fun close() {
            closed = true
        }
    }
}
