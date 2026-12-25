package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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

/** iOS: `AuthEdgesTests`, the reset and confirm requests. */
@OptIn(ExperimentalCoroutinesApi::class)
class EmailLinkViewModelsTest {
    private val auth = FakeAuth()
    private val reset by lazy { ResetPasswordViewModel("tok-123", auth) }

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aRejectedFormNeverReachesTheServer() {
        type("short", "short")
        assertEquals(error(R.string.new_password_short), reset.state.value.message)
        type("longenough", "different")
        assertEquals(error(R.string.new_password_different), reset.state.value.message)
        type("", "")
        assertEquals(error(R.string.new_password_missing), reset.state.value.message)
        assertTrue(auth.asked.isEmpty())
    }

    @Test
    fun setsThePasswordOnceAndForgetsIt() {
        type("longenough", "longenough")
        reset.submit()
        assertEquals(listOf("reset tok-123 longenough"), auth.asked)
        assertEquals(ResetPasswordState(isDone = true), reset.state.value)
        assertEquals("", "${reset.password.text}${reset.confirm.text}")
    }

    @Test
    fun aDeadLinkSaysSoAndKeepsWhatWasTyped() {
        auth.onEmailLink = { refused(Kind.Other) }
        type("longenough", "longenough")
        assertEquals(error(R.string.new_password_failed), reset.state.value.message)
        assertEquals("longenough", reset.password.text.toString())
        auth.onEmailLink = { awaitCancellation() }
        reset.submit()
        reset.submit()
        assertEquals(2, auth.asked.size, "one request for two taps")
    }

    @Test
    fun confirmsTheNewAddressAtOnce() {
        assertEquals(ConfirmEmailState.Confirmed, ConfirmEmailViewModel("tok-9", auth).state.value)
        assertEquals(listOf("confirm tok-9"), auth.asked)
        auth.onEmailLink = { refused(Kind.Other) }
        val expired = ConfirmEmailState.Failed(UiText.Resource(R.string.new_email_expired))
        assertEquals(expired, ConfirmEmailViewModel("old", auth).state.value)
    }

    private fun type(password: String, confirm: String) {
        reset.password.setTextAndPlaceCursorAtEnd(password)
        reset.confirm.setTextAndPlaceCursorAtEnd(confirm)
        reset.submit()
    }

    private fun error(text: Int) = Message(UiText.Resource(text), isError = true)
}
