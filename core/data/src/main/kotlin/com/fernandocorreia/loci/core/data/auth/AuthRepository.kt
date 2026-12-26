package com.fernandocorreia.loci.core.data.auth

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.JwtInspector
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.Bare
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.storage.PendingInvite
import com.fernandocorreia.loci.core.storage.StoredSession
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.LoginResponse
import com.fernandocorreia.proto.loci.auth.confirmEmailChangeRequest
import com.fernandocorreia.proto.loci.auth.forgotPasswordRequest
import com.fernandocorreia.proto.loci.auth.loginRequest
import com.fernandocorreia.proto.loci.auth.registerRequest
import com.fernandocorreia.proto.loci.auth.resetPasswordRequest
import com.fernandocorreia.proto.loci.auth.verifyMFARequest
import javax.inject.Inject

public sealed interface SignInStep {
    public data object Done : SignInStep

    /** The account has a second factor: send it with [AuthRepository.verifyMfa] and this [token]. */
    public data class NeedsCode(val token: String) : SignInStep
}

public enum class SignUpResult {
    SignedIn,

    /** The account exists, but signing in to it failed: ask for the password again. */
    AccountCreated,
}

public sealed interface MfaAnswer {
    public data class Code(val code: String) : MfaAnswer

    public data class Recovery(val code: String) : MfaAnswer

    public companion object {
        private val fromTheApp = Regex("[0-9]{6}")

        /** Six digits, however they are spaced, are from the app. Anything else is a recovery code. */
        public fun of(typed: String): MfaAnswer {
            val digits = typed.filterNot { it.isWhitespace() }
            return if (fromTheApp.matches(digits)) Code(digits) else Recovery(typed.trim())
        }
    }
}

/** Signing in with email. */
public interface AuthRepository {
    public suspend fun signIn(email: String, password: String): ApiResult<SignInStep>

    /** Registering gives no session, so it signs in straight after. */
    public suspend fun signUp(email: String, username: String, password: String): ApiResult<SignUpResult>

    public suspend fun verifyMfa(token: String, answer: MfaAnswer): ApiResult<Unit>

    public suspend fun forgotPassword(email: String): ApiResult<Unit>

    /** With the [token] of the link `forgotPassword` sent. */
    public suspend fun resetPassword(token: String, newPassword: String): ApiResult<Unit>

    /** With the [token] of the link sent to the new address. */
    public suspend fun confirmEmailChange(token: String): ApiResult<Unit>
}

/** The bare client throughout: a wrong password is `UNAUTHENTICATED` too, and must not start a token refresh. */
internal class ConnectAuthRepository
@Inject
constructor(
    @Bare client: ProtocolClientInterface,
    private val sessions: Sessions,
    private val invite: PendingInvite,
) : AuthRepository {
    private val auth = AuthServiceClient(client)

    override suspend fun signIn(email: String, password: String): ApiResult<SignInStep> =
        signIn(email, password, isNewUser = false)

    override suspend fun signUp(email: String, username: String, password: String): ApiResult<SignUpResult> {
        val code = invite.code()
        val request = registerRequest {
            this.email = email.trim()
            this.username = username.trim()
            this.password = password
            code?.let { inviteCode = it }
        }
        val created = auth.register(request).toResult()
        if (created is ApiResult.Err) return created
        // Used, even if signing in fails now: the next account on this phone was not invited by it.
        invite.clear()
        val signedIn = signIn(email, password, isNewUser = true)
        val done = signedIn is ApiResult.Ok && signedIn.value == SignInStep.Done
        return ApiResult.Ok(if (done) SignUpResult.SignedIn else SignUpResult.AccountCreated)
    }

    override suspend fun verifyMfa(token: String, answer: MfaAnswer): ApiResult<Unit> {
        val request = verifyMFARequest {
            mfaToken = token
            when (answer) {
                is MfaAnswer.Code -> code = answer.code.trim()
                is MfaAnswer.Recovery -> recoveryCode = answer.code.trim()
            }
        }
        return when (val reply = auth.verifyMFA(request).toResult()) {
            is ApiResult.Ok -> keep(reply.value, isNewUser = false)
            is ApiResult.Err -> reply
        }
    }

    override suspend fun forgotPassword(email: String): ApiResult<Unit> =
        auth.forgotPassword(forgotPasswordRequest { this.email = email.trim() }).toResult().map {}

    override suspend fun resetPassword(token: String, newPassword: String): ApiResult<Unit> {
        val request = resetPasswordRequest {
            this.token = token.trim()
            this.newPassword = newPassword
        }
        return auth.resetPassword(request).toResult().map {}
    }

    override suspend fun confirmEmailChange(token: String): ApiResult<Unit> =
        auth.confirmEmailChange(confirmEmailChangeRequest { this.token = token.trim() }).toResult().map {}

    private suspend fun signIn(email: String, password: String, isNewUser: Boolean): ApiResult<SignInStep> {
        val request = loginRequest {
            this.email = email.trim()
            this.password = password
        }
        return when (val reply = auth.login(request).toResult()) {
            is ApiResult.Err -> reply
            is ApiResult.Ok ->
                if (reply.value.mfaRequired) ApiResult.Ok(SignInStep.NeedsCode(reply.value.mfaToken))
                else keep(reply.value, isNewUser).map { SignInStep.Done }
        }
    }

    private suspend fun keep(login: LoginResponse, isNewUser: Boolean): ApiResult<Unit> {
        val userId = login.userId.ifEmpty { JwtInspector.userId(login.accessToken).orEmpty() }
        val session = StoredSession(login.accessToken, login.refreshToken, userId, login.username)
        val kept = login.accessToken.isNotEmpty() && sessions.signedIn(session, isNewUser)
        if (kept) invite.clear()
        return if (kept) ApiResult.Ok(Unit) else ApiResult.Err(ApiError(ApiError.Kind.Other))
    }
}
