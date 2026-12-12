package com.leantv.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leantv.BuildConfig
import com.leantv.update.AvailableUpdate
import com.leantv.update.InstallLaunch
import com.leantv.update.UpdateRepository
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
    val showPrayerTimes: Boolean = true,
    val prayerMethod: PrayerMethod = PrayerMethod.MWL,
    val asrCalculation: AsrCalculation = AsrCalculation.SHAFI,
    val hijriAdjustment: Int = 0,
    val fontId: String = "system",
    val isCheckingForUpdate: Boolean = false,
    val updateAvailable: AvailableUpdate? = null,
    val updateStatus: String? = null,
    /** Null when idle; 0..100 while downloading (-1 = size unknown). */
    val updateDownloadPercent: Int? = null,
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = PreferencesRepository(application)

    private val _ui = MutableStateFlow(SettingsUiState())
    val ui: StateFlow<SettingsUiState> = _ui.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val snapshot = preferences.current()
            _ui.value = _ui.value.copy(
                hidden = snapshot.hiddenPackages,
                timeFormat = snapshot.timeFormat.stored,
                temperatureUnit = snapshot.temperatureUnit.stored,
                themeId = preferences.themeId(),
                wallpaperId = preferences.wallpaperId(),
                showPrayerTimes = preferences.showPrayerTimes(),
                prayerMethod = preferences.prayerMethod(),
                asrCalculation = preferences.asrCalculation(),
                hijriAdjustment = preferences.hijriAdjustmentDays(),
                fontId = preferences.fontId(),
            )
        }
    }

    /** Checks GitHub Releases for a newer LeanTV version. */
    fun checkForUpdates() {
        if (_ui.value.isCheckingForUpdate || _ui.value.updateDownloadPercent != null) return
        viewModelScope.launch {
            _ui.value = _ui.value.copy(
                isCheckingForUpdate = true,
                updateStatus = "Checking for updates…",
            )
            UpdateRepository.fetchLatest().fold(
                onSuccess = { latest ->
                    _ui.value = when {
                        latest == null -> _ui.value.copy(
                            isCheckingForUpdate = false,
                            updateAvailable = null,
                            updateStatus = "No release published yet.",
                        )
                        UpdateRepository.isNewerVersion(
                            latest.versionName, BuildConfig.VERSION_NAME,
                        ) -> _ui.value.copy(
                            isCheckingForUpdate = false,
                            updateAvailable = latest,
                            updateStatus = "Version ${latest.versionName} is available.",
                        )
                        else -> _ui.value.copy(
                            isCheckingForUpdate = false,
                            updateAvailable = null,
                            updateStatus = "You're on the latest version (${BuildConfig.VERSION_NAME}).",
                        )
                    }
                },
                onFailure = { error ->
                    _ui.value = _ui.value.copy(
                        isCheckingForUpdate = false,
                        updateStatus = "Couldn't check for updates (${error.message ?: "network error"}). Try again later.",
                    )
                },
            )
        }
    }

    /** Downloads the available update APK, then opens the system installer. */
    fun downloadAndInstallUpdate() {
        val update = _ui.value.updateAvailable ?: return
        if (_ui.value.updateDownloadPercent != null) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _ui.value = _ui.value.copy(
                updateDownloadPercent = 0,
                updateStatus = "Downloading…",
            )
            try {
                val file = UpdateRepository.downloadApk(context, update) { percent ->
                    _ui.value = _ui.value.copy(updateDownloadPercent = percent)
                }
                _ui.value = _ui.value.copy(updateDownloadPercent = null)
                when (UpdateRepository.installApk(context, file)) {
                    InstallLaunch.INSTALLER -> _ui.value = _ui.value.copy(
                        updateAvailable = null,
                        updateStatus = "Opening installer…",
                    )
                    InstallLaunch.PERMISSION_SETTINGS -> _ui.value = _ui.value.copy(
                        updateStatus = "Allow “Install via unknown apps” for LeanTV, " +
                            "then tap Download again.",
                    )
                }
            } catch (e: Exception) {
                android.util.Log.w("UpdateCheck", "Update download failed", e)
                _ui.value = _ui.value.copy(
                    updateDownloadPercent = null,
                    updateStatus = "Download failed. Check the internet and try again.",
                )
            }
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

    fun setShowPrayerTimes(value: Boolean) {
        viewModelScope.launch {
            preferences.setShowPrayerTimes(value)
            refresh()
        }
    }

    fun setPrayerMethod(value: PrayerMethod) {
        viewModelScope.launch {
            preferences.setPrayerMethod(value)
            refresh()
        }
    }

    fun setAsrCalculation(value: AsrCalculation) {
        viewModelScope.launch {
            preferences.setAsrCalculation(value)
            refresh()
        }
    }

    fun setHijriAdjustmentDays(value: Int) {
        viewModelScope.launch {
            preferences.setHijriAdjustmentDays(value)
            refresh()
        }
    }

    fun setFontId(value: String) {
        viewModelScope.launch {
            preferences.setFontId(value)
            refresh()
        }
    }

    init {
        refresh()
    }
}
