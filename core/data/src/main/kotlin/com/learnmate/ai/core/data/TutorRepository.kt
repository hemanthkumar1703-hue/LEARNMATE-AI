package com.learnmate.ai.core.data

import com.learnmate.ai.core.model.AiEngineState
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.LocalModelInventory
import com.learnmate.ai.core.model.TutorTaskType
import com.learnmate.ai.core.model.TutorTurn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface TutorRepository {
    val engineState: StateFlow<AiEngineState>

    fun inspectDeviceAndModels(): LocalModelInventory

    suspend fun loadBestAvailableModel(): Result<LlamaModelConfig>

    suspend fun loadModel(config: LlamaModelConfig): Result<Unit>

    fun askTutor(
        query: String,
        taskType: TutorTaskType = TutorTaskType.ANSWER_QUESTION,
        subject: String? = null,
        chapter: String? = null,
        topic: String? = null,
        history: List<TutorTurn> = emptyList()
    ): Flow<LlmStreamEvent>

    fun explainConcept(
        concept: String,
        subject: String? = null,
        history: List<TutorTurn> = emptyList()
    ): Flow<LlmStreamEvent> = askTutor(
        query = concept,
        taskType = TutorTaskType.EXPLAIN_CONCEPT,
        subject = subject,
        history = history
    )

    fun answerQuestion(
        question: String,
        subject: String? = null,
        history: List<TutorTurn> = emptyList()
    ): Flow<LlmStreamEvent> = askTutor(
        query = question,
        taskType = TutorTaskType.ANSWER_QUESTION,
        subject = subject,
        history = history
    )

    fun generateExample(
        topic: String,
        subject: String? = null,
        history: List<TutorTurn> = emptyList()
    ): Flow<LlmStreamEvent> = askTutor(
        query = topic,
        taskType = TutorTaskType.GENERATE_EXAMPLE,
        subject = subject,
        history = history
    )

    fun explainStepByStep(
        problemOrTopic: String,
        subject: String? = null,
        history: List<TutorTurn> = emptyList()
    ): Flow<LlmStreamEvent> = askTutor(
        query = problemOrTopic,
        taskType = TutorTaskType.STEP_BY_STEP,
        subject = subject,
        history = history
    )

    suspend fun stopGeneration()

    suspend fun unloadModel()
}
