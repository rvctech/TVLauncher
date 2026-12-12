package com.leantv.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherTextTest {

    @Test
    fun `greeting boundaries`() {
        assertEquals("Good evening", greetingForHour(4))
        assertEquals("Good morning", greetingForHour(5))
        assertEquals("Good morning", greetingForHour(11))
        assertEquals("Good afternoon", greetingForHour(12))
        assertEquals("Good afternoon", greetingForHour(17))
        assertEquals("Good evening", greetingForHour(18))
        assertEquals("Good evening", greetingForHour(23))
        assertEquals("Good evening", greetingForHour(0))
    }

    @Test
    fun `apps count pluralises`() {
        assertEquals("0 apps", appsCountLabel(0))
        assertEquals("1 app", appsCountLabel(1))
        assertEquals("2 apps", appsCountLabel(2))
        assertEquals("42 apps", appsCountLabel(42))
    }
}
