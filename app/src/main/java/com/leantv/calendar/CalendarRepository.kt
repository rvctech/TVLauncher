package com.leantv.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class CalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val calendarName: String?,
    val isAllDay: Boolean = false,
    /** True for built-in public holidays fetched from the holidays API. */
    val isHoliday: Boolean = false,
)

object CalendarRepository {

    private const val TAG = "CalendarSync"

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /** True when the provider holds at least one calendar (synced or local). */
    fun hasCalendars(context: Context): Boolean = try {
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID),
            null,
            null,
            null,
        )?.use { it.moveToFirst() } ?: false
    } catch (_: Exception) {
        false
    }

    /**
     * Asks the system sync adapter to sync every calendar account found in
     * the provider (account name/type read from Calendars — no GET_ACCOUNTS
     * permission needed). No-op when no account/calendar exists yet.
     * Sync is asynchronous; callers should re-read after a short delay.
     */
    fun requestSync(context: Context) {
        try {
            val accounts = mutableSetOf<Pair<String, String>>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.ACCOUNT_TYPE,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val nameI = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
                val typeI = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_TYPE)
                while (cursor.moveToNext()) {
                    val name = if (nameI >= 0) cursor.getString(nameI) else null
                    val type = if (typeI >= 0) cursor.getString(typeI) else null
                    if (!name.isNullOrBlank() && !type.isNullOrBlank()) {
                        accounts.add(name to type)
                    }
                }
            }
            if (accounts.isEmpty()) {
                // Provider has no calendar rows yet (account never synced):
                // fall back to AccountManager (needs GET_ACCOUNTS, granted
                // alongside READ_CALENDAR from the Agenda Allow button).
                try {
                    android.accounts.AccountManager.get(context)
                        .getAccountsByType("com.google")
                        .forEach { accounts.add(it.name to it.type) }
                } catch (e: Exception) {
                    Log.w(TAG, "AccountManager fallback failed", e)
                }
            }
            val extras = android.os.Bundle().apply {
                putBoolean(android.content.ContentResolver.SYNC_EXTRAS_MANUAL, true)
                putBoolean(android.content.ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
            }
            accounts.forEach { (name, type) ->
                Log.i(TAG, "Requesting calendar sync for $name ($type)")
                android.content.ContentResolver.requestSync(
                    android.accounts.Account(name, type),
                    CalendarContract.AUTHORITY,
                    extras,
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Calendar sync request failed", e)
        }
    }

    /**
     * Upcoming events for the next [days] days: provider events (when
     * READ_CALENDAR is granted) merged with built-in Kenya public holidays
     * from the Nager.Date API. The holiday fallback guarantees holidays
     * show even when account sync is off, the adapter is missing, or the
     * regional-holidays calendar isn't subscribed. Provider duplicates
     * (same title on the same local date) win and suppress the fallback.
     */
    /** [startOfToday, startOfToday+days) window — see loadUpcoming note. */
    internal fun eventWindow(days: Int): Pair<Long, Long> {
        val startOfToday = java.time.LocalDate.now()
            .atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        return startOfToday to startOfToday + days * 24L * 60 * 60 * 1000
    }

    /** Number of provider (personal/subscribed) events in the window. */
    suspend fun providerEventCount(context: Context, days: Int = 15): Int =
        withContext(Dispatchers.IO) {
            if (!hasPermission(context)) return@withContext 0
            val (start, end) = eventWindow(days)
            loadProviderEvents(context, start, end, System.currentTimeMillis()).size
        }

    suspend fun loadUpcoming(context: Context, days: Int = 15, limit: Int = 8): List<CalendarEvent> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            // Start at today's local midnight, NOT now: all-day events
            // (e.g. public holidays like Jamhuri Day) begin at 00:00, so
            // a [now, now+7d] window excludes today's holiday entirely.
            val today = java.time.LocalDate.now()
            val (startOfToday, end) = eventWindow(days)

            val providerEvents = if (hasPermission(context)) {
                loadProviderEvents(context, startOfToday, end, now)
            } else {
                emptyList()
            }

            val zone = java.time.ZoneId.systemDefault()
            val providerKeys = providerEvents.mapTo(HashSet()) {
                val date = java.time.Instant.ofEpochMilli(it.startMillis).atZone(zone).toLocalDate()
                "$date|${it.title.lowercase()}"
            }
            val thisYearHolidays = fetchKenyaHolidays(today.year)
            val holidaysAll = if (today.month == java.time.Month.DECEMBER) {
                thisYearHolidays + fetchKenyaHolidays(today.year + 1)
            } else {
                thisYearHolidays
            }
            val holidays = holidaysAll
                .filter { it.startMillis in startOfToday until end }
                .filterNot { holiday ->
                    val date = java.time.Instant.ofEpochMilli(holiday.startMillis)
                        .atZone(zone).toLocalDate()
                    "$date|${holiday.title.lowercase()}" in providerKeys
                }

            (providerEvents + holidays)
                .sortedBy { it.startMillis }
                .distinctBy { "${it.startMillis}|${it.title.lowercase()}" }
                .take(limit)
        }

    private fun loadProviderEvents(
        context: Context,
        startOfToday: Long,
        end: Long,
        now: Long,
    ): List<CalendarEvent> = try {
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        android.content.ContentUris.appendId(builder, startOfToday)
        android.content.ContentUris.appendId(builder, end)
        val cursor = context.contentResolver.query(
            builder.build(),
            arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
                CalendarContract.Instances.ALL_DAY,
            ),
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC",
        ) ?: return emptyList()
        cursor.use {
            val out = ArrayList<CalendarEvent>()
            val idI = it.getColumnIndex(CalendarContract.Instances.EVENT_ID)
            val titleI = it.getColumnIndex(CalendarContract.Instances.TITLE)
            val beginI = it.getColumnIndex(CalendarContract.Instances.BEGIN)
            val calI = it.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
            val allDayI = it.getColumnIndex(CalendarContract.Instances.ALL_DAY)
            while (it.moveToNext()) {
                val title = if (titleI >= 0) it.getString(titleI) else null
                if (title.isNullOrBlank()) continue
                out.add(
                    CalendarEvent(
                        id = if (idI >= 0) it.getLong(idI) else 0L,
                        title = title,
                        startMillis = if (beginI >= 0) it.getLong(beginI) else now,
                        calendarName = if (calI >= 0) it.getString(calI) else null,
                        isAllDay = allDayI >= 0 && it.getInt(allDayI) != 0,
                    ),
                )
            }
            out
        }
    } catch (_: Exception) {
        emptyList()
    }

    @Volatile
    private var cachedHolidaysByYear: Map<Int, List<CalendarEvent>> = emptyMap()

    @Volatile
    private var cachedHolidaysAt: Long = 0L

    /**
     * Kenya public holidays from the free Nager.Date API
     * (response cached in memory for 24h). Empty list on any failure —
     * holidays are a fallback, never a hard dependency.
     */
    private fun fetchKenyaHolidays(year: Int): List<CalendarEvent> {
        val nowMs = System.currentTimeMillis()
        if (nowMs - cachedHolidaysAt < 24L * 60 * 60 * 1000) {
            cachedHolidaysByYear[year]?.let { return it }
        }
        var connection: HttpURLConnection? = null
        return try {
            connection = URL("https://date.nager.at/api/v3/PublicHolidays/$year/KE")
                .openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.requestMethod = "GET"
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(body)
            val zone = java.time.ZoneId.systemDefault()
            val out = ArrayList<CalendarEvent>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val dateStr = obj.optString("date", "")
                val name = obj.optString("localName", "")
                    .ifBlank { obj.optString("name", "") }
                if (name.isBlank()) continue
                val date = runCatching { java.time.LocalDate.parse(dateStr) }.getOrNull() ?: continue
                out.add(
                    CalendarEvent(
                        id = -1L - i,
                        title = name,
                        startMillis = date.atStartOfDay(zone).toInstant().toEpochMilli(),
                        calendarName = "Holidays in Kenya",
                        isAllDay = true,
                        isHoliday = true,
                    ),
                )
            }
            cachedHolidaysByYear = cachedHolidaysByYear + (year to out)
            cachedHolidaysAt = nowMs
            out
        } catch (e: Exception) {
            Log.w(TAG, "Kenya holidays fetch failed", e)
            emptyList()
        } finally {
            connection?.disconnect()
        }
    }
}
