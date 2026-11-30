package com.learnmate.ai.core.model

enum class InferenceBackend(val displayName: String) {
    EXECUTORCH_XNNPACK("ExecuTorch XNNPACK (CPU)"),
    MOCK_SIMULATOR("Mock Offline Simulator")
}

enum class AiErrorCode {
    MODEL_NOT_FOUND,
    TOKENIZER_MISSING,
    INSUFFICIENT_MEMORY,
    UNSUPPORTED_ABI,
    MODEL_LOAD_FAILED,
    INFERENCE_FAILED,
    INVALID_REQUEST,
    CANCELLED
}

data class AiEngineError(
    val code: AiErrorCode,
    val message: String,
    val recoverable: Boolean = true
)

sealed interface AiEngineState {
    data object Uninitialized : AiEngineState
    data class Loading(val modelName: String) : AiEngineState
    data class Ready(
        val config: LlamaModelConfig,
        val backend: InferenceBackend
    ) : AiEngineState
    data class Generating(
        val config: LlamaModelConfig,
        val backend: InferenceBackend
    ) : AiEngineState
    data class Error(val error: AiEngineError) : AiEngineState
}

enum class LlamaTokenizerType(
    val displayName: String,
    val defaultNumBos: Int,
    val defaultNumEos: Int
) {
    LLAMA3_TIKTOKEN("Llama 3 / 3.2 Tokenizer", defaultNumBos = 1, defaultNumEos = 0),
    SENTENCE_PIECE("SentencePiece (.model)", defaultNumBos = 1, defaultNumEos = 0)
}

data class TokenizerProfile(
    val path: String,
    val type: LlamaTokenizerType,
    val fileSizeBytes: Long,
    val numBos: Int = type.defaultNumBos,
    val numEos: Int = type.defaultNumEos
)

data class LlamaModelConfig(
    val id: String,
    val displayName: String,
    val modelFilePath: String,
    val tokenizerFilePath: String,
    val dataFilePath: String? = null,
    val estimatedMemoryMb: Int,
    val maxSequenceLength: Int = 1024,
    val maxNewTokens: Int = 384,
    val temperature: Float = 0.6f,
    val useMemoryMap: Boolean = true,
    val numBos: Int = 1,
    val numEos: Int = 0
)

data class LlamaPresetSpec(
    val id: String,
    val displayName: String,
    val fileNameHint: String,
    val tokenizerFileNameHint: String,
    val estimatedMemoryMb: Int,
    val minTier: DeviceMemoryTier,
    val recommendedSeqLen: Int
)

enum class TutorTaskType(val instructionLabel: String) {
    EXPLAIN_CONCEPT("Explain the concept clearly with structure and key takeaways."),
    ANSWER_QUESTION("Answer the student's question accurately and concisely."),
    GENERATE_EXAMPLE("Provide relatable, worked examples tailored to the student's level."),
    STEP_BY_STEP("Break down the solution or reasoning step by step so every transition is clear.")
}

data class TutorTurn(
    val isStudent: Boolean,
    val text: String
)

data class TutorPromptRequest(
    val query: String,
    val taskType: TutorTaskType = TutorTaskType.ANSWER_QUESTION,
    val subject: String? = null,
    val chapter: String? = null,
    val topic: String? = null,
    val educationLevel: String = "Class 10",
    val difficulty: DifficultyLevel = DifficultyLevel.BEGINNER,
    val preferredLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
    val learningStyles: Set<LearningStyle> = emptySet(),
    val history: List<TutorTurn> = emptyList()
)

sealed interface LlmStreamEvent {
    data object Started : LlmStreamEvent
    data class Token(val delta: String) : LlmStreamEvent
    data class Completed(
        val fullText: String,
        val statsJson: String? = null,
        val tokensPerSecond: Float? = null
    ) : LlmStreamEvent
    data class Failed(val error: AiEngineError) : LlmStreamEvent
    data object Cancelled : LlmStreamEvent
}

data class DeviceMemorySnapshot(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val isLowMemory: Boolean,
    val memoryTier: DeviceMemoryTier,
    val primaryAbi: String,
    val supportedAbis: List<String>
) {
    val supportsArm64OrX86_64: Boolean
        get() = supportedAbis.any { it == "arm64-v8a" || it == "x86_64" }
}

data class LocalModelInventory(
    val modelsDirectoryPath: String,
    val deviceSnapshot: DeviceMemorySnapshot,
    val discoveredConfigs: List<LlamaModelConfig>,
    val recommendedPreset: LlamaPresetSpec,
    val supportedPresets: List<LlamaPresetSpec>
)
