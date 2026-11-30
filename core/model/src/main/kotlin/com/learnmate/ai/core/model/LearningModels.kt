package com.learnmate.ai.core.model

/**
 * High-level academic track presented during student onboarding.
 */
enum class OnboardingTrack(
    val displayName: String,
    val subtitle: String
) {
    SCHOOL("School", "Classes 1–12 · CBSE, ICSE & State Boards"),
    COLLEGE("College", "Engineering, Medical, Commerce, Arts & Sciences"),
    COMPETITIVE_EXAMS("Competitive Exams", "JEE, NEET, UPSC, GATE, SSC, CAT & CUET");

    fun supportedCategories(): List<EducationCategory> = when (this) {
        SCHOOL -> listOf(EducationCategory.SCHOOL)
        COLLEGE -> listOf(
            EducationCategory.ENGINEERING_TECH,
            EducationCategory.MEDICAL_HEALTH,
            EducationCategory.COMMERCE_MANAGEMENT,
            EducationCategory.ARTS_HUMANITIES,
            EducationCategory.SCIENCES
        )
        COMPETITIVE_EXAMS -> listOf(EducationCategory.COMPETITIVE_EXAMS)
    }

    fun academicLevelOptions(): List<String> = when (this) {
        SCHOOL -> (6..12).map { "Class $it" } + (1..5).map { "Class $it" }
        COLLEGE -> listOf(
            "1st Year (Sem 1–2)",
            "2nd Year (Sem 3–4)",
            "3rd Year (Sem 5–6)",
            "4th Year (Sem 7–8)"
        )
        COMPETITIVE_EXAMS -> listOf(
            "JEE Main",
            "JEE Advanced",
            "NEET UG",
            "UPSC CSE",
            "GATE",
            "SSC CGL",
            "CAT",
            "CUET"
        )
    }

    fun subjectSuggestions(category: EducationCategory, academicLevel: String): List<String> = when (this) {
        SCHOOL -> listOf(
            "Mathematics",
            "Physics",
            "Chemistry",
            "Biology",
            "Computer Science",
            "English",
            "Social Science",
            "Economics"
        )
        COLLEGE -> when (category) {
            EducationCategory.ENGINEERING_TECH -> listOf(
                "Data Structures",
                "Algorithms",
                "Operating Systems",
                "DBMS",
                "Linear Algebra",
                "Machine Learning",
                "Python",
                "Computer Networks"
            )
            EducationCategory.MEDICAL_HEALTH -> listOf(
                "Anatomy",
                "Physiology",
                "Biochemistry",
                "Pathology",
                "Pharmacology",
                "Microbiology"
            )
            EducationCategory.COMMERCE_MANAGEMENT -> listOf(
                "Financial Accounting",
                "Microeconomics",
                "Macroeconomics",
                "Corporate Finance",
                "Business Analytics",
                "Taxation"
            )
            EducationCategory.ARTS_HUMANITIES -> listOf(
                "History",
                "Political Science",
                "Psychology",
                "Sociology",
                "English Literature",
                "Constitutional Law"
            )
            else -> listOf(
                "Physics",
                "Chemistry",
                "Mathematics",
                "Statistics",
                "Biotechnology",
                "Environmental Science"
            )
        }
        COMPETITIVE_EXAMS -> when {
            academicLevel.contains("NEET", ignoreCase = true) -> listOf(
                "Biology",
                "Organic Chemistry",
                "Inorganic Chemistry",
                "Mechanics & Optics",
                "Human Physiology"
            )
            academicLevel.contains("UPSC", ignoreCase = true) || academicLevel.contains("SSC", ignoreCase = true) -> listOf(
                "Indian Polity",
                "Modern History",
                "Geography",
                "Indian Economy",
                "Quantitative Aptitude",
                "General Science"
            )
            academicLevel.contains("GATE", ignoreCase = true) -> listOf(
                "Engineering Mathematics",
                "Data Structures & Algorithms",
                "Operating Systems",
                "Computer Networks",
                "DBMS"
            )
            else -> listOf(
                "Physics",
                "Mathematics",
                "Chemistry",
                "Logical Reasoning",
                "Reading Comprehension"
            )
        }
    }
}

data class StudentProfile(
    val id: Long = 0L,
    val displayName: String,
    val educationTrack: OnboardingTrack,
    val educationCategory: EducationCategory,
    val academicLevel: String,
    val selectedSubjects: List<String>,
    val preferredLanguage: SupportedLanguage,
    val learningStyles: Set<LearningStyle>,
    val dailyGoalMinutes: Int,
    val learningGoalFocus: String,
    val xp: Int = 0,
    val streakDays: Int = 1,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class LearningPreferences(
    val onboardingCompleted: Boolean = false,
    val activeStudentId: Long? = null,
    val preferredLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
    val darkTheme: Boolean = false,
    val preferredDifficulty: DifficultyLevel = DifficultyLevel.BEGINNER,
    val preferredLearningStyles: Set<LearningStyle> = emptySet(),
    val dailyGoalMinutes: Int = 20
)

data class LearningProgressSummary(
    val id: String,
    val studentId: Long,
    val subject: String,
    val topicTitle: String,
    val completedLessons: Int,
    val totalLessons: Int,
    val masteryPercent: Int,
    val lastStudiedEpochMs: Long
) {
    val completionFraction: Float
        get() = if (totalLessons <= 0) 0f else (completedLessons.toFloat() / totalLessons.toFloat()).coerceIn(0f, 1f)
}

data class HomeDashboardData(
    val student: StudentProfile,
    val preferences: LearningPreferences,
    val overallProgressPercent: Int,
    val continueLearning: LearningProgressSummary?,
    val progressItems: List<LearningProgressSummary>
)

data class OnboardingSubmission(
    val displayName: String,
    val educationTrack: OnboardingTrack,
    val educationCategory: EducationCategory,
    val academicLevel: String,
    val selectedSubjects: List<String>,
    val preferredLanguage: SupportedLanguage,
    val learningStyles: Set<LearningStyle>,
    val dailyGoalMinutes: Int,
    val learningGoalFocus: String
)
