# NoteEncryptorManager（Android）專案文件

本目錄存放 **NoteEncryptorManager** Android 專案的架構、功能、資料安全與開發維護文件，方便開發者快速理解系統設計與日常維護流程。

## 專案簡介

**NoteEncryptorManager**（應用程式顯示名稱：**密語訊息筆記簿**）是一款本地端（Offline-first，離線優先）筆記加密與雜湊（Hash）轉換管理應用程式，主要提供以下能力：

* **訊息雜湊轉換**：將使用者輸入的原文轉換為 `SHA-256` 或 `SHA-512` 雜湊值（經 URL-Safe Base64 編碼），並可快速複製或另存為筆記。
* **雜湊結果取樣**：在筆記詳細頁中針對雜湊結果設定取樣起點與長度，產生指定長度的取樣字串。
* **本地端欄位加密儲存**：透過 AndroidKeyStore（Android 金鑰存放區）與 `AES/CBC/PKCS7` 對資料庫中的敏感欄位自動加解密，所有資料僅保存於裝置本地並停用雲端備份。
* **生物辨識保護**：支援針對單筆筆記啟用密語保護，搭配系統生物辨識（指紋／臉部）或裝置鎖定憑證驗證檢視、編輯與刪除操作。

## 技術棧（Tech Stack）一覽

| 項目 | 技術／版本 | 說明 |
| :--- | :--- | :--- |
| 程式語言 | Kotlin `2.2.10` | 採用官方程式碼風格（`kotlin.code.style=official`） |
| UI 框架 | Jetpack Compose + Material 3（BOM `2025.06.00`）＋ Material 3 Adaptive `1.1.0` | 單一 Activity、宣告式介面、Edge-to-Edge、自適應導覽與平板 List-Detail 雙窗格 |
| 導覽元件 | Navigation Compose `2.9.3` + Kotlinx Serialization `1.9.0` | Type-safe（型別安全）路由導覽 |
| 依賴注入 | Hilt `2.60.1` + KSP `2.2.10-2.0.2` | 元件與 ViewModel 依賴管理 |
| 本地資料庫 | Room `2.8.3` | 啟用 `exportSchema = true`，匯出至 `app/schemas/` |
| 偏好設定 | DataStore Preferences `1.1.7` | 非同步儲存演算法與生物辨識開關設定 |
| 生物辨識 | AndroidX Biometric `1.4.0-alpha02` | 整合 `BiometricPrompt` 與裝置憑證驗證 |
| 建置工具 | Android Gradle Plugin（AGP）`9.5.2` / Java `17` | 採用 Version Catalog（[gradle/libs.versions.toml](../gradle/libs.versions.toml)） |
| 支援系統版本 | `minSdk 29` / `compileSdk 37` / `targetSdk 37` | 支援 Android 10（API 29）以上至 Android 17（API 37）裝置 |

## 文件導覽

| 編號／文件 | 說明 |
| :--- | :--- |
| [01_README.md](./01_README.md) | 專案簡介、技術棧一覽與文件總覽（本頁） |
| [02_architecture.md](./02_architecture.md) | 整體分層架構、套件目錄職責、Hilt 依賴注入與 Coroutine（協程）分派機制 |
| [03_features-and-screens.md](./03_features-and-screens.md) | 單一 Activity 自適應導覽、核心功能流程、平板雙窗格與生物辨識保護機制 |
| [04_data-and-security.md](./04_data-and-security.md) | Room 資料表結構、DataStore 設定鍵值、欄位加密機制、雜湊取樣演算法與生物辨識實作 |
| [05_development-guide.md](./05_development-guide.md) | 開發環境設定、常用 Gradle 指令、Room 升版、測試、GitHub Flow 與 KISS／SOLID 規範 |
| [06_biometric-reminder-spec.md](./06_biometric-reminder-spec.md) | 系統身份辨識提醒與狀態一致性功能規格與實作對照（已實作） |
| [07_tablet-adaptive-ui-spec.md](./07_tablet-adaptive-ui-spec.md) | 手機與平板 UI/UX 重新設計暨自適應規格書（v2.1 已完成實作） |
| [08_ui-viewmodel-review.md](./08_ui-viewmodel-review.md) | UI 元件與 ViewModel 健檢問題清單、風險分級與修復追蹤（15 / 15 已完成） |
| [AGENTS.md](../AGENTS.md) | Antigravity 專案指引、常用指令與安全紅線規範 |
