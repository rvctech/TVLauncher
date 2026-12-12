package com.leantv.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
private val BackStackSaver = Saver<androidx.compose.runtime.snapshots.SnapshotStateList<Screen>, List<String>>(
    save = { list -> list.map { it.encode() } },
    restore = { saved ->
        androidx.compose.runtime.mutableStateListOf<Screen>().also { list ->
            saved.mapNotNull { it.decodeScreen() }.forEach { list.add(it) }
            if (list.isEmpty()) list.add(Screen.Main(MainTab.HOME))
        }
    },
)

private fun Screen.encode(): String = when (this) {
    is Screen.Main -> "main:${tab.name}"
    Screen.Cpu -> "cpu"
    Screen.Memory -> "memory"
    Screen.AppManager -> "apps"
    Screen.Optimiser -> "optimiser"
    Screen.AdbGuide -> "adb"
    is Screen.PackageDetails -> "pkg:$packageName"
}

private fun String.decodeScreen(): Screen? = when {
    startsWith("main:") -> runCatching { Screen.Main(MainTab.valueOf(removePrefix("main:"))) }.getOrNull()
    this == "cpu" -> Screen.Cpu
    this == "memory" -> Screen.Memory
    this == "apps" -> Screen.AppManager
    this == "optimiser" -> Screen.Optimiser
    this == "adb" -> Screen.AdbGuide
    startsWith("pkg:") -> Screen.PackageDetails(removePrefix("pkg:"))
    else -> null
}

@Composable
fun LeanTvNavigation(homeResetTick: Int = 0) {
    val launcherViewModel: LauncherViewModel = viewModel()
    val optimiserViewModel: OptimiserViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val weatherViewModel: WeatherViewModel = viewModel()

    val backStack = rememberSaveable(saver = BackStackSaver) {
        mutableStateListOf(Screen.Main(MainTab.HOME))
    }
    val current = backStack.last()
    // Start at 1 so initial composition also re-anchors focus —
    // ON_RESUME doesn't fire on cold start (already resumed),
    // leaving D-pad dead until a key is pressed.
    var resumeTick by remember { mutableIntStateOf(1) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun openTab(tab: MainTab) {
        backStack.clear()
        backStack.add(Screen.Main(tab))
    }

    // Remote HOME button / HOME intent: always land on the Home tab.
    LaunchedEffect(homeResetTick) {
        if (homeResetTick > 0) openTab(MainTab.HOME)
    }

    fun navigate(screen: Screen) {
        backStack.add(screen)
    }

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    BackHandler(enabled = backStack.size > 1) { goBack() }

    LaunchedEffect(current, resumeTick) {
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
            optimiserViewModel = optimiserViewModel,
            currentTab = current.tab,
            resumeTick = resumeTick,
            onTabChange = { tab -> openTab(tab) },
            onOpenCpu = { navigate(Screen.Cpu) },
            onOpenMemory = { navigate(Screen.Memory) },
            onOpenAppManager = { navigate(Screen.AppManager) },
            onOpenOptimiser = { navigate(Screen.Optimiser) },
        )

        Screen.Cpu -> CpuMonitorScreen(
            viewModel = optimiserViewModel,
            onBack = { goBack() },
            onHome = { openTab(MainTab.HOME) },
        )

        Screen.Memory -> MemoryMonitorScreen(
            viewModel = optimiserViewModel,
            onBack = { goBack() },
            onHome = { openTab(MainTab.HOME) },
        )

        Screen.AppManager -> AppManagerScreen(
            onBack = { goBack() },
            onOpenDetails = { packageName -> navigate(Screen.PackageDetails(packageName)) },
            onHome = { openTab(MainTab.HOME) },
        )

        Screen.Optimiser -> OptimiserScreen(
            viewModel = optimiserViewModel,
            onBack = { goBack() },
            onOpenAppManager = { navigate(Screen.AppManager) },
            onOpenAdbGuide = { navigate(Screen.AdbGuide) },
            onHome = { openTab(MainTab.HOME) },
        )

        Screen.AdbGuide -> AdbWorkflowGuide(
            onBack = { goBack() },
            onHome = { openTab(MainTab.HOME) },
        )

        is Screen.PackageDetails -> PackageDetailsScreen(
            packageName = current.packageName,
            onBack = { goBack() },
            onHome = { openTab(MainTab.HOME) },
            onHiddenChanged = {
                launcherViewModel.refresh()
                settingsViewModel.refresh()
            },
        )
    }
}
