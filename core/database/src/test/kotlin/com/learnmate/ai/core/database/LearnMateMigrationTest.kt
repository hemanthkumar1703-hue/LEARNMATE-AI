package com.learnmate.ai.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LearnMateMigrationTest {

    private val testDbName = "learnmate-migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LearnMateDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 1 to 2 preserves student profile and creates learning_progress`() {
        helper.createDatabase(testDbName, 1).apply {
            execSQL(
                """
                INSERT INTO student_profiles (
                    id, displayName, educationTrack, educationCategory, academicLevel,
                    selectedSubjects, preferredLanguageTag, learningStyles, dailyGoalMinutes,
                    xp, streakDays, createdAtEpochMs, updatedAtEpochMs
                ) VALUES (
                    1, 'Priya', 'COMPETITIVE_EXAMS', 'COMPETITIVE_EXAMS', 'NEET UG',
                    '["Biology","Chemistry"]', 'ta', '["VISUAL"]', 45,
                    120, 4, 1000, 1000
                )
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            testDbName,
            2,
            true,
            LearnMateMigrations.MIGRATION_1_2
        )

        migratedDb.query("SELECT displayName, learningGoalFocus, xp FROM student_profiles WHERE id = 1").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals("Priya", cursor.getString(0))
            assertEquals("Concept clarity", cursor.getString(1))
            assertEquals(120, cursor.getInt(2))
        }

        migratedDb.execSQL(
            """
            INSERT INTO learning_progress (
                id, studentId, subject, topicTitle, completedLessons, totalLessons, masteryPercent, lastStudiedEpochMs
            ) VALUES ('bio_1', 1, 'Biology', 'Cell Organelles', 1, 4, 25, 2000)
            """.trimIndent()
        )
        migratedDb.query("SELECT topicTitle FROM learning_progress WHERE studentId = 1").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals("Cell Organelles", cursor.getString(0))
        }
        migratedDb.close()
    }
}
