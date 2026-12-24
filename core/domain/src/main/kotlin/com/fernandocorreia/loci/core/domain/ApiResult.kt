package com.fernandocorreia.loci.core.domain

/** What an API call came to. */
public sealed interface ApiResult<out T> {
    public data class Ok<out T>(val value: T) : ApiResult<T>

    public data class Err(val error: ApiError) : ApiResult<Nothing>
}

public inline fun <T, R> ApiResult<T>.map(change: (T) -> R): ApiResult<R> =
    when (this) {
        is ApiResult.Ok -> ApiResult.Ok(change(value))
        is ApiResult.Err -> this
    }

/**
 * Why a call failed. [serverMessage] is the server's own sentence and is shown when there is one. For a [Kind.Quota],
 * decide by [quotaReason], never by the message.
 */
public data class ApiError(val kind: Kind, val serverMessage: String? = null, val quotaReason: String? = null) {
    public enum class Kind {
        /** No valid session, or a wrong password at sign-in. */
        Unauthorized,
        Forbidden,
        NotFound,
        Conflict,

        /** The server could not be reached, or did not answer in time. */
        Offline,

        /** The server has this feature switched off: hide it, show no error. */
        Unimplemented,
        Quota,

        /** The person gave up. Show nothing. */
        Cancelled,
        Other,
    }
}
