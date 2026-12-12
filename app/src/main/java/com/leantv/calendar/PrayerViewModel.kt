package com.leantv.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class PrayerUiState(
    val times: List<PrayerTime> = emptyList(),
    /** Index into [times] of the next prayer, or -1 once Isha has passed. */
    val nextIndex: Int = -1,
    /** e.g. "Maghrib in 1h 20m" (or tomorrow's Fajr after Isha). */
    val nextLabel: String? = null,
    val isLoading: Boolean = false,
    val loaded: Boolean = false,
)

/**
 * Loads today's prayer times, ticks every 20s to update the next-prayer
 * countdown, and plays the adhan when a prayer time arrives (while
 * LeanTV is in the foreground — the normal state for a TV home screen).
 */
class PrayerViewModel(application: Application) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(PrayerUiState())
    val ui: StateFlow<PrayerUiState> = _ui.asStateFlow()

    private val playedAdhanFor = mutableSetOf<String>()
    private var fetchedForDate: LocalDate? = null

    init {
        viewModelScope.launch {
            while (true) {
                tick(forceFetch = false)
                delay(20_000)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { tick(forceFetch = true) }
    }

    private suspend fun tick(forceFetch: Boolean) {
        val context = getApplication<Application>()
        val today = LocalDate.now()
        if (forceFetch || fetchedForDate != today || _ui.value.times.isEmpty()) {
            _ui.value = _ui.value.copy(isLoading = _ui.value.times.isEmpty())
            val fetched = PrayerRepository.fetchToday(context, force = forceFetch)
            if (fetched.isNotEmpty()) {
                fetchedForDate = today
            }
            if (fetched.isEmpty() && _ui.value.times.isEmpty()) {
                _ui.value = PrayerUiState(isLoading = false, loaded = true)
                return
            }
        }
        val times = _ui.value.times.ifEmpty {
            PrayerRepository.fetchToday(context).also {
                if (it.isNotEmpty()) fetchedForDate = today
            }
        }
        if (times.isEmpty()) {
            _ui.value = PrayerUiState(isLoading = false, loaded = true)
            return
        }
        val now = LocalDateTime.now()
        val nextIdx = PrayerRepository.nextPrayerIndex(times, now.toLocalTime())
        val nextLabel = if (nextIdx >= 0) {
            val next = times[nextIdx]
            "${next.name} " +
                PrayerRepository.countdownText(now, now.toLocalDate().atTime(next.time))
        } else {
            val fajr = times.first()
            "${fajr.name} " +
                PrayerRepository.countdownText(now, now.toLocalDate().plusDays(1).atTime(fajr.time))
        }
        _ui.value = PrayerUiState(
            times = times,
            nextIndex = nextIdx,
            nextLabel = nextLabel,
            isLoading = false,
            loaded = true,
        )
        maybePlayAdhan(context, times, now)
    }

    private fun maybePlayAdhan(
        context: android.content.Context,
        times: List<PrayerTime>,
        now: LocalDateTime,
    ) {
        val today = now.toLocalDate()
        times.filter { it.isAdhanPrayer }.forEach { prayer ->
            val prayerDateTime = today.atTime(prayer.time)
            // Fire once, within the prayer's first minute.
            if (now.isAfter(prayerDateTime) && now.isBefore(prayerDateTime.plusMinutes(1))) {
                val key = "$today:${prayer.name}"
                if (playedAdhanFor.add(key)) {
                    AdhanPlayer.play(context, prayer.name)
                }
            }
        }
    }
}
