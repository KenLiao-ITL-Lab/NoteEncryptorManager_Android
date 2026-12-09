package com.itl.kglab.noteEncryptorManager.ui.screen.main.route

import android.content.ClipData
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.itl.kglab.noteEncryptorManager.R
import com.itl.kglab.noteEncryptorManager.manager.BiometricPromptManager
import com.itl.kglab.noteEncryptorManager.tools.SettingInputRegex
import com.itl.kglab.noteEncryptorManager.ui.adaptive.AdaptiveLayoutConfig
import com.itl.kglab.noteEncryptorManager.ui.adaptive.AdaptiveLayoutMode
import com.itl.kglab.noteEncryptorManager.ui.data.PendingAuthAction
import com.itl.kglab.noteEncryptorManager.ui.dialog.LoadingDialog
import com.itl.kglab.noteEncryptorManager.ui.screen.detail.NoteDetailContentPane
import com.itl.kglab.noteEncryptorManager.ui.screen.detail.NoteDetailEmptyPane
import com.itl.kglab.noteEncryptorManager.ui.screen.detail.NoteDetailLockedPane
import com.itl.kglab.noteEncryptorManager.ui.screen.detail.SampleTableEvent
import com.itl.kglab.noteEncryptorManager.ui.screen.editor.NoteEditorModalDialog
import com.itl.kglab.noteEncryptorManager.ui.screen.editor.NoteEditorScreen
import com.itl.kglab.noteEncryptorManager.ui.screen.main.ConverterScreen
import com.itl.kglab.noteEncryptorManager.ui.screen.main.NoteListScreen
import com.itl.kglab.noteEncryptorManager.ui.screen.main.SettingModalDialog
import com.itl.kglab.noteEncryptorManager.ui.screen.main.SettingScreen
import com.itl.kglab.noteEncryptorManager.viewmodel.detail.DetailViewModel
import com.itl.kglab.noteEncryptorManager.viewmodel.editor.EditorViewModel
import com.itl.kglab.noteEncryptorManager.viewmodel.main.DetailSelectionState
import com.itl.kglab.noteEncryptorManager.viewmodel.main.MainViewModel
import kotlinx.coroutines.launch

