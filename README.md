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

## Updating the TV (in-app)

Settings → **App update → Check for updates** compares the installed version
against the latest GitHub Release of this repo and can download + install it
in place — no more copying APKs to the TV.

To publish an update:

1. Bump `versionName`/`versionCode` in `app/build.gradle.kts`, build the APK
   (`./gradlew assembleDebug` — must be signed with the **same key** as the
   installed app), then publish it as a release asset:

   ```bash
   gh release create v1.1.0 --title "LeanTV 1.1.0" --notes "Release notes" \
     app/build/outputs/apk/debug/app-debug.apk#LeanTV-1.1.0.apk
   ```

   The repo must be **public** for unauthenticated in-app checks to see
   releases. Alternatively, run the Release workflow manually
   (`.github/workflows/release.yml`, workflow_dispatch) with signing
   secrets configured.
2. Sign releases with a **stable** keystore (local `keystore.properties`, or
   the `KEYSTORE_*` GitHub secrets): Android only accepts updates signed
   with the same key as the installed app. Create one once and reuse it.
3. On the TV, grant **Settings → Apps → LeanTV → Install via unknown apps**
   once; after that, updates install in two presses.

## Notes

- `QUERY_ALL_PACKAGES` is declared because this is a launcher; it is needed to
  discover all launchable apps.
- Package categories are heuristics for explanation only, never a "safe to
  remove" verdict.
- No ads, recommendations or analytics. Network is used only for weather
  (Open-Meteo), public holidays (Nager.Date) and update checks (GitHub).
