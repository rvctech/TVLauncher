package com.leantv.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherDescribeTest {

    private val repository = WeatherRepository()

    @Test
    fun `known codes map to descriptions`() {
        assertEquals("Clear sky", repository.describe(0))
        assertEquals("Rain", repository.describe(61))
        assertEquals("Snow showers", repository.describe(86))
        assertEquals("Thunderstorm", repository.describe(96))
    }

    @Test
    fun `unknown codes are unavailable`() {
        assertEquals("Conditions unavailable", repository.describe(-1))
        assertEquals("Conditions unavailable", repository.describe(999))
    }
}
