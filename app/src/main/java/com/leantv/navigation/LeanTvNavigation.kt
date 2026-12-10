package com.leantv.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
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

/** Encodes one screen as a compact, Bundle-safe string for process-death restore. */
private fun encodeScreen(screen: Screen): String = when (screen) {
    is Screen.Main -> "main:${screen.tab.name}"
    Screen.Cpu -> "cpu"
    Screen.Memory -> "memory"
    Screen.AppManager -> "apps"
    Screen.Optimiser -> "optimiser"
    Screen.AdbGuide -> "adb"
    is Screen.PackageDetails -> "pkg:${screen.packageName}"
}

private fun decodeScreen(value: String): Screen? = when {
    value.startsWith("main:") ->
        MainTab.entries.firstOrNull { it.name == value.removePrefix("main:") }?.let { Screen.Main(it) }

    value == "cpu" -> Screen.Cpu
    value == "memory" -> Screen.Memory
    value == "apps" -> Screen.AppManager
    value == "optimiser" -> Screen.Optimiser
    value == "adb" -> Screen.AdbGuide
    value.startsWith("pkg:") -> Screen.PackageDetails(value.removePrefix("pkg:"))
    else -> null
}

private val backStackSaver = listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<Screen>, String>(
    save = { stack -> stack.map { encodeScreen(it) } },
    restore = { saved ->
        mutableStateListOf<Screen>().apply {
            addAll(saved.mapNotNull { decodeScreen(it) })
            if (isEmpty()) add(Screen.Main(MainTab.HOME))
        }
    },
)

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

    // Saveable so the stack (and selected tab) survives process death / low-memory kills.
    val backStack = rememberSaveable(saver = backStackSaver) {
        mutableStateListOf<Screen>(Screen.Main(MainTab.HOME))
    }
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
