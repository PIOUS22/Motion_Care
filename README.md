# MOTION CARE

*Break the Scroll. Reclaim Your Time.*

Android digital-wellbeing app that detects short-video feeds and interrupts them with a warning or block, without blocking the rest of the host app. Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore. minSdk 26.

## Status: Stage 1 MVP (source only, not yet device-tested)

Implemented: onboarding and accessibility setup, policy engine, YouTube Shorts detector (**unverified**), warning/blocking overlay with grace period, daily allowance, temporary bypass, Strict Mode, focus timer and history, settings, local data deletion, unit tests, CI and release workflows.

Not yet implemented (Stage 2): Instagram, Facebook and TikTok detectors, schedules, statistics and weekly reports, history screen, achievements, Usage Access integration, UI/instrumented tests, light theme.

## Build

1. Open the folder in Android Studio (Koala or newer, JDK 17) and let Gradle sync.
2. If `gradlew` is missing, run `gradle wrapper --gradle-version 8.9` once (or let Android Studio use its own Gradle), then commit the wrapper files.
3. Run on a physical device (the accessibility service does not work on most emulators' Play apps).

Command line: `./gradlew testDebugUnitTest assembleDebug`

## Enable protection

Install, open MOTION CARE, tap **Open Accessibility Settings**, and enable MOTION CARE. On Android 13+ for sideloaded builds the toggle may be greyed out: open **App info > ⋮ > Allow restricted settings**, then retry.

## Verifying a detector (important)

YouTube changes its internal view IDs between versions, so `YouTubeShortsDetector.STRONG_IDS` are starting guesses. To verify:

1. Install a **debug** build, enable the service, open Shorts.
2. `adb logcat -s MotionCare` prints the view IDs seen and the detector's score.
3. Compare Shorts vs. Home/Search/regular watch screens. Put IDs that appear **only** in the Shorts player in `STRONG_IDS`.
4. Confirm normal videos, Home, Search and Subscriptions are never warned. Record results in a compatibility matrix before calling the detector supported.

## Releases

Create GitHub secrets: `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Then push a tag: `git tag v1.0.0 && git push origin v1.0.0`. The workflow builds a signed APK and AAB, adds SHA-256 checksums and publishes a GitHub Release. Never commit keystores.

## Known limitations

- Android has no universal API for short-video detection; detection is app-specific and best effort. When unsure, the app does not block.
- Only YouTube Shorts is wired up, and unverified.
- Daily usage counts time the detector confirmed a feed is on screen while the screen is on; it is not exact.
- Google Play restricts non-accessibility uses of the Accessibility API. Review the current policy before any Play submission; sideloaded APK distribution via GitHub works.
- Hardware/OEM battery optimisation may stop the service; exclude the app from battery restrictions if it stops responding.

## Architecture

`domain/` (models, PolicyEngine) · `detection/` (detector interface, registry, detectors) · `data/` (Room, DataStore, repositories) · `platform/` (accessibility service, overlay, permissions) · `ui/` (Compose) · `di/` (Hilt).
