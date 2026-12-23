# Changelog

All notable changes to Kyto Mouse Pro. Newest first. The text of each GitHub Release comes from here (see `tools/release_notes.py`).

## [0.9.0] - 2026-12-23 - Floating player for Rofpalys only, with cover and song search

Not tested on a real phone by the author (see 0.6.0). The automatic build only proves that it compiles and that the helper-command tests pass.

### Changed
- **The floating player now controls Rofpalys only** (the built-in one). It no longer needs "song info" / notification access: the song, the cover and the progress come straight from Rofpalys. The notification-access service and its button in Gamespace > Music are gone.
- **The picture is the cover of the song that plays in Rofpalys** (the Rofpalys logo only while nothing plays). The round button shows the cover too. **Tap the picture: Rofpalys opens on that song** (Now Playing); with nothing playing it opens Rofpalys itself.
- The progress bar, previous / play / next and the volume buttons act on Rofpalys. Drag the progress bar to jump in the song.
- Gamespace > Music: "Open music app" is now **Open Rofpalys**, the player's state is read from the real service, and the extra media-key row was removed (the player has its own buttons). Texts about song info were dropped.
- The bottom tabs of Gamespace were given a minimum width and single-line labels, because a screenshot showed the last letter cut off ("MUSI"). This is a guess at the cause; please send a screenshot if it still happens.

### Added
- **Song search button** (magnifier) in the floating player: it opens a **small Rofpalys** over your game with a search field and a list of songs with covers. Tap a song and it plays (the other results follow it, like in the search page of Rofpalys). *Open Rofpalys* opens the full search page. Back or the X closes it.
- New icons (search, close); all new texts in six languages.

### Notes and limits
- The floating player now lives in the same process as Rofpalys, so **swiping away the Kyto / Rofpalys card also removes the floating player and the music**. To use the search, Rofpalys must have been opened once, signed in, since the app was started (the list comes from its page).
- While the search is open the little window can take the keyboard focus; a game may notice that it lost the focus until you close the search.
- The search and the cover list ask your own Rofpalys server (version 5.19 or newer); nothing goes anywhere else.

## [0.8.0] - 2026-12-23 - Rofpalys inside the app

Not tested on a real phone by the author (see 0.6.0). The automatic build only proves that it compiles and that the helper-command tests pass.

### Added
- **Rofpalys is now part of this APK** (code of the Rofpalys App for Android, 5.19.0, merged in). A third choice, **Rofpalys**, on the start screen (and an app shortcut: press and hold the icon). Its first screen is the same as in the Rofpalys app: type the address of **your** Rofpalys server once, then sign in and play. The server keeps the songs, accounts and chat; the app keeps only the address and the language (the language of Kyto is taken over when the Rofpalys screen has none yet).
- The **"now playing" notification** of Rofpalys (logo, cover, title, artist, progress, previous / play / next, also on the lock screen and for headsets), **background playback** (foreground service, wake lock, Wi-Fi lock) and pause when the headphones come out - all as in the Rofpalys app.
- It runs in its **own process and its own task** (its own card in the recent apps). So the music and the page cannot disturb the mouse mapping or Gamespace, and back / swiping away only affects the music. The "Open in the app" button of the Rofpalys web page (`rofpalys://connect?u=...`) opens this screen too.
- "Open music app" (Gamespace > Music, the K menu, the floating player, Mobile PC > Music) now opens the **built-in Rofpalys** unless you chose another player; Mobile PC > Music has a *Use Rofpalys (built in)* button. The floating music player and the Music keys work with its notification as before.
- New permission `FOREGROUND_SERVICE_MEDIA_PLAYBACK`. The app now allows `http://` server addresses (for a server on your own Wi-Fi); the usual `https://` tunnel address needs no such thing.
- All new texts in six languages.

### License note
The merged Rofpalys files are marked GPL-3.0-or-later (same author as Rofpalys); the rest of the repository stays BSL-1.0. A built APK that includes both is distributed under the terms of GPL-3.0-or-later as a whole (see README).

## [0.7.0] - 2026-12-22 - One icon, new logo, five backgrounds, exact crosshair, eight game tools

