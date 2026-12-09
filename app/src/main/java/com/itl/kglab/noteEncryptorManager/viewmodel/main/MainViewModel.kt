package com.itl.kglab.noteEncryptorManager.viewmodel.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itl.kglab.noteEncryptorManager.repository.MainRepositoryInterface
import com.itl.kglab.noteEncryptorManager.tools.HashTools
import com.itl.kglab.noteEncryptorManager.tools.SettingInfo
import com.itl.kglab.noteEncryptorManager.ui.data.PendingAuthAction
import com.itl.kglab.noteEncryptorManager.ui.screen.main.data.SettingScreenInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: MainRepositoryInterface
) : ViewModel() {

    private var hashTools: HashTools = HashTools(SettingInfo())

    var state by mutableStateOf(ScreenState())
        private set

    var inputState by mutableStateOf("")
        private set

    var resultState by mutableStateOf("")
        private set

    var pendingAuthAction by mutableStateOf<PendingAuthAction?>(null)
        private set

    var detailSelection by mutableStateOf<DetailSelectionState>(DetailSelectionState.Idle)
        private set

    init {
        getSettingInfo()
        getNoteInfoList()
    }

    fun updateInput(input: String) {
        inputState = input
    }

    fun convertInput(input: String) {
        resultState = hashTools.hashMessage(input)
    }

    fun clear() {
        inputState = ""
        resultState = ""
    }

    fun updatePendingAuthAction(action: PendingAuthAction?) {
        pendingAuthAction = action
    }

    fun clearPendingAuthAction() {
        pendingAuthAction = null
    }

    fun selectNote(info: NoteInfoListInfoData): DetailSelectionState {
        val next = DetailSelectionState.selectNote(
            noteId = info.id,
            title = info.title,
            isPrivate = info.isPrivate,
            isBiometricEffective = state.isBiometricEffective
        )
        detailSelection = next
        return next
    }

    fun unlockSelectedNote(noteId: Long) {
        val isPrivate = findNoteSummary(noteId)?.isPrivate ?: true
        detailSelection = DetailSelectionState.unlock(
            noteId = noteId,
            isPrivate = isPrivate
        )
    }

    /**
     * 若目前選取之筆記為受保護的密語筆記，將其切換回鎖定狀態並回傳 true。
     */
    fun relockSelectedNoteIfPrivate(): Boolean {
        val previous = detailSelection
        val next = DetailSelectionState.relockIfPrivate(
            current = previous,
            isBiometricEffective = state.isBiometricEffective,
            titleLookup = { id -> findNoteSummary(id)?.title.orEmpty() }
        )
        detailSelection = next
        return previous !is DetailSelectionState.Locked && next is DetailSelectionState.Locked
    }

    fun clearSelectedNote() {
        detailSelection = DetailSelectionState.Idle
    }

    fun syncSelectionWithBiometricState(): DetailSelectionState {
        val next = DetailSelectionState.syncWithBiometricEffective(
            current = detailSelection,
            isBiometricEffective = state.isBiometricEffective,
            titleLookup = { id -> findNoteSummary(id)?.title.orEmpty() }
        )
        detailSelection = next
        return next
    }

    fun findNoteSummary(noteId: Long): NoteInfoListInfoData? {
        return state.noteInfoList.firstOrNull { it.id == noteId }
    }

    fun updateSystemBiometricReady(isReady: Boolean) {
        if (state.isSystemBiometricReady != isReady) {
            state = state.copy(isSystemBiometricReady = isReady)
        }
    }

    fun disableBiometricBecauseSystemRemoved() {
        clearPendingAuthAction()
        val currentSetting = state.settingInfo
        val updatedSetting = currentSetting.copy(
            isBiometricEnabled = false,
            info = currentSetting.info.copy(isBiometricEnabled = false)
        )
        state = state.copy(
            settingInfo = updatedSetting,
            isSystemBiometricReady = false
        )
        viewModelScope.launch {
            repository.setSettingInfo(updatedSetting.info)
        }
    }

    fun checkPrivateNoteCount(onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.getPrivateNoteCount()
            onResult(count)
        }
    }

    fun getHashTypeList(): List<String> {
        return HashTools.getHashTypeList().map { it.algorithmName }
    }

    private fun getSettingInfo() {
        viewModelScope.launch {
            val info = repository.getSettingInfo().first()

            val screenInfo = SettingScreenInfo(
                algorithmIndex = getAlgorithmListIndexByName(info.algorithmName),
                isBiometricEnabled = info.isBiometricEnabled,
                info = info,
            )
            state = state.copy(
                settingInfo = screenInfo,
                isSettingLoaded = true
            )

            hashTools = HashTools(state.settingInfo.info)
        }
    }

    private fun getAlgorithmListIndexByName(algorithmName: String): Int {
        val index = getHashTypeList().indexOf(algorithmName)
        return if (index == -1) 0 else index
    }

    fun updateAlgorithm(algorithmName: String) {
        val currentSetting = state.settingInfo
        if (currentSetting.displayAlgorithmName == algorithmName && currentSetting.info.algorithmName.isNotBlank()) {
            return
        }
        val updatedInfo = currentSetting.info.copy(algorithmName = algorithmName)
        val updatedScreenInfo = currentSetting.copy(
            algorithmIndex = getAlgorithmListIndexByName(algorithmName),
            info = updatedInfo
        )
        state = state.copy(settingInfo = updatedScreenInfo)
        hashTools = HashTools(updatedInfo)
        viewModelScope.launch {
            repository.setSettingInfo(updatedInfo)
        }
    }

    fun saveSettingInfo(screenInfo: SettingScreenInfo) {
        viewModelScope.launch {
            repository.setSettingInfo(screenInfo.info)
            getSettingInfo()
        }
    }

    fun getNoteInfoList() {
        viewModelScope.launch {
            val list = repository.getNoteList()
            state = state.copy(
                noteInfoList = list.map { source ->
                    NoteInfoListInfoData(
                        id = source.id,
                        title = source.title,
                        note = source.note,
                        time = source.timeDesc,
                        isPrivate = source.isPrivate
                    )
                }
            )
        }
    }

    fun deleteNoteInfoById(id: Long) {
        detailSelection = DetailSelectionState.onNoteDeleted(detailSelection, id)
        viewModelScope.launch {
            repository.deleteNoteById(id)
            getNoteInfoList()
        }
    }
}
