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

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    fun refresh() {
        viewModelScope.launch(Dispatchers.Default) {
            val hidden = preferences.hiddenPackages()
            val favorites = preferences.favoritePackages()
            val visible = appRepository.getLaunchableApps()
                .filterNot { it.packageName in hidden }

            _apps.value = visible.sortedWith(
                compareByDescending<InstalledApp> { it.packageName in favorites }
                    .thenBy { it.label.lowercase(Locale.getDefault()) },
            )
            _favorites.value = favorites
        }
    }

    fun launch(app: InstalledApp): Boolean = appRepository.launch(app)

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch {
            preferences.toggleFavorite(packageName)
            refresh()
        }
    }

    init {
        refresh()
    }
}
