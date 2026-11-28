# TV Cleaner — Implementation Plan

## Architecture & Modules
- `:app` — Jetpack Compose Material 3 UI, ViewModels, navigation, onboarding, dashboard.
- `:core:model` — Immutable data models, error types, parity definitions.
- `:core:adb` — ADB transport implementation (TLS pairing/connection, shell commands, file transfer, fallback chunking).
- `:core:data` — Room database (Devices, Snapshots, PackageStates, Operations, Benchmarks), DataStore preferences.
- `:core:catalog` — Upstream profile parsing (JSON model matching, keep/disable/protected classification, safety policy rules).
- `:core:operations` — Safety policy coordinator, transaction journal, dry-run change planner, rollback executor.
- `:feature:launcher` — TV launcher handover, theme manager, wallpaper processing, add-on management, settings.
- `:feature:diagnostics` — Privacy scanner, firmware drift check, network close check, Philips API probe, benchmark collection, screenshot diff.

## Milestones
- **M0**: Workspace audit, upstream pin (`3de030ded68a046cd45a79aab9e53fb031ce639b`), parity ledger, multi-module Gradle skeleton, baseline unit tests.
- **M1**: ADB transport layer (`AdbTransport`), discovery (mDNS/manual), TLS/legacy auth, connection UI, read-only system probe (`pm list packages`, `getprop`).
- **M2**: Profile catalog engine, safety policy enforcement, immutable change planner, durable Room snapshots & journal, undo/rollback mechanism.
- **M3**: Launcher integration & build pipeline, guarded handover transaction, Home selection & verification, fallback and update flow.
- **M4**: Personalization & add-ons (theme manager, 16:9 photo wallpaper processor, switch settings, add-on manager).
- **M5**: Advanced tools (privacy evidence scanner, firmware drift, remote D-pad/keys, closed check, Philips API probe, benchmark engine, screendiff).
- **M6**: Product hardening, M3 Material UI polish, onboarding wizard, instrumented UI tests, release build & signing instructions, release documentation.
