package com.fernandocorreia.loci.feature.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fernandocorreia.loci.core.domain.ApiError

/** A sentence for the screen: the server's own, or one of ours. */
internal sealed interface UiText {
    data class Plain(val text: String) : UiText

    data class Resource(@param:StringRes val id: Int) : UiText
}

@Composable
internal fun UiText.asString(): String =
    when (this) {
        is UiText.Plain -> text
        is UiText.Resource -> stringResource(id)
    }

/** What to show for a failed call; null when the person gave up. The server writes its sentences in lower case. */
internal fun ApiError.toUiText(@StringRes fallback: Int): UiText? {
    val sentence = serverMessage
    return when {
        kind == ApiError.Kind.Cancelled -> null
        sentence != null -> UiText.Plain(sentence.replaceFirstChar { it.titlecase() })
        kind == ApiError.Kind.Offline -> UiText.Resource(R.string.error_offline)
        else -> UiText.Resource(fallback)
    }
}
