package com.itl.kglab.noteEncryptorManager.ui.screen.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.itl.kglab.noteEncryptorManager.R
import com.itl.kglab.noteEncryptorManager.tools.SettingInfo
import com.itl.kglab.noteEncryptorManager.ui.screen.main.data.SettingScreenInfo

/**
 * 手機全螢幕設定子頁面（附返回 TopAppBar）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    hashTypeList: List<String>,
    settingInfo: SettingScreenInfo,
    onAlgorithmSelected: (String) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onBackClicked: () -> Unit
) {
    Column(modifier = modifier) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text(text = stringResource(id = R.string.bottom_nav_item_setting)) },
            navigationIcon = {
                IconButton(onClick = onBackClicked) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(id = R.string.title_func_button_return)
                    )
                }
            }
        )

        SettingContent(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
            hashTypeList = hashTypeList,
            settingInfo = settingInfo,
            onAlgorithmSelected = onAlgorithmSelected,
            onToggleBiometric = onToggleBiometric
        )
    }
}

/**
 * 平板（Medium / Expanded）置中設定 Modal Dialog。
 */
@Composable
fun SettingModalDialog(
    maxWidth: Dp = 560.dp,
    hashTypeList: List<String>,
    settingInfo: SettingScreenInfo,
    onAlgorithmSelected: (String) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onDismissRequest: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = if (maxWidth != Dp.Unspecified) maxWidth else 560.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(id = R.string.bottom_nav_item_setting),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = onDismissRequest) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(id = R.string.common_close)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingContent(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    hashTypeList = hashTypeList,
                    settingInfo = settingInfo,
                    onAlgorithmSelected = onAlgorithmSelected,
                    onToggleBiometric = onToggleBiometric
                )
            }
        }
    }
}

/**
 * 設定核心內容元件（供手機全頁與平板 Dialog 共用），演算法採點選即自動儲存。
 */
@Composable
fun SettingContent(
    modifier: Modifier = Modifier,
    hashTypeList: List<String>,
    settingInfo: SettingScreenInfo,
    onAlgorithmSelected: (String) -> Unit,
    onToggleBiometric: (Boolean) -> Unit
) {
    val selectedAlgorithm = settingInfo.displayAlgorithmName

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.screen_setting_algorithm_menu_label),
                    style = MaterialTheme.typography.titleMedium
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    hashTypeList.forEachIndexed { index, algorithm ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = hashTypeList.size
                            ),
                            onClick = { onAlgorithmSelected(algorithm) },
                            selected = selectedAlgorithm == algorithm,
                            label = { Text(text = algorithm) }
                        )
                    }
                }

                Text(
                    text = stringResource(id = R.string.screen_setting_algorithm_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.screen_setting_biometric_toggle_label),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settingInfo.isBiometricEnabled,
                    onCheckedChange = onToggleBiometric
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewSettingScreen() {
    SettingScreen(
        modifier = Modifier.fillMaxSize(),
        hashTypeList = listOf("SHA-256", "SHA-512"),
        settingInfo = SettingScreenInfo(
            algorithmIndex = 0,
            isBiometricEnabled = true,
            info = SettingInfo(algorithmName = "SHA-256", isBiometricEnabled = true)
        ),
        onAlgorithmSelected = {},
        onToggleBiometric = {},
        onBackClicked = {}
    )
}
