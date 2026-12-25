package com.fernandocorreia.loci.core.designsystem.text

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.domain.ApiError

/** A sentence for the screen: the server's own, or one of ours. */
public sealed interface UiText {
    public data class Plain(val text: String) : UiText

    public data class Resource(@param:StringRes val id: Int) : UiText
}

@Composable
public fun UiText.asString(): String =
    when (this) {
        is UiText.Plain -> text
        is UiText.Resource -> stringResource(id)
    }

/** What to show for a failed call; null when the person gave up. The server writes its sentences in lower case. */
public fun ApiError.toUiText(@StringRes fallback: Int): UiText? {
    val sentence = serverMessage
    return when {
        kind == ApiError.Kind.Cancelled -> null
        sentence != null -> UiText.Plain(sentence.replaceFirstChar { it.titlecase() })
        kind == ApiError.Kind.Offline -> UiText.Resource(R.string.error_offline)
        else -> UiText.Resource(fallback)
    }
}

/** What a form says above its fields. */
public data class Message(val text: UiText, val isError: Boolean)
