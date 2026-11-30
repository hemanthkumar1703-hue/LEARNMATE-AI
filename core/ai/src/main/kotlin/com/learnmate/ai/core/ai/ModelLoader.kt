package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.AiEngineError
import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.LlamaModelConfig
import org.pytorch.executorch.ExecuTorchRuntime
import org.pytorch.executorch.ExecutorchRuntimeException
import org.pytorch.executorch.extension.llm.LlmCallback
import org.pytorch.executorch.extension.llm.LlmGenerationConfig
import org.pytorch.executorch.extension.llm.LlmModule
import org.pytorch.executorch.extension.llm.LlmModuleConfig
import java.io.Closeable

class ModelLoadException(val engineError: AiEngineError) : RuntimeException(engineError.message)

interface TokenGenerationListener {
    fun onToken(token: String)
    fun onStats(statsJson: String)
    fun onError(errorCode: Int, message: String)
}

interface LoadedModelSession : Closeable {
    fun generate(
        prompt: String,
        maxNewTokens: Int,
        seqLen: Int,
        temperature: Float,
        numBos: Int,
        numEos: Int,
        listener: TokenGenerationListener
    )

    fun stop()
    fun resetContext()
}

interface ModelLoader {
    fun load(config: LlamaModelConfig): Result<LoadedModelSession>
    fun registeredBackends(): List<String>
}

/**
 * Production ModelLoader backed by PyTorch ExecuTorch Android (org.pytorch:executorch-android:1.5.1).
 */
class ExecuTorchModelLoader : ModelLoader {

    override fun load(config: LlamaModelConfig): Result<LoadedModelSession> {
        return try {
            val builder = LlmModuleConfig.create()
                .modulePath(config.modelFilePath)
                .tokenizerPath(config.tokenizerFilePath)
                .temperature(config.temperature)
                .modelType(LlmModuleConfig.MODEL_TYPE_TEXT)
                .numBos(config.numBos)
                .numEos(config.numEos)
                .loadMode(
                    if (config.useMemoryMap) {
                        LlmModuleConfig.LOAD_MODE_MMAP
                    } else {
                        LlmModuleConfig.LOAD_MODE_FILE
                    }
                )
            config.dataFilePath?.takeIf { it.isNotBlank() }?.let { builder.dataPath(it) }

            val module = LlmModule(builder.build())
            module.load()
            Result.success(ExecuTorchLlmSession(module))
        } catch (err: UnsatisfiedLinkError) {
            Result.failure(
                ModelLoadException(
                    AiEngineError(
                        code = AiErrorCode.UNSUPPORTED_ABI,
                        message = "ExecuTorch native library unavailable for this CPU architecture: ${err.message}",
                        recoverable = false
                    )
                )
            )
        } catch (err: ExecutorchRuntimeException) {
            Result.failure(
                ModelLoadException(
                    mapExecutorchErrorCode(
                        errorCode = err.errorCode,
                        detail = err.getDetailedError().ifBlank { err.message.orEmpty() }
                    )
                )
            )
        } catch (err: Throwable) {
            Result.failure(
                ModelLoadException(
                    AiEngineError(
                        code = AiErrorCode.MODEL_LOAD_FAILED,
                        message = err.message ?: "Failed to initialize ExecuTorch LlmModule."
                    )
                )
            )
        }
    }

    override fun registeredBackends(): List<String> =
        runCatching { ExecuTorchRuntime.getRegisteredBackends().toList() }.getOrDefault(emptyList())

    companion object {
        // Verified ExecuTorch runtime codes from org.pytorch.executorch.ExecutorchRuntimeException
        const val ET_NOT_FOUND = 32
        const val ET_MEMORY_ALLOCATION_FAILED = 33
        const val ET_OUT_OF_RESOURCES = 37
        const val ET_DELEGATE_MEMORY_ALLOCATION_FAILED = 49

        internal fun mapExecutorchErrorCode(errorCode: Int, detail: String): AiEngineError {
            val code = when (errorCode) {
                ET_MEMORY_ALLOCATION_FAILED,
                ET_DELEGATE_MEMORY_ALLOCATION_FAILED,
                ET_OUT_OF_RESOURCES -> AiErrorCode.INSUFFICIENT_MEMORY
                ET_NOT_FOUND -> AiErrorCode.MODEL_NOT_FOUND
                else -> AiErrorCode.MODEL_LOAD_FAILED
            }
            return AiEngineError(
                code = code,
                message = detail.ifBlank { "ExecuTorch runtime error ($errorCode)" }
            )
        }
    }
}

private class ExecuTorchLlmSession(
    private val module: LlmModule
) : LoadedModelSession {

    override fun generate(
        prompt: String,
        maxNewTokens: Int,
        seqLen: Int,
        temperature: Float,
        numBos: Int,
        numEos: Int,
        listener: TokenGenerationListener
    ) {
        val genConfig = LlmGenerationConfig.create()
            .echo(false)
            .maxNewTokens(maxNewTokens)
            .seqLen(seqLen)
            .temperature(temperature)
            .numBos(numBos)
            .numEos(numEos)
            .build()

        module.generate(
            prompt,
            genConfig,
            object : LlmCallback {
                override fun onResult(result: String) {
                    listener.onToken(result)
                }

                override fun onStats(stats: String) {
                    listener.onStats(stats)
                }

                override fun onError(errorCode: Int, message: String) {
                    listener.onError(errorCode, message)
                }
            }
        )
    }

    override fun stop() {
        runCatching { module.stop() }
    }

    override fun resetContext() {
        runCatching { module.resetContext() }
    }

    override fun close() {
        runCatching { module.stop() }
        runCatching { module.close() }
    }
}
