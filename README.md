# LeanTV

A lightweight Kotlin + Jetpack Compose launcher for Android TV / Google TV.

Tested on an **Android 11 (API 30) TV emulator** — the primary target device —
and on an Android 16 (API 36) TV emulator. `minSdk` is 28 (Android 9); every
newer-API call site is version-guarded.

## What's implemented

- **Home screen:** time-based greeting, live clock (updates on the minute),
  Wi-Fi/Bluetooth/HDMI/Settings shortcuts, installed-app row with real icons,
  and a 2×2 System overview.
- **App grid** built from `PackageManager` with cached off-thread icons,
  D-pad focus, one-press launch, and a focusable star to pin favourites.
  Hidden apps are excluded. Installing/removing an app while LeanTV is open
  refreshes the list automatically.
- **CPU / Memory monitors** with on-demand readings and honest "Unavailable"
  states (e.g. `/proc/stat` is denied to apps on many Android 11+ firmwares).
  No background service, no continuous polling, no fake numbers.
- **App manager** with an informational package inventory, categories,
  single-package details, Android App Info links and hide/show support.
- **Optimiser dashboard** with device info, memory, storage, CPU and links to
  the ADB maintenance guide.
- **Settings** with Home-app selection, time/temperature units, hidden-app
  management and About.
- **ADB workflow guide** documenting the safe, computer-assisted procedure from
  `plan.md`. LeanTV never disables or uninstalls packages itself.

## Visual design

Dark, low-distraction UI with soft static ambient gradient lighting,
translucent glass cards, high-contrast focus rings, accent glows and per-card
accent colors. Motion is limited to a small focus scale so navigation stays
fast on low-end TVs (including Android 11 hardware).

## Build

Requirements: JDK 17+, Android SDK platform 37 (compile) — the app itself runs
on API 28+.

```bash
export JAVA_HOME="$HOME/android-studio/jbr"
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release-unsigned.apk
./gradlew testDebugUnitTest   # unit tests
./gradlew lintDebug           # lint
```

The release build enables R8 + resource shrinking (about 2.1 MB).

**Signing:** release signing is optional. Create `keystore.properties` in the
project root (gitignored — never commit it) with `storeFile`, `storePassword`,
`keyAlias`, `keyPassword`, and the release APK will be signed. Without it,
`assembleRelease` produces an unsigned APK that cannot be installed.
Back up the keystore and passwords: app updates can only be installed over an
APK signed with the same key.

## Install on a TV

```bash
adb connect <TV_IP>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
# or the signed release APK
adb install -r app/build/outputs/apk/release/app-release-unsigned.apk
```

Then open **Settings → Apps → Default apps → Home** on the TV and select
LeanTV. Exact wording varies by manufacturer and firmware (Android 11 TVs
included).

## Notes

- `QUERY_ALL_PACKAGES` is declared because this is a launcher; it is needed to
  discover all launchable apps. (The permission exists from Android 11/API 30;
  on API 28–29 the launcher query works without it.)
- Package categories are heuristics for explanation only, never a "safe to
  remove" verdict.
- No ads, recommendations or analytics. The only network calls are the
  optional weather chip: ipwho.is (approximate location from IP) and
  Open-Meteo (conditions), cached for 15 minutes with failure backoff.
- Preferences are stored locally only; backup is disabled
  (`allowBackup="false"` + data-extraction rules), since the hidden-apps list
  is specific to one TV.
