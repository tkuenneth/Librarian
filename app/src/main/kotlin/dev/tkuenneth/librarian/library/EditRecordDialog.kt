/*
 * Copyright 2026 Thomas Künneth
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.tkuenneth.librarian.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.tkuenneth.librarian.DialogButton
import dev.tkuenneth.librarian.IconAction
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind

@Composable
fun EditRecordDialog(edit: RecordEdit, onSave: (RecognizedRecord) -> Unit, onDismiss: () -> Unit) {
    val record = edit.stored.record
    val artist = rememberTextFieldState(record.artist)
    val album = rememberTextFieldState(record.album)
    var isSingle by rememberSaveable { mutableStateOf(record.kind == RecordKind.Single) }
    var checked by rememberSaveable { mutableStateOf(false) }
    val edited = record.copy(
        artist = artist.text.toString(),
        album = album.text.toString(),
        kind = if (isSingle) RecordKind.Single else RecordKind.Lp,
    )
    val save = {
        checked = true
        if (edited.artist.isNotBlank() && edited.album.isNotBlank()) onSave(edited)
    }
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
    ) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(DIALOG_PADDING),
                verticalArrangement = Arrangement.spacedBy(FIELD_SPACING),
            ) {
                Text(
                    text = stringResource(R.string.edit_record),
                    color = AlertDialogDefaults.titleContentColor,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(FIELD_SPACING)) {
                        EditField(
                            state = artist,
                            label = R.string.band_name,
                            error = R.string.band_name_missing.takeIf { checked && edited.artist.isBlank() },
                            imeAction = ImeAction.Next,
                        )
                        EditField(
                            state = album,
                            label = R.string.album_title,
                            error = when {
                                checked && edited.album.isBlank() -> R.string.album_title_missing
                                edited == edit.alreadyStored -> R.string.already_stored
                                else -> null
                            },
                            imeAction = ImeAction.Done,
                            onKeyboardAction = { save() },
                        )
                    }
                    IconAction(R.drawable.ic_swap_vert, R.string.swap_band_and_album) {
                        val band = artist.text.toString()
                        artist.setTextAndPlaceCursorAtEnd(album.text.toString())
                        album.setTextAndPlaceCursorAtEnd(band)
                    }
                }
                SingleCheckbox(isSingle) { isSingle = it }
                Row(
                    modifier = Modifier.align(Alignment.End).padding(top = BUTTONS_TOP_PADDING),
                    horizontalArrangement = Arrangement.spacedBy(BUTTON_SPACING),
                ) {
                    DialogButton(stringResource(R.string.cancel), onDismiss)
                    DialogButton(stringResource(R.string.save), save)
                }
            }
        }
    }
}

@Composable
private fun SingleCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .heightIn(min = CHECKBOX_ROW_HEIGHT),
        horizontalArrangement = Arrangement.spacedBy(CHECKBOX_SPACING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text = stringResource(R.string.single), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun EditField(
    state: TextFieldState,
    @StringRes label: Int,
    @StringRes error: Int?,
    imeAction: ImeAction,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    OutlinedTextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } },
        trailingIcon = error?.let { { Icon(painter = painterResource(R.drawable.ic_error), contentDescription = null) } },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = imeAction),
        onKeyboardAction = onKeyboardAction,
    )
}

private val DIALOG_PADDING = 24.dp
private val FIELD_SPACING = 16.dp
private val CHECKBOX_ROW_HEIGHT = 48.dp
private val CHECKBOX_SPACING = 16.dp
private val BUTTONS_TOP_PADDING = 8.dp
private val BUTTON_SPACING = 8.dp
