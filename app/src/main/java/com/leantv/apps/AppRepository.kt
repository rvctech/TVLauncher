package com.leantv.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Process-wide icon cache so scrolling a lazy grid never re-decodes a tile icon. */
object AppIconCache {
    private const val MAX_ICONS = 256
    private val cache = object : LruCache<String, ImageBitmap>(MAX_ICONS) {}

    fun get(packageName: String): ImageBitmap? = synchronized(cache) { cache.get(packageName) }

    fun put(packageName: String, icon: ImageBitmap?) {
        synchronized(cache) {
            if (icon != null) cache.put(packageName, icon)
        }
    }
}

/** Discovers launchable apps and starts them. No background work, no polling. */
class AppRepository(context: Context) {

    private val appContext: Context = context.applicationContext

    fun getLaunchableApps(): List<InstalledApp> {
        val pm = appContext.packageManager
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
            if (packageName == appContext.packageName) return@mapNotNull null
            if (packageName == PACKAGE_LEANBACK) return@mapNotNull null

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

    /** Loads (or returns the cached) icon off the main thread. Safe from composition via produceState. */
    suspend fun icon(packageName: String): ImageBitmap? {
        AppIconCache.get(packageName)?.let { return it }
        val loaded = withContext(Dispatchers.Default) { loadIcon(packageName) }
        AppIconCache.put(packageName, loaded)
        return loaded
    }

    /** Synchronous decode. Call only from a background dispatcher (see [icon]). */
    fun loadIcon(packageName: String): ImageBitmap? = try {
        val pm = appContext.packageManager
        @Suppress("DEPRECATION")
        val drawable: Drawable = pm.getApplicationInfo(packageName, 0).loadIcon(pm)
        drawable.toBitmap(96, 96).asImageBitmap()
    } catch (e: Exception) {
        Log.w(TAG, "Cannot load icon for $packageName", e)
        null
    }

    fun launch(app: InstalledApp): Boolean {
        val pm = appContext.packageManager
        val intent = pm.getLaunchIntentForPackage(app.packageName)
            ?: app.className?.let { className ->
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName(app.packageName, className))
            }
            ?: return false

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Cannot launch ${app.packageName}", e)
            false
        }
    }

    private companion object {
        const val TAG = "AppRepository"
        // Some TVs misreport their own launcher package; never list leanback system UI.
        const val PACKAGE_LEANBACK = "com.google.android.leanbacklauncher"
    }
}
