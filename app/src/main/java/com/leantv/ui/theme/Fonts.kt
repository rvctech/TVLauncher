package com.leantv.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.leantv.R

/**
 * Optional UI typefaces (Settings > Display > Font). Files in res/font are
 * static instances from Google Fonts (SIL Open Font License), latin subset
 * served as full TTFs. Some families (Raleway, Nunito, Oswald, Playpen Sans)
 * are variable fonts in a single file registered at several weights.
 */
data class FontOption(
    val id: String,
    val label: String,
    /** Null = platform default. */
    val family: FontFamily?,
)

object LeanTvFonts {
    val System = FontOption("system", "System", null)
    val Inter = FontOption(
        "inter", "Inter",
        FontFamily(
            Font(R.font.inter_regular, FontWeight.Normal),
            Font(R.font.inter_medium, FontWeight.Medium),
            Font(R.font.inter_semibold, FontWeight.SemiBold),
            Font(R.font.inter_bold, FontWeight.Bold),
        ),
    )
    val Poppins = FontOption(
        "poppins", "Poppins",
        FontFamily(
            Font(R.font.poppins_regular, FontWeight.Normal),
            Font(R.font.poppins_medium, FontWeight.Medium),
            Font(R.font.poppins_semibold, FontWeight.SemiBold),
            Font(R.font.poppins_bold, FontWeight.Bold),
        ),
    )
    val Montserrat = FontOption(
        "montserrat", "Montserrat",
        FontFamily(
            Font(R.font.montserrat_regular, FontWeight.Normal),
            Font(R.font.montserrat_medium, FontWeight.Medium),
            Font(R.font.montserrat_semibold, FontWeight.SemiBold),
            Font(R.font.montserrat_bold, FontWeight.Bold),
        ),
    )
    val Oswald = FontOption(
        "oswald", "Oswald",
        FontFamily(
            Font(R.font.oswald_regular, FontWeight.Normal),
            Font(R.font.oswald_medium, FontWeight.Medium),
            Font(R.font.oswald_semibold, FontWeight.SemiBold),
            Font(R.font.oswald_bold, FontWeight.Bold),
        ),
    )
    val Lato = FontOption(
        "lato", "Lato",
        FontFamily(
            Font(R.font.lato_regular, FontWeight.Normal),
            Font(R.font.lato_bold, FontWeight.Bold),
        ),
    )
    val Raleway = FontOption(
        "raleway", "Raleway",
        FontFamily(
            Font(R.font.raleway_regular, FontWeight.Normal),
            Font(R.font.raleway_medium, FontWeight.Medium),
            Font(R.font.raleway_semibold, FontWeight.SemiBold),
            Font(R.font.raleway_bold, FontWeight.Bold),
        ),
    )
    val Nunito = FontOption(
        "nunito", "Nunito",
        FontFamily(
            Font(R.font.nunito_regular, FontWeight.Normal),
            Font(R.font.nunito_semibold, FontWeight.SemiBold),
            Font(R.font.nunito_bold, FontWeight.Bold),
            Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
        ),
    )
    val BebasNeue = FontOption(
        "bebasneue", "Bebas Neue",
        FontFamily(Font(R.font.bebasneue_regular, FontWeight.Normal)),
    )
    val PlaypenSans = FontOption(
        "playpensans", "Playpen Sans",
        FontFamily(
            Font(R.font.playpensans_regular, FontWeight.Normal),
            Font(R.font.playpensans_bold, FontWeight.Bold),
        ),
    )
    val PatrickHand = FontOption(
        "patrickhand", "Patrick Hand",
        FontFamily(Font(R.font.patrickhand_regular, FontWeight.Normal)),
    )

    val All = listOf(
        System, Inter, Poppins, Montserrat, Oswald, Lato, Raleway, Nunito,
        BebasNeue, PlaypenSans, PatrickHand,
    )

    fun familyFor(id: String): FontFamily =
        All.firstOrNull { it.id == id }?.family ?: FontFamily.Default

    fun isValid(id: String): Boolean = All.any { it.id == id }
}
