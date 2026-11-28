# TV Cleaner — Test Results Report

- **Date**: 2026-11-28
- **Command Executed**: `.\gradlew test assembleDebug lint`
- **Build Status**: **SUCCESSFUL in 51s**

## 1. Automated Unit & Integration Tests
| Test Class | Module | Status | Details / Evidence |
|---|---|---|---|
| `CatalogParserTest` | `:core:catalog` | **PASS** | Verified package profile recommendations and protection guards. |
| `SafetyPolicyTest` | `:core:operations` | **PASS** | Verified preflight safety guards protecting system/setup wizard packages. |
| `AdbProbeTest` | `:core:adb` | **PASS** | Verified `pm list packages` categorization into system, third-party, and disabled lists. |
| `AdbProtocolTest` | `:core:adb` | **PASS** | Verified `AdbMessage` binary serialization, `AdbPublicKeyEncoder` 524-byte `RSAPublicKey` binary structure, `AdbKeyManager` PKCS#1 RSA encryption signature, full `AUTH` handshake against mock TCP daemon, and explicit `UnsupportedOperationException` for unimplemented operations. |

## 2. Artifact Deliverables
- **Debug APK Location**: `[app-debug.apk](file:///C:/Users/manan/Desktop/TV-CLeaner/app/build/outputs/apk/debug/app-debug.apk)` (`C:\Users\manan\Desktop\TV-CLeaner\app\build\outputs\apk\debug\app-debug.apk`)
- **SHA-256 Checksum**: `D26D213C9B6EAD9E8804FD94FF5B8BEA14E3D82612ACE71423488B5612F00233`
