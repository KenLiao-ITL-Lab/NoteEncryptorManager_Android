package com.itl.kglab.noteEncryptorManager.ui.adaptive

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowWidthSizeClass

/**
 * 依據視窗寬度級距（WindowWidthSizeClass）切分的版面模式。
 */
enum class AdaptiveLayoutMode {
    Compact,
    Medium,
    Expanded
}

/**
 * 全應用程式共用的自適應版面組態，對齊 07_tablet-adaptive-ui-spec.md v2.0 斷點與容器策略。
 */
@Immutable
data class AdaptiveLayoutConfig(
    val mode: AdaptiveLayoutMode,
    val horizontalPadding: Dp,
    val sectionSpacing: Dp,
    val useListDetailTwoPane: Boolean,
    val useModalDialogForSecondaryScreens: Boolean,
    val useTwoPaneConverter: Boolean,
    val dialogMaxWidth: Dp,
    val settingDialogMaxWidth: Dp,
    val listCardMinWidth: Dp
) {
    companion object {
        fun fromWidthSizeClass(widthSizeClass: WindowWidthSizeClass): AdaptiveLayoutConfig {
            val mode = when (widthSizeClass) {
                WindowWidthSizeClass.EXPANDED -> AdaptiveLayoutMode.Expanded
                WindowWidthSizeClass.MEDIUM -> AdaptiveLayoutMode.Medium
                else -> AdaptiveLayoutMode.Compact
            }
            return fromMode(mode)
        }

        fun fromMode(mode: AdaptiveLayoutMode): AdaptiveLayoutConfig {
            return when (mode) {
                AdaptiveLayoutMode.Compact -> AdaptiveLayoutConfig(
                    mode = AdaptiveLayoutMode.Compact,
                    horizontalPadding = 16.dp,
                    sectionSpacing = 16.dp,
                    useListDetailTwoPane = false,
                    useModalDialogForSecondaryScreens = false,
                    useTwoPaneConverter = false,
                    dialogMaxWidth = Dp.Unspecified,
                    settingDialogMaxWidth = Dp.Unspecified,
                    listCardMinWidth = 320.dp
                )
                AdaptiveLayoutMode.Medium -> AdaptiveLayoutConfig(
                    mode = AdaptiveLayoutMode.Medium,
                    horizontalPadding = 24.dp,
                    sectionSpacing = 20.dp,
                    useListDetailTwoPane = false,
                    useModalDialogForSecondaryScreens = true,
                    useTwoPaneConverter = true,
                    dialogMaxWidth = 560.dp,
                    settingDialogMaxWidth = 560.dp,
                    listCardMinWidth = 320.dp
                )
                AdaptiveLayoutMode.Expanded -> AdaptiveLayoutConfig(
                    mode = AdaptiveLayoutMode.Expanded,
                    horizontalPadding = 32.dp,
                    sectionSpacing = 24.dp,
                    useListDetailTwoPane = true,
                    useModalDialogForSecondaryScreens = true,
                    useTwoPaneConverter = true,
                    dialogMaxWidth = 600.dp,
                    settingDialogMaxWidth = 560.dp,
                    listCardMinWidth = 320.dp
                )
            }
        }
    }
}

/**
 * 讀取目前視窗之 WindowWidthSizeClass 並回傳對應的自適應版面組態。
 */
@Composable
fun rememberAdaptiveLayoutConfig(): AdaptiveLayoutConfig {
    val adaptiveInfo = currentWindowAdaptiveInfo()
    return AdaptiveLayoutConfig.fromWidthSizeClass(
        adaptiveInfo.windowSizeClass.windowWidthSizeClass
    )
}
