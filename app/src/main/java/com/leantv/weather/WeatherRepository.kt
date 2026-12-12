package com.leantv.weather

import android.content.Context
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
    val hourly: List<HourlyPoint> = emptyList(),
    val daily: List<DailyPoint> = emptyList(),
    val city: String? = null,
    val humidityPercent: Int? = null,
    val windKmh: Float? = null,
)

data class HourlyPoint(
    val timeIso: String,
    val temperatureC: Float,
    val weatherCode: Int,
)

data class DailyPoint(
    val dateIso: String,
    val maxC: Float,
    val minC: Float,
    val weatherCode: Int,
    val sunriseIso: String? = null,
    val sunsetIso: String? = null,
)

/**
 * Current conditions from Open-Meteo, with location resolved from the
 * internet (ipwho.is). No API key, no GPS permission, no manual coordinates.
 * Called only when Home opens, then cached for 15 minutes by the ViewModel.
 */
class WeatherRepository(private val context: Context) {

    suspend fun resolveLocation(): Triple<Double, Double, String?> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL("https://ipwho.is/").openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext Triple(Double.NaN, Double.NaN, null)

            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            if (!json.optBoolean("success", false)) return@withContext Triple(Double.NaN, Double.NaN, null)
            val lat = json.optDouble("latitude", Double.NaN)
            val lon = json.optDouble("longitude", Double.NaN)
            val city = json.optString("city", null)?.takeIf { it.isNotBlank() }
            if (lat.isNaN() || lon.isNaN()) Triple(Double.NaN, Double.NaN, city)
            else Triple(lat, lon, city)
        } catch (e: Exception) {
            Log.w(TAG, "Could not resolve internet location", e)
            Triple(Double.NaN, Double.NaN, null)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun current(lat: Double, lon: Double): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m" +
            "&hourly=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,weather_code,sunrise,sunset" +
            "&timezone=auto&forecast_days=7"
        var connection: HttpURLConnection? = null
        try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.requestMethod = "GET"
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val current = root.getJSONObject("current")
            val temp = current.optDouble("temperature_2m", Double.NaN).toFloat()
            if (temp.isNaN()) return@withContext null

            val code = current.optInt("weather_code", -1)
            val humidity = current.optDouble("relative_humidity_2m", Double.NaN)
                .takeIf { !it.isNaN() }?.toInt()
            val wind = current.optDouble("wind_speed_10m", Double.NaN)
                .takeIf { !it.isNaN() }?.toFloat()
            val hourly = parseHourly(root.optJSONObject("hourly"), current.optString("time", null))
            val daily = parseDaily(root.optJSONObject("daily"))
            WeatherSnapshot(
                temp, code, describe(code), hourly, daily,
                humidityPercent = humidity,
                windKmh = wind,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Weather request failed", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseHourly(obj: JSONObject?, nowIso: String?): List<HourlyPoint> {
        if (obj == null) return emptyList()
        val times = obj.optJSONArray("time") ?: return emptyList()
        val temps = obj.optJSONArray("temperature_2m") ?: return emptyList()
        val codes = obj.optJSONArray("weather_code")
        var start = 0
        if (nowIso != null) {
            for (i in 0 until times.length()) {
                if (times.optString(i) >= nowIso) {
                    start = i
                    break
                }
            }
        }
        val out = ArrayList<HourlyPoint>()
        var i = start
        while (i < times.length() && out.size < 8) {
            val t = temps.optDouble(i, Double.NaN)
            if (!t.isNaN()) {
                out.add(HourlyPoint(times.optString(i), t.toFloat(), codes?.optInt(i, -1) ?: -1))
            }
            i += 3
        }
        return out
    }

    private fun parseDaily(obj: JSONObject?): List<DailyPoint> {
        if (obj == null) return emptyList()
        val times = obj.optJSONArray("time") ?: return emptyList()
        val maxs = obj.optJSONArray("temperature_2m_max") ?: return emptyList()
        val mins = obj.optJSONArray("temperature_2m_min") ?: return emptyList()
        val codes = obj.optJSONArray("weather_code")
        val sunrises = obj.optJSONArray("sunrise")
        val sunsets = obj.optJSONArray("sunset")
        val out = ArrayList<DailyPoint>()
        for (i in 0 until times.length().coerceAtMost(7)) {
            val mx = maxs.optDouble(i, Double.NaN)
            val mn = mins.optDouble(i, Double.NaN)
            if (mx.isNaN() || mn.isNaN()) continue
            out.add(
                DailyPoint(
                    times.optString(i),
                    mx.toFloat(),
                    mn.toFloat(),
                    codes?.optInt(i, -1) ?: -1,
                    sunrises?.optString(i, null),
                    sunsets?.optString(i, null),
                ),
            )
        }
        return out
    }

    private fun describe(code: Int): String = when (code) {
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
