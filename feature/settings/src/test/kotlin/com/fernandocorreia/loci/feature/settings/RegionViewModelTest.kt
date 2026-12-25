package com.fernandocorreia.loci.feature.settings

import com.fernandocorreia.loci.core.data.account.AccountProfile
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.Region
import com.fernandocorreia.loci.core.domain.account.Units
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
class RegionViewModelTest {
    private val account = FakeAccount()
    private val viewModel by lazy { RegionViewModel(account) }
    private val state
        get() = viewModel.state.value

    private val imperial = LISBON.copy(units = Units.Imperial)

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun savesAChoiceOnce() {
        assertFalse(state.hasChanges)
        viewModel.save()
        viewModel.choose(imperial)
        assertTrue(state.hasChanges)
        viewModel.save()
        viewModel.save()
        assertEquals(listOf<Any>(imperial), account.sent)
        assertFalse(state.hasChanges)
        assertEquals(Message(UiText.Resource(R.string.saved), isError = false), state.message)
        viewModel.choose(LISBON)
        assertNull(state.message)
    }

    @Test
    fun aChoiceMadeWhileSavingIsStillToSave() {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        account.onUpdate = { reply.await() }
        viewModel.choose(imperial)
        viewModel.save()
        val dollars = imperial.copy(currency = "USD")
        viewModel.choose(dollars)
        reply.complete(ApiResult.Ok(Unit))
        assertEquals(imperial to dollars, state.stored to state.chosen)
        assertTrue(state.hasChanges)
        assertNull(state.message)
    }

    @Test
    fun aCurrencySetElsewhereCanBeChosenAgain() {
        val swedish = LISBON.copy(currency = "SEK")
        account.onProfile = { ApiResult.Ok(AccountProfile("ana@example.com", ANA, swedish)) }
        assertEquals(Region.CURRENCIES + "SEK", state.currencies)
        viewModel.choose(LISBON)
        assertEquals(Region.CURRENCIES + "SEK", state.currencies)
    }

    @Test
    fun aFailureKeepsTheChoice() {
        account.onUpdate = { refused(ApiError.Kind.Other) }
        viewModel.choose(imperial)
        viewModel.save()
        assertEquals(imperial, state.chosen)
        assertEquals(LISBON, state.stored)
        assertEquals(Message(UiText.Resource(R.string.region_save_failed), isError = true), state.message)
    }

    @Test
    fun aPageThatDidNotLoadCanBeTriedAgain() {
        val answer = account.onProfile
        account.onProfile = { refused(ApiError.Kind.Cancelled) }
        assertEquals(UiText.Resource(R.string.region_load_failed), state.problem)
        viewModel.save()
        account.onProfile = answer
        viewModel.load()
        assertEquals(LISBON, state.chosen)
        assertTrue(account.sent.isEmpty())
    }
}
