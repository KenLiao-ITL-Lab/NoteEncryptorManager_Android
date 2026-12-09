# 核心功能與畫面流程

本應用程式以「**輸入字串 → 演算法混淆產生密碼／密語 → 另存為筆記管理與取樣**」為核心產品主軸，採用單一 Activity（`MainActivity`，繼承 `FragmentActivity` 支援 `BiometricPrompt`）搭配 Type-safe Navigation Compose 與 Material 3 Adaptive 實現手機與平板一致的操作體驗。

---

## 1. 畫面導覽與容器總覽

```mermaid
flowchart LR
    subgraph Shell["MainActivity (NavigationSuiteScaffold + TopAppBar)"]
        Converter["ConverterScreen\n(預設首頁：快速轉換器)"]
        NoteList["NoteList + NoteDetailPane\n(手機切頁 / 平板 List-Detail 雙窗格)"]
        TopSetting["TopAppBar 右上設定入口"]
    end

    Editor["NoteEditorScreen / ModalDialog\n(新增密語筆記 / 編輯筆記)"]
    Setting["SettingScreen / ModalDialog\n(演算法即時儲存 / 生物辨識開關)"]
    Bio["BiometricPrompt\n(生物辨識驗證)"]

    Converter -- "產生非空亂碼 → 另存為筆記" --> Editor
    Converter -- "點擊演算法 Chip" --> Setting
    TopSetting --> Setting
    NoteList -- "空狀態按鈕引導" --> Converter
    NoteList -- "編輯一般筆記" --> Editor
    NoteList -- "密語筆記 + 身份辨識生效" --> Bio
    Bio -- "驗證通過" --> NoteList
    Bio -- "驗證通過（編輯）" --> Editor
```

### 自適應容器策略（[AdaptiveLayoutConfig.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/adaptive/AdaptiveLayoutConfig.kt)）
* **導覽列（`MainAdaptiveNavigationScaffold`）**：Compact（`< 600dp`）顯示底部 `NavigationBar`；Medium／Expanded（`≥ 600dp`）自動切換左側 `NavigationRail`；進入全螢幕子頁面（手機設定、手機編輯、手機單窗格詳細頁）時自動隱藏主導覽與主 `TopAppBar`。
* **次要表單（設定／新增與編輯筆記）**：手機以全螢幕子頁面呈現；平板（Medium / Expanded）以置中 **Modal Dialog**（限寬 `560dp ~ 600dp`）開啟，視窗縮放時無縫轉換容器。

---

## 2. 兩大主分頁與頂部設定入口

路由定義於 [MainBottomNavigationItem.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainBottomNavigationItem.kt)（主導覽僅包含 `Converter` 與 `NoteList`；`Setting` 與 `Editor` 作為手機全螢幕子頁路由）：

| 項目 | 路由名稱 | 畫面元件 | 說明 |
| :--- | :--- | :--- | :--- |
| `Converter`（預設首頁） | `"Converter"` | `ConverterScreen` | 輸入原文並透過指定演算法混淆為雜湊密語，支援複製或另存為筆記 |
| `NoteList`（第二主分頁） | `"List"` | `NavigableListDetailPaneScaffold`（`NoteListScreen` + `NoteDetailPane`） | 瀏覽、檢視、取樣、編輯與刪除已儲存之密語筆記 |
| `Setting`（頂部設定入口） | `"Setting"` | `SettingScreen` / `SettingModalDialog` | 即時切換雜湊演算法與管理生物辨識驗證開關 |
| `Editor`（編輯容器） | `"Editor"` | `NoteEditorScreen` / `NoteEditorModalDialog` | 從轉換頁另存新筆記，或編輯既有筆記標題、備註與密語保護 |

### 2.1 快速轉換器（[ConverterScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/ConverterScreen.kt)）
* **頂部演算法徽章**：顯示目前生效之演算法 `AssistChip`（如 `演算法：SHA-256`），點擊直接開啟設定。
* **版面**：Compact 採單欄垂直捲動；Medium／Expanded 採左右雙欄並排（皆含 `imePadding()`）。
* **操作與視覺階層**：
  * **轉換（Filled Button）**：收合鍵盤，呼叫 `MainViewModel.convertInput()` 計算雜湊並顯示於等寬高對比結果卡（`ContentTextCard`）。
  * **一鍵複製／長按複製**：結果卡右上角複製按鈕與下方「複製」按鈕皆寫入系統剪貼簿並以 `Snackbar` 提示。
  * **另存為筆記（FilledTonalButton）**：僅於雜湊結果非空白時啟用，將原文與雜湊帶入新增表單；儲存成功後自動呼叫 `MainViewModel.clear()` 清空欄位並以 `Snackbar` 提示。
  * **清除（OutlinedButton）**：清空輸入與轉換結果。

