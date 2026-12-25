package com.fernandocorreia.loci.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.account.AccountRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.Region
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class RegionState(
    val stored: Region? = null,
    /** What the page shows. Null until it is loaded. */
    val chosen: Region? = null,
    /** Why it could not be loaded. */
    val problem: UiText? = null,
    val isSaving: Boolean = false,
    val message: Message? = null,
) {
    val hasChanges: Boolean
        get() = chosen != stored

    /** One set elsewhere stays in the list, and can be chosen again after another. */
    val currencies: List<String>
        get() = (Region.CURRENCIES + listOfNotNull(stored?.currency)).distinct()
}

@HiltViewModel
internal class RegionViewModel @Inject constructor(private val account: AccountRepository) : ViewModel() {
    private val current = MutableStateFlow(RegionState())
    val state: StateFlow<RegionState> = current.asStateFlow()

    init {
        load()
    }

    fun load() {
        current.value = RegionState()
        viewModelScope.launch {
            current.value =
                when (val reply = account.profile()) {
                    is ApiResult.Ok -> RegionState(stored = reply.value.region, chosen = reply.value.region)
                    is ApiResult.Err -> {
                        val sentence = reply.error.toUiText(R.string.region_load_failed)
                        RegionState(problem = sentence ?: UiText.Resource(R.string.region_load_failed))
                    }
                }
        }
    }

    fun choose(region: Region) = current.update { it.copy(chosen = region, message = null) }

    fun save() {
        val state = current.value
        val region = state.chosen ?: return
        if (state.isSaving || !state.hasChanges) return
        current.value = state.copy(isSaving = true, message = null)
        viewModelScope.launch {
            val reply = account.update(region)
            // A choice made meanwhile stays, and is not saved yet.
            current.update { latest ->
                when (reply) {
                    is ApiResult.Ok -> {
                        val saved = Message(UiText.Resource(R.string.saved), isError = false)
                        latest.copy(
                            stored = region,
                            isSaving = false,
                            message = saved.takeIf { latest.chosen == region },
                        )
                    }
                    is ApiResult.Err -> {
                        val sentence = reply.error.toUiText(R.string.region_save_failed)
                        latest.copy(isSaving = false, message = sentence?.let { Message(it, isError = true) })
                    }
                }
            }
        }
    }
}
