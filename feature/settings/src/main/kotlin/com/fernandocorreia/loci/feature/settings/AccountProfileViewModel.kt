package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.account.AccountRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.ProfileEdits
import com.fernandocorreia.loci.core.domain.account.ProfileField
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class ProfileState(
    val email: String = "",
    /** Null until it is loaded. */
    val stored: Map<ProfileField, String>? = null,
    /** Why it could not be loaded. */
    val problem: UiText? = null,
    val isSaving: Boolean = false,
    val message: Message? = null,
)

@HiltViewModel
internal class AccountProfileViewModel @Inject constructor(private val account: AccountRepository) : ViewModel() {
    private val current = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = current.asStateFlow()
    val fields: Map<ProfileField, TextFieldState> = ProfileField.entries.associateWith { TextFieldState() }

    init {
        load()
    }

    fun load() {
        current.value = ProfileState()
        viewModelScope.launch {
            current.value =
                when (val reply = account.profile()) {
                    is ApiResult.Ok -> {
                        show(reply.value.fields)
                        ProfileState(reply.value.email, reply.value.fields)
                    }
                    is ApiResult.Err -> {
                        val sentence = reply.error.toUiText(R.string.profile_load_failed)
                        ProfileState(problem = sentence ?: UiText.Resource(R.string.profile_load_failed))
                    }
                }
        }
    }

    fun save() {
        val stored = current.value.stored
        if (stored == null || current.value.isSaving) return
        val typed = typed()
        val changes = ProfileEdits.changes(stored, typed)
        when (ProfileEdits.problem(changes)) {
            ProfileField.Phone -> refuse(R.string.profile_bad_phone)
            ProfileField.Username -> refuse(R.string.profile_bad_username)
            else -> if (changes.isNotEmpty()) send(stored, typed, changes)
        }
    }

    private fun refuse(@StringRes sentence: Int) = current.update {
        it.copy(message = Message(UiText.Resource(sentence), isError = true))
    }

    private fun send(
        stored: Map<ProfileField, String>,
        typed: Map<ProfileField, String>,
        changes: Map<ProfileField, String>,
    ) {
        current.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            val reply = account.update(changes)
            current.update { state ->
                when (reply) {
                    is ApiResult.Ok -> {
                        val saved = Message(UiText.Resource(R.string.saved), isError = false)
                        state.copy(stored = stored + changes, isSaving = false, message = saved)
                    }
                    is ApiResult.Err -> {
                        val sentence = reply.error.toUiText(R.string.profile_save_failed)
                        state.copy(isSaving = false, message = sentence?.let { Message(it, isError = true) })
                    }
                }
            }
            // As it is stored now: trimmed, and with what was emptied back, because it cannot be cleared. What the
            // person
            // typed while it was being saved stays.
            if (reply is ApiResult.Ok) show((stored + changes).filterKeys { typed()[it] == typed[it] })
        }
    }

    private fun typed(): Map<ProfileField, String> = fields.mapValues { it.value.text.toString() }

    private fun show(values: Map<ProfileField, String>) {
        values.forEach { (field, value) ->
            val text = fields.getValue(field)
            if (text.text.toString() != value) text.setTextAndPlaceCursorAtEnd(value)
        }
    }
}
