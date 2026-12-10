package com.leantv.optimiser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OptimiserUiState(
    val device: DeviceInfo? = null,
    val memory: MemorySnapshot? = null,
    val storage: StorageSnapshot? = null,
    val cpuPercent: Float? = null,
    val isRefreshing: Boolean = false,
)

class OptimiserViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DeviceInfoRepository(application)
    private val _ui = MutableStateFlow(OptimiserUiState())
    val ui: StateFlow<OptimiserUiState> = _ui.asStateFlow()

    private var refreshJob: Job? = null

    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _ui.value = _ui.value.copy(isRefreshing = true)
            val cpu = SystemMonitor.cpuUsagePercent()
            val snapshot = withContext(Dispatchers.Default) {
                Triple(repository.deviceInfo(), repository.memory(), repository.storage())
            }
            _ui.value = OptimiserUiState(
                device = snapshot.first,
                memory = snapshot.second,
                storage = snapshot.third,
                cpuPercent = cpu,
            )
        }
    }

    init {
        refresh()
    }
}
