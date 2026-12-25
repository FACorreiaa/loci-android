package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError.Kind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {
    private val auth = FakeAuth()
    private val viewModel by lazy { ForgotPasswordViewModel(auth) }

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun sendsTheLinkOnceAndSaysSo() {
        viewModel.submit()
        assertTrue(auth.asked.isEmpty(), "nothing to send without an address")
        viewModel.email.setTextAndPlaceCursorAtEnd("a@b.co")
        viewModel.submit()
        assertEquals(listOf("forgot a@b.co"), auth.asked)
        assertEquals(Message(UiText.Resource(R.string.reset_sent), isError = false), viewModel.state.value.message)
        viewModel.forgetMessage()
        assertEquals(ForgotPasswordState(), viewModel.state.value)
    }

    @Test
    fun ignoresASecondTapAndShowsAFailure() {
        viewModel.email.setTextAndPlaceCursorAtEnd("a@b.co")
        auth.onForgot = { refused(Kind.Offline) }
        viewModel.submit()
        assertEquals(
            Message(UiText.Resource(DesignR.string.error_offline), isError = true),
            viewModel.state.value.message,
        )
        auth.onForgot = { awaitCancellation() }
        viewModel.submit()
        viewModel.submit()
        assertEquals(2, auth.asked.size)
    }
}
