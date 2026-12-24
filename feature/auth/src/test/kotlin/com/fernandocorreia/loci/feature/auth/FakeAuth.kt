package com.fernandocorreia.loci.feature.auth

import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.data.auth.SignInStep
import com.fernandocorreia.loci.core.data.auth.SignUpResult
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult

internal fun <T> refused(kind: ApiError.Kind, message: String? = null): ApiResult<T> =
    ApiResult.Err(ApiError(kind, message))

/** Records what it was asked, and answers what the test set. */
internal class FakeAuth : AuthRepository {
    val asked = mutableListOf<String>()
    var onSignIn: suspend () -> ApiResult<SignInStep> = { ApiResult.Ok(SignInStep.Done) }
    var onSignUp: suspend () -> ApiResult<SignUpResult> = { ApiResult.Ok(SignUpResult.SignedIn) }
    var onVerify: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }
    var onForgot: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }
    var onEmailLink: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun signIn(email: String, password: String): ApiResult<SignInStep> {
        asked += "sign in $email $password"
        return onSignIn()
    }

    override suspend fun signUp(email: String, username: String, password: String): ApiResult<SignUpResult> {
        asked += "sign up $email $username $password"
        return onSignUp()
    }

    override suspend fun verifyMfa(token: String, answer: MfaAnswer): ApiResult<Unit> {
        asked += "verify $token $answer"
        return onVerify()
    }

    override suspend fun forgotPassword(email: String): ApiResult<Unit> {
        asked += "forgot $email"
        return onForgot()
    }

    override suspend fun resetPassword(token: String, newPassword: String): ApiResult<Unit> {
        asked += "reset $token $newPassword"
        return onEmailLink()
    }

    override suspend fun confirmEmailChange(token: String): ApiResult<Unit> {
        asked += "confirm $token"
        return onEmailLink()
    }
}
