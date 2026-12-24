package com.fernandocorreia.loci.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Corner radii, matching iOS `LociTheme`. */
@Immutable
public data class Radii(
    /** The best day's fill and other groups inside a card. */
    val inset: Dp = 10.dp,
    /** Cards, fields and buttons. */
    val card: Dp = 12.8.dp,
    val hero: Dp = 14.4.dp,
    /** A chat bubble. */
    val bubble: Dp = 24.dp,
)

internal fun Radii.materialShapes(): Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(inset),
        small = RoundedCornerShape(inset),
        medium = RoundedCornerShape(card),
        large = RoundedCornerShape(hero),
        extraLarge = RoundedCornerShape(bubble),
    )
