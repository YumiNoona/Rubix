# Verification — Rubix 1.0.4

Executed on 17–18 December 2026 with JDK 17, Android SDK 36 and an Android 15 x86_64 emulator.

## Checks

- Core JVM tests: 31 passed, including cube geometry, physical validators, shortest near-solved 3×3 guides, solver replay, scan orientation and holding/capture plans.
- App JVM tests: 43 passed, including classification, stability, duplicate capture suppression, manual editing, confidence restoration, guide progression, virtual turns and timer formatting.
- Device suite: 20 passed, including native OpenCV fixtures for every supported grid, lighting/perspective variations, automatic detection of borderless grids from 2×2 to 7×7 including a uniform green face with lighter gaps, explicit grid alignment, native pixels through a verified 3×3 solution, out-of-order capture counter updates, 2×2/4×4 Review → Analyzing → Setup → Guide, and virtual turn/undo for every size.
- Debug Android lint: no errors. Existing dependency-update, launcher-asset and style warnings remain.
- Default debug APK: ARM 32-bit and ARM64. Emulator tests use a separate x86_64 build. R8 optimization and unsigned release APK assembly also passed.

## Interactive checks

The signed, optimized ARM64/ARM32 APK was installed on the Android 15 emulator with ARM64 translation. The live CameraX preview opened and analyzed frames. The Android photo picker imported a generated uniform green face without an outer border; automatic detection recognized all nine stickers without manual alignment. Six generated photos of a 3×3 with one right-face turn were imported through the Android photo picker, in a different order from the cube model. Auto detect accepted every face, the counter progressed from zero to six, all 54 sticker colors matched, and Review reported Ready to solve with nine of every color. The solver produced a replay-verified single counter-clockwise right turn, and guide autoplay reached Cube solved with Verified status. Home in both themes, the puzzle picker, the scanner, virtual play and learning were visually inspected on a 411dp-wide emulator.

With host GPU acceleration and system animations enabled, a six-second Home animation sample rendered 361 frames, with 7 janky frames (1.94%) as reported by Android gfxinfo. Frame timing depends on the device and graphics configuration.

These are controlled image fixtures and emulator checks. No physical camera, hardware flash or physical execution of a solution has been verified on this host.

## Reproduce

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
.\gradlew.bat :app:connectedDebugAndroidTest -PtestAbi=x86_64
```

The emulator must be fully booted and its user unlocked before invoking device tests. For a connected ARM phone, omit `-PtestAbi=x86_64`. Reports are generated in `core/build/reports/tests`, `app/build/reports/tests`, `app/build/reports/androidTests` and `app/build/reports/lint-results-debug.html`.

## Remaining acceptance

Complete scans and physical solves still need verification on multiple phones and cube brands. Include stickered/stickerless cubes, daylight, indoor lighting, shadow, glare, red/orange shades, device rotation, all capture poses, permission denial/regrant, gallery EXIF orientation, background/resume and enlarged fonts. Align grid requires the face to match the central guide exactly; imported photos must be centered accordingly.

Incomplete scans and multi-puzzle sessions do not survive process death. Confirmed 3×3 review/guide data is saved. 5×5–7×7 offer capture, review, manual correction and virtual play; automatic physical solving remains unavailable.

## Release status

The published `dist/Rubix.apk` is an R8-optimized release build signed with the existing local development certificate. Android's APK verifier confirms valid v2/v3 signatures. It includes ARM32 and ARM64 native libraries. Native image tests and UI tests ran on the debug x86_64 build; the optimized ARM package also passed the interactive emulator checks above. No physical phone was available.

The original production certificate was compared with the preview certificate and they differ. No production signing key is configured on this host, so this preview cannot update the old production installation or serve as a Play Store update. Preserve the original upload keystore for future production releases. No signing keys or credentials are committed.
