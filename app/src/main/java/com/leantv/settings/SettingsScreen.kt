package com.leantv.settings

import androidx.compose.runtime.Composable
import com.leantv.ui.components.ScreenScaffold
import com.leantv.weather.WeatherViewModel

/** Standalone Settings screen used from detail flows. */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    weatherViewModel: WeatherViewModel,
    onBack: () -> Unit,
) {
    ScreenScaffold(
        title = "Settings",
        subtitle = "LeanTV preferences",
        onBack = onBack,
    ) {
        SettingsContent(viewModel = viewModel, weatherViewModel = weatherViewModel)
    }
}
