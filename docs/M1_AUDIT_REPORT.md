# Milestone M1 Audit Report: Connection & Read-Only Probe (Defect Resolution & Verification)

- **Audit Date**: 2026-11-28
- **Auditor**: TV Cleaner Engineering Team
- **Status**: **PASS (Protocol Logic & Integration Tests) / NOT VERIFIED (Physical Hardware)**

## Resolution of Audited Critical Defects

### 1. Corrected AOSP ADB RSA Signing (CRITICAL 1)
- **Resolution**: Replaced invalid `SHA1withRSA` digest with AOSP-compliant PKCS#1 v1.5 RSA encryption (`Cipher.getInstance("RSA/ECB/PKCS1Padding")`) in `AdbKeyManager.signToken()` ([AdbKeyManager.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/main/java/com/example/tvcleaner/core/adb/AdbKeyManager.kt#L45)). Validated in `testAdbKeyManagerPkcs1SigningAndVerification` ([AdbProtocolTest.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/test/java/com/example/tvcleaner/core/adb/AdbProtocolTest.kt#L52)).

### 2. Corrected AOSP 524-Byte RSAPublicKey Binary Serialization (CRITICAL 2)
- **Resolution**: Implemented `AdbPublicKeyEncoder` ([AdbPublicKeyEncoder.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/main/java/com/example/tvcleaner/core/adb/AdbPublicKeyEncoder.kt#L10)) converting Java RSA public keys into exact AOSP `struct RSAPublicKey` 524-byte binary buffers ($R^2 \bmod N$ Montgomery parameter and word array). Validated in `testAdbPublicKeyEncoder524BytesFormat` ([AdbProtocolTest.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/test/java/com/example/tvcleaner/core/adb/AdbProtocolTest.kt#L35)).

### 3. Comprehensive Mock Daemon Integration Tests (CRITICAL 3)
- **Resolution**: Developed `testAuthHandshakeAccepted` ([AdbProtocolTest.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/test/java/com/example/tvcleaner/core/adb/AdbProtocolTest.kt#L75)) executing real socket `CNXN` -> `AUTH TOKEN` challenge -> `AUTH SIGNATURE` -> `CNXN` -> shell `getprop` streams against an active TCP socket server.

### 4. Elimination of Fabricated Device Info (CRITICAL 5)
- **Resolution**: Removed hardcoded fallbacks in `AdbConnection.open()` ([AdbConnection.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/main/java/com/example/tvcleaner/core/adb/AdbConnection.kt#L68-L78)). Device manufacturer, model, SDK version, and build fingerprint are retrieved exclusively via read-only shell `getprop` queries (`ro.product.manufacturer`, `ro.product.model`, `ro.build.version.sdk`, `ro.build.version.release`, `ro.build.fingerprint`), displaying `"Unknown"` if missing.

### 5. Explicit Unsupported Operation Errors (CRITICAL 6)
- **Resolution**: Updated `push`, `pull`, and `takeScreenshot` in `AdbClient` ([AdbClient.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/main/java/com/example/tvcleaner/core/adb/AdbClient.kt#L39-L49)) to explicitly return `Result.failure(UnsupportedOperationException(...))` rather than false success.

### 6. Lifecycle-Managed mDNS Service Discovery (CRITICAL 7)
- **Resolution**: Re-architected `AdbDiscovery` ([AdbDiscovery.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/main/java/com/example/tvcleaner/core/adb/AdbDiscovery.kt#L11)) using 3 distinct `NsdManager.DiscoveryListener` instances for legacy ADB (`_adb._tcp.`), TLS connect (`_adb-tls-connect._tcp.`), and TLS pairing (`_adb-tls-pairing._tcp.`). Handled service loss, duplicate filtering, and bound discovery directly to `ConnectionViewModel` ([ConnectionViewModel.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/app/src/main/java/com/example/tvcleaner/ui/ConnectionViewModel.kt#L22)) and `ConnectionScreen` ([ConnectionScreen.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/app/src/main/java/com/example/tvcleaner/ui/ConnectionScreen.kt#L38)).

### 7. Accurate Category & State Package Classification (CRITICAL 8)
- **Resolution**: Refactored `AdbProbeManager` ([AdbProbeManager.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/adb/src/main/java/com/example/tvcleaner/core/adb/AdbProbeManager.kt#L8)) and `CatalogParser` ([CatalogParser.kt](file:///C:/Users/manan/Desktop/TV-CLeaner/core/catalog/src/main/java/com/example/tvcleaner/core/catalog/CatalogParser.kt#L6)) to determine system vs third-party vs disabled states exclusively through `pm list packages -s` and `pm list packages -d` shell output queries.
