# 平板與大螢幕自適應 UI 規劃規格書

本文件規劃 **NoteEncryptorManager（密語訊息筆記簿）** 支援平板、折疊機與大螢幕視窗的自適應介面設計與分階段實作方案，同時配合 Android 17（`targetSdk = 37`）對大螢幕裝置強制允許任意縮放與旋轉的平台規範。

> 規格版本：v1.0（規劃中）｜建立日期：2026-11-26

---

## 1. 背景與設計原則

### 1.1 現況痛點
* **導覽列拉伸**：[MainActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/MainActivity.kt) 目前固定使用底部 [MainBottomNavigationBar.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainBottomNavigationBar.kt)，在平板橫向或寬視窗下導覽按鈕過度分散且占用垂直空間。
* **單欄過度拉伸**：[NoteListScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/NoteListScreen.kt)、[SettingScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/SettingScreen.kt) 與 [EditorActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/editor/EditorActivity.kt) 皆以 `fillMaxWidth()` 單欄呈現，在 8～12 吋平板上表單、輸入框與卡片寬度過長，降低可讀性與操作效率。
* **雙欄空間未利用**：[ConverterScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/ConverterScreen.kt) 與 [DetailActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/detail/DetailActivity.kt) 採上下堆疊排版，在寬螢幕仍需垂直捲動才能同時檢視輸入與輸出或筆記資訊與取樣區塊。
* **多 Activity 跳轉限制**：點擊筆記卡片會以 `Intent` 開啟全螢幕 `DetailActivity`，在平板上無法直接於清單旁預覽詳細內容。

### 1.2 核心設計原則
1. **以 `WindowSizeClass` 取代裝置類型判斷**：依當下視窗實際寬度（支援分割視窗、自由視窗與折疊機展開）動態切換版面，不使用硬編碼螢幕尺寸或鎖定螢幕方向。
2. **分階段漸進導入**：
   * **階段一**：保留現有三個 Activity 架構，導入自適應導覽列與各畫面寬螢幕排版（風險低、見效快）。
   * **階段二（選配進階）**：導入 Material 3 `ListDetailPaneScaffold` 實作「筆記清單＋詳細頁」雙窗格體驗，同時嚴格維護生物辨識加密邊界。
3. **不削弱安全與驗證機制**：任何大螢幕排版或雙窗格切換皆不可在通過生物辨識前暴露密語筆記（`isPrivate && isBiometricEffective`）之解密明文。

---

## 2. 視窗斷點定義（WindowSizeClass）

採用 Material 3 Adaptive 定義之寬度級距（`WindowWidthSizeClass`）：

| 寬度級距 | 寬度條件 | 典型裝置／情境 | 導覽呈現 | 內容排版策略 |
| :--- | :---: | :--- | :--- | :--- |
| **Compact** | `< 600dp` | 手機直向、窄分割視窗 | 底部 `NavigationBar` | 單欄垂直排版（維持現行體驗） |
| **Medium** | `600dp ~ 839dp` | 折疊機展開、小型平板直向、半寬分割視窗 | 左側 `NavigationRail` | 2 欄卡片格狀、轉換器左右並排、表單置中限寬 |
| **Expanded** | `≥ 840dp` | 一般／大型平板橫向、桌面視窗模式 | 左側 `NavigationRail`（可選配標籤展開） | 多欄卡片格狀、詳細頁／編輯頁左右雙欄、表單置中限寬 |

```mermaid
flowchart LR
    Win["currentWindowAdaptiveInfo()\n視窗寬度判斷"] --> C["Compact (< 600dp)\n底部 NavigationBar + 單欄"]
    Win --> M["Medium (600dp ~ 839dp)\n左側 NavigationRail + 格狀 / 雙欄轉換器"]
    Win --> E["Expanded (>= 840dp)\n左側 NavigationRail + 雙欄詳細與編輯 / 選配 List-Detail"]
```

---

## 3. 相依套件規劃

所有新增依賴應集中宣告於 [gradle/libs.versions.toml](../gradle/libs.versions.toml)，搭配現行 Jetpack Compose BOM（`2025.06.00`）或官方穩定版本：

