package com.itl.kglab.noteEncryptorManager.ui.screen.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itl.kglab.noteEncryptorManager.R
import com.itl.kglab.noteEncryptorManager.ui.component.ContentTextCard
import com.itl.kglab.noteEncryptorManager.ui.component.DescInputItem
import com.itl.kglab.noteEncryptorManager.ui.dialog.DeleteConfirmDialog
import com.itl.kglab.noteEncryptorManager.viewmodel.detail.NoteInfoTableData
import com.itl.kglab.noteEncryptorManager.viewmodel.detail.SampleSettingData

data class SampleTableEvent(
    val onConvertClicked: () -> Unit,
    val onInputValueChange: (String) -> Unit,
    val onOutputLongClicked: (String) -> Unit,
    val onSampleIndexValueChange: (String) -> Unit,
    val onSampleSizeValueChange: (String) -> Unit,
    val onSampleClicked: () -> Unit
)

/**
 * 平板雙窗格右側尚未選取筆記時顯示的空狀態引導畫面。
 */
@Composable
fun NoteDetailEmptyPane(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(id = R.string.screen_detail_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.screen_detail_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * 密語筆記未通過生物辨識前顯示的鎖定佔位畫面，絕不顯示任何明文內容。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailLockedPane(
    modifier: Modifier = Modifier,
    title: String,
    showBackButton: Boolean,
    onBackClicked: () -> Unit,
    onUnlockClicked: () -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (showBackButton) {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClicked) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.title_func_button_return)
                        )
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                text = stringResource(id = R.string.screen_detail_locked_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onUnlockClicked) {
                Text(text = stringResource(id = R.string.screen_detail_unlock_button))
            }
        }
    }
}

