# TV Cleaner — Known Issues & Limitations

1. **Physical Hardware Verification Pending**:
   - The production ADB binary protocol engine (`CNXN`, `AUTH` PKCS#1 v1.5 RSA signing, `AOSP 524-byte RSAPublicKey`, `OPEN`, `WRTE`, `CLSE`) and M2 Debloating & Recovery Engine have been fully implemented and verified via automated test suites (`AdbProtocolTest`, `ChangePlannerTest`, `BackupManagerTest`). Physical mutation testing on real hardware requires user authorization after hardware verification.
2. **Modern Wireless Debugging Pairing UI Integration**:
   - Legacy RSA authentication over TCP port 5555 is fully implemented in `:core:adb`. Wireless debugging 6-digit passcode pairing UI is available in the isolated `:poc:adb` module and will be integrated into the main production transport in Milestone M5.
