# LeanTV --- Product & Development Plan

**Project:** LeanTV\
**Product:** Lightweight Android TV / Google TV launcher with a
companion system-optimisation and debloating tool\
**Initial target:** One test television, followed by broader Android TV
compatibility\
**Status:** Planning / MVP definition

------------------------------------------------------------------------

## 1. Product vision

LeanTV aims to make Android TV simpler, faster to navigate, and easier
to maintain.

It combines:

1.  **LeanTV Launcher** --- a clean, remote-friendly home screen with
    quick access to installed apps and essential settings.
2.  **LeanTV Optimiser** --- a system dashboard that reports device
    resources, audits installed packages, and guides users through safe
    maintenance actions.
3.  **ADB maintenance workflow** --- an optional computer-assisted
    workflow for package operations that ordinary Android applications
    are not permitted to perform themselves.

The product must not promise that it can freely kill Android system
processes or remove every preinstalled app. Android permissions,
firmware restrictions, device-owner status, and root access determine
what can actually be changed.

## 2. Product goals

-   Provide a fast, uncluttered home screen.
-   Work reliably with a TV remote and D-pad.
-   Discover and launch installed applications.
-   Allow users to pin favourites and customise the home screen.
-   Show useful system information without running a heavy background
    service.
-   Identify installed packages and explain their likely purpose.
-   Offer safe, reversible package-management workflows where the device
    permits them.
-   Keep essential TV functions working, including Wi-Fi, Bluetooth,
    HDMI/CEC, audio, updates, and remote-control services.

## 3. Non-goals for the first release

-   Replacing Android or modifying the TV firmware.
-   Rooting the television.
-   Automatically killing processes on a schedule.
-   Removing packages based only on their names.
-   Guaranteeing lower RAM usage or faster performance on every device.
-   Supporting every Android TV manufacturer before testing on real
    hardware.
-   Running a persistent background service solely to display resource
    statistics.

## 4. Target users and devices

### Initial target

-   Android TV / Google TV.
-   One physical test television.
-   ADB debugging available for development and troubleshooting.
-   Android Studio development environment.
-   Kotlin-based Android application.

### Compatibility strategy

Record the following for every test device:

-   Manufacturer and exact model.
-   Android version and API level.
-   Build number / firmware version.
-   Available RAM and storage.
-   CPU / chipset, if known.
-   Whether the device supports ADB.
-   Whether the device is rooted or managed as a device owner.
-   Whether LeanTV can be selected as the default Home app.

Do not assume that package names or debloating recommendations are
interchangeable between manufacturers or firmware versions.

## 5. Core features

### 5.1 Launcher

**MVP** - Home screen with a lightweight dark theme. - Installed
application grid. - App icons and labels. - Launch apps using
remote-control input. - D-pad focus indication and predictable focus
order. - Clock and date. - Settings shortcut. - App list refresh. - Home
intent support so the user can select LeanTV as the default launcher
where supported.

**Later** - Favourites and pinned apps. - Hide apps from the home screen
without uninstalling them. - Custom wallpaper and accent colour. -
Recently opened apps, if reliable and privacy-conscious. - Configurable
tile size and grid layout. - Optional quick settings shortcuts. -
Multiple launcher profiles.

### 5.2 Optimiser dashboard

**MVP** - Device model, Android version and build information. - Memory
information using supported Android APIs. - Storage totals and available
space. - Installed app inventory. - Clear distinction between
user-installed and preinstalled/system packages where possible. - Links
to Android's own app-info and storage settings.

**Later** - Usage insights, only after the user grants the relevant
Usage Access permission. - Historical resource snapshots, stored locally
and collected sparingly. - Package change history. - Exportable
diagnostic report. - Device-specific optimisation guidance.

### 5.3 Package / debloat manager

The app should classify packages into understandable groups:

-   User-installed apps.
-   Manufacturer apps.
-   Google / Android platform apps.
-   Essential or potentially critical system components.
-   Unknown packages requiring investigation.

For each package, show: - App label and package ID. - Whether it is a
system or user app. - Version, where available. - Installed size, where
available. - Whether it is enabled. - Whether it appears to be
launchable. - Available actions and why an action is unavailable.

**Supported actions depend on the device:** - Open Android App Info. -
Launch the app, if it has a launchable activity. - Hide from LeanTV's
own app grid. - Open system settings for supported disable / uninstall
actions. - Use a separate, authenticated ADB workflow for package
disable or uninstall-for-user operations where supported. - Restore a
package that LeanTV previously disabled, when the relevant method is
available.

Never label an app "safe to remove" solely from its name. Require
device-specific review and provide a warning, confirmation, and recovery
instructions.