/**
 * 已解鎖筆記的三段式詳細與取樣畫面：
 * 1. 筆記基本資訊卡
 * 2. 取樣結果與取樣設定卡（高頻操作焦點）
 * 3. 原文與雜湊轉換卡（已有雜湊時預設摺疊，無雜湊時自動展開）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailContentPane(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    showBackButton: Boolean,
    showLockIcon: Boolean,
    algorithmName: String,
    noteInfo: NoteInfoTableData,
    sampleSetting: SampleSettingData,
    sampleTableEvent: SampleTableEvent,
    onBackClicked: () -> Unit,
    onEditClicked: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onCopyText: (String) -> Unit
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // 已有雜湊時預設摺疊，尚無雜湊（如 FAB 新增純筆記）時自動展開
    var isConverterExpanded by rememberSaveable(noteInfo.id) {
        mutableStateOf(sampleSetting.output.isBlank())
    }
    LaunchedEffect(noteInfo.id, sampleSetting.output.isBlank()) {
        if (sampleSetting.output.isBlank()) {
            isConverterExpanded = true
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 僅於手機單窗格顯示內層 TopAppBar；平板雙窗格已有外層主 TopAppBar，避免重複標題列與頂部留白
        if (showBackButton) {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showLockIcon) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = noteInfo.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClicked) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.title_func_button_return)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEditClicked) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(id = R.string.title_func_button_edit)
                        )
                    }
                    IconButton(onClick = { showDeleteConfirmDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.common_delete)
                        )
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = if (showBackButton) 12.dp else 4.dp,
                    bottom = 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 卡片 1：筆記基本資訊卡（平板雙窗格於標題列右側內嵌編輯與刪除按鈕）
            DetailNoteInfoCard(
                noteInfo = noteInfo,
                showLockIcon = showLockIcon,
                showInlineActions = !showBackButton,
                onEditClicked = onEditClicked,
                onDeleteClicked = { showDeleteConfirmDialog = true },
                onCopyNote = { onCopyText(noteInfo.note) }
            )

            // 卡片 2：取樣結果與取樣設定卡（高頻操作焦點）
            DetailSamplingCard(
                sampleSetting = sampleSetting,
                sampleTableEvent = sampleTableEvent,
                onCopySampled = { onCopyText(sampleSetting.sampledMessage) }
            )

            // 卡片 3：原文與雜湊轉換卡（可摺疊）
            DetailCollapsibleConverterCard(
                algorithmName = algorithmName,
                expanded = isConverterExpanded,
                onToggleExpand = { isConverterExpanded = !isConverterExpanded },
                sampleSetting = sampleSetting,
                sampleTableEvent = sampleTableEvent,
                onCopyOutput = { onCopyText(sampleSetting.output) }
            )
        }
    }

    if (showDeleteConfirmDialog) {
        DeleteConfirmDialog(
            noteTitle = noteInfo.title,
            onConfirmClicked = {
                showDeleteConfirmDialog = false
                onDeleteConfirmed()
            },
            onDismissRequest = {
                showDeleteConfirmDialog = false
            }
        )
    }
}

@Composable
private fun DetailNoteInfoCard(
    noteInfo: NoteInfoTableData,
    showLockIcon: Boolean,
    showInlineActions: Boolean,
    onEditClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onCopyNote: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showLockIcon) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = noteInfo.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (showInlineActions) {
                    IconButton(onClick = onEditClicked) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(id = R.string.title_func_button_edit)
                        )
                    }
                    IconButton(onClick = onDeleteClicked) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.common_delete)
                        )
                    }
                }
            }

            Text(
                text = noteInfo.time,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ContentTextCard(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(id = R.string.screen_editor_note_label),
                contentText = noteInfo.note,
                placeholderText = stringResource(id = R.string.screen_detail_note_placeholder),
                onCopyClicked = onCopyNote,
                onContentLongClicked = onCopyNote
            )
        }
    }
}

@Composable
private fun DetailSamplingCard(
    sampleSetting: SampleSettingData,
    sampleTableEvent: SampleTableEvent,
    onCopySampled: () -> Unit
) {
    val hasOutput = sampleSetting.output.isNotBlank()

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(id = R.string.screen_detail_sample_section),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            ContentTextCard(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(id = R.string.screen_detail_sample_result_label),
                contentText = sampleSetting.sampledMessage,
                placeholderText = stringResource(id = R.string.screen_detail_sample_result_placeholder),
                supportingText = stringResource(id = R.string.screen_converter_output_supporting_desc),
                isMonospace = true,
                onCopyClicked = onCopySampled,
                onContentLongClicked = onCopySampled
            )

            if (!hasOutput) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(id = R.string.screen_detail_sample_need_hash_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DescInputItem(
                    modifier = Modifier.weight(1f),
                    label = stringResource(id = R.string.screen_detail_sample_index_label),
                    supportingText = stringResource(id = R.string.screen_detail_sample_index_supporting),
                    value = sampleSetting.sampleIndex,
                    onValueChange = sampleTableEvent.onSampleIndexValueChange,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword
                    )
                )

                DescInputItem(
                    modifier = Modifier.weight(1f),
                    label = stringResource(id = R.string.screen_detail_sample_size_label),
                    supportingText = stringResource(id = R.string.screen_detail_sample_size_supporting),
                    value = sampleSetting.sampleSize,
                    onValueChange = sampleTableEvent.onSampleSizeValueChange,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword
                    )
                )
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = hasOutput,
                onClick = sampleTableEvent.onSampleClicked
            ) {
                Text(text = stringResource(id = R.string.screen_detail_sample_button))
            }
        }
    }
}

@Composable
private fun DetailCollapsibleConverterCard(
    algorithmName: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    sampleSetting: SampleSettingData,
    sampleTableEvent: SampleTableEvent,
    onCopyOutput: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.screen_detail_converter_section),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(
                            id = R.string.screen_converter_algorithm_chip,
                            algorithmName
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    painter = painterResource(
                        id = if (expanded) R.drawable.icon_expand_less_24 else R.drawable.icon_expand_more_24
                    ),
                    contentDescription = stringResource(
                        id = if (expanded) {
                            R.string.screen_detail_collapse_converter
                        } else {
                            R.string.screen_detail_expand_converter
                        }
                    )
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    DescInputItem(
                        modifier = Modifier.fillMaxWidth(),
                        value = sampleSetting.input,
                        label = stringResource(id = R.string.screen_detail_input),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onValueChange = sampleTableEvent.onInputValueChange,
                        supportingText = stringResource(id = R.string.screen_detail_input_supporting),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        )
                    )

                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = sampleTableEvent.onConvertClicked
                    ) {
                        Text(text = stringResource(id = R.string.screen_converter_convert_button))
                    }

                    ContentTextCard(
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(id = R.string.screen_converter_output_label),
                        contentText = sampleSetting.output,
                        placeholderText = stringResource(id = R.string.screen_converter_output_placeholder),
                        supportingText = stringResource(id = R.string.screen_converter_output_supporting_desc),
                        isMonospace = true,
                        onCopyClicked = onCopyOutput,
                        onContentLongClicked = onCopyOutput
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewNoteDetailContentPane() {
    NoteDetailContentPane(
        showBackButton = true,
        showLockIcon = true,
        algorithmName = "SHA-256",
        noteInfo = NoteInfoTableData(
            id = 1L,
            title = "銀行登入密語",
            time = "2026-12-09 13:00",
            note = "測試備註內容",
            isPrivate = true
        ),
        sampleSetting = SampleSettingData(
            id = 1L,
            input = "my-secret",
            output = "a8f92K10xPqR7vLmN2cT5bW8yH4jD6sE",
            sampledMessage = "f92K10xP",
            sampleIndex = "2",
            sampleSize = "8"
        ),
        sampleTableEvent = SampleTableEvent(
            onConvertClicked = {},
            onInputValueChange = {},
            onOutputLongClicked = {},
            onSampleIndexValueChange = {},
            onSampleSizeValueChange = {},
            onSampleClicked = {}
        ),
        onBackClicked = {},
        onEditClicked = {},
        onDeleteConfirmed = {},
        onCopyText = {}
    )
}
