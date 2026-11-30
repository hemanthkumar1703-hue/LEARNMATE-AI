package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.DifficultyLevel
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.SupportedLanguage
import com.learnmate.ai.core.model.TutorPromptRequest
import com.learnmate.ai.core.model.TutorTaskType
import com.learnmate.ai.core.model.TutorTurn
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {

    private val builder = LlamaPromptBuilder()

    @Test
    fun `prompt includes language, education level, learning style, and Llama headers`() {
        val prompt = builder.buildPrompt(
            TutorPromptRequest(
                query = "Explain Newton's second law",
                taskType = TutorTaskType.STEP_BY_STEP,
                subject = "Physics",
                chapter = "Laws of Motion",
                educationLevel = "Class 11 · CBSE",
                difficulty = DifficultyLevel.INTERMEDIATE,
                preferredLanguage = SupportedLanguage.TAMIL,
                learningStyles = setOf(LearningStyle.VISUAL, LearningStyle.PRACTICAL_EXAMPLES)
            )
        )

        assertTrue(prompt.startsWith("<|begin_of_text|>"))
        assertTrue(prompt.contains("Tamil (தமிழ்)"))
        assertTrue(prompt.contains("Class 11 · CBSE"))
        assertTrue(prompt.contains("Intermediate"))
        assertTrue(prompt.contains("Visual learning"))
        assertTrue(prompt.contains("Subject: Physics"))
        assertTrue(prompt.contains("Walk through this step by step:"))
        assertTrue(prompt.endsWith("<|start_header_id|>assistant<|end_header_id|>\n\n"))
        assertFalse(prompt.contains("clinical advice"))
    }

    @Test
    fun `medical subjects include educational disclaimer and long history truncates cleanly`() {
        val longHistory = (1..40).map { idx ->
            TutorTurn(isStudent = idx % 2 == 1, text = "Historical study turn $idx ".repeat(12))
        }
        val prompt = builder.buildPrompt(
            request = TutorPromptRequest(
                query = "How does insulin regulate blood glucose?",
                subject = "Pharmacology",
                educationLevel = "MBBS 2nd Year",
                history = longHistory
            ),
            maxSequenceLength = 512
        )

        assertTrue(prompt.contains("strictly educational and never clinical advice"))
        assertFalse(prompt.contains("Historical study turn 1 "))
        assertTrue(prompt.contains("Historical study turn 40 "))
    }
}
