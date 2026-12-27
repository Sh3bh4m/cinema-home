# Performance: 1.0 against 1.1

Fire TV Stick HD (`AFTSS`, Fire OS 7.7.1.8), 27 Dec 2026. Both versions were measured with the same
scripts, each shortly after a restart, with Home on Fire enabled. Remote presses were simulated.

| Measure | 1.0 | 1.1 |
|---|---|---|
| Cold start, median of 8 (range) | 397 ms (379-520) | 333 ms (322-467) |
| Memory on screen, settled (PSS) | 57 MB | 36 MB |
| Memory just after opening (PSS) | 87 MB | 52 MB |
| Memory while another app is in front (PSS) | 26 MB | 13 MB |
| Late animation frames, 5 runs | 8.2% (37 of 452) | 2.8% (16 of 580) |
| Home button to Cinema Home, 10 presses | mean 5.5 s (5.1-6.4) | mean 5.4 s (5.0-6.0) |

**Reading these**
- The settled memory figure meets the 50 MB target; the first sample after opening does not.
- The Home delay is essentially unchanged. It comes from Fire OS 7 and Home on Fire, not the launcher.
- "Cold start" is `am start -W` TotalTime with the process stopped while another app was in front.
  It does not include Fire OS memory pressure after long viewing, which can make a start slower.
- The 1.5 to 2.8 s cold starts quoted for 1.0 earlier were measured differently (the Home redirect
  relaunched the app during the test) and are not comparable.
- Frames: from SurfaceFlinger presentation times. Home on Fire's memory is its own (20-37 MB).

**What changed:** tiles and wallpaper are held in graphics memory only; rendered tiles are cached on
disk; the wallpaper is released while the launcher is hidden; the glass blur is pre-rendered; focus
animation changes only scale and opacity.
