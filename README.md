# Music

A local music player for Android that plays the audio files already on your device, with no accounts and no network access.

Built with Kotlin, Jetpack Compose (Material 3), and Media3 (ExoPlayer + MediaSession). Package `dev.music`, minSdk 31.

## Features

- Library read from the device's MediaStore (music files only), cached so the UI shows immediately on launch and refreshed each time the app comes to the foreground.
- Browse by Albums, Songs, or Artists.
- Live search on each tab, matching title, artist, or album.
- Album and artist detail pages with cover art; artist pages list that artist's albums.
- Play or Shuffle any album, artist, or the full song list.
- Mini player and full-screen Now Playing view with cover art, scrubbing, previous/next, shuffle, and repeat (off / all / one).
- Background playback through a foreground media service, with notification and lock-screen controls and cover art.
- Pauses when headphones are unplugged.
- Queue, position, shuffle, and repeat state are saved and restored (paused) after the app is closed.
- Predictive back gesture support.
- Android Auto: browse Albums, Artists and Songs from the car display and play with steering-wheel/voice controls (media browser service).

## How to use

1. **Grant permission.** On first launch tap **Allow access** and accept the audio (and notification) prompts. Without audio access the app shows only this screen.
2. **Browse.** Use the bottom bar to switch between Albums, Songs, and Artists. Each tab shows a count. If nothing is found, copy audio files to the device's Music folder and reopen the app.
3. **Search.** Type in the search field at the top of a tab; the clear button (or system back) resets it.
4. **Open details.** Tap an album or artist to open its page; the back arrow or back gesture returns.
5. **Play.** Tap a song to play it, or use **Play** / **Shuffle** on a song list, album, or artist page.
6. **Queue.** Starting playback replaces the queue with the list you started from (the songs on that screen, in order, or shuffled). Previous/next move through it. There is no separate queue editor or add-to-queue action.
7. **Now Playing.** Tap the mini player at the bottom to expand it. Controls:
   - Drag the slider to seek.
   - Previous: restarts the song if more than 3 seconds in, otherwise goes to the previous song.
   - Play/Pause and Next.
   - Shuffle toggle.
   - Repeat button cycles off, repeat all, repeat one.
   - Collapse with the top-left button or back.
8. **Notification and lock screen.** While a song is loaded, the media notification and lock screen show title, artist, and cover art with the standard transport controls. Tapping the notification opens the app. Playback continues when the app is swiped away if music is playing; otherwise the service stops.

## Permissions

| Permission | Why |
| --- | --- |
| `READ_MEDIA_AUDIO` | Read the audio files and artwork in MediaStore. |
| `POST_NOTIFICATIONS` | Show the playback notification (Android 13+). |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep playback running in the background. |
| `WAKE_LOCK` | Keep the CPU awake while playing with the screen off. |

The app declares no internet permission.

## Build & install

Requirements: JDK 17 or newer and the Android SDK (compileSdk 37; set `sdk.dir` in `local.properties` or `ANDROID_HOME`).

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

To install on a connected device or emulator (API 31+, arm64-v8a build):

```sh
./gradlew installDebug
```

### Signing

Android only installs an update if it is signed with the same key as the installed app, so builds look for your own key in `~/Developer/tools/signing.properties`:

```properties
storeFile=/home/you/Developer/tools/local.keystore
storePassword=...
keyAlias=eclipse
keyPassword=...
```

The [Eclipse installer](https://itsjaspermilan.com/eclipse) creates this key the first time it runs. To make one by hand, use `keytool -genkeypair -keystore ~/Developer/tools/local.keystore -alias eclipse -keyalg RSA -keysize 4096 -validity 10000`. If the file is missing, Gradle falls back to the standard Android debug key. No key is stored in this repo, and builds are never signed with anyone else's key. Back your key up: if you lose it, you have to uninstall the apps (which wipes their data) before you can update them.

## Project structure

```
app/src/main/
  AndroidManifest.xml
  kotlin/dev/music/
    MainActivity.kt      permission flow, library loading
    MusicApp.kt          Application class
    data/Library.kt      MediaStore query, albums/artists grouping, JSON cache, artwork cache
    playback/
      PlaybackService.kt MediaSessionService, ExoPlayer, notification
      PlayerState.kt     Compose-facing MediaController wrapper
      QueueStore.kt      queue persistence and Track -> MediaItem mapping
      ArtworkLoader.kt   cover art for the media session
      ArtProvider.kt     content:// cover art for Android Auto and other controllers
    ui/
      Root.kt            navigation, tabs, back handling
      Browse.kt          album/artist grids, song list, search, mini player
      Detail.kt          album and artist pages
      NowPlaying.kt      full-screen player
      Common.kt, Icons.kt, Theme.kt
```
