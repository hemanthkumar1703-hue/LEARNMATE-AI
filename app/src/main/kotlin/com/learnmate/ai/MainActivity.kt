package com.learnmate.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.learnmate.ai.core.designsystem.theme.LearnMateTheme
import com.learnmate.ai.core.model.DeviceMemoryTier
import com.learnmate.ai.navigation.LearnMateAppShell

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as LearnMateApplication).appContainer
        val memoryTier = detectDeviceMemoryTier(this)
        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}"

        setContent {
            val preferences by appContainer.studentRepository.preferences
                .collectAsStateWithLifecycle(initialValue = null)

            val languageTag = preferences?.preferredLanguage?.bcp47Tag
            LaunchedEffect(languageTag) {
                if (languageTag != null) {
                    val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                    if (!currentTags.equals(languageTag, ignoreCase = true)) {
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(languageTag)
                        )
                    }
                }
            }

            LearnMateTheme(darkTheme = preferences?.darkTheme ?: false) {
                LearnMateAppShell(
                    appContainer = appContainer,
                    preferences = preferences,
                    deviceLabel = deviceLabel,
                    memoryTier = memoryTier
                )
            }
        }
    }

    private fun detectDeviceMemoryTier(context: Context): DeviceMemoryTier {
        val activityManager = context.getSystemService(ActivityManager::class.java)
            ?: return DeviceMemoryTier.STANDARD_8GB
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        return DeviceMemoryTier.fromTotalRamBytes(info.totalMem)
    }
}
