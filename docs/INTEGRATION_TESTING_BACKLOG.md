# TV Cleaner — Comprehensive Source-Level Implementation & Integration Backlog

- **Document Version**: 2.0.0
- **Date**: 2026-11-28
- **Project**: TV Cleaner (`com.example.tvcleaner`)

---

## Overview
This document specifies the complete, source-level implementation and hardware integration backlog for all TV Cleaner modules (`:core:adb`, `:core:catalog`, `:core:data`, `:core:operations`, `:feature:launcher`, `:feature:diagnostics`). It records technical debt, transport limitations, protocol edge cases, and hardware verification steps.

---

## 1. Core ADB Transport & Socket Engine (`:core:adb`)

| Defect / Backlog ID | Component | Technical Specification | Current Status | Target Resolution |
|---|---|---|---|---|
| IMPL-ADB-01 | ADB File Transfer (`SYNC` Protocol) | Implement `AdbSyncClient` with `SEND`, `RECV`, `DATA`, and `STAT` binary packets over open ADB streams to support pushing theme `config.json`, wallpapers, and APKs without shell `base64` dependencies. | `UnsupportedOperationException` returned | Milestone M6 |
| IMPL-ADB-02 | TLS Wireless Debugging (Android 11+) | Integrate `kadb-android` / `libadb-android` mDNS TLS pairing (6-digit PIN over mDNS service `_adb-tls-pairing._tcp`) from `:poc:adb` into production `:core:adb`. | Isolated in `:poc:adb` | Milestone M6 |
| IMPL-ADB-03 | Legacy RSA Auth Reconnection | Persist RSA keypairs securely in Android Keystore / EncryptedSharedPreferences and handle `AUTH_SIGNATURE` challenge retry on socket reconnect. | AOSP PKCS#1 v1.5 implemented, Keystore persistence pending | Milestone M6 |
| IMPL-ADB-04 | Command Timeout & Stream Multiplexing | Serialize ADB stream commands over shared `AdbSessionManager` connection to prevent socket read collisions during concurrent queries. | Serialized via `AdbSessionManager` | Completed |

---

## 2. Package Catalog & Probe Engine (`:core:catalog` & `:core:adb`)

| Defect / Backlog ID | Component | Technical Specification | Current Status | Target Resolution |
|---|---|---|---|---|
| IMPL-CAT-01 | Empty Package Inventory Handling | Handle edge cases where `pm list packages` returns empty/partial strings or requires user authorization; propagate explicit error rather than empty successful list. | Handled in `AdbSessionManager` | Completed |
| IMPL-CAT-02 | Custom Vendor Profile Rules | Expand `CatalogParser` rules for HiSense (VIDAA/Android TV), Sony Bravia, and Amazon FireTV OEM package classification. | Reference catalogs imported | Milestone M6 |

---

## 3. Debloating & Recovery Engine (`:core:operations` & `:core:data`)

| Defect / Backlog ID | Component | Technical Specification | Current Status | Target Resolution |
|---|---|---|---|---|
| IMPL-OPS-01 | Pre-Flight Room Snapshot Verification | Ensure pre-mutation snapshot is fully committed to Room DB (`TvCleanerDatabase`) before issuing `pm disable-user`. | Verified in unit test | Completed |
| IMPL-OPS-02 | Post-State Independent Query | Execute `pm list packages -d` after disable operation to verify package state actually changed on TV. | Implemented in `DebloatExecutionEngine` | Completed |
| IMPL-OPS-03 | Reversible Snapshot Rollback | Restore exact disabled package state from Room snapshot via `pm enable`. | Implemented in `RollbackEngine` | Completed |

---

## 4. Launcher Management & Handover (`:feature:launcher`)

| Defect / Backlog ID | Component | Technical Specification | Current Status | Target Resolution |
|---|---|---|---|---|
| IMPL-LCH-01 | Upstream TV Launcher Standalone APK | Build upstream reference launcher (`.reference/cleanyourtv/launcher`) as standalone TV APK artifact (`com.gathin.tvhome`). | Source integrated in `:feature:launcher` | Milestone M6 |
| IMPL-LCH-02 | Home Guard Enforcement | Refuse to disable stock launcher unless `com.gathin.tvhome` is independently verified as active Home activity via `cmd package resolve-activity`. | Enforced in `LauncherHandoverEngine` | Completed |
| IMPL-LCH-03 | Vendor Restriction Rules | Apply specific handover sequences for CVTE boards (`com.cvte.*`), TCL, TiVo, and Google TV `setupwraith`. | Implemented in `LauncherDetector` | Completed |

---

## 5. Themes, Personalization & Add-ons (`:feature:launcher`)

| Defect / Backlog ID | Component | Technical Specification | Current Status | Target Resolution |
|---|---|---|---|---|
| IMPL-PER-01 | Theme Payload Delivery | Deliver `config.json` to `/sdcard/Android/data/com.gathin.tvhome/files/config.json`. Return explicit error if ADB SYNC push is unsupported. | Explicit error handling added | Completed |
| IMPL-PER-02 | 16:9 Wallpaper Downsampling | Crop user/collection images to 16:9 aspect ratio (1280x720 JPEG) in `WallpaperProcessor.kt`. | Implemented & tested | Completed |
| IMPL-PER-03 | Add-on APK Staging & Installation | Inventory CleanYourTV add-ons (`ad-blocking`, `airplay-status`, `bluetooth-connect`, `bluetooth-toggle`, `clock-dream`), stage APKs, and execute `pm install -r`. | Catalog & ViewModel implemented | Completed |

---

## 6. Advanced Diagnostics & Security (`:feature:diagnostics`)

| Defect / Backlog ID | Component | Technical Specification | Current Status | Target Resolution |
|---|---|---|---|---|
| IMPL-DIA-01 | Privacy & Telemetry Audit | Scan installed packages against known telemetry patterns (`privacy.py`) and compute privacy risk score. | Implemented in `PrivacyAuditor` | Completed |
| IMPL-DIA-02 | Performance Benchmarking | Query CPU frequency, memory, storage, boot duration, and uptime (`bench.py`). | Implemented in `PerformanceBenchmarker` | Completed |
| IMPL-DIA-03 | Firmware Drift Detection | Compare build props (`ro.build.display.id`, `fingerprint`) against baseline snapshot (`check.py`). | Implemented in `FirmwareDriftDetector` | Completed |
| IMPL-DIA-04 | Network & ADB Security Inspector | Inspect open ports, TCP 5555 exposure warnings (`adb-closed.py`), and Philips API probe. | Implemented in `NetworkSecurityInspector` | Completed |
