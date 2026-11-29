# TV Cleaner — Consolidated Integration Testing Backlog

- **Document Version**: 1.0.0
- **Date**: 2026-11-28
- **Project**: TV Cleaner (`com.example.tvcleaner`)

---

## Overview
This backlog lists all hardware integration tests that require execution against physical Android TV hardware. Automated unit tests, mock socket daemon tests, and APK compilation have been completed (`BUILD SUCCESSFUL`), but live hardware mutation and ADB socket pairing are deferred pending hardware verification.

---

## 1. Milestone M1: Connectivity & Read-Only Probe Backlog

| Test ID | Scenario | Hardware Test Steps | Verification Criteria | Status |
|---|---|---|---|---|
| IT-M1-01 | Legacy ADB Auth over TCP 5555 | Connect to physical TV on port 5555 with Network Debugging ON. | TV displays RSA key authorization prompt. Accepting prompt establishes connection. | Hardware Pending |
| IT-M1-02 | Live Device `getprop` Query | Tap **Connect** in app and observe dashboard. | Real TV model (e.g. TCL, Sony, FireTV), SDK version, and fingerprint display without "Unknown". | Hardware Pending |
| IT-M1-03 | Live Package Enumeration | Execute `pm list packages` query on live TV. | App retrieves and displays live installed packages categorized into System, Third-Party, and Disabled. | Hardware Pending |

---

## 2. Milestone M2: Debloating, Backup & Recovery Backlog

| Test ID | Scenario | Hardware Test Steps | Verification Criteria | Status |
|---|---|---|---|---|
| IT-M2-01 | Pre-Mutation Room Snapshot | Select bloat package and tap **Execute Plan**. | Room database persists pre-mutation snapshot prior to sending any ADB shell command. | Hardware Pending |
| IT-M2-02 | Live Package Disable (`pm disable-user`) | Confirm plan to disable a non-protected bloat app on TV. | App executes `pm disable-user --user 0 <pkg>` and verifies package appears in `pm list packages -d`. | Hardware Pending |
| IT-M2-03 | Independent Post-State Verification | Intentionally cause query mismatch. | Engine flags error and halts transaction if post-state on TV does not match requested state. | Hardware Pending |
| IT-M2-04 | Live Snapshot Rollback | Tap **Rollback** on a saved snapshot. | App executes `pm enable <pkg>` and re-enables all previously modified packages. | Hardware Pending |

---

## 3. Milestone M3: Launcher Management & Handover Backlog

| Test ID | Scenario | Hardware Test Steps | Verification Criteria | Status |
|---|---|---|---|---|
| IT-M3-01 | Staging & Installing Custom Launcher | Tap **Install TV Home**. | Custom launcher APK is pushed to `/data/local/tmp/tvhome.apk` and installed (`pm install -r`). | Hardware Pending |
| IT-M3-02 | Setting Default Home Activity | Tap **Set as Default**. | `cmd package set-home-activity com.gathin.tvhome/.MainActivity` succeeds and TV HOME button opens TV Home. | Hardware Pending |
| IT-M3-03 | Home Guard Enforcement | Try to disable stock launcher before TV Home is active Home. | App Home Guard blocks action and throws explicit exception. | Hardware Pending |
| IT-M3-04 | Vendor Restriction Handover (TCL / CVTE) | Test handover on TCL TV / CVTE board. | App warns user about CVTE/TCL stock launcher rules and verifies Home & ADB survival after reboot. | Hardware Pending |
| IT-M3-05 | Emergency Stock Launcher Restoration | Tap **Restore Stock Launcher**. | App re-enables stock launcher (`pm enable <stockPkg>`) and resets Home activity. | Hardware Pending |
