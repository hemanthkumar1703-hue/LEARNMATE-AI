package com.learnmate.ai.core.ai

import com.learnmate.ai.core.model.AiErrorCode
import com.learnmate.ai.core.model.LlamaTokenizerType
import com.learnmate.ai.core.model.TokenizerProfile
import java.io.File

class TokenizerValidationException(
    val code: AiErrorCode,
    override val message: String
) : IllegalStateException(message)

/**
 * Validates offline tokenizer binaries (.model / .bin / .json) before initializing ExecuTorch LlmModule.
 */
class TokenizerInspector {

    fun inspect(tokenizerPath: String): Result<TokenizerProfile> {
        if (tokenizerPath.isBlank()) {
            return Result.failure(
                TokenizerValidationException(
                    AiErrorCode.TOKENIZER_MISSING,
                    "Tokenizer file path is empty."
                )
            )
        }
        val file = File(tokenizerPath)
        if (!file.exists() || !file.isFile || !file.canRead()) {
            return Result.failure(
                TokenizerValidationException(
                    AiErrorCode.TOKENIZER_MISSING,
                    "Tokenizer file not found or unreadable: $tokenizerPath"
                )
            )
        }
        val size = file.length()
        if (size <= 0L) {
            return Result.failure(
                TokenizerValidationException(
                    AiErrorCode.TOKENIZER_MISSING,
                    "Tokenizer file is empty: $tokenizerPath"
                )
            )
        }

        val lowerName = file.name.lowercase()
        val type = when {
            lowerName.endsWith(".bin") || lowerName.endsWith(".json") -> LlamaTokenizerType.LLAMA3_TIKTOKEN
            else -> LlamaTokenizerType.SENTENCE_PIECE
        }

        return Result.success(
            TokenizerProfile(
                path = file.absolutePath,
                type = type,
                fileSizeBytes = size,
                numBos = type.defaultNumBos,
                numEos = type.defaultNumEos
            )
        )
    }
}
