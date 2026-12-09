# 手機與平板 UI/UX 重新設計暨自適應規格書

本文件定義 **NoteEncryptorManager（密語訊息筆記簿）** 全面重整後的手機與平板統一 UI/UX 規格、單一 Activity 架構、Material 3 Adaptive 自適應版面、雙窗格生物辨識保護邊界，以及視覺與回饋系統設計，作為後續分階段實作與驗收之單一依據。

> 規格版本：v2.1（M1～M5 已實作完成，待實機／模擬器最終 UI 驗收）｜建立日期：2026-11-26｜最後更新：2026-12-09

---

## 1. 設計目標與核心決策

### 1.1 改版目標
1. **堅守核心產品定位（先混淆、再儲存管理）**：本 App 的核心目的是讓使用者輸入自己的字串／原文，透過指定雜湊演算法混淆成密碼或密語，再以筆記形式儲存管理與取樣；**不提供建立無密語之空白純筆記流程**。
2. **手機與平板統一體驗**：以單一資訊架構、設計語言與操作動線覆蓋手機、折疊機與平板，並完整符合 Android 17（`targetSdk = 37`）對大螢幕強制支援任意縮放與旋轉的平台行為。
3. **嚴守 KISS 與 SOLID 設計原則**：依 [05_development-guide.md](./05_development-guide.md) 規範，維持單一職責（純 UI Composable、ViewModel 狀態、Repository 資料存取清晰分離）、介面隔離（僅傳遞元件所需狀態與回呼）與簡潔可測試架構。

### 1.2 已定案之核心架構決策
* **單一 Activity 架構**：整合至 `MainActivity`（保留繼承 `FragmentActivity` 以支援 `BiometricPrompt`），取代現行獨立的 `DetailActivity` 與 `EditorActivity`。
* **精簡主導覽（2 大分頁＋獨立設定入口）**：主導覽維持 **「轉換（預設首頁）」** 與 **「筆記（第二主分頁）」**；低頻的 **「設定」** 移至頂部 `TopAppBar` 右上角，不占用常駐分頁。
* **單一密語建立源頭**：新筆記一律於「轉換」頁輸入原文並產生混淆亂碼後，點擊「另存為筆記」建立；「筆記」清單不配置 FAB，僅於空狀態提供按鈕引導切回「轉換」頁。
* **視窗斷點驅動（`WindowWidthSizeClass`）**：不硬判裝置類型，一律依 `currentWindowAdaptiveInfo()` 動態切換單窗格／雙窗格與全螢幕／Modal Dialog 容器。

---

## 2. 資訊架構與跨螢幕導覽

### 2.1 視窗斷點與容器策略

| 畫面／元件 | Compact（`< 600dp`）手機直向 | Medium（`600dp ~ 839dp`）折疊機／小平板／半寬分割 | Expanded（`≥ 840dp`）大平板／桌面視窗 |
| :--- | :--- | :--- | :--- |
| **主導覽列** | 底部 `NavigationBar`（筆記／轉換） | 左側 `NavigationRail`（筆記／轉換＋設定入口） | 左側 `NavigationRail`（筆記／轉換＋設定入口） |
| **筆記清單 ＋ 詳細頁** | 單窗格：清單點擊滑入詳細頁，返回鍵退回清單 | 單窗格（可套用限寬／2 欄清單卡片，點擊切入詳細頁） | **List-Detail 雙窗格**：左清單（選中高亮）＋ 右詳細／取樣並排 |
| **新增／編輯筆記** | 全螢幕子頁面（附返回／儲存 TopAppBar） | 置中 **Modal Dialog**（限寬 `560dp ~ 640dp`） | 置中 **Modal Dialog**（限寬 `560dp ~ 640dp`） |
| **設定** | 全螢幕子頁面（附返回 TopAppBar） | 置中 **Modal Dialog**（限寬 `560dp ~ 640dp`） | 置中 **Modal Dialog**（限寬 `560dp ~ 640dp`） |
| **快速轉換器** | 單欄垂直捲動（含 `imePadding()`） | 左右雙欄並排（含 `imePadding()`） | 左右雙欄並排（含 `imePadding()`） |

