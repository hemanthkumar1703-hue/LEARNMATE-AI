package com.learnmate.ai.core.data

import androidx.room.withTransaction
import com.learnmate.ai.core.database.LearnMateDatabase
import com.learnmate.ai.core.database.entity.LearningPreferencesEntity
import com.learnmate.ai.core.database.entity.LearningProgressEntity
import com.learnmate.ai.core.database.entity.StudentProfileEntity
import com.learnmate.ai.core.datastore.LearnMatePreferencesDataSource
import com.learnmate.ai.core.model.DifficultyLevel
import com.learnmate.ai.core.model.EducationCategory
import com.learnmate.ai.core.model.HomeDashboardData
import com.learnmate.ai.core.model.LearningPreferences
import com.learnmate.ai.core.model.LearningProgressSummary
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.OnboardingSubmission
import com.learnmate.ai.core.model.OnboardingTrack
import com.learnmate.ai.core.model.StudentProfile
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class OfflineFirstStudentRepository(
    private val database: LearnMateDatabase,
    private val preferencesDataSource: LearnMatePreferencesDataSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : StudentRepository {

    private val profileDao = database.studentProfileDao()
    private val preferencesDao = database.learningPreferencesDao()
    private val progressDao = database.learningProgressDao()

    override val preferences: Flow<LearningPreferences> = preferencesDataSource.preferences

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeDashboard(): Flow<HomeDashboardData?> =
        preferencesDataSource.preferences.flatMapLatest { prefs ->
            val studentId = prefs.activeStudentId
            if (!prefs.onboardingCompleted || studentId == null) {
                flowOf(null)
            } else {
                combine(
                    profileDao.observeById(studentId),
                    progressDao.observeForStudent(studentId)
                ) { profileEntity, progressEntities ->
                    val student = profileEntity?.toDomain() ?: return@combine null
                    val progressItems = progressEntities.map { it.toDomain() }
                    val overallProgressPercent = if (progressItems.isEmpty()) {
                        0
                    } else {
                        progressItems.map { it.masteryPercent }.average().roundToInt().coerceIn(0, 100)
                    }
                    val continueItem = progressItems
                        .firstOrNull { it.completedLessons < it.totalLessons }
                        ?: progressItems.firstOrNull()

                    HomeDashboardData(
                        student = student,
                        preferences = prefs,
                        overallProgressPercent = overallProgressPercent,
                        continueLearning = continueItem,
                        progressItems = progressItems
                    )
                }
            }
        }

    override suspend fun completeOnboarding(submission: OnboardingSubmission): Long =
        withContext(ioDispatcher) {
            val now = clock()
            val cleanedName = submission.displayName.trim().ifBlank { "Learner" }
            val chosenSubjects = submission.selectedSubjects
                .ifEmpty {
                    submission.educationTrack.subjectSuggestions(
                        submission.educationCategory,
                        submission.academicLevel
                    ).take(3)
                }
            val chosenStyles = submission.learningStyles.ifEmpty { setOf(LearningStyle.STEP_BY_STEP) }
            val defaultDifficulty = defaultDifficultyFor(submission.educationTrack)

            val insertedStudentId = database.withTransaction {
                val studentId = profileDao.upsert(
                    StudentProfileEntity(
                        displayName = cleanedName,
                        educationTrack = submission.educationTrack.name,
                        educationCategory = submission.educationCategory.name,
                        academicLevel = submission.academicLevel,
                        selectedSubjects = chosenSubjects,
                        preferredLanguageTag = submission.preferredLanguage.bcp47Tag,
                        learningStyles = chosenStyles.map { it.name },
                        dailyGoalMinutes = submission.dailyGoalMinutes.coerceIn(5, 180),
                        learningGoalFocus = submission.learningGoalFocus.ifBlank { "Concept clarity" },
                        xp = 20, // Welcome onboarding XP
                        streakDays = 1,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now
                    )
                )

                preferencesDao.upsert(
                    LearningPreferencesEntity(
                        studentId = studentId,
                        preferredLanguageTag = submission.preferredLanguage.bcp47Tag,
                        learningStyles = chosenStyles.map { it.name },
                        dailyGoalMinutes = submission.dailyGoalMinutes.coerceIn(5, 180),
                        preferredDifficulty = defaultDifficulty.name,
                        updatedAtEpochMs = now
                    )
                )

                val starterProgress = buildStarterProgress(
                    studentId = studentId,
                    subjects = chosenSubjects,
                    academicLevel = submission.academicLevel,
                    now = now
                )
                progressDao.upsertAll(starterProgress)
                studentId
            }

            preferencesDataSource.setPreferredLanguage(submission.preferredLanguage)
            preferencesDataSource.setStudentLearningPreferences(
                styles = chosenStyles,
                dailyGoalMinutes = submission.dailyGoalMinutes,
                difficulty = defaultDifficulty
            )
            preferencesDataSource.setOnboardingCompleted(
                completed = true,
                activeStudentId = insertedStudentId
            )

            insertedStudentId
        }

    override suspend fun updatePreferredLanguage(language: SupportedLanguage) {
        withContext(ioDispatcher) {
            val prefs = preferencesDataSource.preferences.first()
            val studentId = prefs.activeStudentId
            val now = clock()
            if (studentId != null) {
                database.withTransaction {
                    profileDao.updatePreferredLanguage(studentId, language.bcp47Tag, now)
                    val existing = preferencesDao.getForStudent(studentId)
                    if (existing != null) {
                        preferencesDao.upsert(
                            existing.copy(
                                preferredLanguageTag = language.bcp47Tag,
                                updatedAtEpochMs = now
                            )
                        )
                    }
                }
            }
            preferencesDataSource.setPreferredLanguage(language)
        }
    }

    override suspend fun setDarkTheme(enabled: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setDarkTheme(enabled)
        }
    }

    override suspend fun recordStudyProgress(
        progressId: String,
        completedLessonsDelta: Int,
        masteryPercent: Int,
        xpEarned: Int
    ) {
        withContext(ioDispatcher) {
            val studentId = preferencesDataSource.preferences.first().activeStudentId ?: return@withContext
            val now = clock()
            database.withTransaction {
                val item = progressDao.getById(progressId, studentId) ?: return@withTransaction
                val nextCompleted = (item.completedLessons + completedLessonsDelta).coerceIn(0, item.totalLessons)
                progressDao.upsert(
                    item.copy(
                        completedLessons = nextCompleted,
                        masteryPercent = masteryPercent.coerceIn(0, 100),
                        lastStudiedEpochMs = now
                    )
                )
                val profile = profileDao.getById(studentId)
                if (profile != null) {
                    profileDao.updateProgressStats(
                        studentId = studentId,
                        xpDelta = xpEarned.coerceAtLeast(0),
                        streakDays = profile.streakDays.coerceAtLeast(1),
                        updatedAtEpochMs = now
                    )
                }
            }
        }
    }

    override suspend fun resetOnboarding() {
        withContext(ioDispatcher) {
            val studentId = preferencesDataSource.preferences.first().activeStudentId
            if (studentId != null) {
                profileDao.deleteById(studentId)
            }
            preferencesDataSource.setOnboardingCompleted(completed = false, activeStudentId = null)
        }
    }

    private fun defaultDifficultyFor(track: OnboardingTrack): DifficultyLevel = when (track) {
        OnboardingTrack.SCHOOL -> DifficultyLevel.BEGINNER
        OnboardingTrack.COLLEGE -> DifficultyLevel.INTERMEDIATE
        OnboardingTrack.COMPETITIVE_EXAMS -> DifficultyLevel.INTERMEDIATE
    }

    private fun buildStarterProgress(
        studentId: Long,
        subjects: List<String>,
        academicLevel: String,
        now: Long
    ): List<LearningProgressEntity> {
        return subjects.take(5).mapIndexed { index, subject ->
            val slug = subject.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            LearningProgressEntity(
                id = "starter_${slug}_$index",
                studentId = studentId,
                subject = subject,
                topicTitle = "$subject Foundations ($academicLevel)",
                completedLessons = if (index == 0) 1 else 0,
                totalLessons = 4,
                masteryPercent = if (index == 0) 25 else 0,
                lastStudiedEpochMs = now - index * 1000L
            )
        }
    }

    private fun StudentProfileEntity.toDomain(): StudentProfile = StudentProfile(
        id = id,
        displayName = displayName,
        educationTrack = runCatching { OnboardingTrack.valueOf(educationTrack) }.getOrDefault(OnboardingTrack.SCHOOL),
        educationCategory = runCatching { EducationCategory.valueOf(educationCategory) }.getOrDefault(EducationCategory.SCHOOL),
        academicLevel = academicLevel,
        selectedSubjects = selectedSubjects,
        preferredLanguage = SupportedLanguage.fromTag(preferredLanguageTag),
        learningStyles = learningStyles.mapNotNull { name ->
            runCatching { LearningStyle.valueOf(name) }.getOrNull()
        }.toSet(),
        dailyGoalMinutes = dailyGoalMinutes,
        learningGoalFocus = learningGoalFocus,
        xp = xp,
        streakDays = streakDays,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )

    private fun LearningProgressEntity.toDomain(): LearningProgressSummary = LearningProgressSummary(
        id = id,
        studentId = studentId,
        subject = subject,
        topicTitle = topicTitle,
        completedLessons = completedLessons,
        totalLessons = totalLessons,
        masteryPercent = masteryPercent,
        lastStudiedEpochMs = lastStudiedEpochMs
    )
}
