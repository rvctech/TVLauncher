package com.leantv.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Typography scale tuned for a 10-foot TV UI. */
object LeanTvType {
    val Greeting = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.TextPrimary)
    val Date = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = LeanTvColors.TextSecondary)
    val Eyebrow = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.Accent, letterSpacing = 2.sp)
    val Hero = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = LeanTvColors.TextPrimary)
    val Body = TextStyle(fontSize = 15.sp, color = LeanTvColors.TextSecondary)
    val Section = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = LeanTvColors.TextPrimary)
    val TileLabel = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = LeanTvColors.TextPrimary)
    val CardTitle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = LeanTvColors.TextPrimary)
    val Caption = TextStyle(fontSize = 12.sp, color = LeanTvColors.TextSecondary)
    val Metric = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.TextPrimary)
    val Title = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = LeanTvColors.TextPrimary)
}