```mermaid
flowchart TD
    Main["MainActivity (FragmentActivity)\nNavigationSuiteScaffold"] --> ConvertTab["主分頁 1（預設首頁）：轉換"]
    Main --> NotesTab["主分頁 2：筆記"]
    Main --> SettingEntry["TopAppBar 設定入口"]

    ConvertTab --> SaveAsNote["產生混淆密語後：另存為筆記"]
    NotesTab --> ListDetail["ListDetailPaneScaffold\n手機：單窗格切頁｜平板 Expanded：左清單＋右詳細並排"]
    NotesTab -- "空狀態按鈕引導" --> ConvertTab

    SaveAsNote --> EditorContainer["新增／編輯表單\n手機：全螢幕子頁｜平板：Modal Dialog"]
    ListDetail -- "編輯按鈕" --> EditorContainer
    SettingEntry --> SettingContainer["設定畫面\n手機：全螢幕子頁｜平板：Modal Dialog"]
```

---

## 3. 各畫面詳細 UI/UX 規格

### 3.1 筆記清單窗格（Notes List）
* **頂部導覽列（`TopAppBar`）**：轉換首頁顯示「密語訊息筆記簿」，筆記分頁顯示「筆記」，右側皆配置設定圖示按鈕（點擊開啟設定子頁或設定 Dialog）。
* **未開啟身份辨識提示 Banner（調整原 [06_biometric-reminder-spec.md](./06_biometric-reminder-spec.md) 需求 3 位置）**：
  * 當 `isBiometricEffective == false` 時，於清單**頂部**顯示柔和色彩的輕量橫幅（資訊圖示＋「尚未設定或開啟身份辨識，點擊前往設定」＋右側箭頭引導）。
  * 點擊橫幅**直接開啟設定**（手機進入設定子頁、平板開啟設定 Dialog），開啟完成後自動隱藏。
* **清單內容**：
  * 本階段**不新增搜尋或篩選列**，保持清單純淨專注。
  * 每筆卡片維持穩定 `key = { it.id }`，精簡呈現鎖頭圖示（僅在 `note.isPrivate && isBiometricEffective` 時顯示）、單行標題、建立時間以及右上角選單（編輯／刪除），不顯示備註預覽區塊。
  * **平板 Expanded 雙窗格**：目前於右側開啟之筆記卡片呈現選中高亮外框／背景（`secondaryContainer` 與 `primary` 邊框），清楚標示目前焦點。
* **空狀態引導**：
  * 筆記分頁不放置 FAB；無筆記時顯示空狀態說明，並提供「前往轉換建立密語」按鈕直接切回「轉換」首頁。

### 3.2 筆記詳細與取樣窗格（Note Detail）
* **未選取空狀態（僅平板雙窗格）**：右側尚未選取任何筆記時，顯示圖示與引導文字（「請從左側清單選擇一筆已儲存的密語筆記，或切換至「轉換」產生新的混淆密語」）。
* **頂部操作列與對齊**：
  * 手機單窗格顯示內層 `TopAppBar`（`windowInsets = WindowInsets(0, 0, 0, 0)`，包含返回、標題、編輯與刪除）。
  * 平板雙窗格因外層已有主 `TopAppBar`，不再顯示重複的內層 `TopAppBar`，改將「編輯」與「刪除」按鈕整合至第一張筆記基本資訊卡標題列右側，使左右窗格頂部齊平（刪除皆須經 `DeleteConfirmDialog` 確認）。
* **三段式獨立卡片（依日常使用頻率由高至低排序）**：
  1. **卡片一：筆記基本資訊卡**
     * 顯示標題、密語保護徽章／鎖頭（僅 `isPrivate && isBiometricEffective`）、建立時間與備註內容（平板雙窗格於標題列右側附編輯與刪除按鈕）。
     * 備註區提供右上角明確的「複製」圖示按鈕（同時保留長按複製），點擊後以 `Snackbar` 提示「已複製到剪貼簿」。
  2. **卡片二：取樣結果與取樣設定卡（高頻操作焦點）**
     * 上半部以**等寬字體（`FontFamily.Monospace`）＋高對比容器（`surfaceContainerHighest`）**突顯 `sampledMessage`，右上角附明確一鍵「複製」圖示按鈕（並保留長按複製）。
     * 下半部配置「取樣起始（0～99）」與「取樣長度（1～99，空白或 0 預設 8）」輸入欄位，搭配 Filled **「取樣」** 主按鈕，取樣後自動加密回存資料庫。
     * 若極端舊資料尚無雜湊輸出（`output` 為空），顯示防呆提示並引導使用者於下方展開轉換卡計算雜湊。
  3. **卡片三：原文與雜湊轉換卡（可摺疊區塊）**
     * **預設狀態**：若該筆筆記已有雜湊結果（`output.isNotBlank()`），預設為**摺疊**以保持畫面精簡；若尚無雜湊結果則**自動展開**。
     * **展開內容**：顯示目前系統使用中的雜湊演算法標籤、原文輸入框（`KeyboardType.Text`）、Filled／Tonal **「轉換」** 按鈕，以及等寬字體的完整雜湊結果（附一鍵「複製」圖示按鈕與長按複製）；轉換完成後自動回存資料庫。
