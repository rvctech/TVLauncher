package com.leantv.weather

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WeatherSnapshot(
    val temperatureC: Float,
    val weatherCode: Int,
    val description: String,
)

/**
 * Current conditions from Open-Meteo, with location resolved from the
 * internet (ipwho.is). No API key, no GPS permission, no manual coordinates.
 * Called only when Home opens, then cached for 15 minutes by the ViewModel.
 * The resolved location is cached so repeat fetches skip the ipwho.is call.
 */
class WeatherRepository {

    private var cachedLocation: Pair<Double, Double>? = null

    suspend fun resolveLocation(): Pair<Double, Double>? {
        cachedLocation?.let { return it }
        val resolved = withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = URL("https://ipwho.is/").openConnection() as HttpURLConnection
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.setRequestProperty("User-Agent", "LeanTV/1.0 (Android TV launcher)")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if (!json.optBoolean("success", false)) return@withContext null
                val lat = json.optDouble("latitude", Double.NaN)
                val lon = json.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) null else lat to lon
            } catch (e: Exception) {
                Log.w(TAG, "Could not resolve internet location", e)
                null
            } finally {
                connection?.disconnect()
            }
        }
        cachedLocation = resolved
        return resolved
    }

    suspend fun current(lat: Double, lon: Double): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code" +
            "&timezone=auto"
        var connection: HttpURLConnection? = null
        try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "LeanTV/1.0 (Android TV launcher)")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(body).getJSONObject("current")
            val temp = current.optDouble("temperature_2m", Double.NaN).toFloat()
            if (temp.isNaN()) return@withContext null

            val code = current.optInt("weather_code", -1)
            WeatherSnapshot(temp, code, describe(code))
        } catch (e: Exception) {
            Log.w(TAG, "Weather request failed", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun describe(code: Int): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Conditions unavailable"
    }

    private companion object {
        const val TAG = "WeatherRepository"
    }
}
