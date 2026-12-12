package com.leantv.launcher

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvType

@Composable
fun SystemTab(
    optimiserState: com.leantv.optimiser.OptimiserUiState,
    onRefreshSystem: () -> Unit,
    onOpenCpu: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenOptimiser: () -> Unit,
    entryFocusRequester: FocusRequester? = null,
) {
    val memText = optimiserState.memory?.let { "${(it.usedFraction * 100).toInt()}% used" } ?: "—"
    val cpuText = optimiserState.cpuFrequencyKhz
        ?.let { com.leantv.optimiser.formatCpuClock(it) } ?: "—"
    val storageText = optimiserState.storage?.let {
        com.leantv.optimiser.formatBytes(it.availableBytes) + " free"
    } ?: "—"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "System", style = LeanTvType.Title, modifier = Modifier.weight(1f))
            TvFocusable(onClick = onRefreshSystem, shape = RoundedCornerShape(999.dp)) {
                Text(
                    text = if (optimiserState.isRefreshing) "…" else "Refresh",
                    style = LeanTvType.Caption,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        SystemRow("CPU", cpuText, onOpenCpu, entryFocusRequester)
        SystemRow("Memory", memText, onOpenMemory)
        SystemRow("Storage", storageText, onOpenOptimiser)
        SystemRow("Apps", "Manager", onOpenAppManager)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Read-only. No killing, no disabling.",
            style = LeanTvType.Caption,
        )
    }
}

@Composable
private fun SystemRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    TvFocusable(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = LeanTvType.TileLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = value, style = LeanTvType.Body, maxLines = 1)
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}
