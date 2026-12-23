<div align="center">

# KYTO MOUSE PRO

**Play mobile games with a mouse and keyboard, like on a PC.**

[![Build](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/actions/workflows/kyto-build.yml/badge.svg)](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/actions)
[![Release](https://img.shields.io/github/v/release/rofpalysteam-anrofty/Kyto-mouse-pro)](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest)
[![License: BSL-1.0](https://img.shields.io/badge/license-BSL--1.0-red)](LICENSE)

[Download the APK](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest/download/KytoMousePro.apk) · [Bahasa Indonesia](README.id.md)

</div>

Kyto Mouse Pro turns the keys and mouse of a wired keyboard and mouse into touches on the screen: WASD moves a virtual stick, the mouse turns the camera, mouse buttons fire, keys press the on-screen buttons. You draw the layout once over your game and keep it as a profile.

> **Status: version 0.5.0.** The code is checked with automatic tests of the mapping engine and is built on GitHub, but it has **not been tried on a real phone by the author yet**. If something does not work, open *Diagnostics* in the app, copy the text and open an issue.

This is an independent, original app. It is not related to, and does not copy, any other mouse-mapping app.

## What it does

| | |
|---|---|
| Tap | any key, mouse button (left, right, middle, side) or wheel → tap, hold or toggle |
| Swipe | a key slides a finger from A to B (you drag both ends in the editor) |
| Mouse wheel | the wheel scrolls at a spot (zoom, lists), can be reversed |
| Joystick | WASD (or any 4 keys) move a finger on the screen |
| FPS view | mouse movement turns the camera (adjustable sensitivity, lifts when the mouse stops) |
| Free look | hold a key: a second finger looks around while the normal camera waits |
| Skill aim | hold a key, aim with the mouse inside a circle, release to cast |
| Auto tap | taps again and again while the key is held (or toggled) |
| Action | a key for play / pause, next, previous, volume, mute, Home, Back, recent apps |
| Recoil control | pulls the camera down (and sideways) while you fire |
| Macros | `tap`, `swipe`, `down`, `up`, `wait` scripts; start on press, hold, loop, toggle, release or both; stop key |
| Type with the keyboard | keys go to the game for chat; ESC leaves |
| Home / Match buttons | the round button's menu has **Home** (normal pointer) and **Match** (no pointer, the mouse moves the screen) |
| Lobby and match | starts in the **lobby** (a small pointer, click = tap); W A S D or the lobby / match key (F2) start the **match**: the pointer goes away, the mouse turns the camera, the key labels fade out and only the round logo button stays |
| Pointer | hold a key for a pointer during the match; arrow / dot / cross / ring / your own picture, follows the screen size |
| In-game menu | the round **K** button: profile, keymap, settings, typing, music, task manager, system keys |
| Game library | add your games, a profile for each, PLAY starts everything |
| Music | a floating Rofpalys player (cover, progress, buttons, song search) over the game; media keys for any player |
| Settings | highest mouse polling rate (125 / 250 / 500 / no limit), show touch points, indicator colour, pointer size |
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
5. Add your game in the **Game** tab and press **Play** (or press **Start** and open the game yourself). Tap the round **K** button over the game, choose **Edit keymap**, press **+ Add component** and put the buttons where they are in your game, press **Save**.
6. Press the pause key (`` ` `` by default) to give the mouse back to Android, press it again to continue.

The APK is signed with a throw-away key until the owner of the repository adds a signing key (`tools/make_keystore.py`): to update, uninstall the old version first.

## Music

**Rofpalys is built in.** Pick **Rofpalys** on the start screen (or press and hold the app icon > Rofpalys). On its first screen type the address of your own Rofpalys server (the phone that runs `rofpalys web --tunnel`), sign in as in the Rofpalys app, and play. It has the same notification as the Rofpalys app (cover, progress, previous / play / next, also on the lock screen) and keeps playing when you leave it. It runs in its own process and its own card in the recent apps, so the music does not touch the mouse mapping; swiping that card away (or Kyto) ends the music. The Rofpalys web page's "Open in the app" button (`rofpalys://connect?...`) opens it too. Because it shows the Rofpalys of **your** server, the songs, accounts and chat stay on your server; this app keeps only the server address and the language.

The **floating player** (Gamespace > Music, or its tile) controls the built-in Rofpalys only: its picture is the cover of the song that plays (tap it to open the song in Rofpalys), it has a progress bar, previous / play / next, volume and a **search button** that opens a small Rofpalys over the game - type, tap a song, it plays. It needs no notification access. It lives in the Rofpalys process, so swiping the Rofpalys / Kyto card away also closes it.

The **K** menu (and Mobile PC > Music) send the media keys that headphones send, so the song that is playing answers: [Rofpalys](https://github.com/rofpalysteam-anrofty/Rofpalys-App) (the built-in one, or the separate app with its media notification, version 5.19 and newer) or any other player. Keys such as F7 - F12 can be bound to play / pause, next, previous and volume while you play. 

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

## License

[BSL-1.0](LICENSE) (Boost Software License). The Rofpalys part (`RofpalysActivity`, `RofpalysPlayback`, `assets/rofpalys`) comes from the [Rofpalys App](https://github.com/rofpalysteam-anrofty/Rofpalys-App) of the same author and is marked GPL-3.0-or-later in its files (text in [`LICENSES/GPL-3.0-or-later.txt`](LICENSES/GPL-3.0-or-later.txt)); a built APK that includes it is therefore distributed under the terms of the GPL-3.0-or-later as a whole.
