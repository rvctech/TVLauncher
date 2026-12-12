package com.leantv.launcher

import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leantv.navigation.MainTab
import com.leantv.settings.SettingsContent
import com.leantv.settings.SettingsViewModel
import com.leantv.ui.components.AmbientBackground
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.weather.WeatherViewModel

private const val WALLPAPER_ROTATE_MS = 600_000L // 10 minutes

@Composable
fun MainScreen(
    viewModel: LauncherViewModel,
    settingsViewModel: SettingsViewModel,
    weatherViewModel: WeatherViewModel,
    optimiserViewModel: com.leantv.optimiser.OptimiserViewModel,
    currentTab: MainTab,
    resumeTick: Int = 0,
    onTabChange: (MainTab) -> Unit,
    onOpenCpu: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenOptimiser: () -> Unit,
) {
    val settingsState by settingsViewModel.ui.collectAsStateWithLifecycle()
    val weatherState by weatherViewModel.ui.collectAsStateWithLifecycle()
    val optimiserState by optimiserViewModel.ui.collectAsStateWithLifecycle()

    // Auto-rotate the wallpaper through the built-in scenes. Keyed on the
    // current wallpaper: selecting one (here or in Settings) restarts the
    // timer, so a manual choice stands for a full interval.
    LaunchedEffect(settingsState.wallpaperId) {
        kotlinx.coroutines.delay(WALLPAPER_ROTATE_MS)
        val ids = com.leantv.ui.theme.LeanTvWallpapers.All.map { it.first }
        val current = ids.indexOf(settingsState.wallpaperId).takeIf { it >= 0 } ?: 0
        settingsViewModel.setWallpaperId(ids[(current + 1) % ids.size])
    }

    val tabRequesters = remember { MainTab.entries.associateWith { FocusRequester() } }
    val contentRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(resumeTick, currentTab) {
        repeat(3) {
            withFrameNanos { }
            try {
                if (contentRequester.requestFocus()) return@LaunchedEffect
            } catch (_: Exception) {
            }
            try {
                tabRequesters[currentTab]?.requestFocus()
                return@LaunchedEffect
            } catch (_: Exception) {
            }
        }
    }

    // Focus watchdog: if no node holds focus for over ~2 seconds (lost via
    // dialog dismissal, tile disposal, cold-start races), re-anchor to
    // the current tab pill so the D-pad never appears frozen. Dialog and
    // text-field focus counts via FocusTracker, so this won't fight them.
    // Sustained-zero requirement + tab-pill-only target: transient zero
    // counts during recomposition (e.g. while a check-for-updates result
    // lays out) must not steal focus or scroll the page to the top.
    LaunchedEffect(currentTab) {
        var zeroTicks = 0
        while (true) {
            kotlinx.coroutines.delay(1_000)
            if (com.leantv.ui.components.FocusTracker.focusedCount <= 0) {
                zeroTicks++
                if (zeroTicks >= 2) {
                    try {
                        tabRequesters[currentTab]?.requestFocus()
                    } catch (_: Exception) {
                    }
                }
            } else {
                zeroTicks = 0
            }
        }
    }

    AmbientBackground(wallpaperId = settingsState.wallpaperId) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                currentTab = currentTab,
                resumeTick = resumeTick,
                onTabChange = onTabChange,
                focusRequesters = tabRequesters,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onPreviewKeyEvent { event ->
                        val native = event.nativeKeyEvent
                        if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                        // Focus lost entirely (no node focused): any D-pad
                        // press re-anchors to the tab pill / entry target
                        // instead of looking frozen. Preview handlers still
                        // receive keys in this state (verified on device).
                        if (com.leantv.ui.components.FocusTracker.focusedCount <= 0) {
                            val directional = native.keyCode in intArrayOf(
                                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                            )
                            if (!directional) return@onPreviewKeyEvent false
                            try {
                                tabRequesters[currentTab]?.requestFocus()
                            } catch (_: Exception) {
                            }
                            try {
                                contentRequester.requestFocus()
                            } catch (_: Exception) {
                            }
                            return@onPreviewKeyEvent true
                        }
                        if (native.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                            val moved = try {
                                focusManager.moveFocus(FocusDirection.Up)
                            } catch (_: Exception) {
                                false
                            }
                            if (!moved) {
                                try {
                                    tabRequesters[currentTab]?.requestFocus()
                                } catch (_: Exception) {
                                }
                            }
                            true
                        } else {
                            false
                        }
                    },
            ) {
                when (currentTab) {
                    MainTab.HOME -> HomeTab(
                        viewModel = viewModel,
                        settingsState = settingsState,
                        weatherState = weatherState,
                        onRefreshWeather = { weatherViewModel.refresh(force = true) },
                        onTabChange = onTabChange,
                        entryFocusRequester = contentRequester,
                    )

                    MainTab.APPS -> AppsTab(
                        viewModel = viewModel,
                        entryFocusRequester = contentRequester,
                    )

                    MainTab.SYSTEM -> SystemTab(
                        optimiserState = optimiserState,
                        onRefreshSystem = { optimiserViewModel.refresh() },
                        onOpenCpu = onOpenCpu,
                        onOpenMemory = onOpenMemory,
                        onOpenAppManager = onOpenAppManager,
                        onOpenOptimiser = onOpenOptimiser,
                        entryFocusRequester = contentRequester,
                    )

                    MainTab.SETTINGS -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    ) {
                        SettingsContent(
                            viewModel = settingsViewModel,
                            weatherViewModel = weatherViewModel,
                            entryFocusRequester = contentRequester,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    currentTab: MainTab,
    resumeTick: Int = 0,
    onTabChange: (MainTab) -> Unit,
    focusRequesters: Map<MainTab, FocusRequester>,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(currentTab, resumeTick) {
        // Window focus lags behind composition on cold start / return.
        // Delay then retry so initial focus is always visible.
        kotlinx.coroutines.delay(300)
        repeat(5) {
            withFrameNanos { }
            try {
                focusRequesters[currentTab]?.requestFocus()
                return@LaunchedEffect
            } catch (_: Exception) {
            }
        }
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "LeanTV",
            style = LeanTvType.Title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(20.dp))
        // No Settings pill: Settings is opened from the Launcher settings
        // tile in the Favourites row (keeps the top bar to the 3 main tabs).
        MainTab.entries.filter { it != MainTab.SETTINGS }.forEach { tab ->
            val selected = tab == currentTab
            TvFocusable(
                onClick = { onTabChange(tab) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .height(40.dp)
                    .focusRequester(focusRequesters[tab]!!),
                containerColor = if (selected) LeanTvColors.SurfaceRaised else LeanTvColors.Surface,
            ) {
                Text(
                    text = tab.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = if (selected) LeanTvType.TileLabel else LeanTvType.Body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}