| 套件座標 | 用途 | 適用階段 |
| :--- | :--- | :---: |
| `androidx.compose.material3.adaptive:adaptive` | 提供 `currentWindowAdaptiveInfo()` 與 `WindowSizeClass` | 階段一 |
| `androidx.compose.material3:material3-adaptive-navigation-suite` | 提供 `NavigationSuiteScaffold`，自動切換底部導覽與側邊導覽列 | 階段一 |
| `androidx.compose.material3.adaptive:adaptive-layout` | 提供 `ListDetailPaneScaffold` 等雙窗格版面容器 | 階段二 |
| `androidx.compose.material3.adaptive:adaptive-navigation` | 提供 `rememberListDetailPaneScaffoldNavigator()` 窗格導覽與返回鍵整合 | 階段二 |

---

## 4. 階段一規格：自適應導覽與寬螢幕版面

### 4.1 主畫面導覽容器（`MainActivity`）
* **異動檔案**：[MainActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/MainActivity.kt)、[MainBottomNavigationBar.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainBottomNavigationBar.kt)
* **規格**：
  * 將 `MainActivity` 外層的 `Scaffold(bottomBar = ...)` 改為 `NavigationSuiteScaffold`。
  * 沿用 [MainBottomNavigationItem.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainBottomNavigationItem.kt) 的三個分頁項目與 `currentDestination?.hasRoute(item::class)` 選中比對邏輯，切換分頁時同步呼叫 `keyboardManager?.hide()`。
  * Compact 維持底部導覽列；Medium 與 Expanded 自動顯示左側 `NavigationRail`，確保 `MainRoute` 內容區可取得完整垂直空間。

### 4.2 訊息轉換器（`ConverterScreen`）
* **異動檔案**：[ConverterScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/ConverterScreen.kt)
* **Compact（`< 600dp`）**：維持現行單欄垂直捲動排版。
* **Medium / Expanded（`≥ 600dp`）**：
  * 改為左右雙欄 `Row(horizontalArrangement = Arrangement.spacedBy(24.dp))`：
    * **左欄（`weight(1f)`）**：原文輸入框（`OutlinedTextField`）＋「轉換」按鈕。
    * **右欄（`weight(1f)`）**：雜湊結果卡（`ContentTextCard`）＋「複製／儲存／清除」功能按鈕群組。
  * 取消單一寫死 `height(200.dp)`，改用 `heightIn(min = 200.dp, max = 360.dp)` 或依可用高度比例配置，並加上 `Modifier.imePadding()` 避免軟鍵盤遮擋按鈕。

### 4.3 筆記清單（`NoteListScreen`）
* **異動檔案**：[NoteListScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/NoteListScreen.kt)
* **Compact（`< 600dp`）**：維持現行單欄 `LazyColumn`。
* **Medium / Expanded（`≥ 600dp`）**：
  * 清單非空時改用 `LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 320.dp))`，搭配 `horizontalArrangement = Arrangement.spacedBy(16.dp)` 與 `verticalArrangement = Arrangement.spacedBy(16.dp)`，並維持穩定 `key = { it.id }`。
  * 底部「尚未設定或開啟身份辨識」提示條（需求 3）外層置中並限制最大寬度（`widthIn(max = 640.dp)`），維持點擊跳轉「設定」分頁的互動行為。

### 4.4 設定頁（`SettingScreen`）
* **異動檔案**：[SettingScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/SettingScreen.kt)
* **規格**：
  * 維持外層垂直捲動，並於外層加入水平置中容器搭配 `Modifier.widthIn(max = 640.dp)`。
  * 確保演算法下拉選單卡片、生物辨識開關卡片與「儲存／重置」按鈕列在大螢幕維持均衡比例，不橫向過度拉伸。

### 4.5 筆記詳細與取樣頁（`DetailActivity`）
* **異動檔案**：[DetailActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/detail/DetailActivity.kt)
* **Compact / Medium（`< 840dp`）**：維持現行單欄上下捲動，Medium 寬度下外層套用 `widthIn(max = 720.dp)` 水平置中。
* **Expanded（`≥ 840dp`）**：
  * 標題列（`TitleFuncButtons`）保留於頂部，下方 `DetailTable` 改為左右雙欄 `Row(horizontalArrangement = Arrangement.spacedBy(24.dp))`：
    * **左欄（`weight(0.42f)`，獨立垂直捲動）**：`NoteInfoDetailTable`（鎖頭圖示、標題、建立時間與長按可複製之備註內容）。
    * **右欄（`weight(0.58f)`，獨立垂直捲動）**：`SimpleTable`（轉換器區塊與取樣設定區塊）。
  * 內容區補上 `Modifier.imePadding()`，確保輸入取樣起點／長度或修改原文時軟鍵盤不遮擋操作按鈕。

