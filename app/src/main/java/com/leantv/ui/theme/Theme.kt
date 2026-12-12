package com.leantv.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/** LeanTV palette. Dark base with a small set of purposeful accent colors. */
object LeanTvColors {
    val Background: Color = Color(0xFF07080B)
    val Surface: Color = Color(0xFF101218)
    val SurfaceRaised: Color = Color(0xFF1B1F28)
    val Border: Color = Color(0xFF2A2F3A)

    val Accent: Color = Color(0xFF6EA8FE)
    val AccentBlue: Color = Color(0xFF5B9CF6)
    val AccentPurple: Color = Color(0xFF9B7BF7)
    val AccentTeal: Color = Color(0xFF3DDC97)
    val AccentOrange: Color = Color(0xFFFFA266)

    val TextPrimary: Color = Color(0xFFF5F6F8)
    val TextSecondary: Color = Color(0xFF9BA2AE)
    val Good: Color = Color(0xFF66BB6A)
    val Error: Color = Color(0xFFEF5350)
}

@Composable
fun LeanTvTheme(
    accent: Color = LeanTvColors.Accent,
    fontFamily: FontFamily = FontFamily.Default,
    content: @Composable () -> Unit,
) {
    val colors = darkColorScheme(
        primary = accent,
        onPrimary = Color.White,
        background = LeanTvColors.Background,
        onBackground = LeanTvColors.TextPrimary,
        surface = LeanTvColors.Surface,
        onSurface = LeanTvColors.TextPrimary,
        surfaceVariant = LeanTvColors.SurfaceRaised,
        onSurfaceVariant = LeanTvColors.TextSecondary,
        outline = LeanTvColors.Border,
        error = LeanTvColors.Error,
    )
    // Apply the selected font to both Material typography slots and
    // LocalTextStyle (LeanTvType styles leave fontFamily unset, so they
    // inherit it from LocalTextStyle).
    val baseTypography = Typography()
    val typography = Typography(
        displayLarge = baseTypography.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = baseTypography.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = baseTypography.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = baseTypography.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = baseTypography.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = baseTypography.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = baseTypography.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = baseTypography.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = baseTypography.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = baseTypography.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = baseTypography.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = baseTypography.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = baseTypography.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = baseTypography.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = baseTypography.labelSmall.copy(fontFamily = fontFamily),
    )
    // Drive LeanTvType styles with the selected family (they stamp it
    // explicitly; inheritance through LocalTextStyle is unreliable here).
    androidx.compose.runtime.SideEffect { LeanTvType.setFontFamily(fontFamily) }
    CompositionLocalProvider(
        LocalLeanTvAccent provides accent,
        LocalTextStyle provides TextStyle(fontFamily = fontFamily),
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            content = content,
        )
    }
}
