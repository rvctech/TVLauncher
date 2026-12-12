package com.leantv.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.leantvDataStore: DataStore<Preferences> by preferencesDataStore(name = "leantv_prefs")

enum class TimeFormat(val stored: String) {
    HOUR_12("12h"),
    HOUR_24("24h");

    companion object {
        fun fromStored(value: String?): TimeFormat =
            entries.firstOrNull { it.stored == value } ?: HOUR_12
    }
}

enum class TemperatureUnit(val stored: String) {
    CELSIUS("celsius"),
    FAHRENHEIT("fahrenheit");

    companion object {
        fun fromStored(value: String?): TemperatureUnit =
            entries.firstOrNull { it.stored == value } ?: CELSIUS
    }
}

/** Immutable snapshot of all LeanTV preferences. Emitted whenever any value changes. */
data class LeanPreferences(
    val hiddenPackages: Set<String> = emptySet(),
    val favoritePackages: Set<String> = emptySet(),
    val timeFormat: TimeFormat = TimeFormat.HOUR_12,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
)

/** Small, local-only preferences store. No analytics. */
class PreferencesRepository(context: Context) {

    // Always use the application context so the DataStore singleton (and anything
    // holding this repository) can never leak an Activity.
    private val appContext: Context = context.applicationContext

    private val hiddenKey = stringSetPreferencesKey("hidden_packages")
    private val favoritesKey = stringSetPreferencesKey("favorite_packages")
    private val timeFormatKey = stringPreferencesKey("time_format")
    private val temperatureUnitKey = stringPreferencesKey("temperature_unit")
    private val themeKey = stringPreferencesKey("theme_id")
    private val wallpaperKey = stringPreferencesKey("wallpaper_id")
    private val prayerTimesKey = booleanPreferencesKey("show_prayer_times")

    /** Single source of truth: collectors always see current values after a write. */
    val preferencesFlow: Flow<LeanPreferences> = appContext.leantvDataStore.data.map { prefs ->
        LeanPreferences(
            hiddenPackages = prefs[hiddenKey] ?: emptySet(),
            favoritePackages = prefs[favoritesKey] ?: emptySet(),
            timeFormat = TimeFormat.fromStored(prefs[timeFormatKey]),
            temperatureUnit = TemperatureUnit.fromStored(prefs[temperatureUnitKey]),
        )
    }

    suspend fun current(): LeanPreferences = preferencesFlow.first()

    suspend fun hiddenPackages(): Set<String> = current().hiddenPackages

    suspend fun favoritePackages(): Set<String> = current().favoritePackages

    suspend fun themeId(): String =
        appContext.leantvDataStore.data.first()[themeKey] ?: "auto"

    suspend fun wallpaperId(): String =
        appContext.leantvDataStore.data.first()[wallpaperKey] ?: "mountains"

    suspend fun showPrayerTimes(): Boolean =
        appContext.leantvDataStore.data.first()[prayerTimesKey] ?: true

    suspend fun toggleHidden(packageName: String) {
        appContext.leantvDataStore.edit { prefs ->
            val current = prefs[hiddenKey] ?: emptySet()
            prefs[hiddenKey] = if (packageName in current) current - packageName else current + packageName
        }
    }

    suspend fun toggleFavorite(packageName: String) {
        appContext.leantvDataStore.edit { prefs ->
            val current = prefs[favoritesKey] ?: emptySet()
            prefs[favoritesKey] = if (packageName in current) current - packageName else current + packageName
        }
    }

    suspend fun setTimeFormat(value: TimeFormat) {
        appContext.leantvDataStore.edit { it[timeFormatKey] = value.stored }
    }

    suspend fun setTemperatureUnit(value: TemperatureUnit) {
        appContext.leantvDataStore.edit { it[temperatureUnitKey] = value.stored }
    }

    suspend fun setThemeId(value: String) {
        appContext.leantvDataStore.edit { it[themeKey] = value }
    }

    suspend fun setWallpaperId(value: String) {
        appContext.leantvDataStore.edit { it[wallpaperKey] = value }
    }

    suspend fun setShowPrayerTimes(value: Boolean) {
        appContext.leantvDataStore.edit { it[prayerTimesKey] = value }
    }
}
