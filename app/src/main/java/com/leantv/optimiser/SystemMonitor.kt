package com.leantv.optimiser

import java.io.File

/**
 * CPU clock readings. No background service, no continuous polling.
 *
 * Only the current clock frequency is reported. System-wide usage % is
 * not offered: Android denies ordinary apps access to /proc/stat (and
 * the app-namespace copy is a frozen stub), verified on the Android TV
 * emulator — so it could only ever show "Unavailable" or a fake 0%.
 */
object SystemMonitor {

    fun coreCount(): Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

    /** Highest current clock across cores, in kHz, or null if unreadable. */
    fun cpuFrequencyKhz(): Long? = try {
        val cores = coreCount().coerceAtMost(16)
        (0 until cores).mapNotNull { index ->
            listOf("scaling_cur_freq", "cpuinfo_cur_freq")
                .firstNotNullOfOrNull { name ->
                    runCatching {
                        File("/sys/devices/system/cpu/cpu$index/cpufreq/$name")
                            .readText().trim().toLong()
                    }.getOrNull()?.takeIf { it > 0 }
                }
        }.maxOrNull()
    } catch (e: Exception) {
        null
    }
}

/** "4.12 GHz" / "800 MHz" from a kHz clock reading. */
fun formatCpuClock(khz: Long): String = if (khz >= 1_000_000) {
    "%.2f GHz".format(khz / 1_000_000f)
} else {
    "${khz / 1_000} MHz"
}
