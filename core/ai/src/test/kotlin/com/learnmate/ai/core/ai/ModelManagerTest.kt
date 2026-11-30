package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.DeviceMemorySnapshot
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.LlamaModelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ModelManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `discovers local pte and tokenizer pair and selects safe model for device RAM`() {
        val modelsDir = tempFolder.newFolder("models")
        File(modelsDir, "llama3_2_1b_spinquant.pte").writeBytes(ByteArray(1024))
        File(modelsDir, "tokenizer.model").writeBytes(ByteArray(512))
        File(modelsDir, "llama3_2_3b_q4.pte").writeBytes(ByteArray(2048))

        val profiler8GbLowFree = FakeProfiler(
            snapshot = DeviceMemorySnapshot(
                totalRamMb = 8192,
                availableRamMb = 2500, // Fits 1B (~1100+1024), NOT 3B (~2400+1024)
                isLowMemory = false,
                memoryTier = DeviceMemoryTier.STANDARD_8GB,
                primaryAbi = "arm64-v8a",
                supportedAbis = listOf("arm64-v8a")
            )
        )

        val manager = ModelManager(modelsDir, profiler8GbLowFree)
        val discovered = manager.discoverLocalModels()
        assertEquals(2, discovered.size)

        val best = manager.selectBestLoadableModel()
        assertNotNull(best)
        assertTrue(best!!.id.contains("1b"))
        assertEquals(1024, best.maxSequenceLength)

        val preset8 = manager.recommendedPresetForDevice()
        assertEquals("llama-3.2-1b-instruct-spinquant", preset8.id)
    }

    @Test
    fun `ignores pte without tokenizer and recommends 3B preset on 12GB Edge 60 Pro`() {
        val modelsDir = tempFolder.newFolder("models_empty_tok")
        File(modelsDir, "orphan.pte").writeBytes(ByteArray(1024))

        val profiler12Gb = FakeProfiler(
            snapshot = DeviceMemorySnapshot(
                totalRamMb = 12288,
                availableRamMb = 7200,
                isLowMemory = false,
                memoryTier = DeviceMemoryTier.HIGH_12GB,
                primaryAbi = "arm64-v8a",
                supportedAbis = listOf("arm64-v8a")
            )
        )

        val manager = ModelManager(modelsDir, profiler12Gb)
        assertTrue(manager.discoverLocalModels().isEmpty())
        assertNull(manager.selectBestLoadableModel())
        assertEquals("llama-3.2-3b-instruct-q4", manager.recommendedPresetForDevice().id)
        assertFalse(profiler12Gb.canLoadSafely(
            LlamaModelConfig("huge", "Huge", "/a", "/b", estimatedMemoryMb = 7000)
        ).allowed)
    }

    private class FakeProfiler(
        private val snapshot: DeviceMemorySnapshot
    ) : DeviceCapabilityProfiler {
        override fun snapshot(): DeviceMemorySnapshot = snapshot

        override fun canLoadSafely(config: LlamaModelConfig): MemoryAssessment {
            val required = config.estimatedMemoryMb.toLong() + 1024L
            val ok = snapshot.supportsArm64OrX86_64 && !snapshot.isLowMemory && snapshot.availableRamMb >= required
            return MemoryAssessment(
                allowed = ok,
                availableRamMb = snapshot.availableRamMb,
                requiredRamWithHeadroomMb = required,
                reason = if (ok) null else "Insufficient RAM"
            )
        }

        override fun tuneConfigForDevice(config: LlamaModelConfig): LlamaModelConfig =
            config.copy(maxSequenceLength = config.maxSequenceLength.coerceAtMost(snapshot.memoryTier.recommendedMaxSeqLen))
    }
}
