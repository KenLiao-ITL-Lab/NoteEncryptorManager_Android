package com.itl.kglab.noteEncryptorManager.ui.screen.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itl.kglab.noteEncryptorManager.R
import com.itl.kglab.noteEncryptorManager.ui.adaptive.AdaptiveLayoutConfig
import com.itl.kglab.noteEncryptorManager.ui.adaptive.AdaptiveLayoutMode
import com.itl.kglab.noteEncryptorManager.ui.component.ContentTextCard
import com.itl.kglab.noteEncryptorManager.ui.data.NoteEventData

@Composable
fun ConverterScreen(
    modifier: Modifier = Modifier,
    adaptiveConfig: AdaptiveLayoutConfig = AdaptiveLayoutConfig.fromMode(AdaptiveLayoutMode.Compact),
    algorithmName: String = "SHA-256",
    inputText: String,
    onInputChange: (String) -> Unit,
    resultText: String,
    onAlgorithmChipClicked: () -> Unit = {},
    onConvertClicked: (String) -> Unit,
    onDuplicateClicked: () -> Unit,
    onSaveClicked: (NoteEventData) -> Unit,
    onClearClicked: () -> Unit
) {
    val hasResult = resultText.isNotBlank()
    val handleSave: () -> Unit = {
        if (hasResult) {
            onSaveClicked.invoke(
                NoteEventData(
                    inputMessage = inputText,
                    outputMessage = resultText
                )
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start,
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        AssistChip(
            onClick = onAlgorithmChipClicked,
            label = {
                Text(
                    text = stringResource(
                        id = R.string.screen_converter_algorithm_chip,
                        algorithmName
                    )
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.icon_settings_24),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (adaptiveConfig.useTwoPaneConverter) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(adaptiveConfig.sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                ConverterInputSection(
                    modifier = Modifier.weight(1f),
                    inputHeight = 260.dp,
                    inputValue = inputText,
                    onInputChange = onInputChange,
                    onConvertClicked = {
                        onConvertClicked.invoke(inputText)
                    }
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ConverterResultSection(
                        resultHeight = 260.dp,
                        resultText = resultText,
                        onCopyClicked = onDuplicateClicked
                    )
                    ConverterFunctionalButtonGroup(
                        hasResult = hasResult,
                        onDuplicateClicked = onDuplicateClicked,
                        onSaveClicked = handleSave,
                        onClearClicked = onClearClicked
                    )
                }
            }
        } else {
            ConverterInputSection(
                modifier = Modifier.fillMaxWidth(),
                inputValue = inputText,
                onInputChange = onInputChange,
                onConvertClicked = {
                    onConvertClicked.invoke(inputText)
                }
            )
            ConverterResultSection(
                modifier = Modifier.fillMaxWidth(),
                resultText = resultText,
                onCopyClicked = onDuplicateClicked
            )
            ConverterFunctionalButtonGroup(
                hasResult = hasResult,
                onDuplicateClicked = onDuplicateClicked,
                onSaveClicked = handleSave,
                onClearClicked = onClearClicked
            )
        }
    }
}

@Composable
fun ConverterInputSection(
    modifier: Modifier = Modifier,
    inputHeight: Dp = 180.dp,
    inputValue: String,
    onInputChange: (String) -> Unit,
    onConvertClicked: () -> Unit
) {
    Column(
        modifier = modifier
    ) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .height(inputHeight)
                .padding(bottom = 8.dp),
            value = inputValue,
            onValueChange = onInputChange,
            shape = RoundedCornerShape(12.dp),
            label = {
                Text(
                    text = stringResource(id = R.string.screen_converter_input_label)
                )
            }
        )

        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            onClick = onConvertClicked
        ) {
            Text(text = stringResource(id = R.string.screen_converter_convert_button))
        }
    }
}

@Composable
fun ConverterResultSection(
    modifier: Modifier = Modifier,
    resultHeight: Dp = 200.dp,
    resultText: String,
    onCopyClicked: (() -> Unit)? = null
) {
    ContentTextCard(
        modifier = modifier.height(resultHeight),
        label = stringResource(id = R.string.screen_converter_output_label),
        placeholderText = stringResource(id = R.string.screen_converter_output_placeholder),
        contentText = resultText,
        supportingText = stringResource(id = R.string.screen_converter_output_supporting_desc),
        isScrollable = true,
        isMonospace = true,
        onCopyClicked = onCopyClicked,
        onContentLongClicked = onCopyClicked
    )
}

@Composable
fun ConverterFunctionalButtonGroup(
    hasResult: Boolean,
    onDuplicateClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onClearClicked: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            modifier = Modifier.weight(1f),
            onClick = onDuplicateClicked,
            enabled = hasResult
        ) {
            Text(text = stringResource(id = R.string.screen_converter_copy_button))
        }

        FilledTonalButton(
            modifier = Modifier.weight(1.3f),
            onClick = onSaveClicked,
            enabled = hasResult
        ) {
            Text(text = stringResource(id = R.string.screen_converter_save_as_note_button))
        }

        OutlinedButton(
            modifier = Modifier.weight(1f),
            onClick = onClearClicked
        ) {
            Text(text = stringResource(id = R.string.screen_converter_clear_button))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun InputSectionPreview() {
    ConverterInputSection(
        inputValue = "Input String",
        onInputChange = {},
        onConvertClicked = {}
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewResultSection() {
    ConverterResultSection(
        resultText = "Result Text"
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewFunctionButtonGroup() {
    ConverterFunctionalButtonGroup(
        hasResult = true,
        onDuplicateClicked = {},
        onSaveClicked = {},
        onClearClicked = {}
    )
}

@PreviewScreenSizes
@Preview(showBackground = true)
@Composable
fun PreviewScreen() {
    ConverterScreen(
        adaptiveConfig = AdaptiveLayoutConfig.fromMode(AdaptiveLayoutMode.Expanded),
        algorithmName = "SHA-256",
        inputText = "Input Text",
        onInputChange = {},
        resultText = "Result Text",
        onConvertClicked = {},
        onDuplicateClicked = {},
        onSaveClicked = {},
        onClearClicked = {}
    )
}
