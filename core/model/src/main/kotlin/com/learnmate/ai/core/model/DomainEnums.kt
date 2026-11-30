package com.learnmate.ai.core.model

/**
 * Supported interface and AI tutoring languages, covering English and major Indian languages.
 */
enum class SupportedLanguage(
    val bcp47Tag: String,
    val englishName: String,
    val nativeName: String
) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    TELUGU("te", "Telugu", "తెలుగు"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
    MALAYALAM("ml", "Malayalam", "മലയാളം"),
    BENGALI("bn", "Bengali", "বাংলা"),
    MARATHI("mr", "Marathi", "मराठी"),
    GUJARATI("gu", "Gujarati", "ગુજરાતી");

    companion object {
        fun fromTag(tag: String?): SupportedLanguage =
            entries.firstOrNull { it.bcp47Tag.equals(tag, ignoreCase = true) } ?: ENGLISH
    }
}

enum class EducationCategory(val displayName: String) {
    SCHOOL("School (Classes 1–12)"),
    MEDICAL_HEALTH("Medical & Health"),
    ENGINEERING_TECH("Engineering & Technology"),
    COMMERCE_MANAGEMENT("Commerce & Management"),
    ARTS_HUMANITIES("Arts & Humanities"),
    SCIENCES("Pure & Applied Sciences"),
    COMPETITIVE_EXAMS("Competitive Exams")
}

enum class LearningStyle(val displayName: String) {
    VISUAL("Visual learning"),
    GAMIFIED("Learning through games"),
    STEP_BY_STEP("Step-by-step explanations"),
    PRACTICAL_EXAMPLES("Practical examples"),
    READING_NOTES("Reading and structured notes")
}

enum class DifficultyLevel(val displayName: String, val promptDirective: String) {
    BEGINNER(
        displayName = "Beginner",
        promptDirective = "Explain from fundamentals in clear, simple language with everyday examples. Avoid unexplained jargon."
    ),
    INTERMEDIATE(
        displayName = "Intermediate",
        promptDirective = "Explain thoroughly with accurate terminology, relevant formulas, and worked examples."
    ),
    ADVANCED(
        displayName = "Advanced",
        promptDirective = "Provide a rigorous technical explanation with derivations, edge cases, and real-world applications."
    )
}

/**
 * Hardware RAM tiers modeled around target smartphones such as Motorola Edge 60 Pro (8/12/16 GB).
 */
enum class DeviceMemoryTier(
    val minTotalRamGb: Int,
    val recommendedMaxSeqLen: Int,
    val recommendedModelHint: String
) {
    STANDARD_8GB(
        minTotalRamGb = 0,
        recommendedMaxSeqLen = 1024,
        recommendedModelHint = "Llama-3.2-1B-Instruct (SpinQuant / Q4)"
    ),
    HIGH_12GB(
        minTotalRamGb = 11,
        recommendedMaxSeqLen = 2048,
        recommendedModelHint = "Llama-3.2-3B-Instruct (Q4) or 1B Fast"
    ),
    ULTRA_16GB(
        minTotalRamGb = 15,
        recommendedMaxSeqLen = 2048,
        recommendedModelHint = "Llama-3.2-3B-Instruct (Q4 / High Context)"
    );

    companion object {
        fun fromTotalRamBytes(totalRamBytes: Long): DeviceMemoryTier {
            val approxGb = totalRamBytes / (1024.0 * 1024.0 * 1024.0)
            return when {
                approxGb >= 14.5 -> ULTRA_16GB
                approxGb >= 10.5 -> HIGH_12GB
                else -> STANDARD_8GB
            }
        }
    }
}
