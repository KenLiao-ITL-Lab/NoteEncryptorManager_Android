# NoteEncryptorManager (Android) — Antigravity Project Guide

## Project Overview

- **App / Package**: `com.itl.kglab.noteEncryptorManager` (`NoteEncryptorManager`)
- **Tech Stack**: Kotlin (`2.2.10`), Jetpack Compose + Material 3 + Material 3 Adaptive (`1.1.0`) / Navigation Suite, Android Gradle Plugin (`9.5.2`), KSP, Hilt, Room (`exportSchema = true`), DataStore, BiometricPrompt, Kotlinx Serialization
- **SDK & Toolchain**: `minSdk = 29`, `compileSdk = 37`, `targetSdk = 37`, Java `17`, `kotlin.code.style=official`
- **Version Catalog**: [gradle/libs.versions.toml](gradle/libs.versions.toml)
- **Project Docs**: [docs/01_README.md](docs/01_README.md)

## Architecture & Directory Map

All main source code lives under `app/src/main/java/com/itl/kglab/noteEncryptorManager/`:

- `MyApplication.kt`: Hilt application entry point.
- `data/db/`: Room `AppDatabase` (exported schemas in `app/schemas/`), `NoteInfoColumn`, `NoteInfoDao`, and partial update models (`updateInfo/`).
- `data/pref/`: `PreferencesManager` & `SettingPreferencesSerializer` (DataStore).
- `di/`: Hilt modules (`DataSourceProviderModule`, `RepositoryProviderModule`).
- `manager/`: `BiometricPromptManager` (biometric authentication wrapper).
- `repository/`: `MainRepositoryInterface` & `MainRepository`.
- `tools/`: `CryptographicUtility` (AndroidKeyStore AES/CBC/PKCS7), `HashTools`, `SettingInfo`, `SettingInputRegex`.
- `ui/`: Single-Activity Jetpack Compose UI — `adaptive/` (`AdaptiveLayoutConfig`), `screen/main/` (`MainActivity`, `ConverterScreen`, `NoteListScreen`, `SettingScreen`, `SettingModalDialog`, adaptive nav routes), `screen/detail/` (`NoteDetailPane`), `screen/editor/` (`NoteEditorScreen`, `NoteEditorModalDialog`), reusable `component/` (`ContentTextCard`, `DescInputItem`), `dialog/`, `theme/`, and `data/`.
- `viewmodel/`: Screen ViewModels & UI states (`main/` including `DetailSelectionState`, `detail/`, `editor/`).

## Common Commands

- **Debug build**: `./gradlew assembleDebug`
- **Unit tests**: `./gradlew testDebugUnitTest`
- **Android Lint**: `./gradlew lintDebug`
- **Instrumented tests** (requires emulator/device): `./gradlew connectedDebugAndroidTest`

## Coding & Domain Guidelines

1. **Git Workflow (GitHub Flow)**:
   - 嚴格遵循 **GitHub Flow**：`main` 分支應隨時保持可建置與測試通過的穩定狀態，除使用者明確指示外，不直接於 `main` 進行功能開發或重構提交。
   - 開始新任務前，先從 `main` 建立語意清楚的主題分支（`feat/<topic>`、`fix/<topic>`、`refactor/<topic>`、`docs/<topic>`）。
   - 每個 Commit 保持聚焦且通過 `./gradlew assembleDebug`、`./gradlew testDebugUnitTest` 與 `./gradlew lintDebug` 驗證；推送（`git push`）與發起 PR／合併前須經使用者確認。
2. **Software Design Principles (KISS & SOLID)**:
   - **KISS（Keep It Simple, Stupid）**：優先採用簡潔、直覺、低複雜度的設計，避免過度設計與過早抽象。
   - **SOLID**：
     - **單一職責（SRP）**：每個類別、ViewModel、Composable 與工具函式僅承擔單一明確職責，避免將資料存取、業務邏輯與 UI 繪製混雜。
     - **開放封閉（OCP）**：透過介面、不可變組態與可組合元件擴充新行為，而非反覆修改既有核心流程。
     - **里氏替換（LSP）**：所有實作與測試替身（Fake）須完整遵守介面契約與預期行為。
     - **介面隔離（ISP）**：介面與 Composable 參數保持精簡，只傳遞元件真正需要的狀態與回呼，避免肥大介面或傳入整個 ViewModel 至純 UI 子元件。
     - **依賴反轉（DIP）**：高層模組（ViewModel、UI）依賴抽象介面（如 `MainRepositoryInterface`、`CoroutineDispatcher`）並由 Hilt 注入。
3. **Documentation Update Policy**:
   - **調整尚未結束前，不主動更新文件**：於功能開發、重構或 UI/UX 調整尚未定案前，不需要主動修改 `docs/` 或 `README.md` 等專案文件；一律待開發者明確要求時才進行文件更新與同步。
4. **Cryptography & Auth Safety**: Treat `tools/CryptographicUtility.kt`, `tools/HashTools.kt`, `manager/BiometricPromptManager.kt`, and `android:allowBackup="false"` in `AndroidManifest.xml` as security-critical. Do not weaken encryption parameters, disable biometric checks, or log plaintext note contents/keys.
5. **Room Database Changes**: Whenever modifying Room entities or `AppDatabase`, increment the database version, provide proper migrations, and preserve `exportSchema = true` schemas under `app/schemas/`.
6. **Dependencies**: Add or update dependencies in `gradle/libs.versions.toml` instead of hardcoding versions in `app/build.gradle.kts`.
7. **Testing**: Prefer adding JUnit tests under `app/src/test/` for repository, ViewModel, regex, and utility changes, and run `./gradlew testDebugUnitTest` to verify.

## Security & Sensitive Resource Rules

Hard enforcement is also configured via `.agents/hooks.json` (`PreToolUse`). In addition, follow these rules proactively:

- **Do NOT read, edit, print, or exfiltrate sensitive files**:
  - `local.properties`, `.env`, `.env.*`
  - Keystore / certificate / signing files: `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `keystore.properties`, `signing.properties`
  - `google-services.json`
  - Release build artifacts & mappings: `app/release/`
  - `.git/` internal metadata
- **Do NOT run destructive or signing commands**:
  - `rm -rf`, `sudo`, `git push --force`, `git reset --hard`, `git clean -fd`, `keytool`, `jarsigner`, `apksigner`
- **Always ask for explicit confirmation before**:
  - Release builds or publishing (`./gradlew assembleRelease`, `./gradlew bundleRelease`, `./gradlew publish*`)
  - `git push`
  - Device-modifying or data-extracting `adb` commands (`adb uninstall`, `adb pull`, `adb root`, `adb shell pm clear`)
