<p align="center">
  <img src="docs/banner.png" alt="Rulvix+ Superapp" width="100%">
</p>

<h1 align="center">
  <img src="docs/logo.png" alt="Rulvix+ logo" width="56" align="absmiddle">
  Rulvix+
</h1>

[Bahasa Indonesia](README.md) | **English**

An Android app for watching movies, TV shows and live TV. Search titles, read the synopsis and cast, save to your wishlist, then play. Titles and posters come from TMDB.

Rulvix+ (package name stays `com.stream.rulvix`) is a fork of [NoFlix](https://github.com/zobaer53/NoFlix) by zobaer53 (Apache License 2.0), with many changes. See [What differs from NoFlix](#what-differs-from-noflix).

[![Download Now](docs/download.svg)](https://github.com/RipppXyz/Rulvix/releases/latest/download/Rulvix.apk)

![version](https://img.shields.io/github/v/release/RipppXyz/Rulvix?label=version&style=flat-square&color=e50914)
![downloads](https://img.shields.io/github/downloads/RipppXyz/Rulvix/total?label=downloads&style=flat-square&color=444444)
![license](https://img.shields.io/badge/license-Apache%202.0-444444?style=flat-square)
![android](https://img.shields.io/badge/Android-8.0%2B-444444?style=flat-square)

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.png" width="19%" alt="Home">
  <img src="docs/screenshots/movies.png" width="19%" alt="Movies">
  <img src="docs/screenshots/tvshow.png" width="19%" alt="TV Shows">
  <img src="docs/screenshots/actor.png" width="19%" alt="Actor page">
  <img src="docs/screenshots/player.png" width="19%" alt="Player">
</p>

## Features

- Home banner: the 5 most-watched titles today, swipeable. "Continue watching" row below it.
- Movies and TV Shows with genre filters, 2-column cards and age labels.
- Combined search for movies and TV shows (TV shows carry a "TV" label on the poster).
- Combined wishlist (movies and TV shows, TV labelled): heart icon next to the bell, or the three-dot menu on a card.
- Actor page: bio, filmography grouped by year.
- Live TV on the TV Shows page: public playlists plus web fallbacks (ad blocker), automatic source switching, search, category filter, favourites, green/red channel status, and a small window (picture-in-picture).
- Two languages: English and Indonesian (follows the phone language, or pick one in Settings).
- Telegram-style floating bottom bar, a details page with a big Play button, AMOLED black mode, onboarding, and release reminders.
- Liquid glass mode (Settings, off by default): clear glass surfaces and a bottom bar that magnifies like a lens when you press and drag.
- Football tab: free sports channels from around the world, dead channels hidden automatically.
- TV shows open straight on the episode list and resume from the last position.
- Built-in ad blocker.
- In-app updates: the app tells you when a new version is out.

## Install

1. Download `Rulvix.apk` with the button above or from [Releases](https://github.com/RipppXyz/Rulvix/releases).
2. Open the file. If the phone asks about unknown sources, allow it (once).
3. Tap Install.

Later updates show up inside the app.

## Build it yourself

You need JDK 17, Android SDK (platform 37), NDK `28.2.13676358` and CMake `3.22.1`.

```
git clone https://github.com/RipppXyz/Rulvix.git
cd Rulvix
echo "API_KEY=your_tmdb_api_key" >> local.properties
./gradlew assembleDebug
```

A TMDB API key is free: [themoviedb.org](https://www.themoviedb.org/settings/api).

### With GitHub Actions

1. Fork this repo.
2. In Settings, Secrets and variables, Actions, set: `API_KEY`, `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`.
3. Push to `main`, or run the **Build APK** workflow manually. The APK appears in your fork's Releases, and that build checks your fork for updates.

Developer notes are in [DEV_NOTES.md](DEV_NOTES.md) (Indonesian).

## What differs from NoFlix

- New name, icon and red/black theme.
- Movies and TV Show pages with 2-column cards, age labels and wishlist menu.
- Home banner from TMDB daily trending, actor pages, continue watching.
- Live TV with favourites, status dots and PiP.
- English and Indonesian UI.
- Player fixes: buffering spinner, resume after crash, low-RAM mode.
- In-app updates through GitHub Releases, and GitHub Actions build/release workflow.

## Credits

- [NoFlix](https://github.com/zobaer53/NoFlix) by zobaer53, the base of this project.
- [AdblockAndroid](https://github.com/Edsuns/AdblockAndroid) by Edsuns, with the Brave ad-block engine.
- [AdGuard](https://adguard.com/) filter lists.
- [Android YouTube Player](https://github.com/PierfrancescoSoffritti/android-youtube-player) by Pierfrancesco Soffritti.
- Data from [TMDB](https://www.themoviedb.org/). This product uses the TMDB API but is not endorsed or certified by TMDB.

## License

[Apache License 2.0](LICENSE.txt). See also [NOTICE](NOTICE).

## Disclaimer

Rulvix does not host or provide video files. Playback uses third-party sites opened inside the app, and their content is not the developer's responsibility. Use it wisely and according to the law where you live. This project is made for learning.
