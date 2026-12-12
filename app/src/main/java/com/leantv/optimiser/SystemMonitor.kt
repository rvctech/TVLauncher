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

    internal data class CpuSample(val total: Long, val idle: Long)

    /**
     * Best-effort usage % from /proc/stat. Kept for compatibility/tests;
     * the UI no longer shows usage % because standard Android firmware
     * denies apps read access to /proc/stat (see class doc). Returns null
     * when the file is unreadable or deltas are invalid.
     */
    suspend fun cpuUsagePercent(): Float? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val first = readSample() ?: return@withContext null
                kotlinx.coroutines.delay(250)
                val second = readSample() ?: return@withContext null
                usageBetween(first, second)
            } catch (e: Exception) {
                null
            }
        }

    internal fun usageBetween(first: CpuSample, second: CpuSample): Float? {
        val totalDelta = second.total - first.total
        val idleDelta = second.idle - first.idle
        if (totalDelta <= 0 || idleDelta < 0) return null
        return (((totalDelta - idleDelta).toFloat() / totalDelta) * 100f).coerceIn(0f, 100f)
    }

    /** Parses the aggregate "cpu ..." line of /proc/stat. Pure — unit-testable. */
    internal fun parseCpuSample(line: String?): CpuSample? {
        if (line == null || !line.startsWith("cpu ")) return null
        val values = line.split(Regex("\\s+"))
            .drop(1)
            .mapNotNull { it.toLongOrNull() }
        if (values.size < 5) return null
        // user, nice, system, idle, iowait, ...
        return CpuSample(total = values.sum(), idle = values[3] + values[4])
    }

    private fun readSample(): CpuSample? {
        val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
        return parseCpuSample(line)
    }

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
