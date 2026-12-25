package com.fernandocorreia.loci.feature.settings

import com.fernandocorreia.loci.core.data.account.PlanRepository
import com.fernandocorreia.loci.core.data.progress.ProgressRepository
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.Entitlements
import com.fernandocorreia.proto.loci.gamification.FieldProfile
import com.fernandocorreia.proto.loci.gamification.fieldProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HubViewModelTest {
    private var refreshes = 0
    private var reply: ApiResult<FieldProfile> = ApiResult.Ok(fieldProfile { lifetimeScore = 7 })
    private val plans =
        object : PlanRepository {
            override val plan = MutableStateFlow<Entitlements?>(null)

            override suspend fun refreshIfStale() {
                refreshes++
            }
        }
    private val progress =
        object : ProgressRepository {
            override suspend fun fieldProfile(): ApiResult<FieldProfile> = reply
        }

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aVisitWithoutANetworkKeepsWhatIsShown() {
        val viewModel = HubViewModel(plans, progress)
        viewModel.refresh()
        assertEquals(7L, viewModel.rank.value?.lifetimeScore)
        reply = refused(ApiError.Kind.Offline)
        viewModel.refresh()
        assertEquals(7L, viewModel.rank.value?.lifetimeScore)
        assertEquals(2, refreshes)
    }
}
