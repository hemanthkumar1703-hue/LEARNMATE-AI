package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.AiEngineState
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlmStreamEvent
import com.learnmate.ai.core.model.TutorPromptRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Modular contract for on-device LLM tutoring engines.
 * Decouples UI and repositories from specific inference runtimes (e.g. ExecuTorch, mock simulator).
 */
interface AIEngine {
    val state: StateFlow<AiEngineState>
    val activeConfig: LlamaModelConfig?

    suspend fun loadModel(config: LlamaModelConfig): Result<Unit>

    fun generateStream(request: TutorPromptRequest): Flow<LlmStreamEvent>

    suspend fun stopGeneration()

    suspend fun unloadModel()
}
