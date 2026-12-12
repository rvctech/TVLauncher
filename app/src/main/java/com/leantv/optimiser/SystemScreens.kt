package com.leantv.optimiser

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leantv.ui.components.InfoRow
import com.leantv.ui.components.MeterBar
import com.leantv.ui.components.ScreenScaffold
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType

@Composable
fun CpuMonitorScreen(
    viewModel: OptimiserViewModel,
    onBack: () -> Unit,
    onHome: (() -> Unit)? = null,
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refresh() }

    ScreenScaffold(title = "CPU", subtitle = "Clock speed", onBack = onBack, onHome = onHome) {
        TvFocusable(onClick = { viewModel.refresh() }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Refresh reading",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        SurfaceCard(title = "Clock & cores") {
            val freqKhz = state.cpuFrequencyKhz
            if (freqKhz == null && state.cpuCores == 0) {
                Text(text = "Unavailable", style = LeanTvType.Body)
            } else {
                if (state.cpuCores > 0) {
                    InfoRow("Cores", state.cpuCores.toString())
                }
                InfoRow(
                    "Current clock",
                    freqKhz?.let { formatCpuClock(it) } ?: "Unavailable",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Highest current frequency across cores (sysfs cpufreq). " +
                        "A high clock does not mean the CPU is busy.",
                    style = LeanTvType.Caption,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "LeanTV does not run a continuous monitor or kill processes. " +
                "A single reading is taken only when you refresh or open this screen.",
            style = LeanTvType.Caption,
        )
    }
}

@Composable
fun MemoryMonitorScreen(
    viewModel: OptimiserViewModel,
    onBack: () -> Unit,
    onHome: (() -> Unit)? = null,
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refresh() }

    ScreenScaffold(title = "Memory", subtitle = "RAM monitor", onBack = onBack, onHome = onHome) {
        TvFocusable(onClick = { viewModel.refresh() }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Refresh reading",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        SurfaceCard(title = "Memory") {
            val memory = state.memory
            if (memory == null) {
                Text(text = "Unavailable", style = LeanTvType.Body)
            } else {
                Text(
                    text = "${(memory.usedFraction * 100).toInt()}% used",
                    style = LeanTvType.Metric,
                )
                Spacer(modifier = Modifier.height(12.dp))
                MeterBar(memory.usedFraction)
                Spacer(modifier = Modifier.height(16.dp))
                InfoRow("Total", formatBytes(memory.totalBytes))
                InfoRow("Used", formatBytes(memory.usedBytes))
                InfoRow("Available", formatBytes(memory.availableBytes))
                InfoRow("Low-memory threshold", formatBytes(memory.thresholdBytes))
                InfoRow("System reports low memory", if (memory.lowMemory) "Yes" else "No")
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Source: ActivityManager.MemoryInfo", style = LeanTvType.Caption)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Android manages memory itself. Showing these numbers does not free RAM, and LeanTV never " +
                "stops apps to change them.",
            style = LeanTvType.Caption,
        )
    }
}
