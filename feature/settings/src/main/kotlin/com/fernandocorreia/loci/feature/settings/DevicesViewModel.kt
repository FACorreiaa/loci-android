package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.DeviceName
import com.fernandocorreia.loci.core.session.Devices
import com.fernandocorreia.proto.loci.auth.DeviceSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [name] null when the device did not say what it is. */
internal data class DeviceRow(val id: String, val name: String?, val since: LocalDate?, val isCurrent: Boolean)

internal data class DevicesState(
    /** Null until they are loaded. */
    val rows: List<DeviceRow>? = null,
    /** Why they could not be loaded. */
    val problem: UiText? = null,
    val isBusy: Boolean = false,
    val message: Message? = null,
) {
    /** Only when the server knows which one is this phone: ending that one is what Sign out is for. */
    val canEnd: Boolean
        get() = rows.orEmpty().any { it.isCurrent }
}

@HiltViewModel
internal class DevicesViewModel @Inject constructor(private val devices: Devices, private val clock: Clock) :
    ViewModel() {
    private val current = MutableStateFlow(DevicesState())
    val state: StateFlow<DevicesState> = current.asStateFlow()

    init {
        load()
    }

    fun load() {
        current.value = DevicesState()
        viewModelScope.launch { reload() }
    }

    fun end(id: String) = run(R.string.device_end_failed) { devices.end(id) }

    fun endOthers() = run(R.string.devices_end_failed) { devices.endOthers() }

    /** The list is read again either way: a call that got no answer may have worked. */
    private fun run(@StringRes fallback: Int, call: suspend () -> ApiResult<Unit>) {
        if (current.value.isBusy) return
        current.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val reply = call()
            val problem = (reply as? ApiResult.Err)?.error?.toUiText(fallback)
            reload()
            current.update { it.copy(isBusy = false, message = problem?.let { text -> Message(text, isError = true) }) }
        }
    }

    private suspend fun reload() {
        val reply = devices.list()
        current.update { state ->
            when (reply) {
                is ApiResult.Ok -> state.copy(rows = reply.value.map { it.toRow() }, problem = null)
                is ApiResult.Err -> {
                    val sentence = reply.error.toUiText(R.string.devices_load_failed)
                    state.copy(problem = sentence ?: UiText.Resource(R.string.devices_load_failed))
                }
            }
        }
    }

    private fun DeviceSession.toRow() =
        DeviceRow(
            id = id,
            name = DeviceName.of(userAgent),
            since =
                if (hasCreatedAt()) Instant.ofEpochSecond(createdAt.seconds).atZone(clock.zone).toLocalDate() else null,
            isCurrent = getCurrent(),
        )
}
