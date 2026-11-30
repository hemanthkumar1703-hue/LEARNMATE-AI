package com.learnmate.ai.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.learnmate.ai.core.model.DifficultyLevel
import com.learnmate.ai.core.model.LearningPreferences
import com.learnmate.ai.core.model.LearningStyle
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

interface LearnMatePreferencesDataSource {
    val preferences: Flow<LearningPreferences>

    suspend fun setOnboardingCompleted(completed: Boolean, activeStudentId: Long?)
    suspend fun setPreferredLanguage(language: SupportedLanguage)
    suspend fun setDarkTheme(enabled: Boolean)
    suspend fun setStudentLearningPreferences(
        styles: Set<LearningStyle>,
        dailyGoalMinutes: Int,
        difficulty: DifficultyLevel
    )

    suspend fun clearAll()
}

class DataStorePreferencesSource(
    private val dataStore: DataStore<Preferences>
) : LearnMatePreferencesDataSource {

    override val preferences: Flow<LearningPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val styleNames = prefs[Keys.PREFERRED_LEARNING_STYLES].orEmpty()
            val styles = styleNames.mapNotNull { name ->
                runCatching { LearningStyle.valueOf(name) }.getOrNull()
            }.toSet()

            val difficultyName = prefs[Keys.PREFERRED_DIFFICULTY]
            val difficulty = difficultyName?.let {
                runCatching { DifficultyLevel.valueOf(it) }.getOrNull()
            } ?: DifficultyLevel.BEGINNER

            LearningPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                activeStudentId = prefs[Keys.ACTIVE_STUDENT_ID],
                preferredLanguage = SupportedLanguage.fromTag(prefs[Keys.PREFERRED_LANGUAGE_TAG]),
                darkTheme = prefs[Keys.DARK_THEME] ?: false,
                preferredDifficulty = difficulty,
                preferredLearningStyles = styles,
                dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: DEFAULT_DAILY_GOAL_MINUTES
            )
        }

    override suspend fun setOnboardingCompleted(completed: Boolean, activeStudentId: Long?) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
            if (activeStudentId != null) {
                prefs[Keys.ACTIVE_STUDENT_ID] = activeStudentId
            } else {
                prefs.remove(Keys.ACTIVE_STUDENT_ID)
            }
        }
    }

    override suspend fun setPreferredLanguage(language: SupportedLanguage) {
        dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE_TAG] = language.bcp47Tag
        }
    }

    override suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    override suspend fun setStudentLearningPreferences(
        styles: Set<LearningStyle>,
        dailyGoalMinutes: Int,
        difficulty: DifficultyLevel
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LEARNING_STYLES] = styles.map { it.name }.toSet()
            prefs[Keys.DAILY_GOAL_MINUTES] = dailyGoalMinutes.coerceIn(5, 180)
            prefs[Keys.PREFERRED_DIFFICULTY] = difficulty.name
        }
    }

    override suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_STUDENT_ID = longPreferencesKey("active_student_id")
        val PREFERRED_LANGUAGE_TAG = stringPreferencesKey("preferred_language_tag")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val PREFERRED_DIFFICULTY = stringPreferencesKey("preferred_difficulty")
        val PREFERRED_LEARNING_STYLES = stringSetPreferencesKey("preferred_learning_styles")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
    }

    companion object {
        private const val DEFAULT_DAILY_GOAL_MINUTES = 20
        private const val DATASTORE_FILE_NAME = "learnmate_preferences.preferences_pb"

        fun create(context: Context): LearnMatePreferencesDataSource {
            val dataStore = PreferenceDataStoreFactory.create(
                produceFile = { context.applicationContext.preferencesDataStoreFile(DATASTORE_FILE_NAME) }
            )
            return DataStorePreferencesSource(dataStore)
        }
    }
}
