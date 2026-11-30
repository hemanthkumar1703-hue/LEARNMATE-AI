package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.AiEngineError
import com.learnmate.ai.core.model.AiEngineState
import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.DifficultyLevel
import com.learnmate.ai.core.model.InferenceBackend
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.TutorPromptRequest
import com.learnmate.ai.core.model.TutorTaskType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Deterministic offline mock inference engine for unit tests, Compose previews, and fallback
 * verification before native .pte weights are installed on a physical device.
 */
class MockAIEngine(
    private val promptBuilder: PromptBuilder = LlamaPromptBuilder(),
    private val simulatedAvailableMemoryMb: Long = 4096L,
    private val tokenDelayMs: Long = 15L,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : AIEngine {

    private val _state = MutableStateFlow<AiEngineState>(AiEngineState.Uninitialized)
    override val state: StateFlow<AiEngineState> = _state.asStateFlow()

    private var loadedConfig: LlamaModelConfig? = null
    override val activeConfig: LlamaModelConfig? get() = loadedConfig

    private val cancelRequested = AtomicBoolean(false)

    var lastBuiltPrompt: String? = null
        private set

    override suspend fun loadModel(config: LlamaModelConfig): Result<Unit> {
        _state.value = AiEngineState.Loading(config.displayName)
        if (config.estimatedMemoryMb > simulatedAvailableMemoryMb) {
            val error = AiEngineError(
                code = AiErrorCode.INSUFFICIENT_MEMORY,
                message = "Simulated RAM limit exceeded (${config.estimatedMemoryMb} MB > $simulatedAvailableMemoryMb MB)."
            )
            _state.value = AiEngineState.Error(error)
            return Result.failure(ModelLoadException(error))
        }
        loadedConfig = config
        _state.value = AiEngineState.Ready(config, InferenceBackend.MOCK_SIMULATOR)
        return Result.success(Unit)
    }

    override fun generateStream(request: TutorPromptRequest): Flow<LlmStreamEvent> = flow {
        val config = loadedConfig
        if (config == null) {
            val error = AiEngineError(
                code = AiErrorCode.MODEL_NOT_FOUND,
                message = "No offline model is loaded."
            )
            emit(LlmStreamEvent.Failed(error))
            return@flow
        }
        if (request.query.isBlank()) {
            emit(
                LlmStreamEvent.Failed(
                    AiEngineError(
                        code = AiErrorCode.INVALID_REQUEST,
                        message = "Question cannot be empty."
                    )
                )
            )
            return@flow
        }

        cancelRequested.set(false)
        _state.value = AiEngineState.Generating(config, InferenceBackend.MOCK_SIMULATOR)
        lastBuiltPrompt = promptBuilder.buildPrompt(request, config.maxSequenceLength)
        emit(LlmStreamEvent.Started)

        val responseText = buildEducationalResponse(request)
        val tokens = responseText.split(" ")
        val emitted = StringBuilder()

        try {
            for ((index, word) in tokens.withIndex()) {
                if (cancelRequested.get()) {
                    _state.value = AiEngineState.Ready(config, InferenceBackend.MOCK_SIMULATOR)
                    emit(LlmStreamEvent.Cancelled)
                    return@flow
                }
                if (tokenDelayMs > 0) delay(tokenDelayMs)
                if (cancelRequested.get()) {
                    _state.value = AiEngineState.Ready(config, InferenceBackend.MOCK_SIMULATOR)
                    emit(LlmStreamEvent.Cancelled)
                    return@flow
                }
                val chunk = if (index == tokens.lastIndex) word else "$word "
                emitted.append(chunk)
                emit(LlmStreamEvent.Token(chunk))
            }

            _state.value = AiEngineState.Ready(config, InferenceBackend.MOCK_SIMULATOR)
            emit(
                LlmStreamEvent.Completed(
                    fullText = emitted.toString(),
                    statsJson = """{"backend":"mock","tokens":${tokens.size}}""",
                    tokensPerSecond = 45.0f
                )
            )
        } catch (ce: CancellationException) {
            _state.value = AiEngineState.Ready(config, InferenceBackend.MOCK_SIMULATOR)
            throw ce
        }
    }.flowOn(dispatcher)

    override suspend fun stopGeneration() {
        cancelRequested.set(true)
    }

    override suspend fun unloadModel() {
        cancelRequested.set(true)
        loadedConfig = null
        _state.value = AiEngineState.Uninitialized
    }

    private fun buildEducationalResponse(request: TutorPromptRequest): String {
        val subjectTag = request.subject ?: "General Study"
        val levelTag = "${request.educationLevel} · ${request.difficulty.displayName}"
        val languageNote = "[${request.preferredLanguage.nativeName}]"
        val styleNote = if (LearningStyle.VISUAL in request.learningStyles) {
            "Imagine a visual diagram connecting the core parts."
        } else {
            "Focus on the underlying rule before memorizing shortcuts."
        }

        val body = when (request.taskType) {
            TutorTaskType.EXPLAIN_CONCEPT ->
                "Core idea ($subjectTag, $levelTag): ${request.query.trim()}. $styleNote Key takeaway: relate cause to effect clearly."
            TutorTaskType.GENERATE_EXAMPLE ->
                "Worked Example ($subjectTag, $levelTag) for '${request.query.trim()}': 1) Identify known quantities. 2) Apply the core principle. 3) Verify units and sanity-check the result."
            TutorTaskType.STEP_BY_STEP ->
                "Step-by-Step Guide ($subjectTag, $levelTag) for '${request.query.trim()}': Step 1: State what is given. Step 2: Choose the governing formula or rule. Step 3: Substitute values carefully. Step 4: Interpret the final answer."
            TutorTaskType.ANSWER_QUESTION ->
                valByDifficulty(request)
        }
        return "$languageNote $body"
    }

    private fun valByDifficulty(request: TutorPromptRequest): String = when (request.difficulty) {
        DifficultyLevel.BEGINNER ->
            "Simple explanation (${request.educationLevel}): ${request.query.trim()} works from basic everyday cause and effect."
        DifficultyLevel.INTERMEDIATE ->
            "Technical explanation (${request.educationLevel}): ${request.query.trim()} follows standard subject principles and structured definitions."
        DifficultyLevel.ADVANCED ->
            "In-depth analysis (${request.educationLevel}): ${request.query.trim()} involves formal derivations, boundary conditions, and applied extensions."
    }
}
