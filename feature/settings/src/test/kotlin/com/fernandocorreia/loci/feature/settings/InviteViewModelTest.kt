package com.fernandocorreia.loci.feature.settings

import com.fernandocorreia.loci.core.data.social.InviteLink
import com.fernandocorreia.loci.core.data.social.InviteRepository
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError.Kind
import com.fernandocorreia.loci.core.domain.ApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InviteViewModelTest {
    private var calls = 0
    private val link = InviteLink("https://lociai.fyi/invite/AB12CD", "Join me:")
    private var answer: ApiResult<InviteLink> = refused(Kind.Other)
    private val viewModel by lazy {
        InviteViewModel(
            object : InviteRepository {
                override suspend fun mine(): ApiResult<InviteLink> = answer.also { calls++ }
            }
        )
    }

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aFailureCanBeTriedAgainAndTheLinkIsKept() {
        viewModel.load()
        assertEquals(InviteState(problem = UiText.Resource(R.string.invite_load_failed)), viewModel.state.value)
        answer = ApiResult.Ok(link)
        viewModel.load()
        viewModel.load()
        assertEquals(InviteState(link), viewModel.state.value)
        assertEquals(2, calls)
    }
}
