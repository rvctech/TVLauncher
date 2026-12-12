package com.leantv.ui.theme

import androidx.compose.ui.graphics.Color

data class ThemeOption(
    val id: String,
    val label: String,
    /** Null = Auto (wallpaper / time-of-day). */
    val color: Color?,
)

object LeanTvThemes {
    val Auto = ThemeOption("auto", "Auto", null)
    val Blue = ThemeOption("blue", "Blue", Color(0xFF6EA8FE))
    val Violet = ThemeOption("violet", "Violet", Color(0xFFB388FF))
    val Amber = ThemeOption("amber", "Amber", Color(0xFFFFB266))
    val Teal = ThemeOption("teal", "Teal", Color(0xFF3DDC97))
    val Orange = ThemeOption("orange", "Orange", Color(0xFFFFA266))
    val Green = ThemeOption("green", "Green", Color(0xFF66BB6A))

    val All = listOf(Auto, Blue, Violet, Amber, Teal, Orange, Green)

    fun colorFor(id: String): Color? = All.find { it.id == id }?.color

    fun isValid(id: String): Boolean = All.any { it.id == id }
}
