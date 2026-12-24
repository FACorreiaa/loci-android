package com.fernandocorreia.loci.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.TextUnit
import com.fernandocorreia.loci.core.designsystem.theme.LociColors
import com.fernandocorreia.loci.core.designsystem.theme.MapColors
import com.fernandocorreia.loci.core.designsystem.theme.lociTypography
import com.fernandocorreia.loci.core.designsystem.theme.scheme
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The same values as iOS `LociTheme.swift`. */
class ThemeTokensTest {
    private fun Color.hex(): String = "#%06X".format(toArgb() and 0xFFFFFF)

    @Test
    fun `colours match iOS`() {
        assertEquals("#FBF6EF", LociColors.Light.background.hex())
        assertEquals("#11161D", LociColors.Dark.background.hex())
        assertEquals("#B8452E", LociColors.Light.primary.hex())
        assertEquals("#F47B5D", LociColors.Dark.primary.hex())
        assertEquals("#B32D29", LociColors.Light.destructive.hex())
        assertEquals("#F0615C", LociColors.Dark.destructive.hex())
    }

    @Test
    fun `map days pick the same colour as iOS and the web`() {
        assertEquals("#E2664A", MapColors.day(0).hex())
        assertEquals("#2F7D6E", MapColors.day(1).hex())
        assertEquals("#A34F72", MapColors.day(7).hex())
        assertEquals(MapColors.day(0), MapColors.day(8))
        assertEquals(MapColors.day(0), MapColors.day(-3))
    }

    @Test
    fun `Material styles carry no letter spacing, as on iOS`() {
        val styles = with(lociTypography()) { listOf(displayLarge, titleMedium, bodyLarge, bodyMedium, labelLarge) }
        styles.forEach { assertEquals(TextUnit.Unspecified, it.letterSpacing) }
    }

    private fun Color.contrastWith(other: Color, background: Color): Double {
        val l1 = compositeOver(background).luminance() + CONTRAST_OFFSET
        val l2 = other.compositeOver(background).luminance() + CONTRAST_OFFSET
        return maxOf(l1, l2).toDouble() / minOf(l1, l2)
    }

    @Test
    fun `the Material scheme meets WCAG AA in both modes`() {
        for (dark in listOf(false, true)) {
            val scheme = (if (dark) LociColors.Dark else LociColors.Light).scheme(dark)
            val bg = scheme.background
            val text =
                mapOf(
                    "onBackground" to (scheme.onBackground to scheme.background),
                    "onSurface" to (scheme.onSurface to scheme.surface),
                    "onSurfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceContainer),
                    "onPrimary" to (scheme.onPrimary to scheme.primary),
                    "onSecondary" to (scheme.onSecondary to scheme.secondary),
                    "onPrimaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
                    "onTertiary" to (scheme.onTertiary to scheme.tertiary),
                    "white on the coral fill" to (Color.White to LociColors.PrimaryFill),
                    "onError" to (scheme.onError to scheme.error),
                    "onErrorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
                    "inverseOnSurface" to (scheme.inverseOnSurface to scheme.inverseSurface),
                    "primary on surface" to (scheme.primary to scheme.surface),
                )
            text.forEach { (name, pair) ->
                val ratio = pair.first.contrastWith(pair.second, bg)
                assertTrue(ratio >= TEXT_CONTRAST, "$name in ${if (dark) "dark" else "light"} is $ratio")
            }
            val outline = scheme.outline.contrastWith(scheme.surface, bg)
            assertTrue(outline >= CONTROL_CONTRAST, "outline in ${if (dark) "dark" else "light"} is $outline")
        }
    }

    private companion object {
        const val CONTRAST_OFFSET = 0.05f
        const val TEXT_CONTRAST = 4.5
        const val CONTROL_CONTRAST = 3.0
    }
}
