package com.leantv.optimiser

import java.io.File

/**
 * Reads a best-effort CPU usage estimate from /proc/stat.
 * Some firmware restricts this file; callers must treat null as "Unavailable".
 * No background service and no continuous polling are used.
 */
object SystemMonitor {

    private data class CpuSample(val total: Long, val idle: Long)

    fun cpuUsagePercent(): Float? = try {
        val first = readSample() ?: return null
        Thread.sleep(250)
        val second = readSample() ?: return null

        val totalDelta = second.total - first.total
        val idleDelta = second.idle - first.idle
        if (totalDelta <= 0 || idleDelta < 0) {
            null
        } else {
            (((totalDelta - idleDelta).toFloat() / totalDelta) * 100f).coerceIn(0f, 100f)
        }
    } catch (e: Exception) {
        null
    }

    private fun readSample(): CpuSample? {
        val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
        if (!line.startsWith("cpu ")) return null

        val values = line.split(Regex("\\s+"))
            .drop(1)
            .mapNotNull { it.toLongOrNull() }
        if (values.size < 5) return null

        // user, nice, system, idle, iowait, ...
        return CpuSample(total = values.sum(), idle = values[3] + values[4])
    }
}
