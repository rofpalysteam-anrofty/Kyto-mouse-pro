<div align="center">

# KYTO MOUSE PRO 3

**Play mobile games with a mouse and keyboard, like on a PC.**

[![Build](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/actions/workflows/kyto-build.yml/badge.svg)](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/actions)
[![Release](https://img.shields.io/github/v/release/rofpalysteam-anrofty/Kyto-mouse-pro)](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest)
[![License: BSL-1.0](https://img.shields.io/badge/license-BSL--1.0-red)](LICENSE)

[Download the APK](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest/download/KytoMousePro.apk) · [Bahasa Indonesia](README.id.md)

</div>

Kyto Mouse Pro turns the keys and mouse of a wired keyboard and mouse into touches on the screen: WASD moves a virtual stick, the mouse turns the camera, mouse buttons fire, keys press the on-screen buttons. You draw the layout once over your game and keep it as a profile.

> **Status: version 0.2.0, second release.** The code is checked with automatic tests of the mapping engine and is built on GitHub, but it has **not been tried on a real phone by the author yet**. If something does not work, open *Diagnostics* in the app, copy the text and open an issue.

This is an independent, original app. It is not related to, and does not copy, any other mouse-mapping app.

## Kyto Mouse Pro 3 preview

<div align="center">

![Kyto Mouse Pro 3 logo](assets/kyto-mouse-pro-3.svg)

![Animated key mapping preview](assets/keymap-preview.svg)

![Animated macro preview](assets/macro-preview.svg)

![Animated mouse preview](assets/mouse-preview.svg)

</div>

## What it does

| | |
|---|---|
| Move stick | WASD (or any 4 keys) move a finger on the screen |
| Look | mouse movement turns the camera (adjustable sensitivity, lifts when the mouse stops) |
| Buttons | any key, mouse button (left, right, middle, side) or wheel → tap, hold or toggle |
| Pointer mode | hold a key to get a pointer, click and drag on the screen |
| Pointer style | arrow / dot / cross / ring, colour, size, opacity |
| Macros | `tap`, `swipe`, `down`, `up`, `wait` scripts on a key |
| Profiles | many layouts, duplicate, rename, export and import |
| Pause key | one key hands the mouse and keyboard back to Android |
| Themes | Black / Red and Black / Blue |

## Activation method

Android does not let a normal app read a mouse or fake touches. Kyto Mouse Pro starts a small helper (a "server") with higher rights. Choose how in the app (**Change method**):

| Method | Needs | Status |
|---|---|---|
| **Shizuku** | the free Shizuku app, started once per boot (Wireless debugging on Android 11+, no computer) | built in |
| **Shizuku (Legacy mode)** | Shizuku; starts the helper through the Shizuku shell. Try it if the normal mode does not connect | built in |
| **Root** | a rooted phone | built in |
| **Cable / Computer** | a computer with `adb`, one command after each reboot | built in |
| **Wireless** | pairing with Wireless debugging inside the app | **not available yet** |

## Install

1. Download `KytoMousePro.apk` from [Releases](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest) and install it (Android 8.0 or newer).
2. Open the app, press **Change method**, and finish the steps of the method you chose until the dot is green.
3. Allow **Display over other apps**.
4. Plug in the mouse and keyboard (OTG adapter or a USB-C hub).
5. Press **Start**, open your game, pull down the notification and press **Edit layout**. Put the buttons where they are in your game, press **Save**.
6. Press the pause key (`` ` `` by default) to give the mouse back to Android, press it again to continue.

The APK is signed with a throw-away key until the owner of the repository adds a signing key (`tools/make_keystore.py`): to update, uninstall the old version first.

## Please read

- Some online games **ban accounts** that use mouse and keyboard tools. Use this only where it is allowed. The risk is yours.
- Games that detect injected touches may ignore them.
- Not every phone allows every method. *Diagnostics* in the app shows what worked.

## Build

GitHub builds the APK on every push (`.github/workflows/kyto-build.yml`). The mapping engine is plain Java and can be tested without a phone:

```sh
sh test/run.sh
```

How it works: `app/src/main/java/org/kyto/mouse/core` (engine, no Android), `.../server` (the helper: reads `/dev/input`, injects touches), the rest is the app.

## Release 0.2.0

Second public release. Includes the Kyto Mouse Pro 3 visual identity, indigo/violet theme, and a local game library for selecting and launching installed games. The existing mapping engine and activation methods are retained.

## License

[BSL-1.0](LICENSE) (Boost Software License).