### 2.2 筆記清單與 List-Detail 雙窗格（[NoteListScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/NoteListScreen.kt)、[NoteDetailPane.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/detail/NoteDetailPane.kt)）
* **頂部未開啟身份辨識 Banner**：當 `isBiometricEffective == false` 時固定顯示於清單頂部，點擊直接開啟設定（手機進入設定子頁、平板開啟設定 Dialog）。
* **嚴守密語建立主軸（不提供空白純筆記）**：筆記分頁不放置 FAB，僅於清單空狀態時提供「前往轉換建立密語」按鈕引導回「轉換」首頁。
* **精簡列表卡片**：每筆清單卡片僅顯示鎖頭圖示（受保護時）、標題、操作選單（編輯／刪除）與建立時間，不於列表顯示備註預覽。
* **多尺寸顯示**：
  * **Compact**：單欄 `LazyColumn`，點擊卡片滑入詳細頁。
  * **Medium**：`LazyVerticalGrid(320dp)` 多欄卡片，點擊滑入詳細頁。
  * **Expanded（`≥ 840dp`）**：`NavigableListDetailPaneScaffold` 左右雙窗格（左側清單附選中高亮外框、右側即時呈現詳細與取樣畫面；未選取時顯示 `NoteDetailEmptyPane`）。
* **三段式詳細頁卡片（`NoteDetailContentPane`）**：
  * **操作列與頂部對齊**：手機單窗格顯示內層 `TopAppBar`（含返回、編輯與刪除，`windowInsets = 0`）；平板雙窗格不顯示重複內層 `TopAppBar`，改將編輯與刪除按鈕整合至基本資訊卡標題列右側，與左側清單頂部齊平。
  1. **筆記基本資訊卡**：標題、鎖頭圖示（僅 `isPrivate && isBiometricEffective`）、建立時間、備註（附一鍵複製＋長按複製），平板雙窗格於標題列右側提供編輯與刪除（經 `DeleteConfirmDialog` 確認）。
  2. **取樣結果與設定卡（優先顯示）**：等寬高對比 `sampledMessage`（附一鍵複製＋長按複製）、取樣起始（0～99）與取樣長度（1～99，空白或 0 預設 8）輸入框與 Filled「取樣」按鈕，取樣後自動加密回存。
  3. **原文與雜湊轉換卡（可摺疊）**：已有雜湊結果時預設摺疊；展開後顯示目前演算法、原文輸入框、`FilledTonalButton`「轉換」與等寬雜湊結果卡（附一鍵複製），轉換後自動加密回存。

### 2.3 設定畫面（[SettingScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/SettingScreen.kt)）
* **雜湊演算法（即時自動儲存）**：以 `SingleChoiceSegmentedButtonRow` 切換 `SHA-256` 與 `SHA-512`，點選即自動寫入 DataStore、重建 `HashTools` 並以 `Snackbar` 提示（不重算已儲存筆記既有密文）。
* **生物辨識驗證開關**：
  * 先呼叫 `bioAuthManager.checkBiometricSupport()` 檢查硬體與設定狀態：不支援顯示 `Snackbar`；嘗試啟用但未登錄跳系統設定引導對話框；**嘗試關閉（`targetState == false`）**先查 `countPrivateNotes()`，若 `> 0` 先跳確認對話框（保留資料庫既有 `is_private` 標記）再觸發驗證。

### 2.4 新增／編輯筆記表單（[NoteEditorScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/editor/NoteEditorScreen.kt)）
* **進入方式**：
  * **新增模式**：僅由轉換頁「另存為筆記」帶入原文與混淆雜湊進入（`id = 0L`，建立時寫入 `yyyy-MM-dd HH:mm` 時間）。
  * **編輯模式**：從清單選單或詳細頁進入，載入既有筆記並保留原始建立時間與密文／取樣設定（以 `NoteInfoUpdate` 局部更新）。
* **欄位與保護**：標題、身份辨識保護 `Switch`（`!isBiometricEffective` 時反灰禁用並以 `Snackbar` 提示至設定開啟，且不覆寫舊筆記原 `isPrivate`）、備註、等寬唯讀原文與雜湊卡（皆附一鍵複製）。儲存期間顯示 `LoadingDialog` 並防重入；關閉或儲存後自動清空記憶體中暫存明文。

---

## 3. 密語筆記鎖定狀態機與生物辨識保護

1. **待處理意圖（[PendingAuthAction.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/data/PendingAuthAction.kt)）**：涵蓋 `OpenDetail(id)`、`EditNote(id)`、`DeleteNote(id)`、`ToggleBiometric(targetState)`，保存於 `MainViewModel` 跨組態變更。
2. **雙窗格鎖定狀態機（[DetailSelectionState.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/viewmodel/main/DetailSelectionState.kt)）**：
   * 點選密語筆記（`isPrivate && isBiometricEffective`）瞬間轉為 `Locked`、**立刻呼叫 `DetailViewModel.clearLoadedNote()` 清空前一筆明文**，右側顯示 `NoteDetailLockedPane` 並同步觸發 `BiometricPrompt`；驗證通過才解密載入；取消或失敗則停留鎖定畫面並提供「重新驗證」按鈕。
   * **自動重新上鎖**：切換離開「筆記」分頁（如切回轉換頁）或 App 進入背景（`Lifecycle.Event.ON_STOP`）時，立即將已解鎖密語筆記重鎖並清空記憶體明文。
   * **系統一致性偵測（需求 5）**：於初次設定載入與每次 `ON_RESUME` 檢查 `BiometricPromptManager.isSystemBiometricReady(context)`，若系統取消身份辨識則自動關閉 App 設定、彈出提醒對話框並同步刷新左右窗格鎖頭與頂部提示 Banner。
