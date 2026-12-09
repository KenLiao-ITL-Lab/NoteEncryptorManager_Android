package com.itl.kglab.noteEncryptorManager

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itl.kglab.noteEncryptorManager.ui.screen.main.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppUiFlowInstrumentedTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun mainNavigation_converterAndSettingsFlows_workCorrectly() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // 1. 預設首頁為「轉換」，主導覽僅包含「轉換」與「筆記」兩大分頁
            val navConverter = composeRule.onNode(isSelectable() and hasText("轉換"))
            val navList = composeRule.onNode(isSelectable() and hasText("筆記"))
            navConverter.assertIsDisplayed().assertIsSelected()
            navList.assertIsDisplayed().assertIsNotSelected()

            // 2. 立即轉換不應發生 lateinit 閃退，且演算法徽章與複製／清除正常運作
            composeRule.onNodeWithText("演算法：SHA-256").assertIsDisplayed()
            composeRule.onNode(hasSetTextAction() and hasText("輸入")).performTextInput("TestPlaintext123")
            composeRule.onNode(!isSelectable() and hasText("轉換")).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("複製").performScrollTo().performClick()
            composeRule.onNodeWithText("清除").performScrollTo().performClick()
            composeRule.waitForIdle()

            // 3. 切換至「筆記」分頁，點擊頂部未開啟身份辨識 Banner 直接開啟設定
            navList.performClick()
            composeRule.waitForIdle()
            navList.assertIsSelected()
            navConverter.assertIsNotSelected()

            composeRule.onNodeWithText("尚未設定或開啟身份辨識，點擊前往設定")
                .assertIsDisplayed()
                .performClick()
            composeRule.waitForIdle()

            // 4. 設定畫面顯示即時演算法選項與生物辨識開關
            composeRule.onNodeWithText("雜湊演算法").assertIsDisplayed()
            composeRule.onNodeWithText("啟用生物辨識驗證").assertIsDisplayed()
        }
    }

    @Test
    fun convertSaveToNote_openDetail_sampleAndEditPreservesTime() {
        val uniqueTitle = "自動化測試筆記_${System.currentTimeMillis()}"
        val updatedTitle = "${uniqueTitle}_已編輯"

        ActivityScenario.launch(MainActivity::class.java).use {
            // 1. 從「轉換」首頁輸入原文、計算混淆亂碼並點擊「另存為筆記」
            composeRule.onNode(hasSetTextAction() and hasText("輸入")).performTextInput("SampleSecretInput")
            composeRule.onNode(!isSelectable() and hasText("轉換")).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("另存為筆記").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("是否啟用生物驗證").fetchSemanticsNodes().isNotEmpty()
            }

            // 未開啟 App 身份辨識時，點擊 Switch 列不得閃退或意外啟用
            composeRule.onNodeWithText("是否啟用生物驗證").performScrollTo().assertIsDisplayed().performClick()
            composeRule.waitForIdle()

            composeRule.onNode(hasSetTextAction() and hasText("標題")).performScrollTo().performTextInput(uniqueTitle)
            composeRule.onNode(hasSetTextAction() and hasText("備註")).performScrollTo().performTextInput("初始備註內容")
            composeRule.onNodeWithText("儲存").performClick()

            // 儲存後自動關閉表單並返回轉換頁
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("新增密語筆記").fetchSemanticsNodes().isEmpty()
            }

            // 2. 切換至「筆記」分頁，開啟剛建立的筆記詳細頁
            composeRule.onNode(isSelectable() and hasText("筆記")).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText(uniqueTitle).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(uniqueTitle).performClick()

            // 3. 驗證三段式詳細頁顯示（取樣結果與設定優先顯示）
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("取樣結果與設定").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("初始備註內容").performScrollTo().assertIsDisplayed()

            // 4. 取樣運算
            composeRule.onNode(hasSetTextAction() and hasText("取樣起始"))
                .performScrollTo()
                .performTextClearance()
            composeRule.onNode(hasSetTextAction() and hasText("取樣起始"))
                .performTextInput("2")
            composeRule.onNode(hasSetTextAction() and hasText("取樣長度"))
                .performScrollTo()
                .performTextClearance()
            composeRule.onNode(hasSetTextAction() and hasText("取樣長度"))
                .performTextInput("6")
            composeRule.onNodeWithText("取樣").performScrollTo().performClick()
            composeRule.waitForIdle()

            // 5. 從詳細頁點擊編輯，確認原始時間保留且更新標題成功
            composeRule.onNode(hasContentDescription("編輯")).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("編輯筆記").fetchSemanticsNodes().isNotEmpty()
            }
            val timeNodes = composeRule.onAllNodes(hasText("20", substring = true)).fetchSemanticsNodes()
            assertTrue("Expected original timestamp to be shown in editor", timeNodes.isNotEmpty())

            composeRule.onNode(hasSetTextAction() and hasText("標題")).performTextClearance()
            composeRule.onNode(hasSetTextAction() and hasText("標題")).performTextInput(updatedTitle)
            composeRule.onNodeWithText("儲存").performClick()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText(updatedTitle).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(updatedTitle).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("編輯").assertIsDisplayed()
        }
    }
}
