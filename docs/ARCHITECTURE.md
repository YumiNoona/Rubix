# Architecture

## Modules

`core` contains Android-independent cube geometry, physical validation, scan orientation recovery, and solver adapters. The pinned min2phase and threephase sources in `vendor/` are required build inputs. `PuzzleSolverGate` replays returned moves and rejects solutions that do not solve the supplied stickers.

`app` contains CameraX capture, OpenCV sampling, Compose navigation, local preferences, rendering and app tests. There is no remote solver or image upload.

## Capture pipeline

`CameraPreview` binds a back-camera preview and throttled RGBA analysis to the screen lifecycle. Frames are rotated using CameraX metadata; analysis closes every ImageProxy. Disposal unbinds only its own use cases and clears pending callbacks.

`FaceDetector` offers two sampling geometries. Automatic detection finds a convex quadrilateral and warps it to a square. Explicit grid alignment samples the central square at 70% of the image's shorter edge without requiring an outer contour. Both paths sample sticker interiors in LAB/HSV, reject dark regions, and reduce glare using saturation-filtered medians. Automatic mode also checks uniform squares for internal seams.

`FaceScanner` is the shared camera/gallery interface for every cube size. The drawn grid and sampling coordinates use the same aspect-fit mapping. Automatic capture requires stable samples over at least 850 ms and suppresses the face just captured. Grid alignment requires an explicit tap; arbitrary centered content cannot be automatically committed by that mode. Photo import disposes the live camera, uses bounded image decoding with EXIF orientation, and processes a private bitmap copy off the main thread. Returning from device settings refreshes camera permission.

3×3 captures are labeled by their centers, reject duplicate centers, and use all six observed centers as classification anchors. Balanced assignment fixes the color totals; confidence warnings remain available for human review. Face-image rotation recovery checks physical validity before offering a guide. Other sizes follow their canonical capture plans and matching classifiers.

## Navigation and editing

`CubeViewModel` owns the 3×3 scan, review, background solve, holding setup, confirmed guide state and saved state. Generation tokens discard stale solver results after navigation. Canceling the color editor restores both the pre-edit stickers and their confidence warnings. Manual entry from Home always starts a 3×3; its puzzle menu switches size explicitly.

`MultiPuzzleSession` owns the 2×2 and 4×4–7×7 sessions. Its calculation coroutine lives above the Review/Analyzing branch, preserving work across that transition. Only 2×2 and 4×4 have automatic solvers in this flow. Larger sizes support capture, review and virtual play.

Process recreation restores confirmed 3×3 review/guide data. Incomplete scan sessions return to the picker; multi-puzzle sessions are currently in-memory.

## Presentation

`RubixDesign` defines warm charcoal/ivory surfaces, amber accents, typography and shared controls independently of physical sticker colors. `CubeApp` owns the screen shell and Practice–Solve–Learn dock. Dark and light choices are persisted. Scrollable screens keep controls reachable on smaller devices.

`VirtualCubeView` is the shared renderer for all regular cube sizes; `rendering/CubeView` adapts 3×3 states to it. The rendered turn is a preview; the confirmed state advances through explicit guide progress. Preferences control display colors, haptics, touch sounds, camera motion and animation timing.

## Verification

See [TESTING.md](TESTING.md) for executed checks and remaining physical-camera acceptance. Test fixtures validate code behavior under controlled geometry and lighting; they cannot establish real-world scan accuracy.
