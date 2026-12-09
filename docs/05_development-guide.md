# 開發與維護指南

本文件說明本專案的開發環境需求、常用建置與測試指令、資料庫升版流程，以及使用 Antigravity CLI（`agy`）協作時的安全與專案規範。

---

## 1. 開發環境需求

* **JDK（Java Development Kit，Java 開發工具組）**：Java `17`
* **Android SDK**：`compileSdk = 37`、`targetSdk = 37`、`minSdk = 29`
* **Gradle / AGP**：Gradle Wrapper（`./gradlew`，`9.7.1`）+ Android Gradle Plugin `9.5.2`
* **Android Studio**：建議使用支援 AGP 9.5+ 與 Kotlin `2.2.10` 的版本

> 確認專案根目錄存在 `local.properties` 並指向本機 Android SDK 路徑（此檔案已列入 `.gitignore`，不應提交至版控）。

---

## 2. 常用 Gradle 指令

在專案根目錄執行以下指令：

```bash
# 建置 Debug APK（除錯安裝包）
./gradlew assembleDebug

# 執行本機 JUnit 單元測試
./gradlew testDebugUnitTest

# 執行 Android Lint 靜態程式碼檢查
./gradlew lintDebug

# 執行儀器測試（需連接實機或模擬器）
./gradlew connectedDebugAndroidTest
```

### Build Types（建置類型）說明
定義於 [app/build.gradle.kts](../app/build.gradle.kts)：
* **`debug`**：停用混淆（`isMinifyEnabled = false`）與資源縮減，加速開發除錯。
* **`release`**：啟用混淆與資源縮減（`proguard-android-optimize.txt` + `app/proguard-rules.pro`）。執行 Release 打包或發布前請先確認簽章設定與版本號（`versionCode`、`versionName`）。

---

## 3. 依賴與套件管理原則

* 所有第三方與 AndroidX 套件版本皆集中宣告於 [gradle/libs.versions.toml](../gradle/libs.versions.toml)（Gradle Version Catalog，版本目錄）。
* 新增或升級套件時，應優先修改 `libs.versions.toml`，避免在 [app/build.gradle.kts](../app/build.gradle.kts) 硬編碼版本號。
* 注意目前 [gradle.properties](../gradle.properties) 包含 `android.disallowKotlinSourceSets=false`，用於相容內建 Kotlin 與 KSP（Kotlin Symbol Processing，Kotlin 符號處理器）的設定，升級 AGP／KSP 時請一併檢視是否仍需保留。

---

## 4. Room 資料庫異動與升版流程

本專案啟用了 Room Schema（資料庫結構描述）匯出（設定位於 `app/build.gradle.kts` 的 `room { schemaDirectory("$projectDir/schemas") }`）。修改 `NoteInfoColumn` 或 `AppDatabase` 時請遵循以下步驟：

1. 在 [AppDatabase.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/data/db/AppDatabase.kt) 遞增 `@Database(version = ...)` 版本號。
2. 實作對應的 `Migration(oldVersion, newVersion)`，並於 [DataSourceProviderModule.kt](../app/src/main/java/com/itl/kglab/noteEncryptorManager/di/DataSourceProviderModule.kt) 的 `Room.databaseBuilder(...)` 透過 `.addMigrations(...)` 註冊（避免使用 `fallbackToDestructiveMigration()` 導致使用者加密筆記遺失）。
3. 執行建置或測試，確認 `app/schemas/com.itl.kglab.noteEncryptorManager.data.db.AppDatabase/` 下已產生新版本的 JSON schema 檔案，並保留舊版本檔案進版控。
4. 撰寫對應的單元／遷移測試驗證既有資料可正常升級與解密。

---

## 5. 測試現況與建議

目前測試目錄與現有測試檔案：
* **單元測試**（`app/src/test/java/com/itl/kglab/noteEncryptorManager/`）：
  * [UiStateAndRegexUnitTest.kt](../app/src/test/java/com/itl/kglab/noteEncryptorManager/UiStateAndRegexUnitTest.kt)：驗證 `EditorViewState` 狀態保存、`SettingInputRegex` 數字位數檢核、`DetailScreenUiState` 預設狀態、`ScreenState.isBiometricEffective` 衍生條件、`AdaptiveLayoutConfig` v2.0 斷點策略、主導覽順序、演算法預設回退，以及 `DetailSelectionState` 密語鎖定／自動重鎖狀態機。
  * [ExampleUnitTest.kt](../app/src/test/java/com/itl/kglab/noteEncryptorManager/ExampleUnitTest.kt)：範本單元測試。
* **儀器測試**（`app/src/androidTest/java/com/itl/kglab/noteEncryptorManager/`）：
  * [AppUiFlowInstrumentedTest.kt](../app/src/androidTest/java/com/itl/kglab/noteEncryptorManager/AppUiFlowInstrumentedTest.kt)：驗證單一 Activity 主導覽（「轉換」首頁 → 「筆記」分頁）、演算法徽章顯示、轉換複製清除、頂部未開啟身份辨識 Banner 點擊直開設定，以及完整「轉換 → 另存為筆記 → 三段式詳細頁取樣 → 編輯保留原始時間」流程。
  * [ExampleInstrumentedTest.kt](../app/src/androidTest/java/com/itl/kglab/noteEncryptorManager/ExampleInstrumentedTest.kt)：範本儀器測試。

