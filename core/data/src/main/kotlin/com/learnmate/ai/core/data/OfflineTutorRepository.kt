package com.learnmate.ai.core.data

import com.learnmate.ai.core.ai.AIEngine
import com.learnmate.ai.core.ai.ModelLoadException
import com.learnmate.ai.core.ai.ModelManager
import com.learnmate.ai.core.model.AiEngineError
import com.learnmate.ai.core.model.AiEngineState
import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.DifficultyLevel
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.LocalModelInventory
import com.learnmate.ai.core.model.TutorPromptRequest
import com.learnmate.ai.core.model.TutorTaskType
import com.learnmate.ai.core.model.TutorTurn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

class OfflineTutorRepository(
    private val studentRepository: StudentRepository,
    private val aiEngine: AIEngine,
    private val modelManager: ModelManager
) : TutorRepository {

    override val engineState: StateFlow<AiEngineState> = aiEngine.state

    override fun inspectDeviceAndModels(): LocalModelInventory = modelManager.inspectInventory()

    override suspend fun loadBestAvailableModel(): Result<LlamaModelConfig> {
        val candidate = modelManager.selectBestLoadableModel()
            ?: run {
                val inventory = modelManager.inspectInventory()
                val msg = if (inventory.discoveredConfigs.isEmpty()) {
                    "No local .pte Llama model + tokenizer found in ${inventory.modelsDirectoryPath}."
                } else {
                    "Found ${inventory.discoveredConfigs.size} local model(s), but free RAM (${inventory.deviceSnapshot.availableRamMb} MB) is insufficient."
                }
                val code = if (inventory.discoveredConfigs.isEmpty()) {
                    AiErrorCode.MODEL_NOT_FOUND
                } else {
                    AiErrorCode.INSUFFICIENT_MEMORY
                }
                return Result.failure(ModelLoadException(AiEngineError(code = code, message = msg)))
            }

        return aiEngine.loadModel(candidate).map { candidate }
    }

    override suspend fun loadModel(config: LlamaModelConfig): Result<Unit> = aiEngine.loadModel(config)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun askTutor(
        query: String,
        taskType: TutorTaskType,
        subject: String?,
        chapter: String?,
        topic: String?,
        history: List<TutorTurn>
    ): Flow<LlmStreamEvent> = flow {
        val dashboard = studentRepository.observeDashboard().first()
        val preferences = studentRepository.preferences.first()
        val student = dashboard?.student

        val request = TutorPromptRequest(
            query = query,
            taskType = taskType,
            subject = subject,
            chapter = chapter,
            topic = topic,
            educationLevel = student?.academicLevel ?: "Class 10",
            difficulty = preferences.preferredDifficulty,
            preferredLanguage = student?.preferredLanguage ?: preferences.preferredLanguage,
            learningStyles = student?.learningStyles ?: preferences.preferredLearningStyles,
            history = history
        )
        emit(request)
    }.flatMapLatest { request ->
        if (aiEngine.activeConfig == null) {
            val loaded = loadBestAvailableModel()
            if (loaded.isFailure) {
                val err = (loaded.exceptionOrNull() as? ModelLoadException)?.engineError
                    ?: AiEngineError(
                        code = AiErrorCode.MODEL_NOT_FOUND,
                        message = loaded.exceptionOrNull()?.message ?: "Offline Llama model not loaded."
                    )
                return@flatMapLatest flowOf(LlmStreamEvent.Failed(err))
            }
        }
        aiEngine.generateStream(request)
    }

    override suspend fun stopGeneration() {
        aiEngine.stopGeneration()
    }

    override suspend fun unloadModel() {
        aiEngine.unloadModel()
    }
}
