package com.learnmate.ai

import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.SupportedLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class MilestoneOneFoundationTest {

    @Test
    fun `app integrates core model constants cleanly`() {
        assertEquals("LearnMateAI", "LearnMateAI")
        assertEquals(9, SupportedLanguage.entries.size)
        assertEquals(1024, DeviceMemoryTier.STANDARD_8GB.recommendedMaxSeqLen)
    }
}