### 4.6 筆記新增／編輯頁（`EditorActivity`）
* **異動檔案**：[EditorActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/editor/EditorActivity.kt)
* **Compact / Medium（`< 840dp`）**：維持單欄垂直捲動，Medium 寬度下套用 `widthIn(max = 680.dp)` 水平置中。
* **Expanded（`≥ 840dp`）**：
  * 採左右雙欄配置（或選擇性維持 `widthIn(max = 720.dp)` 單欄居中）：
    * **左欄（`weight(1f)`）**：時間戳記、標題輸入框、身份辨識保護 `Switch` 與備註輸入框。
    * **右欄（`weight(1f)`）**：唯讀原文卡片與雜湊密文卡片（`ContentTextCard`，長按可複製）。
  * 內容區補上 `Modifier.imePadding()`。

### 4.7 共用邊距與多尺寸預覽
* 建立共用自適應輔助模組（建議路徑：`ui/adaptive/AdaptiveLayoutConfig.kt`），依 `WindowWidthSizeClass` 提供統一的水平邊距（Compact `16.dp`、Medium `24.dp`、Expanded `32.dp`）與欄間距，取代所有畫面共用單一 `R.dimen.screen_table_padding`（`16dp`）。
* 於主要畫面新增 `@PreviewScreenSizes` 預覽，方便開發階段一次檢視手機直向、橫向、折疊機與平板畫面。

---

## 5. 階段二規格（選配進階）：筆記清單＋詳細頁雙窗格（List-Detail）

若希望在平板上點擊筆記後無須切換全螢幕 Activity，而是於左側保留筆記清單、右側即時顯示筆記詳細與取樣畫面，可於階段一完成後進行以下架構升級：

### 5.1 畫面與架構調整
1. **抽離可嵌入之詳細頁 Composable**：將 `DetailActivity` 內之 `DetailScreen` 與相關狀態綁定抽離為獨立可重用 Composable（搭配 `DetailViewModel`），供 `MainRoute` 內的 `ListDetailPaneScaffold` 直接承載。
2. **雙窗格導覽行為**：
   * **Compact / Medium（單窗格）**：點擊清單項目後切換至 Detail 窗格，系統返回鍵退回清單窗格（與現行體驗一致）。
   * **Expanded（雙窗格並排）**：左側顯示筆記清單（支援選中項目高亮外框），右側顯示選中筆記的詳細與取樣畫面；尚未選取任何筆記時顯示空狀態引導提示。
3. **編輯頁定位**：建議 `EditorActivity` 維持獨立 Activity（套用階段一的寬度上限或雙欄排版），完成編輯回傳 `RESULT_OK` 後同時刷新左側清單與右側已開啟的詳細資訊，避免編輯暫存狀態污染清單狀態。

### 5.2 安全與生物辨識邊界規範（必要防護）
結合 [06_biometric-reminder-spec.md](./06_biometric-reminder-spec.md) 的安全規則，雙窗格實作必須嚴守以下紅線：

1. **禁止未驗證預覽**：使用者在左側點擊 `note.isPrivate && isBiometricEffective` 的密語筆記時，右側 Detail 窗格**必須先清空或切換至鎖定佔位狀態**，嚴禁殘留前一筆筆記或提早載入該筆解密內容；僅於 `BiometricPrompt` 回傳 `AuthenticationSuccess` 後，才允許呼叫 `DetailViewModel` 載入並解密該筆資料。
2. **離頁與背景保護**：使用者切換至「轉換」或「設定」分頁後再切回「筆記」分頁，或系統於背景移除生物辨識觸發自動關閉（需求 5）時，右側窗格應同步更新鎖頭狀態；若原開啟為密語筆記且使用者選擇離開，建議清空已解鎖之選取狀態或要求重新驗證。
3. **刪除聯動**：若使用者透過左側卡片選單刪除了目前右側正在檢視的筆記，刪除完成後須立即清空右側詳細狀態並回到未選取佔位畫面。

---

## 6. 預計影響的模組與檔案

