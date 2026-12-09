package com.itl.kglab.noteEncryptorManager.ui.screen.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.itl.kglab.noteEncryptorManager.R
import com.itl.kglab.noteEncryptorManager.ui.component.ContentTextCard
import com.itl.kglab.noteEncryptorManager.viewmodel.editor.EditorNoteInfoData

/**
 * 手機全螢幕新增／編輯筆記子頁面。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    isEditMode: Boolean,
    isSaving: Boolean,
    noteInfo: EditorNoteInfoData,
    isBiometricEnabled: Boolean,
    onTableChanged: (EditorNoteInfoData) -> Unit,
    onBiometricDisabledClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    onCopyContent: (String) -> Unit
) {
    BackHandler(enabled = !isSaving) {
        onCancelClicked()
    }

    val titleRes = if (isEditMode) {
        R.string.screen_editor_edit_title
    } else {
        R.string.screen_editor_create_title
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text(text = stringResource(id = titleRes)) },
            navigationIcon = {
                IconButton(
                    onClick = onCancelClicked,
                    enabled = !isSaving
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(id = R.string.title_func_button_return)
                    )
                }
            },
            actions = {
                Button(
                    onClick = onSaveClicked,
                    enabled = !isSaving,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(text = stringResource(id = R.string.title_func_button_save))
                }
            }
        )

        NoteEditorContent(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 12.dp),
            noteInfo = noteInfo,
            isBiometricEnabled = isBiometricEnabled,
            onTableChanged = onTableChanged,
            onBiometricDisabledClicked = onBiometricDisabledClicked,
            onCopyContent = onCopyContent
        )
    }
}

/**
 * 平板（Medium / Expanded）置中新增／編輯筆記 Modal Dialog。
 */
@Composable
fun NoteEditorModalDialog(
    maxWidth: Dp = 600.dp,
    isEditMode: Boolean,
    isSaving: Boolean,
    noteInfo: EditorNoteInfoData,
    isBiometricEnabled: Boolean,
    onTableChanged: (EditorNoteInfoData) -> Unit,
    onBiometricDisabledClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onDismissRequest: () -> Unit,
    onCopyContent: (String) -> Unit
) {
    val titleRes = if (isEditMode) {
        R.string.screen_editor_edit_title
    } else {
        R.string.screen_editor_create_title
    }

    Dialog(
        onDismissRequest = {
            if (!isSaving) onDismissRequest()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = if (maxWidth != Dp.Unspecified) maxWidth else 600.dp)
                .imePadding(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(id = titleRes),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(
                        onClick = onDismissRequest,
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(id = R.string.common_close)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                NoteEditorContent(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    noteInfo = noteInfo,
                    isBiometricEnabled = isBiometricEnabled,
                    onTableChanged = onTableChanged,
                    onBiometricDisabledClicked = onBiometricDisabledClicked,
                    onCopyContent = onCopyContent
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        enabled = !isSaving
                    ) {
                        Text(text = stringResource(id = R.string.common_cancel))
                    }
                    Button(
                        onClick = onSaveClicked,
                        enabled = !isSaving
                    ) {
                        Text(text = stringResource(id = R.string.title_func_button_save))
                    }
                }
            }
        }
    }
}

/**
 * 新增／編輯核心表單內容（供手機全螢幕與平板 Modal Dialog 共用）。
 */
@Composable
fun NoteEditorContent(
    modifier: Modifier = Modifier,
    noteInfo: EditorNoteInfoData,
    isBiometricEnabled: Boolean,
    onTableChanged: (EditorNoteInfoData) -> Unit,
    onBiometricDisabledClicked: () -> Unit,
    onCopyContent: (String) -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (noteInfo.time.isNotBlank()) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                text = noteInfo.time
            )
        }

        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = noteInfo.title,
            maxLines = 1,
            onValueChange = { onTableChanged(noteInfo.copy(title = it)) },
            label = {
                Text(text = stringResource(id = R.string.screen_editor_title_label))
            },
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (isBiometricEnabled) {
                        onTableChanged(noteInfo.copy(isPrivate = !noteInfo.isPrivate))
                    } else {
                        onBiometricDisabledClicked()
                    }
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(id = R.string.screen_editor_private_checkbox_label),
                color = if (isBiometricEnabled) {
                    Color.Unspecified
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                }
            )

            Switch(
                checked = noteInfo.isPrivate,
                onCheckedChange = null,
                enabled = isBiometricEnabled
            )
        }

        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = noteInfo.note,
            onValueChange = { onTableChanged(noteInfo.copy(note = it)) },
            label = {
                Text(text = stringResource(id = R.string.screen_editor_note_label))
            },
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done
            )
        )

        if (noteInfo.input.isNotBlank() || noteInfo.output.isNotBlank()) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            ContentTextCard(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(id = R.string.screen_detail_input),
                contentText = noteInfo.input,
                supportingText = stringResource(id = R.string.screen_converter_output_supporting_desc),
                isMonospace = true,
                onCopyClicked = { onCopyContent(noteInfo.input) },
                onContentLongClicked = { onCopyContent(noteInfo.input) }
            )

            ContentTextCard(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(id = R.string.screen_converter_output_label),
                contentText = noteInfo.output,
                supportingText = stringResource(id = R.string.screen_converter_output_supporting_desc),
                isMonospace = true,
                onCopyClicked = { onCopyContent(noteInfo.output) },
                onContentLongClicked = { onCopyContent(noteInfo.output) }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewNoteEditorScreen() {
    NoteEditorScreen(
        isEditMode = true,
        isSaving = false,
        noteInfo = EditorNoteInfoData(
            id = 1L,
            time = "2026-12-09 13:30",
            title = "銀行登入密語",
            note = "測試備註",
            input = "SampleSecretInput",
            output = "SampleHashOutput1234567890",
            isPrivate = true
        ),
        isBiometricEnabled = true,
        onTableChanged = {},
        onBiometricDisabledClicked = {},
        onSaveClicked = {},
        onCancelClicked = {},
        onCopyContent = {}
    )
}
