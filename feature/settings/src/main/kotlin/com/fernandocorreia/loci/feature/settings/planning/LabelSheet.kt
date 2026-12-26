package com.fernandocorreia.loci.feature.settings.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociTextArea
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.feature.settings.R

private const val MAX_NAME = 200
private const val MAX_DESCRIPTION = 1000
private const val MAX_TYPE = 100

/** The form of an interest or a tag. Whether it is on is the switch in the list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LabelSheet(
    kind: LabelKind,
    editor: LabelEditor,
    fields: LabelFields,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val words = LabelWords.of(kind)
    val isTag = kind == LabelKind.Tag
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        containerColor = LociTheme.colors.background,
        contentColor = LociTheme.colors.foreground,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = LociTheme.spacing.xl)
                .padding(bottom = LociTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
        ) {
            Text(
                stringResource(if (editor.label == null) words.new else words.edit),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            FormMessage(editor.message)
            LociTextField(
                fields.name,
                stringResource(R.string.label_name),
                icon = null,
                maxLength = MAX_NAME,
                capitalization = KeyboardCapitalization.Sentences,
            )
            if (isTag) {
                LociTextField(
                    fields.type,
                    stringResource(R.string.label_type),
                    icon = null,
                    placeholder = stringResource(R.string.label_type_hint),
                    maxLength = MAX_TYPE,
                )
            }
            // The server keeps a tag's first description whatever an edit says.
            if (!isTag || editor.label == null) {
                LociTextArea(
                    fields.description,
                    stringResource(R.string.label_description),
                    maxLength = MAX_DESCRIPTION,
                )
            }
            LociButton(
                stringResource(R.string.save),
                onSave,
                isLoading = editor.isBusy,
                enabled = fields.name.text.isNotBlank() && (!isTag || fields.type.text.isNotBlank()),
            )
            if (editor.label != null) {
                LociButton(
                    stringResource(R.string.delete_item),
                    onDelete,
                    style = LociButtonStyle.Danger,
                    enabled = !editor.isBusy,
                )
            }
        }
    }
}
