package com.learnmate.ai.core.ai

import android.content.Context
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.LlamaModelConfig
import com.learnmate.ai.core.model.LlamaPresetSpec
import com.learnmate.ai.core.model.LocalModelInventory
import java.io.File

/**
 * Discovers, validates, and selects offline Llama (.pte) + tokenizer pairs stored locally on device.
 * Never triggers background network downloads.
 */
class ModelManager(
    private val modelsDir: File,
    private val capabilityProfiler: DeviceCapabilityProfiler
) {
    constructor(context: Context, capabilityProfiler: DeviceCapabilityProfiler) : this(
        modelsDir = File(context.applicationContext.filesDir, DEFAULT_MODELS_DIR),
        capabilityProfiler = capabilityProfiler
    )

    fun ensureModelsDirectory(): File {
        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }
        return modelsDir
    }

    fun recommendedPresetForDevice(): LlamaPresetSpec {
        val snap = capabilityProfiler.snapshot()
        return PRESET_CATALOG
            .filter { snap.memoryTier.minTotalRamGb >= it.minTier.minTotalRamGb }
            .maxByOrNull { it.minTier.minTotalRamGb }
            ?: PRESET_CATALOG.first()
    }

    fun inspectInventory(): LocalModelInventory {
        ensureModelsDirectory()
        val snap = capabilityProfiler.snapshot()
        val discovered = discoverLocalModels()
        return LocalModelInventory(
            modelsDirectoryPath = modelsDir.absolutePath,
            deviceSnapshot = snap,
            discoveredConfigs = discovered,
            recommendedPreset = recommendedPresetForDevice(),
            supportedPresets = PRESET_CATALOG
        )
    }

    fun discoverLocalModels(): List<LlamaModelConfig> {
        if (!modelsDir.exists() || !modelsDir.isDirectory) return emptyList()

        val files = modelsDir.listFiles()?.filter { it.isFile }.orEmpty()
        val pteFiles = files.filter { it.extension.equals("pte", ignoreCase = true) }
        val tokenizerCandidate = files.firstOrNull {
            it.name.equals("tokenizer.model", ignoreCase = true) ||
                it.name.equals("tokenizer.bin", ignoreCase = true) ||
                it.extension.equals("model", ignoreCase = true)
        }

        return pteFiles.mapNotNull { pteFile ->
            val pairedTokenizer = files.firstOrNull {
                it.nameWithoutExtension.equals(pteFile.nameWithoutExtension, ignoreCase = true) &&
                    (it.extension.equals("model", ignoreCase = true) || it.extension.equals("bin", ignoreCase = true))
            } ?: tokenizerCandidate ?: return@mapNotNull null

            val matchingData = files.firstOrNull {
                it.nameWithoutExtension.equals(pteFile.nameWithoutExtension, ignoreCase = true) &&
                    it.extension.equals("ptd", ignoreCase = true)
            }

            val sizeMb = ((pteFile.length() / (1024.0 * 1024.0)) * 1.35).toInt().coerceAtLeast(512)
            val is3b = pteFile.name.contains("3b", ignoreCase = true)
            val rawConfig = LlamaModelConfig(
                id = pteFile.nameWithoutExtension.lowercase(),
                displayName = pteFile.nameWithoutExtension,
                modelFilePath = pteFile.absolutePath,
                tokenizerFilePath = pairedTokenizer.absolutePath,
                dataFilePath = matchingData?.absolutePath,
                estimatedMemoryMb = if (is3b) maxOf(sizeMb, 2400) else maxOf(sizeMb, 1100),
                maxSequenceLength = capabilityProfiler.snapshot().memoryTier.recommendedMaxSeqLen,
                useMemoryMap = true
            )
            capabilityProfiler.tuneConfigForDevice(rawConfig)
        }
    }

    fun selectBestLoadableModel(): LlamaModelConfig? {
        return discoverLocalModels().firstOrNull { capabilityProfiler.canLoadSafely(it).allowed }
    }

    companion object {
        const val DEFAULT_MODELS_DIR = "learnmate_models"

        val PRESET_CATALOG: List<LlamaPresetSpec> = listOf(
            LlamaPresetSpec(
                id = "llama-3.2-1b-instruct-spinquant",
                displayName = "Llama 3.2 1B Instruct (SpinQuant / Q4)",
                fileNameHint = "llama3_2_1b_spinquant.pte",
                tokenizerFileNameHint = "tokenizer.model",
                estimatedMemoryMb = 1350,
                minTier = DeviceMemoryTier.STANDARD_8GB,
                recommendedSeqLen = 1024
            ),
            LlamaPresetSpec(
                id = "llama-3.2-3b-instruct-q4",
                displayName = "Llama 3.2 3B Instruct (Q4)",
                fileNameHint = "llama3_2_3b_q4.pte",
                tokenizerFileNameHint = "tokenizer.model",
                estimatedMemoryMb = 2850,
                minTier = DeviceMemoryTier.HIGH_12GB,
                recommendedSeqLen = 2048
            )
        )
    }
}
