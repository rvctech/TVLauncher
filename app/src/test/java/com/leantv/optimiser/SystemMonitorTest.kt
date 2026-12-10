package com.leantv.optimiser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SystemMonitorTest {

    @Test
    fun `parses aggregate cpu line`() {
        val sample = SystemMonitor.parseCpuSample("cpu  100 0 100 800 0 0 0 0 0 0")
        assertEquals(1000L, sample?.total)
        assertEquals(800L, sample?.idle)
    }

    @Test
    fun `rejects malformed lines`() {
        assertNull(SystemMonitor.parseCpuSample(null))
        assertNull(SystemMonitor.parseCpuSample("cpu0 100 0 100 800"))
        assertNull(SystemMonitor.parseCpuSample("cpu  1 2"))
        assertNull(SystemMonitor.parseCpuSample("meminfo"))
    }

    @Test
    fun `usage between samples excludes idle and iowait`() {
        val first = SystemMonitor.CpuSample(total = 1000, idle = 800)
        val second = SystemMonitor.CpuSample(total = 2000, idle = 1700)
        // 1000 ticks elapsed, 900 idle+iowait -> 10% busy.
        assertEquals(10f, SystemMonitor.usageBetween(first, second)!!, 0.001f)
    }

    @Test
    fun `usage guards against zero or negative deltas`() {
        val sample = SystemMonitor.CpuSample(total = 1000, idle = 800)
        assertNull(SystemMonitor.usageBetween(sample, sample))
    }
}
