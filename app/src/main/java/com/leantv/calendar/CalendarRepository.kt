package com.leantv.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val calendarName: String?,
    val isAllDay: Boolean = false,
)

object CalendarRepository {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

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
            val extras = android.os.Bundle().apply {
                putBoolean(android.content.ContentResolver.SYNC_EXTRAS_MANUAL, true)
                putBoolean(android.content.ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
            }
            accounts.forEach { (name, type) ->
                android.util.Log.i(TAG, "Requesting calendar sync for $name ($type)")
                android.content.ContentResolver.requestSync(
                    android.accounts.Account(name, type),
                    CalendarContract.AUTHORITY,
                    extras,
                )
            }
        } catch (e: Exception) {
            android.util.Log.w(TAG, "Calendar sync request failed", e)
        }
    }

    private const val TAG = "CalendarSync"

    suspend fun loadUpcoming(context: Context, days: Int = 7, limit: Int = 8): List<CalendarEvent> =
        withContext(Dispatchers.IO) {
            if (!hasPermission(context)) return@withContext emptyList()
            try {
                val now = System.currentTimeMillis()
                // Start at today's local midnight, NOT now: all-day events
                // (e.g. public holidays like Jamhuri Day) begin at 00:00, so
                // a [now, now+7d] window excludes today's holiday entirely.
                val startOfToday = java.time.LocalDate.now()
                    .atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
                val end = startOfToday + days * 24L * 60 * 60 * 1000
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
                ) ?: return@withContext emptyList()
                cursor.use {
                    val out = ArrayList<CalendarEvent>()
                    val idI = it.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                    val titleI = it.getColumnIndex(CalendarContract.Instances.TITLE)
                    val beginI = it.getColumnIndex(CalendarContract.Instances.BEGIN)
                    val calI = it.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                    val allDayI = it.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                    while (it.moveToNext() && out.size < limit) {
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
            } catch (_: SecurityException) {
                emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
}
