package com.leantv.ui.theme

import androidx.compose.ui.graphics.Color

/** Time-of-day + condition wallpaper. Flat gradients only — no images, no animation. */
object WeatherWallpaper {

    fun colorsFor(
        hour: Int,
        minute: Int = 0,
        weatherCode: Int = -1,
        sunriseIso: String? = null,
        sunsetIso: String? = null,
    ): List<Color> {
        val nowMin = hour * 60 + minute
        val sunriseMin = sunriseIso?.substringAfter("T")?.let { parseHm(it) }
        val sunsetMin = sunsetIso?.substringAfter("T")?.let { parseHm(it) }

        // Rainy / snowy / foggy first — condition beats time.
        if (weatherCode in 51..57 || weatherCode in 61..67 || weatherCode in 80..82) {
            return listOf(Color(0xFF141A22), Color(0xFF0A0D12)) // rainy slate
        }
        if (weatherCode in 71..77 || weatherCode in 85..86 || weatherCode == 95 || weatherCode == 96 || weatherCode == 99) {
            return listOf(Color(0xFF1A2030), Color(0xFF0B0E14)) // snowy / storm navy
        }
        if (weatherCode == 45 || weatherCode == 48) {
            return listOf(Color(0xFF1C2026), Color(0xFF0C0E12)) // fog grey
        }

        // Sunrise / sunset windows (±40 min) — warm glow.
        if (sunriseMin != null && kotlin.math.abs(nowMin - sunriseMin) <= 40) {
            return listOf(Color(0xFF3A2415), Color(0xFF0C0A08)) // sunrise amber
        }
        if (sunsetMin != null && kotlin.math.abs(nowMin - sunsetMin) <= 40) {
            return listOf(Color(0xFF2E1B33), Color(0xFF0C0A10)) // sunset violet
        }

        // Midday bright, morning/evening blue, night dark.
        return when (hour) {
            in 11..14 -> listOf(Color(0xFF10233D), Color(0xFF070B12)) // midday sunny blue
            in 5..10 -> listOf(Color(0xFF12263D), Color(0xFF070B12)) // morning blue
            in 15..17 -> listOf(Color(0xFF13263E), Color(0xFF070B12)) // afternoon blue
            in 18..20 -> listOf(Color(0xFF241B33), Color(0xFF0B0A10)) // evening violet
            else -> listOf(Color(0xFF080B12), Color(0xFF05070B)) // night near-black
        }
    }

    private fun parseHm(isoTime: String): Int? = try {
        val hm = isoTime.take(5).split(":")
        hm[0].toInt() * 60 + hm[1].toInt()
    } catch (_: Exception) {
        null
    }
}
