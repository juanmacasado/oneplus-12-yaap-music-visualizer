# OnePlus Music Visualizer

[![Verify](https://github.com/juanmacasado/oneplus-music-visualizer/actions/workflows/verify.yml/badge.svg)](https://github.com/juanmacasado/oneplus-music-visualizer/actions/workflows/verify.yml)
[![Release](https://img.shields.io/github/v/release/juanmacasado/oneplus-music-visualizer?include_prereleases&sort=semver)](https://github.com/juanmacasado/oneplus-music-visualizer/releases)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE)

Full-screen album artwork and a real FFT audio visualizer on the lock screen of **OnePlus phones** with **LineageOS**, the ROMs based on it or **YAAP**, as an Xposed module for SystemUI.

> **Unofficial project.** OnePlus Music Visualizer is independent and is not affiliated with, or endorsed by, OnePlus, YAAP, LineageOS or Infinity-X. Please report problems here, not to them.

<p align="center">
  <img src="docs/images/lock-screen-bars.webp" width="24%" alt="Lock screen with blurred album artwork and solid bars in the color of the media player">
  <img src="docs/images/lock-screen-neon.webp" width="24%" alt="The same lock screen with neon bars">
  <img src="docs/images/lock-screen-waveform.webp" width="24%" alt="The same lock screen with a filled waveform">
  <img src="docs/images/settings.webp" width="24%" alt="Settings with a live preview of Pulse, its style and its color">
</p>

<p align="center"><sub>OnePlus 12 with YAAP, before the project was renamed.</sub></p>

## Features

- **Album artwork** fills the lock screen while music plays, with adjustable blur and dimming previewed live in the settings.
- **Pulse** draws the spectrum of the audio Android is playing in nine styles (solid bars, fading blocks, neon glow, analog meter, minimal wave, sparkles, Matrix, particles and waveform), colored from the album artwork (the color of Android's media player or the most vivid one), the system accent, a cycling lava lamp or a custom color. Bass beats can also tick the vibration motor, following Android's media vibration setting. It reads the output FFT through Android's `Visualizer` and never records the microphone.
- **Safe by default.** Both effects start off and stay off whenever the settings cannot be read. Once enabled, they use a recommended setup (full blur, 280 dp of solid bars at the bottom edge, 15 updates per second, album colors). They only render on the awake lock screen during local playback, hide for PIN entry, fingerprint, quick settings, AOD and unlocking, and keep the fingerprint sensor area clear. If a SystemUI update changes anything the module relies on, it installs no hooks at all. If SystemUI keeps restarting, the module pauses itself.
- **Private.** The app requests no permissions and makes no network connections. Settings stay on the device, excluded from backups. The effects follow Android's lock screen privacy settings: if the lock screen hides notifications or media, both effects stay off.

## Supported phones

> [!WARNING]
> **ColorOS and OxygenOS are not supported.** The module does not work on the stock system of any OnePlus phone. It needs a custom ROM from the table below.

| ROM | Tested on | Not tested yet |
| --- | --- | --- |
| **LineageOS and ROMs based on it**, such as Infinity-X, crDroid and Evolution X | OnePlus 7 with Infinity-X | The rest of the list below, and the other ROMs of the family |
| **YAAP** | OnePlus 12 | The rest of the list below |

The module only loads on these phones, with Android 15 to 17. All of them have a fingerprint sensor under the screen, but a phone with one that is not here, such as the OnePlus 10 series, is not supported yet:

- **Numbered series:** 6T, 7, 7 Pro, 7 Pro 5G, 7T, 7T Pro, 8, 8 Pro, 8T, 9, 9 Pro, 9R, 9RT, 11, 12, 12R, 13, 13R, 13T, 15 and 15T.
- **Nord:** Nord, CE 5G, N20, CE4, 4, 5 and 6.
- **Ace:** 3, 3V, 3 Pro, 5, 5 Pro and 6.

On a phone or ROM that is **not tested yet**, the app says so. Each ROM changes SystemUI, so a test on one does not vouch for the others. The module checks SystemUI before it does anything and stays off when something does not match, but nobody has seen it run there. [Tell us how it goes](https://github.com/juanmacasado/oneplus-music-visualizer/issues/new/choose), also when it just works.

Phones with the fingerprint sensor on the side or the back, tablets and ROMs outside these two families are not supported either. See [compatibility and OTA checks](docs/COMPATIBILITY.md).

You also need root with Zygisk and an Xposed framework with the modern [libxposed API](https://github.com/libxposed/api) 101 or later, such as [Vector](https://github.com/JingMatrix/Vector) 2.1 or later. Development uses Vector 2.2. A framework that only has the legacy API does not load the module; 0.5.0-beta.3 was the last version for it.

## Installation

1. Download `OnePlus-Music-Visualizer-<version>.apk` from [Releases](https://github.com/juanmacasado/oneplus-music-visualizer/releases). `SHA256SUMS` next to it has the checksum.
2. Install it and enable the module for **System UI** (`com.android.systemui`) in your Xposed manager. Reload SystemUI or reboot.
3. With both effects still off, check that PIN and fingerprint unlock work. Then enable **Full-screen album artwork** and **Audio visualizer** in the app and play some music; they start with a recommended setup that you can adjust.

Some ROMs, such as Infinity-X, have a lock screen visualizer of their own. Turn it off, or both are drawn at the same time.

**Upgrading:**

- **YAAP Music Visualizer** 0.3.0-alpha.3 or later on the OnePlus 12 updates in place and keeps its settings.
- **LineageOS Music Visualizer** on the OnePlus 7 is a different app for Android (`io.github.juanmacasado.musicvisualizer.oneplus7`). Uninstall it before enabling this one, then set your options again.
- The same goes for 0.3.0-alpha.2 or earlier, with the package ID `dev.yaap.musicenhancer`.

## Troubleshooting

- **Artwork does not appear:** artwork depends on what the music app publishes to Android. Check that the lock screen shows notifications and media at all.
- **Pulse shows no bars:** some audio routes may not expose an FFT. The speaker works on both tested phones and Bluetooth on the OnePlus 12; USB DACs, Hi-Res and offload playback are not verified. Silence produces no bars on purpose.
- **Nothing appears at all:** open the app and check **Module status** at the top. It says whether the module is loaded and, if it stopped, why.
- **Something misbehaves:** open the app and tap **Disable both effects**, or disable the module in your Xposed manager. [Recovery](docs/RECOVERY.md) also covers doing it over ADB.
- **Reporting a bug:** tap **Copy diagnostic** in the app and paste it into a [bug report](https://github.com/juanmacasado/oneplus-music-visualizer/issues/new/choose). If you can, add the short output of `adb logcat -s OnePlusMusicVisualizer`. Neither contains song titles.

## Development

Open the project in Android Studio or run `bash scripts/check-local.sh`. Start with [Building](docs/BUILDING.md), [Architecture](docs/ARCHITECTURE.md) and [Contributing](CONTRIBUTING.md). Changes are listed in the [changelog](CHANGELOG.md), and security issues go through [private reporting](SECURITY.md).

## Related projects

- [OnePlus 7 Wide AMOLED Gamut](https://github.com/juanmacasado/oneplus-7-wide-amoled-gamut): adds the native Wide AMOLED Gamut color profile to LineageOS-based ROMs on the OnePlus 7.
- [OnePlus 12 YAAP FOD Color Fix](https://github.com/juanmacasado/oneplus-12-yaap-fod-color-fix): keeps the display colors of the OnePlus 12 after a fingerprint unlock.
- [OnePlus 12 YAAP SUSFS](https://github.com/juanmacasado/oneplus-12-yaap-susfs): hides root mounts from apps on the OnePlus 12 with YAAP.

## License

Copyright (C) 2026 OnePlus Music Visualizer contributors. Licensed under the [GNU General Public License v3.0 or later](LICENSE), except the parts that keep the [Apache License 2.0](LICENSES/Apache-2.0.txt). See [NOTICE](NOTICE) for attribution. Versions up to 0.4.0-alpha.3 were released under GPL-3.0-only. OnePlus, YAAP, LineageOS, Infinity-X, Android, Vector and Poweramp are separate projects and trademarks of their owners.
