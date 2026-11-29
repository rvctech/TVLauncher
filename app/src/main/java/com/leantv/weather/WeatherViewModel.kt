package com.leantv.weather

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeatherUiState(
    val temperatureC: Float? = null,
    val description: String? = null,
    val message: String? = null,
    val isLoading: Boolean = false,
    val lastFetchedAt: Long = 0L,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository(application)

    private val _ui = MutableStateFlow(WeatherUiState())
    val ui: StateFlow<WeatherUiState> = _ui.asStateFlow()

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (!force && now - _ui.value.lastFetchedAt < CACHE_MS && _ui.value.temperatureC != null) return@launch

            _ui.value = _ui.value.copy(isLoading = true)
            val location = repository.resolveLocation()
            if (location == null) {
                _ui.value = WeatherUiState(message = "Weather needs internet")
                return@launch
            }

            val weather = repository.current(location.first, location.second)
            _ui.value = if (weather != null) {
                WeatherUiState(
                    temperatureC = weather.temperatureC,
                    description = weather.description,
                    lastFetchedAt = System.currentTimeMillis(),
                )
            } else {
                WeatherUiState(message = "Weather unavailable")
            }
        }
    }

    private companion object {
        const val CACHE_MS = 15 * 60 * 1000L
    }
}
