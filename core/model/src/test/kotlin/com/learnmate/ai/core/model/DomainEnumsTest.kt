package com.learnmate.ai.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DomainEnumsTest {

    @Test
    fun `supported language resolves bcp47 tag and falls back to English`() {
        assertEquals(SupportedLanguage.TAMIL, SupportedLanguage.fromTag("ta"))
        assertEquals(SupportedLanguage.HINDI, SupportedLanguage.fromTag("HI"))
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.fromTag("unknown"))
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.fromTag(null))
    }

    @Test
    fun `supported languages cover English and 8 Indian languages`() {
        assertEquals(9, SupportedLanguage.entries.size)
    }

    @Test
    fun `device memory tier maps Motorola Edge 60 Pro RAM variants accurately`() {
        val gb = 1024L * 1024L * 1024L
        assertEquals(DeviceMemoryTier.STANDARD_8GB, DeviceMemoryTier.fromTotalRamBytes(8L * gb))
        assertEquals(DeviceMemoryTier.HIGH_12GB, DeviceMemoryTier.fromTotalRamBytes(12L * gb))
        assertEquals(DeviceMemoryTier.ULTRA_16GB, DeviceMemoryTier.fromTotalRamBytes(16L * gb))
    }
}