### 5.4 ADB companion workflow

ADB is a development and maintenance channel, not a privilege
automatically inherited by the installed launcher.

For the initial release: - Connect a computer to the TV using ADB. -
Confirm the target device identity before running commands. - Export the
package inventory. - Review proposed changes. - Require explicit
confirmation for each change or clearly itemised batch. - Save the exact
commands and results in a change log. - Provide restore commands where
supported. - Reboot and test essential functions after changes.

Do not embed ADB credentials, assume a fixed device IP, or execute
destructive commands automatically.

## 6. Technical architecture

### Recommended stack

  -----------------------------------------------------------------------
  Area                                Choice
  ----------------------------------- -----------------------------------
  Language                            Kotlin

  IDE                                 Android Studio

  UI                                  Jetpack Compose for TV

  Architecture                        MVVM with repository layer

  Local preferences                   DataStore

  Local structured data               Room, if history or inventory
                                      caching requires it

  App inventory                       PackageManager

  Memory data                         ActivityManager / supported system
                                      APIs

  Storage data                        StorageStats or supported
                                      filesystem APIs, subject to access

  App usage                           UsageStatsManager, only with
                                      user-granted access

  Package operations                  Android-supported settings intents
                                      and separate ADB workflow

  Testing                             Unit tests, Compose UI tests, and
                                      physical TV testing
  -----------------------------------------------------------------------

Use the current stable Android Gradle Plugin, Kotlin, Compose and
AndroidX TV libraries when creating the project. Confirm compatible
versions in Android Studio rather than copying stale version numbers
into the project.

### Suggested package structure

``` text
com.leantv
├── MainActivity.kt
├── launcher/
│   ├── HomeScreen.kt
│   ├── AppGrid.kt
│   ├── AppTile.kt
│   ├── LauncherViewModel.kt
│   └── AppRepository.kt
├── optimiser/
│   ├── OptimiserScreen.kt
│   ├── SystemMonitor.kt
│   ├── DeviceInfoRepository.kt
│   └── OptimiserViewModel.kt
├── apps/
│   ├── InstalledApp.kt
│   ├── PackageInventoryRepository.kt
│   ├── PackageDetailsScreen.kt
│   └── PackageCategory.kt
├── adb/
│   ├── AdbWorkflowGuide.kt
│   ├── PackageChangeRecord.kt
│   └── RecoveryInstructions.kt
├── settings/
│   ├── SettingsScreen.kt
│   └── PreferencesRepository.kt
├── navigation/
└── ui/
    ├── theme/
    └── components/
```

Keep device-specific operations behind interfaces so that unsupported
capabilities can be reported cleanly rather than crashing the UI.

## 7. Android permissions and platform constraints

-   Declare only permissions required by implemented features.
-   Android package visibility rules apply. `QUERY_ALL_PACKAGES` is
    restricted by Google Play policy; request broad visibility only when
    justified and permitted by the intended distribution channel. Prefer
    targeted `<queries>` declarations when practical.
-   Usage Access is a special user-granted setting, not an ordinary
    runtime permission.
-   A normal third-party app cannot freely terminate other apps or
    system processes.
-   A normal app cannot silently disable or uninstall arbitrary system
    packages.
-   ADB access on the TV does not give the installed app ADB privileges.
-   Device-owner APIs require provisioning as a managed device and are
    not a general workaround for consumer TVs.
-   Root-only capabilities must be treated as optional and out of scope
    for the MVP.
-   Default launcher selection and Home intent behaviour can vary by
    manufacturer and firmware.

Verify all permissions and API behaviour against the actual target
Android version.

## 8. UX and design principles

-   Dark, low-distraction interface.
-   Large readable typography and app tiles.
-   High-contrast focus state.
-   Full D-pad and select/back navigation.
-   No touch-only controls.
-   Minimal animations and no autoplay video.
-   No ads, recommendation feed, or unnecessary network calls in the
    MVP.
-   Clear confirmation before changing packages.
-   Explain risks in plain language.
-   Make the default action safe and reversible wherever possible.
-   Do not show misleading "boost", "clean RAM", or guaranteed speed
    claims.

## 9. Development phases

### Phase 0 --- Device discovery and feasibility

Tasks: 1. Record TV make, model, Android version, build number, RAM and
storage. 2. Enable Developer Options and ADB debugging. 3. Connect from
the development computer. 4. Capture device properties and installed
package inventory. 5. Verify Home-app selection behaviour. 6. Identify
manufacturer-specific restrictions. 7. Create a device test baseline
before modifying anything.

**Deliverable:** Device profile and compatibility notes.

### Phase 1 --- Launcher MVP

