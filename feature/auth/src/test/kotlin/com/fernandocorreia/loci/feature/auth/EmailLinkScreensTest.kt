package com.fernandocorreia.loci.feature.auth

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class EmailLinkScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun newPassword() {
        val message = Message(UiText.Resource(R.string.new_password_short), isError = true)
        captureAll("new_password") { Reset(ResetPasswordState(message = message)) }
    }

    @Test fun newPasswordDone() = captureAll("new_password_done") { Reset(ResetPasswordState(isDone = true)) }

    @Test
    fun emailExpired() =
        captureAll("new_email_failed") {
            ConfirmEmailContent(ConfirmEmailState.Failed(UiText.Resource(R.string.new_email_expired)), onDone = {})
        }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun tablet() {
        val harness = ScreenshotHarness(compose)
        harness.show { Reset(ResetPasswordState()) }
        harness.capture("new_password_tablet")
    }

    @Composable
    private fun Reset(state: ResetPasswordState) {
        val password = TextFieldState("longenough")
        ResetPasswordContent(state, password, TextFieldState(), "Sign in", onSubmit = {}, onDone = {})
    }

    private fun captureAll(name: String, content: @Composable () -> Unit) {
        val harness = ScreenshotHarness(compose)
        harness.show(content)
        harness.capture("${name}_light")
        harness.dark = true
        harness.capture("${name}_dark")
        harness.fontScale = 2f
        harness.capture("${name}_dark_x2")
    }
}
