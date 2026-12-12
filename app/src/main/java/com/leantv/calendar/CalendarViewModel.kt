package com.leantv.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalendarUiState(
    val events: List<CalendarEvent> = emptyList(),
    val hasPermission: Boolean = false,
    val loaded: Boolean = false,
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(CalendarUiState())
    val ui: StateFlow<CalendarUiState> = _ui.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val granted = CalendarRepository.hasPermission(ctx)
            if (!granted) {
                _ui.value = CalendarUiState(hasPermission = false, loaded = true)
                return@launch
            }
            // Trigger a real sync, show what's already in the provider, then
            // re-read shortly after so freshly synced events appear without
            // the user leaving and re-entering the Agenda.
            CalendarRepository.requestSync(ctx)
            val events = CalendarRepository.loadUpcoming(ctx)
            _ui.value = CalendarUiState(events = events, hasPermission = true, loaded = true)
            kotlinx.coroutines.delay(4_000)
            val refreshed = CalendarRepository.loadUpcoming(ctx)
            _ui.value = CalendarUiState(events = refreshed, hasPermission = true, loaded = true)
        }
    }

    init {
        refresh()
    }
}
