package com.fernandocorreia.loci.core.data.account

import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.data.FakeSessions
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.SignOutReason
import com.fernandocorreia.proto.loci.auth.changeEmailRequest
import com.fernandocorreia.proto.loci.auth.changePasswordRequest
import com.fernandocorreia.proto.loci.common.response
import com.fernandocorreia.proto.loci.user.deleteAccountRequest
import com.fernandocorreia.proto.loci.user.exportUserDataResponse
import com.google.protobuf.ByteString
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The calls that touch the session itself: the password, the address, the account's data. */
@OptIn(ExperimentalCoroutinesApi::class)
class SecurityRepositoryTest {
    private val client = FakeClient()
    private val sessions = FakeSessions().apply { phase.value = SessionPhase.SignedIn("u1", "ana") }
    private val security = ConnectSecurityRepository(client, sessions)
    private val data = ConnectAccountDataRepository(client, sessions)

    @Test
    fun aNewPasswordSignsThisPhoneOutToo() = runTest {
        client.replies["ChangePassword"] = response {}
        assertEquals(ApiResult.Ok(Unit), security.changePassword("old-one-1", "New-one-1"))
        val expected = changePasswordRequest {
            oldPassword = "old-one-1"
            newPassword = "New-one-1"
        }
        assertEquals(listOf<Any>(expected), client.sent)
        assertEquals(listOf(SignOutReason.PasswordChanged), sessions.signOuts)
    }

    @Test
    fun aRefusedPasswordKeepsTheSession() = runTest {
        client.replies["ChangePassword"] = ConnectException(Code.UNAUTHENTICATED, "invalid or expired credentials")
        assertTrue(security.changePassword("wrong-one", "New-one-1") is ApiResult.Err)
        assertTrue(sessions.signOuts.isEmpty())
    }

    @Test
    fun leavingThePageStillSignsOut() = runTest {
        val reply = CompletableDeferred<Unit>()
        client.replies["ChangePassword"] = response {}
        client.before = { reply.await() }
        val page = launch { security.changePassword("old-one-1", "New-one-1") }
        runCurrent()
        page.cancel()
        reply.complete(Unit)
        runCurrent()
        assertEquals(listOf(SignOutReason.PasswordChanged), sessions.signOuts)
    }

    @Test
    fun anotherAccountThatSignedInMeanwhileStays() = runTest {
        client.replies["DeleteAccount"] = response {}
        client.before = { sessions.phase.value = SessionPhase.SignedIn("u2", "ben") }
        data.deleteAccount()
        assertTrue(sessions.signOuts.isEmpty())
    }

    /** iOS: `AuthEdgesTests.emailChangeRulesAndRequest`. */
    @Test
    fun aNewAddressIsSentTrimmedAndInLowerCase() = runTest {
        client.replies["ChangeEmail"] = response {}
        security.changeEmail("secret12", " New@Example.com ")
        val expected = changeEmailRequest {
            password = "secret12"
            newEmail = "new@example.com"
        }
        assertEquals(listOf<Any>(expected), client.sent)
        assertTrue(sessions.signOuts.isEmpty())
    }

    @Test
    fun deletingTheAccountEndsTheSessionWithoutALogout() = runTest {
        client.replies["DeleteAccount"] = response {}
        assertEquals(ApiResult.Ok(Unit), data.deleteAccount())
        assertEquals(listOf<Any>(deleteAccountRequest { confirmation = "DELETE" }), client.sent)
        assertEquals(listOf(SignOutReason.AccountDeleted), sessions.signOuts)
    }

    @Test
    fun theExportKeepsTheServersNameAndBytes() = runTest {
        client.replies["ExportUserData"] = exportUserDataResponse {
            data = ByteString.copyFromUtf8("{}")
            filename = "mine.json"
        }
        val export = (data.export() as ApiResult.Ok).value
        assertEquals("mine.json", export.fileName)
        assertEquals("{}", export.content.decodeToString())
        client.replies["ExportUserData"] = exportUserDataResponse {}
        assertEquals("loci-data-export.json", (data.export() as ApiResult.Ok).value.fileName)
    }
}
