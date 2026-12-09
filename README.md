# NoteEncryptorManager（密語訊息筆記簿）

**NoteEncryptorManager** 是一款離線優先（Offline-first）的 Android 筆記加密與雜湊轉換管理應用程式，採用 Kotlin、Jetpack Compose（Material 3）、Hilt、Room 與 AndroidKeyStore 建置。

## 主要功能

* **訊息雜湊轉換**：將輸入原文轉換為 `SHA-256` 或 `SHA-512`（URL-Safe Base64 編碼），支援快速複製或另存為筆記。
* **雜湊結果循環取樣**：在筆記詳細頁中針對雜湊結果設定起始索引與長度，產生指定長度的取樣字串並自動儲存。
* **本地端欄位加密儲存**：透過 `AndroidKeyStore` 與 `AES/CBC/PKCS7Padding` 自動加解密資料庫敏感欄位，且停用 Android Auto Backup（`android:allowBackup="false"`），確保資料僅存於裝置本地。
* **生物辨識保護與狀態一致性**：支援針對單筆筆記啟用密語保護，搭配系統 `BiometricPrompt`／裝置憑證驗證檢視、編輯與刪除操作，並於系統移除生物辨識時自動同步關閉與提醒。

## 技術棧摘要

* **語言與 UI**：Kotlin `2.2.10`、Jetpack Compose + Material 3（BOM `2025.06.00`）、Material 3 Adaptive `1.1.0` + Navigation Suite（單一 Activity、自適應導覽與平板 List-Detail 雙窗格）、Navigation Compose `2.9.3`
* **架構與資料**：MVVM + Repository、Hilt `2.60.1`、Room `2.8.3`（`exportSchema = true`）、DataStore Preferences `1.1.7`
* **安全與驗證**：AndroidKeyStore（`AES/CBC/PKCS7Padding`）、AndroidX Biometric `1.4.0-alpha02`
* **建置與 SDK**：AGP `9.5.2`、Gradle `9.7.1`、Java `17`、`minSdk 29` / `compileSdk 37` / `targetSdk 37`

## 快速開始

```bash
# 建置 Debug APK
./gradlew assembleDebug

# 執行本機 JUnit 單元測試
./gradlew testDebugUnitTest

# 執行 Android Lint 靜態檢查
./gradlew lintDebug

# 執行儀器測試（需連接實機或模擬器）
./gradlew connectedDebugAndroidTest
```

## 專案文件導覽

完整架構、功能、資料安全與維護指南請參閱 [docs/01_README.md](./docs/01_README.md)：

* [01 - 專案文件總覽](./docs/01_README.md)
* [02 - 系統架構與模組設計](./docs/02_architecture.md)
* [03 - 核心功能與畫面流程](./docs/03_features-and-screens.md)
* [04 - 資料結構與安全設計](./docs/04_data-and-security.md)
* [05 - 開發與維護指南](./docs/05_development-guide.md)
* [06 - 系統身份辨識提醒功能規格](./docs/06_biometric-reminder-spec.md)
* [07 - 手機與平板 UI/UX 重新設計暨自適應規格](./docs/07_tablet-adaptive-ui-spec.md)
* [08 - UI 與 ViewModel 健檢問題清單](./docs/08_ui-viewmodel-review.md)
* [Antigravity 專案指引](./AGENTS.md)

## 授權條款

本專案採用 [MIT License](./LICENSE)。
