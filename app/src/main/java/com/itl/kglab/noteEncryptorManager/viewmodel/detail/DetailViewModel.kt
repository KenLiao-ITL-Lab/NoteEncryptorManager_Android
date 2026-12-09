package com.itl.kglab.noteEncryptorManager.viewmodel.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itl.kglab.noteEncryptorManager.data.db.NoteInfoColumn
import com.itl.kglab.noteEncryptorManager.data.db.updateInfo.InfoSettingUpdate
import com.itl.kglab.noteEncryptorManager.repository.MainRepositoryInterface
import com.itl.kglab.noteEncryptorManager.tools.HashAlgorithmType
import com.itl.kglab.noteEncryptorManager.tools.HashTools
import com.itl.kglab.noteEncryptorManager.tools.SettingInputRegex
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: MainRepositoryInterface,
) : ViewModel() {

    private var loadedNoteId: Long? = null

    var noteInfoState by mutableStateOf(NoteInfoTableData())
        private set

    var settingState by mutableStateOf(SampleSettingData())
        private set

    // UI State
    var uiState by mutableStateOf(DetailScreenUiState())
        private set

    var isAppBiometricEnabled by mutableStateOf(false)
        private set

    var currentAlgorithmName by mutableStateOf(HashAlgorithmType.Sha256.algorithmName)
        private set

    init {
        refreshBiometricSetting()
    }

    fun refreshBiometricSetting() {
        viewModelScope.launch {
            val info = repository.getSettingInfo().first()
            isAppBiometricEnabled = info.isBiometricEnabled
            currentAlgorithmName = info.algorithmName.ifBlank {
                HashAlgorithmType.Sha256.algorithmName
            }
        }
    }

    fun setInput(input: String) {
        settingState = settingState.copy(
            input = input
        )
    }

    fun setSampleIndex(indexString: String) {
        settingState = settingState.copy(
            sampleIndex = indexString
        )
    }

    fun setSampleSize(sizeString: String) {
        settingState = settingState.copy(
            sampleSize = sizeString
        )
    }

    fun loadNoteInfoIfNeeded(id: Long) {
        if (loadedNoteId == id) return
        loadedNoteId = id
        getNoteInfoById(id)
    }

    fun loadNoteForce(id: Long) {
        loadedNoteId = id
        refreshBiometricSetting()
        getNoteInfoById(id)
    }

    /**
     * 立即清空記憶體中已解密的筆記與取樣資料，供密語筆記鎖定、進入背景或刪除時呼叫。
     */
    fun clearLoadedNote() {
        loadedNoteId = null
        noteInfoState = NoteInfoTableData()
        settingState = SampleSettingData()
    }

    fun getNoteInfoById(id: Long) {
        viewModelScope.launch {
            val info = repository.getNoteInfoById(id)
            noteInfoState = convertNoteInfoTable(info)
            settingState = convertSampleSetting(info)
        }
    }

    fun refreshNoteInfo(id: Long) {
        viewModelScope.launch {
            val info = repository.getNoteInfoById(id)
            noteInfoState = convertNoteInfoTable(info)
        }
    }

    fun convertMessage() {
        viewModelScope.launch {
            showLoading(true)
            try {
                val tool = getHashTool()
                val hashMessage = tool.hashMessage(settingState.input)
                settingState = settingState.copy(
                    output = hashMessage
                )
                updateSampleSetting()
            } finally {
                showLoading(false)
            }
        }
    }

    fun sampleMessage() {
        if (settingState.output.isEmpty()) return
        viewModelScope.launch {
            showLoading(true)
            try {
                val tool = getHashTool()
                val index = checkIndexString(settingState.sampleIndex)
                val size = checkSizeString(settingState.sampleSize)
                val sampledMessage = tool.sampleMessage(
                    message = settingState.output,
                    index = index,
                    size = size
                )
                settingState = settingState.copy(
                    sampleIndex = index.toString(),
                    sampleSize = size.toString(),
                    sampledMessage = sampledMessage
                )
                updateSampleSetting()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun checkIndexString(indexString: String): Int {
        return if (indexString.matches(SettingInputRegex.sampleIndexCheckRegex)) {
            indexString.toInt()
        } else {
            SettingInputRegex.DEFAULT_INDEX
        }
    }

    private fun checkSizeString(sizeString: String): Int {
        return if (sizeString.matches(SettingInputRegex.sampleSizeCheckRegex)) {
            sizeString.toInt()
        } else {
            SettingInputRegex.DEFAULT_SIZE
        }
    }

    private suspend fun getHashTool(): HashTools {
        val info = repository.getSettingInfo().first()
        return HashTools(info)
    }

    private fun convertNoteInfoTable(
        column: NoteInfoColumn
    ): NoteInfoTableData {
        return NoteInfoTableData(
            id = column.id,
            title = column.title,
            note = column.note,
            time = column.timeDesc,
            isPrivate = column.isPrivate
        )
    }

    private fun convertSampleSetting(
        column: NoteInfoColumn
    ): SampleSettingData {
        return SampleSettingData(
            id = column.id,
            input = column.inputText,
            output = column.outputText,
            sampledMessage = column.sampledMessage,
            sampleIndex = column.sampleIndex.toString(),
            sampleSize = column.sampleSize.toString()
        )
    }

    private suspend fun updateSampleSetting() {
        val id = noteInfoState.id
        if (id <= 0L) return
        val safeIndex = settingState.sampleIndex.toIntOrNull() ?: SettingInputRegex.DEFAULT_INDEX
        val safeSize = settingState.sampleSize.toIntOrNull() ?: SettingInputRegex.DEFAULT_SIZE
        val sampleSetting = InfoSettingUpdate(
            id = id,
            inputText = settingState.input,
            outputText = settingState.output,
            sampledMessage = settingState.sampledMessage,
            sampleIndex = safeIndex,
            sampleSize = safeSize
        )
        repository.updateNoteSampleSetting(sampleSetting)
    }

    private fun showLoading(visible: Boolean) {
        uiState = uiState.copy(isLoading = visible)
    }
}
