# Compatibility and OTA checks

| ROM | Minimum evidence | What is still unknown |
| --- | --- | --- |
| [YAAP Android 15](https://github.com/yaap/frameworks_base/tree/9ab65f600375e61dc1426aee60b63480cd6461cd) | Source-based `NotificationMediaManager` alias, full UDFPS method signatures and older window-state fixture | Device APK verification and runtime behavior |
| [YAAP Android 16](https://github.com/yaap/frameworks_base/tree/5e14009d3ff7f8b8d4b80d317cddc246b63f3028) | Source-based window-state fixture and full UDFPS signatures | Device APK verification and runtime behavior |
| [YAAP Android 17](https://github.com/yaap/frameworks_base/tree/ce9ef34bf4908e6b57eefc914ce6f488a0c9b84d) | One OnePlus 12 build verified during development for lock screen artwork and pause/resume, with PIN and fingerprint checked in passive mode. Public alpha checked against that SystemUI APK. | Other OTA builds, PIN and fingerprint with artwork active, the public alpha at runtime, and per-route FFT behavior |
| Infinity-X 4.3, based on LineageOS (Android 17) | All 48 members of the contract found in the SystemUI APK of the OnePlus 7 build of 2026-12-22. Artwork, Pulse on the speaker with OpenTubeX, PIN, fingerprint and face unlock checked on that phone on 2026-12-30. | Other phones, routes and transitions |
| LineageOS [22.2](https://github.com/LineageOS/android_frameworks_base/tree/lineage-22.2), [23.2](https://github.com/LineageOS/android_frameworks_base/tree/lineage-23.2) and [24.0](https://github.com/LineageOS/android_frameworks_base/tree/lineage-24.0) (Android 15, 16 and 17) | Every member that the contract requires on each version, and the layer order, found in the source on 2026-12-30. The device trees of the listed phones declare a sensor under the screen. | Device APK verification and runtime behavior on every phone |

The evidence above was collected with the versions before 0.5.0, when each phone had its own app. 0.5.0-beta.1 was checked on both tested phones on 2026-12-30: artwork, Pulse, PIN and fingerprint.

## How a phone is recognized

**ColorOS and OxygenOS are not supported.** Their SystemUI is different, and the module installs no hooks there.

The module knows two families, and `core/Target` lists the phones:

- **LineageOS and the ROMs based on it.** They install `/product/etc/permissions/org.lineageos.android.xml`, the file that declares "this is LineageOS". The path is the same in LineageOS 22.2, 23.2 and 24.0, crDroid, Evolution X and Infinity-X, so a new ROM of the family needs no change here.
- **YAAP**, which is not based on LineageOS, by its own name.

The phone comes from `ro.build.flavor`, such as `lineage_guacamoleb-userdebug`, `infinity_guacamoleb-user` or `yaap_waffle-user`, because most of these ROMs report the fingerprint of the stock system. For YAAP, the fingerprint is enough too. No dated build ID is used. crDroid and Evolution X build under the name of LineageOS, so the app calls all three "LineageOS-based ROM".

The list is the only thing that depends on the phone. The position and size of the sensor, the screen size and the order of the layers come from SystemUI at runtime. A phone needs a fingerprint sensor under the screen: the overlay stays hidden when SystemUI does not report one.

To add a phone, put its codename and name in `Target.PHONES`. `Target.tested` is only for combinations of phone and ROM that the maintainer runs or that somebody has checked with the [runtime checklist](#runtime-checklist).

## Checks at startup

The module verifies required class, field and method signatures before it installs hooks. Known Android 15 and 16 differences are conditional. Required safety signals remain mandatory. The hook installer can use either verified shade attachment method and selects the full UDFPS handlers by signature. Missing optional media-art fields only affect that artwork source. The app never rewrites SystemUI or intercepts input for its overlay.

## Checking an OTA

Obtain `SystemUI.apk` locally from the build you want to check. On an already connected device, `adb shell pm path com.android.systemui` prints its path and `adb shell getprop ro.build.version.sdk` prints its SDK. Pull the APK from that path with `adb pull` or use a copy extracted from the OTA. Keep the APK local.

```bash
python3 scripts/check-reference.py /path/to/SystemUI.apk --sdk 37
```

Use SDK 35 for Android 15 and 36 for Android 16. The checker reads class definitions from DEX and compares them with `scripts/systemui-contract.json`, the same contract the module verifies at startup. It reports missing required and optional members. A static pass is a prerequisite for further testing. It cannot establish ART hook execution, view composition, biometric behavior or audio capture. After an OTA, open Vector and keep both effects off for the first runtime check.

## Runtime checklist

| Test | Expected behavior |
| --- | --- |
| Module status | **Active** with the module loaded, **Not loaded** after disabling it and reloading SystemUI, and **Update not loaded yet** after installing another version without reloading. |
| Load with both effects off | No overlay or FFT capture. Normal sleep, wake, PIN and fingerprint. |
| Artwork only | Artwork shows while playing, leaves the original background on pause and returns on resume. |
| Transitions | Artwork and Pulse fade in, fade out on pause and blend between songs. The fingerprint, PIN and unlocking hide them at once. |
| Track change and no artwork | Show the current track's cover when available. Leave the original background for a track without a readable cover. |
| PIN, fingerprint press, AOD, quick settings and unlock | Effects are hidden during these states. The fingerprint region is clear when the layer is allowed. |
| Lock screen privacy settings | Hiding notifications or lock screen media hides both effects. With sensitive content hidden, artwork and album colors still show, also from a notification that the player marks as private. The artwork of a secret notification is not used. |
| Resolution change and rotation | Render only with valid, aligned sensor geometry. |
| Pulse only | Bars respond to locally played audio. Silence or unavailable FFT produces no fabricated bars. After a quiet intro longer than six seconds, the bars still appear with the music. |
| Bluetooth, USB, Hi-Res or offload | Verify each route separately. The module does not switch audio routing. Bluetooth is only verified on the OnePlus 12; USB, Hi-Res and offload are still unverified. |
| Bass vibration | "Only while Pulse is shown" ticks only with Pulse on screen; "Whenever music plays" also ticks with the screen off or unlocked. Both only for the players chosen in "Show for". Turning off media vibration in Android silences both. |
| Both effects | Artwork and FFT work together after the independent checks pass. |
