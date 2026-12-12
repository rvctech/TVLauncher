package com.leantv.calendar

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.leantv.R
import com.leantv.weather.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/** One daily prayer time. Sunrise is listed but has no adhan. */
data class PrayerTime(
    val name: String,
    val time: LocalTime,
    val isAdhanPrayer: Boolean,
)

/**
 * Prayer times from the Aladhan API (method 3 = Muslim World League,
 * school 1 = Shafi'i asr calculation, as used in Kenya), located via the
 * same IP-based location as the weather widget. Results are cached per
 * calendar date; a failed fetch returns an empty list.
 */
object PrayerRepository {

    private const val TAG = "PrayerTimes"

    val PRAYER_NAMES = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

    @Volatile
    private var cachedForDate: LocalDate? = null

    @Volatile
    private var cachedTimes: List<PrayerTime> = emptyList()

    /** Parses Aladhan timing strings by prayer name. Pure — unit-testable. */
    internal fun parseTimings(timings: Map<String, String>): List<PrayerTime> =
        PRAYER_NAMES.mapNotNull { name ->
            // Aladhan appends a timezone offset: "05:12 (+03)" -> "05:12".
            val raw = timings[name].orEmpty().substringBefore(' ').trim()
            val time = runCatching { LocalTime.parse(raw) }.getOrNull() ?: return@mapNotNull null
            PrayerTime(name = name, time = time, isAdhanPrayer = name != "Sunrise")
        }

    /** Index of the next prayer strictly after [now], or -1 after Isha. Pure. */
    internal fun nextPrayerIndex(times: List<PrayerTime>, now: LocalTime): Int {
        val idx = times.indexOfFirst { it.time.isAfter(now) }
        return idx
    }

    /** "in 2h 5m" / "in 40m" countdown text. Pure — unit-testable. */
    internal fun countdownText(from: java.time.LocalDateTime, to: java.time.LocalDateTime): String {
        val minutes = Duration.between(from, to).toMinutes().coerceAtLeast(0)
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "in ${h}h ${m}m" else "in ${m}m"
    }

    suspend fun fetchToday(context: Context, force: Boolean = false): List<PrayerTime> =
        withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            if (!force && cachedForDate == today && cachedTimes.isNotEmpty()) {
                return@withContext cachedTimes
            }
            val (lat, lon, _) = WeatherRepository(context).resolveLocation()
            if (lat.isNaN() || lon.isNaN()) return@withContext cachedTimes
            val epochSeconds = today
                .atStartOfDay(java.time.ZoneId.systemDefault())
                .toEpochSecond()
            val url = "https://api.aladhan.com/v1/timings/$epochSeconds" +
                "?latitude=$lat&longitude=$lon&method=3&school=1"
            var connection: HttpURLConnection? = null
            try {
                connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.setRequestProperty("User-Agent", "LeanTV")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    return@withContext cachedTimes
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val timingsJson = JSONObject(body).optJSONObject("data")?.optJSONObject("timings")
                    ?: return@withContext cachedTimes
                val timingMap = mutableMapOf<String, String>()
                val keys = timingsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    timingMap[key] = timingsJson.optString(key, "")
                }
                val parsed = parseTimings(timingMap)
                if (parsed.isNotEmpty()) {
                    cachedTimes = parsed
                    cachedForDate = today
                }
                parsed
            } catch (e: Exception) {
                Log.w(TAG, "Prayer times fetch failed", e)
                cachedTimes
            } finally {
                connection?.disconnect()
            }
        }
}

/** Plays the bundled Makkah adhan (res/raw/adhan.mp3, via archive.org SalatTimes collection). */
object AdhanPlayer {

    private const val TAG = "PrayerAdhan"

    @Volatile
    private var player: MediaPlayer? = null

    fun play(context: Context, prayerName: String, onFinished: (() -> Unit)? = null) {
        try {
            stop()
            val mp = MediaPlayer()
            player = mp
            val afd = context.resources.openRawResourceFd(R.raw.adhan)
            try {
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } finally {
                afd.close()
            }
            mp.setOnPreparedListener {
                Log.i(TAG, "Playing adhan for $prayerName (duration ${it.duration}ms)")
                it.start()
            }
            mp.setOnCompletionListener {
                Log.i(TAG, "Adhan finished for $prayerName")
                it.release()
                if (player === it) player = null
                onFinished?.invoke()
            }
            mp.setOnErrorListener { mp2, what, extra ->
                Log.w(TAG, "Adhan playback error what=$what extra=$extra")
                mp2.release()
                if (player === mp2) player = null
                onFinished?.invoke()
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            Log.w(TAG, "Could not play adhan for $prayerName", e)
            player?.release()
            player = null
            onFinished?.invoke()
        }
    }

    /** Stops playback immediately (user pressed Stop/Back, or feature disabled). */
    fun stop() {
        val mp = player ?: return
        player = null
        try {
            if (mp.isPlaying) mp.stop()
        } catch (_: Exception) {
        }
        mp.release()
    }
}
