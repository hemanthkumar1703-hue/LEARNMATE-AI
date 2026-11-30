package com.learnmate.ai.core.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.learnmate.ai.core.model.DeviceMemorySnapshot
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.core.model.LlamaModelConfig

interface DeviceCapabilityProfiler {
    fun snapshot(): DeviceMemorySnapshot
    fun canLoadSafely(config: LlamaModelConfig): MemoryAssessment
    fun tuneConfigForDevice(config: LlamaModelConfig): LlamaModelConfig
}

data class MemoryAssessment(
    val allowed: Boolean,
    val availableRamMb: Long,
    val requiredRamWithHeadroomMb: Long,
    val reason: String? = null
)

class AndroidDeviceCapabilityProfiler(
    private val context: Context,
    private val safetyHeadroomMb: Long = DEFAULT_SAFETY_HEADROOM_MB
) : DeviceCapabilityProfiler {

    override fun snapshot(): DeviceMemorySnapshot {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalMb = memInfo.totalMem / BYTES_PER_MB
        val availMb = memInfo.availMem / BYTES_PER_MB
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()

        return DeviceMemorySnapshot(
            totalRamMb = totalMb,
            availableRamMb = availMb,
            isLowMemory = memInfo.lowMemory,
            memoryTier = DeviceMemoryTier.fromTotalRamBytes(memInfo.totalMem),
            primaryAbi = abis.firstOrNull() ?: "unknown",
            supportedAbis = abis
        )
    }

    override fun canLoadSafely(config: LlamaModelConfig): MemoryAssessment {
        val snap = snapshot()
        if (!snap.supportsArm64OrX86_64) {
            return MemoryAssessment(
                allowed = false,
                availableRamMb = snap.availableRamMb,
                requiredRamWithHeadroomMb = config.estimatedMemoryMb + safetyHeadroomMb,
                reason = "Unsupported CPU ABI (${snap.primaryAbi}). ExecuTorch requires arm64-v8a or x86_64."
            )
        }
        val requiredMb = config.estimatedMemoryMb.toLong() + safetyHeadroomMb
        if (snap.isLowMemory || snap.availableRamMb < requiredMb) {
            return MemoryAssessment(
                allowed = false,
                availableRamMb = snap.availableRamMb,
                requiredRamWithHeadroomMb = requiredMb,
                reason = "Insufficient free RAM (${snap.availableRamMb} MB available, ${requiredMb} MB needed with OS headroom) for ${config.displayName}."
            )
        }
        return MemoryAssessment(
            allowed = true,
            availableRamMb = snap.availableRamMb,
            requiredRamWithHeadroomMb = requiredMb
        )
    }

    override fun tuneConfigForDevice(config: LlamaModelConfig): LlamaModelConfig {
        val snap = snapshot()
        val cappedSeqLen = config.maxSequenceLength.coerceAtMost(snap.memoryTier.recommendedMaxSeqLen)
        return config.copy(
            maxSequenceLength = cappedSeqLen,
            useMemoryMap = true
        )
    }

    companion object {
        private const val BYTES_PER_MB = 1024L * 1024L
        const val DEFAULT_SAFETY_HEADROOM_MB = 1024L
    }
}
