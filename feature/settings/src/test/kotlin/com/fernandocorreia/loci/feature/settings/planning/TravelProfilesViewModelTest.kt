package com.fernandocorreia.loci.feature.settings.planning

import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.refused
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
class TravelProfilesViewModelTest {
    private val profiles = FakeTravelProfiles()
    private val viewModel by lazy { TravelProfilesViewModel(profiles).also { it.refresh() } }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun comingBackFromTheFormReadsTheListAgainWithoutEmptyingIt() {
        assertEquals(listOf(EVERYDAY, WEEKEND), state.rows)
        val reply = CompletableDeferred<Unit>()
        profiles.onList = {
            reply.await()
            ApiResult.Ok(listOf(EVERYDAY))
        }
        viewModel.refresh()
        assertEquals(2, state.rows?.size)
        reply.complete(Unit)
        assertEquals(listOf(EVERYDAY), state.rows)
    }

    @Test
    fun makesDefaultAndDeletesOneAtATime() {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        assertEquals(2, state.rows?.size)
        profiles.answer = { reply.await() }
        viewModel.makeDefault("p2")
        assertTrue(state.isBusy)
        viewModel.delete("p2")
        assertEquals(listOf<Any>("default p2"), profiles.sent)
        reply.complete(ApiResult.Ok(Unit))
        assertFalse(state.isBusy)
        assertEquals("p2", state.rows?.single { it.draft.isDefault }?.id)
        viewModel.delete("p1")
        assertEquals(listOf("p2"), state.rows?.map { it.id })
    }

    @Test
    fun aRefusalShowsOurSentenceAndNeverTheServers() {
        assertNull(state.message)
        profiles.answer = { refused(ApiError.Kind.Other, "error: SQLSTATE 23505") }
        viewModel.makeDefault("p2")
        assertEquals(Message(UiText.Resource(R.string.profile_default_failed), isError = true), state.message)
        viewModel.delete("p2")
        assertEquals(Message(UiText.Resource(R.string.profile_delete_failed), isError = true), state.message)
        assertEquals(2, state.rows?.size)
    }

    @Test
    fun aProfileThatIsAlreadyGoneIsDeleted() {
        assertEquals(2, state.rows?.size)
        profiles.list = listOf(EVERYDAY)
        profiles.answer = { refused(ApiError.Kind.NotFound) }
        viewModel.delete("p2")
        assertNull(state.message)
        assertEquals(listOf(EVERYDAY), state.rows)
    }

    @Test
    fun aListThatDidNotLoadCanBeTriedAgain() {
        profiles.onList = { refused(ApiError.Kind.Offline) }
        assertNull(state.rows)
        assertEquals(UiText.Resource(DesignR.string.error_offline), state.problem)
        profiles.onList = { ApiResult.Ok(emptyList()) }
        viewModel.refresh()
        assertNull(state.problem)
        assertEquals(emptyList<Any>(), state.rows)
    }
}