後續建議持續針對以下核心邏輯補充 JUnit 單元測試：
* `HashTools` 的雜湊輸出與循環取樣邊界條件（例如 `size = 0`、索引大於字串長度、含換行字元）。
* `MainRepository`（搭配 Fake DAO 與 Dispatcher）與各 ViewModel 的完整狀態更新與異常處理流程。

---

## 6. 版控流程（GitHub Flow）

本專案採用 **GitHub Flow** 作為版本控制工作流程：

1. **保持 `main` 隨時可建置與釋出**：`main` 分支為唯一長期穩定主線，不直接於 `main` 進行功能開發或重構提交（除非使用者明確指定）。
2. **從 `main` 建立短生命週期主題分支**：開始每一項任務前，先從最新 `main` 切出語意明確的分支：
   * `feat/<主題>`：新功能開發（例如 `feat/ui-ux-redesign`）
   * `fix/<主題>`：錯誤修正（例如 `fix/biometric-relock`）
   * `refactor/<主題>`：程式重構（例如 `refactor/single-activity`）
   * `docs/<主題>`：文件更新（例如 `docs/update-ui-spec`）
3. **小步提交與清楚的 Commit Message**：遵循 Conventional Commits 風格（如 `feat:`、`fix:`、`refactor:`、`docs:`、`test:`），每個 Commit 聚焦單一目的。
4. **驗證後透過 Pull Request 合併**：合併回 `main` 前，須確認 `./gradlew assembleDebug`、`./gradlew testDebugUnitTest` 與 `./gradlew lintDebug` 全數通過；完成 Code Review 與合併後刪除已合併的主題分支。
5. **文件更新原則**：於功能開發、重構或 UI/UX 調整尚未定案前，不主動修改 `docs/` 與 `README.md`；一律待開發者明確要求時再統一進行文件同步。

---

## 7. 軟體設計原則（KISS / SOLID）

撰寫與重構程式碼時，須嚴格遵守以下軟體設計原則，並落實於本專案之 Android / Jetpack Compose 架構：

* **KISS（Keep It Simple, Stupid）**：
  * 優先選用直覺、易讀、低複雜度的實作方式，避免過度設計（Over-engineering）、不必要的設計模式堆疊或過早抽象。
  * 若單純函式或不可變 `data class` 即可清楚表達邏輯，不為抽象而額外建立多層包裝。
* **單一職責原則（SRP, Single Responsibility Principle）**：
  * UI（Composable）僅負責狀態呈現與事件回呼；ViewModel 負責畫面狀態與協程調度；Repository 負責資料來源整合與欄位加解密；工具類別（`HashTools`、`CryptographicUtility`）專注純運算與安全原語。
* **開放封閉原則（OCP, Open/Closed Principle）**：
  * 透過介面、密封類別（`sealed class` / `sealed interface`）、不可變設定模型與可組合元件插槽（Slot API）擴充新功能，降低修改既有穩定邏輯的風險。
* **里氏替換原則（LSP, Liskov Substitution Principle）**：
  * 實作類別與測試替身（Fake / Stub）必須完整遵守父介面之契約與前後置條件，不出現意外例外或破壞語意的行為差異。
* **介面隔離原則（ISP, Interface Segregation Principle）**：
  * 介面與 Composable 參數應保持精簡聚焦，僅傳遞該元件實際需要的欄位與回呼函式，避免將整個 `ViewModel` 或過大的狀態物件直接滲透到最底層 UI 元件。
* **依賴反轉原則（DIP, Dependency Inversion Principle）**：
  * 高層模組（ViewModel、UseCase）應依賴抽象介面（例如 `MainRepositoryInterface`、`CoroutineDispatcher`）並透過 Hilt 依賴注入，避免直接相依於具體資料庫或系統實作，以維持高度可測試性。

---

## 8. Antigravity CLI（`agy`）專案協作與安全規範

本專案已完成 Antigravity CLI 初始化，相關檔案如下：

| 檔案 | 用途 |
| :--- | :--- |
| [AGENTS.md](../AGENTS.md) | 專案常駐指引，提供架構摘要、指令與安全紅線給 AI 助理參考 |
| [.agents/hooks.json](../.agents/hooks.json) | 註冊 `PreToolUse` 生命週期 Hook（掛鉤），自動攔截檔案與終端操作 |
| [.agents/scripts/security_guard.py](../.agents/scripts/security_guard.py) | 硬性安全檢查腳本：封鎖敏感檔案（`local.properties`、金鑰檔、`google-services.json`、`app/release/`、`.git/`）與危險指令，並對 Release 打包、`git push` 及敏感 `adb` 指令強制要求人工確認 |
| [.agents/agy-settings.example.json](../.agents/agy-settings.example.json) | CLI 沙盒與權限規則設定範本 |

### 建議啟動方式

```bash
# 啟用終端沙盒啟動（自動套用 AGENTS.md 與 .agents/hooks.json）
agy --sandbox

# 或一併載入專案權限範本（僅影響本次工作階段）
agy --sandbox --settings .agents/agy-settings.example.json
```
