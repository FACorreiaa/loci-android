package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.data.auth.SignInStep
import com.fernandocorreia.loci.core.data.auth.SignUpResult
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError.Kind
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.session.SignOutReason
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {
    private val auth = FakeAuth()
    private val viewModel by lazy { SignInViewModel(auth) }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun askingWithoutAPasswordNeverReachesTheServer() {
        fill(password = "")
        viewModel.submit()
        assertEquals(error(R.string.error_sign_in_empty), state.message)
        assertTrue(auth.asked.isEmpty())
    }

    @Test
    fun saysOnceWhyTheLastSessionEnded() {
        viewModel.explain(null)
        assertNull(state.message)
        viewModel.explain(SignOutReason.PasswordChanged)
        assertEquals(Message(UiText.Resource(R.string.signed_out_password), isError = false), state.message)
        fill(password = "")
        viewModel.submit()
        viewModel.explain(SignOutReason.PasswordChanged)
        assertEquals(error(R.string.error_sign_in_empty), state.message, "a rotation brings nothing back")
        fill()
        viewModel.submit()
        viewModel.explain(SignOutReason.PasswordChanged)
        val again = Message(UiText.Resource(R.string.signed_out_password), isError = false)
        assertEquals(again, state.message, "the next session may end the same way")
    }

    @Test
    fun signsIn() {
        fill()
        viewModel.submit()
        assertEquals(listOf("sign in ana@example.com secret"), auth.asked)
        assertForgotten()
    }

    @Test
    fun twoTapsAreOneRequest() {
        auth.onSignIn = { awaitCancellation() }
        fill()
        viewModel.submit()
        viewModel.submit()
        viewModel.switchMode(isSignUp = true)
        assertEquals(1, auth.asked.size)
        assertTrue(state.isLoading)
        assertFalse(state.isSignUp, "the form cannot change under a request")
    }

    @Test
    fun aRefusalShowsTheServersSentence() {
        auth.onSignIn = { refused(Kind.Unauthorized, "invalid or expired credentials") }
        fill()
        viewModel.submit()
        assertEquals(Message(UiText.Plain("Invalid or expired credentials"), isError = true), state.message)
        assertFalse(state.isLoading)
    }

    @Test
    fun noNetworkAndNoSentenceUseOurs() {
        fill()
        auth.onSignIn = { refused(Kind.Offline) }
        viewModel.submit()
        assertEquals(error(DesignR.string.error_offline), state.message)
        auth.onSignIn = { refused(Kind.Other) }
        viewModel.submit()
        assertEquals(error(R.string.error_sign_in), state.message)
    }

    @Test
    fun aSecondFactorAsksForItsCode() {
        auth.onSignIn = { ApiResult.Ok(SignInStep.NeedsCode("challenge")) }
        fill()
        viewModel.submit()
        assertTrue(state.asksForCode)
        assertFalse(state.isLoading)

        auth.onVerify = { refused(Kind.Unauthorized, "that code is not valid") }
        viewModel.submitCode(MfaAnswer.Code("000000"))
        assertEquals(UiText.Plain("That code is not valid"), state.codeError)
        assertNull(state.message, "it would sit behind the sheet")
        assertTrue(state.asksForCode)

        auth.onVerify = { ApiResult.Ok(Unit) }
        viewModel.submitCode(MfaAnswer.Recovery("abcd"))
        assertEquals("verify challenge Recovery(code=abcd)", auth.asked.last())
        assertForgotten()
    }

    @Test
    fun cancellingTheCodeStopsItsRequest() {
        auth.onSignIn = { ApiResult.Ok(SignInStep.NeedsCode("challenge")) }
        fill()
        viewModel.submit()
        val answer = CompletableDeferred<ApiResult<Unit>>()
        auth.onVerify = { answer.await() }
        viewModel.submitCode(MfaAnswer.Code("123456"))
        viewModel.cancelCode()
        answer.complete(refused(Kind.Unauthorized, "late"))
        assertEquals(SignInState(), state)
        viewModel.submitCode(MfaAnswer.Code("123456"))
        assertEquals(2, auth.asked.size, "a cancelled code step cannot be answered")
    }

    @Test
    fun signUpChecksItsFieldsInOrder() {
        viewModel.switchMode(isSignUp = true)
        fill()
        viewModel.submit()
        assertEquals(error(R.string.error_sign_up_empty), state.message)
        viewModel.fields.username.setTextAndPlaceCursorAtEnd("ana")
        viewModel.submit()
        assertEquals(error(R.string.error_passwords_differ), state.message)
        assertTrue(auth.asked.isEmpty())
        viewModel.fields.confirm.setTextAndPlaceCursorAtEnd("secret")
        viewModel.submit()
        assertEquals(listOf("sign up ana@example.com ana secret"), auth.asked)
        assertForgotten()
    }

    @Test
    fun anAccountWithoutASessionGoesBackToSignIn() {
        auth.onSignUp = { ApiResult.Ok(SignUpResult.AccountCreated) }
        viewModel.switchMode(isSignUp = true)
        fill()
        viewModel.fields.username.setTextAndPlaceCursorAtEnd("ana")
        viewModel.fields.confirm.setTextAndPlaceCursorAtEnd("secret")
        viewModel.submit()
        assertEquals(SignInState(message = Message(UiText.Resource(R.string.account_created), isError = false)), state)
        assertEquals("ana@example.com", viewModel.fields.email.text.toString())
        assertEquals("", viewModel.fields.password.text.toString())
        assertEquals("", viewModel.fields.confirm.text.toString())
    }

    @Test
    fun switchingClearsTheMessage() {
        viewModel.submit()
        viewModel.switchMode(isSignUp = true)
        assertEquals(SignInState(isSignUp = true), state)
    }

    /** The view model outlives the screen, so whoever signs out must not find the last password there. */
    private fun assertForgotten() {
        assertEquals(SignInState(), state)
        with(viewModel.fields) {
            assertEquals("", listOf(username, email, password, confirm).joinToString("") { it.text })
        }
    }

    private fun fill(password: String = "secret") {
        viewModel.fields.email.setTextAndPlaceCursorAtEnd("ana@example.com")
        viewModel.fields.password.setTextAndPlaceCursorAtEnd(password)
    }

    private fun error(id: Int) = Message(UiText.Resource(id), isError = true)
}
