package com.fernandocorreia.loci.core.data.auth

import com.connectrpc.BidirectionalStreamInterface
import com.connectrpc.ClientOnlyStreamInterface
import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.connectrpc.Headers
import com.connectrpc.MethodSpec
import com.connectrpc.ProtocolClientInterface
import com.connectrpc.ResponseMessage
import com.connectrpc.ServerOnlyStreamInterface
import com.connectrpc.UnaryBlockingCall
import com.connectrpc.http.Cancelable
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.storage.PendingInvite
import com.fernandocorreia.loci.core.storage.StoredSession
import com.fernandocorreia.proto.loci.auth.ConfirmEmailChangeRequest
import com.fernandocorreia.proto.loci.auth.ForgotPasswordRequest
import com.fernandocorreia.proto.loci.auth.LoginRequest
import com.fernandocorreia.proto.loci.auth.RegisterRequest
import com.fernandocorreia.proto.loci.auth.ResetPasswordRequest
import com.fernandocorreia.proto.loci.auth.VerifyMFARequest
import com.fernandocorreia.proto.loci.auth.loginResponse
import com.fernandocorreia.proto.loci.common.response
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AuthRepositoryTest {
    private val client = FakeClient()
    private val sessions = FakeSessions()
    private val invite = FakeInvite()
    private val repository = ConnectAuthRepository(client, sessions, invite)
    private val login = loginResponse {
        accessToken = "a"
        refreshToken = "r"
        userId = "u1"
        username = "ana"
    }
    private val stored = StoredSession("a", "r", "u1", "ana")

    @Test
    fun signsInWithATrimmedEmailAndThePasswordAsTyped() = runTest {
        client.replies["Login"] = login
        assertEquals(ApiResult.Ok(SignInStep.Done), repository.signIn(" ana@example.com ", " pass "))
        val sent = client.sent.single() as LoginRequest
        assertEquals("ana@example.com", sent.email)
        assertEquals(" pass ", sent.password)
        assertEquals(stored to false, sessions.kept)
    }

    @Test
    fun aSecondFactorKeepsNothingYet() = runTest {
        client.replies["Login"] = loginResponse {
            mfaRequired = true
            mfaToken = "challenge"
        }
        assertEquals(ApiResult.Ok(SignInStep.NeedsCode("challenge")), repository.signIn("a@b.co", "x"))
        assertEquals(null, sessions.kept)
    }

    @Test
    fun aRefusalKeepsTheServersMessage() = runTest {
        client.replies["Login"] = ConnectException(Code.UNAUTHENTICATED, "Wrong email or password")
        val error = ApiError(ApiError.Kind.Unauthorized, "Wrong email or password")
        assertEquals(ApiResult.Err(error), repository.signIn("a@b.co", "x"))
        assertEquals(1, client.sent.size)
    }

    @Test
    fun aPhoneThatCannotKeepTheSessionIsNotSignedIn() = runTest {
        client.replies["Login"] = login
        sessions.keeps = false
        assertTrue(repository.signIn("a@b.co", "x") is ApiResult.Err)
    }

    @Test
    fun signUpSignsInAsANewUser() = runTest {
        client.replies["Register"] = response {}
        client.replies["Login"] = login
        assertEquals(ApiResult.Ok(SignUpResult.SignedIn), repository.signUp(" a@b.co", " ana ", "pw"))
        val sent = client.sent.first() as RegisterRequest
        assertEquals("a@b.co", sent.email)
        assertEquals("ana", sent.username)
        assertFalse(sent.hasInviteCode())
        assertEquals(stored to true, sessions.kept)
    }

    @Test
    fun anAccountWithoutASessionAsksForThePasswordAgain() = runTest {
        client.replies["Register"] = response {}
        client.replies["Login"] = ConnectException(Code.UNAVAILABLE)
        assertEquals(ApiResult.Ok(SignUpResult.AccountCreated), repository.signUp("a@b.co", "ana", "pw"))
    }

    @Test
    fun aRefusedSignUpDoesNotTryToSignIn() = runTest {
        client.replies["Register"] = ConnectException(Code.ALREADY_EXISTS, "taken")
        assertTrue(repository.signUp("a@b.co", "ana", "pw") is ApiResult.Err)
        assertEquals(1, client.sent.size)
    }

    @Test
    fun theCodeAndTheRecoveryCodeAreNeverSentTogether() = runTest {
        client.replies["VerifyMFA"] = login
        assertEquals(ApiResult.Ok(Unit), repository.verifyMfa("challenge", MfaAnswer.Code(" 123456 ")))
        assertEquals(ApiResult.Ok(Unit), repository.verifyMfa("challenge", MfaAnswer.Recovery("abcd")))
        val (code, recovery) = client.sent.map { it as VerifyMFARequest }
        assertEquals("123456", code.code)
        assertFalse(code.hasRecoveryCode())
        assertEquals("abcd", recovery.recoveryCode)
        assertFalse(recovery.hasCode())
        assertEquals("challenge", recovery.mfaToken)
        assertEquals(stored to false, sessions.kept)
    }

    @Test
    fun asksForAResetWithATrimmedEmail() = runTest {
        client.replies["ForgotPassword"] = response {}
        assertEquals(ApiResult.Ok(Unit), repository.forgotPassword(" a@b.co "))
        assertEquals("a@b.co", (client.sent.single() as ForgotPasswordRequest).email)
    }

    @Test
    fun signUpSendsTheInviteOnceEvenIfSigningInFails() = runTest {
        invite.remember("inv1")
        client.replies["Register"] = response {}
        client.replies["Login"] = ConnectException(Code.UNAVAILABLE)
        repository.signUp("a@b.co", "ana", "pw")
        assertEquals("inv1", (client.sent.first() as RegisterRequest).inviteCode)
        assertEquals(null, invite.code())
    }

    @Test
    fun aRefusedSignUpKeepsTheInvite() = runTest {
        invite.remember("inv1")
        client.replies["Register"] = ConnectException(Code.ALREADY_EXISTS, "taken")
        repository.signUp("a@b.co", "ana", "pw")
        assertEquals("inv1", invite.code())
    }

    @Test
    fun signingInDropsTheInviteAndAWrongPasswordDoesNot() = runTest {
        invite.remember("inv1")
        client.replies["Login"] = ConnectException(Code.UNAUTHENTICATED)
        repository.signIn("a@b.co", "x")
        assertEquals("inv1", invite.code())
        client.replies["Login"] = login
        repository.signIn("a@b.co", "x")
        assertEquals(null, invite.code())
    }

    @Test
    fun theEmailLinksSendTheirToken() = runTest {
        client.replies["ResetPassword"] = response {}
        client.replies["ConfirmEmailChange"] = response {}
        assertEquals(ApiResult.Ok(Unit), repository.resetPassword(" t1 ", " new password "))
        assertEquals(ApiResult.Ok(Unit), repository.confirmEmailChange(" t2 "))
        val reset = client.sent.first() as ResetPasswordRequest
        assertEquals("t1", reset.token)
        assertEquals(" new password ", reset.newPassword)
        assertEquals("t2", (client.sent.last() as ConfirmEmailChangeRequest).token)
    }

    private class FakeInvite : PendingInvite {
        private var kept: String? = null

        override suspend fun remember(code: String) {
            kept = code
        }

        override suspend fun code(): String? = kept

        override suspend fun clear() {
            kept = null
        }
    }

    private class FakeSessions : Sessions {
        override val phase = MutableStateFlow<SessionPhase>(SessionPhase.SignedOut)
        var kept: Pair<StoredSession, Boolean>? = null
        var keeps = true

        override suspend fun start() = Unit

        override suspend fun signedIn(session: StoredSession, isNewUser: Boolean): Boolean {
            if (keeps) kept = session to isNewUser
            return keeps
        }

        override suspend fun signOut() = Unit
    }

    /** Replies by method name: a message, or the exception to fail with. */
    private class FakeClient : ProtocolClientInterface {
        val replies = mutableMapOf<String, Any>()
        val sent = mutableListOf<Any>()

        override suspend fun <Input : Any, Output : Any> unary(
            request: Input,
            headers: Headers,
            methodSpec: MethodSpec<Input, Output>,
        ): ResponseMessage<Output> {
            sent += request
            return when (val reply = replies.getValue(methodSpec.path.substringAfterLast('/'))) {
                is ConnectException -> ResponseMessage.Failure(reply, emptyMap(), emptyMap())
                else -> {
                    val message = requireNotNull(methodSpec.responseClass.java.cast(reply))
                    ResponseMessage.Success(message, emptyMap(), emptyMap())
                }
            }
        }

        override fun <Input : Any, Output : Any> unary(
            request: Input,
            headers: Headers,
            methodSpec: MethodSpec<Input, Output>,
            onResult: (ResponseMessage<Output>) -> Unit,
        ): Cancelable = error("not used")

        override fun <Input : Any, Output : Any> unaryBlocking(
            request: Input,
            headers: Headers,
            methodSpec: MethodSpec<Input, Output>,
        ): UnaryBlockingCall<Output> = error("not used")

        override suspend fun <Input : Any, Output : Any> stream(
            headers: Headers,
            methodSpec: MethodSpec<Input, Output>,
        ): BidirectionalStreamInterface<Input, Output> = error("not used")

        override suspend fun <Input : Any, Output : Any> serverStream(
            headers: Headers,
            methodSpec: MethodSpec<Input, Output>,
        ): ServerOnlyStreamInterface<Input, Output> = error("not used")

        override suspend fun <Input : Any, Output : Any> clientStream(
            headers: Headers,
            methodSpec: MethodSpec<Input, Output>,
        ): ClientOnlyStreamInterface<Input, Output> = error("not used")
    }
}
