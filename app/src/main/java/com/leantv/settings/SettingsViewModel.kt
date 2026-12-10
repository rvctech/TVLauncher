package com.leantv.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leantv.apps.PackageInventoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val hidden: Set<String> = emptySet(),
    val timeFormat: TimeFormat = TimeFormat.HOUR_12,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = PreferencesRepository(application)
    private val inventory = PackageInventoryRepository(application)

    private val _ui = MutableStateFlow(SettingsUiState())
    val ui: StateFlow<SettingsUiState> = _ui.asStateFlow()

    private val _appLabels = MutableStateFlow<Map<String, String>>(emptyMap())
    val appLabels: StateFlow<Map<String, String>> = _appLabels.asStateFlow()
    private var labelsJob: Job? = null

    init {
        // DataStore flow is the source of truth: writes from any screen
        // (including package details) propagate here automatically.
        viewModelScope.launch {
            preferences.preferencesFlow.collect { prefs ->
                _ui.value = SettingsUiState(
                    hidden = prefs.hiddenPackages,
                    timeFormat = prefs.timeFormat,
                    temperatureUnit = prefs.temperatureUnit,
                )
            }
        }
    }

    /** Kept for navigation callers; the flow above stays authoritative. */
    fun refresh() = Unit

    /** Loads package labels lazily, off the main thread, once. */
    fun ensureLabelsLoaded() {
        if (_appLabels.value.isNotEmpty() || labelsJob?.isActive == true) return
        labelsJob = viewModelScope.launch {
            val labels = withContext(Dispatchers.Default) {
                inventory.getInstalledPackages().associate { it.packageName to it.label }
            }
            _appLabels.value = labels
        }
    }

    fun toggleHidden(packageName: String): Job = viewModelScope.launch {
        preferences.toggleHidden(packageName)
    }

    fun setTimeFormat(value: TimeFormat): Job = viewModelScope.launch {
        preferences.setTimeFormat(value)
    }

    fun setTemperatureUnit(value: TemperatureUnit): Job = viewModelScope.launch {
        preferences.setTemperatureUnit(value)
    }
}