* **鍵盤與載入狀態**：內容區套用 `imePadding()`；進行轉換／取樣運算期間顯示 `LoadingDialog`。

### 3.3 新增／編輯筆記表單（Note Editor）
* **進入路徑**：
  * **從轉換頁「另存為筆記」新增**（唯一新增來源）：須於轉換頁先輸入原文並計算出非空混淆亂碼後才啟用，`id = 0L`，自動帶入原文與雜湊結果；儲存完成後清空轉換頁輸入與結果並以 `Snackbar` 提示。
  * **從清單選單或詳細頁編輯**：載入既有筆記（保留原始 `timeDesc` 及既有的原文、雜湊與取樣設定），以 `NoteInfoUpdate` 執行局部更新。
* **容器與排版**：
  * **手機（Compact）**：全螢幕子頁面，頂部 `TopAppBar`（`windowInsets = 0`）含返回按鈕與 Filled「儲存」動作。
  * **平板（Medium / Expanded）**：置中 **Modal Dialog**（`widthIn(max = 600.dp)`），頂部顯示「新增密語筆記」或「編輯筆記」標題與關閉按鈕，底部提供「取消」與 Filled「儲存」按鈕。
* **表單欄位**：
  * 標題（單行）、身份辨識保護 `Switch`（若 `isBiometricEffective == false` 則反灰禁用，點擊顯示「請先至設定選單開啟身份辨識功能」提示，並於編輯舊筆記時維持原 `isPrivate` 值不被覆寫）、備註。
  * 若存在原文或雜湊內容，於下方以唯讀等寬字體卡片顯示（支援一鍵複製與長按複製）。
* **寫入同步**：維持防重入（`isSaving`）與等待資料庫非同步寫入完成後才關閉表單並刷新清單／詳細頁之機制。

### 3.4 快速轉換器（Converter）
* **頂部演算法徽章**：於畫面頂部顯示目前使用中的雜湊演算法 `AssistChip`（例如 `演算法：SHA-256`），點擊直接開啟設定畫面／Dialog 切換。
* **版面配置**：
  * **Compact（`< 600dp`）**：單欄垂直捲動（輸入框 → Filled「轉換」主按鈕 → 等寬字體結果卡（右上附一鍵複製按鈕）→ 次要動作列「複製／另存為筆記／清除」）。
  * **Medium / Expanded（`≥ 600dp`）**：左右雙欄並排（左欄：輸入框＋「轉換」主按鈕；右欄：等寬字體結果卡＋「複製／另存為筆記／清除」按鈕列），兩欄高度齊平並套用 `imePadding()`。

### 3.5 設定畫面（Settings）
* **容器**：手機為全螢幕子頁面（附返回 `TopAppBar`）；平板（Medium / Expanded）為置中 **Modal Dialog**（`widthIn(max = 560.dp)`，右上附關閉按鈕）。
* **雜湊演算法設定（即時自動儲存）**：
  * 改用 Material 3 `SingleChoiceSegmentedButtonRow` 直接呈現 `SHA-256` 與 `SHA-512` 兩選項。
  * **點選即自動儲存**至 DataStore 並重建 `HashTools`，同時以 `Snackbar` 提示已切換演算法（移除原「儲存／重置」雙按鈕，消除與生物辨識開關互動不一致的問題）。
  * 下方保留簡短輔助說明：「演算法變更僅影響後續新執行的雜湊轉換」。
* **生物辨識驗證開關**：
  * 完整保留現行安全流程：硬體支援檢查 → 未登錄引導系統設定 Dialog → 關閉前查詢 `countPrivateNotes()` 若 `> 0` 先彈出確認 Dialog（保留既有 `is_private` 標記）→ 通過 `BiometricPrompt` 後生效。

---

## 4. 密語筆記與生物辨識保護邊界（雙窗格安全規格）

整合為單一 Activity 與平板 List-Detail 雙窗格後，必須嚴格遵守以下安全狀態機，防止任何明文殘留或繞過驗證：

