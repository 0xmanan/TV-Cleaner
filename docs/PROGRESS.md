# TV Cleaner — Progress Log

## Milestone M0: Source Audit & Environment Setup (Completed)
- [x] Cloned upstream reference CleanYourTV repository into `.reference/cleanyourtv` (Commit `3de030ded68a046cd45a79aab9e53fb031ce639b`).
- [x] Created `docs/UPSTREAM.md` inventory.
- [x] Created `docs/FEATURE_PARITY.md` parity ledger.
- [x] Created `docs/IMPLEMENTATION_PLAN.md` roadmap.
- [x] Created multi-module Gradle skeleton (`:app`, `:core:model`, `:core:adb`, `:core:data`, `:core:catalog`, `:core:operations`, `:feature:launcher`, `:feature:diagnostics`).
- [x] Configured version catalog (`gradle/libs.versions.toml`), root `build.gradle.kts`, `settings.gradle.kts`, gradle wrapper (`gradle-9.0`).
- [x] Verified baseline unit tests (`CatalogParserTest`, `SafetyPolicyTest`).

## Milestone M1: Connection & Read-Only Probe (Completed - Pending Hardware Verification)
- [x] Designed and implemented ADB transport interface (`AdbTransport`), socket client (`AdbClient`), and mDNS network discovery (`AdbDiscovery`).
- [x] Implemented pure Kotlin ADB binary protocol engine (`AdbMessage`, `AdbKeyManager`, `AdbConnection`, `AdbPublicKeyEncoder`).
- [x] Created isolated proof-of-concept module `:poc:adb` using `com.flyfishxu:kadb-android:1.2.1`.
- [x] Verified debug and release compilation for both main app and `:poc:adb`.
- [ ] Physical hardware connection verification (Pending owner execution).

## Milestone M2: Debloating, Backup & Recovery (Completed)
- [x] Imported CleanYourTV package catalogs and device-specific profiles into `:core:catalog`.
- [x] Implemented strict AOSP `CORE_RE` protected-package safety policy (`SafetyPolicy.kt`).
- [x] Implemented change plan generator (`ChangePlanner.kt`) requiring explicit preview and user confirmation.
- [x] Implemented Room database persistence for pre-mutation device snapshots (`DeviceSnapshotEntity`) and step-by-step transaction journals (`OperationJournalEntity`).
- [x] Implemented execution engine with independent post-state verification (`DebloatExecutionEngine.kt`).
- [x] Implemented reversible snapshot rollback engine (`RollbackEngine.kt`).
- [x] Implemented credential-free backup JSON import/export (`BackupManager.kt`).
- [x] Developed Jetpack Compose Material 3 UI screens (`DebloatScreen.kt`, `RecoveryScreen.kt`, `MainActivity.kt`).
- [x] Added automated unit test suite covering M2 functionality (`SafetyPolicyTest`, `ChangePlannerTest`, `BackupManagerTest`).
- [x] Verified clean build, test execution, and APK assembly (`BUILD SUCCESSFUL in 1m 14s`).
