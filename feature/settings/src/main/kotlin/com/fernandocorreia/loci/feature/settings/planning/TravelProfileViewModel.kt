package com.fernandocorreia.loci.feature.settings.planning

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.data.planning.LabelOrigin
import com.fernandocorreia.loci.core.data.planning.LabelRepository
import com.fernandocorreia.loci.core.data.planning.TravelLabel
import com.fernandocorreia.loci.core.data.planning.TravelProfile
import com.fernandocorreia.loci.core.data.planning.TravelProfileRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.toOwnText
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds health data in its draft. It stays in memory: never into saved state, a log or an event. */
internal data class TravelProfileState(
    /** Null for a new one. */
    val profile: TravelProfile? = null,
    /** Null until it is loaded. */
    val draft: TravelProfileDraft? = null,
    /** What a profile can link. Empty when they could not be loaded: the chosen ones stay chosen. */
    val interests: List<TravelLabel> = emptyList(),
    val tags: List<TravelLabel> = emptyList(),
    /** Why it could not be loaded. */
    val problem: UiText? = null,
    val isSaving: Boolean = false,
    val message: Message? = null,
    val isDone: Boolean = false,
) {
    /** Searches fail without a default profile, so it is only ever replaced by another. */
    val isDefaultLocked: Boolean
        get() = profile?.draft?.isDefault == true
}

@HiltViewModel(assistedFactory = TravelProfileViewModel.Factory::class)
internal class TravelProfileViewModel
@AssistedInject
constructor(
    @Assisted private val id: String?,
    private val profiles: TravelProfileRepository,
    private val labels: LabelRepository,
) : ViewModel() {
    private val current = MutableStateFlow(TravelProfileState())
    val state: StateFlow<TravelProfileState> = current.asStateFlow()
    val name = TextFieldState()

    /** The access needs in the person's own words. */
    val notes = TextFieldState()

    init {
        load()
    }

    fun load() {
        current.update { it.copy(problem = null) }
        if (id == null) current.update { it.copy(draft = TravelProfileDraft()) } else loadProfile(id)
        viewModelScope.launch {
            val found = choices(LabelKind.Interest)
            // The server links only built-in ones, and does not say yet which those are.
            current.update { it.copy(interests = found.filter { label -> label.origin != LabelOrigin.Own }) }
        }
        viewModelScope.launch {
            val found = choices(LabelKind.Tag)
            current.update { it.copy(tags = found.filter { label -> label.origin == LabelOrigin.Own }) }
        }
    }

    fun edit(change: (TravelProfileDraft) -> TravelProfileDraft) = current.update {
        it.copy(draft = it.draft?.let(change))
    }

    /** Gone from the form now, and from the server with the next save. */
    fun deleteAccess() {
        notes.clearText()
        edit { it.copy(access = it.access.delete()) }
    }

    fun save() {
        val state = current.value
        if (state.draft == null || state.isSaving || state.isDone) return
        val access = state.draft.access
        val typed =
            state.draft.copy(
                name = name.text.toString(),
                access = access.copy(needs = access.needs.copy(notes = notes.text.toString())),
            )
        current.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            val profile = state.profile
            val reply = if (profile == null) profiles.create(typed) else profiles.update(profile, typed)
            current.update {
                when (reply) {
                    is ApiResult.Ok -> it.copy(isSaving = false, isDone = true)
                    is ApiResult.Err -> {
                        val sentence = reply.error.sentence(isNew = profile == null)
                        it.copy(isSaving = false, message = sentence?.let { text -> Message(text, isError = true) })
                    }
                }
            }
        }
    }

    private fun loadProfile(id: String) {
        viewModelScope.launch {
            val reply = profiles.profiles()
            val found = (reply as? ApiResult.Ok)?.value?.firstOrNull { it.id == id }
            if (found != null) {
                name.setTextAndPlaceCursorAtEnd(found.draft.name)
                notes.setTextAndPlaceCursorAtEnd(found.draft.access.needs.notes)
                current.update { it.copy(profile = found, draft = found.draft) }
                return@launch
            }
            val failure = (reply as? ApiResult.Err)?.error?.toOwnText(R.string.profiles_load_failed)
            current.update { it.copy(problem = failure ?: UiText.Resource(R.string.profile_gone)) }
        }
    }

    private suspend fun choices(kind: LabelKind): List<TravelLabel> =
        (labels.labels(kind) as? ApiResult.Ok)?.value.orEmpty().filter { it.isActive }

    /** `NotFound` is about a link, not about the profile: see the repository. */
    private fun ApiError.sentence(isNew: Boolean): UiText? =
        when (kind) {
            ApiError.Kind.Conflict -> UiText.Resource(R.string.profile_name_taken)
            ApiError.Kind.NotFound -> UiText.Resource(R.string.profile_links_refused)
            else -> toOwnText(if (isNew) R.string.profile_create_failed else R.string.travel_profile_save_failed)
        }

    @AssistedFactory
    interface Factory {
        fun create(id: String?): TravelProfileViewModel
    }
}
