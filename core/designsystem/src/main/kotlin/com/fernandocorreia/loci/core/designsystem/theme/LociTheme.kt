package com.fernandocorreia.loci.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { LociColors.Light }
private val LocalSpacing = staticCompositionLocalOf { Spacing() }
private val LocalRadii = staticCompositionLocalOf { Radii() }
private val LocalTextStyles = staticCompositionLocalOf { LociTextStyles() }
private val LocalReduceMotion = staticCompositionLocalOf { false }
private val typography = lociTypography()
private val shapes = Radii().materialShapes()
private val lightScheme = LociColors.Light.scheme(dark = false)
private val darkScheme = LociColors.Dark.scheme(dark = true)

/**
 * The app theme: the brand tokens as a Material 3 scheme, no dynamic colour. It follows the phone's appearance, as iOS
 * does; pass [dark] for a part that is always obsidian, such as a hero.
 */
@Composable
public fun LociTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalColors provides if (dark) LociColors.Dark else LociColors.Light,
        LocalReduceMotion provides rememberReduceMotion(),
    ) {
        MaterialTheme(
            colorScheme = if (dark) darkScheme else lightScheme,
            typography = typography,
            shapes = shapes,
        ) {
            // Material sets this only inside a Surface; without it, text on a hero stays black in dark.
            CompositionLocalProvider(LocalContentColor provides LociTheme.colors.foreground, content = content)
        }
    }
}

/** Tokens Material 3 has no slot for. */
public object LociTheme {
    public val colors: LociColors
        @Composable @ReadOnlyComposable get() = LocalColors.current

    public val spacing: Spacing
        @Composable @ReadOnlyComposable get() = LocalSpacing.current

    public val radii: Radii
        @Composable @ReadOnlyComposable get() = LocalRadii.current

    public val textStyles: LociTextStyles
        @Composable @ReadOnlyComposable get() = LocalTextStyles.current

    /** Whether the phone has animations turned off: then only short fades, and nothing moves. */
    public val reduceMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReduceMotion.current
}

/**
 * Every slot is mapped, so no default Material component (Snackbar, tonal Surface, pickers) falls back to the baseline
 * purple. Field and button edges need 3:1, which `border` does not reach: they use `mutedForeground`, and `border` is
 * for dividers and cards.
 */
internal fun LociColors.scheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val other = if (dark) LociColors.Light else LociColors.Dark
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = secondary,
        onPrimaryContainer = foreground,
        inversePrimary = other.primary,
        secondary = holo,
        onSecondary = onPrimary,
        secondaryContainer = secondary,
        onSecondaryContainer = foreground,
        tertiary = lantern,
        onTertiary = onPrimary,
        tertiaryContainer = secondary,
        onTertiaryContainer = foreground,
        background = background,
        onBackground = foreground,
        surface = background,
        onSurface = foreground,
        surfaceVariant = muted,
        onSurfaceVariant = mutedForeground,
        surfaceTint = primary,
        inverseSurface = foreground,
        inverseOnSurface = background,
        surfaceDim = background,
        surfaceBright = card,
        surfaceContainerLowest = background,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = muted,
        error = destructive,
        onError = onPrimary,
        errorContainer = muted,
        onErrorContainer = destructive,
        outline = mutedForeground,
        outlineVariant = border,
        scrim = LociColors.Obsidian,
    )
}
