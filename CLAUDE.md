# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project: ytmusic-downloader

A standalone Android app (`ytmusic-downloader/`) that downloads YouTube / YouTube Music tracks and saves them as MP3 files on the device. No backend server is required — everything runs on-device.

## Building

The project lives in `ytmusic-downloader/`. You need **Android Studio** (or the Android SDK command-line tools) to build it:

```bash
cd ytmusic-downloader

# Debug APK
./gradlew assembleDebug

# Install directly to a connected device / emulator
./gradlew installDebug
```

The compiled APK ends up at `app/build/outputs/apk/debug/app-debug.apk`.

## Architecture

| Layer | File | Responsibility |
|---|---|---|
| Entry point | `MainActivity.kt` | Launches the Compose UI; reads shared URLs from the Android Share Sheet |
| UI | `ui/DownloadScreen.kt` | Single-screen Jetpack Compose UI with state-driven rendering |
| State | `DownloadViewModel.kt` | Drives the download pipeline; exposes `DownloadState` as a `StateFlow` |
| Extraction | `YoutubeExtractor.kt` | Wraps **NewPipeExtractor** to resolve the best audio stream URL from a YouTube/YouTube Music link |
| Theme | `ui/theme/` | Dark Material 3 colour scheme |

### Download pipeline (`DownloadViewModel`)

1. **Extracting** — `YoutubeExtractor.extract(url)` calls NewPipeExtractor over OkHttp to get the raw audio stream URL and metadata.
2. **Downloading** — Streams the audio (usually WebM/Opus) to a temp file in `cacheDir`, reporting byte-level progress.
3. **Converting** — Runs `ffmpeg-kit-audio` (`FFmpegKit.execute`) to transcode to 192 kbps MP3.
4. **Saving** — Writes to `Music/YTDownloader/` via `MediaStore` (Android 10+) or the legacy external storage path.

Temp files are always deleted after each step (success or failure).

### Key dependencies

| Library | Purpose |
|---|---|
| `NewPipeExtractor` (v0.24.2 via JitPack) | YouTube stream extraction — same engine used by the NewPipe app |
| `ffmpeg-kit-audio` (6.0-2) | On-device WebM → MP3 transcoding |
| `OkHttp` (4.12) | HTTP downloads inside `YoutubeExtractor` and `DownloadViewModel` |
| Jetpack Compose + Material 3 | UI |

### Share Sheet integration

`AndroidManifest.xml` registers an `ACTION_SEND / text/plain` intent filter so the app appears in Android's share menu when sharing a URL from the YouTube or YouTube Music app. `MainActivity` reads `Intent.EXTRA_TEXT` and passes it straight to `DownloadScreen` as `initialUrl`.

## Minimum SDK

`minSdk = 26` (Android 8.0). Storage is handled differently for Android 10+ (Q) vs older versions — see `DownloadViewModel.saveMp3()`.
