package com.itl.kglab.noteEncryptorManager

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowWidthSizeClass
import com.itl.kglab.noteEncryptorManager.tools.SettingInfo
import com.itl.kglab.noteEncryptorManager.tools.SettingInputRegex
import com.itl.kglab.noteEncryptorManager.ui.adaptive.AdaptiveLayoutConfig
import com.itl.kglab.noteEncryptorManager.ui.adaptive.AdaptiveLayoutMode
import com.itl.kglab.noteEncryptorManager.ui.screen.main.data.SettingScreenInfo
import com.itl.kglab.noteEncryptorManager.ui.screen.main.route.MainBottomNavigationItem
import com.itl.kglab.noteEncryptorManager.viewmodel.detail.DetailScreenUiState
import com.itl.kglab.noteEncryptorManager.viewmodel.editor.EditorNoteInfoData
import com.itl.kglab.noteEncryptorManager.viewmodel.editor.EditorViewState
import com.itl.kglab.noteEncryptorManager.viewmodel.main.DetailSelectionState
import com.itl.kglab.noteEncryptorManager.viewmodel.main.ScreenState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStateAndRegexUnitTest {

    @Test
    fun editorViewState_initAndUpdate_preservesOriginalTimeAndCipherFields() {
        val state = EditorViewState()
        state.initNoteInfo(
            EditorNoteInfoData(
                id = 42L,
                title = "舊標題",
                time = "2026-11-22 09:00",
                note = "舊備註",
                input = "plaintext",
                output = "hashed",
                isPrivate = false
            )
        )

        state.updateNoteInfo(
            title = "新標題",
            note = "新備註",
            isPrivate = true
        )

        assertEquals(42L, state.noteInfo.id)
        assertEquals("新標題", state.noteInfo.title)
        assertEquals("2026-11-22 09:00", state.noteInfo.time)
        assertEquals("新備註", state.noteInfo.note)
        assertEquals("plaintext", state.noteInfo.input)
        assertEquals("hashed", state.noteInfo.output)
        assertTrue(state.noteInfo.isPrivate)
    }

    @Test
    fun editorViewState_setNewInfo_setsIdZeroAndCipherFields() {
        val state = EditorViewState()
        state.setNewInfo(input = "hello", output = "hash_value")

        assertEquals(0L, state.noteInfo.id)
        assertEquals("hello", state.noteInfo.input)
        assertEquals("hash_value", state.noteInfo.output)
    }

    @Test
    fun settingInputRegex_acceptsEmptyAndTwoDigitNumericInput() {
        assertTrue("".matches(SettingInputRegex.sampleIndexInputRegex))
        assertTrue("0".matches(SettingInputRegex.sampleIndexInputRegex))
        assertTrue("99".matches(SettingInputRegex.sampleIndexInputRegex))
        assertFalse("100".matches(SettingInputRegex.sampleIndexInputRegex))
        assertFalse("ab".matches(SettingInputRegex.sampleIndexInputRegex))

        assertTrue("".matches(SettingInputRegex.sampleSizeInputRegex))
        assertTrue("12".matches(SettingInputRegex.sampleSizeInputRegex))
        assertFalse("123".matches(SettingInputRegex.sampleSizeInputRegex))
    }

    @Test
    fun detailScreenUiState_defaultsToNotLoading() {
        val state = DetailScreenUiState()
        assertFalse(state.isLoading)
        assertTrue(state.copy(isLoading = true).isLoading)
    }

    @Test
    fun screenState_isBiometricEffective_requiresBothAppAndSystemReady() {
        assertFalse(
            ScreenState(
                settingInfo = SettingScreenInfo(isBiometricEnabled = false),
                isSystemBiometricReady = false
            ).isBiometricEffective
        )
        assertFalse(
            ScreenState(
                settingInfo = SettingScreenInfo(isBiometricEnabled = false),
                isSystemBiometricReady = true
            ).isBiometricEffective
        )
        assertFalse(
            ScreenState(
                settingInfo = SettingScreenInfo(isBiometricEnabled = true),
                isSystemBiometricReady = false
            ).isBiometricEffective
        )
        assertTrue(
            ScreenState(
                settingInfo = SettingScreenInfo(isBiometricEnabled = true),
                isSystemBiometricReady = true
            ).isBiometricEffective
        )
    }

    @Test
    fun adaptiveLayoutConfig_mapsWindowWidthSizeClassesToV2Spec() {
        val compact = AdaptiveLayoutConfig.fromWidthSizeClass(WindowWidthSizeClass.COMPACT)
        assertEquals(AdaptiveLayoutMode.Compact, compact.mode)
        assertEquals(16.dp, compact.horizontalPadding)
        assertFalse(compact.useListDetailTwoPane)
        assertFalse(compact.useModalDialogForSecondaryScreens)
        assertFalse(compact.useTwoPaneConverter)
        assertEquals(Dp.Unspecified, compact.dialogMaxWidth)

        val medium = AdaptiveLayoutConfig.fromWidthSizeClass(WindowWidthSizeClass.MEDIUM)
        assertEquals(AdaptiveLayoutMode.Medium, medium.mode)
        assertEquals(24.dp, medium.horizontalPadding)
        assertFalse(medium.useListDetailTwoPane)
        assertTrue(medium.useModalDialogForSecondaryScreens)
        assertTrue(medium.useTwoPaneConverter)
        assertEquals(560.dp, medium.dialogMaxWidth)
        assertEquals(560.dp, medium.settingDialogMaxWidth)

        val expanded = AdaptiveLayoutConfig.fromWidthSizeClass(WindowWidthSizeClass.EXPANDED)
        assertEquals(AdaptiveLayoutMode.Expanded, expanded.mode)
        assertEquals(32.dp, expanded.horizontalPadding)
        assertTrue(expanded.useListDetailTwoPane)
        assertTrue(expanded.useModalDialogForSecondaryScreens)
        assertTrue(expanded.useTwoPaneConverter)
        assertEquals(600.dp, expanded.dialogMaxWidth)
        assertEquals(560.dp, expanded.settingDialogMaxWidth)
    }

    @Test
    fun mainNavigationItems_containsConverterFirstAndNoteListSecond() {
        val items = MainBottomNavigationItem.getItemList()
        assertEquals(
            listOf(MainBottomNavigationItem.Converter, MainBottomNavigationItem.NoteList),
            items
        )
    }

    @Test
    fun settingScreenInfo_displayAlgorithmName_fallsBackToSha256WhenBlank() {
        assertEquals("SHA-256", SettingScreenInfo().displayAlgorithmName)
        assertEquals(
            "SHA-512",
            SettingScreenInfo(info = SettingInfo(algorithmName = "SHA-512")).displayAlgorithmName
        )
    }

    @Test
    fun detailSelectionState_enforcesBiometricLockAndRelockRules() {
        // 1. 密語筆記 + 身份辨識生效 → 立即進入 Locked
        val locked = DetailSelectionState.selectNote(
            noteId = 10L,
            title = "密語筆記",
            isPrivate = true,
            isBiometricEffective = true
        )
        assertEquals(DetailSelectionState.Locked(10L, "密語筆記"), locked)
        assertEquals(10L, locked.selectedNoteId)

        // 2. 驗證通過 → 轉為 Unlocked
        val unlocked = DetailSelectionState.unlock(noteId = 10L, isPrivate = true)
        assertEquals(DetailSelectionState.Unlocked(10L, isPrivate = true), unlocked)

        // 3. 切離分頁或 ON_STOP → 自動重新上鎖
        val relocked = DetailSelectionState.relockIfPrivate(
            current = unlocked,
            isBiometricEffective = true,
            titleLookup = { "密語筆記" }
        )
        assertEquals(DetailSelectionState.Locked(10L, "密語筆記"), relocked)

        // 4. 一般筆記不觸發上鎖與重鎖
        val publicNote = DetailSelectionState.selectNote(
            noteId = 20L,
            title = "一般筆記",
            isPrivate = false,
            isBiometricEffective = true
        )
        assertEquals(DetailSelectionState.Unlocked(20L, isPrivate = false), publicNote)
        assertEquals(
            publicNote,
            DetailSelectionState.relockIfPrivate(publicNote, true) { "一般筆記" }
        )

        // 5. 系統關閉身份辨識 → 原 Locked 自動轉為 Unlocked；重新開啟時原 Unlocked 密語自動轉為 Locked
        val unlockedAfterDisabled = DetailSelectionState.syncWithBiometricEffective(
            current = locked,
            isBiometricEffective = false,
            titleLookup = { "密語筆記" }
        )
        assertEquals(DetailSelectionState.Unlocked(10L, isPrivate = true), unlockedAfterDisabled)
        val lockedAfterReenabled = DetailSelectionState.syncWithBiometricEffective(
            current = unlockedAfterDisabled,
            isBiometricEffective = true,
            titleLookup = { "密語筆記" }
        )
        assertEquals(DetailSelectionState.Locked(10L, "密語筆記"), lockedAfterReenabled)

        // 6. 刪除目前選取筆記 → 回到 Idle；刪除其他筆記 → 不受影響
        assertEquals(DetailSelectionState.Idle, DetailSelectionState.onNoteDeleted(unlocked, 10L))
        assertEquals(unlocked, DetailSelectionState.onNoteDeleted(unlocked, 99L))
    }
}
