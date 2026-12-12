package com.leantv.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leantv.apps.InstalledApp
import com.leantv.ui.components.textFieldDirectionalExit
import com.leantv.ui.components.trackFocus
import com.leantv.ui.theme.LeanTvType

/** "1 app" / "2 apps" header label. Pure — unit-testable. */
internal fun appsCountLabel(count: Int): String = if (count == 1) "1 app" else "$count apps"

@Composable
fun AppsTab(
    viewModel: LauncherViewModel,
    entryFocusRequester: FocusRequester? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    var menuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var query by remember { mutableStateOf("") }
    val visibleApps = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }
    // Pinning re-sorts the grid (favourites first) and disposes the focused
    // node — without restore the D-pad goes dead and looks frozen.
    val tileRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var lastFocusedPackage by remember { mutableStateOf<String?>(null) }
    fun tileRequester(pkg: String): FocusRequester =
        tileRequesters.getOrPut(pkg) { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(visibleApps.map { it.packageName }) {
        val pkg = lastFocusedPackage ?: return@LaunchedEffect
        // Same delayed-retry restore as HomeTab: the focused node can be
        // disposed by a re-sort/menu dismissal, and a short retry window
        // loses the race against dialog exit + grid re-layout, leaving
        // no focused node (D-pad looks frozen). Fall back to the first
        // visible tile — entryFocusRequester alone is not attached here.
        val targets = listOfNotNull(
            if (visibleApps.any { it.packageName == pkg }) tileRequesters[pkg] else null,
            visibleApps.firstOrNull()?.packageName?.let { tileRequesters[it] },
            entryFocusRequester,
        )
        repeat(15) {
            androidx.compose.runtime.withFrameNanos { }
            for (target in targets) {
                try {
                    if (target.requestFocus()) return@LaunchedEffect
                } catch (_: Exception) {
                }
            }
            kotlinx.coroutines.delay(60)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = "All applications",
                style = LeanTvType.Title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (query.isBlank()) appsCountLabel(apps.size)
                else "${visibleApps.size} of ${apps.size} apps",
                style = LeanTvType.Caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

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
                if (query.isEmpty()) {
                    Text(text = "Search apps…", style = LeanTvType.Body)
                }
                inner()
            },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Press OK for Open / Favourites.",
            style = LeanTvType.Body,
        )
        Spacer(modifier = Modifier.height(18.dp))

        if (apps.isEmpty()) {
            Text(text = "No apps found.", style = LeanTvType.Body)
        } else if (visibleApps.isEmpty()) {
            Text(text = "No apps match \u201C$query\u201D.", style = LeanTvType.Body)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(visibleApps, key = { _, app -> app.packageName }) { index, app ->
                    AppTile(
                        app = app,
                        icon = rememberAppIcon(app.packageName),
                        banner = rememberAppBanner(app.packageName),
                        isFavorite = app.packageName in favorites,
                        onLaunch = { menuApp = app },
                        onToggleFavorite = { viewModel.toggleFavorite(app.packageName) },
                        iconFocusRequester = tileRequester(app.packageName),
                        onFocused = { lastFocusedPackage = app.packageName },
                    )
                }
            }
        }
    }

    menuApp?.let { app ->
        AppMenuDialog(
            app = app,
            isFavorite = app.packageName in favorites,
            onOpen = {
                menuApp = null
                viewModel.launch(app)
            },
            onToggleFavorite = {
                viewModel.toggleFavorite(app.packageName)
                menuApp = null
            },
            onOpenAppInfo = {
                menuApp = null
                com.leantv.system.TvSettingsIntents.appInfo(context, app.packageName)
            },
            onDismiss = { menuApp = null },
        )
    }
}