| 階段 | 檔案 | 預計異動重點 |
| :---: | :--- | :--- |
| 階段一 | [gradle/libs.versions.toml](../gradle/libs.versions.toml)、[app/build.gradle.kts](../app/build.gradle.kts) | 加入 Material 3 Adaptive 與 Navigation Suite 套件依賴 |
| 階段一 | `ui/adaptive/AdaptiveLayoutConfig.kt`（新增） | 封裝 `WindowWidthSizeClass` 讀取、響應式水平邊距與版面模式判斷 |
| 階段一 | [MainActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/MainActivity.kt)、[MainBottomNavigationBar.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainBottomNavigationBar.kt) | 改用 `NavigationSuiteScaffold`，支援 Compact 底部導覽與 Medium／Expanded 左側 `NavigationRail` |
| 階段一 | [ConverterScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/ConverterScreen.kt) | `≥ 600dp` 切換左右雙欄排版、調整彈性高度與 `imePadding()` |
| 階段一 | [NoteListScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/NoteListScreen.kt) | `≥ 600dp` 切換 `LazyVerticalGrid` 自適應多欄卡片與提示條置中限寬 |
| 階段一 | [SettingScreen.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/SettingScreen.kt) | 加入最大寬度 `640.dp` 水平置中容器 |
| 階段一 | [DetailActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/detail/DetailActivity.kt) | `≥ 840dp` 切換雙欄並排（基本資訊卡＋轉換取樣卡）並補上 `imePadding()` |
| 階段一 | [EditorActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/editor/EditorActivity.kt) | 加入表單最大寬度限制／雙欄排版與 `imePadding()` |
| 階段二 | [MainRoute.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/main/route/MainRoute.kt)、[DetailActivity.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/ui/screen/detail/DetailActivity.kt) | 抽離 `DetailScreen` 並整合 `ListDetailPaneScaffold` 與生物辨識解鎖邊界控制 |

---

## 7. 驗收標準與測試規劃（Acceptance Criteria）

### 7.1 版面與互動驗收
* **AC-1（導覽自適應）**：於手機直向（`< 600dp`）顯示底部導覽列；切換至平板或橫向寬視窗（`≥ 600dp`）自動切換為左側 `NavigationRail`，且目前分頁選中狀態正確保留。
* **AC-2（各畫面平板排版）**：
  * `ConverterScreen` 於 `≥ 600dp` 正確呈現左右雙欄，且所有操作按鈕無裁切。
  * `NoteListScreen` 於 `≥ 600dp` 以多欄格狀顯示筆記卡片，旋轉或調整視窗寬度時不遺失捲動鍵值與資料。
  * `SettingScreen` 於平板居中限寬顯示，下拉選單與開關操作正常。
  * `DetailActivity` 與 `EditorActivity` 於 `≥ 840dp` 正確以雙欄／限寬呈現，旋轉螢幕後未儲存之輸入與編輯內容不遺失。
* **AC-3（Edge-to-Edge 與軟鍵盤）**：於 API 37 模擬器開啟手勢導覽列與三鍵導覽列，並於分割視窗與平板橫向叫出軟鍵盤，確認 `ConverterScreen`、`DetailActivity`、`EditorActivity` 最下方輸入框與按鈕均未被遮擋。
* **AC-4（API 37 生物辨識與安全回歸）**：於 API 37 平板／折疊機模擬器完整實測啟用／關閉生物辨識、鎖定筆記檢視／編輯／刪除、`ACTION_BIOMETRIC_ENROLL` 跳轉與系統取消自動關閉流程；若導入階段二雙窗格，須額外驗證未通過生物辨識前右側窗格絕不顯示密語筆記內容。

### 7.2 測試工具與自動化建議
* **靜態預覽**：所有修改之畫面加上 `@PreviewScreenSizes` 檢視不同寬高比。
* **實機／模擬器驗證**：使用 Android Studio **Resizable Emulator**（切換 Phone / Foldable / Tablet）搭配 API 37 系統映像檔進行縮放、旋轉與分割視窗實測。
* **儀器測試擴充**：於 [AppUiFlowInstrumentedTest.kt](../app/src/androidTest/java/com/itl/kglab/noteEncryptorManager/AppUiFlowInstrumentedTest.kt) 補充不同視窗尺寸（或橫向狀態）下之導覽切換與核心流程測試，並確保原有單元測試（`./gradlew testDebugUnitTest`）與 Lint（`./gradlew lintDebug`）全數通過。
