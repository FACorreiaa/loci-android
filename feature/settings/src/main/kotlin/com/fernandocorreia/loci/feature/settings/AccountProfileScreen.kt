package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.GroupTitle
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.LociTextArea
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.account.ProfileEdits
import com.fernandocorreia.loci.core.domain.account.ProfileField

/** The account's name, contact and home. */
@Composable
public fun AccountProfileScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    AccountProfileRoute(onBack, modifier)
}

@Composable
private fun AccountProfileRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AccountProfileContent(state, viewModel.fields, viewModel::load, viewModel::save, onBack, modifier)
}

@Composable
internal fun AccountProfileContent(
    state: ProfileState,
    fields: Map<ProfileField, TextFieldState>,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stored = state.stored
    val hasChanges by
        remember(stored, fields) {
            derivedStateOf {
                stored != null &&
                    ProfileEdits.changes(stored, fields.mapValues { it.value.text.toString() }).isNotEmpty()
            }
        }
    LociPage(
        stringResource(R.string.profile),
        modifier,
        onBack,
        actions = { SaveAction(state.isSaving, hasChanges, onSave) },
    ) { padding ->
        if (stored == null) {
            NotLoaded(state.problem, onRetry, padding)
        } else {
            PageColumn(padding) {
                // "Saved." goes as soon as there is something new to save.
                FormMessage(state.message?.takeIf { it.isError || !hasChanges })
                FieldGroup(R.string.group_name) {
                    ProfileTextField(
                        ProfileField.DisplayName,
                        fields,
                        R.string.field_display_name,
                        ContentType.PersonFullName,
                    )
                    ProfileTextField(
                        ProfileField.FirstName,
                        fields,
                        R.string.field_first_name,
                        ContentType.PersonFirstName,
                    )
                    ProfileTextField(
                        ProfileField.LastName,
                        fields,
                        R.string.field_last_name,
                        ContentType.PersonLastName,
                    )
                    ProfileTextField(
                        ProfileField.Username,
                        fields,
                        R.string.field_username,
                        ContentType.Username,
                        capitalization = KeyboardCapitalization.None,
                    )
                }
                FieldGroup(R.string.group_contact) {
                    LociGroup { LociRow(stringResource(R.string.field_email), subtitle = state.email) }
                    ProfileTextField(
                        ProfileField.Phone,
                        fields,
                        R.string.field_phone,
                        ContentType.PhoneNumber,
                        placeholder = R.string.field_phone_hint,
                        keyboardType = KeyboardType.Phone,
                    )
                }
                FieldGroup(R.string.group_home) {
                    ProfileTextField(ProfileField.City, fields, R.string.field_city, ContentType.AddressLocality)
                    ProfileTextField(ProfileField.Country, fields, R.string.field_country, ContentType.AddressCountry)
                }
                LociTextArea(
                    fields.getValue(ProfileField.AboutYou),
                    stringResource(R.string.field_about),
                    placeholder = stringResource(R.string.field_about_hint),
                    maxLength = ProfileField.AboutYou.maxLength,
                )
            }
        }
    }
}

@Composable
private fun FieldGroup(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md)) {
        GroupTitle(stringResource(title))
        content()
    }
}

@Composable
private fun ProfileTextField(
    field: ProfileField,
    fields: Map<ProfileField, TextFieldState>,
    @StringRes label: Int,
    contentType: ContentType,
    @StringRes placeholder: Int? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    LociTextField(
        fields.getValue(field),
        stringResource(label),
        icon = null,
        placeholder = placeholder?.let { stringResource(it) }.orEmpty(),
        maxLength = field.maxLength,
        capitalization = capitalization,
        keyboardType = keyboardType,
        contentType = contentType,
    )
}
