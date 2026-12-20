# Aura Home

A real Android home screen launcher for Esli's Samsung Galaxy A15 (Android 14, One UI 6), built with Kotlin and Jetpack Compose. It gives the phone an iPhone-like home screen and adds tools that work without root.

- Package: `com.esli.aurahome`
- Version: `1.2.0`
- minSdk 26, targetSdk 34
- Repository: <https://github.com/masterkeyzesli-webdeveloper/aura-home>
- **Download APK:** [app-debug.apk](https://github.com/masterkeyzesli-webdeveloper/aura-home/releases/latest/download/app-debug.apk) (debug-signed, installable)
- All downloads: [Releases](https://github.com/masterkeyzesli-webdeveloper/aura-home/releases) and [Actions artifacts](https://github.com/masterkeyzesli-webdeveloper/aura-home/actions/workflows/android.yml)
- Release APK: built by GitHub Actions and attached to the release (debug-signed)
- Local prebuilt APK (in `apk/`): `AuraHome-v1.2.0-debug.apk`

## Install on the Galaxy A15

1. On the phone, open the [direct APK download link](https://github.com/masterkeyzesli-webdeveloper/aura-home/releases/latest/download/app-debug.apk), or open the [latest release](https://github.com/masterkeyzesli-webdeveloper/aura-home/releases/latest) and tap the APK file under **Assets**. You can also go to **Actions → Build Android APK → latest run → Artifacts** and download `AuraHome-debug-apk` (unzip it first).
2. Copy the APK to the phone, or download it directly on the phone. Open it in **My Files** or **Chrome**.
3. If Android asks, allow **Install unknown apps** for the app you are using to open the APK, then tap **Install**.
4. Open **Aura Home** from the app list. It opens once as a normal app so you can finish setup.
5. In **Settings**, tap **Choose** next to **Default Home app**. Select **Aura Home**.
   - If the button does not open the right screen, go to **Settings → Apps → Choose default apps (or Default apps) → Home app → Aura Home**.
6. Press **Home**. Aura Home is now the home screen.
7. Optional, in **Settings**:
   - **Notification badges → Allow**: opens **Notification access**. Turn on **Aura Home**. Icon badges then show active notification counts.
   - **Weather → Allow**: allow **Location** (approximate is enough). The widget shows current conditions from Open-Meteo.
   - **Display controls → Allow**: turns on **Modify system settings** so the Control Center brightness slider and auto-rotate tile can change the phone.
   - Pick **Theme (Auto / Light / Dark)**, **Backdrop (System / Aura)**, **°C / °F**, **Clock (Auto / 12h / 24h)**, and turn the **Clock + Weather widget** or **badges** on or off.
   - In **Dock**, pick any installed app for Phone, Messages, Browser and Camera. Pick **Default** to use the phone's own app again.

You can open **Settings** at any time in two ways: swipe down from the top edge, open **Control Center**, and tap **Settings**; or swipe to the last page (**App Library**) and tap the **Settings** button at the top.

## What is inside

- **Home screen**: 4-column app grid, original squircle icons, page dots, iOS-style labels and status bar (time left, signal + battery right), notification count badges, and a frosted dock with Phone, Messages, Browser and Camera slots. You can change the app in each dock slot in **Settings → Dock**.
- **Real launcher**: `MainActivity` has the `HOME` + `DEFAULT` intent filter, so Android can select it as the default Home app. It also has a `LAUNCHER` entry for first-time setup.
- **Wallpaper backdrop**: window-level cross-window blur on Android 12+ (including Android 14) blurs the real wallpaper behind a transparent window. If the phone has blur turned off (for example in battery saver), Aura shows a tinted backdrop. **Settings → Backdrop → Aura** switches to an original soft gradient backdrop that always looks frosted and works without wallpaper access.
- **Clock + Weather widget**: live clock and date, real weather from [Open-Meteo](https://open-meteo.com/) using coarse location. Shows a clear setup hint when Location is off, keeps the last forecast offline, and never shows fake readings. Weather data by Open-Meteo.com (CC BY 4.0).
- **Settings**: a glass sheet that covers every real feature: default Home app, notification badges, weather, display controls, Theme (Auto / Light / Dark), Backdrop (System / Aura), Temperature (°C / °F), Clock (Auto / 12h / 24h), show or hide the Clock + Weather widget, show or hide icon badges, and pick the dock apps. Open it from Control Center or from the App Library page.
- **Control Center**: swipe down from the top edge of the home screen. Includes Wi-Fi (opens Android's Wi-Fi panel), Bluetooth (opens the phone's Bluetooth settings page), flashlight (real torch API, no camera permission), auto-rotate, system brightness slider, Settings, and System Settings. Tap outside, tap **Done**, or swipe up on the handle to close.
- **App Library**: the last page of the pager. Apps are grouped into Communication, Social, Photos & Media, Games, Productivity, Utilities and Other.
- **Search**: tap the Search pill above the dock. A real text field (system keyboard) does fuzzy search: exact names, prefixes, substrings, initials like `gp`, and in-order letters like `yt`. The most-used apps appear first when the field is empty.
- **Animations**: spring press scale on icons, spring page snap, animated Control Center / search / settings panels, a scale-up app launch from icon bounds, and a subtle spring settle when returning home.
- **Auto dark/light**: follows the phone by default; can be forced to Light or Dark in Settings.
- **Live app list**: installing, removing or updating an app refreshes the grid without restarting Aura.

## Honest notes

- **No root, no fake features.** Wi-Fi and Bluetooth cannot be switched silently by normal apps on Android 14, so those tiles open the real Android panels. Flashlight, brightness, auto-rotate, badges and weather use their real APIs. Every setup item shows its true status and opens the proper settings page.
- **Blur depends on the phone.** Android's cross-window blur is enabled by the device maker and turned off in battery saver. If blur is not active on the A15, choose **Aura** under **Settings → Backdrop** for a soft gradient that always works.
- **Signal bars** use the phone's cached signal strength with the normal `READ_BASIC_PHONE_STATE` permission. If the phone does not report it, the bars are shown dimmed instead of inventing a signal.
- **Icons**: all interface and dock icons are drawn with Compose Canvas for this project. No Apple assets are copied or included. Aura is not affiliated with Apple or Samsung.
- **Build verification**: `./gradlew assembleDebug` passed locally for v1.2.0. The GitHub Actions workflow [Build Android APK](https://github.com/masterkeyzesli-webdeveloper/aura-home/actions/workflows/android.yml) builds the APK on GitHub and attaches it to the release. The app was **not** run on a physical Galaxy A15 here, so on-phone layout, blur support and permission flows still need a quick check by Esli.

## Build from source

Requirements: JDK 17 and Android SDK platform 34 with build-tools 34.0.0.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

The included GitHub Actions workflow (`.github/workflows/android.yml`) builds on every push and pull request, uploads the APK as an artifact, and attaches it to a GitHub Release when a `v*` tag is pushed.

## Source map

| Path | Purpose |
| --- | --- |
| `app/src/main/AndroidManifest.xml` | HOME launcher filter, permissions, app queries, badge listener service |
| `MainActivity.kt` | Transparent window, wallpaper flag, hidden system status bar |
| `AuraRoot.kt` | State wiring, window blur, overlays, permission launchers, back handling |
| `LauncherViewModel.kt` | App list, usage counts, weather refresh |
| `data/` | App models, installed-app loader, dock resolution, preferences |
| `system/` | Launch intents, brightness/rotation/Wi-Fi helpers, torch controller |
| `notifications/NotificationBadgeService.kt` | Per-app badge counts from Notification access |
| `weather/Weather.kt` | Open-Meteo client, location, cache, formatting |
| `ui/` | Home, App Library, dock, widget, Control Center, search, settings sheet, icons |
| `util/` | Fuzzy search and App Library categories |
