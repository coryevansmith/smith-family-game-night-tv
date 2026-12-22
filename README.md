# Smith Family Game Night TV

Minimal Android TV WebView wrapper for [Smith Family Game Night](https://coryevansmith.github.io/family-christmas-jeopardy/) with fullscreen display, keep-awake lock, Web Audio support, and native D-pad remote control (no virtual mouse cursor).

## Download and install

- **Latest Release**: https://github.com/coryevansmith/smith-family-game-night-tv/releases/tag/latest
- **Direct APK URL**: `https://github.com/coryevansmith/smith-family-game-night-tv/releases/latest/download/app-release.apk`

### On Google TV Streamer / Onn Box (Downloader)

1. Open **Downloader** on your TV (if prompted, allow installing unknown apps for Downloader in *Settings -> Apps -> Security & Restrictions*).
2. Enter the direct APK URL above.
3. Install the APK and launch **Smith Family Game Night** from your TV home screen.

### Alternative: ADB

```bash
adb install app-release.apk
```

## Automatic web updates

This app is a thin wrapper around the live GitHub Pages site (`family-christmas-jeopardy`). Any game updates, new features, or UI fixes pushed to GitHub Pages appear automatically the next time you load or refresh the Hub. You only need to reinstall the APK when native Android wrapper changes are published.

## Features

- Fullscreen immersive mode with `FLAG_KEEP_SCREEN_ON` so the TV stays awake during game night
- Native D-pad routing (`DPAD_UP`, `DPAD_DOWN`, `DPAD_LEFT`, `DPAD_RIGHT`, `DPAD_CENTER`, `ENTER`) through the WebView to the page
- Smart `Back` button handling: dispatches `Escape` to the page first, then steps back in WebView history, and exits only from the Hub root
- Automatic Web Audio playback (`mediaPlaybackRequiresUserGesture = false`) with hardware-accelerated rendering
- Evergreen (`#0f2d21`) and warm gold (`#e6b84c`) vector launcher icon and 320x180 Android TV banner

## Build and release workflow

`.github/workflows/build-apk.yml` runs on pushes and pull requests to `main` and via manual dispatch (`workflow_dispatch`):

1. Sets up JDK 17 (Temurin) and Gradle `8.10.2`.
2. Runs unit tests and lint, then builds the release APK with `./gradlew assembleRelease --no-daemon`.
3. Uploads the artifact (`smith-family-game-night-tv-release`) with a 3-day retention policy to keep Actions storage minimal.
4. On pushes and manual runs, publishes `app/build/outputs/apk/release/app-release.apk` to the `latest` GitHub Release using `softprops/action-gh-release@v2`.

`.github/workflows/cleanup-artifacts.yml` runs weekly or manually to delete Actions artifacts older than three days. GitHub Releases are not affected.

## License

No `LICENSE` file is currently present in this repository. All rights are reserved by default unless a license is added.

## Release Signing & In-Place Updates
- CI builds `assembleRelease` using `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` secrets (falling back to debug signing if unset), with `VERSION_CODE` driven by `GITHUB_RUN_NUMBER` so Google TV / Onn TV updates install in-place without wiping `localStorage`.

## TV Controls & Offline Recovery
- **TV Quick Menu**: Press **Menu** (or long-press **Back**) to open the native Quick Menu (**Reload Page**, **Return to Hub**, **App Version**).
- **Exit**: On the Hub root, press **Back** twice within 2 seconds to exit.
- **Offline**: If the TV cannot reach the web app, a native **Retry / Wi-Fi Settings** screen appears.

### Android TV remote verification
- Navigate the Hub and a game using all four D-pad directions and Center/Enter; controls should activate once without a mouse.
- Open a clue, QR, theme, and leave dialog where available. Press Back once on each: the dialog should close without navigating away. Back in a game without a dialog should show its leave confirmation.
- Open Quick Menu with Menu and with a long Back press. Navigate its buttons, dismiss it with Back, and verify D-pad navigation resumes in the page; also try Reload Page and Return to Hub.
- Disconnect the network and load a page. Navigate Retry and Wi-Fi Settings with the remote; after returning from settings, focus should remain on the offline screen. Reconnect and Retry, then verify page navigation resumes. Dismiss Quick Menu over the offline screen and verify focus returns there.
- On the Hub with no dialog, Back should show the exit message; a second Back within two seconds should exit. Wait longer and verify another Back only shows the message.

## Local Verification
```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```
