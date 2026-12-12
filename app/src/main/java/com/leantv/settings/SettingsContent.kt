package com.leantv.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leantv.apps.PackageInventoryRepository
import com.leantv.optimiser.SurfaceCard
import com.leantv.ui.components.InfoRow
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.ui.theme.LocalLeanTvAccent
import com.leantv.weather.WeatherViewModel

@Composable
fun SettingsContent(
    viewModel: SettingsViewModel,
    weatherViewModel: WeatherViewModel,
    entryFocusRequester: FocusRequester? = null,
) {
    val context = LocalContext.current
    val state by viewModel.ui.collectAsStateWithLifecycle()
    // getInstalledPackages() is a full PackageManager scan — never run it
    // during composition on the main thread (it froze the TV UI). Load it
    // async like AppManagerScreen does; rows fall back to package names
    // until it lands.
    var labels by remember { androidx.compose.runtime.mutableStateOf<Map<String, com.leantv.apps.InstalledApp>>(emptyMap()) }
    androidx.compose.runtime.LaunchedEffect(context) {
        labels = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            PackageInventoryRepository(context).getInstalledPackages()
                .associateBy { it.packageName }
        }
    }

    SurfaceCard(title = "Default Home app") {
        Text(
            text = "LeanTV can be selected as the default Home app in Android settings. " +
                "Availability varies by manufacturer and firmware.",
            style = LeanTvType.Body,
        )
        Spacer(modifier = Modifier.height(12.dp))
        TvFocusable(
            onClick = { openHomeSettings(context) },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester) else Modifier),
        ) {
            Text(
                text = "Open Home settings",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SurfaceCard(title = "Display") {        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Time format",
                style = LeanTvType.TileLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ChoiceButton("12-hour", state.timeFormat == "12h") { viewModel.setTimeFormat("12h") }
            ChoiceButton("24-hour", state.timeFormat == "24h") { viewModel.setTimeFormat("24h") }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Temperature",
                style = LeanTvType.TileLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ChoiceButton("°C", state.temperatureUnit == "celsius") { viewModel.setTemperatureUnit("celsius") }
            ChoiceButton("°F", state.temperatureUnit == "fahrenheit") { viewModel.setTemperatureUnit("fahrenheit") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Applies to the clock and weather chip on the home screen.",
            style = LeanTvType.Caption,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Prayer times",
                style = LeanTvType.TileLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ChoiceButton("On", state.showPrayerTimes) { viewModel.setShowPrayerTimes(true) }
            ChoiceButton("Off", !state.showPrayerTimes) { viewModel.setShowPrayerTimes(false) }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Shows prayer times under the Agenda on Home, with the adhan at prayer time.",
            style = LeanTvType.Caption,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Calculation method",
            style = LeanTvType.TileLabel,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(8.dp))
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            com.leantv.settings.PrayerMethod.entries.forEach { method ->
                ChoiceButton(
                    text = method.label,
                    selected = state.prayerMethod == method,
                ) { viewModel.setPrayerMethod(method) }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Asr calculation",
                style = LeanTvType.TileLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ChoiceButton("Shafi'i", state.asrCalculation == com.leantv.settings.AsrCalculation.SHAFI) {
                viewModel.setAsrCalculation(com.leantv.settings.AsrCalculation.SHAFI)
            }
            ChoiceButton("Hanafi", state.asrCalculation == com.leantv.settings.AsrCalculation.HANAFI) {
                viewModel.setAsrCalculation(com.leantv.settings.AsrCalculation.HANAFI)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Hijri adjustment",
                style = LeanTvType.TileLabel,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            listOf(-2, -1, 0, 1, 2).forEach { days ->
                ChoiceButton(
                    text = when {
                        days > 0 -> "+$days"
                        days < 0 -> "$days"
                        else -> "0"
                    },
                    selected = state.hijriAdjustment == days,
                ) { viewModel.setHijriAdjustmentDays(days) }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Method and Asr apply to the prayer times; adjustment shifts the displayed Hijri date by days.",
            style = LeanTvType.Caption,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Font",
            style = LeanTvType.TileLabel,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(8.dp))
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            com.leantv.ui.theme.LeanTvFonts.All.forEach { option ->
                ChoiceButton(
                    text = (if (state.fontId == option.id) "● " else "") + option.label,
                    selected = state.fontId == option.id,
                ) { viewModel.setFontId(option.id) }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SurfaceCard(title = "Theme") {
        Text(
            text = "Auto follows wallpaper and time of day. Pick a colour to lock it in.",
            style = LeanTvType.Body,
        )
        Spacer(modifier = Modifier.height(12.dp))
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            com.leantv.ui.theme.LeanTvThemes.All.forEach { option ->
                ThemeSwatch(
                    option = option,
                    selected = state.themeId == option.id,
                    onClick = { viewModel.setThemeId(option.id) },
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SurfaceCard(title = "Wallpaper") {
        Text(
            text = "Built-in HD scenes (from hdqwalls.com) that show through the glass cards " +
                "on the home screens. The wallpaper changes automatically every 10 minutes.",
            style = LeanTvType.Body,
        )
        Spacer(modifier = Modifier.height(12.dp))
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            com.leantv.ui.theme.LeanTvWallpapers.All.forEach { (id, label) ->
                ChoiceButton(
                    text = (if (state.wallpaperId == id) "● " else "") + label,
                    selected = state.wallpaperId == id,
                ) { viewModel.setWallpaperId(id) }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SurfaceCard(title = "Weather") {
        Text(
            text = "Location is detected automatically from your internet connection. " +
                "No GPS permission and no manual coordinates are needed.",
            style = LeanTvType.Body,
        )
        Spacer(modifier = Modifier.height(12.dp))
        TvFocusable(
            onClick = { weatherViewModel.refresh(force = true) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Refresh weather now",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SurfaceCard(title = "Hidden apps (${state.hidden.size})") {
        if (state.hidden.isEmpty()) {
            Text(text = "No apps are hidden.", style = LeanTvType.Body)
        } else {
            state.hidden.forEach { packageName ->
                TvFocusable(
                    onClick = { viewModel.toggleHidden(packageName) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = labels[packageName]?.label ?: packageName,
                        style = LeanTvType.TileLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "Select an app to show it again.", style = LeanTvType.Caption)
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SurfaceCard(title = "App update") {
        InfoRow("Current version", com.leantv.BuildConfig.VERSION_NAME)
        Spacer(modifier = Modifier.height(12.dp))
        TvFocusable(
            onClick = { viewModel.checkForUpdates() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (state.isCheckingForUpdate) "Checking…" else "Check for updates",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        // The available-update block below already announces the version;
        // hide the raw status line then to avoid repeating it.
        if (state.updateAvailable == null) {
            state.updateStatus?.let { status ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = status, style = LeanTvType.Caption)
            }
        }
        state.updateAvailable?.let { update ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Version ${update.versionName} is available" +
                    if (update.sizeBytes > 0) {
                        " (${com.leantv.optimiser.formatBytes(update.sizeBytes)})"
                    } else {
                        ""
                    } + ".",
                style = LeanTvType.Body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TvFocusable(
                onClick = { viewModel.downloadAndInstallUpdate() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                val percent = state.updateDownloadPercent
                Text(
                    text = when {
                        percent == null -> "Download & install"
                        percent >= 0 -> "Downloading… $percent%"
                        else -> "Downloading…"
                    },
                    style = LeanTvType.TileLabel,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SurfaceCard(title = "About") {
        val versionName = remember(context) {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull()
        }
        InfoRow("Version", versionName ?: "Unknown")
        InfoRow("Preferences", "Stored locally on this TV")
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "No ads. No recommendations. No analytics. Network is used only for weather " +
                "(Open-Meteo), public holidays (Nager.Date) and checking for app updates (GitHub).",
            style = LeanTvType.Caption,
        )
    }
}

@Composable
private fun ChoiceButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalLeanTvAccent.current
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.padding(start = 6.dp),
        containerColor = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
        focusedContainerColor = accent.copy(alpha = 0.3f),
    ) {
        Text(
            text = text,
            style = LeanTvType.TileLabel.copy(
                color = if (selected) accent else LeanTvColors.TextSecondary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ThemeSwatch(
    option: com.leantv.ui.theme.ThemeOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = LocalLeanTvAccent.current
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        containerColor = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
        focusedContainerColor = accent.copy(alpha = 0.3f),
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            if (option.color != null) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(option.color)
                        .border(
                            1.dp,
                            if (selected) Color.White else LeanTvColors.Border,
                            androidx.compose.foundation.shape.CircleShape,
                        ),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = (if (selected) "● " else "") + option.label,
                style = LeanTvType.TileLabel.copy(
                    color = if (selected) accent else LeanTvColors.TextSecondary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun openHomeSettings(context: Context) {
    val candidates = listOf(
        Intent("android.settings.HOME_SETTINGS"),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        },
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (e: ActivityNotFoundException) {
            Log.w("LeanTV", "Home settings intent unavailable", e)
        } catch (e: Exception) {
            Log.w("LeanTV", "Cannot open Home settings", e)
        }
    }
}
