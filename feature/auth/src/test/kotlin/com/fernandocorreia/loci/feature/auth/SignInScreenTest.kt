package com.fernandocorreia.loci.feature.auth

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h960dp-xhdpi")
class SignInScreenTest {
    @get:Rule val compose = createComposeRule()
    private var state by mutableStateOf(SignInState())
    private val taps = mutableListOf<String>()

    private fun show(): ScreenshotHarness {
        val harness = ScreenshotHarness(compose)
        harness.show {
            SignInContent(
                state = state,
                fields = SignInFields(),
                onSwitchMode = { taps += "mode $it" },
                onSubmit = { taps += "submit" },
                onForgotPassword = { taps += "forgot" },
            )
        }
        return harness
    }

    private fun ScreenshotHarness.captureBoth(name: String) {
        capture("${name}_light")
        dark = true
        capture("${name}_dark")
    }

    @Test
    fun signIn() {
        val harness = show()
        harness.captureBoth("sign_in")
        harness.fontScale = 2f
        harness.capture("sign_in_dark_x2")
    }

    @Test
    fun createAccountWithAnError() {
        state =
            SignInState(
                isSignUp = true,
                message = Message(UiText.Resource(DesignR.string.error_offline), isError = true),
            )
        show().captureBoth("create_account_error")
    }

    @Test @Config(qualifiers = "w840dp-h900dp-xhdpi") fun tablet() = show().capture("sign_in_tablet")

    @Test
    fun codeSheet() {
        val harness = ScreenshotHarness(compose)
        harness.show { MfaSheet(isLoading = false, UiText.Plain("That code is not valid"), {}, {}) }
        harness.captureScreen("code_sheet_light")
        harness.dark = true
        harness.captureScreen("code_sheet_dark")
    }

    @Test
    fun resetSheet() {
        val harness = ScreenshotHarness(compose)
        val sent = ForgotPasswordState(message = Message(UiText.Resource(R.string.reset_sent), isError = false))
        harness.show { ForgotPasswordContent(sent, TextFieldState("ana@example.com"), {}, {}) }
        harness.captureScreen("reset_sheet_light")
    }

    /** A sheet is a window of its own: it takes the text size from the system, not from the harness. */
    @Test
    @Config(fontScale = 2f)
    fun codeSheetLargeText() {
        val harness = ScreenshotHarness(compose)
        harness.show { MfaSheet(isLoading = false, UiText.Plain("That code is not valid"), {}, {}) }
        harness.captureScreen("code_sheet_light_x2")
    }

    @Test
    fun nextGoesFromThePasswordToItsRepeat() {
        state = SignInState(isSignUp = true)
        show()
        compose.onNodeWithText("Password").performImeAction()
        compose.onNodeWithText("Confirm password").assertIsFocused()
        compose.onNodeWithText("Confirm password").performImeAction()
        assertEquals(listOf("submit"), taps)
    }

    @Test
    fun everythingAnswers() {
        show()
        compose.onNodeWithText("Create account").performClick()
        compose.onNodeWithText("Forgot password?").performClick()
        state = SignInState(isSignUp = true)
        compose.onNodeWithText("Sign in").performClick()
        assertEquals(listOf("mode true", "forgot", "mode false"), taps)
    }
}
