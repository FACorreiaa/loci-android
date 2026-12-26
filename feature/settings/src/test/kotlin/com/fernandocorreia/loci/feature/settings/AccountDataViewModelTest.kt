package com.fernandocorreia.loci.feature.settings

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError.Kind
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
class AccountDataViewModelTest {
    private val data = FakeAccountData()
    private val written = mutableListOf<String>()
    private val viewModel by lazy { AccountDataViewModel(data) }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun asksOnceWhereToSaveAndWritesTheFile() {
        viewModel.export()
        assertEquals("loci-data-export.json", state.asksWhereFor)
        viewModel.asked()
        assertNull(state.asksWhereFor, "a rotation must not open a second dialog")
        assertTrue(state.isExporting)
        viewModel.save(::write)
        assertEquals(listOf("{}"), written)
        assertEquals(1, data.exports)
        assertFalse(state.isExporting)
        assertEquals(Message(UiText.Resource(R.string.export_saved), isError = false), state.exportMessage)
    }

    @Test
    fun theAppClosedBehindTheDialogFetchesAgain() {
        viewModel.save(::write)
        assertEquals(listOf("{}"), written)
        assertEquals(1, data.exports)
    }

    @Test
    fun backingOutOfTheDialogWritesNothing() {
        viewModel.export()
        viewModel.asked()
        viewModel.cancelled()
        assertFalse(state.isExporting)
        assertNull(state.exportMessage)
        viewModel.export()
        assertEquals(2, data.exports, "nothing was kept")
    }

    @Test
    fun aPlaceThatRefusesTheFileSaysSo() {
        viewModel.export()
        viewModel.save { false }
        assertEquals(Message(UiText.Resource(R.string.export_not_saved), isError = true), state.exportMessage)
        assertFalse(state.isExporting)
    }

    @Test
    fun anExportThatFailsAsksForNoPlace() {
        data.onExport = { refused(Kind.Offline) }
        viewModel.export()
        assertNull(state.asksWhereFor)
        assertFalse(state.isExporting)
        assertEquals(Message(UiText.Resource(DesignR.string.error_offline), isError = true), state.exportMessage)
    }

    @Test
    fun deletesOnlyAfterTheWholeWord() {
        listOf("", "delete", "DELET", "DELETE ").forEach {
            viewModel.confirmation.setTextAndPlaceCursorAtEnd(it)
            viewModel.delete()
        }
        assertEquals(0, data.deletions)
        data.onDelete = { refused(Kind.Other) }
        viewModel.confirmation.setTextAndPlaceCursorAtEnd("DELETE")
        viewModel.delete()
        assertEquals(1, data.deletions)
        assertEquals(Message(UiText.Resource(R.string.delete_failed), isError = true), state.deleteMessage)
        assertFalse(state.isDeleting)
    }

    private suspend fun write(bytes: ByteArray): Boolean = written.add(bytes.decodeToString())
}
