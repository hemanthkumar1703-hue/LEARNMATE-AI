package com.learnmate.ai.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.learnmate.ai.core.database.entity.LearningPreferencesEntity
import com.learnmate.ai.core.database.entity.LearningProgressEntity
import com.learnmate.ai.core.database.entity.StudentProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LearnMateDatabaseTest {

    private lateinit var database: LearnMateDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            LearnMateDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `student profile and preferences persist and cascade delete cleanly`() = runTest {
        val profileId = database.studentProfileDao().upsert(
            StudentProfileEntity(
                displayName = "Aarav",
                educationTrack = "SCHOOL",
                educationCategory = "SCHOOL",
                academicLevel = "Class 10 · CBSE",
                selectedSubjects = listOf("Mathematics", "Physics"),
                preferredLanguageTag = "hi",
                learningStyles = listOf("VISUAL", "STEP_BY_STEP"),
                dailyGoalMinutes = 30,
                learningGoalFocus = "Master fundamentals",
                xp = 50,
                streakDays = 2,
                createdAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L
            )
        )

        database.learningPreferencesDao().upsert(
            LearningPreferencesEntity(
                studentId = profileId,
                preferredLanguageTag = "hi",
                learningStyles = listOf("VISUAL", "STEP_BY_STEP"),
                dailyGoalMinutes = 30,
                preferredDifficulty = "BEGINNER",
                updatedAtEpochMs = 1000L
            )
        )

        database.learningProgressDao().upsert(
            LearningProgressEntity(
                id = "math_1",
                studentId = profileId,
                subject = "Mathematics",
                topicTitle = "Quadratic Equations",
                completedLessons = 2,
                totalLessons = 5,
                masteryPercent = 40,
                lastStudiedEpochMs = 2000L
            )
        )

        val storedProfile = database.studentProfileDao().getById(profileId)
        assertEquals("Aarav", storedProfile?.displayName)
        assertEquals(listOf("Mathematics", "Physics"), storedProfile?.selectedSubjects)

        database.studentProfileDao().updateProgressStats(
            studentId = profileId,
            xpDelta = 25,
            streakDays = 3,
            updatedAtEpochMs = 3000L
        )
        assertEquals(75, database.studentProfileDao().getById(profileId)?.xp)

        val progress = database.learningProgressDao().observeForStudent(profileId).first()
        assertEquals(1, progress.size)
        assertEquals("Quadratic Equations", progress.first().topicTitle)

        database.studentProfileDao().deleteById(profileId)
        assertNull(database.learningPreferencesDao().getForStudent(profileId))
        assertEquals(0, database.learningProgressDao().observeForStudent(profileId).first().size)
    }
}
