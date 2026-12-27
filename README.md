# Cinema Home

A calm, ad-free home screen for the Amazon Fire TV Stick HD: your apps on a glass dock over a
cinematic wallpaper. Written in Kotlin with plain Android views.

![Cinema Home with the Blue Hour Mountains wallpaper](docs/screenshots/home.png)

*Screenshots are captures from a real device with the app tiles replaced by neutral placeholders.
On your TV, each tile shows the banner of the app you installed.*

| Sunrise Coast | Midnight Desert |
|---|---|
| ![Sunrise Coast](docs/screenshots/wallpaper-sunrise.png) | ![Midnight Desert](docs/screenshots/wallpaper-desert.png) |
| **Wallpaper picker** | **Appearance** |
| ![Wallpaper picker](docs/screenshots/wallpaper-picker.png) | ![Appearance settings](docs/screenshots/appearance.png) |

## Features
- Dock of pinned apps with reorder, hide and an All Apps screen.
- Three built-in wallpapers, your own photos, and optional switching by time of day.
- Dock size, glass style and position; night dimming; clock visibility and 12/24 hour.
- No ads, recommendations, accounts, analytics, network access or background services.

## Compatibility

| Device | Status |
|---|---|
| Fire TV Stick HD, model `AFTSS`, Fire OS 7.7.1.8 (Android 9) | Tested |
| Other Fire OS 7 devices | Untested |
| Fire OS 8 | Untested |
| Vega OS devices (for example Fire TV Stick 4K Select) | **Cannot run it** |

## Fire OS limitations
- An app **cannot** take over the Home button on its own. The optional redirect below does it.
- With the redirect on Fire OS 7, Home takes about **5 to 6 seconds**. Amazon's home screen,
  including its ads, is visible for about a second, followed by a loading screen. This also happens
  when Home is pressed while Cinema Home is showing. No setting removes it.
- Amazon's home remains the system launcher underneath. Cinema Home does not remove or disable it.
- After a restart, Fire TV may show "Unable to Detect Your Remote". Press any button.
- A Fire OS update or a force stop can switch the redirect off.

## Install
1. On the Fire TV, open **Settings > My Fire TV > About** and select the device name seven times to
   show **Developer Options**, then turn **ADB debugging** on.
2. Download `cinema-home-1.1.apk` and `SHA256SUMS` from
   [Releases](https://github.com/Sh3bh4m/cinema-home/releases), and check the file:

```bash
shasum -a 256 -c SHA256SUMS
```
   Optionally check the signer. The certificate SHA-256 should be
   `85d3778595da7a87f7a8ee7d4508dcc27aca9e6fa296766f8eaef9db7f266de9`:

```bash
apksigner verify --print-certs cinema-home-1.1.apk
```
3. Install from a computer with `adb` on the same network, and accept the prompt on the TV:

```bash
adb connect <fire-tv-ip>:5555
```
```bash
adb install -r cinema-home-1.1.apk
```
4. Open **Cinema Home** from the Fire TV app list. Turn **ADB debugging** off when you have finished.

> **Testing status of the download:** the release APK was tested in an Android 9 emulator. It has
> **not** been installed on a Fire TV. Its code and resources are identical to the debug-signed
> build that was tested on the Fire TV Stick listed above; only the signature differs.

## Configure
- **OK** opens an app. **Hold OK** or press **Menu** on an app to pin, move or hide it.
- The gear (top right) has Wallpaper, Appearance, Clock, Apps, Fire TV settings and Amazon Home.
- **Your own photos:** put JPG, PNG or WebP files in the stick's Download or Pictures folder, then
  choose Wallpaper > Import photo. Storage access is requested only then. Alternatively, copy a
  1920x1080 image straight into the app's folder, which needs no permission:

```bash
adb push photo.jpg /sdcard/Android/data/home.cinema.launcher/files/wallpapers/
```

## Optional: the Home button
[Home on Fire](https://github.com/toolicious/home-on-fire) is a separate app by toolicious, licensed
GPL-3.0. It is not part of Cinema Home and is not distributed here. It works as an accessibility
service, which can read on-screen content and key presses, so decide whether you trust it.

Tested with version 1.5.2
(`sha256:87403c961264cc2e36e53cf571777ec20705eb87f46794cb0ac667135a98d9fe`). Download it from
[its releases page](https://github.com/toolicious/home-on-fire/releases), then:

```bash
adb install home-on-fire.apk
```
Then switch its service on. This adds it to the list of enabled accessibility services and leaves any
others in place:

```bash
adb shell 'S=io.github.toolicious.homeonfire/io.github.toolicious.homeonfire.HijackService; C=$(settings get secure enabled_accessibility_services); case "$C" in null|"") N=$S ;; *"$S"*) N=$C ;; *) N=$C:$S ;; esac; settings put secure enabled_accessibility_services "$N"; settings put secure accessibility_enabled 1'
```

Open Home on Fire and choose **Cinema Home** as the target. No privileged permission needs to be
granted.

With the redirect on:
- **Hold Home** for Fire TV's quick panel; its Settings tile opens all settings.
- **Press Home twice** for Amazon's home.

A spare remote button can be mapped to Cinema Home inside Home on Fire (Map custom buttons >
Launcher) to avoid the Home delay. This has not been tested here.

## Uninstall
With the remote: hold **Home > Settings > Applications > Manage Installed Applications**, then
uninstall **Home on Fire** (if installed) and **Cinema Home**.

With `adb`. If you enabled the redirect, first take its service out of the accessibility list. Other
services stay enabled; accessibility is switched off only if none remain:

```bash
adb shell 'F=$(settings get secure accessibility_enabled); C=$(settings get secure enabled_accessibility_services); N=$(echo "$C" | tr ":" "\n" | grep -v -e "^io.github.toolicious.homeonfire/" -e "^null$" | tr "\n" ":"); N=${N%:}; if [ -n "$N" ]; then settings put secure enabled_accessibility_services "$N"; settings put secure accessibility_enabled "$F"; else settings delete secure enabled_accessibility_services; settings put secure accessibility_enabled 0; fi'
```

Then uninstall:

```bash
adb uninstall io.github.toolicious.homeonfire
```
```bash
adb uninstall home.cinema.launcher
```

If you remove the apps with the remote instead, do not clear the accessibility list by hand.

## Performance
Measured on the tested device. Details and method in [docs/performance.md](docs/performance.md).

| Measure | 1.1 |
|---|---|
| Cold start (median of 8) | 333 ms |
| Memory on screen, settled / just opened (PSS) | 36 MB / 52 MB |
| Memory while another app is in front (PSS) | 13 MB |
| Late animation frames | 2.8% |
| Home button to Cinema Home (with redirect) | 5.0 to 6.0 s |

## Build
JDK 17, Gradle 9, Android SDK platform 36 and build-tools 36.0.0. Put `sdk.dir=/path/to/sdk` in
`local.properties`, then:

```bash
gradle :app:testDebugUnitTest :app:assembleRelease
```
A build you make is signed with your own debug key. It cannot update an official release, and an
official release cannot update it: uninstall first. See [docs/signing.md](docs/signing.md).

## Licence and credits
- Original code: [MIT](LICENSE).
- Wallpapers are **AI-generated with ChatGPT**, not photographs: see [art/README.md](art/README.md).
- Third-party material: [THIRD_PARTY.md](THIRD_PARTY.md).

Cinema Home is an independent project. It is not affiliated with, sponsored by or endorsed by Amazon
or any streaming service. Product names are trademarks of their owners.
