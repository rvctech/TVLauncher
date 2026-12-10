package com.leantv.apps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import com.leantv.optimiser.SurfaceCard
import com.leantv.settings.SettingsViewModel
import com.leantv.ui.components.InfoRow
import com.leantv.ui.components.ScreenScaffold
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PackageDetailsScreen(
    packageName: String,
    onBack: () -> Unit,
    onHiddenChanged: () -> Unit,
) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel()
    val settingsState by settingsViewModel.ui.collectAsStateWithLifecycle()
    val hidden = settingsState.hidden

    val repository = remember(context.applicationContext) {
        PackageInventoryRepository(context.applicationContext)
    }
    // Single-package lookup off the main thread (previously this scanned the
    // entire inventory during composition just to find one package).
    val app by produceState(initialValue = null as InstalledApp?, key1 = packageName) {
        value = repository.packageAsync(packageName)
    }
    val launchable by produceState(initialValue = false, key1 = packageName) {
        value = withContext(Dispatchers.Default) { repository.isLaunchable(packageName) }
    }
    val enabled by produceState(initialValue = false, key1 = packageName) {
        value = withContext(Dispatchers.Default) { repository.isEnabled(packageName) }
    }
    val isHidden = packageName in hidden
    val scope = rememberCoroutineScope()

    ScreenScaffold(
        title = app?.label ?: packageName,
        subtitle = packageName,
        onBack = onBack,
    ) {
        SurfaceCard(title = "Package") {
            InfoRow("Package ID", packageName)
            InfoRow("Category", app?.category?.label ?: "Unknown")
            InfoRow("System app", if (app?.isSystem == true) "Yes" else "No")
            InfoRow("Enabled", if (enabled) "Yes" else "No")
            InfoRow("Launchable", if (launchable) "Yes" else "No")
            InfoRow("Version", app?.versionName ?: "Unavailable")
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = app?.category?.description ?: "Purpose has not been verified on this device.",
                style = LeanTvType.Caption,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (launchable) {
            TvFocusable(
                onClick = { launchApp(context, packageName) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Launch app",
                    style = LeanTvType.TileLabel,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        TvFocusable(
            onClick = { openAppInfo(context, packageName) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Open Android App Info",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        TvFocusable(
            onClick = {
                // Await the DataStore write before notifying callers, so their
                // refresh cannot read the pre-toggle preference set.
                scope.launch {
                    settingsViewModel.toggleHidden(packageName).join()
                    onHiddenChanged()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (isHidden) "Show in LeanTV" else "Hide from LeanTV",
                style = LeanTvType.TileLabel,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Hiding only removes the tile from LeanTV's app row; the app stays installed. " +
                "LeanTV never disables or uninstalls packages, and it never marks an app as safe to remove " +
                "based on its name.",
            style = LeanTvType.Caption,
        )
    }
}

private fun launchApp(context: Context, packageName: String) {
    try {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(context, "App has no launchable activity", Toast.LENGTH_SHORT).show()
            return
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.w("LeanTV", "Cannot launch $packageName", e)
        Toast.makeText(context, "Couldn't open this app", Toast.LENGTH_SHORT).show()
    }
}

private fun openAppInfo(context: Context, packageName: String) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.w("LeanTV", "App info unavailable for $packageName", e)
        Toast.makeText(context, "App info unavailable on this device", Toast.LENGTH_SHORT).show()
    }
}
