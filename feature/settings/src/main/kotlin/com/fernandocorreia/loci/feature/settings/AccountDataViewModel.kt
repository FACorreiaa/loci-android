package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.account.AccountDataRepository
import com.fernandocorreia.loci.core.data.account.AccountExport
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class AccountDataState(
    val isExporting: Boolean = false,
    /** Ask where to save a file by this name, once. */
    val asksWhereFor: String? = null,
    val exportMessage: Message? = null,
    val isDeleting: Boolean = false,
    val deleteMessage: Message? = null,
)

@HiltViewModel
internal class AccountDataViewModel @Inject constructor(private val data: AccountDataRepository) : ViewModel() {
    private val current = MutableStateFlow(AccountDataState())

    /** Only here, never in a file of ours: it is everything the account holds. */
    private var fetched: AccountExport? = null
    val state: StateFlow<AccountDataState> = current.asStateFlow()
    val confirmation = TextFieldState()

    fun export() {
        if (current.value.isExporting) return
        current.update { it.copy(isExporting = true, exportMessage = null) }
        viewModelScope.launch {
            val export = fetch()
            current.update { it.copy(asksWhereFor = export?.fileName, isExporting = export != null) }
        }
    }

    /** The system's dialog is open. */
    fun asked() = current.update { it.copy(asksWhereFor = null) }

    /** Null when there is no such dialog on this phone. */
    fun cancelled(@StringRes sentence: Int? = null) {
        fetched = null
        val message = sentence?.let { Message(UiText.Resource(it), isError = true) }
        current.update { it.copy(isExporting = false, asksWhereFor = null, exportMessage = message) }
    }

    /**
     * [write] keeps the bytes where the person said. The app may have been closed behind the dialog: then ask again.
     */
    fun save(write: suspend (ByteArray) -> Boolean) {
        current.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            val export = fetched ?: fetch()
            if (export != null) {
                val saved = write(export.content)
                val sentence = if (saved) R.string.export_saved else R.string.export_not_saved
                current.update { it.copy(exportMessage = Message(UiText.Resource(sentence), isError = !saved)) }
            }
            fetched = null
            current.update { it.copy(isExporting = false) }
        }
    }

    fun delete() {
        val isMeant = confirmation.text.toString() == AccountDataRepository.CONFIRMATION
        if (!isMeant || current.value.isDeleting) return
        current.update { it.copy(isDeleting = true, deleteMessage = null) }
        viewModelScope.launch {
            // When it works, the session ends and the app leaves this page.
            val reply = data.deleteAccount()
            if (reply is ApiResult.Err) {
                val problem = reply.error.toUiText(R.string.delete_failed)
                current.update {
                    it.copy(isDeleting = false, deleteMessage = problem?.let { text -> Message(text, isError = true) })
                }
            }
        }
    }

    private suspend fun fetch(): AccountExport? {
        val reply = data.export()
        fetched = (reply as? ApiResult.Ok)?.value
        if (reply is ApiResult.Err) {
            val problem = reply.error.toUiText(R.string.export_failed)
            current.update { it.copy(exportMessage = problem?.let { text -> Message(text, isError = true) }) }
        }
        return fetched
    }
}