```mermaid
stateDiagram-v2
    [*] --> Idle: 未選取筆記
    Idle --> Unlocked: 點擊一般筆記 或 !isBiometricEffective
    Idle --> LockedPlaceholder: 點擊密語筆記 (isPrivate && isBiometricEffective)

    Unlocked --> LockedPlaceholder: 切換點擊另一筆密語筆記（立即清空舊內容）
    Unlocked --> LockedPlaceholder: 切離筆記分頁 或 App ON_STOP（若目前為密語筆記）
    Unlocked --> Idle: 刪除目前檢視中的筆記

    LockedPlaceholder --> BiometricPrompt: 自動觸發（點擊時）或 手動點擊「重新驗證」
    BiometricPrompt --> Unlocked: AuthenticationSuccess（才載入解密內容）
    BiometricPrompt --> LockedPlaceholder: 驗證取消 / 失敗（停留鎖定畫面）
```

### 必要安全規則
1. **立即遮罩、絕不預先解密**：點選密語筆記（`isPrivate && isBiometricEffective`）的瞬間，右側 Detail 窗格（或手機詳細頁）立即切換為**「已鎖定佔位畫面」**（僅顯示鎖頭圖示、筆記標題、提示文字與「重新驗證」按鈕，不呼叫 `getNoteInfoById` 也不殘留前一筆資料），同時觸發 `BiometricPrompt`。
2. **驗證失敗／取消之優雅降級**：使用者取消或驗證失敗時，停留在鎖定佔位畫面，方便隨時點擊「重新驗證」重試，不出現白屏或退回上一筆筆記。
3. **自動重新上鎖（切離分頁與進背景）**：
   * 使用者切換至「轉換」分頁時，若目前選取的筆記為密語筆記，立即清除記憶體中已解密的詳細狀態並切回鎖定佔位（或清除已解鎖旗標）。
   * App 觸發 `Lifecycle.Event.ON_STOP` 進入背景時，同樣自動重設已解鎖的密語筆記狀態；返回前台後需重新驗證方可檢視。
4. **刪除與系統移除聯動**：
   * 透過左側清單選單刪除目前右側正檢視的筆記時，刪除完成後立即清空右側詳細狀態回到空狀態。
   * 維持 [06_biometric-reminder-spec.md](./06_biometric-reminder-spec.md) 需求 5：系統取消身份辨識時，於 `ON_RESUME` 自動關閉 App 設定、彈出提示 Dialog，並同步隱藏左右兩側所有鎖頭圖示與顯示清單頂部未開啟提示 Banner。

---

## 5. 視覺設計系統、色彩與回饋規範

### 5.1 Material 3 按鈕與元件階層
* **主要動作（Primary）**：轉換、取樣、儲存 → 使用 `Button`（Filled）或 `FilledTonalButton`。
* **次要動作（Secondary）**：複製、另存為筆記、取消、重試驗證 → 使用 `OutlinedButton` 或 `TextButton`。
* **一鍵複製按鈕**：所有密文、取樣結果與備註卡片右上角均提供 `IconButton`（複製圖示＋明確無障礙描述），並保留長按複製行為。
* **密文／取樣文字樣式**：統一採用 `FontFamily.Monospace`、較高行高與高對比表面色（`MaterialTheme.colorScheme.surfaceContainerHighest`），提升密碼與雜湊字元辨識度（如 `0/O`、`1/l/I`）。

### 5.2 色彩方案（[Color.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/theme/Color.kt)、[Theme.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/theme/Theme.kt)）
* 維持支援 Android 12+ 系統 **Dynamic Color**（`dynamicColor = true`）。
* 將預設 Fallback 配色由範本紫色改為沉穩、具安全工具識別度的 **深青藍（Slate / Deep Teal）** 淺色與深色配對，兼顧深色模式文字與邊框對比度。

### 5.3 回饋元件
* 一般操作提示（已複製到剪貼簿、演算法已切換、筆記已儲存／已刪除、編輯頁未開啟身份辨識提醒）統一使用 Material 3 **`SnackbarHost` / `Snackbar`**。
* 系統級非同步生物辨識錯誤或硬體不支援訊息可視情境使用 `Snackbar` 或 `Toast`，確保不會被 Modal Dialog 遮擋。

---

## 6. 相依套件與架構異動盤點

### 6.1 新增套件（集中宣告於 [gradle/libs.versions.toml](../gradle/libs.versions.toml)）

