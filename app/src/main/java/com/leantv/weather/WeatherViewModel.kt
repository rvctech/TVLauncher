package com.leantv.weather

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeatherUiState(
    val temperatureC: Float? = null,
    val weatherCode: Int? = null,
    val description: String? = null,
    /** Shown only when we have never had a successful reading. */
    val message: String? = null,
    val isLoading: Boolean = false,
    val lastFetchedAt: Long = 0L,
    val lastAttemptAt: Long = 0L,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository()

    private val _ui = MutableStateFlow(WeatherUiState())
    val ui: StateFlow<WeatherUiState> = _ui.asStateFlow()

    private var fetchJob: Job? = null

    fun refresh(force: Boolean = false) {
        if (fetchJob?.isActive == true) return
        val now = System.currentTimeMillis()
        val state = _ui.value
        // Fresh cache: nothing to do.
        if (!force && state.temperatureC != null && now - state.lastFetchedAt < CACHE_MS) return
        // Recent failure without any data: back off instead of hammering the
        // APIs on every Home visit. Manual refresh (force) bypasses this.
        if (!force && state.temperatureC == null && state.lastAttemptAt > 0 &&
            now - state.lastAttemptAt < FAILURE_BACKOFF_MS
        ) return

        fetchJob = viewModelScope.launch {
            _ui.value = _ui.value.copy(isLoading = true, lastAttemptAt = now)
            val location = repository.resolveLocation()
            val weather = location?.let { repository.current(it.first, it.second) }
            _ui.value = if (weather != null) {
                WeatherUiState(
                    temperatureC = weather.temperatureC,
                    weatherCode = weather.weatherCode,
                    description = weather.description,
                    lastFetchedAt = System.currentTimeMillis(),
                    lastAttemptAt = now,
                )
            } else {
                // Keep any stale reading on screen; only surface a message when
                // we have never succeeded.
                val previous = _ui.value
                previous.copy(
                    isLoading = false,
                    message = if (previous.temperatureC == null) "Weather needs internet" else previous.message,
                    lastAttemptAt = now,
                )
            }
        }
    }

    private companion object {
        const val CACHE_MS = 15 * 60 * 1000L
        const val FAILURE_BACKOFF_MS = 5 * 60 * 1000L
    }
}
