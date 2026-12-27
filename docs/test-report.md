# Test report, version 1.1

Device: Fire TV Stick HD `AFTSS`, Fire OS 7.7.1.8. Remote presses were simulated with
`adb shell input`. Unit tests: 26 passed.

| Check | Result |
|---|---|
| Update from 1.0 | Dock, hidden apps and settings kept; wallpaper choice moved to its nearest replacement |
| Wallpapers: preview, selection, persistence | Passed |
| Own photo in the app folder: show, survive relaunch, fall back when deleted | Passed |
| Photo import with permission denied | Clear message, no crash |
| Dock size, glass, position, dimming, clock | Passed |
| Five streaming apps: open from the dock, Home returns | Passed |
| Cinema Home stays behind while another app is in front (150 s) | Passed |
| Sleep and wake; restart | Passed |
| Settings pages from the gear menu | Passed |
| Amazon home and quick panel still reachable | Passed |
| Crashes, ANRs | None seen |

Not verified: a full photo import with permission allowed, long-press and spare-button behaviour on
a physical remote, video playback, HDR and audio, and the automatic wallpaper switch and night
dimming at times other than the afternoon.

The table above is from a debug-signed build on the Fire TV.

## The released APK

`cinema-home-1.1.apk`, SHA-256 `502024f4b98420c9af2ce5a60f263b7480b2520a867187a4ec96545901dfc75e`, signed with the release key
(certificate SHA-256 `85d3778595da7a87f7a8ee7d4508dcc27aca9e6fa296766f8eaef9db7f266de9`, APK Signature Scheme v3, RSA 4096).
Package `home.cinema.launcher`, version 1.1 (4), minimum and target Android API 28, not debuggable,
one permission: `READ_EXTERNAL_STORAGE`.

Apart from the signature, all 20 files in it are identical to the build tested on the Fire TV, and to
a fresh build of the published source.

Tested in an Android 9 (API 28, arm64) emulator at 1920x1080, **not on a Fire TV**:

| Check | Result |
|---|---|
| Clean install and first run | Passed |
| All Apps, pin an app, open it, persistence | Passed |
| Wallpaper picker | Passed |
| Photo import: permission prompt, allow, crop to 1920x1080, survives restart | Passed |
| Appearance and clock settings, persistence | Passed |
| Uninstall leaves no package or app folder | Passed |
| Crashes, ANRs | None seen |

The emulator is not Fire OS: Fire TV's apps, settings pages, remote and Home redirect were not
exercised with this file. On the emulator's very first launch no tile is highlighted until a
direction button is pressed, which is Android's touch mode and does not occur with a TV remote.
