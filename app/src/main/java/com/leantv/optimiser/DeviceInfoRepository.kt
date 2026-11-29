package com.leantv.optimiser

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs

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

/** On-demand snapshots only. Nothing here runs continuously in the background. */
class DeviceInfoRepository(private val context: Context) {

    fun deviceInfo(): DeviceInfo = DeviceInfo(
        model = Build.MODEL ?: "Unknown",
        brand = Build.BRAND ?: "Unknown",
        manufacturer = Build.MANUFACTURER ?: "Unknown",
        androidVersion = Build.VERSION.RELEASE ?: "Unknown",
        sdk = Build.VERSION.SDK_INT,
        buildNumber = Build.DISPLAY ?: "Unknown",
        fingerprint = Build.FINGERPRINT ?: "Unknown",
    )

    fun memory(): MemorySnapshot = try {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        MemorySnapshot(
            totalBytes = info.totalMem,
            availableBytes = info.availMem,
            thresholdBytes = info.threshold,
            lowMemory = info.lowMemory,
        )
    } catch (e: Exception) {
        MemorySnapshot(0, 0, 0, false)
    }

    fun storage(): StorageSnapshot = try {
        val directory = Environment.getDataDirectory()
        val stat = StatFs(directory.path)
        StorageSnapshot(
            totalBytes = stat.totalBytes,
            availableBytes = stat.availableBytes,
            path = directory.path,
        )
    } catch (e: Exception) {
        StorageSnapshot(0, 0, "Unavailable")
    }
}
