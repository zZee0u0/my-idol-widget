package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IdolWidgetApplication
import com.example.data.local.AppSettingsState
import com.example.data.local.StorageStats
import com.example.data.model.AppThemeMode
import com.example.data.model.SavedProject
import com.example.data.model.WeekStartDay
import com.example.data.model.WidgetInstanceBinding
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as IdolWidgetApplication
    val repository = app.repository
    val settingsStore = app.settingsDataStore

    val allProjects: StateFlow<List<SavedProject>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentProjects: StateFlow<List<SavedProject>> = repository.recentProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val widgetBindings: StateFlow<List<WidgetInstanceBinding>> = repository.widgetBindings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settingsState: StateFlow<AppSettingsState> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsState())

    private val _storageStats = MutableStateFlow(StorageStats(0L, 0L, 0L))
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repository.mediaStorage.getStorageStats()
        }
    }

    fun duplicateProject(project: SavedProject) {
        viewModelScope.launch {
            repository.duplicateProject(project)
            refreshStorageStats()
        }
    }

    fun renameProject(id: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameProject(id, newTitle)
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
            refreshStorageStats()
        }
    }

    fun clearCache(onCleared: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val freed = repository.mediaStorage.clearCache()
            refreshStorageStats()
            onCleared(freed)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDynamicColor(enabled) }
    }

    fun setDefault24Hour(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDefault24HourClock(enabled) }
    }

    fun setDefaultWeekStart(day: WeekStartDay) {
        viewModelScope.launch { settingsStore.setDefaultWeekStart(day) }
    }

    fun setShowAlignmentGuides(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setShowAlignmentGuides(enabled) }
    }
}
