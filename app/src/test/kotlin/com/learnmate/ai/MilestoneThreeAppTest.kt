package com.learnmate.ai

import com.learnmate.ai.core.ai.ModelManager
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.TutorTaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestoneThreeAppTest {

    @Test
    fun `tutor task types and preset catalog support Edge 60 Pro memory tiers`() {
        assertEquals(4, TutorTaskType.entries.size)
        val presets = ModelManager.PRESET_CATALOG
        assertTrue(presets.any { it.minTier == DeviceMemoryTier.STANDARD_8GB })
        assertTrue(presets.any { it.minTier == DeviceMemoryTier.HIGH_12GB })
    }
}
