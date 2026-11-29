package com.leantv.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The accent used across LeanTV. Updated by MainActivity from time/wallpaper. */
val LocalLeanTvAccent = staticCompositionLocalOf { LeanTvColors.Accent }

/**
 * Resolves a live accent: a usable wallpaper primary color when available,
 * otherwise a time-of-day color. Never returns a color that is too dark or
 * too bright to read on the dark UI.
 */
object LiveAccent {

    fun resolve(context: Context, hour: Int): Color {
        val fromWallpaper = wallpaperColor(context)
        return if (fromWallpaper != null && isUsable(fromWallpaper)) fromWallpaper else forHour(hour)
    }

    fun forHour(hour: Int): Color = when (hour) {
        in 5..10 -> Color(0xFFFFB266)   // morning amber
        in 11..16 -> Color(0xFF6EA8FE)  // daytime blue
        in 17..20 -> Color(0xFFB388FF)  // evening violet
        else -> Color(0xFF5C7CEB)       // night indigo
    }

    private fun wallpaperColor(context: Context): Color? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        return try {
            val colors = WallpaperManager.getInstance(context)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?: return null
            Color(colors.primaryColor.toArgb())
        } catch (e: Exception) {
            null
        }
    }

    private fun isUsable(color: Color): Boolean {
        val luminance = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
        return luminance in 0.18f..0.85f
    }
}
