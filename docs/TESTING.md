# Verification for Rubix 1.0.2

This document records the current checks and their limits. A compiled instrumentation APK is not evidence that its device tests ran.

## Current executed checks

- Core JVM tests: solver replay, physical validators, 2×2/3×3/4×4 turns, holding orientations, scan rotation recovery, and capture-plan geometry.
- Android JVM tests: classification, all 2×2–7×7 stability grids, duplicate live-capture suppression, manual editing, scan/guide navigation, virtual layer turns, sticker-based 2×2 hints, timer formatting, and complete synthetic scan-to-solved sessions.
- Release lint, R8 minification, resource shrinking, signed ARM APK and signed AAB assembly.
- Release instrumentation APK compilation, including its own R8 pass.
- APK signature, version, supported ABIs, ZIP alignment and ARM64 native-library alignment checks.

## Device test status

The preceding 1.0.1 revision ran 11 debug instrumentation tests on an Android 15 emulator. That result does not validate this revision.

For 1.0.2, the device suite was expanded to 16 tests. It now includes actual Review → Analyzing → Setup transitions for 2×2 and 4×4, virtual turn/undo at every size, on-demand hints, and 24 native detector fixtures spanning every supported grid at two brightness levels and two perspectives.

Execution of the expanded suite is pending. On this audit host, WHPX initialization failed with access denied (`80070005`). Software-acceleration attempts remained offline and did not boot. No connected physical phone was available. The test APK compiles; these 16 runtime tests have not passed on this revision.

## Reproduce

Standard checks and phone release artifacts:

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:bundleRelease
```

Debug device suite:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest -PtestAbi=x86_64
```

Optimized release device suite:

```powershell
.\gradlew.bat :app:connectedReleaseAndroidTest -PinstrumentedBuildType=release -PtestAbi=x86_64
```

For an ARM phone, omit `-PtestAbi=x86_64`. Release tests require local signing configuration. A debug installation may need removal before installing the production-signed package because the certificates differ.

## Bugs covered by this audit

- The solve coroutine lives above the Review/Analyzing switch, so changing the visible child screen does not cancel calculation.
- Capture-order colors and camera instructions both derive from the canonical URFDLB plan. Each face names the neighbor that must be above it; a geometry test verifies those directions.
- A held face does not advance automatic capture twice. Explicit Capture face remains available for intentional confirmation.
- Camera outlines use the same aspect fit as the camera preview.
- Pocket-cube hints solve the stickers even without recorded turn history.
- Changing virtual size discards the old pending animation, and inner/wide selection outlines the moving layer.
- Virtual controls scroll on shorter screens, timer scrambles survive recreation, and multi-puzzle guidance keeps the screen awake.

## Physical acceptance still required

Test complete scans and physical solves on multiple Android devices and cube manufacturers, with stickered and stickerless cubes. Include daylight, indoor light, shadow, glare, perspective, different red/orange shades, all six capture poses, permission denial, gallery orientation, background/resume, and physical execution of normal/inverse/double/wide moves. Check small-phone, tablet and enlarged-font layouts.

Synthetic fixtures establish code behavior; they do not establish real-camera accuracy or a guarantee of perfect recognition. Every returned automatic solution must replay to solved before the guide opens. 5×5–7×7 currently support capture/review/manual correction and virtual play; automatic physical-puzzle solutions remain unavailable.

## Signing

Published APK/AAB files use the Rubix production upload key from ignored local `keystore.properties`. Signing secrets are not committed. Preserve the keystore for future compatible updates.
