package com.leantv.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leantv.apps.AppRepository
import com.leantv.apps.InstalledApp
import com.leantv.settings.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val preferences = PreferencesRepository(application)
    private val refreshMutex = kotlinx.coroutines.sync.Mutex()

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private fun sorted(apps: List<InstalledApp>, favorites: Set<String>): List<InstalledApp> =
        apps.sortedWith(
            compareByDescending<InstalledApp> { it.packageName in favorites }
                .thenBy { it.label.lowercase(Locale.getDefault()) },
        )

    fun refresh() {
        viewModelScope.launch(Dispatchers.Default) {
            // Single-flight: rapid toggles / resume must not stack
            // multiple PackageManager queries and freeze low-end TVs.
            if (!refreshMutex.tryLock()) return@launch
            try {
                val hidden = preferences.hiddenPackages()
                val favorites = preferences.favoritePackages()
                val visible = appRepository.getLaunchableApps()
                    .filterNot { it.packageName in hidden }

                _apps.value = sorted(visible, favorites)
                _favorites.value = favorites
            } catch (_: Exception) {
            } finally {
                refreshMutex.unlock()
            }
        }
    }

    fun launch(app: InstalledApp): Boolean = appRepository.launch(app)

    private var lastToggleAt = 0L
    private var lastTogglePkg: String? = null

    fun toggleFavorite(packageName: String) {
        // Debounce remote repeats: holding OK can fire multiple long-press
        // / click pairs. Ignore same-package toggles within 900ms —
        // otherwise rapid re-sorts + DataStore edits look like a freeze.
        val now = android.os.SystemClock.uptimeMillis()
        if (packageName == lastTogglePkg && now - lastToggleAt < 900L) return
        lastTogglePkg = packageName
        lastToggleAt = now
        // Fast path: re-sort in memory only. No PackageManager query,
        // no DataStore read — the old code called refresh() which re-ran
        // queryIntentActivities for every pin and ANR'd low-end TVs.
        val next = if (packageName in _favorites.value) _favorites.value - packageName
        else _favorites.value + packageName
        _favorites.value = next
        _apps.value = sorted(_apps.value, next)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                preferences.toggleFavorite(packageName)
            } catch (_: Exception) {
            }
            // Reconcile with disk once, without blocking UI.
            // No full PM re-query here.
            try {
                val disk = preferences.favoritePackages()
                if (disk != _favorites.value) {
                    _favorites.value = disk
                    _apps.value = sorted(_apps.value, disk)
                }
            } catch (_: Exception) {
            }
        }
    }

    init {
        refresh()
    }
}
