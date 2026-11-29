package com.leantv.weather

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leantv.settings.PreferencesRepository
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

    private val preferences = PreferencesRepository(application)
    private val repository = WeatherRepository(application)

    private val _ui = MutableStateFlow(WeatherUiState())
    val ui: StateFlow<WeatherUiState> = _ui.asStateFlow()

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (!force && now - _ui.value.lastFetchedAt < CACHE_MS && _ui.value.temperatureC != null) return@launch

            val manual = preferences.weatherLocation()
            val coordinates = manual?.let {
                val lat = it.first.toDoubleOrNull()
                val lon = it.second.toDoubleOrNull()
                if (lat != null && lon != null) lat to lon else null
            } ?: deviceLocation()

            if (coordinates == null) {
                _ui.value = WeatherUiState(message = "Set location in Settings")
                return@launch
            }

            _ui.value = _ui.value.copy(isLoading = true)
            val weather = repository.current(coordinates.first, coordinates.second)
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

    private fun deviceLocation(): Pair<Double, Double>? {
        val app = getApplication<Application>()
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) return null

        val manager = app.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val location = try {
            manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) {
            null
        } ?: try {
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        } catch (e: Exception) {
            null
        }
        return location?.let { it.latitude to it.longitude }
    }

    private companion object {
        const val CACHE_MS = 15 * 60 * 1000L
    }
}