Not tested on a real phone by the author (see 0.6.0). The automatic build only proves that it compiles and that the helper-command tests pass.

### Changed
- **One launcher icon only.** The second icon "Kyto Gamespace" is gone. Press and hold the app icon to jump straight to **Gamespace** or **Mobile PC** (app shortcuts); the start screen still offers both. If the old second icon stays on your home screen, uninstall the old version first or remove it by hand.
- **New logo**: the Rofpalys vortex in game colours (gold, orange and violet on a dark violet field, with a gold-to-violet ring). It is also the themed (monochrome) icon, the notification icon and the round ball over games.
- The **crosshair** is no longer placed by "centre of its window" but by exact pixels from the corner of the real screen (also under a notch, in landscape and portrait), so it sits in the middle of the screen and does not drift. Overlays made by the app are drawn at 75 % opacity so that Android 12 and newer let your taps through to the game.

### Added
- **Five Gamespace backgrounds** (Black hole, Crimson, Cyber blue, Aurora, Nebula): the palette button at the top of Gamespace and of the start screen opens a picker with previews.
- **Crosshair position**: left panel > Crosshair > *Crosshair position*. Drag on the screen or use the arrows (1, 5 or 20 px), choose whether "middle" means the full screen or the safe area (some games draw around the notch), *Reset*, then save **for this game** or **for all games**.
- **Eight new game tools** in the Toolbox and in the right panel:
  1. **Game HUD** - a small bar on top of the game with time, battery, temperature, free RAM, network speed (and ping).
  2. **Break reminder** - tap to cycle off / 30 / 45 / 60 / 90 minutes; a note and a short vibration come every interval after the game opened.
  3. **Eye care** - a warm tint over the screen in three strengths.
  4. **Show touches** - Android's own "show taps" dots (needs the helper).
  5. **Mute media** - mutes or unmutes the music stream.
  6. **Low-latency Wi-Fi** - holds a Wi-Fi lock (low-latency mode on Android 10+). What it does depends on the phone and the router, and it only works while the screen is on.
  7. **Auto-boost** - when a game is started from Gamespace the helper first cleans RAM and switches on performance mode and do not disturb (needs the helper).
  8. **Ping meter** - every few seconds the app opens and closes a short connection to a public server (Cloudflare, `1.1.1.1:443`) and shows the time in the numbers strip and in the HUD. Nothing is sent. It is off by default and off again after the app is closed.
- New permissions: `VIBRATE` (break reminder) and `WAKE_LOCK` (Wi-Fi lock). Both are normal permissions with no dialog.
- All new texts in six languages.

## [0.6.1] - 2026-12-22 - Every text in all six languages

### Added
- Chinese, Japanese, Korean and German now cover **every** text of the app (about 380 texts and the "How to use" help), not only the new Gamespace ones. English stays the default.
- A **Language** button in Mobile PC > Settings > Theme (the start screen and Gamespace already had a globe button).
- The help text now explains Gamespace and what to do when Android sees the mouse but the helper cannot read it.

## [0.6.0] - 2026-12-22 - Gamespace, the start screen and six languages

Not tested on a real phone by the author. Everything below was written and checked by the automatic build, not by playing a game. Please say what works and what does not.

### Added
- **A start screen with two choices**: **Mobile PC** (the mouse and keyboard screen, as before) and **GameSpace**. A box lets the app open the last choice without asking; the home button in Gamespace comes back here. The app opens in **landscape** at once.
- **Gamespace** (black-hole look with the Rofpalys vortex): a lobby with your games on the left (icon, how often and when you played them), an animated black hole in the middle, a big **Start game** button on the right, tabs **Lobby / Toolbox / Music**, and a **+** button to add games (with search). Long-press a game to choose its profile or remove it. Starting a game starts the mouse mapping (switch) and the side panels (switch), then the game.
- **Toolbox**: do not disturb, block pop-ups, performance mode, screenshot, screen recording, clean RAM, lock rotation, crosshair, keep screen on, mouse mapping, side panels, floating music; brightness and volume sliders; temperature, network speed, free RAM and battery; a RAM ring you can tap to clean. Screenshot, recording, brightness, performance mode and cleaning go through the helper (Shizuku) because Android does not let normal apps do them; they depend on the phone.
- **Side panels over the game**: swipe in from the left or right edge (or hold the edge) to open a panel. Right: the numbers, the tool grid, brightness and volume, Gamespace and Back. Left: **Home / Match** pointer mode, pause, edit layout, profile, crosshair style / colour / size, edge-bar switches.
- **Floating music**: a round bubble that opens into a card with the song, picture, progress, equalizer, previous / play / next and volume. Drag it anywhere. It needs "notification access" once to see the song; without it the buttons still work.
- **Six languages**: English (default), Bahasa Indonesia, Chinese, Japanese, Korean and German. Pick one with the globe button on the start screen or in Gamespace.