Tasks: 1. Create the Android Studio Kotlin project. 2. Add TV launcher
manifest declarations and app icon. 3. Build the Compose for TV home
screen. 4. Query visible launchable apps. 5. Display app icons and
labels. 6. Implement D-pad navigation and app launching. 7. Add clock,
date and Settings shortcut. 8. Test LeanTV as the selected Home app. 9.
Measure startup time and basic memory footprint.

**Deliverable:** Installable launcher APK.

### Phase 2 --- System dashboard

Tasks: 1. Add device information screen. 2. Add memory and storage
reporting. 3. Add package inventory screen. 4. Clearly mark unavailable
metrics. 5. Add links to Android system settings. 6. Avoid continuous
polling; refresh on demand or at sensible intervals.

**Deliverable:** Launcher with read-only optimiser dashboard.

### Phase 3 --- Safe package management

Tasks: 1. Add package detail pages. 2. Add app hiding within LeanTV. 3.
Add supported links to Android App Info. 4. Design package risk
categories and review rules. 5. Implement a separate ADB workflow for
development/testing. 6. Record package changes and restoration
information. 7. Test rollback and recovery on the target TV.

**Deliverable:** Auditable package-management workflow.

### Phase 4 --- Performance, reliability and customisation

Tasks: 1. Profile cold start and navigation. 2. Reduce unnecessary
allocations and recompositions. 3. Test low-memory conditions. 4. Add
favourites and home-screen customisation. 5. Add accessibility and
focus-navigation checks. 6. Test sleep/wake, reboot, network changes and
app returns. 7. Document supported devices and limitations.

**Deliverable:** Release candidate.

### Phase 5 --- Distribution and maintenance

Tasks: 1. Choose private APK distribution or Google Play. 2. Review
Google Play policy for package visibility and device-management
features. 3. Sign release builds securely. 4. Prepare privacy policy and
permission explanations. 5. Set up crash reporting only if needed and
with appropriate disclosure. 6. Maintain a device compatibility matrix.
7. Test each release on physical hardware.

**Deliverable:** Versioned release and maintenance process.

## 10. Test plan

Test at minimum:

-   First install and first launch.
-   Set LeanTV as default Home app.
-   Reboot and return to Home.
-   Navigate every screen using only a remote.
-   Launch and return from common streaming apps.
-   Handle apps with missing icons or labels.
-   Handle package inventory errors and restricted packages.
-   TV sleep and wake.
-   Wi-Fi disconnect and reconnect.
-   Bluetooth remote reconnection.
-   Low available storage.
-   Low-memory conditions.
-   System update and launcher update.
-   Recovery after a package is disabled.
-   Verify that essential services still work after every ADB change.

Maintain a known-good package baseline and recovery procedure for each
test device.

## 11. Performance and acceptance criteria

The MVP is ready for wider testing when:

-   The launcher starts reliably on the target TV.
-   All visible launchable apps can be opened.
-   All primary actions are usable with the remote.
-   Focus never becomes lost during normal navigation.
-   No persistent monitoring service is required for basic operation.
-   System metrics are clearly labelled with their source and
    limitations.
-   Package actions require informed user confirmation.
-   Every package change is recorded.
-   Recovery instructions are available.
-   No essential TV feature is broken by the tested workflow.

Record actual performance measurements on hardware. Do not set or
advertise numerical speed improvements before collecting repeatable
measurements.

## 12. Initial ADB discovery commands

Run these from the development computer after enabling ADB debugging and
authorising the computer on the TV:

``` bash
adb devices

adb shell getprop ro.product.manufacturer
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell getprop ro.build.fingerprint

adb shell cat /proc/meminfo

adb shell pm list packages -3
adb shell pm list packages -s
```

Save the outputs securely for the device profile. Package lists can
contain device-specific information; do not publish them without
reviewing them.

Do not run bulk `pm disable-user`, `pm uninstall`, or process-killing
commands as an initial optimisation step. First identify each package,
its purpose, dependencies, and recovery path.

## 13. Immediate next steps

1.  Confirm the exact TV manufacturer and model.
2.  Capture the Android version, API level, build fingerprint and RAM.
3.  Install Android Studio and create a Kotlin project.
4.  Build the launcher home screen before adding optimiser features.
5.  Test Home selection and D-pad navigation on the physical TV.
6.  Add read-only system information.
7.  Build and test the ADB package audit and recovery workflow.

------------------------------------------------------------------------

## Product principle

**LeanTV should remove clutter without removing functionality.**

The launcher should remain lightweight, the optimiser should be
transparent about what Android allows, and every advanced system change
should be deliberate, documented and recoverable.
