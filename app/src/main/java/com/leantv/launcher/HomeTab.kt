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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leantv.calendar.CalendarViewModel
import com.leantv.navigation.MainTab
import com.leantv.settings.SettingsUiState
import com.leantv.system.TvSettingsIntents
import com.leantv.ui.components.SectionHeader
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.weather.WeatherUiState
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Time-of-day greeting for the Home weather card. Pure — unit-testable. */
internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
fun HomeTab(
    viewModel: LauncherViewModel,
    settingsState: SettingsUiState,
    weatherState: WeatherUiState,
    onRefreshWeather: () -> Unit,
    onTabChange: (MainTab) -> Unit,
    entryFocusRequester: FocusRequester? = null,
) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val calendarViewModel: CalendarViewModel = viewModel()
    val calendarState by calendarViewModel.ui.collectAsStateWithLifecycle()
    val prayerViewModel: com.leantv.calendar.PrayerViewModel = viewModel()
    val prayerState by prayerViewModel.ui.collectAsStateWithLifecycle()
    // Back stops a playing adhan instead of leaving Home.
    androidx.activity.compose.BackHandler(enabled = prayerState.isAdhanPlaying) {
        prayerViewModel.stopAdhan()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { calendarViewModel.refresh() }
    androidx.compose.runtime.LaunchedEffect(Unit) { calendarViewModel.refresh() }
    val tileRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var lastFocusedPackage by remember { mutableStateOf<String?>(null) }
    fun tileRequester(pkg: String): FocusRequester =
        tileRequesters.getOrPut(pkg) { FocusRequester() }
    val addAppsRequester = remember { FocusRequester() }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            // Sleep until the next minute boundary so the clock never
            // sits up to a minute stale (a flat 60s delay drifts).
            val next = LocalDateTime.now().plusMinutes(1).withSecond(0).withNano(0)
            delay(
                java.time.Duration.between(LocalDateTime.now(), next).toMillis()
                    .coerceAtLeast(1_000L),
            )
            now = LocalDateTime.now()
        }
    }
    val greeting = greetingForHour(now.hour)
    val timePattern = if (settingsState.timeFormat == "24h") "EEEE · HH:mm" else "EEEE · h:mm a"
    val dateText = DateTimeFormatter.ofPattern(timePattern, Locale.getDefault()).format(now)
    val temp = weatherState.temperatureC?.let {
        if (settingsState.temperatureUnit == "fahrenheit") "${(it * 9f / 5f + 32).toInt()}°F"
        else "${it.toInt()}°C"
    }

    val favoriteApps = remember(apps, favorites) { apps.filter { it.packageName in favorites } }

    LaunchedEffect(favoriteApps.map { it.packageName }) {
        // Skip cold start (nothing focused yet) so TopBar keeps initial focus.
        val pkg = lastFocusedPackage ?: return@LaunchedEffect
        // Removing the focused tile (menu/long-press) disposes its node.
        // Restoration must survive the menu dialog's exit animation and
        // the row re-layout, both of which can outlast a few frames —
        // failing here leaves NO focused node and the D-pad looks frozen.
        // Retry over ~1s, walking the fallback chain each attempt.
        val targets = listOfNotNull(
            if (favoriteApps.any { it.packageName == pkg }) tileRequesters[pkg] else null,
            favoriteApps.firstOrNull()?.packageName?.let { tileRequesters[it] },
            addAppsRequester,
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
            delay(60)
        }
        // Last resort: the entry target (Add apps) even if it reports false.
        try {
            entryFocusRequester?.requestFocus() ?: addAppsRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    // Mood tint over the *real* system wallpaper (user photo).
    // Keep alpha low so the photo shows through; glass cards float on top.
    val wallpaper = remember(now, weatherState.temperatureC, weatherState.description) {
        val today = weatherState.daily.firstOrNull()
        com.leantv.ui.theme.WeatherWallpaper.colorsFor(
            hour = now.hour,
            minute = now.minute,
            weatherCode = weatherState.hourly.firstOrNull()?.weatherCode
                ?: today?.weatherCode ?: -1,
            sunriseIso = today?.sunriseIso,
            sunsetIso = today?.sunsetIso,
        ).map { it.copy(alpha = 0.34f) }
    }

    // Always land at the top of Home: entry focus used to sit on the
    // below-fold "Add apps" button, auto-scrolling the page so the
    // Agenda/weather tops were clipped until the user pressed UP.
    val scrollState = rememberScrollState()
    LaunchedEffect(Unit) { scrollState.scrollTo(0) }

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(wallpaper)),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(20.dp),
        ) {
        if (!remember { isLeanTvDefault(context) }) {
            DefaultLauncherCard()
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Glass top: weather (left) + agenda (right).
        // Left: weather. Right column: Agenda on top, prayer times below
        // it. Weather card stretches to the right column's measured height.
        var rightColumnHeight by remember { mutableStateOf(340.dp) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.leantv.ui.components.GlassCard(
                // Stretch to the right column, but never below the weather
                // card's natural content height (clips temp/graph otherwise).
                modifier = Modifier.weight(1.4f).height(maxOf(rightColumnHeight, 320.dp)),
            ) {
                WeatherCard(
                    greeting = greeting,
                    dateText = dateText,
                    temp = temp,
                    city = weatherState.city,
                    description = weatherState.description,
                    isLoading = weatherState.isLoading,
                    hourly = weatherState.hourly,
                    sunriseIso = weatherState.daily.firstOrNull()?.sunriseIso,
                    sunsetIso = weatherState.daily.firstOrNull()?.sunsetIso,
                    temperatureUnit = settingsState.temperatureUnit,
                    humidityPercent = weatherState.humidityPercent,
                    windKmh = weatherState.windKmh,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        rightColumnHeight = with(density) { coords.size.height.toDp() }
                    },
            ) {
                com.leantv.ui.components.GlassCard(modifier = Modifier.fillMaxWidth()) {
                    WeekCard(
                        calendarState = calendarState,
                        onAllowCalendar = {
                            permissionLauncher.launch(
                                arrayOf(
                                    android.Manifest.permission.READ_CALENDAR,
                                    android.Manifest.permission.GET_ACCOUNTS,
                                ),
                            )
                        },
                        onAddAccount = { TvSettingsIntents.addAccount(context) },
                        onRefreshCalendar = { calendarViewModel.refresh() },
                        entryFocusRequester = entryFocusRequester,
                    )
                }
                if (settingsState.showPrayerTimes) {
                    Spacer(modifier = Modifier.height(12.dp))
                    com.leantv.ui.components.GlassCard(modifier = Modifier.fillMaxWidth()) {
                        PrayerCard(
                            state = prayerState,
                            is24Hour = settingsState.timeFormat == "24h",
                            onRefresh = { prayerViewModel.refresh() },
                            onStopAdhan = { prayerViewModel.stopAdhan() },
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(text = "Favourites", modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(12.dp))
            TvFocusable(
                onClick = { onTabChange(MainTab.APPS) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.focusRequester(addAppsRequester),
            ) {
                Text(
                    text = "Add apps →",
                    style = LeanTvType.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (apps.isEmpty() && favoriteApps.isEmpty()) {
            Text(text = "No apps found.", style = LeanTvType.Body)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(favoriteApps, key = { it.packageName }) { app ->
                    AppTile(
                        app = app,
                        icon = rememberAppIcon(app.packageName),
                        banner = rememberAppBanner(app.packageName),
                        isFavorite = true,
                        // Favourites launch directly on OK. Favourite
                        // management (add/remove/app info) lives in the
                        // Apps tab menu — holding OK here used to remove
                        // the tile and pop that menu on the next app.
                        onLaunch = { viewModel.launch(app) },
                        onToggleFavorite = {},
                        showFavouriteBadge = false,
                        iconFocusRequester = tileRequester(app.packageName),
                        onFocused = { lastFocusedPackage = app.packageName },
                    )
                }
                // System dock — always present, like the mockup's last tiles.
                item(key = "sys_tv_settings") {
                    DockTile(
                        label = "TV settings",
                        icon = Icons.Outlined.Tv,
                        containerColor = androidx.compose.ui.graphics.Color(0xFF2D9CDB),
                        onClick = { TvSettingsIntents.settings(context) },
                    )
                }
                item(key = "sys_launcher_settings") {
                    DockTile(
                        label = "Launcher settings",
                        icon = Icons.Outlined.Settings,
                        containerColor = androidx.compose.ui.graphics.Color(0xFF9B51E0),
                        onClick = { onTabChange(MainTab.SETTINGS) },
                    )
                }
            }
            if (favoriteApps.isEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Nothing pinned. Press OK on any app in All apps, then Add to Favourites.",
                    style = LeanTvType.Caption,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (temp == null && !weatherState.isLoading && weatherState.message != null) {
            Text(text = weatherState.message, style = LeanTvType.Caption)
        }
        }
    }
}

@Composable
private fun DefaultLauncherCard() {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Text(
            text = "Not default home. ",
            style = LeanTvType.Body,
            modifier = Modifier.weight(1f),
        )
        TvFocusable(onClick = { openHomeSettings(context) }, shape = RoundedCornerShape(999.dp)) {
            androidx.compose.material3.Text(
                text = "Set up",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

private fun fmtTemp(c: Float, unit: String): String =
    if (unit == "fahrenheit") "${(c * 9f / 5f + 32).toInt()}°" else "${c.toInt()}°"

@Composable
private fun WeatherCard(
    greeting: String,
    dateText: String,
    temp: String?,
    city: String?,
    description: String?,
    isLoading: Boolean,
    hourly: List<com.leantv.weather.HourlyPoint>,
    sunriseIso: String?,
    sunsetIso: String?,
    temperatureUnit: String,
    humidityPercent: Int? = null,
    windKmh: Float? = null,
    modifier: Modifier = Modifier,
) {
    // Glass wrapper is applied by caller. Weekly forecast removed —
    // hourly graph + sunrise/sunset only, per request.
    Column(modifier = modifier) {
        Text(text = dateText, style = LeanTvType.Caption, maxLines = 1)
        Text(text = greeting, style = LeanTvType.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = temp ?: if (isLoading) "…" else "--",
                style = LeanTvType.Metric.copy(fontSize = androidx.compose.ui.unit.TextUnit(40f, androidx.compose.ui.unit.TextUnitType.Sp)),
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(text = description ?: "", style = LeanTvType.Body, maxLines = 1)
                if (city != null) Text(text = city, style = LeanTvType.Caption, maxLines = 1)
            }
        }
        // Humidity / wind, like the reference mockup's weather block.
        if (humidityPercent != null || windKmh != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (humidityPercent != null) {
                    Text(text = "Humidity", style = LeanTvType.Caption, maxLines = 1)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "$humidityPercent%", style = LeanTvType.Body, maxLines = 1)
                }
                Spacer(modifier = Modifier.width(16.dp))
                if (windKmh != null) {
                    Text(text = "Wind", style = LeanTvType.Caption, maxLines = 1)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "${windKmh.toInt()} km/h", style = LeanTvType.Body, maxLines = 1)
                }
            }
        }
        // Sunrise / sunset as plain text.
        if (sunriseIso != null || sunsetIso != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (sunriseIso != null) {
                    Text(text = "Sunrise ${sunriseIso.substringAfter("T").take(5)}", style = LeanTvType.Body, maxLines = 1)
                    Spacer(modifier = Modifier.width(16.dp))
                }
                if (sunsetIso != null) {
                    Text(text = "Sunset ${sunsetIso.substringAfter("T").take(5)}", style = LeanTvType.Body, maxLines = 1)
                }
            }
        }
        if (hourly.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            HourlyGraph(hourly = hourly, unit = temperatureUnit, modifier = Modifier.fillMaxWidth().height(48.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                hourly.take(8).forEach { h ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = h.timeIso.substringAfter("T").take(5),
                            style = LeanTvType.Caption,
                            maxLines = 1,
                        )
                        Text(text = fmtTemp(h.temperatureC, temperatureUnit), style = LeanTvType.Caption, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerCard(
    state: com.leantv.calendar.PrayerUiState,
    is24Hour: Boolean,
    onRefresh: () -> Unit,
    onStopAdhan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = com.leantv.ui.theme.LocalLeanTvAccent.current
    val format = java.time.format.DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a")
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Prayer times", style = LeanTvType.CardTitle, modifier = Modifier.weight(1f), maxLines = 1)
            if (state.isAdhanPlaying) {
                TvFocusable(
                    onClick = onStopAdhan,
                    shape = RoundedCornerShape(999.dp),
                    containerColor = accent.copy(alpha = 0.25f),
                    focusedContainerColor = accent.copy(alpha = 0.4f),
                ) {
                    Text(
                        text = "Stop adhan",
                        style = LeanTvType.Caption,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            } else {
                TvFocusable(onClick = onRefresh, shape = RoundedCornerShape(999.dp)) {
                    Text(text = "Refresh", style = LeanTvType.Caption, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }
        state.hijriDate?.let { hijri ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = hijri,
                style = LeanTvType.Caption,
                color = LeanTvColors.TextSecondary,
                maxLines = 1,
            )
        }
        val subtitle = when {
            state.isAdhanPlaying -> "Adhan: ${state.playingPrayer ?: ""}"
            state.nextLabel != null -> state.nextLabel
            else -> null
        }
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = LeanTvType.Caption.copy(color = accent),
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (state.times.isEmpty()) {
            Text(
                text = when {
                    state.isLoading -> "Loading prayer times…"
                    state.loaded -> "Prayer times unavailable (needs internet)"
                    else -> ""
                },
                style = LeanTvType.Body,
            )
        } else {
            // Narrow right-hand column: two prayer cells per row.
            state.times.chunked(2).forEachIndexed { rowIndex, pair ->
                if (rowIndex > 0) Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { prayer ->
                        val index = state.times.indexOf(prayer)
                        val isNext = index == state.nextIndex
                        val isPast = state.nextIndex >= 0 && index < state.nextIndex
                        val nameColor = when {
                            isNext -> accent
                            isPast -> LeanTvColors.TextSecondary.copy(alpha = 0.55f)
                            else -> LeanTvColors.TextPrimary
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(text = prayer.name, style = LeanTvType.Caption, color = nameColor, maxLines = 1)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = format.format(prayer.time),
                                style = LeanTvType.TileLabel,
                                color = if (isPast) {
                                    LeanTvColors.TextSecondary.copy(alpha = 0.55f)
                                } else {
                                    LeanTvColors.TextPrimary
                                },
                                maxLines = 1,
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekCard(
    calendarState: com.leantv.calendar.CalendarUiState,
    onAllowCalendar: () -> Unit,
    onAddAccount: () -> Unit,
    onRefreshCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    entryFocusRequester: FocusRequester? = null,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Agenda", style = LeanTvType.CardTitle, modifier = Modifier.weight(1f), maxLines = 1)
            TvFocusable(
                onClick = onRefreshCalendar,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.then(
                    if (entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester)
                    else Modifier,
                ),
            ) {
                Text(text = "Refresh", style = LeanTvType.Caption, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        if (calendarState.events.isEmpty() && !calendarState.hasPermission) {
            Text(text = "Calendar locked. Allow access, then add your Google account on the TV.", style = LeanTvType.Body)
            Spacer(modifier = Modifier.height(8.dp))
            TvFocusable(onClick = onAllowCalendar, shape = RoundedCornerShape(999.dp)) {
                Text(text = "Allow calendar", style = LeanTvType.TileLabel, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TvFocusable(onClick = onAddAccount, shape = RoundedCornerShape(999.dp)) {
                Text(text = "Add Google account", style = LeanTvType.TileLabel, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        } else if (calendarState.events.isEmpty() && calendarState.loaded) {
            Text(
                text = if (!calendarState.hasCalendars) {
                    "No calendars synced yet. Press Refresh to sync."
                } else {
                    "No upcoming events in the next two weeks."
                },
                style = LeanTvType.Body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TvFocusable(onClick = onAddAccount, shape = RoundedCornerShape(999.dp)) {
                Text(text = "Add Google account", style = LeanTvType.TileLabel, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        } else {
            calendarState.events.take(5).forEach { e ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = try {
                            // All-day events (holidays) have no time: show the
                            // weekday + date instead of a misleading 00:00/03:00.
                            val pattern = if (e.isAllDay) "EEE dd MMM" else "EEE HH:mm"
                            java.time.format.DateTimeFormatter.ofPattern(pattern)
                                .format(java.time.Instant.ofEpochMilli(e.startMillis).atZone(java.time.ZoneId.systemDefault()))
                        } catch (_: Exception) {
                            ""
                        },
                        style = LeanTvType.Caption,
                        modifier = Modifier.width(86.dp),
                        maxLines = 1,
                    )
                    Text(
                        text = if (e.isHoliday) "${e.title} · Holiday" else e.title,
                        style = LeanTvType.Body,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Holidays come from the built-in API even when account sync is
            // off/broken; if no provider events arrived, say so explicitly
            // instead of looking like Refresh does nothing.
            if (!calendarState.hasPersonalEvents &&
                calendarState.events.any { it.isHoliday }
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Only public holidays shown — personal events aren't syncing yet. " +
                        "Enable Calendar sync for your Google account in system Settings.",
                    style = LeanTvType.Caption,
                )
            }
        }
    }
}

@Composable
private fun DockTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    containerColor: androidx.compose.ui.graphics.Color = LeanTvColors.Surface,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(112.dp)) {
        TvFocusable(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.width(112.dp).height(64.dp),
            containerColor = containerColor,
            focusedContainerColor = androidx.compose.ui.graphics.lerp(
                containerColor, androidx.compose.ui.graphics.Color.White, 0.18f,
            ),
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = LeanTvColors.TextPrimary, modifier = Modifier.size(32.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, style = LeanTvType.TileLabel, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun HourlyGraph(
    hourly: List<com.leantv.weather.HourlyPoint>,
    unit: String,
    modifier: Modifier = Modifier,
) {
    val pts = hourly.take(8).map { it.temperatureC }
    if (pts.size < 2) return
    val min = pts.minOrNull() ?: return
    val max = pts.maxOrNull() ?: return
    val range = (max - min).coerceAtLeast(0.5f)
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stepX = w / (pts.size - 1).coerceAtLeast(1)
        val dotR = 3.dp.toPx()
        var prev: androidx.compose.ui.geometry.Offset? = null
        pts.forEachIndexed { i, t ->
            val x = i * stepX
            val y = h - ((t - min) / range * (h - dotR * 2) + dotR)
            val cur = androidx.compose.ui.geometry.Offset(x, y)
            drawCircle(com.leantv.ui.theme.LeanTvColors.TextSecondary, dotR / 2, cur)
            prev?.let {
                drawLine(
                    com.leantv.ui.theme.LeanTvColors.TextSecondary,
                    it,
                    cur,
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
            prev = cur
        }
    }
}

private fun isLeanTvDefault(context: android.content.Context): Boolean {
    return try {
        val home = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(
            home,
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY,
        )
        resolved?.activityInfo?.packageName == context.packageName
    } catch (_: Exception) {
        true
    }
}

private fun openHomeSettings(context: android.content.Context) {
    val candidates = listOf(
        android.content.Intent("android.settings.HOME_SETTINGS"),
        android.content.Intent(android.provider.Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        try {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: Exception) {
        }
    }
}
