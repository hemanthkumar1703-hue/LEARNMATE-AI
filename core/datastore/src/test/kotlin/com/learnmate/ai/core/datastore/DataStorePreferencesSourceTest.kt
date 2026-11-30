package com.learnmate.ai.core.datastore

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import com.learnmate.ai.core.model.DifficultyLevel
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStorePreferencesSourceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun TestScope.createSource(): DataStorePreferencesSource {
        val prefsDir = tempFolder.newFolder()
        val dataStore = PreferenceDataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = PreferencesSerializer,
                producePath = { File(prefsDir, "test_prefs.preferences_pb").toOkioPath() }
            ),
            scope = backgroundScope
        )
        return DataStorePreferencesSource(dataStore)
    }

    @Test
    fun `default preferences match expected offline defaults`() = runTest {
        val source = createSource()
        val prefs = source.preferences.first()

        assertFalse(prefs.onboardingCompleted)
        assertNull(prefs.activeStudentId)
        assertEquals(SupportedLanguage.ENGLISH, prefs.preferredLanguage)
        assertFalse(prefs.darkTheme)
        assertEquals(DifficultyLevel.BEGINNER, prefs.preferredDifficulty)
        assertTrue(prefs.preferredLearningStyles.isEmpty())
        assertEquals(20, prefs.dailyGoalMinutes)
    }

    @Test
    fun `updates persist onboarding, language, theme, and learning preferences`() = runTest {
        val source = createSource()

        source.setOnboardingCompleted(completed = true, activeStudentId = 42L)
        source.setPreferredLanguage(SupportedLanguage.TAMIL)
        source.setDarkTheme(true)
        source.setStudentLearningPreferences(
            styles = setOf(LearningStyle.VISUAL, LearningStyle.GAMIFIED),
            dailyGoalMinutes = 30,
            difficulty = DifficultyLevel.INTERMEDIATE
        )

        val prefs = source.preferences.first()
        assertTrue(prefs.onboardingCompleted)
        assertEquals(42L, prefs.activeStudentId)
        assertEquals(SupportedLanguage.TAMIL, prefs.preferredLanguage)
        assertTrue(prefs.darkTheme)
        assertEquals(DifficultyLevel.INTERMEDIATE, prefs.preferredDifficulty)
        assertEquals(setOf(LearningStyle.VISUAL, LearningStyle.GAMIFIED), prefs.preferredLearningStyles)
        assertEquals(30, prefs.dailyGoalMinutes)
    }

    @Test
    fun `clearAll resets preferences back to defaults`() = runTest {
        val source = createSource()
        source.setOnboardingCompleted(true, 9L)
        source.setPreferredLanguage(SupportedLanguage.HINDI)
        source.clearAll()

        val prefs = source.preferences.first()
        assertFalse(prefs.onboardingCompleted)
        assertNull(prefs.activeStudentId)
        assertEquals(SupportedLanguage.ENGLISH, prefs.preferredLanguage)
    }
}
