# TV Cleaner — Progress Log

## Milestone M0: Source Audit & Environment Setup (Completed)
- [x] Cloned upstream reference CleanYourTV repository into `.reference/cleanyourtv` (Commit `3de030ded68a046cd45a79aab9e53fb031ce639b`).
- [x] Created `docs/UPSTREAM.md` inventory.
- [x] Created `docs/FEATURE_PARITY.md` parity ledger.
- [x] Created `docs/IMPLEMENTATION_PLAN.md` roadmap.
- [x] Created multi-module Gradle skeleton (`:app`, `:core:model`, `:core:adb`, `:core:data`, `:core:catalog`, `:core:operations`, `:feature:launcher`, `:feature:diagnostics`).
- [x] Configured version catalog (`gradle/libs.versions.toml`), root `build.gradle.kts`, `settings.gradle.kts`, gradle wrapper (`gradle-9.0`).
- [x] Implemented baseline unit tests for catalog parsing (`CatalogParserTest`) and safety policy (`SafetyPolicyTest`).
- [x] Verified build success and green test suite (`BUILD SUCCESSFUL`).

## Milestone M1: Connection & Read-Only Probe (Completed - Pending Hardware Verification)
- [x] Designed and implemented ADB transport interface (`AdbTransport`), socket client (`AdbClient`), and mDNS network discovery (`AdbDiscovery`).
- [x] Implemented package list parser (`AdbProbeManager`) and unit test (`AdbProbeTest`).
- [x] Implemented Jetpack Compose Material 3 connection screen (`ConnectionScreen`) and device dashboard (`DeviceDashboardScreen`).
- [x] Assembled installable debug APK (`app/build/outputs/apk/debug/app-debug.apk`, SHA256: `4AA547E67D48FEB7DF68563FD2407E675278CD9DD800507F4165E9C0933365AE`).
- [ ] Hardware verification on physical Android phone and Google TV (Pending owner test execution).