### Changed
- The app's launcher icon opens the start screen. A second icon, *Kyto Gamespace*, opens Gamespace directly.

## [0.5.1] - 2026-12-21 - Mouse and keyboard found even when the helper may not read the device list

### Fixed
- **"Android sees the mouse, but the helper cannot read it ... /proc/bus/input/devices: open failed: EACCES"**: on many phones the helper (which runs through Shizuku with the rights of the `shell` user) is not allowed to read `/proc/bus/input/devices`, so it never found any device. The helper now takes the list from `getevent -p` when that file is closed, and when that does not work either it asks each `/dev/input/eventN` directly (new native function `info`). The two later ways only run again when the folder `/dev/input` changes (a device is plugged in or out), so they cost nothing while you play.
- The Game tab no longer shows a "device scan error" when a list was made another way; the line `device list: ...` says which way was used. If a device is found but cannot be opened, the reason (for example `EACCES`) is still shown next to it.
- The app now opens **in landscape** at once (it used to open in portrait first).

### Tests
- New checks with real-looking `getevent -p` output (touch screen, mouse, keyboard, system-control part, list over several lines, no `bus:` line) and with the native probe's answers.

## [0.5.0] - 2026-12-21 - Home and Match buttons, mouse and keyboard found on more phones

Still **not tested on a real phone by the author** - please send a screenshot of the Game tab (it now says why a device cannot be read) or the text of *Diagnostics* if something does not work.

### Fixed
- **The mouse and keyboard were not read at all on many phones** (Android saw them, the helper said "cannot read": no pointer control, keys and clicks did nothing). Cause: the helper only accepted devices that the kernel marks as `mouse` or `kbd`, and Android kernels usually mark neither. A mouse is now recognised by its relative X / Y movement, a keyboard by its letter keys (and by its name when the kernel tells nothing). Media-key and system-control parts of a keyboard are left alone.
- The Game tab now shows the helper's own reason below the "Android sees it" line (for example `cannot open /dev/input/event5: EACCES`), so a screenshot is enough to find the cause.
- The side menu could show the wrong mode (it read the mode while the menu itself had paused the mapping).

### Added
- **Home and Match buttons** at the top of the round button's menu. **Home** = the normal pointer (menus and lobby, a left click taps). **Match** = the pointer is removed and moving the mouse moves the screen like a finger. The lit button shows the current mode.
- Android's **own white arrow** is hidden while the mouse is taken over (best effort: it depends on the Android version; Diagnostics shows whether it worked).

### Changed
- The menu button that sends the Home key of Android is now called **Home screen**, so it cannot be mixed up with **Home** (the pointer mode).

## [0.4.0] - 2026-12-20 - Lobby and match, better device detection, key learning that works

Still **not tested on a real phone by the author** - please send the text of *Diagnostics* if something does not work.

### Fixed
- **Mouse / keyboard "not found" even though they were plugged in.** The helper used to give up quietly when it could not open a device. Now it keeps the reason (for example *EACCES* = no permission), tries again every few seconds, and only counts a device once it was really opened. Devices on unusual connections (some OTG hubs) are found too.
- The Game tab now also asks **Android itself** what is plugged in. If Android sees your mouse or keyboard but the helper cannot read it, it says so (with the device name) instead of "not found". Diagnostics lists every device, why it was ignored or why it could not be opened.
- **Learning a key** (the "press a key" step in the editor and in the key pickers) now also works through Android's own key events, so it works even when the helper cannot read the keyboard. Mouse buttons are learned the same way in the editor.

