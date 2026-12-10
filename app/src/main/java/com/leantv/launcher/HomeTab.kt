package com.leantv.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leantv.BuildConfig
import com.leantv.navigation.MainTab
import com.leantv.system.TvSettingsIntents
import com.leantv.settings.SettingsUiState
import com.leantv.settings.TemperatureUnit
import com.leantv.settings.TimeFormat
import com.leantv.weather.WeatherUiState
import com.leantv.ui.components.SectionHeader
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.ui.theme.LocalLeanTvAccent
import androidx.compose.ui.platform.LocalLocale
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Extracted so the greeting boundaries are unit-testable. */
internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

/**
 * Emits the current time, ticking once per minute aligned to the minute
 * boundary. Only [content] recomposes on each tick.
 */
@Composable
private fun MinuteClock(content: @Composable (LocalDateTime) -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            val msToNextMinute = (60L - now.second) * 1000L - now.nano / 1_000_000L + 50L
            delay(msToNextMinute.coerceIn(200L, 60_000L))
        }
    }
    content(now)
}

@Composable
fun HomeTab(
    viewModel: LauncherViewModel,
    settingsState: SettingsUiState,
    weatherState: WeatherUiState,
    onRefreshWeather: () -> Unit,
    onTabChange: (MainTab) -> Unit,
    onOpenCpu: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenOptimiser: () -> Unit,
    entryFocusRequester: FocusRequester? = null,
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val accent = LocalLeanTvAccent.current

    val temperatureLabel = weatherState.temperatureC?.let { celsius ->
        if (settingsState.temperatureUnit == TemperatureUnit.FAHRENHEIT) {
            "${(celsius * 9f / 5f + 32).toInt()}°F"
        } else {
            "${celsius.toInt()}°C"
        }
    } ?: weatherState.message

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        // Only the hero subtree recomposes when the minute ticks.
        val locale = LocalLocale.current.platformLocale
        MinuteClock { now ->
            val timePattern = if (settingsState.timeFormat == TimeFormat.HOUR_24) "EEEE · HH:mm" else "EEEE · h:mm a"
            HeroBanner(
                greeting = greetingForHour(now.hour),
                dateText = DateTimeFormatter
                    .ofPattern(timePattern, locale)
                    .format(now),
                accent = accent,
                temperatureLabel = temperatureLabel,
                description = weatherState.description,
                weatherCode = weatherState.weatherCode,
                onRefresh = onRefreshWeather,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        QuickConnections(entryFocusRequester = entryFocusRequester)
        Spacer(modifier = Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(
                text = "Your applications",
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            TvFocusable(
                onClick = { onTabChange(MainTab.APPS) },
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = "See all  →",
                    style = LeanTvType.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (apps.isEmpty()) {
            Text(text = "No launchable apps found.", style = LeanTvType.Body)
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            ) {
                items(apps.take(8), key = { it.packageName }) { app ->
                    AppTile(
                        app = app,
                        isFavorite = app.packageName in favorites,
                        onLaunch = { viewModel.launch(app) },
                        onToggleFavorite = { viewModel.toggleFavorite(app.packageName) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SectionHeader(text = "System overview")
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OverviewCard("CPU", "Usage monitor", Icons.Filled.Memory, accent, onOpenCpu)
                OverviewCard("App manager", "Installed apps", Icons.Filled.Apps, LeanTvColors.AccentTeal, onOpenAppManager)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OverviewCard("Memory", "RAM monitor", Icons.Filled.Storage, LeanTvColors.AccentPurple, onOpenMemory)
                OverviewCard("Optimiser", "System maintenance", Icons.Filled.Bolt, LeanTvColors.AccentOrange, onOpenOptimiser)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = "LeanTV ${BuildConfig.VERSION_NAME} · Fast. Simple. Yours.",
                style = LeanTvType.Caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickConnections(entryFocusRequester: FocusRequester? = null) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ConnectionChip(
            icon = Icons.Filled.Wifi,
            label = "Wi-Fi",
            modifier = Modifier
                .weight(1f)
                .then(if (entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester) else Modifier),
        ) { TvSettingsIntents.wifi(context) }
        ConnectionChip(Icons.Filled.Bluetooth, "Bluetooth", Modifier.weight(1f)) { TvSettingsIntents.bluetooth(context) }
        ConnectionChip(Icons.Filled.Tv, "HDMI / CEC", Modifier.weight(1f)) { TvSettingsIntents.hdmi(context) }
        ConnectionChip(Icons.Filled.Settings, "Settings", Modifier.weight(1f)) { TvSettingsIntents.settings(context) }
    }
}

@Composable
private fun ConnectionChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = LocalLeanTvAccent.current
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.height(38.dp),
        containerColor = LeanTvColors.Surface.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = LeanTvType.Caption.copy(color = LeanTvColors.TextPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OverviewCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    TvFocusable(
        onClick = onClick,
        focusColor = accent,
        modifier = Modifier
            .fillMaxWidth()
            .height(86.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = LeanTvType.CardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = LeanTvType.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = LeanTvColors.TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