| 套件座標 | 用途 |
| :--- | :--- |
| `androidx.compose.material3.adaptive:adaptive` | `currentWindowAdaptiveInfo()` 與 `WindowWidthSizeClass` 斷點判斷 |
| `androidx.compose.material3.adaptive:adaptive-layout` | `ListDetailPaneScaffold` 雙窗格容器 |
| `androidx.compose.material3.adaptive:adaptive-navigation` | `rememberListDetailPaneScaffoldNavigator()` 窗格導覽與返回鍵整合 |
| `androidx.compose.material3:material3-adaptive-navigation-suite` | `NavigationSuiteScaffold`（底部 `NavigationBar` ↔ 左側 `NavigationRail` 自動切換） |
| `androidx.compose.material:material-icons-extended`（或自備精簡向量圖示） | 複製、展開／收合、新增、設定、鎖定等圖示（若為減小 APK 體積，優先使用精簡自訂 Vector Drawable） |

### 6.2 模組與檔案影響對照

| 層級 | 檔案／模組 | 異動重點 |
| :--- | :--- | :--- |
| 清單／建置 | [AndroidManifest.xml](../app/src/main/AndroidManifest.xml)、[app/build.gradle.kts](../app/build.gradle.kts) | 引入 Adaptive 套件；完成單一 Activity 遷移後移除 `DetailActivity` 與 `EditorActivity` 宣告 |
| 主題與視覺 | [Color.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/theme/Color.kt)、[Theme.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/theme/Theme.kt) | 替換預設 Fallback 為深青藍安全色系 |
| 自適應工具 | [AdaptiveLayoutConfig.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/adaptive/AdaptiveLayoutConfig.kt) | 封裝 `WindowWidthSizeClass`、響應式邊距與容器模式（Dialog vs 全頁、雙窗格 vs 單窗格） |
| 導覽與容器 | [MainActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/MainActivity.kt)、[MainRoute.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainRoute.kt)、[MainBottomNavigationBar.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainBottomNavigationBar.kt)、[MainBottomNavigationItem.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainBottomNavigationItem.kt) | 改為 2 主分頁（轉換首頁＋筆記）＋ TopAppBar 設定入口、`NavigationSuiteScaffold`、全域 `SnackbarHost`、`ON_STOP` 密語自動重鎖 |
| 筆記與詳細 | [NoteListScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/NoteListScreen.kt)、[NoteDetailPane.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/detail/NoteDetailPane.kt) | 整合 `NavigableListDetailPaneScaffold`、清單頂部身份辨識 Banner、精簡列表卡片、空狀態引導按鈕、三段式詳細卡片、鎖定佔位畫面與一鍵複製 |
| 編輯與設定 | [NoteEditorScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/editor/NoteEditorScreen.kt)、[SettingScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/SettingScreen.kt) | 支援手機全頁／平板 Modal Dialog 雙容器；設定改 `SingleChoiceSegmentedButtonRow` 即時自動儲存 |
| 轉換器 | [ConverterScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/ConverterScreen.kt) | 頂部演算法徽章 Chip、雙欄自適應排版、等寬結果卡與一鍵複製、`imePadding()` |
| ViewModel | [MainViewModel.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/viewmodel/main/MainViewModel.kt)、[DetailViewModel.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/viewmodel/detail/DetailViewModel.kt)、[EditorViewModel.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/viewmodel/editor/EditorViewModel.kt) | 維護選取筆記 ID 與密語解鎖狀態（`locked/unlocked`）、提供 `relockIfPrivate()`、`clearSelection()` 與演算法即時儲存方法 |
| 測試 | [UiStateAndRegexUnitTest.kt](../app/src/test/java/com/itl/kglab/noteEncryptorManager/UiStateAndRegexUnitTest.kt)、[AppUiFlowInstrumentedTest.kt](../app/src/androidTest/java/com/itl/kglab/noteEncryptorManager/AppUiFlowInstrumentedTest.kt) | 補充 `AdaptiveLayoutConfig`、密語重鎖狀態機單元測試，並依新版導覽與雙窗格更新 UI 儀器測試 |

---

## 7. 分階段實作里程碑（GitHub Flow）

