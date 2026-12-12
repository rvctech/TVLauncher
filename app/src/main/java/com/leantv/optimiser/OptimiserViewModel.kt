package com.leantv.optimiser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OptimiserUiState(
    val device: DeviceInfo? = null,
    val memory: MemorySnapshot? = null,
    val storage: StorageSnapshot? = null,
    val cpuFrequencyKhz: Long? = null,
    val cpuCores: Int = 0,
    val isRefreshing: Boolean = false,
)

class OptimiserViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DeviceInfoRepository(application)
    private val _ui = MutableStateFlow(OptimiserUiState())
    val ui: StateFlow<OptimiserUiState> = _ui.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(isRefreshing = true)
            val freqKhz = withContext(Dispatchers.Default) { SystemMonitor.cpuFrequencyKhz() }
            _ui.value = OptimiserUiState(
                device = repository.deviceInfo(),
                memory = repository.memory(),
                storage = repository.storage(),
                cpuFrequencyKhz = freqKhz,
                cpuCores = SystemMonitor.coreCount(),
            )
        }
    }

    init {
        refresh()
    }
}
