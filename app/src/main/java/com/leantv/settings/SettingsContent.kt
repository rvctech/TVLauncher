package com.leantv.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val labels = remember(context) {
        PackageInventoryRepository(context).getInstalledPackages().associateBy { it.packageName }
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

    SurfaceCard(title = "Display") {
        Row(verticalAlignment = Alignment.CenterVertically) {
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

    SurfaceCard(title = "About") {
        InfoRow("Version", "1.0.0")
        InfoRow("Preferences", "Stored locally on this TV")
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "No ads. No recommendations. No analytics. Weather is the only network request, " +
                "made to Open-Meteo when needed.",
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
