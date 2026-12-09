package com.itl.kglab.noteEncryptorManager.ui.screen.main.data

import com.itl.kglab.noteEncryptorManager.tools.HashAlgorithmType
import com.itl.kglab.noteEncryptorManager.tools.SettingInfo

data class SettingScreenInfo(
    val algorithmIndex: Int = 0,
    val isBiometricEnabled: Boolean = false,
    val info: SettingInfo = SettingInfo()
) {
    val displayAlgorithmName: String
        get() = info.algorithmName.ifBlank { HashAlgorithmType.Sha256.algorithmName }
}
