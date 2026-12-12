package com.leantv.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography scale tuned for a 10-foot TV UI.
 *
 * Styles are getters that stamp the currently selected UI font
 * ([setFontFamily], driven by Settings > Display > Font via LeanTvTheme)
 * onto each style. Explicit family on the style is required — relying on
 * LocalTextStyle inheritance through these styles does not reliably apply
 * the selected family in this Compose version (custom fonts silently
 * fell back to the platform default).
 */
object LeanTvType {

    private var fontFamilyState by mutableStateOf<FontFamily>(FontFamily.Default)

    fun setFontFamily(family: FontFamily) {
        fontFamilyState = family
    }

    private fun styled(style: TextStyle): TextStyle = style.copy(fontFamily = fontFamilyState)

    private val baseGreeting = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.TextPrimary)
    private val baseDate = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = LeanTvColors.TextSecondary)
    private val baseEyebrow = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.Accent, letterSpacing = 2.sp)
    private val baseHero = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = LeanTvColors.TextPrimary)
    private val baseBody = TextStyle(fontSize = 15.sp, color = LeanTvColors.TextSecondary)
    private val baseSection = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = LeanTvColors.TextPrimary)
    private val baseTileLabel = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = LeanTvColors.TextPrimary)
    private val baseCardTitle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = LeanTvColors.TextPrimary)
    private val baseCaption = TextStyle(fontSize = 13.sp, color = LeanTvColors.TextSecondary)
    private val baseMetric = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.TextPrimary)
    private val baseTitle = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.TextPrimary)

    val Greeting: TextStyle get() = styled(baseGreeting)
    val Date: TextStyle get() = styled(baseDate)
    val Eyebrow: TextStyle get() = styled(baseEyebrow)
    val Hero: TextStyle get() = styled(baseHero)
    val Body: TextStyle get() = styled(baseBody)
    val Section: TextStyle get() = styled(baseSection)
    val TileLabel: TextStyle get() = styled(baseTileLabel)
    val CardTitle: TextStyle get() = styled(baseCardTitle)
    val Caption: TextStyle get() = styled(baseCaption)
    val Metric: TextStyle get() = styled(baseMetric)
    val Title: TextStyle get() = styled(baseTitle)
}
