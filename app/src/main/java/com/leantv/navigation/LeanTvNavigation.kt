package com.leantv.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leantv.adb.AdbWorkflowGuide
import com.leantv.apps.AppManagerScreen
import com.leantv.apps.PackageDetailsScreen
import com.leantv.launcher.MainScreen
import com.leantv.launcher.LauncherViewModel
import com.leantv.optimiser.CpuMonitorScreen
import com.leantv.optimiser.MemoryMonitorScreen
import com.leantv.optimiser.OptimiserScreen
import com.leantv.optimiser.OptimiserViewModel
import com.leantv.settings.SettingsViewModel
import com.leantv.weather.WeatherViewModel

sealed interface Screen {
    data class Main(val tab: MainTab) : Screen
    data object Cpu : Screen
    data object Memory : Screen
    data object AppManager : Screen
    data object Optimiser : Screen
    data object AdbGuide : Screen
    data class PackageDetails(val packageName: String) : Screen
}

/**
 * Minimal back-stack navigation. Tabs replace the main screen instead of
 * stacking, so the back button always returns from a detail to its tab.
 */
@Composable
fun LeanTvNavigation() {
    val launcherViewModel: LauncherViewModel = viewModel()
    val optimiserViewModel: OptimiserViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val weatherViewModel: WeatherViewModel = viewModel()

    val backStack = remember { mutableStateListOf<Screen>(Screen.Main(MainTab.HOME)) }
    val current = backStack.last()

    fun openTab(tab: MainTab) {
        backStack.clear()
        backStack.add(Screen.Main(tab))
    }

    fun navigate(screen: Screen) {
        backStack.add(screen)
    }

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    BackHandler(enabled = backStack.size > 1) { goBack() }

    LaunchedEffect(current) {
        if (current is Screen.Main) {
            launcherViewModel.refresh()
            settingsViewModel.refresh()
            if (current.tab == MainTab.HOME) weatherViewModel.refresh()
        }
    }

    when (current) {
        is Screen.Main -> MainScreen(
            viewModel = launcherViewModel,
            settingsViewModel = settingsViewModel,
            weatherViewModel = weatherViewModel,
            currentTab = current.tab,
            onTabChange = { tab -> openTab(tab) },
            onOpenCpu = { navigate(Screen.Cpu) },
            onOpenMemory = { navigate(Screen.Memory) },
            onOpenAppManager = { navigate(Screen.AppManager) },
            onOpenOptimiser = { navigate(Screen.Optimiser) },
        )

        Screen.Cpu -> CpuMonitorScreen(
            viewModel = optimiserViewModel,
            onBack = { goBack() },
        )

        Screen.Memory -> MemoryMonitorScreen(
            viewModel = optimiserViewModel,
            onBack = { goBack() },
        )

        Screen.AppManager -> AppManagerScreen(
            onBack = { goBack() },
            onOpenDetails = { packageName -> navigate(Screen.PackageDetails(packageName)) },
        )

        Screen.Optimiser -> OptimiserScreen(
            viewModel = optimiserViewModel,
            onBack = { goBack() },
            onOpenAppManager = { navigate(Screen.AppManager) },
            onOpenAdbGuide = { navigate(Screen.AdbGuide) },
        )

        Screen.AdbGuide -> AdbWorkflowGuide(onBack = { goBack() })

        is Screen.PackageDetails -> PackageDetailsScreen(
            packageName = current.packageName,
            onBack = { goBack() },
            onHiddenChanged = {
                launcherViewModel.refresh()
                settingsViewModel.refresh()
            },
        )
    }
}
