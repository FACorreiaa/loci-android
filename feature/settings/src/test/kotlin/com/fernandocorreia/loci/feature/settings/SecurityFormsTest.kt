package com.fernandocorreia.loci.feature.settings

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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SecurityFormsTest {
    private val security = FakeSecurity()
    private val passwordForm by lazy { ChangePasswordViewModel(security) }
    private val emailForm by lazy { ChangeEmailViewModel(security) }

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aPasswordThatWouldBeRefusedIsNotSent() {
        listOf(
                Triple("", "New-one-1", "New-one-1") to R.string.password_missing,
                Triple("old-one-1", "short", "short") to R.string.password_short,
                Triple("old-one-1", "old-one-1", "old-one-1") to R.string.password_same,
                Triple("old-one-1", "New-one-1", "New-one-2") to R.string.password_different,
                Triple("seven77", "New-one-1", "New-one-1") to R.string.password_wrong,
            )
            .forEach { (typed, sentence) ->
                fillPassword(typed.first, typed.second, typed.third)
                passwordForm.submit()
                assertEquals(error(sentence), passwordForm.state.value.message)
            }
        assertTrue(security.sent.isEmpty())
    }

    @Test
    fun aWrongPasswordSaysSoAndCountsOnce() {
        security.answer = { refused(Kind.Unauthorized, "invalid or expired credentials") }
        fillPassword("old-one-1", "New-one-1", "New-one-1")
        passwordForm.submit()
        assertEquals(listOf("old-one-1 New-one-1"), security.sent)
        assertEquals(error(R.string.password_wrong), passwordForm.state.value.message)
        assertEquals("New-one-1", passwordForm.password.text.toString())
    }

    @Test
    fun aWeakPasswordIsTheServersSentence() {
        security.answer = { refused(Kind.Other, "password must contain at least one digit") }
        fillPassword("old-one-1", "New-one-x", "New-one-x")
        passwordForm.submit()
        val sentence = UiText.Plain("Password must contain at least one digit")
        assertEquals(Message(sentence, isError = true), passwordForm.state.value.message)
    }

    @Test
    fun twoTapsAreOneTry() {
        security.answer = { awaitCancellation() }
        fillPassword("old-one-1", "New-one-1", "New-one-1")
        passwordForm.submit()
        passwordForm.submit()
        assertEquals(1, security.sent.size)
        assertTrue(passwordForm.state.value.isSending)
    }

    @Test
    fun theLinkGoesToTheAddressAsItIsSent() {
        fillEmail("secret12", " New@Example.com ")
        emailForm.submit()
        assertEquals("new@example.com", emailForm.state.value.sentTo)
        assertEquals("", emailForm.password.text.toString())
    }

    @Test
    fun anAddressThatCannotBeUsedSaysWhy() {
        fillEmail("secret12", "nope")
        emailForm.submit()
        assertEquals(error(R.string.email_invalid), emailForm.state.value.message)
        assertTrue(security.sent.isEmpty())
        security.answer = { refused(Kind.Conflict, "user already exists") }
        fillEmail("secret12", "ben@example.com")
        emailForm.submit()
        assertEquals(error(R.string.email_taken), emailForm.state.value.message)
        assertNull(emailForm.state.value.sentTo)
    }

    private fun error(sentence: Int) = Message(UiText.Resource(sentence), isError = true)

    private fun fillPassword(current: String, new: String, repeated: String) {
        passwordForm.current.setTextAndPlaceCursorAtEnd(current)
        passwordForm.password.setTextAndPlaceCursorAtEnd(new)
        passwordForm.repeated.setTextAndPlaceCursorAtEnd(repeated)
    }

    private fun fillEmail(password: String, address: String) {
        emailForm.password.setTextAndPlaceCursorAtEnd(password)
        emailForm.email.setTextAndPlaceCursorAtEnd(address)
    }
}
