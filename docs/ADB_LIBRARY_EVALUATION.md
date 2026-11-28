# ADB Library Evaluation & Standalone Proof-of-Concept Report

- **Document Version**: 4.0.0
- **Date**: 2026-11-28
- **Project**: TV Cleaner (`com.example.tvcleaner`)
- **Isolated PoC Module**: `:poc:adb`
- **Audience**: Engineering Leadership & Product Owner

---

## Executive Summary

TV Cleaner is a standalone Android phone controller app designed to manage, clean, and personalize Android TV devices over the local network without root access or a desktop computer.

In accordance with user instructions, an **isolated Android application module `:poc:adb`** was created and built using the official Maven Central release artifact `com.flyfishxu:kadb-android:1.2.1`. The production application (`:app`, `:core:adb`, etc.) and its custom ADB engine remain **100% preserved and untouched**.

---

## Technical Evaluation of `com.flyfishxu:kadb-android:1.2.1`

### 1. Maven Central Artifact Resolution & Build Compatibility
- **Maven Central Coordinates**: `com.flyfishxu:kadb-android:1.2.1`
- **Official Repository**: [https://github.com/flyfishxu/Kadb](https://github.com/flyfishxu/Kadb)
- **Official Sonatype Link**: [https://central.sonatype.com/artifact/com.flyfishxu/kadb-android](https://central.sonatype.com/artifact/com.flyfishxu/kadb-android)
- **Transitive Dependencies**:
  - `spake2-android-debug:0.0.5`
  - `hiddenapibypass:4.3`
  - `documentfile:1.1.0-alpha01`
  - `bcpkix-jdk18on:1.79` / `bcprov-jdk18on:1.79`
- **Build Compatibility Status**:
  - **Debug Build (`:poc:adb:assembleDebug`)**: **PASS** (`BUILD SUCCESSFUL in 10s`)
  - **Release Build (`:poc:adb:assembleRelease`)**: **PASS** (`BUILD SUCCESSFUL in 10s`)
  - **Packaging Rule Required**: Requires `excludes += "/META-INF/versions/9/OSGI-INF/MANIFEST.MF"` in `poc/adb/build.gradle.kts` to resolve BouncyCastle duplicate OSGI manifest entries.

### 2. Verified API Capabilities in `:poc:adb`
The `:poc:adb` module implements a complete Compose Material 3 UI (`PocAdbActivity.kt` / `PocAdbViewModel.kt`) interacting with actual Kadb 1.2.1 library APIs:
- **TCP Connection**: `val kadb = Kadb(ip, port)` and `kadb.close()`
- **TLS 6-Digit Pairing**: `Kadb.pair(ip, port, pairingCode)`
- **Read-Only Shell Commands**: `kadb.shell("getprop <prop>").output`
- **Package Enumeration**: `kadb.shell("pm list packages")`, `pm list packages -s`, `pm list packages -3`

---

## Standalone Proof of Concept (`:poc:adb`) Deliverables

### 1. Generated PoC Artifacts
- **PoC Debug APK Path**: `[adb-debug.apk](file:///C:/Users/manan/Desktop/TV-CLeaner/poc/adb/build/outputs/apk/debug/adb-debug.apk)` (`C:\Users\manan\Desktop\TV-CLeaner\poc\adb\build\outputs\apk\debug\adb-debug.apk`)
  - **SHA-256 Checksum**: `3EAF53C229AF006C33669DFBDDBB128E960033A84E3E107C91DD804B3D395562`
- **PoC Release APK Path**: `[adb-release-unsigned.apk](file:///C:/Users/manan/Desktop/TV-CLeaner/poc/adb/build/outputs/apk/release/adb-release-unsigned.apk)` (`C:\Users\manan\Desktop\TV-CLeaner/poc/adb/build/outputs/apk/release/adb-release-unsigned.apk`)
  - **SHA-256 Checksum**: `958B073973EE1C3EF64A85B625EB77FB0E2B8501C317937F1B7C3AB1DB023612`

### 2. Physical TV Hardware Testing Instructions for `:poc:adb`
1. **Install PoC APK on Phone**:
   - Transfer `adb-debug.apk` from `poc/adb/build/outputs/apk/debug/` to your phone and install it.
2. **Enable Network Debugging on Android TV**:
   - On TV: **Settings > System > About > Build** (press 7 times).
   - On TV: **Developer Options > Wireless Debugging / Network Debugging**. Note TV IP and Port.
3. **Execute PoC Operations**:
   - Open **PoC ADB Controller** on your phone.
   - Enter TV IP and connect port (default `5555`). Tap **Connect**.
   - Tap **Read Info** to execute `getprop` shell queries (`ro.product.model`, `manufacturer`, `sdk`, `fingerprint`).
   - Tap **List Packages** to execute `pm list packages` shell queries and parse total, system, and third-party counts.
   - For Android 11+ Wireless Debugging TLS Pairing: Enter Pairing Port and 6-Digit Pairing Code shown on TV, then tap **Pair (TLS)**.
   - Tap **Disconnect** to close socket cleanly.

---

## Status
I have stopped development. **The existing production application (`:app`, `:core:adb`) and custom ADB engine remain 100% preserved. No migration will be performed until you explicitly approve the recommended approach.**
