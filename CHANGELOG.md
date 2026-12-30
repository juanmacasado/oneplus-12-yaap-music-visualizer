# Changelog

Notable changes to OnePlus Music Visualizer, called YAAP Music Visualizer up to 0.4.0-beta.3. Versions follow [Semantic Versioning](https://semver.org/); release notes for each tag are in [docs/releases](docs/releases).

## Unreleased

## 0.5.0-beta.4 – 2026-12-30

### Changed

- The module uses the modern libxposed API 101 instead of the legacy Xposed API 82. It needs a framework that supports it, such as Vector 2.1 or later.
- The scope is fixed to System UI, the only app the module works in.
- The description in the Xposed manager is translated to Spanish.

## 0.5.0-beta.3 – 2026-12-30

### Added

- **OnePlus 13T**, **OnePlus Nord 6** and the `guacamoleg` variant of the **OnePlus 7 Pro 5G** are recognized. Nobody has tested them yet.

### Fixed

- **Prefer player audio session** no longer stays with the sound of the whole phone after a song that starts in silence.
- Nothing stays registered in SystemUI if the module cannot start.

### Changed

- The README says that only the listed phones are supported.

## 0.5.0-beta.2 – 2026-12-30

### Changed

- **LineageOS and the ROMs based on it are now one family**, recognized by the mark that LineageOS leaves in the system instead of by the name of each ROM. Other ROMs based on LineageOS work without a new version of the module. The app still names the ROM and says when nobody has tested it.
- All listed phones are recognized with every supported ROM, on Android 15 to 17.
- The documentation states that ColorOS and OxygenOS are not supported.

## 0.5.0-beta.1 – 2026-12-30

### Added

- **More phones.** The module, now called **OnePlus Music Visualizer**, also recognizes OnePlus phones with a fingerprint sensor under the screen running **LineageOS** (Android 15 to 17), **Infinity-X** (Android 17) or YAAP. Only the OnePlus 12 with YAAP and the OnePlus 7 with Infinity-X are tested; on the others the app says that nobody has tried it yet.
- **OnePlus 7** support comes from LineageOS Music Visualizer 0.1.0-beta.1, which this version replaces. On ROMs that draw their own lock screen artwork, such as Infinity-X, the effects go over it.
- The app shows the phone and the ROM next to its version, and the diagnostic includes the build flavor.

### Changed

- "Whenever music plays" vibration now follows the players chosen in **Show for**.

### Fixed

- The bars no longer stay off when a song starts with more than six seconds of silence.
- After an audio error, the bars come back by themselves instead of waiting for the next lock screen event.
- The bars of the previous time no longer show for a moment when the effects come back.

## 0.4.0-beta.3 – 2026-12-30

### Fixed

- The clear area around the fingerprint sensor now has the size of its icon, without an empty ring around it.

## 0.4.0-beta.2 – 2026-12-28

### Added

- **Smooth transitions.** Artwork and Pulse fade in when they appear and out when the music stops. Between two songs, the new artwork fades in over the previous one and the bars blend to the new color. PIN, fingerprint, unlocking and quick settings still hide everything at once.
- **Pulse preview** in the settings, drawn by the same code as the lock screen and moved by a made-up spectrum.
- **Color picker** for the custom color, with hue, saturation and brightness. Picking a color also selects the custom color mode.
- **Show for:** choose the players the effects appear for. It replaces "Show only for Poweramp"; if that was on, Poweramp stays the only chosen player. The list needs no permission.
- **Restore recommended look**, which keeps the effects on or off and your players.
- **Spanish** translation. Android's per-app language setting lets you choose between English and Spanish.

## 0.4.0-beta.1 – 2026-12-28

### Added

- **Module status** in the app. It asks the module inside SystemUI directly and shows whether it is active, not loaded, waiting for a SystemUI reload after an update, not compatible with the YAAP build, or stopped after an error.
- **Copy diagnostic** puts a short report without personal data on the clipboard, for bug reports.
- **Protection against restart loops.** If SystemUI restarts three times in a row within a minute each, the module stays paused at the next start and installs no hooks. **Try again** in the app, a module update or an OTA ends the pause.

## 0.4.0-alpha.4 – 2026-12-28

### Added

- New Pulse color mode: **Album artwork, most vivid color**. It takes the most striking color of the artwork, as the lock screen visualizer of CyanogenMod and LineageOS did. The previous mode, now called **Album artwork, as in Android's media player**, is still the default. Artwork without vivid colors uses the player's color in both.

### Changed

- The project is now called OnePlus 12 YAAP Music Visualizer on GitHub, like the author's other projects. The app keeps its name and package ID, and old links still work.
- The license is now GPL-3.0-or-later instead of GPL-3.0-only, like the author's other projects. Released versions keep their license.

## 0.4.0-alpha.3 – 2026-12-08

### Changed

- The album color now matches the color of Android's media player, such as its play and pause button. Like the player, it comes from Material You: a seed color picked from the artwork and the light tone of its palette. Before, it was an average of the artwork's most colorful pixels.

## 0.4.0-alpha.2 – 2026-12-08

### Changed

- Blur goes up to 200 %, twice the previous maximum, for a softer background. The default stays at 100 %.

## 0.4.0-alpha.1 – 2026-12-08

### Added

- Nine Pulse styles: solid bars, fading blocks, neon glow, analog meter, minimal wave, sparkles, Matrix, particles and waveform. They follow the Pulse visualizer of AxionAOSP, crDroid and Lunaris AOSP, as shipped in Infinity X.
- Bass vibration: a light tick on bass beats, only while Pulse is shown or whenever music plays. It follows Android's media vibration setting.
- Pulse color modes: album artwork, system accent, lava lamp and custom color. The "Match album colors" switch becomes the album artwork mode; existing settings carry over.

### Changed

- Recommended defaults once the effects are enabled: full blur, 45 % dimming, 32 solid bars 280 dp high at the bottom edge, 15 updates per second and album colors. Both effects still start off. Settings you changed keep their values; settings you never touched take the new defaults. If SystemUI cannot read the settings, both effects stay off.

## 0.3.0-alpha.4 – 2026-11-30

### Fixed

- Artwork and Pulse no longer flicker every second with players that publish their playback position often, such as YouTube and AntennaPod. The same song was taken for a new one on every update.

## 0.3.0-alpha.3 – 2026-11-28

### Changed

- The package ID is now `io.github.juanmacasado.musicvisualizer`. Disable and uninstall `dev.yaap.musicenhancer` (0.3.0-alpha.2 and earlier) before installing.
- New launcher icon.
- Settings are excluded from cloud backup and device transfer.
- Settings texts are string resources, ready for translation.
- README rewritten with requirements, troubleshooting and an unofficial-project notice.

### Development

- Gradle with wrapper for development and Android Studio. Unit tests (JUnit), Android lint and a format check (google-java-format, AOSP style) run in CI.
- Each setting is declared once with its key, default and range.
- Everything used from SystemUI is declared in one contract, verified at startup and exported for the static OTA check.
- The lock screen safety decision is plain Java with unit tests.
- Issue and pull request templates, and Dependabot for actions and Gradle plugins.

## 0.3.0-alpha.2 – 2026-11-28

### Added

- Artwork and Pulse follow the lock screen privacy settings. Hiding sensitive notification content keeps the artwork.

### Fixed

- Artwork URIs are opened only when the player itself may read them.
- Each Pulse bar reads its own frequency range; low bars no longer move in pairs.
- After an FFT failure, Pulse waits 30 seconds before retrying, also across screen off and on.

### Development

- Releases are published from a draft after CI checks the signed APK against a rebuild of the tagged source.

## 0.3.0-alpha.1 – 2026-11-28

First public prerelease: full-screen lock screen album artwork and an FFT visualizer for YAAP on OnePlus 12.
