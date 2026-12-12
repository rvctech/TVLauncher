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
            val snapshot = preferences.current()
            _ui.value = SettingsUiState(
                hidden = snapshot.hiddenPackages,
                timeFormat = snapshot.timeFormat.stored,
                temperatureUnit = snapshot.temperatureUnit.stored,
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
            preferences.setTimeFormat(TimeFormat.fromStored(value))
            refresh()
        }
    }

    fun setTemperatureUnit(value: String) {
        viewModelScope.launch {
            preferences.setTemperatureUnit(TemperatureUnit.fromStored(value))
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
