# Duo Music

![Duo Music logo](DuoMusic-logo-v6.png)

**Duo Music** is a free and open-source offline music player for Android.
It plays the songs already on your phone with a premium Liquid Glass 3D
interface, a built-in equalizer, playlists, favourites and support for
7 languages. No account, no ads and no paywall. Everything is unlocked.

Developed by **ShaHin RaHman**, Digital Marketing and Technology Expert.

Website: https://creativewithshahin.onrender.com
GitHub: https://github.com/creativewithshahin
Facebook: https://facebook.com/creativewithshahin

## Features

- Offline Android music player that finds songs, albums, artists and
  folders on your phone automatically
- Premium Liquid Glass UI with thick glossy glass cards, colour-refracting
  rims, specular highlights and soft coloured shadows on every screen
- Four beautiful colour variants: Liquid Glass Light, Liquid Glass Dark,
  Midnight Violet and Ocean Blue
- Clean Now Playing screen with a premium photo card, breathing animation
  while music plays, equalizer bars and standard player controls
- Play, pause, next, previous and seek, with shuffle, repeat off, repeat
  all and repeat one
- Playing queue, sleep timer, lyrics view and song sharing
- Background playback with notification controls and lockscreen support
- Favourites, your own playlists, listening history, play counts and
  listening statistics, all stored only on your device
- Built-in equalizer with 5 bands, 8 presets, bass boost, virtualizer,
  playback speed control and pitch or voice change
- Home screen with All, New Release, Trending and Top filters, curated
  mixes and daily playlists
- Search, sorting, list and grid views, plus backup and restore to a file
- 7 interface languages with English as the default: English, Bangla,
  Hindi, Spanish, French, German and Arabic

## Screenshots

The app logo is shown at the top of this page. Screenshots of the Home,
Now Playing, Library, Settings and Equalizer screens will be added with
the first public release.

## Install

1. Open the Releases page of this repository.
2. Download the latest Duo Music APK file, for example `DuoMusic-v7.apk`.
3. Open the downloaded file on your Android phone.
4. If Android asks, allow installation from your browser or file manager.
5. Tap Install, open Duo Music and allow access to your music.

Duo Music needs Android 8.0 or newer.

## Build from source

Duo Music is written in plain Java with no Gradle and no AndroidX.
You need JDK 17 and the Android SDK with platform android-34 and
build-tools 34.0.0.

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./build.sh
```

This produces `DuoMusic-v7.apk` with package name `com.shahin.music`,
version 7.0, minSdk 26 and targetSdk 34. Logo assets are generated from
`assets/logo-source.png` by `make_logo_v6.py` using Python and Pillow,
and prebuilt assets are included either way.

## Languages

English is the primary and default language. You can switch the interface
language in Settings at any time. Song titles and artist names are never
changed.

## Developer

ShaHin RaHman is a Digital Marketing and Technology Expert and the creator
of Duo Music. Find more of his work on his website,
https://creativewithshahin.onrender.com, on GitHub at
https://github.com/creativewithshahin and on Facebook at
https://facebook.com/creativewithshahin.

## License

Duo Music is open source under the MIT License. See the LICENSE file for
the full text.
