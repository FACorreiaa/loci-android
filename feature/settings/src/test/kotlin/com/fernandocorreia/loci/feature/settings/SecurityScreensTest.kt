package com.fernandocorreia.loci.feature.settings

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.data.account.TwoFactorStatus
import com.fernandocorreia.loci.core.data.social.InviteLink
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class SecurityScreensTest {
    @get:Rule val compose = createComposeRule()
    private val harness by lazy { ScreenshotHarness(compose) }
    private val done = mutableListOf<Any>()
    private val off = TwoFactorState(TwoFactorStatus(isOn = false, codesLeft = 0, isRequired = false))
    private val on = TwoFactorState(TwoFactorStatus(isOn = true, codesLeft = 8, isRequired = false))
    private val devices =
        DevicesState(
            listOf(
                DeviceRow("1", "Lugarly on Pixel 9", LocalDate.of(2026, 12, 25), isCurrent = true),
                DeviceRow("2", "Chrome on macOS", LocalDate.of(2026, 11, 3), isCurrent = false),
                DeviceRow("3", null, null, isCurrent = false),
            )
        )
    private val wrong = Message(UiText.Resource(R.string.password_wrong), isError = true)
    private val invite = InviteState(InviteLink("https://lociai.fyi/invite/AB12CD", "Join me:"))

    @Test fun security() = captureAll("security") { Security(off) }

    @Test
    fun securityOn() {
        harness.show { Security(on, TextFieldState("123456")) }
        compose.onNodeWithText("Turn off two-factor").assertIsEnabled()
        harness.capture("security_on_light")
    }

    @Test
    fun securitySetup() {
        harness.show { Security(off.copy(setup = SETUP), devices = DevicesState()) }
        compose.onNodeWithText("Confirm").performScrollTo().assertIsNotEnabled()
        harness.capture("security_setup_light")
        harness.dark = true
        harness.fontScale = 2f
        compose.onNodeWithText("Setup key").performScrollTo()
        harness.capture("security_setup_dark_x2")
    }

    @Test
    fun recoveryCodes() {
        harness.show { Security(on.copy(recoveryCodes = CODES), devices = DevicesState()) }
        compose.onNodeWithText("I've saved them").performScrollTo()
        harness.capture("security_codes_light")
        compose.onNodeWithText("I've saved them").performClick()
        assertEquals(listOf<Any>("saved"), done)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun newRecoveryCodesComeIntoView() {
        var state by mutableStateOf(off.copy(setup = SETUP))
        harness.show { Security(state) }
        compose.onNodeWithText("Cancel").performScrollTo()
        state = on.copy(recoveryCodes = CODES)
        compose.waitForIdle()
        compose.onNodeWithText("Save these recovery codes", substring = true).assertIsDisplayed()
        compose.onNodeWithText(CODES.first(), substring = true).assertIsDisplayed()
    }

    @Test
    fun aServerWithoutTwoFactorShowsTheRest() {
        harness.show { Security(TwoFactorState(isHidden = true)) }
        compose.onAllNodesWithText("Two-factor authentication").assertCountEquals(0)
        compose.onNodeWithContentDescription("Sign out Chrome on macOS").performScrollTo().performClick()
        compose.onNodeWithText("Sign out everywhere else").performScrollTo().performClick()
        assertEquals(listOf<Any>("2", "others"), done)
    }

    @Test
    fun withoutThisPhoneInTheListNoneCanBeSignedOut() {
        harness.show { Security(off, devices = DevicesState(devices.rows?.drop(1))) }
        compose.onAllNodesWithText("Sign out").assertCountEquals(0)
        compose.onAllNodesWithText("Sign out everywhere else").assertCountEquals(0)
    }

    @Test
    fun aPolicyThatRequiresItHidesTurnOff() {
        harness.show { Security(on.copy(status = on.status?.copy(isRequired = true))) }
        compose.onAllNodesWithText("Turn off two-factor").assertCountEquals(0)
    }

    @Test
    fun password() =
        captureAll("change_password") {
            val (old, new) = List(2) { TextFieldState("old-one-1") }
            ChangePasswordContent(FormState(message = wrong), old, new, TextFieldState(), {}, {})
        }

    @Test
    fun email() =
        captureAll("change_email") {
            ChangeEmailContent(ChangeEmailState(), TextFieldState("secret12"), TextFieldState(), {}, {})
        }

    @Test
    fun emailSent() {
        val state = ChangeEmailState(sentTo = "ana@example.com")
        harness.show { ChangeEmailContent(state, TextFieldState(), TextFieldState(), {}, {}) }
        harness.capture("change_email_sent_light")
    }

    @Test
    fun data() =
        captureAll("your_data") {
            AccountDataContent(AccountDataState(), TextFieldState("DELETE"), {}, {}, onBack = {})
        }

    @Test
    fun inviteSheet() {
        harness.show { InviteSheetContent(invite, {}, {}) }
        harness.captureScreen("invite_light")
        harness.dark = true
        harness.captureScreen("invite_dark")
    }

    /** A sheet is a window of its own: it takes the text size from the system, not from the harness. */
    @Test
    @Config(fontScale = 2f)
    fun inviteLargeText() {
        harness.show { InviteSheetContent(invite, {}, {}) }
        harness.captureScreen("invite_light_x2")
    }

    @Test
    fun inviteNotLoaded() {
        val state = InviteState(problem = UiText.Resource(R.string.invite_load_failed))
        harness.show { InviteSheetContent(state, { done += "retry" }, {}) }
        harness.captureScreen("invite_not_loaded_light")
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf<Any>("retry"), done)
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun securityTablet() {
        harness.show { Security(off) }
        harness.capture("security_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun passwordTablet() {
        harness.show {
            ChangePasswordContent(FormState(), TextFieldState(), TextFieldState(), TextFieldState(), {}, {})
        }
        harness.capture("change_password_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun emailTablet() {
        harness.show { ChangeEmailContent(ChangeEmailState(), TextFieldState(), TextFieldState(), {}, {}) }
        harness.capture("change_email_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun dataTablet() {
        harness.show { AccountDataContent(AccountDataState(), TextFieldState(), {}, {}, onBack = {}) }
        harness.capture("your_data_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun inviteTablet() {
        harness.show { InviteSheetContent(invite, {}, {}) }
        harness.captureScreen("invite_tablet")
    }

    @Composable
    private fun Security(
        twoFactor: TwoFactorState,
        code: TextFieldState = TextFieldState(),
        devices: DevicesState = this.devices,
    ) {
        SecurityContent(done::add, onBack = {}) {
            TwoFactorGroup(twoFactor, code, TwoFactorActions(onHideCodes = { done += "saved" }))
            DevicesGroup(devices, {}, done::add, { done += "others" })
        }
    }

    private fun captureAll(name: String, content: @Composable () -> Unit) {
        harness.show(content)
        harness.capture("${name}_light")
        harness.dark = true
        harness.capture("${name}_dark")
        harness.fontScale = 2f
        harness.capture("${name}_dark_x2")
    }
}
