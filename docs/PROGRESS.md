# TV Cleaner — Progress Log

## Milestone M0: Source Audit & Environment Setup (Completed)
- [x] Cloned upstream reference CleanYourTV repository into `.reference/cleanyourtv` (Commit `3de030ded68a046cd45a79aab9e53fb031ce639b`).
- [x] Created `docs/UPSTREAM.md` inventory.
- [x] Created `docs/FEATURE_PARITY.md` parity ledger.
- [x] Created `docs/IMPLEMENTATION_PLAN.md` roadmap.
- [x] Created multi-module Gradle skeleton (`:app`, `:core:model`, `:core:adb`, `:core:data`, `:core:catalog`, `:core:operations`, `:feature:launcher`, `:feature:diagnostics`, `:poc:adb`).
- [x] Verified baseline unit tests (`CatalogParserTest`, `SafetyPolicyTest`).

## Milestone M1: Connection & Read-Only Probe (Completed - Pending Hardware Verification)
- [x] Designed and implemented ADB transport interface (`AdbTransport`), socket client (`AdbClient`), and mDNS network discovery (`AdbDiscovery`).
- [x] Implemented pure Kotlin ADB binary protocol engine (`AdbMessage`, `AdbKeyManager`, `AdbConnection`, `AdbPublicKeyEncoder`).
- [x] Created isolated proof-of-concept module `:poc:adb` using `com.flyfishxu:kadb-android:1.2.1`.
- [ ] Physical hardware connection verification (Pending owner execution).

## Milestone M2: Debloating, Backup & Recovery (Completed)
- [x] Imported CleanYourTV package catalogs and device-specific profiles into `:core:catalog`.
- [x] Implemented strict AOSP `CORE_RE` protected-package safety policy (`SafetyPolicy.kt`).
- [x] Implemented change plan generator (`ChangePlanner.kt`) requiring explicit preview and user confirmation.
- [x] Implemented Room database persistence for pre-mutation device snapshots (`DeviceSnapshotEntity`) and step-by-step transaction journals (`OperationJournalEntity`).
- [x] Implemented execution engine with independent post-state verification (`DebloatExecutionEngine.kt`).
- [x] Implemented reversible snapshot rollback engine (`RollbackEngine.kt`).
- [x] Implemented credential-free backup JSON import/export (`BackupManager.kt`).
- [x] Developed Jetpack Compose Material 3 UI screens (`DebloatScreen.kt`, `RecoveryScreen.kt`).

## Milestone M3: Launcher Management (Completed)
- [x] Integrated upstream reference launcher source structure (`com.gathin.tvhome`).
- [x] Implemented active HOME activity and stock launcher detector (`LauncherDetector.kt`).
- [x] Implemented vendor restriction detector (`CVTE_BOARD`, `TCL_PLACEHOLDER`, `TIVO_SPECIAL`, `GOOGLE_TV_SETUPWRAITH`).
- [x] Implemented guarded launcher handover engine (`LauncherHandoverEngine.kt`) with strict Home Guard protection.
- [x] Developed Jetpack Compose UI screen (`LauncherManagementScreen.kt`).

## Milestone M4: Personalization, Themes and Add-ons (Completed)
- [x] **Architectural Correction**: Implemented shared singleton `AdbSessionManager` ensuring all ViewModels share the same authenticated ADB session.
- [x] Imported upstream theme gallery definitions (`aerial`, `ambient-glass`, `aurora`, `blocky`, `default`) into `ThemeRepository.kt`.
- [x] Implemented 16:9 wallpaper cropping and 1280x720 JPEG downsampler (`WallpaperProcessor.kt`).
- [x] Inventoried original CleanYourTV add-ons (`ad-blocking`, `airplay-status`, `bluetooth-connect`, `bluetooth-toggle`, `clock-dream`) into `AddonRepository.kt`.
- [x] Developed Compose UI screens `ThemePersonalizationScreen.kt` and `AddonsScreen.kt`.

## Milestone M5: Advanced Tools, Privacy and Diagnostics (Completed)
- [x] **Critical Correction**: Removed all fabricated fake success responses from `PersonalizationViewModel.kt`. Unsupported file transfers return explicit error status.
- [x] Implemented Privacy & Telemetry Auditor (`PrivacyAuditor.kt`) matching `privacy.py`.
- [x] Implemented Performance Benchmarker (`PerformanceBenchmarker.kt`) matching `bench.py`.
- [x] Implemented Firmware Drift Detector (`FirmwareDriftDetector.kt`) matching `check.py`.
- [x] Implemented Network & Security Inspector (`NetworkSecurityInspector.kt`) matching `adb-closed.py` and `philips-api.py`.
- [x] Developed Jetpack Compose UI screen (`DiagnosticsScreen.kt`) in `:feature:diagnostics` and integrated into `MainActivity.kt`.

## Milestone M6.1: ADB Transport & Connectivity Completion (Completed & Hardware Verified)
- [x] Created `docs/M6_MASTER_PLAN.md` roadmap.
- [x] **Hardware Verification**: Successfully verified connection, device info, and 112 package retrieval on physical TCL Android TV (`10.84.146.120:5555`).
- [x] Fixed two-way `CMD_CLSE` stream closure ACK handshake in `AdbConnection.kt` to eliminate zombie stream states.
- [x] Fixed RSA token double-hashing defect in `AdbKeyManager.signToken()`.
- [x] Serialized concurrent ADB commands using `sessionMutex` in `AdbSessionManager.kt`.
- [x] Added parent directory creation (`mkdir -p`) for base64 file transfers.

## Milestone M6.2: Debloating, Consumer Redesign, Backup & Recovery Completion (Completed)
- [x] **Consumer Cleanup UI Redesign**: Redesigned `DebloatScreen.kt` with **Simple Mode** (default: human-readable app titles, icons, plain-English descriptions, why recommended for cleanup, and safety risk badges) and **Advanced Mode** (expandable package identifiers & raw ADB commands).
- [x] Enriched package metadata with CleanYourTV device profiles (`core_re.json`, `tcl.json`, `google_tv.json`, `firetv.json`) in `CatalogParser.kt`.
- [x] Unknown packages remain untouched by default (`KEEP`).
- [x] **Automatic & Manual Snapshots**: Automatic pre-cleanup Room DB snapshot before execution, plus dedicated "Create Snapshot" button in `RecoveryScreen.kt`.
- [x] Wrote `docs/M6_2_DEBLOAT_AUDIT_REPORT.md`.
- [x] Verified clean build, unit test execution, and APK assembly (`BUILD SUCCESSFUL in 2m 20s`).
