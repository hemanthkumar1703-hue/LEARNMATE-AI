package com.learnmate.ai.core.designsystem

import androidx.compose.ui.graphics.toArgb
import com.learnmate.ai.core.designsystem.theme.LearnMateColors
import com.learnmate.ai.core.designsystem.theme.LearnMateTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemTokensTest {

    @Test
    fun `brand color tokens match required hex palette`() {
        assertEquals(0xFF1D4ED8.toInt(), LearnMateColors.Primary.toArgb())
        assertEquals(0xFFF8FAFC.toInt(), LearnMateColors.Background.toArgb())
        assertEquals(0xFF14B8A6.toInt(), LearnMateColors.Accent.toArgb())
        assertEquals(0xFF0F172A.toInt(), LearnMateColors.TextPrimary.toArgb())
    }

    @Test
    fun `accessible typography uses readable body and label sizes`() {
        assertTrue(LearnMateTypography.bodyLarge.fontSize.value >= 16f)
        assertTrue(LearnMateTypography.bodyMedium.fontSize.value >= 14f)
        assertTrue(LearnMateTypography.labelSmall.fontSize.value >= 12f)
    }
}
