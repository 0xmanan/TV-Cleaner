# TV Cleaner — M6 Master Plan: Functional Completion, Integration, Security Hardening and Production Release

- **Document Version**: 1.0.0
- **Date**: 2026-11-28
- **Project**: TV Cleaner (`com.example.tvcleaner`)

---

## 1. Executive Summary & Objective
Milestone M6 is the final production delivery milestone for TV Cleaner. The goal is a standalone, local-first Android phone controller application providing complete functional parity with the reference CleanYourTV repository without requiring desktop computers, external ADB servers, root access, or mandatory cloud backends.

---

## 2. Sub-Milestone Execution Roadmap

```
  ┌─────────────────────────────────────────────────────────────┐
  │ M6.1 — ADB Transport & Connectivity Completion (IN PROGRESS)│
  └──────────────────────────────┬──────────────────────────────┘
                                 │
  ┌──────────────────────────────▼──────────────────────────────┐
  │ M6.2 — Debloating, Backup & Recovery Completion             │
  └──────────────────────────────┬──────────────────────────────┘
                                 │
  ┌──────────────────────────────▼──────────────────────────────┐
  │ M6.3 — Launcher Management & Handover Completion            │
  └──────────────────────────────┬──────────────────────────────┘
                                 │
  ┌──────────────────────────────▼──────────────────────────────┐
  │ M6.4 — Themes, Wallpapers & Add-ons Delivery Completion     │
  └──────────────────────────────┬──────────────────────────────┘
                                 │
  ┌──────────────────────────────▼──────────────────────────────┐
  │ M6.5 — Privacy, Performance & Diagnostics Completion        │
  └──────────────────────────────┬──────────────────────────────┘
                                 │
  ┌──────────────────────────────▼──────────────────────────────┐
  │ M6.6 — UI/UX Polish & End-to-End Integration                │
  └──────────────────────────────┬──────────────────────────────┘
                                 │
  ┌──────────────────────────────▼──────────────────────────────┐
  │ M6.7 — Physical Hardware Verification                       │
  └──────────────────────────────┬──────────────────────────────┘
                                 │
  ┌──────────────────────────────▼──────────────────────────────┐
  │ M6.8 — Production Hardening & Release Build                 │
  └─────────────────────────────────────────────────────────────┘
```

---

## 3. Sub-Milestone Breakdowns & Scope

### M6.1 — ADB Transport and Connectivity Completion (Current Focus)
- **Goal**: Eliminate empty package inventory bugs, ensure shared lifecycle-managed ADB session concurrency safety, implement ADB file push/pull helper streams, add screenshot capture bytes, and build Connection Diagnostics UI.
- **Deliverables**: `docs/M6_MASTER_PLAN.md`, `docs/M6_1_ADB_AUDIT_REPORT.md`, `ConnectionDiagnosticsScreen.kt`, updated `AdbSessionManager.kt`, updated test suite.

### M6.2 — Debloating, Backup and Recovery Completion
- **Goal**: Harden debloating pre-mutation snapshots, Room journal durability, post-state verification, and snapshot JSON export/import validation.

### M6.3 — Launcher Management Completion
- **Goal**: Build standalone launcher APK (`com.gathin.tvhome`), enforce strict Home Guard, and handle vendor-specific handover rules (TCL, CVTE, TiVo, Google TV).

### M6.4 — Themes, Wallpapers and Add-ons Completion
- **Goal**: Implement binary asset delivery pipeline for theme `config.json`, 16:9 wallpapers, and add-on APK staging/install.

### M6.5 — Privacy, Performance and Diagnostics Completion
- **Goal**: Refine telemetry audit scanner, performance benchmark engine, firmware drift detector, and network security port inspector.

### M6.6 — UI/UX and End-to-End Integration
- **Goal**: Material 3 UI design polish, onboarding wizard, unified navigation, and error handling.

### M6.7 — Physical Hardware Verification
- **Goal**: Perform supervised read-only and gated mutation testing on physical Android TV hardware.

### M6.8 — Production Hardening and Release
- **Goal**: ProGuard/R8 rules optimization, release APK signing, final audit report, and release documentation.

---

## 4. Safety & Execution Rules
1. **Local-First & Safety First**: Fail-closed policy for system UI, settings, and package installers.
2. **No Fabricated Success Responses**: Return explicit errors if ADB transport or operations fail or are unsupported.
3. **Gated Mutations**: All TV mutation commands remain blocked during read-only/diagnostic phases until explicit authorization.
