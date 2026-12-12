package com.leantv.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.leantv.optimiser.SurfaceCard
import com.leantv.ui.components.InfoRow
import com.leantv.ui.components.ScreenScaffold
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.components.textFieldDirectionalExit
import com.leantv.ui.components.trackFocus
import com.leantv.ui.theme.LeanTvType

@Composable
fun AppManagerScreen(
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onHome: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var inventory by remember { androidx.compose.runtime.mutableStateOf<List<InstalledApp>?>(null) }
    androidx.compose.runtime.LaunchedEffect(context) {
        inventory = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            PackageInventoryRepository(context).getInstalledPackages()
        }
    }
    var query by remember { androidx.compose.runtime.mutableStateOf("") }
    var selected by remember { androidx.compose.runtime.mutableStateOf<PackageCategory?>(null) }

    val groups = remember(inventory) { inventory?.groupBy { it.category } ?: emptyMap() }
    val filtered = remember(inventory, query, selected) {
        (inventory ?: emptyList()).filter { app ->
            (selected == null || app.category == selected) &&
                (query.isBlank() || app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true))
        }
    }

    ScreenScaffold(
        title = "App manager",
        subtitle = "Installed apps and packages",
        onBack = onBack,
        onHome = onHome,
    ) {
        SurfaceCard(title = "Inventory") {
            val total = inventory?.size
            if (total == null) {
                Text(text = "Loading…", style = LeanTvType.Body)
            } else {
                InfoRow("Total packages", total.toString())
                PackageCategory.entries.forEach { category ->
                    InfoRow(category.label, (groups[category]?.size ?: 0).toString())
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Categories are informational heuristics, never a recommendation to remove an app. " +
                        "Package names differ between TV models and firmware versions.",
                    style = LeanTvType.Caption,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (inventory == null) {
            Text(text = "Loading packages…", style = LeanTvType.Body)
            return@ScreenScaffold
        }

        androidx.compose.foundation.text.BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = LeanTvType.TileLabel.copy(color = com.leantv.ui.theme.LeanTvColors.TextPrimary),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(com.leantv.ui.theme.LeanTvColors.TextPrimary),
            modifier = Modifier
                .trackFocus()
                .textFieldDirectionalExit(androidx.compose.ui.platform.LocalFocusManager.current)
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                .background(com.leantv.ui.theme.LeanTvColors.Surface)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            decorationBox = { inner ->
                if (query.isEmpty()) Text(text = "Search packages…", style = LeanTvType.Body)
                inner()
            },
        )
        Spacer(modifier = Modifier.height(10.dp))

        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(label = "All", selected = selected == null, onClick = { selected = null })
            }
            items(
                count = PackageCategory.entries.size,
                key = { PackageCategory.entries[it].name },
            ) { i ->
                val cat = PackageCategory.entries[i]
                FilterChip(label = cat.label, selected = selected == cat, onClick = {
                    selected = if (selected == cat) null else cat
                })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = "${filtered.size} packages", style = LeanTvType.Caption)
        Spacer(modifier = Modifier.height(8.dp))

        // Fixed height list inside the scaffold scroll: avoids nesting
        // an unbounded LazyColumn while keeping D-pad scrolling smooth.
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.height(420.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            items(
                count = filtered.size,
                key = { filtered[it].packageName },
            ) { i ->
                val app = filtered[i]
                TvFocusable(
                    onClick = { onOpenDetails(app.packageName) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = app.label, style = LeanTvType.TileLabel)
                            Text(text = app.packageName, style = LeanTvType.Caption)
                        }
                        Text(text = app.category.label, style = LeanTvType.Caption)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Package changes require a separate, deliberate ADB workflow from a computer. " +
                "LeanTV itself cannot silently disable or uninstall system packages.",
            style = LeanTvType.Caption,
        )
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    TvFocusable(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        containerColor = if (selected) com.leantv.ui.theme.LocalLeanTvAccent.current.copy(alpha = 0.22f)
        else com.leantv.ui.theme.LeanTvColors.Surface,
    ) {
        Text(
            text = label,
            style = if (selected) LeanTvType.TileLabel else LeanTvType.Caption,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