* [x] **M1（主題與基礎設施，`feat/ui-foundation-theme-adaptive` → `8b825ee`）**：加入 Material 3 Adaptive 套件依賴、更新深青藍安全主題色系、建立 `AdaptiveLayoutConfig` 與升級等寬一鍵複製 `ContentTextCard`，補齊單元測試。
* [x] **M2（單一 Activity 導覽殼層與設定／轉換重構，`feat/single-activity-navigation-shell` → `25404a9`）**：導入 `NavigationSuiteScaffold`、`TopAppBar` 設定入口與全域 `SnackbarHost`；重構 `SettingScreen`／`SettingModalDialog`（演算法即時自動儲存）與 `ConverterScreen`（演算法 Chip＋平板雙欄）。
* [x] **M3（筆記清單＋List-Detail 雙窗格＋詳細頁三段式卡片＋產品核心校正，`feat/notes-list-detail-redesign` → `5528a6e`）**：導入 `NavigableListDetailPaneScaffold`、清單頂部身份辨識 Banner、三段式詳細卡片、完整密語鎖定佔位與切頁／`ON_STOP` 自動重新上鎖，並恢復「轉換首頁優先＋禁止建立空白純筆記」之產品主軸。
* [x] **M4（編輯表單雙容器遷移與舊 Activity 清理，`feat/editor-dialog-and-cleanup` → `6a6b194`）**：整合 `NoteEditorScreen`／`NoteEditorModalDialog` 至單一 Activity，移除舊 `DetailActivity`、`EditorActivity` 與無用舊元件，更新 `AndroidManifest.xml` 與 `AppUiFlowInstrumentedTest`。
* [x] **M4.5（UI 細節微調，`fix/detail-top-spacing` → `1836e3c`、`refactor/simplify-note-list-card` → `1a92e90`）**：修復 `consumeWindowInsets` 與內層 `TopAppBar` 雙重狀態列空白、平板雙窗格移除重複內層 `TopAppBar` 並將編輯／刪除內嵌於基本資訊卡、移除筆記分頁 FAB 與精簡列表卡片（移除備註預覽區塊）。
* [x] **M5（自動化測試、靜態檢查與文件同步，`docs/sync-redesign-docs`）**：通過 `assembleDebug`、`testDebugUnitTest`（10/10）、`compileDebugAndroidTestKotlin` 與 `lintDebug`，並同步更新 `AGENTS.md`、`README.md` 與 `docs/01_`～`08_` 全專案文件。（待使用者於 API 37 手機／平板模擬器執行最終實機體驗驗收 AC-1～AC-7。）

---

## 8. 驗收標準清單（Acceptance Criteria）

* **AC-1（資訊架構與自適應導覽）**：預設開啟為「轉換」首頁，僅有「轉換／筆記」兩主分頁與頂部設定入口；手機顯示底部 `NavigationBar`，平板（`≥ 600dp`）自動切換左側 `NavigationRail`，選中狀態與旋轉皆正確維持。
* **AC-2（平板 List-Detail 雙窗格與手機切頁）**：平板（`≥ 840dp`）左側精簡清單附選中高亮、右側頂部齊平即時顯示三段式詳細卡片；手機點擊清單滑入詳細頁，按返回鍵正確回到清單。
* **AC-3（詳細頁優先順序與複製體驗）**：取樣結果與設定卡排於轉換卡之前；已有雜湊結果時轉換卡預設摺疊；所有密文／取樣／備註卡皆具等寬或清晰樣式、一鍵複製按鈕與長按複製，複製後顯示 `Snackbar`。
* **AC-4（密語建立主軸與雙容器表單）**：新筆記一律由轉換頁產生非空混淆亂碼後點擊「另存為筆記」建立；筆記頁不設 FAB，空狀態提供按鈕導回轉換頁（禁止建立空白純筆記）；手機以全螢幕開啟編輯與設定，平板以置中 Modal Dialog 開啟且不打斷雙窗格狀態。
* **AC-5（設定即時儲存與演算法同步）**：設定頁切換 `SHA-256`／`SHA-512` 立即儲存並顯示 `Snackbar`，轉換頁頂部演算法徽章同步更新。
* **AC-6（密語筆記安全邊界）**：點擊密語筆記瞬間清空舊內容並顯示鎖定佔位＋觸發 `BiometricPrompt`；驗證取消停留鎖定畫面並可按「重新驗證」；切離筆記分頁或 App 進背景（`ON_STOP`）後立即自動重新上鎖；系統取消身份辨識自動關閉與頂部 Banner 聯動正常。
* **AC-7（API 37 大螢幕、軟鍵盤與測試回歸）**：於 API 37 手機／平板／分割視窗開啟手勢與三鍵導覽列並叫出軟鍵盤，確認輸入框與按鈕無遮擋；`assembleDebug`、`testDebugUnitTest`、`lintDebug` 與儀器測試全數通過。
