package com.fernandocorreia.loci.core.network

import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.connectrpc.ResponseMessage
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiError.Kind
import com.fernandocorreia.loci.core.domain.ApiResult
import java.io.IOException

/** The reply as an [ApiResult]. */
public fun <T> ResponseMessage<T>.toResult(): ApiResult<T> =
    when (this) {
        is ResponseMessage.Success -> ApiResult.Ok(message)
        is ResponseMessage.Failure -> ApiResult.Err(cause.toApiError())
    }

/** The same for the exception a stream ends with. */
public fun ConnectException.toApiError(): ApiError {
    val kind =
        when (code) {
            Code.UNAUTHENTICATED -> Kind.Unauthorized
            Code.PERMISSION_DENIED -> Kind.Forbidden
            Code.NOT_FOUND -> Kind.NotFound
            Code.ALREADY_EXISTS,
            Code.ABORTED -> Kind.Conflict
            Code.UNAVAILABLE,
            Code.DEADLINE_EXCEEDED -> Kind.Offline
            Code.UNIMPLEMENTED -> Kind.Unimplemented
            Code.CANCELED -> Kind.Cancelled
            Code.RESOURCE_EXHAUSTED -> Kind.Quota
            else -> if (exception is IOException) Kind.Offline else Kind.Other
        }
    // When the call never reached the server, the message is the network library's own.
    val sentence = message?.takeIf { exception == null && it.isNotBlank() }
    val reason = metadata.entries.firstOrNull { it.key.equals(QUOTA_REASON, ignoreCase = true) }?.value?.firstOrNull()
    return ApiError(kind, sentence, reason?.lowercase())
}

private const val QUOTA_REASON = "x-loci-quota-reason"
