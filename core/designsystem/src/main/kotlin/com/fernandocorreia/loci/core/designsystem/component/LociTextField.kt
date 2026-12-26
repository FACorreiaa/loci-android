package com.fernandocorreia.loci.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/**
 * One line of text in a form, with its label above it. It never corrects: these are names, addresses and codes.
 * [contentType] lets a password manager fill it in. The field takes no more than [maxLength] letters.
 */
@Composable
public fun LociTextField(
    state: TextFieldState,
    label: String,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    maxLength: Int = Int.MAX_VALUE,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    contentType: ContentType? = null,
    onImeAction: KeyboardActionHandler? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().filledBy(contentType),
        inputTransformation = InputTransformation.maxLengthTrim(maxLength),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = LociTheme.colors.foreground),
        keyboardOptions = plainKeyboard(keyboardType, imeAction).copy(capitalization = capitalization),
        onKeyboardAction = onImeAction,
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactions,
        cursorBrush = SolidColor(LociTheme.colors.primary),
        decorator = { field -> FieldFrame(label, icon, placeholder, state.text.isEmpty(), focused, field) },
    )
}

/** A few lines in the person's own words, so the keyboard corrects them as usual. */
@Composable
public fun LociTextArea(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    maxLength: Int = Int.MAX_VALUE,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().alpha(if (enabled) 1f else DISABLED),
        enabled = enabled,
        inputTransformation = InputTransformation.maxLengthTrim(maxLength),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = LociTheme.colors.foreground),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 6),
        interactionSource = interactions,
        cursorBrush = SolidColor(LociTheme.colors.primary),
        decorator = { field -> FieldFrame(label, null, placeholder, state.text.isEmpty(), focused, field) },
    )
}

/** The same for a password, with a button that shows it. */
@Composable
public fun LociPasswordField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    imeAction: ImeAction = ImeAction.Next,
    contentType: ContentType = ContentType.Password,
    onImeAction: KeyboardActionHandler? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    var isShown by rememberSaveable { mutableStateOf(false) }
    val decorator = TextFieldDecorator { field ->
        FieldFrame(label, R.drawable.ic_lock, placeholder, state.text.isEmpty(), focused, field) {
            IconButton(onClick = { isShown = !isShown }) {
                Icon(
                    painterResource(if (isShown) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    contentDescription =
                        stringResource(if (isShown) R.string.password_hide else R.string.password_show),
                    tint = LociTheme.colors.mutedForeground,
                )
            }
        }
    }
    BasicSecureTextField(
        state = state,
        modifier = modifier.fillMaxWidth().filledBy(contentType),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = LociTheme.colors.foreground),
        keyboardOptions = plainKeyboard(KeyboardType.Password, imeAction),
        onKeyboardAction = onImeAction,
        interactionSource = interactions,
        cursorBrush = SolidColor(LociTheme.colors.primary),
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        decorator = decorator,
    )
}

/** Drawn inside the field, so TalkBack reads the label as part of it and a tap anywhere here starts typing. */
@Composable
private fun FieldFrame(
    label: String,
    @DrawableRes icon: Int?,
    placeholder: String,
    isEmpty: Boolean,
    isFocused: Boolean,
    field: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LociTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.mutedForeground)
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(colors.card)
                .border(1.dp, if (isFocused) colors.primary else colors.mutedForeground, shape)
                .padding(start = if (icon == null) 2.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(painterResource(icon), null, Modifier.size(20.dp), tint = colors.mutedForeground)
            Box(Modifier.weight(1f).padding(horizontal = LociTheme.spacing.md, vertical = 10.dp)) {
                if (isEmpty) {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.mutedForeground,
                        maxLines = 1,
                    )
                }
                field()
            }
            trailing?.invoke()
        }
    }
}

private fun Modifier.filledBy(type: ContentType?): Modifier =
    if (type == null) this else semantics { contentType = type }

private fun plainKeyboard(type: KeyboardType, action: ImeAction) =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = type,
        imeAction = action,
    )
