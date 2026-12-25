package com.fernandocorreia.loci.feature.settings

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.ProfileField
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class AccountProfileViewModelTest {
    private val account = FakeAccount()
    private val viewModel by lazy { AccountProfileViewModel(account) }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun fillsInTheFormAndSendsOnlyWhatChanged() {
        assertEquals("ana@example.com", state.email)
        assertEquals("Ana Martins", text(ProfileField.DisplayName))
        type(ProfileField.City, " Porto ")
        viewModel.save()
        assertEquals(listOf(mapOf(ProfileField.City to "Porto")), account.sent)
        assertEquals("Porto", text(ProfileField.City))
        assertEquals("Porto", state.stored?.get(ProfileField.City))
        assertEquals(Message(UiText.Resource(R.string.saved), isError = false), state.message)
        viewModel.save()
        assertEquals(1, account.sent.size, "nothing is left to save")
    }

    @Test
    fun aFieldThatCannotBeClearedComesBack() {
        type(ProfileField.City, "")
        type(ProfileField.Country, "Portugal")
        viewModel.save()
        assertEquals("Lisbon", text(ProfileField.City))
    }

    @Test
    fun whatIsTypedWhileSavingStays() {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        account.onUpdate = { reply.await() }
        type(ProfileField.City, "Porto")
        viewModel.save()
        assertTrue(state.isSaving)
        viewModel.save()
        type(ProfileField.City, "Porto Santo")
        reply.complete(ApiResult.Ok(Unit))
        assertFalse(state.isSaving)
        assertEquals("Porto Santo", text(ProfileField.City))
        assertEquals("Porto", state.stored?.get(ProfileField.City))
        assertEquals(1, account.sent.size)
    }

    @Test
    fun aRefusalShowsTheServersSentenceAndKeepsTheText() {
        account.onUpdate = { refused(ApiError.Kind.Conflict, "that username is taken") }
        type(ProfileField.Username, "ben")
        viewModel.save()
        assertEquals(Message(UiText.Plain("That username is taken"), isError = true), state.message)
        assertEquals("ben", text(ProfileField.Username))
        assertEquals("ana", state.stored?.get(ProfileField.Username))
    }

    @Test
    fun whatTheServerWouldRefuseIsNotSent() {
        type(ProfileField.Phone, "912 345 678 ext")
        viewModel.save()
        assertEquals(Message(UiText.Resource(R.string.profile_bad_phone), isError = true), state.message)
        type(ProfileField.Phone, "")
        type(ProfileField.Username, "ana maria")
        viewModel.save()
        assertEquals(Message(UiText.Resource(R.string.profile_bad_username), isError = true), state.message)
        assertTrue(account.sent.isEmpty())
    }

    @Test
    fun aPageThatDidNotLoadSavesNothingAndCanBeTriedAgain() {
        val answer = account.onProfile
        account.onProfile = { refused(ApiError.Kind.Offline) }
        assertNull(state.stored)
        assertEquals(UiText.Resource(DesignR.string.error_offline), state.problem)
        viewModel.save()
        assertTrue(account.sent.isEmpty())
        account.onProfile = answer
        viewModel.load()
        assertNull(state.problem)
        assertEquals("ana", text(ProfileField.Username))
    }

    private fun text(field: ProfileField) = viewModel.fields.getValue(field).text.toString()

    private fun type(field: ProfileField, text: String) =
        viewModel.fields.getValue(field).setTextAndPlaceCursorAtEnd(text)
}
