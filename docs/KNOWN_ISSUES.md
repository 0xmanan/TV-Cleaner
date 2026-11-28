# TV Cleaner — Known Issues & Limitations

1. **Physical Hardware Verification Pending**:
   - The production ADB binary protocol engine (`CNXN`, `AUTH` PKCS#1 v1.5 RSA signing, `AOSP 524-byte RSAPublicKey`, `OPEN`, `WRTE`, `CLSE`) has been fully implemented and verified via mock socket server integration tests (`AdbProtocolTest`). Physical verification requires user execution on an Android TV device.
2. **Modern Wireless Debugging Pairing Flow**:
   - Legacy RSA authentication over TCP port 5555 is fully implemented in `:core:adb`. Wireless debugging 6-digit passcode pairing UI is scheduled for M2/M5 UI expansion.
