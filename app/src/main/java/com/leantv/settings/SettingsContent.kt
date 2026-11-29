package com.leantv.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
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
) {
    val context = LocalContext.current
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val labels = remember(context) {
        PackageInventoryRepository(context).getInstalledPackages().associateBy { it.packageName }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.clearWeatherLocation()
            weatherViewModel.refresh(force = true)
        } else {
            Toast.makeText(context, "Location denied. Enter coordinates manually.", Toast.LENGTH_SHORT).show()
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
            modifier = Modifier.fillMaxWidth(),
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
            Text(text = "Time format", style = LeanTvType.TileLabel, modifier = Modifier.weight(1f))
            ChoiceButton("12-hour", state.timeFormat == "12h") { viewModel.setTimeFormat("12h") }
            ChoiceButton("24-hour", state.timeFormat == "24h") { viewModel.setTimeFormat("24h") }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Temperature", style = LeanTvType.TileLabel, modifier = Modifier.weight(1f))
            ChoiceButton("°C", state.temperatureUnit == "celsius") { viewModel.setTemperatureUnit("celsius") }
            ChoiceButton("°F", state.temperatureUnit == "fahrenheit") { viewModel.setTemperatureUnit("fahrenheit") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Applies to the clock and weather chip on the home screen.", style = LeanTvType.Caption)
    }

    Spacer(modifier = Modifier.height(14.dp))

    var latInput by remember { mutableStateOf(state.weatherLat ?: "") }
    var lonInput by remember { mutableStateOf(state.weatherLon ?: "") }

    SurfaceCard(title = "Weather location") {
        Text(
            text = "Use the TV's location, or enter coordinates manually. Weather is fetched only " +
                "when the Home tab opens, then cached for 15 minutes.",
            style = LeanTvType.Body,
        )
        Spacer(modifier = Modifier.height(12.dp))
        TvFocusable(
            onClick = { permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (state.weatherLat == null) "Use device location" else "Use device location (replaces manual)",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = latInput,
            onValueChange = { latInput = it },
            label = { Text("Latitude") },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = lonInput,
            onValueChange = { lonInput = it },
            label = { Text("Longitude") },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TvFocusable(
                onClick = {
                    val lat = latInput.toDoubleOrNull()
                    val lon = lonInput.toDoubleOrNull()
                    if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        Toast.makeText(context, "Enter valid latitude and longitude", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.setWeatherLocation(latInput, lonInput)
                        weatherViewModel.refresh(force = true)
                    }
                },
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = "Save coordinates",
                    style = LeanTvType.TileLabel,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (state.weatherLat != null) {
                TvFocusable(
                    onClick = {
                        viewModel.clearWeatherLocation()
                        latInput = ""
                        lonInput = ""
                    },
                    shape = CircleShape,
                ) {
                    Text(
                        text = "Clear",
                        style = LeanTvType.Caption,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
        InfoRow("Location source", if (state.weatherLat == null) "Device / none" else "Manual coordinates")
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
