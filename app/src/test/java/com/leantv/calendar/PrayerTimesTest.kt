package com.leantv.calendar

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class PrayerTimesTest {

    private val sampleTimings = mapOf(
        "Fajr" to "05:12 (+03)",
        "Sunrise" to "06:24 (+03)",
        "Dhuhr" to "12:30 (+03)",
        "Asr" to "15:45 (+03)",
        "Maghrib" to "18:36 (+03)",
        "Isha" to "19:48 (+03)",
    )

    @Test
    fun `parses all six prayers stripping timezone suffix`() {
        val times = PrayerRepository.parseTimings(sampleTimings)
        assertEquals(
            listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"),
            times.map { it.name },
        )
        assertEquals(LocalTime.of(5, 12), times[0].time)
        assertEquals(LocalTime.of(18, 36), times[4].time)
    }

    @Test
    fun `sunrise has no adhan, the five prayers do`() {
        val times = PrayerRepository.parseTimings(sampleTimings)
        assertEquals(false, times.first { it.name == "Sunrise" }.isAdhanPrayer)
        assertEquals(true, times.first { it.name == "Fajr" }.isAdhanPrayer)
        assertEquals(true, times.first { it.name == "Isha" }.isAdhanPrayer)
    }

    @Test
    fun `next prayer index skips past prayers`() {
        val times = PrayerRepository.parseTimings(sampleTimings)
        assertEquals(0, PrayerRepository.nextPrayerIndex(times, LocalTime.of(4, 0)))
        assertEquals(2, PrayerRepository.nextPrayerIndex(times, LocalTime.of(7, 0)))
        assertEquals(5, PrayerRepository.nextPrayerIndex(times, LocalTime.of(19, 0)))
        assertEquals(-1, PrayerRepository.nextPrayerIndex(times, LocalTime.of(20, 0)))
    }

    @Test
    fun `asr school values match Aladhan API mapping`() {
        // Aladhan: school=0 Shafi'i (Standard), school=1 Hanafi.
        // (Regression guard: these were once swapped, silently fetching
        // Hanafi Asr times under the Shafi'i label.)
        org.junit.Assert.assertEquals(0, com.leantv.settings.AsrCalculation.SHAFI.school)
        org.junit.Assert.assertEquals(1, com.leantv.settings.AsrCalculation.HANAFI.school)
        org.junit.Assert.assertEquals(3, com.leantv.settings.PrayerMethod.MWL.apiId)
    }

    @Test
    fun `hijri date formats and adjusts by days`() {
        val parts = HijriParts(year = 1448, month = 6, day = 12)
        val base = formatHijri(parts, 0)
        org.junit.Assert.assertTrue(base.startsWith("12 "))
        org.junit.Assert.assertTrue(base.endsWith("1448 AH"))
        org.junit.Assert.assertTrue(formatHijri(parts, 1).startsWith("13 "))
        org.junit.Assert.assertTrue(formatHijri(parts, -1).startsWith("11 "))
    }

    @Test
    fun `countdown text formats hours and minutes`() {
        val from = LocalDateTime.of(2026, 12, 12, 12, 0)
        assertEquals(
            "in 2h 5m",
            PrayerRepository.countdownText(from, LocalDateTime.of(2026, 12, 12, 14, 5)),
        )
        assertEquals(
            "in 40m",
            PrayerRepository.countdownText(from, LocalDateTime.of(2026, 12, 12, 12, 40)),
        )
    }
}