/**
 * 單一 Activity 內部路由與對話框協調器。
 * 關於 Type safety in Kotlin DSL and Navigation Compose 可參考：
 * - https://developer.android.com/guide/navigation/design/type-safety
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun MainRoute(
    modifier: Modifier = Modifier,
    navHostController: NavHostController,
    adaptiveConfig: AdaptiveLayoutConfig = AdaptiveLayoutConfig.fromMode(AdaptiveLayoutMode.Compact),
    viewModel: MainViewModel,
    detailViewModel: DetailViewModel,
    editorViewModel: EditorViewModel,
    bioAuthManager: BiometricPromptManager,
    showSettingsDialog: Boolean = false,
    onSinglePaneDetailActiveChange: (Boolean) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDismissSettingsDialog: () -> Unit = {},
    onShowSnackbar: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()

    var showEnrollDialog by rememberSaveable { mutableStateOf(false) }
    var showSystemBiometricRemovedDialog by rememberSaveable { mutableStateOf(false) }
    var disableBiometricPrivateCount by rememberSaveable { mutableStateOf<Int?>(null) }

    val enrollLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = {}
    )

    fun copyToClipboard(content: String) {
        if (content.isBlank()) return
        val clipData = ClipData.newPlainText("plain text", content)
        coroutineScope.launch {
            clipboardManager.setClipEntry(ClipEntry(clipData))
            onShowSnackbar(context.getString(R.string.common_copied_to_clipboard))
        }
    }

    fun openSystemBiometricSettings() {
        val enrollIntent = if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BIOMETRIC_STRONG or DEVICE_CREDENTIAL
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        enrollLauncher.launch(enrollIntent)
    }

    fun syncDetailWithSelection(selection: DetailSelectionState) {
        when (selection) {
            DetailSelectionState.Idle,
            is DetailSelectionState.Locked -> detailViewModel.clearLoadedNote()
            is DetailSelectionState.Unlocked -> detailViewModel.loadNoteForce(selection.noteId)
        }
    }

    fun checkSystemBiometricConsistency() {
        val isReady = BiometricPromptManager.isSystemBiometricReady(context)
        viewModel.updateSystemBiometricReady(isReady)
        if (viewModel.state.isSettingLoaded &&
            viewModel.state.settingInfo.isBiometricEnabled &&
            !isReady
        ) {
            viewModel.disableBiometricBecauseSystemRemoved()
            showSystemBiometricRemovedDialog = true
        }
        val synced = viewModel.syncSelectionWithBiometricState()
        if (synced is DetailSelectionState.Locked) {
            detailViewModel.clearLoadedNote()
        } else if (synced is DetailSelectionState.Unlocked && detailViewModel.noteInfoState.id != synced.noteId) {
            detailViewModel.loadNoteForce(synced.noteId)
        }
    }

    fun handleAlgorithmSelected(algorithmName: String) {
        viewModel.updateAlgorithm(algorithmName)
        detailViewModel.refreshBiometricSetting()
        onShowSnackbar(
            context.getString(R.string.screen_setting_algorithm_updated, algorithmName)
        )
    }

    fun handleToggleBiometric(targetState: Boolean) {
        val supportState = bioAuthManager.checkBiometricSupport()
        if (supportState == BiometricPromptManager.BioAuthResult.HardwareUnavailable ||
            supportState == BiometricPromptManager.BioAuthResult.FeatureUnavailable
        ) {
            onShowSnackbar(context.getString(R.string.biometric_not_supported))
        } else if (targetState && supportState == BiometricPromptManager.BioAuthResult.AuthenticationNotSet) {
            showEnrollDialog = true
        } else if (!targetState) {
            // 需求 2：關閉前檢查資料庫是否有上鎖筆記
            viewModel.checkPrivateNoteCount { privateCount ->
                if (privateCount > 0) {
                    disableBiometricPrivateCount = privateCount
                } else {
                    viewModel.updatePendingAuthAction(PendingAuthAction.ToggleBiometric(false))
                    bioAuthManager.showBiometricPrompt(
                        title = context.getString(R.string.biometric_auth_title),
                        desc = context.getString(R.string.biometric_prompt_disable)
                    )
                }
            }
        } else {
            viewModel.updatePendingAuthAction(PendingAuthAction.ToggleBiometric(true))
            bioAuthManager.showBiometricPrompt(
                title = context.getString(R.string.biometric_auth_title),
                desc = context.getString(R.string.biometric_prompt_enable)
            )
        }
    }

    fun navigateToConverter() {
        navHostController.navigate(MainBottomNavigationItem.Converter) {
            popUpTo(navHostController.graph.startDestinationId)
            launchSingleTop = true
        }
    }

    fun openEditorContainer() {
        if (!adaptiveConfig.useModalDialogForSecondaryScreens) {
            navHostController.navigate(MainBottomNavigationItem.Editor) {
                launchSingleTop = true
            }
        }
    }

    fun closeEditorContainer() {
        editorViewModel.closeEditor()
        if (navHostController.currentDestination?.hasRoute<MainBottomNavigationItem.Editor>() == true) {
            navHostController.popBackStack()
        }
    }

    fun openCreateNoteEditor(input: String, output: String) {
        editorViewModel.openForCreate(input = input, output = output)
        openEditorContainer()
    }

    fun openEditNoteEditor(noteId: Long) {
        editorViewModel.openForEdit(noteId)
        openEditorContainer()
    }

    val screenModifier = Modifier
        .fillMaxSize()
        .padding(horizontal = adaptiveConfig.horizontalPadding)

    // 首次設定載入完成或設定變動時檢查系統身份辨識一致性（需求 5）
    LaunchedEffect(
        viewModel.state.isSettingLoaded,
        viewModel.state.settingInfo.isBiometricEnabled
    ) {
        checkSystemBiometricConsistency()
    }

    // 監聽編輯表單非同步儲存完成事件：關閉容器、刷新資料並以 Snackbar 回饋
    LaunchedEffect(editorViewModel) {
        editorViewModel.saveCompleted.collect { saveResult ->
            if (navHostController.currentDestination?.hasRoute<MainBottomNavigationItem.Editor>() == true) {
                navHostController.popBackStack()
            }
            viewModel.getNoteInfoList()
            if (saveResult.wasCreate) {
                viewModel.clear()
                onShowSnackbar(context.getString(R.string.screen_editor_saved_message))
            } else {
                val unlocked = viewModel.detailSelection as? DetailSelectionState.Unlocked
                if (unlocked != null && unlocked.noteId == saveResult.noteId) {
                    detailViewModel.refreshNoteInfo(saveResult.noteId)
                }
                onShowSnackbar(context.getString(R.string.screen_editor_updated_message))
            }
        }
    }

    // 收集生物辨識事件流，並由 ViewModel 保存 pendingAuthAction 以跨組態變更
    LaunchedEffect(bioAuthManager) {
        bioAuthManager.promptResult.collect { result ->
            when (result) {
                is BiometricPromptManager.BioAuthResult.AuthenticationError -> {
                    viewModel.clearPendingAuthAction()
                    if (result.errorMessage.isNotBlank()) {
                        onShowSnackbar(result.errorMessage)
                    }
                }
                BiometricPromptManager.BioAuthResult.AuthenticationFailed -> {
                    onShowSnackbar(context.getString(R.string.biometric_auth_failed))
                }
                BiometricPromptManager.BioAuthResult.AuthenticationSuccess -> {
                    when (val action = viewModel.pendingAuthAction) {
                        is PendingAuthAction.OpenDetail -> {
                            viewModel.unlockSelectedNote(action.id)
                            detailViewModel.loadNoteForce(action.id)
                        }
                        is PendingAuthAction.EditNote -> {
                            openEditNoteEditor(action.id)
                        }
                        is PendingAuthAction.DeleteNote -> {
                            val wasSelected = viewModel.detailSelection.selectedNoteId == action.id
                            viewModel.deleteNoteInfoById(action.id)
                            if (wasSelected) {
                                detailViewModel.clearLoadedNote()
                            }
                        }
                        is PendingAuthAction.ToggleBiometric -> {
                            val currentSetting = viewModel.state.settingInfo
                            val newSetting = currentSetting.copy(
                                isBiometricEnabled = action.targetState,
                                info = currentSetting.info.copy(isBiometricEnabled = action.targetState)
                            )
                            viewModel.saveSettingInfo(newSetting)
                            editorViewModel.refreshBiometricSetting()
                        }
                        null -> {}
                    }
                    viewModel.clearPendingAuthAction()
                }
                BiometricPromptManager.BioAuthResult.FeatureUnavailable,
                BiometricPromptManager.BioAuthResult.HardwareUnavailable -> {
                    viewModel.clearPendingAuthAction()
                    onShowSnackbar(context.getString(R.string.biometric_unavailable))
                }
                BiometricPromptManager.BioAuthResult.AuthenticationNotSet -> {
                    viewModel.clearPendingAuthAction()
                    showEnrollDialog = true
                }
                BiometricPromptManager.BioAuthResult.Init -> {}
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.getNoteInfoList()
        detailViewModel.refreshBiometricSetting()
        editorViewModel.refreshBiometricSetting()
        checkSystemBiometricConsistency()
    }

    // App 進入背景時，自動將已解鎖之密語筆記重新上鎖並清空記憶體中的明文
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (viewModel.relockSelectedNoteIfPrivate()) {
            detailViewModel.clearLoadedNote()
        }
    }

    // 平板（Medium / Expanded）置中設定 Modal Dialog
    if (showSettingsDialog) {
        SettingModalDialog(
            maxWidth = adaptiveConfig.settingDialogMaxWidth,
            hashTypeList = viewModel.getHashTypeList(),
            settingInfo = viewModel.state.settingInfo,
            onAlgorithmSelected = ::handleAlgorithmSelected,
            onToggleBiometric = ::handleToggleBiometric,
            onDismissRequest = onDismissSettingsDialog
        )
    }

    // 平板（Medium / Expanded）置中新增／編輯 Modal Dialog
    if (adaptiveConfig.useModalDialogForSecondaryScreens && editorViewModel.isEditorOpen) {
        NoteEditorModalDialog(
            maxWidth = adaptiveConfig.dialogMaxWidth,
            isEditMode = editorViewModel.isEditMode,
            isSaving = editorViewModel.isSaving,
            noteInfo = editorViewModel.viewState.noteInfo,
            isBiometricEnabled = viewModel.state.isBiometricEffective,
            onTableChanged = { updated ->
                editorViewModel.updateNoteInfo(
                    title = updated.title,
                    note = updated.note,
                    isPrivate = updated.isPrivate
                )
            },
            onBiometricDisabledClicked = {
                onShowSnackbar(context.getString(R.string.biometric_editor_disabled_toast))
            },
            onSaveClicked = {
                editorViewModel.saveNoteInfo()
            },
            onDismissRequest = ::closeEditorContainer,
            onCopyContent = ::copyToClipboard
        )
    }

    // 系統尚未設定生物辨識引導對話框
    if (showEnrollDialog) {
        AlertDialog(
            onDismissRequest = { showEnrollDialog = false },
            title = { Text(stringResource(id = R.string.biometric_enroll_dialog_title)) },
            text = { Text(stringResource(id = R.string.biometric_enroll_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEnrollDialog = false
                        openSystemBiometricSettings()
                    }
                ) {
                    Text(stringResource(id = R.string.biometric_enroll_dialog_go_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEnrollDialog = false }
                ) {
                    Text(stringResource(id = R.string.common_cancel))
                }
            }
        )
    }

    // 需求 5：系統取消身份辨識後的自動關閉提醒對話框
    if (showSystemBiometricRemovedDialog) {
        AlertDialog(
            onDismissRequest = { showSystemBiometricRemovedDialog = false },
            title = { Text(stringResource(id = R.string.dialog_system_biometric_removed_title)) },
            text = { Text(stringResource(id = R.string.dialog_system_biometric_removed_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSystemBiometricRemovedDialog = false
                        openSystemBiometricSettings()
                    }
                ) {
                    Text(stringResource(id = R.string.biometric_enroll_dialog_go_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSystemBiometricRemovedDialog = false }
                ) {
                    Text(stringResource(id = R.string.common_confirm))
                }
            }
        )
    }

    // 需求 2：關閉 App 身份辨識時，若資料庫已有上鎖筆記則跳出確認對話框
    disableBiometricPrivateCount?.let { privateCount ->
        AlertDialog(
            onDismissRequest = { disableBiometricPrivateCount = null },
            title = { Text(stringResource(id = R.string.dialog_disable_biometric_title)) },
            text = {
                Text(
                    stringResource(
                        id = R.string.dialog_disable_biometric_message,
                        privateCount
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        disableBiometricPrivateCount = null
                        viewModel.updatePendingAuthAction(PendingAuthAction.ToggleBiometric(false))
                        bioAuthManager.showBiometricPrompt(
                            title = context.getString(R.string.biometric_auth_title),
                            desc = context.getString(R.string.biometric_prompt_disable)
                        )
                    }
                ) {
                    Text(stringResource(id = R.string.common_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { disableBiometricPrivateCount = null }
                ) {
                    Text(stringResource(id = R.string.common_cancel))
                }
            }
        )
    }

    if (detailViewModel.uiState.isLoading || editorViewModel.isSaving) {
        LoadingDialog()
    }

    NavHost(
        modifier = modifier,
        navController = navHostController,
        startDestination = MainBottomNavigationItem.Converter
    ) {
        composable<MainBottomNavigationItem.NoteList> {
            val isBiometricEffective = viewModel.state.isBiometricEffective
            val keyboardManager = LocalSoftwareKeyboardController.current
            val baseDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfo())
            val scaffoldDirective = baseDirective.copy(
                maxHorizontalPartitions = if (adaptiveConfig.useListDetailTwoPane) 2 else 1
            )
            val listDetailNavigator = rememberListDetailPaneScaffoldNavigator<Long>(
                scaffoldDirective = scaffoldDirective
            )

            val isListVisible =
                listDetailNavigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Expanded
            val isDetailVisible =
                listDetailNavigator.scaffoldValue[ListDetailPaneScaffoldRole.Detail] == PaneAdaptedValue.Expanded
            val isSinglePaneDetail = !isListVisible && isDetailVisible

            LaunchedEffect(isSinglePaneDetail) {
                onSinglePaneDetailActiveChange(isSinglePaneDetail)
            }

            // 離開筆記分頁（如切換至轉換頁）時自動重鎖密語筆記並重置單窗格旗標
            DisposableEffect(Unit) {
                onDispose {
                    onSinglePaneDetailActiveChange(false)
                    if (!editorViewModel.isEditorOpen && viewModel.relockSelectedNoteIfPrivate()) {
                        detailViewModel.clearLoadedNote()
                    }
                }
            }

            // 若目前檢視中的筆記遭刪除且處於手機單窗格詳細頁，自動退回清單
            LaunchedEffect(viewModel.detailSelection, isSinglePaneDetail) {
                if (viewModel.detailSelection is DetailSelectionState.Idle &&
                    isSinglePaneDetail &&
                    listDetailNavigator.canNavigateBack()
                ) {
                    listDetailNavigator.navigateBack()
                }
            }

            fun triggerUnlockPrompt(noteId: Long, title: String) {
                viewModel.updatePendingAuthAction(PendingAuthAction.OpenDetail(noteId))
                bioAuthManager.showBiometricPrompt(
                    title = context.getString(R.string.biometric_auth_title),
                    desc = context.getString(R.string.biometric_prompt_view_note, title)
                )
            }

            val sampleTableEvent = SampleTableEvent(
                onInputValueChange = { input -> detailViewModel.setInput(input) },
                onConvertClicked = {
                    keyboardManager?.hide()
                    detailViewModel.convertMessage()
                },
                onOutputLongClicked = { output -> copyToClipboard(output) },
                onSampleIndexValueChange = { index ->
                    if (index.matches(SettingInputRegex.sampleIndexInputRegex)) {
                        detailViewModel.setSampleIndex(index)
                    }
                },
                onSampleSizeValueChange = { size ->
                    if (size.matches(SettingInputRegex.sampleSizeInputRegex)) {
                        detailViewModel.setSampleSize(size)
                    }
                },
                onSampleClicked = {
                    keyboardManager?.hide()
                    detailViewModel.sampleMessage()
                }
            )

            NavigableListDetailPaneScaffold(
                navigator = listDetailNavigator,
                modifier = Modifier.fillMaxSize(),
                listPane = {
                    AnimatedPane {
                        NoteListScreen(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = adaptiveConfig.horizontalPadding,
                                    end = if (adaptiveConfig.useListDetailTwoPane) 8.dp else adaptiveConfig.horizontalPadding
                                ),
                            noteList = viewModel.state.noteInfoList,
                            selectedNoteId = if (adaptiveConfig.useListDetailTwoPane) {
                                viewModel.detailSelection.selectedNoteId
                            } else {
                                null
                            },
                            useMultiColumnGrid = adaptiveConfig.mode == AdaptiveLayoutMode.Medium,
                            isBiometricEffective = isBiometricEffective,
                            onGoToConverterClicked = ::navigateToConverter,
                            onBiometricHintClicked = onOpenSettings,
                            onItemCardClicked = { info ->
                                val nextSelection = viewModel.selectNote(info)
                                syncDetailWithSelection(nextSelection)
                                coroutineScope.launch {
                                    listDetailNavigator.navigateTo(
                                        pane = ListDetailPaneScaffoldRole.Detail,
                                        contentKey = info.id
                                    )
                                }
                                if (nextSelection is DetailSelectionState.Locked) {
                                    triggerUnlockPrompt(info.id, info.title)
                                }
                            },
                            onItemEditClicked = { info ->
                                if (info.isPrivate && isBiometricEffective) {
                                    viewModel.updatePendingAuthAction(PendingAuthAction.EditNote(info.id))
                                    bioAuthManager.showBiometricPrompt(
                                        title = context.getString(R.string.biometric_auth_title),
                                        desc = context.getString(R.string.biometric_prompt_edit_note, info.title)
                                    )
                                } else {
                                    openEditNoteEditor(info.id)
                                }
                            },
                            onItemDeleteClicked = { info ->
                                if (info.isPrivate && isBiometricEffective) {
                                    viewModel.updatePendingAuthAction(PendingAuthAction.DeleteNote(info.id))
                                    bioAuthManager.showBiometricPrompt(
                                        title = context.getString(R.string.biometric_auth_title),
                                        desc = context.getString(R.string.biometric_prompt_delete_note, info.title)
                                    )
                                } else {
                                    val wasSelected = viewModel.detailSelection.selectedNoteId == info.id
                                    viewModel.deleteNoteInfoById(info.id)
                                    if (wasSelected) {
                                        detailViewModel.clearLoadedNote()
                                    }
                                }
                            }
                        )
                    }
                },
                detailPane = {
                    AnimatedPane {
                        val navigateBackToList: () -> Unit = {
                            keyboardManager?.hide()
                            if (viewModel.relockSelectedNoteIfPrivate()) {
                                detailViewModel.clearLoadedNote()
                            }
                            coroutineScope.launch {
                                listDetailNavigator.navigateBack()
                            }
                        }

                        when (val selection = viewModel.detailSelection) {
                            DetailSelectionState.Idle -> {
                                NoteDetailEmptyPane()
                            }
                            is DetailSelectionState.Locked -> {
                                NoteDetailLockedPane(
                                    title = selection.title,
                                    showBackButton = isSinglePaneDetail,
                                    onBackClicked = navigateBackToList,
                                    onUnlockClicked = {
                                        triggerUnlockPrompt(selection.noteId, selection.title)
                                    }
                                )
                            }
                            is DetailSelectionState.Unlocked -> {
                                NoteDetailContentPane(
                                    horizontalPadding = if (adaptiveConfig.useListDetailTwoPane) 24.dp else adaptiveConfig.horizontalPadding,
                                    showBackButton = isSinglePaneDetail,
                                    showLockIcon = detailViewModel.noteInfoState.isPrivate && isBiometricEffective,
                                    algorithmName = viewModel.state.settingInfo.displayAlgorithmName,
                                    noteInfo = detailViewModel.noteInfoState,
                                    sampleSetting = detailViewModel.settingState,
                                    sampleTableEvent = sampleTableEvent,
                                    onBackClicked = navigateBackToList,
                                    onEditClicked = {
                                        keyboardManager?.hide()
                                        openEditNoteEditor(selection.noteId)
                                    },
                                    onDeleteConfirmed = {
                                        val noteId = selection.noteId
                                        val title = detailViewModel.noteInfoState.title
                                        if (detailViewModel.noteInfoState.isPrivate && isBiometricEffective) {
                                            viewModel.updatePendingAuthAction(PendingAuthAction.DeleteNote(noteId))
                                            bioAuthManager.showBiometricPrompt(
                                                title = context.getString(R.string.biometric_auth_title),
                                                desc = context.getString(R.string.biometric_prompt_delete_note, title)
                                            )
                                        } else {
                                            viewModel.deleteNoteInfoById(noteId)
                                            detailViewModel.clearLoadedNote()
                                        }
                                    },
                                    onCopyText = ::copyToClipboard
                                )
                            }
                        }
                    }
                }
            )
        }
        composable<MainBottomNavigationItem.Converter> {
            val keyboardManager = LocalSoftwareKeyboardController.current

            ConverterScreen(
                modifier = screenModifier,
                adaptiveConfig = adaptiveConfig,
                algorithmName = viewModel.state.settingInfo.displayAlgorithmName,
                inputText = viewModel.inputState,
                onInputChange = {
                    viewModel.updateInput(it)
                },
                resultText = viewModel.resultState,
                onAlgorithmChipClicked = onOpenSettings,
                onConvertClicked = { input ->
                    keyboardManager?.hide()
                    viewModel.convertInput(input)
                },
                onDuplicateClicked = {
                    keyboardManager?.hide()
                    copyToClipboard(viewModel.resultState)
                },
                onSaveClicked = { data ->
                    keyboardManager?.hide()
                    openCreateNoteEditor(
                        input = data.inputMessage,
                        output = data.outputMessage
                    )
                },
                onClearClicked = {
                    viewModel.clear()
                }
            )
        }
        composable<MainBottomNavigationItem.Setting> {
            SettingScreen(
                modifier = Modifier.fillMaxSize(),
                horizontalPadding = adaptiveConfig.horizontalPadding,
                hashTypeList = viewModel.getHashTypeList(),
                settingInfo = viewModel.state.settingInfo,
                onAlgorithmSelected = ::handleAlgorithmSelected,
                onToggleBiometric = ::handleToggleBiometric,
                onBackClicked = {
                    navHostController.popBackStack()
                }
            )
        }
        composable<MainBottomNavigationItem.Editor> {
            NoteEditorScreen(
                modifier = Modifier.fillMaxSize(),
                horizontalPadding = adaptiveConfig.horizontalPadding,
                isEditMode = editorViewModel.isEditMode,
                isSaving = editorViewModel.isSaving,
                noteInfo = editorViewModel.viewState.noteInfo,
                isBiometricEnabled = viewModel.state.isBiometricEffective,
                onTableChanged = { updated ->
                    editorViewModel.updateNoteInfo(
                        title = updated.title,
                        note = updated.note,
                        isPrivate = updated.isPrivate
                    )
                },
                onBiometricDisabledClicked = {
                    onShowSnackbar(context.getString(R.string.biometric_editor_disabled_toast))
                },
                onSaveClicked = {
                    editorViewModel.saveNoteInfo()
                },
                onCancelClicked = ::closeEditorContainer,
                onCopyContent = ::copyToClipboard
            )
        }
    }
}
