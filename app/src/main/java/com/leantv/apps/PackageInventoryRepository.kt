package com.leantv.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.util.Locale

/**
 * Read-only inventory of installed packages. Categories are heuristics for
 * explanation only, never a recommendation to remove anything.
 */
class PackageInventoryRepository(private val context: Context) {

    fun getInstalledPackages(): List<InstalledApp> {
        val pm = context.packageManager
        return pm.getInstalledPackages(0).map { info ->
            val appInfo = info.applicationInfo
            val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = try {
                appInfo?.loadLabel(pm)?.toString()
            } catch (e: Exception) {
                null
            }?.takeIf { it.isNotBlank() } ?: info.packageName

            InstalledApp(
                packageName = info.packageName,
                label = label,
                isSystem = isSystem,
                versionName = info.versionName,
                category = categorize(info.packageName, isSystem),
            )
        }.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun getPackage(packageName: String): InstalledApp? = try {
        val pm = context.packageManager
        val info = pm.getPackageInfo(packageName, 0)
        val appInfo = info.applicationInfo
        val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val label = try {
            appInfo?.loadLabel(pm)?.toString()
        } catch (_: Exception) {
            null
        }?.takeIf { it.isNotBlank() } ?: packageName
        InstalledApp(
            packageName = packageName,
            label = label,
            isSystem = isSystem,
            versionName = info.versionName,
            category = categorize(packageName, isSystem),
        )
    } catch (_: Exception) {
        null
    }

    fun isLaunchable(packageName: String): Boolean =
        try {
            // getLaunchIntentForPackage only guarantees LAUNCHER; TV-only
            // apps declare LEANBACK_LAUNCHER instead.
            AppRepository(context).launchIntentFor(packageName) != null
        } catch (e: Exception) {
            false
        }

    fun isEnabled(packageName: String): Boolean = try {
        context.packageManager.getApplicationInfo(packageName, 0).enabled
    } catch (e: Exception) {
        false
    }

    companion object {
        internal fun categorize(packageName: String, isSystem: Boolean): PackageCategory = when {
            packageName in ESSENTIAL_PACKAGES -> PackageCategory.ESSENTIAL
            // Manufacturer prefixes must win over the generic Google/Android
            // prefixes below (e.g. com.android.tv.* is manufacturer TV software).
            isSystem && MANUFACTURER_PREFIXES.any { packageName.startsWith(it) } -> PackageCategory.MANUFACTURER

            isSystem && (packageName == "android" ||
                packageName.startsWith("com.android.") ||
                packageName.startsWith("com.google.") ||
                packageName.startsWith("android.")) -> PackageCategory.GOOGLE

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
