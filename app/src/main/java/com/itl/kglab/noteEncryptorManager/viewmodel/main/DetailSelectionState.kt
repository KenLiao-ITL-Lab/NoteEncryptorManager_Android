package com.itl.kglab.noteEncryptorManager.viewmodel.main

/**
 * 單一 Activity 與平板 List-Detail 雙窗格的筆記選取與密語解鎖狀態機。
 * 確保任何時候未通過驗證前絕不暴露密語筆記明文。
 */
sealed interface DetailSelectionState {
    /** 尚未選取任何筆記（平板右側顯示空狀態引導） */
    data object Idle : DetailSelectionState

    /** 已選取密語筆記但尚未通過身份驗證（或已自動重新上鎖） */
    data class Locked(
        val noteId: Long,
        val title: String
    ) : DetailSelectionState

    /** 已可安全檢視詳細內容（一般筆記、未開啟身份辨識或已通過驗證） */
    data class Unlocked(
        val noteId: Long,
        val isPrivate: Boolean
    ) : DetailSelectionState

    val selectedNoteId: Long?
        get() = when (this) {
            Idle -> null
            is Locked -> noteId
            is Unlocked -> noteId
        }

    companion object {
        fun selectNote(
            noteId: Long,
            title: String,
            isPrivate: Boolean,
            isBiometricEffective: Boolean
        ): DetailSelectionState {
            return if (isPrivate && isBiometricEffective) {
                Locked(noteId = noteId, title = title)
            } else {
                Unlocked(noteId = noteId, isPrivate = isPrivate)
            }
        }

        fun unlock(
            noteId: Long,
            isPrivate: Boolean
        ): DetailSelectionState {
            return Unlocked(noteId = noteId, isPrivate = isPrivate)
        }

        fun relockIfPrivate(
            current: DetailSelectionState,
            isBiometricEffective: Boolean,
            titleLookup: (Long) -> String
        ): DetailSelectionState {
            return if (current is Unlocked && current.isPrivate && isBiometricEffective) {
                Locked(
                    noteId = current.noteId,
                    title = titleLookup(current.noteId)
                )
            } else {
                current
            }
        }

        fun onNoteDeleted(
            current: DetailSelectionState,
            deletedId: Long
        ): DetailSelectionState {
            return if (current.selectedNoteId == deletedId) Idle else current
        }

        fun syncWithBiometricEffective(
            current: DetailSelectionState,
            isBiometricEffective: Boolean,
            titleLookup: (Long) -> String
        ): DetailSelectionState {
            return when {
                !isBiometricEffective && current is Locked -> {
                    Unlocked(noteId = current.noteId, isPrivate = true)
                }
                isBiometricEffective && current is Unlocked && current.isPrivate -> {
                    Locked(
                        noteId = current.noteId,
                        title = titleLookup(current.noteId)
                    )
                }
                else -> current
            }
        }
    }
}
