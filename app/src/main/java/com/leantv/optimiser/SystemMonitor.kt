package com.leantv.optimiser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Reads a best-effort CPU usage estimate from /proc/stat.
 * Some firmware restricts this file (notably Android 11+ app sandboxing can
 * deny it); callers must treat null as "Unavailable".
 * No background service and no continuous polling are used.
 */
object SystemMonitor {

    internal data class CpuSample(val total: Long, val idle: Long)

    suspend fun cpuUsagePercent(): Float? = withContext(Dispatchers.IO) {
        try {
            val first = readSample() ?: return@withContext null
            delay(250)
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
}
