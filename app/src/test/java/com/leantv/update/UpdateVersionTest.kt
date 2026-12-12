package com.leantv.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun `newer remote versions are detected`() {
        assertTrue(UpdateRepository.isNewerVersion("1.1.0", "1.0.0"))
        assertTrue(UpdateRepository.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(UpdateRepository.isNewerVersion("2.0", "1.9.9"))
        assertTrue(UpdateRepository.isNewerVersion("1.0.1", "1.0"))
    }

    @Test
    fun `same or older remote versions are not updates`() {
        assertFalse(UpdateRepository.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(UpdateRepository.isNewerVersion("1.0", "1.0.0"))
        assertFalse(UpdateRepository.isNewerVersion("0.9.9", "1.0.0"))
        assertFalse(UpdateRepository.isNewerVersion("v1.0.0", "1.0.0"))
    }
}
