# Rubix 1.0.5 preview

[Download Rubix.apk](https://github.com/YumiNoona/Rubix/releases/download/v1.0.5-preview.1/Rubix.apk) for Android 8+ ARM32/ARM64 phones. Download the APK, not the source ZIP or an Android App Bundle.

This APK uses R8 optimization and resource shrinking and has verified Android v2/v3 signatures. It is signed with the existing local development key. Its certificate differs from the old production APK, so Android cannot install it as an update to that app. Building an update-compatible production release requires the original production keystore; keys are not included in this repository.

If Rubix is not already installed with a different certificate, open the downloaded APK on your phone and allow installation from your chosen file manager/browser, or use:

```powershell
adb install -r Rubix.apk
```

Verify download integrity against `Rubix.apk.sha256`:

```powershell
Get-FileHash Rubix.apk -Algorithm SHA256
```

The code has passed 74 JVM tests and 20 Android 15 emulator tests. Physical camera/flash acceptance remains pending. Use **Align grid** if automatic detection misses the face, then review all stickers before solving.
