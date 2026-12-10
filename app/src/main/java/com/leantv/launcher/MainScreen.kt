package com.leantv.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.view.KeyEvent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.leantv.ui.theme.LocalLeanTvAccent
import com.leantv.weather.WeatherViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    viewModel: LauncherViewModel,
    settingsViewModel: SettingsViewModel,
    weatherViewModel: WeatherViewModel,
    currentTab: MainTab,
    onTabChange: (MainTab) -> Unit,
    onOpenCpu: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenOptimiser: () -> Unit,
) {
    val settingsState by settingsViewModel.ui.collectAsStateWithLifecycle()
    val weatherState by weatherViewModel.ui.collectAsStateWithLifecycle()

    // Compose's geometric focus search cannot reliably bridge the gap between
    // the vertical rail and the content (and the app row is far to the right),
    // so move between the two areas explicitly.
    val railFocusRequesters = remember { MainTab.entries.associateWith { FocusRequester() } }
    val contentFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    fun requestFocusSafely(requester: FocusRequester?, label: String) {
        if (requester == null) return
        try {
            requester.requestFocus()
        } catch (e: Exception) {
            android.util.Log.w("LeanTV", "Could not focus $label", e)
        }
    }

    fun focusContent() {
        try {
            contentFocusRequester.requestFocus()
        } catch (e: Exception) {
            android.util.Log.w("LeanTV", "Could not focus content entry", e)
            focusManager.moveFocus(FocusDirection.Right)
        }
    }

    AmbientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    // LEFT always works: move within the content first, then fall
                    // back to the rail when there is nothing further left.
                    if (native.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                        val moved = focusManager.moveFocus(FocusDirection.Left)
                        if (!moved) requestFocusSafely(railFocusRequesters[currentTab], "rail")
                        true
                    } else {
                        false
                    }
                },
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
                currentTab = currentTab,
                onTabChange = onTabChange,
                focusRequesters = railFocusRequesters,
                onRequestContentFocus = { focusContent() },
                modifier = Modifier.width(200.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, LeanTvColors.Border, Color.Transparent),
                        ),
                    ),
            )
            Box(modifier = Modifier.weight(1f).fillMaxHeight().focusRestorer()) {
                when (currentTab) {
                    MainTab.HOME -> HomeTab(
                        viewModel = viewModel,
                        settingsState = settingsState,
                        weatherState = weatherState,
                        onRefreshWeather = { weatherViewModel.refresh(force = true) },
                        onTabChange = onTabChange,
                        onOpenCpu = onOpenCpu,
                        onOpenMemory = onOpenMemory,
                        onOpenAppManager = onOpenAppManager,
                        onOpenOptimiser = onOpenOptimiser,
                        entryFocusRequester = contentFocusRequester,
                    )

                    MainTab.APPS -> AppsTab(
                        viewModel = viewModel,
                        entryFocusRequester = contentFocusRequester,
                    )

                    MainTab.SYSTEM -> SystemTab(
                        onOpenCpu = onOpenCpu,
                        onOpenMemory = onOpenMemory,
                        onOpenAppManager = onOpenAppManager,
                        onOpenOptimiser = onOpenOptimiser,
                        entryFocusRequester = contentFocusRequester,
                    )

                    MainTab.SETTINGS -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 32.dp, vertical = 24.dp),
                    ) {
                        SettingsContent(
                            viewModel = settingsViewModel,
                            weatherViewModel = weatherViewModel,
                            entryFocusRequester = contentFocusRequester,
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun NavigationRail(
    currentTab: MainTab,
    onTabChange: (MainTab) -> Unit,
    focusRequesters: Map<MainTab, FocusRequester>,
    onRequestContentFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalLeanTvAccent.current
    // Give the remote a starting point once the rail has actually been laid
    // out. Do this exactly once per tab change: re-requesting focus from a
    // layout callback steals focus back from the content on every frame.
    LaunchedEffect(currentTab) {
        repeat(3) {
            withFrameNanos { }
            try {
                focusRequesters[currentTab]?.requestFocus()
                return@LaunchedEffect
            } catch (e: Exception) {
                android.util.Log.w("LeanTV", "Could not focus rail item", e)
            }
        }
    }
    val items: List<Triple<MainTab, ImageVector, String>> = listOf(
        Triple(MainTab.HOME, Icons.Filled.Home, "Home"),
        Triple(MainTab.APPS, Icons.Filled.Apps, "Apps"),
        Triple(MainTab.SYSTEM, Icons.Filled.Memory, "System"),
        Triple(MainTab.SETTINGS, Icons.Filled.Settings, "Settings"),
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(
                        LeanTvColors.Surface.copy(alpha = 0.92f),
                        LeanTvColors.Background.copy(alpha = 0.86f),
                    ),
                ),
            )
            .padding(horizontal = 12.dp, vertical = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(15.dp))
                .background(accent.copy(alpha = 0.16f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Tv,
                contentDescription = "LeanTV",
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "LeanTV", style = LeanTvType.Caption)
        Spacer(modifier = Modifier.height(28.dp))

        items.forEach { (tab, icon, label) ->
            val selected = tab == currentTab
            TvFocusable(
                onClick = { onTabChange(tab) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .focusRequester(focusRequesters[tab]!!)
                    // Handle RIGHT on the focused rail item itself. Geometric
                    // focus search cannot find the content from the rail, so the
                    // remote would otherwise appear stuck on the menu.
                    .onPreviewKeyEvent { event ->
                        if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                        ) {
                            onRequestContentFocus()
                            true
                        } else {
                            false
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                containerColor = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                focusedContainerColor = accent.copy(alpha = 0.26f),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(width = 3.dp, height = 26.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    } else {
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) accent else LeanTvColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = label,
                        style = LeanTvType.TileLabel.copy(
                            color = if (selected) LeanTvColors.TextPrimary else LeanTvColors.TextSecondary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.weight(1f))
        Text(text = "v${com.leantv.BuildConfig.VERSION_NAME}", style = LeanTvType.Caption)
    }
}
