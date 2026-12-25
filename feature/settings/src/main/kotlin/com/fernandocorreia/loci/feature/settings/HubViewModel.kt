package com.fernandocorreia.loci.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.account.PlanRepository
import com.fernandocorreia.loci.core.data.progress.ProgressRepository
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.Entitlements
import com.fernandocorreia.proto.loci.gamification.FieldProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Neither the plan nor the rank is needed to use the hub, so a failure shows nothing. */
@HiltViewModel
internal class HubViewModel
@Inject
constructor(private val plans: PlanRepository, private val progress: ProgressRepository) : ViewModel() {
    private val field = MutableStateFlow<FieldProfile?>(null)

    val plan: StateFlow<Entitlements?> = plans.plan
    val rank: StateFlow<FieldProfile?> = field.asStateFlow()

    /** On every visit. */
    fun refresh() {
        viewModelScope.launch { plans.refreshIfStale() }
        viewModelScope.launch {
            val reply = progress.fieldProfile()
            if (reply is ApiResult.Ok) field.value = reply.value
        }
    }
}
