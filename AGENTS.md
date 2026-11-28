# TV Cleaner — project rules for Antigravity

Read `BUILD_SPEC.md` in this workspace in full before planning, coding, testing or declaring completion. It is the authoritative product and engineering specification. If you cannot read it, stop and ask for that file; do not substitute a generic app plan. Re-read the relevant sections at each milestone.

- Build a complete independent Android phone controller for CleanYourTV (https://github.com/Gathin23/cleanyourtv.git), not a UI mockup or tutorial. Pin and audit upstream first; maintain a feature parity ledger covering every capability, including developer-only and hardware-blocked workflows.
- Implement actual source, build/test it, fix failures, and produce an installable APK and reproducible release instructions. Work milestone by milestone and keep `docs/PROGRESS.md` current. Do not stop after planning or the first prototype.
- Never use a real TV for mutations without explicit owner approval of the exact operation. Fake transport first. Preserve upstream safety checks, Home guard, network and core system components. Snapshot before any write, verify results, support recovery, and fail closed when uncertain. No root, system app uninstall, or protection bypass.
- Keep the phone app local-first, open-source, free of required backend, paid API, advertising and telemetry. Reuse the TV launcher from a pinned source with license notices. Do not ship shared ADB keys or commit credentials, device identifiers or personal data.
- Verify library APIs and build dependencies against actual sources. No fabricated tests, device data or success claims; distinguish fake/emulator tests from real hardware evidence. Document blockers and continue independent work.
- Preserve existing user files, do not push remotely or publish releases without permission. At handoff include exact build/test commands, outcomes, APK path/checksum, parity ledger, limitations and any owner-only actions.

Start with M0 in `BUILD_SPEC.md`; read the current progress and parity ledger on every resumed session. The owner is a beginner in Android development, so provide short, concrete instructions for manual setup and testing.
