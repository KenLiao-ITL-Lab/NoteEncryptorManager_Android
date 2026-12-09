package com.itl.kglab.noteEncryptorManager.viewmodel.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itl.kglab.noteEncryptorManager.data.db.NoteInfoColumn
import com.itl.kglab.noteEncryptorManager.data.db.updateInfo.NoteInfoUpdate
import com.itl.kglab.noteEncryptorManager.repository.MainRepositoryInterface
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class EditorSaveResult(
    val wasCreate: Boolean,
    val noteId: Long
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: MainRepositoryInterface
) : ViewModel() {

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.TAIWAN)

    var viewState = EditorViewState()
        private set

    var isEditorOpen by mutableStateOf(false)
        private set

    var isEditMode by mutableStateOf(false)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var isAppBiometricEnabled by mutableStateOf(false)
        private set

    private val saveCompletedChannel = Channel<EditorSaveResult>(Channel.BUFFERED)
    val saveCompleted = saveCompletedChannel.receiveAsFlow()

    init {
        refreshBiometricSetting()
    }

    fun refreshBiometricSetting() {
        viewModelScope.launch {
            isAppBiometricEnabled = repository.getSettingInfo().first().isBiometricEnabled
        }
    }

    /**
     * 從轉換器「另存為筆記」開啟新增表單，自動帶入原文與混淆雜湊結果。
     */
    fun openForCreate(
        input: String,
        output: String
    ) {
        refreshBiometricSetting()
        isEditMode = false
        isEditorOpen = true
        viewState.setNewInfo(
            input = input,
            output = output
        )
    }

    /**
     * 從清單選單或詳細頁開啟既有的筆記進行編輯。
     */
    fun openForEdit(id: Long) {
        refreshBiometricSetting()
        isEditMode = true
        isEditorOpen = true
        viewState.initNoteInfo(EditorNoteInfoData(id = id))
        findNoteInfo(id)
    }

    /**
     * 關閉表單並清空記憶體中的明文與密文暫存。
     */
    fun closeEditor() {
        isEditorOpen = false
        isEditMode = false
        viewState.initNoteInfo(EditorNoteInfoData())
    }

    fun updateNoteInfo(
        title: String,
        note: String,
        isPrivate: Boolean
    ) {
        viewState.updateNoteInfo(
            title = title,
            note = note,
            isPrivate = isPrivate
        )
    }

    fun findNoteInfo(id: Long) {
        viewModelScope.launch {
            val info = repository.getNoteInfoById(id)
            viewState.initNoteInfo(
                EditorNoteInfoData(
                    id = info.id,
                    title = info.title,
                    time = info.timeDesc,
                    note = info.note,
                    input = info.inputText,
                    output = info.outputText,
                    isPrivate = info.isPrivate
                )
            )
        }
    }

    fun saveNoteInfo() {
        if (isSaving) return
        val info = viewState.noteInfo
        val isCreate = info.id == 0L

        viewModelScope.launch {
            isSaving = true
            try {
                if (isCreate) {
                    repository.createNoteInfo(
                        NoteInfoColumn(
                            id = 0,
                            title = info.title,
                            note = info.note,
                            timeDesc = dateFormatter.format(Date()),
                            isPrivate = info.isPrivate,
                            inputText = info.input,
                            outputText = info.output
                        )
                    )
                } else {
                    repository.updateNoteInfo(
                        NoteInfoUpdate(
                            id = info.id,
                            title = info.title,
                            timeDesc = info.time,
                            note = info.note,
                            isPrivate = info.isPrivate
                        )
                    )
                }
                closeEditor()
                saveCompletedChannel.trySend(
                    EditorSaveResult(
                        wasCreate = isCreate,
                        noteId = info.id
                    )
                )
            } finally {
                isSaving = false
            }
        }
    }
}
