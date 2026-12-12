package com.leantv.optimiser

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.util.Locale

data class DeviceInfo(
    val model: String,
    val brand: String,
    val manufacturer: String,
    val androidVersion: String,
    val sdk: Int,
    val buildNumber: String,
    val fingerprint: String,
)

data class MemorySnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val thresholdBytes: Long,
    val lowMemory: Boolean,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

data class StorageSnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val path: String,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

/**
 * Locale-stable byte formatting. Returns "Unavailable" for non-positive
 * values so a failed snapshot can never render as a believable "0% used".
 */
internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "Unavailable"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.0f KB".format(Locale.US, kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.0f MB".format(Locale.US, mb)
    val gb = mb / 1024.0
    if (gb < 1024) return "%.2f GB".format(Locale.US, gb)
    return "%.2f TB".format(Locale.US, gb / 1024.0)
}

/** On-demand snapshots only. Nothing here runs continuously in the background. */
class DeviceInfoRepository(context: Context) {

    private val appContext: Context = context.applicationContext

    fun deviceInfo(): DeviceInfo = DeviceInfo(
        model = Build.MODEL ?: "Unknown",
        brand = Build.BRAND ?: "Unknown",
        manufacturer = Build.MANUFACTURER ?: "Unknown",
        androidVersion = Build.VERSION.RELEASE ?: "Unknown",
        sdk = Build.VERSION.SDK_INT,
        buildNumber = Build.DISPLAY ?: "Unknown",
        fingerprint = Build.FINGERPRINT ?: "Unknown",
    )

    /** Returns null (renders as "Unavailable") instead of a fake zeroed snapshot. */
    fun memory(): MemorySnapshot? = try {
        val manager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        if (info.totalMem <= 0) null else MemorySnapshot(
            totalBytes = info.totalMem,
            availableBytes = info.availMem,
            thresholdBytes = info.threshold,
            lowMemory = info.lowMemory,
        )
    } catch (e: Exception) {
        null
    }

    fun storage(): StorageSnapshot? = try {
        val directory = Environment.getDataDirectory()
        val stat = StatFs(directory.path)
        if (stat.totalBytes <= 0) null else StorageSnapshot(
            totalBytes = stat.totalBytes,
            availableBytes = stat.availableBytes,
            path = directory.path,
        )
    } catch (e: Exception) {
        null
    }
}
