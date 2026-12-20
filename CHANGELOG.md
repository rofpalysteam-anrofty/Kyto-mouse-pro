# Changelog

All notable changes to Kyto Mouse Pro. Newest first. The text of each GitHub Release comes from here (see `tools/release_notes.py`).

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
