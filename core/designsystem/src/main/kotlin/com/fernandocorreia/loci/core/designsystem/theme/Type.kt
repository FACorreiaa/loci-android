@file:Suppress("MagicNumber")

package com.fernandocorreia.loci.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.fernandocorreia.loci.core.designsystem.R

private val weights =
    listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** Each weight names its variation: without one, Outfit's file draws Thin. */
private fun variable(resource: Int): FontFamily =
    FontFamily(
        weights.map { weight ->
            Font(resource, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
        }
    )

/** Outfit, the wordmark's face: titles and brand moments. */
public val OutfitFamily: FontFamily = variable(R.font.outfit)

/** DM Sans: every other text. */
public val DmSansFamily: FontFamily = variable(R.font.dm_sans)

/** Space Mono: coordinates, stop numbers, status. */
public val SpaceMonoFamily: FontFamily =
    FontFamily(
        Font(R.font.space_mono_regular, FontWeight.Normal),
        Font(R.font.space_mono_bold, FontWeight.Bold),
    )

/**
 * Sofia Sans Extra Condensed: a place's name on its hero, upper case only. The file holds a subset of letters, so check
 * a title against it first.
 */
public val PlaceTitleFamily: FontFamily =
    FontFamily(Font(R.font.sofia_sans_extra_condensed_title, FontWeight.ExtraBold))

private fun outfit(size: Int, line: Int) =
    TextStyle(fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold, fontSize = size.sp, lineHeight = line.sp)

private fun dmSans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = DmSansFamily, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

/** Styles Material 3 has no slot for. */
@Immutable
public data class LociTextStyles(
    /** Uppercase it with the current locale. */
    val coordinate: TextStyle =
        TextStyle(fontFamily = SpaceMonoFamily, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 1.2.sp),
    val placeTitle: TextStyle =
        TextStyle(
            fontFamily = PlaceTitleFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 64.sp,
            lineHeight = 60.sp,
        ),
)

/** iOS's sizes in Material's slots: Outfit from titleLarge up, DM Sans below it, and no letter spacing. */
internal fun lociTypography(): Typography =
    Typography(
        displayLarge = outfit(40, 48),
        displayMedium = outfit(36, 43),
        displaySmall = outfit(34, 41),
        headlineLarge = outfit(28, 34),
        headlineMedium = outfit(26, 32),
        headlineSmall = outfit(24, 30),
        titleLarge = outfit(22, 28),
        titleMedium = dmSans(17, 22, FontWeight.Medium),
        titleSmall = dmSans(15, 20, FontWeight.Medium),
        bodyLarge = dmSans(16, 22),
        bodyMedium = dmSans(15, 20),
        bodySmall = dmSans(12, 16),
        labelLarge = dmSans(16, 20, FontWeight.Medium),
        labelMedium = dmSans(13, 18, FontWeight.Medium),
        labelSmall = dmSans(11, 14, FontWeight.Medium),
    )