### Added
- **Lobby and match.** Mapping starts in the **lobby**: a small pointer, the mouse moves it and a left click taps. Walking (W A S D, or the keys of your joystick) or the **lobby / match key** (default F2) starts the **match**: the pointer goes away and the mouse turns the camera like a finger on the screen. The ball menu switches too. Can be turned off (*Lobby first*).
- The key labels over the game **fade away in the match** (only the ball stays); they come back in the lobby. Option to keep them.
- The **round button uses the logo of the app** (no more letter K).
- Two new components in **+ Add component**: **Keyboard key** (tap it, press e.g. N on the keyboard, it is used right away) and **Mouse button** (only the left or the right button, nothing to learn).
- **Landscape like a game booster**: the screen turns to landscape when mapping starts and goes back to your old setting when it stops (can be turned off). The ball stays inside the screen when it turns.
- Pointer: nicer look (soft shadow, outline), and it can follow the size of the screen (*Pointer size follows the screen*).

### Changed
- The helper speaks protocol 3: if an older helper is still running from before, stop it and start it again.

## [0.3.0] - 2026-12-20 - Many more controls, in-game menu, music keys

Still **not tested on a real phone by the author** - please send the text of *Diagnostics* if something does not work.

### Added
- New components in the editor (**+ Add component**): *Swipe* (a key slides a finger from A to B), *Mouse wheel* (the wheel scrolls at a spot), *Free look* (hold a key to look around with a second finger), *Skill aim* (hold a key, aim with the mouse, release to cast), *Auto tap* (taps again and again), *Action* (music, volume, Home, Back, recent apps), *Recoil control* (pulls the camera down while you fire).
- Macros: more ways to start them - press, hold, **loop**, toggle, **release**, **both** - and a **stop key** for each macro.
- **Type with the keyboard**: the keys go to the game (chat) like on a PC; ESC leaves it. Start it from the side menu or with a key of your choice.
- **In-game round K button and side menu**: switch profile, edit keymap, keymap settings (indicator colour and clearness, with preview), basic settings (sensitivity, highest mouse polling rate 125 / 250 / 500 / no limit, pointer size and style, show touch points), type with keyboard, music, **task manager** (stop a game), Back / Home / Recent apps, stop mapping.
- **Music control**: Play / pause, next, previous, volume and mute from the app, from the side menu and from keys of the keyboard while you play. Works with any player that shows a media notification, **Rofpalys included**. "Open music app" button.
- **Game tab**: add your games, a profile for each game, PLAY starts the mapping and opens the game. Shows whether a mouse and a keyboard are connected.
- Pointer: pick your own picture as the pointer, 8 colours. Keymap indicator: 8 colours and clearness.
- The app has four tabs now: Game, Keymap, Music, Settings.

### Changed
- The main screen, the editor and the overlay were rewritten.
- The helper (server) speaks protocol 2: if an older helper is still running from before, stop it and start it again.

### Known limits
- *Wireless* activation is still not available.
- Music buttons need a player with a media notification; the app cannot show the song title.
- There is no "long press" trigger group yet, and the typing mode has no key auto-repeat.

## [0.1.0] - 2026-12-19 - First build

First version. **Not yet tested on a real phone by the author** - please send the text of *Diagnostics* if something does not work.

### Added
- Maps a wired USB / OTG mouse and keyboard to touches, for games that only have touch controls.
- Layout editor that opens over the game: move-stick (WASD), look area (mouse), tap buttons (hold / tap / toggle), mouse buttons and wheel as buttons.
- Pointer mode: hold a key (Left Alt) to get a pointer that clicks on the screen.
- Pointer style (arrow, dot, cross, ring), colour, size and opacity.
- Macros: a small script (`tap`, `swipe`, `down`, `up`, `wait`) started by a key (press / hold / toggle).
- Profiles: several layouts, duplicate, rename, export / import as text.
- **Activation method** dialog: Shizuku, Shizuku (Legacy mode), Root, Cable / Computer (adb). *Wireless* is listed but not available yet.
- Two themes: Black / Red and Black / Blue.
- English and Bahasa Indonesia (follows the language of the phone).
