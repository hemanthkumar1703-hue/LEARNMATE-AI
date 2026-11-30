package com.learnmate.ai.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.learnmate.ai.core.data.StudentRepository
import com.learnmate.ai.core.model.HomeDashboardData
import com.learnmate.ai.core.model.SupportedLanguage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Ready(val dashboard: HomeDashboardData) : HomeUiState
}

class HomeViewModel(
    private val studentRepository: StudentRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = studentRepository.observeDashboard()
        .map { data ->
            if (data == null) HomeUiState.Empty else HomeUiState.Ready(data)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading
        )

    fun toggleDarkTheme(currentDarkTheme: Boolean) {
        viewModelScope.launch {
            studentRepository.setDarkTheme(!currentDarkTheme)
        }
    }

    fun updateLanguage(language: SupportedLanguage) {
        viewModelScope.launch {
            studentRepository.updatePreferredLanguage(language)
        }
    }

    fun markContinueLessonCompleted(progressId: String, currentMastery: Int) {
        viewModelScope.launch {
            studentRepository.recordStudyProgress(
                progressId = progressId,
                completedLessonsDelta = 1,
                masteryPercent = (currentMastery + 25).coerceAtMost(100),
                xpEarned = 15
            )
        }
    }

    class Factory(
        private val studentRepository: StudentRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(studentRepository) as T
        }
    }
}
