package com.leantv.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.leantvDataStore: DataStore<Preferences> by preferencesDataStore(name = "leantv_prefs")

/** Small, local-only preferences store. No analytics. */
class PreferencesRepository(private val context: Context) {

    private val hiddenKey = stringSetPreferencesKey("hidden_packages")
    private val favoritesKey = stringSetPreferencesKey("favorite_packages")
    private val timeFormatKey = stringPreferencesKey("time_format")
    private val temperatureUnitKey = stringPreferencesKey("temperature_unit")
    private val weatherLatKey = stringPreferencesKey("weather_lat")
    private val weatherLonKey = stringPreferencesKey("weather_lon")

    suspend fun hiddenPackages(): Set<String> =
        context.leantvDataStore.data.first()[hiddenKey] ?: emptySet()

    suspend fun favoritePackages(): Set<String> =
        context.leantvDataStore.data.first()[favoritesKey] ?: emptySet()

    suspend fun timeFormat(): String =
        context.leantvDataStore.data.first()[timeFormatKey] ?: "12h"

    suspend fun temperatureUnit(): String =
        context.leantvDataStore.data.first()[temperatureUnitKey] ?: "celsius"

    suspend fun weatherLocation(): Pair<String, String>? {
        val prefs = context.leantvDataStore.data.first()
        val lat = prefs[weatherLatKey]
        val lon = prefs[weatherLonKey]
        return if (lat.isNullOrBlank() || lon.isNullOrBlank()) null else lat to lon
    }

    suspend fun toggleHidden(packageName: String) {
        context.leantvDataStore.edit { prefs ->
            val current = prefs[hiddenKey] ?: emptySet()
            prefs[hiddenKey] = if (packageName in current) current - packageName else current + packageName
        }
    }

    suspend fun toggleFavorite(packageName: String) {
        context.leantvDataStore.edit { prefs ->
            val current = prefs[favoritesKey] ?: emptySet()
            prefs[favoritesKey] = if (packageName in current) current - packageName else current + packageName
        }
    }

    suspend fun setTimeFormat(value: String) {
        context.leantvDataStore.edit { it[timeFormatKey] = value }
    }

    suspend fun setTemperatureUnit(value: String) {
        context.leantvDataStore.edit { it[temperatureUnitKey] = value }
    }

    suspend fun setWeatherLocation(lat: String, lon: String) {
        context.leantvDataStore.edit { prefs ->
            prefs[weatherLatKey] = lat.trim()
            prefs[weatherLonKey] = lon.trim()
        }
    }

    suspend fun clearWeatherLocation() {
        context.leantvDataStore.edit { prefs ->
            prefs.remove(weatherLatKey)
            prefs.remove(weatherLonKey)
        }
    }
}
