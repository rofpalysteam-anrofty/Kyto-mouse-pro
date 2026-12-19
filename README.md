<div align="center">

# KYTO MOUSE PRO 3

**A precision gaming companion for Android mouse and keyboard players.**

[![Build](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/actions/workflows/kyto-build.yml/badge.svg)](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/actions)
[![Release](https://img.shields.io/github/v/release/rofpalysteam-anrofty/Kyto-mouse-pro)](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases)
[![License: BSL-1.0](https://img.shields.io/badge/license-BSL--1.0-blueviolet)](LICENSE)

[Download APK](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest/download/KytoMousePro.apk) · [Bahasa Indonesia](README.id.md)

</div>

Kyto Mouse Pro 3 is an Android input-mapping companion. It lets you configure a physical mouse and keyboard to control supported games through touch mappings. Build a layout over your game, save it as a profile, and reuse or tune it whenever you play.

> **Development status:** The project is actively evolving. Automated engine tests and the Android build run in GitHub Actions. Hardware compatibility and game-specific behavior still need testing on real devices. Please share the Diagnostics report when reporting a problem.

Kyto Mouse Pro 3 is an independent project with its own visual identity and implementation. It is not affiliated with or a copy of another mapping application.

## Kyto Mouse Pro 3 visual system

<div align="center">

![Kyto Mouse Pro 3 original vector logo](assets/kyto-mouse-pro-3.svg)

![Animated key mapping concept](assets/keymap-preview.svg)

![Animated macro concept](assets/macro-preview.svg)

![Animated mouse control concept](assets/mouse-preview.svg)

</div>

The interface uses an original indigo-and-violet gaming theme, compact control panels, a dedicated bottom navigation bar, and clear status indicators. The SVG previews are lightweight vector illustrations; they are not screenshots of a running app.

## Features

| Feature | Description |
|---|---|
| Game library | Add installed apps, launch them, refresh the list, and remove saved entries |
| Keymap editor | Place and configure touch points in the overlay editor |
| Movement stick | Map four keys (such as WASD) to a virtual joystick |
| Camera / look | Use mouse movement to control the look area with adjustable X/Y sensitivity |
| Action buttons | Bind keyboard keys, mouse buttons, and wheel input to tap, hold, or toggle actions |
| Pointer mode | Show an on-screen pointer, click, and drag using a configurable key |
| Pointer appearance | Choose arrow, dot, cross, or ring, plus colour, size, and opacity |
| Macros | Create input sequences using `tap`, `swipe`, `down`, `up`, and `wait` |
| Profiles | Create, duplicate, rename, delete, export, and import mapping profiles |
| Pause control | Temporarily return mouse and keyboard input to Android |
| Settings | Tune sensitivity, pointer behavior, overlay hints, and activation options |

The existing mapping engine and profile format remain the foundation of the application. UI improvements must not silently replace or bypass that engine.

## Activation methods

Android restricts ordinary apps from reading all input devices and injecting touch events. Kyto therefore relies on a helper process started with an approved elevated-access method.

| Method | Requirements | Availability |
|---|---|---|
| Shizuku | Shizuku started for the current boot; wireless debugging can be used on Android 11+ | Integrated |
| Shizuku legacy mode | Shizuku and its shell access | Integrated |
| Root | A rooted Android device | Integrated |
| USB / computer ADB | A computer with Android Debug Bridge; repeat after reboot | Integrated |
| Wireless pairing inside Kyto | In-app wireless debugging pairing flow | Not available yet |

Use only the method supported by your device. Never share ADB pairing codes, Shizuku authorization details, or private signing keys.

## Getting started

1. Download the APK from [GitHub Releases](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases).
2. Install it on a supported Android device (Android 8.0 / API 26 or newer).
3. Open Kyto and choose **Change method**. Follow the setup instructions for Shizuku, Root, or ADB.
4. Grant **Display over other apps** permission when prompted.
5. Connect a physical mouse and keyboard using USB-OTG or a compatible hub.
6. Open the **Game** tab and add a game from the installed-app list.
7. Press **Start**, open the game, then use the notification action to open the keymap editor.
8. Place the mapping points over the game's touch controls and save the profile.
9. Tune sensitivity and pointer settings in **Settings**. Use **Pause** whenever you need to return input to Android.

Exact behavior depends on Android version, device firmware, input hardware, game design, and the selected activation method.

## Build from source

Requirements: JDK 17, Android SDK platform 34, Android build-tools 34.0.0, and Gradle 8.7.

Run the engine tests:

```sh
sh test/run.sh
```

Build a clean release APK:

```sh
gradle --no-daemon clean -PkytoVersion=0.3.0 assembleRelease
```

GitHub Actions performs the automated test, builds native input libraries for supported ABIs when the NDK is available, assembles the Android app, and publishes the APK artifact and release. Check the Actions run summary for the actual APK byte size and build result.

The project intentionally does not add meaningless padding files to inflate APK size. A universal APK can be larger because it includes native libraries for multiple CPU architectures; the final size is determined by the actual build output.

## Project structure

- `app/src/main/java/org/kyto/mouse/core` — platform-independent mapping engine and profile logic.
- `app/src/main/java/org/kyto/mouse/server` — privileged input helper.
- `app/src/main/java/org/kyto/mouse` — Android UI, overlay, activation, storage, and game library.
- `app/src/main/jniLibs` — native input libraries packaged in the APK.
- `native` — native helper source.
- `test` — automated mapping-engine tests.
- `assets` — original Kyto vector identity and animated SVG previews.

## Compatibility and safety notes

- Some games prohibit third-party input mapping. Check each game's rules before using Kyto; enforcement may include account restrictions.
- Games that detect or block injected touch events may not work.
- Shizuku, Root, and ADB have different setup and security implications. Grant access only to software you trust.
- The app requires the overlay permission for its mapping interface.
- A debug or temporary signing key may be used when no persistent release keystore is configured. Builds signed with different keys cannot update one another in place; Android may require uninstalling the previous build first. Configure a private, stable signing key for production releases.
- Back up exported profiles before major updates.

## Contributing and reporting issues

Please include your Android version, device model, activation method, connected input hardware, and the text from **Diagnostics**. Do not attach passwords, private keys, ADB pairing codes, or other credentials.

## License

Licensed under the [Boost Software License 1.0](LICENSE).
