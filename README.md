# Rubix

An offline Android cube companion built with Kotlin and Jetpack Compose. Scan a physical cube, review its stickers, and follow a replay-verified solution. Play with virtual cubes, time solves, and learn the basics.

## Run the app

**[Download the Android APK](https://github.com/YumiNoona/Rubix/releases/download/v1.0.5-preview.1/Rubix.apk)** — Android 8+, ARM32/ARM64 phones. This is an optimized, installable preview. Its development signing certificate differs from the previous production release, so it cannot update that installation. Use the original production key to build an update-compatible release.

The APK and [SHA-256 checksum](dist/Rubix.apk.sha256) are also available in `dist/`. See [installation notes](dist/INSTALL.md).

```powershell
adb install -r dist/Rubix.apk
```

Open the project in Android Studio with JDK 17 and Android SDK 36, or use:

```powershell
.\gradlew.bat :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The default APK supports ARM 32-bit and 64-bit Android 8+ phones. For an x86_64 emulator, add `-PtestAbi=x86_64`. The debug APK uses a development certificate; it cannot update an installation signed with a different release key.

Obsolete APK/AAB files have been replaced by the current preview APK. Build outputs are generated under `app/build/outputs/`. Production release signing uses your ignored `keystore.properties`; preserve your existing upload key. Signing keys and credentials are never committed.

## Scan to solve

1. Select **Scan puzzle**, choose the size, and read the holding instructions.
2. Allow camera access or choose **Gallery**. **Auto detect** captures a steady, detected face. The detector can recognize either the sticker grid or the outer face. If it misses both, choose **Align grid**, fit the face exactly inside the grid, then tap **Capture face**. Grid alignment also works with imported photos.
3. Capture all six faces. A 3×3 accepts any order and face rotation, identifies faces by their centers, and rejects duplicate centers. Other sizes follow the displayed capture poses.
4. Compare every sticker in review. Correct uncertain colors before continuing.
5. Match the starting position, then follow the animated guide. Pause, Previous, Next and recovery controls remain available.

Gallery import pauses the live camera. Photos are resized and oriented before analysis. Flash appears only on supported hardware; camera permissions are refreshed when returning from Android settings. Camera/gallery processing is shared across every cube size.

## Supported puzzles

| Size | Scan, review and manual editing | Automatic solution | Virtual play |
| --- | --- | --- | --- |
| 2×2 | Yes | Yes | Yes |
| 3×3 | Yes | Yes | Yes |
| 4×4 | Yes | Yes | Yes |
| 5×5–7×7 | Yes | Unavailable | Yes |

For 3×3 states within four face turns of solved, Rubix finds a shortest guide. All automatic solutions must replay to a solved state before the guide is shown. Lighting, glare, sticker shades and alignment can still require corrections. Synthetic image tests are not a replacement for testing a physical cube on a phone.

## Interface

Adaptive, viewport-filling cube and camera layouts, charcoal and white surfaces, amber accents, compact floating controls, and animated selection and theme switches. Both dark and light themes are available. Cube sticker colors remain distinct so they still match a physical puzzle. Settings include display colors, haptics, sound, animation, screen-awake behavior and virtual-cube controls.

[Dark theme](docs/screenshots/home.png) · [Light theme](docs/screenshots/home-light.png) · [Settings](docs/screenshots/settings.png) · [Puzzle sizes](docs/screenshots/puzzle-picker.png) · [Preparation](docs/screenshots/scan-prepare.png) · [Manual editor](docs/screenshots/manual.png) · [Scan](docs/screenshots/scan.png) · [Review](docs/screenshots/review.png) · [Guide](docs/screenshots/guide.png) · [Solved](docs/screenshots/solved.png) · [Virtual cube](docs/screenshots/virtual-cube.png)

## Verify

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
.\gradlew.bat :app:connectedDebugAndroidTest -PtestAbi=x86_64
```

Device tests require a booted, unlocked emulator or connected phone. See [verification details](docs/TESTING.md) for results and remaining physical checks.

## Structure

- `app/`: CameraX capture, OpenCV sampling, Compose screens, rendering and app tests.
- `core/`: Cube models, validation, orientation resolution and verified solver gates.
- `vendor/`: Required min2phase and threephase solver sources and licenses.
- `scripts/`: Release smoke test used by the GitHub Actions workflow.
- `artwork/`: Brand and Play Store source assets.
- `docs/`: Architecture, privacy, release instructions and verification records.
- `gradle/`: Gradle wrapper required to build the project.

Build output, local SDK settings, signing keys and emulator tools are ignored. Third-party notices ship with the app. See [licenses](THIRD_PARTY_NOTICES.md) and [architecture](docs/ARCHITECTURE.md).
