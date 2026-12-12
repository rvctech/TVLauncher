package com.leantv.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val hidden: Set<String> = emptySet(),
    val timeFormat: String = "12h",
    val temperatureUnit: String = "celsius",
    val themeId: String = "auto",
    val wallpaperId: String = "mountains",
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = PreferencesRepository(application)

    private val _ui = MutableStateFlow(SettingsUiState())
    val ui: StateFlow<SettingsUiState> = _ui.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _ui.value = SettingsUiState(
                hidden = preferences.hiddenPackages(),
                timeFormat = preferences.timeFormat(),
                temperatureUnit = preferences.temperatureUnit(),
                themeId = preferences.themeId(),
                wallpaperId = preferences.wallpaperId(),
            )
        }
    }

    fun toggleHidden(packageName: String) {
        viewModelScope.launch {
            preferences.toggleHidden(packageName)
            refresh()
        }
    }

    fun setTimeFormat(value: String) {
        viewModelScope.launch {
            preferences.setTimeFormat(value)
            refresh()
        }
    }

    fun setTemperatureUnit(value: String) {
        viewModelScope.launch {
            preferences.setTemperatureUnit(value)
            refresh()
        }
    }

    fun setThemeId(value: String) {
        viewModelScope.launch {
            preferences.setThemeId(value)
            refresh()
        }
    }

    fun setWallpaperId(value: String) {
        viewModelScope.launch {
            preferences.setWallpaperId(value)
            refresh()
        }
    }

    init {
        refresh()
    }
}
