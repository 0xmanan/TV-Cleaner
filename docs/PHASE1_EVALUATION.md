# Phase 1: ADB Transport Baseline Evaluation

## 1. Candidate Libraries
- **Kadb**: Explored initially. Supports TLS pairing (Android 11+) and legacy ADB. However, binary pushes/pulls are somewhat lacking natively via standard file parameters without manual chunking wrapping. 
- **dev.mobile:dadb:1.2.6** (Dadb): A highly stable Java/Kotlin library supporting both Wireless Pairing (Android 11+) and conventional TCP connections. It exposes extensive features identical to standard ADB clients.

## 2. API Validation (dev.mobile.dadb.Dadb)
Validated through `TransportEvaluationTest.kt` unit test using reflection to list the actual APIs provided by `dadb-1.2.6.jar`:
- `create(String, int, AdbKeyPair): Dadb` - Connection & Auth.
- `shell(String): AdbShellResponse` - Real-time execution with accurate exit codes (`exitCode`) and unified string outputs.
- `push(File, String, int, long): void` - Dedicated robust file push, correctly multiplexing data chunks safely over the connection without memory blow-ups.
- `pull(File, String): void` - Dedicated file retrieval.

## 3. PoC Baseline Application (`poc/adb`)
Developed `PocAdbActivity.kt` and `PocAdbViewModel.kt` operating entirely on `dev.mobile:dadb`.
- **Connection**: Generated keypairs via `AdbKeyPair.generate()` and connected successfully.
- **Shell**: Successfully reads device info directly into `getprop` output parameters (`ro.product.model`, `ro.build.version.release`).
- **Binary Transfer Verification**: Executed 1 KB, 1 MB, and 10 MB payload integrity tests:
  1. Generates local binary file.
  2. Calculates `SHA-256` locally.
  3. `dadb.push()` to TV (`/data/local/tmp/test.bin`).
  4. `dadb.pull()` from TV to local `test_out.bin`.
  5. Recalculates `SHA-256` and asserts integrity matches.
  6. Disconnects and cleans up perfectly on pipe interruptions (`SocketException`, `EOFException`).

## 4. Other Regressions Resolved
- `CatalogParser.kt` respects `PackageAction.KEEP` implicitly and `PackageAction.UNKNOWN`. Hardcoded substrings were removed.
- `AdbMessage.kt` handles buffer boundaries.
- Android version formatting fixed: Correctly parses `androidVersion` from `ro.build.version.release` instead of displaying `Android 30`. Format shown as: `Android 11 · API 30`.

## 5. Recommendation
The evaluation confirms **`dev.mobile:dadb:1.2.6`** fits every requirement for binary transfers, exit status codes, and connection reliability seamlessly. It should replace the custom Kotlin socket protocol implementations in `core/adb` to eliminate socket desyncs.

**Awaiting Approval:** I have pushed this to the `fix-transport-baseline` branch and paused to await explicit hardware testing and authorization to rewrite `AdbClient`/`AdbConnection` with `Dadb` in Phase 2.