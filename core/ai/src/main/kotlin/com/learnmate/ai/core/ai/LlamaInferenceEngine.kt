package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.AiEngineError
import com.learnmate.ai.core.model.AiEngineState
import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.InferenceBackend
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.TutorPromptRequest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Production on-device Llama engine backed by PyTorch ExecuTorch Android.
 * Enforces memory guardrails, background execution, serialized lifecycle, and clean cancellation.
 */
class LlamaInferenceEngine(
    private val capabilityProfiler: DeviceCapabilityProfiler,
    private val modelLoader: ModelLoader = ExecuTorchModelLoader(),
    private val tokenizerInspector: TokenizerInspector = TokenizerInspector(),
    private val promptBuilder: PromptBuilder = LlamaPromptBuilder(),
    private val inferenceDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AIEngine {

    private val lifecycleMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow<AiEngineState>(AiEngineState.Uninitialized)
    override val state: StateFlow<AiEngineState> = _state.asStateFlow()

    @Volatile
    private var currentConfig: LlamaModelConfig? = null
    override val activeConfig: LlamaModelConfig? get() = currentConfig

    @Volatile
    private var activeSession: LoadedModelSession? = null

    private val stopRequested = AtomicBoolean(false)

    override suspend fun loadModel(config: LlamaModelConfig): Result<Unit> = withContext(inferenceDispatcher) {
        lifecycleMutex.withLock {
            _state.value = AiEngineState.Loading(config.displayName)

            val modelFile = File(config.modelFilePath)
            if (!modelFile.exists() || !modelFile.isFile || modelFile.length() <= 0L) {
                val err = AiEngineError(
                    code = AiErrorCode.MODEL_NOT_FOUND,
                    message = "Model (.pte) file not found or empty at: ${config.modelFilePath}"
                )
                _state.value = AiEngineState.Error(err)
                return@withLock Result.failure(ModelLoadException(err))
            }

            val tokenizerResult = tokenizerInspector.inspect(config.tokenizerFilePath)
            val tokenizerProfile = tokenizerResult.getOrElse { throwable ->
                val code = (throwable as? TokenizerValidationException)?.code ?: AiErrorCode.TOKENIZER_MISSING
                val err = AiEngineError(code = code, message = throwable.message ?: "Invalid tokenizer file.")
                _state.value = AiEngineState.Error(err)
                return@withLock Result.failure(ModelLoadException(err))
            }

            val tunedConfig = capabilityProfiler.tuneConfigForDevice(
                config.copy(
                    numBos = tokenizerProfile.numBos,
                    numEos = tokenizerProfile.numEos
                )
            )

            val memAssessment = capabilityProfiler.canLoadSafely(tunedConfig)
            if (!memAssessment.allowed) {
                val errCode = if (!capabilityProfiler.snapshot().supportsArm64OrX86_64) {
                    AiErrorCode.UNSUPPORTED_ABI
                } else {
                    AiErrorCode.INSUFFICIENT_MEMORY
                }
                val err = AiEngineError(
                    code = errCode,
                    message = memAssessment.reason ?: "Device memory check failed."
                )
                _state.value = AiEngineState.Error(err)
                return@withLock Result.failure(ModelLoadException(err))
            }

            // Release any previously loaded session before loading a new model to avoid double RAM usage.
            activeSession?.close()
            activeSession = null
            currentConfig = null

            val loadResult = modelLoader.load(tunedConfig)
            return@withLock loadResult.fold(
                onSuccess = { session ->
                    activeSession = session
                    currentConfig = tunedConfig
                    _state.value = AiEngineState.Ready(tunedConfig, InferenceBackend.EXECUTORCH_XNNPACK)
                    Result.success(Unit)
                },
                onFailure = { throwable ->
                    val err = (throwable as? ModelLoadException)?.engineError ?: AiEngineError(
                        code = AiErrorCode.MODEL_LOAD_FAILED,
                        message = throwable.message ?: "ExecuTorch failed to load ${tunedConfig.displayName}."
                    )
                    _state.value = AiEngineState.Error(err)
                    Result.failure(ModelLoadException(err))
                }
            )
        }
    }

    override fun generateStream(request: TutorPromptRequest): Flow<LlmStreamEvent> = callbackFlow {
        val session = activeSession
        val config = currentConfig
        if (session == null || config == null) {
            trySend(
                LlmStreamEvent.Failed(
                    AiEngineError(
                        code = AiErrorCode.MODEL_NOT_FOUND,
                        message = "No Llama model is loaded. Load a local .pte model first."
                    )
                )
            )
            close()
            return@callbackFlow
        }

        if (request.query.isBlank()) {
            trySend(
                LlmStreamEvent.Failed(
                    AiEngineError(
                        code = AiErrorCode.INVALID_REQUEST,
                        message = "Please enter a question or topic for the tutor."
                    )
                )
            )
            close()
            return@callbackFlow
        }

        stopRequested.set(false)
        val prompt = promptBuilder.buildPrompt(request, config.maxSequenceLength)

        val workerJob = launch(inferenceDispatcher) {
            lifecycleMutex.withLock {
                _state.value = AiEngineState.Generating(config, InferenceBackend.EXECUTORCH_XNNPACK)
                trySend(LlmStreamEvent.Started)

                val fullText = StringBuilder()
                var statsJson: String? = null
                var errorReported = false

                try {
                    session.generate(
                        prompt = prompt,
                        maxNewTokens = config.maxNewTokens,
                        seqLen = config.maxSequenceLength,
                        temperature = config.temperature,
                        numBos = config.numBos,
                        numEos = config.numEos,
                        listener = object : TokenGenerationListener {
                            override fun onToken(token: String) {
                                if (!stopRequested.get() && token.isNotEmpty()) {
                                    fullText.append(token)
                                    trySend(LlmStreamEvent.Token(token))
                                }
                            }

                            override fun onStats(stats: String) {
                                statsJson = stats
                            }

                            override fun onError(errorCode: Int, message: String) {
                                errorReported = true
                                val mappedCode = if (stopRequested.get()) {
                                    AiErrorCode.CANCELLED
                                } else {
                                    AiErrorCode.INFERENCE_FAILED
                                }
                                if (mappedCode == AiErrorCode.CANCELLED) {
                                    trySend(LlmStreamEvent.Cancelled)
                                } else {
                                    trySend(
                                        LlmStreamEvent.Failed(
                                            AiEngineError(
                                                code = mappedCode,
                                                message = message.ifBlank { "ExecuTorch error ($errorCode)" }
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    )

                    if (!errorReported) {
                        if (stopRequested.get()) {
                            trySend(LlmStreamEvent.Cancelled)
                        } else {
                            trySend(
                                LlmStreamEvent.Completed(
                                    fullText = fullText.toString(),
                                    statsJson = statsJson,
                                    tokensPerSecond = parseTokensPerSecond(statsJson)
                                )
                            )
                        }
                    }
                } catch (t: Throwable) {
                    if (stopRequested.get()) {
                        trySend(LlmStreamEvent.Cancelled)
                    } else {
                        trySend(
                            LlmStreamEvent.Failed(
                                AiEngineError(
                                    code = AiErrorCode.INFERENCE_FAILED,
                                    message = t.message ?: "Unexpected on-device inference failure."
                                )
                            )
                        )
                    }
                } finally {
                    session.resetContext()
                    if (activeSession != null && currentConfig != null) {
                        _state.value = AiEngineState.Ready(config, InferenceBackend.EXECUTORCH_XNNPACK)
                    }
                    close()
                }
            }
        }

        awaitClose {
            stopRequested.set(true)
            session.stop()
            workerJob.cancel()
        }
    }.flowOn(inferenceDispatcher)

    override suspend fun stopGeneration() {
        stopRequested.set(true)
        activeSession?.stop()
    }

    override suspend fun unloadModel() {
        stopRequested.set(true)
        activeSession?.stop()
        withContext(inferenceDispatcher) {
            lifecycleMutex.withLock {
                activeSession?.close()
                activeSession = null
                currentConfig = null
                _state.value = AiEngineState.Uninitialized
            }
        }
    }

    internal fun parseTokensPerSecond(statsJson: String?): Float? {
        if (statsJson.isNullOrBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(statsJson).jsonObject
            obj["tokens_per_second"]?.jsonPrimitive?.floatOrNull
                ?: obj["tps"]?.jsonPrimitive?.floatOrNull
        }.getOrNull()
    }
}
