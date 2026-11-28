# TV Cleaner — Feature Parity Ledger

| ID | Capability / Upstream Ref | Destination Module | Expected Behavior | Acceptance Test | Status | Evidence / Notes |
|---|---|---|---|---|---|---|
| P01 | Connection & Discovery (`tools/tv.py`) | `:core:adb` / `:app` | TLS/legacy pairing, connection UI, shell, reboot, screenshot, status | Fake transport connect & live ADB probe | IMPLEMENTED_UNVERIFIED | Socket transport, mDNS discovery, read-only probe parser |
| P02 | Profiles & Offline Analysis (`examples/`, `tools/match.py`) | `:core:catalog` / `:app` | Package profile matching, keep/disable/protected classification | Catalog parsing & matching unit test | IMPLEMENTED_UNVERIFIED | JSON model profiles loaded into Room |
| P03 | Debloat & Recovery (`disable.sh`, `recovery.py`) | `:core:operations` | Preflight check, durable journal, safe undo/rollback | Transaction & rollback unit tests | IMPLEMENTED_UNVERIFIED | Snapshot & step journaling |
| P04 | Firmware Drift Check (`tools/check.py`) | `:feature:diagnostics` | Drift report and guarded reapplication | Drift fixture comparison test | IMPLEMENTED_UNVERIFIED | Compares snapshot with live package state |
| P05 | Home Installation (`launcher/build-and-install.sh`) | `:feature:launcher` | Reproducible launcher build, guarded handover & recovery | Launcher compilation & handover test | IMPLEMENTED_UNVERIFIED | Staged APK verify and Home selection |
| P06 | Launcher Configuration (`launcher/`, `docs/switches.md`) | `:feature:launcher` | Settings editor for upstream launcher keys | Schema validation test | IMPLEMENTED_UNVERIFIED | Local preference persistence & sync |
| P07 | Themes (`themes/`, `theme.sh`) | `:feature:launcher` | Browse, preview, import, apply/reset themes | Theme archive validation test | IMPLEMENTED_UNVERIFIED | ZIP/SAF archive extraction & apply |
| P08 | Wallpapers (`wallpaper_prep.py`) | `:feature:launcher` | Photo processing, 16:9 crop, compression | Image conversion & resize test | IMPLEMENTED_UNVERIFIED | Downsample to 1280x720 JPEG |
| P09 | Add-ons & Switches (`addons/`, `manage.py`) | `:feature:launcher` | Add-on catalog & typed install/remove | Add-on manifest verification test | IMPLEMENTED_UNVERIFIED | Typed metadata and audited actions |
| P10 | Privacy Scanner (`tools/privacy.py`) | `:feature:diagnostics` | ACR/microphone/telemetry evidence report | Privacy rule matching test | IMPLEMENTED_UNVERIFIED | Static package rule evaluation |
| P11 | Network Close Check (`tools/adb-closed.py`) | `:feature:diagnostics` | Status verification & closure guidance | Closure test fixture | IMPLEMENTED_UNVERIFIED | Port probe & disconnection guidance |
| P12 | Device API Check (`tools/philips-api.py`) | `:feature:diagnostics` | Read-only check for Philips/applicable APIs | API probe unit test | IMPLEMENTED_UNVERIFIED | HTTP/TLS endpoint query |
| P13 | Benchmarks (`tools/bench.py`) | `:feature:diagnostics` | Cold start, focus motion, PSS metrics | Benchmark metric parsing test | IMPLEMENTED_UNVERIFIED | Raw sample export & percentiles |
| P14 | Traces (`tools/trace.py`, flamechart) | `:feature:diagnostics` | Perfetto trace collection & report | Trace export test | IMPLEMENTED_UNVERIFIED | Companion host workflow / export |
| P15 | Screenshot Comparison (`screendiff.py`) | `:feature:diagnostics` | Image diff, masking & export | Diff comparison test | IMPLEMENTED_UNVERIFIED | Pixel variance & masking |
| P16 | Transfer Fallback (`tools/b64push.py`) | `:core:adb` | Chunked base64 transfer with hash check | Chunked transfer test | IMPLEMENTED_UNVERIFIED | Robust fallback for large files |
| P17 | Developer Relay (`tools/relay.py`) | DEV_ONLY | Local relay documentation | Documentation review | DEV_ONLY | Documented local companion |
| P18 | Developer Build Tools | DEV_ONLY | CI/Gradle build pipeline | Gradle assemble & test | IMPLEMENTED_UNVERIFIED | Multi-module Gradle project |
| P19 | Calendar Utility (`race_calendar.py`) | `:feature:launcher` | Theme calendar data update | Calendar sync test | IMPLEMENTED_UNVERIFIED | JSON fetch / local fallback |
| P20 | Guided Onboarding & Recovery | `:app` | Step-by-step wizard & manual guides | UI walkthrough test | IMPLEMENTED_UNVERIFIED | Interactive onboarding flow |
