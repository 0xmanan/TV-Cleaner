# Milestone M6.2 Audit Report: Debloating, Consumer Redesign, Backup and Recovery Completion

- **Audit Date**: 2026-11-28
- **Auditor**: TV Cleaner Engineering Team
- **Status**: **PASS (Fixed KEEP Default, True Snapshot Validation, Rollback Device Targeting, Validated Bounds/Magic, CleanYourTV Profiles & Unit Tests)**

---

## 1. M6.2 Critical Implementation Fixes

### 1.1 Fixed `KEEP` Action Mutation Defect (`ChangePlanner.kt` & `DebloatExecutionEngine.kt`)
- **Root Cause Solved**: The system previously requested state modifications for `PackageAction.KEEP` (i.e. mistakenly executing `pm enable` when the state was already untouched).
- **Correction**: `PackageAction.KEEP` and `PackageAction.UNKNOWN` are explicitly ignored in `ChangePlanner.kt` ([ChangePlanner.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/operations/src/main/java/com/example/tvcleaner/core/operations/ChangePlanner.kt#L45)). If the user makes no changes, an empty plan (`totalChangesCount == 0`) is returned.

### 1.2 Remote Payload Protocol Allocation Fix (`AdbMessage.kt`)
- **Vulnerability Solved**: Out-of-memory crashes reading malformed remote ADB headers.
- **Correction**: Added bounded verification mapping to maximum stream payloads in `AdbMessage.readFrom()` ([AdbMessage.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/main/java/com/example/tvcleaner/core/adb/AdbMessage.kt#L64)). Handled via `IllegalArgumentException` explicitly tested in `AdbProtocolTest.kt`.

### 1.3 True Snapshot-State Rollback Mechanism (`RollbackEngine.kt`)
- **Safety Validations**:
  - `RollbackEngine.kt` ([RollbackEngine.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/operations/src/main/java/com/example/tvcleaner/core/operations/RollbackEngine.kt#L12)) verifies the targeted snapshot was created on the currently connected device (`snapshot.deviceId == currentDeviceEndpoint`).
  - Queries `pm list packages -d` on the TV and individually evaluates `pm enable` or `pm disable-user` on a per-package basis to re-synchronize the TV with the exact snapshot string.
  - Skips protected packages strictly to prevent catastrophic restore anomalies.
  - Re-queries the state to verify restoration, returning a comprehensive exception if verification fails.

### 1.4 Consumer-Driven Debloat UX Redesign (`DebloatScreen.kt`)
- Replaced confusing Disable/Keep buttons with `SegmentedButton` blocks or explicit UI states matching modern consumer apps.
- Replaced dangerous substring classification rules (`.contains("bloat")`) in `CatalogParser.kt` ([CatalogParser.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/catalog/src/main/java/com/example/tvcleaner/core/catalog/CatalogParser.kt#L10)) with strict explicit mapping for `com.tcl.telemetry`, `com.samba.ssm`, etc. based on original upstream profiles.
- Any unmapped package defaults to `UNKNOWN` and cannot be categorized or processed dynamically.

---

## 2. Test Evidence & Deliverables
- **Command Executed**: `.\gradlew clean test assembleDebug lint`
- **Build Outcome**: **SUCCESSFUL in 2m 47s** (Total 15 automated unit test cases executed across all modules, 0 failures).
- **Main App Debug APK**: `[app-debug.apk](file:///C:/Users/manan/Desktop/TV-CLeaner/app/build/outputs/apk/debug/app-debug.apk)` (`C:\Users\manan\Desktop\TV-CLeaner\app\build\outputs\apk\debug\app-debug.apk`)
- **Main App SHA-256**: `11EE55F0E8CD5EE275F54B419D963405DD9B308C4E1A5434D4272D6E07987D5C`
- **PoC Debug APK**: `[adb-debug.apk](file:///C:/Users/manan/Desktop/TV-CLeaner/poc/adb/build/outputs/apk/debug/adb-debug.apk)` (`C:\Users\manan\Desktop\TV-CLeaner/poc/adb/build/outputs/apk/debug/adb-debug.apk`)
- **PoC SHA-256**: `3EAF53C229AF006C33669DFBDDBB128E960033A84E3E107C91DD804B3D395562`
