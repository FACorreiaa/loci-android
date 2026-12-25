package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.asString

/** A refusal is felt and spoken, not only shown, and the form scrolls to it: the keyboard may be in the way. */
@Composable
public fun FormMessage(message: Message?, modifier: Modifier = Modifier) {
    if (message == null) return
    val haptics = LocalHapticFeedback.current
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(message) {
        if (message.isError) haptics.performHapticFeedback(HapticFeedbackType.Reject)
        place.bringIntoView()
    }
    MessageBanner(message.text.asString(), message.isError, modifier.bringIntoViewRequester(place))
}
