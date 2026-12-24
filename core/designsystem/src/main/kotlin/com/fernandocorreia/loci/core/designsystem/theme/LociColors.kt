@file:Suppress("MagicNumber", "LongParameterList")

package com.fernandocorreia.loci.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * "Explore your way" in sRGB, the same values as iOS `LociTheme.swift` and the web's `themes.css`. Change
 * `loci-client/docs/NATIVE_DESIGN.md` first.
 */
@Immutable
public data class LociColors(
    val background: Color,
    val foreground: Color,
    val card: Color,
    /** Actions, selection and coral text. */
    val primary: Color,
    val onPrimary: Color,
    /** Chips, raised fills, the active tab. */
    val secondary: Color,
    val muted: Color,
    val mutedForeground: Color,
    /** Fills and marks only. Never text: on cream it reads at 2.5:1. */
    val accent: Color,
    /** Warm: discovery, in-season, achievements. */
    val lantern: Color,
    /** Cool: info, spatial data, routes. */
    val holo: Color,
    val success: Color,
    val destructive: Color,
    val border: Color,
    val bronze: Color,
    val silver: Color,
    val gold: Color,
    val platinum: Color,
) {
    public companion object {
        /** Hero bands and the launch screen, in both appearances. */
        public val Obsidian: Color = Color(0xFF11161D)

        /** Text on [Obsidian]. */
        public val OnObsidian: Color = Color(0xFFF7F1E9)

        /** A coral fill that carries a white label in both appearances. */
        public val PrimaryFill: Color = Color(0xFFB8452E)

        public val Light: LociColors =
            LociColors(
                background = Color(0xFFFBF6EF),
                foreground = Color(0xFF151B23),
                card = Color(0xFFFFFFFF),
                primary = Color(0xFFB8452E),
                onPrimary = Color(0xFFFFFFFF),
                secondary = Color(0xFFF1EADF),
                muted = Color(0xFFF3ECE2),
                mutedForeground = Color(0xFF5A6472),
                accent = Color(0xFFF47B5D),
                lantern = Color(0xFF9B5B17),
                holo = Color(0xFF3F6A92),
                success = Color(0xFF1F7A4D),
                destructive = Color(0xFFB32D29),
                border = Color(0xFFE4DACD),
                bronze = Color(0xFFB16A2F),
                silver = Color(0xFF7A8590),
                gold = Color(0xFFBD890F),
                platinum = Color(0xFF508C9B),
            )

        public val Dark: LociColors =
            LociColors(
                background = Obsidian,
                foreground = OnObsidian,
                card = Color(0xFF1B222D),
                primary = Color(0xFFF47B5D),
                onPrimary = Obsidian,
                secondary = Color(0xFF232D38),
                muted = Color(0xFF1D252F),
                mutedForeground = Color(0xFFA4ACB7),
                accent = Color(0xFFF8A781),
                lantern = Color(0xFFFBBB7E),
                holo = Color(0xFF7A9CC2),
                success = Color(0xFF4CB882),
                destructive = Color(0xFFF0615C),
                border = Color(0xFF2A3441),
                bronze = Color(0xFFD8935A),
                silver = Color(0xFFAFB8C0),
                gold = Color(0xFFF2C036),
                platinum = Color(0xFF94C7D1),
            )
    }
}

/** Colours of pins, routes and stamps on the map, the same in both appearances. */
public object MapColors {
    private val days =
        listOf(0xFFE2664A, 0xFF2F7D6E, 0xFFB07A2A, 0xFF7A5CA8, 0xFF4A7CB0, 0xFF8C6248, 0xFF5E8C3A, 0xFFA34F72).map {
            Color(it)
        }

    public val Cluster: Color = Color(0xFFAE3722)
    public val Ungrouped: Color = Color(0xFF6E7A82)

    /** Text on a day-coloured pin or stamp: the light paper in both appearances. */
    public val StampInk: Color = Color(0xFFFBF6EF)

    /** The server's 1-based day, as on the web and iOS: day 1 is teal, and a list with no days is day 0, coral. */
    public fun day(day: Int): Color = days[day.coerceAtLeast(0) % days.size]
}
