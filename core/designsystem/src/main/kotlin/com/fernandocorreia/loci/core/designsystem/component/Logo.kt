package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.designsystem.theme.LociColors
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** The mark, the wordmark and "Explore your way" under it: the name of the app on the sign-in screen. */
@Composable
public fun Lockup(modifier: Modifier = Modifier, height: Dp = 88.dp) {
    val dark = LociTheme.colors == LociColors.Dark
    Image(
        painter = painterResource(if (dark) R.drawable.loci_lockup_on_dark else R.drawable.loci_lockup_on_light),
        contentDescription = stringResource(R.string.brand_lockup),
        modifier = modifier.height(height),
    )
}

/** The mark and the wordmark, in the letters that read on the current theme. */
@Composable
public fun Logo(modifier: Modifier = Modifier, height: Dp = 40.dp) {
    val dark = LociTheme.colors == LociColors.Dark
    Image(
        painter = painterResource(if (dark) R.drawable.loci_logo_on_dark else R.drawable.loci_logo_on_light),
        contentDescription = stringResource(R.string.brand_name),
        modifier = modifier.height(height),
    )
}
