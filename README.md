# LeanTV

A lightweight Kotlin + Jetpack Compose launcher for Android TV / Google TV.

## What's implemented

- **Home screen** matching the original concept: time-based greeting, live clock,
  Wi-Fi and Settings shortcuts, installed-app row, and a 2×2 System overview.
- **App grid** built from `PackageManager` with real app icons, D-pad focus and
  one-press launch. Favourites are pinned to the front; hidden apps are excluded.
- **CPU clock / Memory monitors** with on-demand readings (Android blocks
  system-wide CPU usage % for regular apps, so only clock speed is shown).
  No background service and no continuous polling.
- **App manager** with an informational package inventory, categories, package
  details, Android App Info links and hide/show support.
- **Optimiser dashboard** with device info, memory, storage, CPU and links to
  the ADB maintenance guide.
- **Settings** with Home-app selection, hidden-app management and About.
- **ADB workflow guide** documenting the safe, computer-assisted procedure from
  `plan.md`. LeanTV never disables or uninstalls packages itself.

## Visual design

Dark, low-distraction UI with soft ambient gradient lighting, translucent glass
cards, gradient focus borders, accent glows and per-card accent colors. Motion
is limited to a small focus scale so navigation stays fast on low-end TVs.

## Build

Requirements: Android Studio with JDK 17+, Android SDK platform 37, build-tools 37.

```bash
export JAVA_HOME="$HOME/android-studio/jbr"
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release-unsigned.apk
```

The release build enables R8 minification (about 2.4 MB).

## Install on a Google TV

```bash
adb connect <TV_IP>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then open **Settings → Apps → Default apps → Home** on the TV and select LeanTV.
Exact wording varies by manufacturer and firmware.

## Notes

- `QUERY_ALL_PACKAGES` is declared because this is a launcher; it is needed to
  discover all launchable apps.
- Package categories are heuristics for explanation only, never a "safe to
  remove" verdict.
- No ads, recommendations, analytics or network calls.
