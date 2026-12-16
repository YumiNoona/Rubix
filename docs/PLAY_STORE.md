# Rubix Play Store package

## App identity

- App name: **Rubix**
- Package: `com.cubeguide`
- Release: `1.0.3` (`versionCode 31`)
- Minimum Android: 8.0 / API 26
- Target Android: API 36
- Category: Puzzle

## Listing copy

**Short description**

Scan, solve, practise and learn regular cubes from 2×2 through 7×7.

**Full description**

Rubix is an offline cube companion for regular 2×2 through 7×7 puzzles. Scan or enter sticker colors, review the reconstructed cube, and follow a clear animated guide when a replay-verified solver is available. Practise legal turns on a responsive 3D cube, race the timer, request hints only when needed, and build skill through Rookie, Experienced and Veteran lessons.

The app includes color correction, adjustable display colors, dark and light themes, configurable animation timing, haptics, camera controls and label-free 3D models. Camera images are processed on the device and are not uploaded.

## Upload and artwork

- Build with `:app:bundleRelease` and your signing configuration; upload `app/build/outputs/bundle/release/app-release.aab` to Google Play Console.
- Direct-install preview testing uses `dist/Rubix.apk`, an optimized build signed with a development certificate. It is not a Play Store update and cannot update the previous production installation.
- 512×512 store icon: `artwork/play-store/icon-512.png`
- 1024×500 feature graphic: `artwork/play-store/feature-graphic-1024x500.png`
- Phone screenshots: `docs/screenshots/`
- Privacy disclosure: `docs/PRIVACY.md`

Release builds require the Rubix upload key; no newly signed release bundle is distributed in this revision. Preserve the local keystore and ignored `keystore.properties`; every future update must use the same upload identity.
