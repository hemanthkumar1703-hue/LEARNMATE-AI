package com.learnmate.ai.core.data

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.learnmate.ai.core.database.LearnMateDatabase
import com.learnmate.ai.core.datastore.DataStorePreferencesSource
import com.learnmate.ai.core.model.EducationCategory
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.OnboardingSubmission
import com.learnmate.ai.core.model.OnboardingTrack
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OfflineFirstStudentRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var database: LearnMateDatabase
    private var fakeNow = 10_000L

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

    private fun TestScope.createRepository(): OfflineFirstStudentRepository {
        val prefsDir = tempFolder.newFolder()
        val dataStore = PreferenceDataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = PreferencesSerializer,
                producePath = { File(prefsDir, "repo_prefs.preferences_pb").toOkioPath() }
            ),
            scope = backgroundScope
        )
        return OfflineFirstStudentRepository(
            database = database,
            preferencesDataSource = DataStorePreferencesSource(dataStore),
            ioDispatcher = Dispatchers.Unconfined,
            clock = { fakeNow }
        )
    }

    @Test
    fun `completing onboarding persists profile, preferences, and starter progress`() = runTest {
        val repo = createRepository()

        assertNull(repo.observeDashboard().first())

        val studentId = repo.completeOnboarding(
            OnboardingSubmission(
                displayName = "Kavya",
                educationTrack = OnboardingTrack.COLLEGE,
                educationCategory = EducationCategory.ENGINEERING_TECH,
                academicLevel = "2nd Year (Sem 3–4)",
                selectedSubjects = listOf("Data Structures", "Operating Systems"),
                preferredLanguage = SupportedLanguage.TELUGU,
                learningStyles = setOf(LearningStyle.PRACTICAL_EXAMPLES, LearningStyle.VISUAL),
                dailyGoalMinutes = 30,
                learningGoalFocus = "Crack semester & coding interviews"
            )
        )

        val dashboard = repo.observeDashboard().first()
        assertNotNull(dashboard)
        assertEquals(studentId, dashboard!!.student.id)
        assertEquals("Kavya", dashboard.student.displayName)
        assertEquals(SupportedLanguage.TELUGU, dashboard.student.preferredLanguage)
        assertEquals("Crack semester & coding interviews", dashboard.student.learningGoalFocus)
        assertEquals(20, dashboard.student.xp)
        assertTrue(dashboard.preferences.onboardingCompleted)
        assertEquals(2, dashboard.progressItems.size)
        assertEquals("Data Structures", dashboard.continueLearning?.subject)
    }

    @Test
    fun `updating language, dark theme, and study progress reflects in dashboard`() = runTest {
        val repo = createRepository()
        repo.completeOnboarding(
            OnboardingSubmission(
                displayName = "Rohan",
                educationTrack = OnboardingTrack.COMPETITIVE_EXAMS,
                educationCategory = EducationCategory.COMPETITIVE_EXAMS,
                academicLevel = "JEE Main",
                selectedSubjects = listOf("Physics", "Mathematics"),
                preferredLanguage = SupportedLanguage.ENGLISH,
                learningStyles = setOf(LearningStyle.STEP_BY_STEP),
                dailyGoalMinutes = 45,
                learningGoalFocus = "Exam readiness"
            )
        )

        fakeNow = 20_000L
        repo.updatePreferredLanguage(SupportedLanguage.HINDI)
        repo.setDarkTheme(true)
        val firstId = repo.observeDashboard().first()!!.progressItems.first().id
        repo.recordStudyProgress(
            progressId = firstId,
            completedLessonsDelta = 1,
            masteryPercent = 60,
            xpEarned = 35
        )

        val updated = repo.observeDashboard().first()!!
        assertEquals(SupportedLanguage.HINDI, updated.student.preferredLanguage)
        assertEquals(SupportedLanguage.HINDI, updated.preferences.preferredLanguage)
        assertTrue(updated.preferences.darkTheme)
        assertEquals(55, updated.student.xp)
        assertEquals(2, updated.progressItems.first().completedLessons)
        assertEquals(60, updated.progressItems.first().masteryPercent)

        repo.resetOnboarding()
        assertFalse(repo.preferences.first().onboardingCompleted)
        assertNull(repo.observeDashboard().first())
    }
}
