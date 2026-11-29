package com.leantv.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale

/** Discovers launchable apps and starts them. No background work, no polling. */
class AppRepository(private val context: Context) {

    fun getLaunchableApps(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        return resolved.mapNotNull { info ->
            val activity = info.activityInfo
            val packageName = activity.packageName
            if (packageName == context.packageName) return@mapNotNull null

            val label = try {
                activity.loadLabel(pm).toString()
            } catch (e: Exception) {
                Log.w(TAG, "Cannot read label for $packageName", e)
                packageName
            }
            if (label.isBlank()) return@mapNotNull null

            InstalledApp(
                packageName = packageName,
                label = label,
                className = activity.name,
            )
        }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun launch(app: InstalledApp): Boolean {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(app.packageName)
            ?: app.className?.let { className ->
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName(app.packageName, className))
            }
            ?: return false

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Cannot launch ${app.packageName}", e)
            false
        }
    }

    fun loadIcon(packageName: String): ImageBitmap? = try {
        val pm = context.packageManager
        val drawable: Drawable = pm.getApplicationInfo(packageName, 0).loadIcon(pm)
        drawable.toBitmap(96, 96).asImageBitmap()
    } catch (e: Exception) {
        Log.w(TAG, "Cannot load icon for $packageName", e)
        null
    }

    private companion object {
        const val TAG = "AppRepository"
    }
}
