package com.fernandocorreia.loci.core.network

import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.connectrpc.ResponseMessage
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiError.Kind
import com.fernandocorreia.loci.core.domain.ApiResult
import java.net.UnknownHostException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ApiCallTest {
    @Test
    fun everyCodeHasAKind() {
        val special =
            mapOf(
                Code.UNAUTHENTICATED to Kind.Unauthorized,
                Code.PERMISSION_DENIED to Kind.Forbidden,
                Code.NOT_FOUND to Kind.NotFound,
                Code.ALREADY_EXISTS to Kind.Conflict,
                Code.ABORTED to Kind.Conflict,
                Code.UNAVAILABLE to Kind.Offline,
                Code.DEADLINE_EXCEEDED to Kind.Offline,
                Code.UNIMPLEMENTED to Kind.Unimplemented,
                Code.CANCELED to Kind.Cancelled,
                Code.RESOURCE_EXHAUSTED to Kind.Quota,
            )
        Code.entries.forEach { code ->
            assertEquals(special[code] ?: Kind.Other, ConnectException(code).toApiError().kind, code.name)
        }
    }

    @Test
    fun keepsTheServersSentenceButNotTheNetworkLibrarys() {
        assertEquals(
            "Wrong password",
            ConnectException(Code.UNAUTHENTICATED, "Wrong password").toApiError().serverMessage,
        )
        val offline = UnknownHostException("Unable to resolve host \"api\"")
        val error = ConnectException(Code.UNKNOWN, offline.message, offline).toApiError()
        assertEquals(ApiError(Kind.Offline), error)
    }

    @Test
    fun readsTheQuotaReasonFromTheHeader() {
        val headers = mapOf("X-Loci-Quota-Reason" to listOf("Fair_Use"))
        assertEquals("fair_use", ConnectException(Code.RESOURCE_EXHAUSTED, metadata = headers).toApiError().quotaReason)
    }

    @Test
    fun turnsAReplyIntoAResult() {
        assertEquals(ApiResult.Ok("hi"), ResponseMessage.Success("hi", emptyMap(), emptyMap()).toResult())
        val failure = ResponseMessage.Failure<String>(ConnectException(Code.NOT_FOUND), emptyMap(), emptyMap())
        assertEquals(ApiResult.Err(ApiError(Kind.NotFound)), failure.toResult())
    }
}
