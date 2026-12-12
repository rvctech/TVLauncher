package com.leantv.optimiser

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatBytesTest {

    @Test
    fun `non-positive is unavailable`() {
        assertEquals("Unavailable", formatBytes(0))
        assertEquals("Unavailable", formatBytes(-1))
    }

    @Test
    fun `scales through units`() {
        assertEquals("512 KB", formatBytes(512 * 1024))
        assertEquals("512 MB", formatBytes(512L * 1024 * 1024))
        assertEquals("2.00 GB", formatBytes(2L * 1024 * 1024 * 1024))
        assertEquals("1.00 TB", formatBytes(1024L * 1024 * 1024 * 1024))
    }
}
