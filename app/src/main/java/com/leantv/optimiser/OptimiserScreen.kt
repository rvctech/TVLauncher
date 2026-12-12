package com.leantv.optimiser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.leantv.ui.components.InfoRow
import com.leantv.ui.components.MeterBar
import com.leantv.ui.components.ScreenScaffold
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "Unavailable"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.0f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.0f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}

@Composable
internal fun SurfaceCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x0DFFFFFF))),
                shape = RoundedCornerShape(18.dp),
            )
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        LeanTvColors.Surface.copy(alpha = 0.85f),
                        LeanTvColors.Background.copy(alpha = 0.6f),
                    ),
                ),
                shape = RoundedCornerShape(18.dp),
            )
            .padding(16.dp),
    ) {
        Text(text = title, style = LeanTvType.Section)
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
fun OptimiserScreen(
    viewModel: OptimiserViewModel,
    onBack: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenAdbGuide: () -> Unit,
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()

    ScreenScaffold(
        title = "Optimiser",
        subtitle = "Read-only overview of this device",
        onBack = onBack,
    ) {
        TvFocusable(onClick = { viewModel.refresh() }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (state.isRefreshing) "Refreshing…" else "Refresh now",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))

        SurfaceCard(title = "Device") {
            val device = state.device
            if (device == null) {
                Text(text = "Unavailable", style = LeanTvType.Body)
            } else {
                InfoRow("Device", "${device.brand} ${device.model}")
                InfoRow("Android", "${device.androidVersion} (API ${device.sdk})")
                InfoRow("Build", device.buildNumber)
                InfoRow("Manufacturer", device.manufacturer)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SurfaceCard(title = "Memory") {
            val memory = state.memory
            if (memory == null) {
                Text(text = "Unavailable", style = LeanTvType.Body)
            } else {
                Text(
                    text = "${(memory.usedFraction * 100).toInt()}% used",
                    style = LeanTvType.CardTitle,
                )
                Spacer(modifier = Modifier.height(8.dp))
                MeterBar(memory.usedFraction)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = formatBytes(memory.availableBytes) + " free", style = LeanTvType.Caption)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SurfaceCard(title = "Storage") {
            val storage = state.storage
            if (storage == null) {
                Text(text = "Unavailable", style = LeanTvType.Body)
            } else {
                Text(
                    text = "${formatBytes(storage.availableBytes)} free of ${formatBytes(storage.totalBytes)}",
                    style = LeanTvType.CardTitle,
                )
                Spacer(modifier = Modifier.height(8.dp))
                MeterBar(storage.usedFraction, LeanTvColors.Good)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Source: StatFs on ${storage.path}", style = LeanTvType.Caption)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SurfaceCard(title = "CPU") {
            Text(
                text = state.cpuFrequencyKhz?.let { formatCpuClock(it) } ?: "Unavailable",
                style = LeanTvType.CardTitle,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Current clock speed (sysfs cpufreq), sampled on refresh.",
                style = LeanTvType.Caption,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        TvFocusable(onClick = onOpenAppManager, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "App manager →",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        TvFocusable(onClick = onOpenAdbGuide, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "ADB maintenance workflow →",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "LeanTV never kills processes or disables packages from this screen. " +
                "All values are on-demand snapshots from supported Android APIs; " +
                "some firmware restricts what can be reported.",
            style = LeanTvType.Caption,
        )
    }
}
