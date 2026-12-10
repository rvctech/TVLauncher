package com.leantv.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Read-only inventory of installed packages. Categories are heuristics for
 * explanation only, never a recommendation to remove anything.
 */
class PackageInventoryRepository(context: Context) {

    private val appContext: Context = context.applicationContext

    suspend fun installedPackagesAsync(): List<InstalledApp> =
        withContext(Dispatchers.Default) { getInstalledPackages() }

    /** Single-package lookup — avoids scanning the whole inventory for details screens. */
    suspend fun packageAsync(packageName: String): InstalledApp? =
        withContext(Dispatchers.Default) { getPackage(packageName) }

    fun getInstalledPackages(): List<InstalledApp> {
        val pm = appContext.packageManager
        val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }
        return infos.map { toInstalledApp(pm, it) }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun getPackage(packageName: String): InstalledApp? {
        val pm = appContext.packageManager
        val info = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        } catch (e: Exception) {
            null
        } ?: return null
        return toInstalledApp(pm, info)
    }

    private fun toInstalledApp(pm: PackageManager, info: PackageInfo): InstalledApp {
        val appInfo = info.applicationInfo
        val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val label = try {
            appInfo?.loadLabel(pm)?.toString()
        } catch (e: Exception) {
            null
        }?.takeIf { it.isNotBlank() } ?: info.packageName

        return InstalledApp(
            packageName = info.packageName,
            label = label,
            isSystem = isSystem,
            versionName = info.versionName,
            category = categorize(info.packageName, isSystem),
        )
    }

    fun isLaunchable(packageName: String): Boolean =
        try {
            appContext.packageManager.getLaunchIntentForPackage(packageName) != null
        } catch (e: Exception) {
            false
        }

    fun isEnabled(packageName: String): Boolean = try {
        @Suppress("DEPRECATION")
        appContext.packageManager.getApplicationInfo(packageName, 0).enabled
    } catch (e: Exception) {
        false
    }

    companion object {
        internal fun categorize(packageName: String, isSystem: Boolean): PackageCategory = when {
            packageName in ESSENTIAL_PACKAGES -> PackageCategory.ESSENTIAL
            // Manufacturer prefixes must win over the generic Google/Android
            // prefixes below (e.g. com.android.tv.* is manufacturer TV software).
            MANUFACTURER_PREFIXES.any { packageName.startsWith(it) } && isSystem ->
                PackageCategory.MANUFACTURER

            packageName == "android" ||
                packageName.startsWith("com.android.") ||
                packageName.startsWith("com.google.android.") ||
                packageName.startsWith("android.") -> PackageCategory.GOOGLE

            isSystem -> PackageCategory.UNKNOWN

            else -> PackageCategory.USER
        }

        val ESSENTIAL_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.server.telecom",
            "com.android.phone",
            "com.android.shell",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.android.vending",
            "com.google.android.tv",
            "com.google.android.leanback",
        )

        val MANUFACTURER_PREFIXES = listOf(
            "com.samsung.", "com.sec.", "com.miui.", "com.xiaomi.",
            "com.huawei.", "com.amazon.", "org.lineageos.", "com.sony.",
            "com.lge.", "com.tcl.", "com.hisense.", "com.skyworth.",
            "com.philips.", "com.sharp.", "com.android.tv.",
        )
    }
}
