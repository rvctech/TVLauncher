package com.leantv.apps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.leantv.optimiser.SurfaceCard
import com.leantv.ui.components.InfoRow
import com.leantv.ui.components.ScreenScaffold
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvType

@Composable
fun AppManagerScreen(
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        PackageInventoryRepository(context.applicationContext)
    }
    // PackageManager scan runs off the main thread; show a loading state meanwhile.
    val inventory by produceState(initialValue = emptyList<InstalledApp>(), key1 = repository) {
        value = repository.installedPackagesAsync()
    }
    val groups = inventory.groupBy { it.category }

    ScreenScaffold(
        title = "App manager",
        subtitle = "Installed apps and packages",
        onBack = onBack,
    ) {
        SurfaceCard(title = "Inventory") {
            if (inventory.isEmpty()) {
                Text(text = "Loading installed packages…", style = LeanTvType.Body)
            } else {
                InfoRow("Total packages", inventory.size.toString())
                PackageCategory.entries.forEach { category ->
                    InfoRow(category.label, (groups[category]?.size ?: 0).toString())
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Categories are informational heuristics, never a recommendation to remove an app. " +
                    "Package names differ between TV models and firmware versions.",
                style = LeanTvType.Caption,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        inventory.forEach { app ->
            TvFocusable(
                onClick = { onOpenDetails(app.packageName) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = app.label, style = LeanTvType.TileLabel)
                        Text(text = app.packageName, style = LeanTvType.Caption)
                    }
                    Text(text = app.category.label, style = LeanTvType.Caption)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Package changes require a separate, deliberate ADB workflow from a computer. " +
                "LeanTV itself cannot silently disable or uninstall system packages.",
            style = LeanTvType.Caption,
        )
    }
}
