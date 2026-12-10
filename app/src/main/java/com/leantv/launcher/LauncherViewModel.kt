package com.leantv.launcher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leantv.apps.AppRepository
import com.leantv.apps.InstalledApp
import com.leantv.settings.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val preferences = PreferencesRepository(application)

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    // All launchable apps before hidden/favourite shaping; kept so preference
    // changes can re-shape the list without re-querying PackageManager.
    private var allApps: List<InstalledApp> = emptyList()
    private var refreshJob: Job? = null

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            // App installed/removed/changed while LeanTV is on screen.
            refresh()
        }
    }

    init {
        registerPackageReceiver(application.applicationContext)
        viewModelScope.launch {
            preferences.preferencesFlow.collect { prefs ->
                _favorites.value = prefs.favoritePackages
                publish(prefs.hiddenPackages, prefs.favoritePackages)
            }
        }
        refresh()
    }

    override fun onCleared() {
        try {
            getApplication<Application>().unregisterReceiver(packageReceiver)
        } catch (e: Exception) {
            // Already unregistered — nothing to clean up.
        }
    }

    fun refresh() {
        // Cancel any in-flight query so a slow stale result can never
        // overwrite a newer one.
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val prefs = preferences.current()
            val loaded = withContext(Dispatchers.Default) { appRepository.getLaunchableApps() }
            allApps = loaded
            _favorites.value = prefs.favoritePackages
            publish(prefs.hiddenPackages, prefs.favoritePackages)
        }
    }

    private fun publish(hidden: Set<String>, favorites: Set<String>) {
        val visible = allApps.filterNot { it.packageName in hidden }
        _apps.value = visible.sortedWith(
            compareByDescending<InstalledApp> { it.packageName in favorites }
                .thenBy { it.label.lowercase(Locale.getDefault()) },
        )
    }

    fun launch(app: InstalledApp): Boolean = appRepository.launch(app)

    fun toggleFavorite(packageName: String): Job = viewModelScope.launch {
        preferences.toggleFavorite(packageName)
        // preferencesFlow collector above re-publishes favourites immediately.
    }

    private fun registerPackageReceiver(context: Context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Package broadcasts are protected system broadcasts; Android 13+
                // requires an explicit RECEIVER_EXPORTED/NOT_EXPORTED flag here.
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(packageReceiver, filter)
            }
        } catch (e: Exception) {
            // Receiver registration is best-effort; tab switches still refresh.
            android.util.Log.w("LeanTV", "Could not register package receiver", e)
        }
    }
}
