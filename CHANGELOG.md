# Changelog

All notable changes to Kyto Mouse Pro. Newest first. The text of each GitHub Release comes from here (see `tools/release_notes.py`).

## [0.2.0] - 2026-12-19 - Kyto Mouse Pro 3

Second release. New visual identity and gaming-focused UI while retaining the existing mapping engine.

### Added
- Kyto Mouse Pro 3 app name and indigo/violet visual theme.
- Local Game Library: select installed launchable apps, persist the selection, launch games, and remove entries.
- Branded SVG logo and animated SVG previews for keymapping, macro, and mouse interactions.

### Preserved
- Existing keymapping engine, profile storage, macro engine, overlay editor, and Shizuku/Root/ADB activation paths.

### Notes
- APK is built by GitHub Actions. Actual APK size is reported by the build; no padding or artificial files are added just to inflate the download size.
- The app still needs real-device testing across supported Android versions and activation methods.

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
