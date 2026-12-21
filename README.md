# Smith Family Game Night TV

Minimal Android TV WebView wrapper for [Smith Family Game Night](https://coryevansmith.github.io/family-christmas-jeopardy/) with fullscreen display, screen-awake lock, Web Audio support, and true native D-pad remote control (zero virtual mouse cursor).

## Install on Google TV Streamer / Onn Box

1. Open **Downloader** on your TV (enable installing unknown apps for Downloader in *Settings → Apps → Security & Restrictions* if prompted).
2. Enter the direct APK URL:
   ```
   https://github.com/coryevansmith/smith-family-game-night-tv/releases/latest/download/app-debug.apk
   ```
3. Click **Install**, then launch **Smith Family Game Night** from your TV home screen.

### Alternative: Install via ADB

```bash
adb install app-debug.apk
```

## Features

- Fullscreen immersive mode with `FLAG_KEEP_SCREEN_ON` so the TV stays awake during game night.
- Native D-pad routing (`DPAD_UP`/`DOWN`/`LEFT`/`RIGHT`/`DPAD_CENTER`/`ENTER`) straight into the page's JavaScript `keydown` handlers.
- Clean `Back` button handling: dispatches `Escape` to the page first, then steps back in history, and only exits the app from the Hub root.
- Automatic Web Audio playback (`mediaPlaybackRequiresUserGesture = false`) and hardware-accelerated rendering.
- Festive evergreen (`#0f2d21`) & warm gold (`#e6b84c`) vector launcher icon and 320×180 Android TV banner.
- Tiny zero-dependency APK built automatically via GitHub Actions and published to the `latest` release (with 3-day artifact retention to minimize Actions storage usage).
