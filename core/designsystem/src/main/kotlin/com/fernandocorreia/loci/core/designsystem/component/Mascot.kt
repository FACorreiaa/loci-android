package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

private const val HALF_BOB_MILLIS = 2_000
private const val BOB_DP = -2f

/**
 * The explorer, sized by [width]. TalkBack skips it: the sentence beside it says what happened. With [idle] it bobs
 * slowly, unless the phone's animations are off.
 */
@Composable
public fun Mascot(modifier: Modifier = Modifier, width: Dp = 120.dp, idle: Boolean = false) {
    Image(
        painter = painterResource(R.drawable.loci_mascot),
        contentDescription = null,
        contentScale = ContentScale.FillWidth,
        modifier = (if (idle && !LociTheme.reduceMotion) modifier.bob() else modifier).width(width),
    )
}

@Composable
private fun Modifier.bob(): Modifier {
    val lift by
        rememberInfiniteTransition(label = "mascot")
            .animateFloat(
                initialValue = 0f,
                targetValue = BOB_DP,
                animationSpec = infiniteRepeatable(tween(HALF_BOB_MILLIS, easing = EaseInOut), RepeatMode.Reverse),
                label = "bob",
            )
    return graphicsLayer { translationY = lift * density }
}
