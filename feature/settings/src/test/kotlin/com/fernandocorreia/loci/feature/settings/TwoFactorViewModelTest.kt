package com.fernandocorreia.loci.feature.settings

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.fernandocorreia.loci.core.data.account.TwoFactorStatus
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError.Kind
import com.fernandocorreia.loci.core.domain.ApiResult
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
class TwoFactorViewModelTest {
    private val twoFactor = FakeTwoFactor()
    private val viewModel by lazy { TwoFactorViewModel(twoFactor) }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun turningItOnShowsTheRecoveryCodesUntilTheyAreSaved() {
        assertEquals(false, state.status?.isOn)
        viewModel.begin()
        assertEquals(SETUP, state.setup)
        type("123 456")
        viewModel.confirm()
        assertEquals(listOf<Any>("confirm 123456"), twoFactor.sent)
        assertEquals(TwoFactorStatus(isOn = true, codesLeft = 10, isRequired = false), state.status)
        assertNull(state.setup)
        assertEquals(CODES, state.recoveryCodes)
        assertEquals("", viewModel.code.text.toString())
        viewModel.hideCodes()
        assertTrue(state.recoveryCodes.isEmpty())
    }

    @Test
    fun aWrongCodeKeepsTheSetupAndWhatWasTyped() {
        twoFactor.onCode = { refused(Kind.Unauthorized, "that code is not valid") }
        viewModel.begin()
        type("123456")
        viewModel.confirm()
        assertEquals(Message(UiText.Plain("That code is not valid"), isError = true), state.message)
        assertEquals(SETUP, state.setup)
        assertEquals("123456", viewModel.code.text.toString())
        assertFalse(state.isBusy)
    }

    /** It comes as "too much", which is a used-up plan elsewhere. */
    @Test
    fun theLockoutIsTheServersSentence() {
        twoFactor.onStatus = { ApiResult.Ok(TwoFactorStatus(isOn = true, codesLeft = 3, isRequired = false)) }
        twoFactor.onCode = { refused(Kind.Quota, "too many incorrect codes. Try again in 15 minutes") }
        type("123456")
        viewModel.turnOff()
        val sentence = UiText.Plain("Too many incorrect codes. Try again in 15 minutes")
        assertEquals(Message(sentence, isError = true), state.message)
        assertEquals(true, state.status?.isOn)
    }

    @Test
    fun aRecoveryCodeTurnsItOffButMakesNoNewOnes() {
        twoFactor.onStatus = { ApiResult.Ok(TwoFactorStatus(isOn = true, codesLeft = 3, isRequired = false)) }
        type("ABCDE-FGHJK")
        viewModel.renewCodes()
        assertEquals(Message(UiText.Resource(R.string.two_factor_app_code_only), isError = true), state.message)
        assertTrue(twoFactor.sent.isEmpty())
        viewModel.turnOff()
        assertEquals(listOf<Any>(MfaAnswer.Recovery("ABCDE-FGHJK")), twoFactor.sent)
        assertEquals(false, state.status?.isOn)
        assertNull(state.message)
    }

    @Test
    fun newCodesReplaceTheCount() {
        twoFactor.onStatus = { ApiResult.Ok(TwoFactorStatus(isOn = true, codesLeft = 1, isRequired = true)) }
        type("123456")
        viewModel.renewCodes()
        assertEquals(10, state.status?.codesLeft)
        assertEquals(CODES, state.recoveryCodes)
    }

    @Test
    fun twoTapsAreOneTry() {
        twoFactor.onCode = { awaitCancellation() }
        viewModel.begin()
        type("123456")
        viewModel.confirm()
        viewModel.confirm()
        assertEquals(1, twoFactor.sent.size)
        assertTrue(state.isBusy)
    }

    @Test
    fun aServerWithoutItHidesTheGroup() {
        twoFactor.onStatus = { refused(Kind.Unimplemented, "MFA is not configured") }
        assertTrue(state.isHidden)
    }

    @Test
    fun offlineCanBeTriedAgain() {
        val answer = twoFactor.onStatus
        twoFactor.onStatus = { refused(Kind.Offline) }
        assertEquals(UiText.Resource(DesignR.string.error_offline), state.problem)
        assertFalse(state.isHidden)
        twoFactor.onStatus = answer
        viewModel.load()
        assertEquals(false, state.status?.isOn)
    }

    private fun type(text: String) = viewModel.code.setTextAndPlaceCursorAtEnd(text)
}
