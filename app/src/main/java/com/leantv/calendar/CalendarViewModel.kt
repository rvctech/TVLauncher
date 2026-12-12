package com.leantv.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalendarUiState(
    val events: List<CalendarEvent> = emptyList(),
    val hasPermission: Boolean = false,
    val hasCalendars: Boolean = false,
    /** True when the provider itself contributed events (personal/subscribed calendars synced). */
    val hasPersonalEvents: Boolean = false,
    val loaded: Boolean = false,
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(CalendarUiState())
    val ui: StateFlow<CalendarUiState> = _ui.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val granted = CalendarRepository.hasPermission(ctx)
            // Trigger a real sync, show what's already available (provider
            // events when permitted + built-in holidays always), then
            // re-read shortly after so freshly synced events appear.
            if (granted) CalendarRepository.requestSync(ctx)
            loadIntoState(granted)
            delay(4_000)
            loadIntoState(granted)
            // Second reload for slow first syncs (fresh account/TV).
            delay(6_000)
            loadIntoState(granted)
        }
    }

    private suspend fun loadIntoState(granted: Boolean) {
        val ctx = getApplication<Application>()
        _ui.value = CalendarUiState(
            events = CalendarRepository.loadUpcoming(ctx),
            hasPermission = granted,
            hasCalendars = granted && CalendarRepository.hasCalendars(ctx),
            hasPersonalEvents = granted && CalendarRepository.providerEventCount(ctx) > 0,
            loaded = true,
        )
    }

    init {
        refresh()
    }
}
