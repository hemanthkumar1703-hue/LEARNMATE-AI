package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.TutorPromptRequest
import com.learnmate.ai.core.model.TutorTaskType

interface PromptBuilder {
    fun buildPrompt(request: TutorPromptRequest, maxSequenceLength: Int = 1024): String
}

/**
 * Builds Llama 3 / 3.2 instruct chat prompts tailored to student language, education level,
 * learning styles, task type, and device sequence-length budget.
 */
class LlamaPromptBuilder : PromptBuilder {

    override fun buildPrompt(request: TutorPromptRequest, maxSequenceLength: Int): String {
        val styleDirectives = if (request.learningStyles.isEmpty()) {
            "Use clear structure with short paragraphs."
        } else {
            "Adapt teaching style to: ${request.learningStyles.joinToString(", ") { it.displayName }}."
        }

        val contextParts = buildList {
            request.subject?.takeIf { it.isNotBlank() }?.let { add("Subject: $it") }
            request.chapter?.takeIf { it.isNotBlank() }?.let { add("Chapter: $it") }
            request.topic?.takeIf { it.isNotBlank() }?.let { add("Topic: $it") }
        }

        val isMedicalTopic = listOf(request.subject, request.chapter, request.topic, request.educationLevel)
            .filterNotNull()
            .any { text ->
                text.contains("medical", ignoreCase = true) ||
                    text.contains("anatomy", ignoreCase = true) ||
                    text.contains("pharmacology", ignoreCase = true) ||
                    text.contains("neet", ignoreCase = true) ||
                    text.contains("mbbs", ignoreCase = true)
            }

        val systemInstruction = buildString {
            append("You are LEARNMATE AI, an offline academic tutor. ")
            append("Reply in ${request.preferredLanguage.englishName} (${request.preferredLanguage.nativeName}). ")
            append("Student level: ${request.educationLevel}. ")
            append("Difficulty tier: ${request.difficulty.displayName} — ${request.difficulty.promptDirective} ")
            append("Task goal: ${request.taskType.instructionLabel} ")
            append(styleDirectives)
            append(" Show mathematical steps clearly and use fenced code blocks for programming examples. ")
            append("Never invent citations or references.")
            if (isMedicalTopic) {
                append(" Medical and health explanations are strictly educational and never clinical advice.")
            }
            if (contextParts.isNotEmpty()) {
                append(" Context -> ${contextParts.joinToString("; ")}.")
            }
        }

        // Approximate 3.2 characters per token; reserve headroom for prompt overhead and generated tokens.
        val historyCharBudget = (maxSequenceLength * 2).coerceIn(600, 3200)
        val trimmedHistory = trimHistoryToBudget(request, historyCharBudget)

        return buildString {
            append("<|begin_of_text|>")
            append("<|start_header_id|>system<|end_header_id|>\n\n")
            append(systemInstruction)
            append("<|eot_id|>")

            trimmedHistory.forEach { turn ->
                val role = if (turn.isStudent) "user" else "assistant"
                append("<|start_header_id|>$role<|end_header_id|>\n\n")
                append(turn.text.trim())
                append("<|eot_id|>")
            }

            val formattedQuery = when (request.taskType) {
                TutorTaskType.EXPLAIN_CONCEPT -> "Explain this concept: ${request.query.trim()}"
                TutorTaskType.GENERATE_EXAMPLE -> "Give worked examples for: ${request.query.trim()}"
                TutorTaskType.STEP_BY_STEP -> "Walk through this step by step: ${request.query.trim()}"
                TutorTaskType.ANSWER_QUESTION -> request.query.trim()
            }

            append("<|start_header_id|>user<|end_header_id|>\n\n")
            append(formattedQuery)
            append("<|eot_id|>")
            append("<|start_header_id|>assistant<|end_header_id|>\n\n")
        }
    }

    private fun trimHistoryToBudget(request: TutorPromptRequest, charBudget: Int) = buildList {
        var usedChars = 0
        for (turn in request.history.asReversed()) {
            val len = turn.text.length + 48
            if (usedChars + len > charBudget) break
            add(turn)
            usedChars += len
        }
    }.asReversed()
}
