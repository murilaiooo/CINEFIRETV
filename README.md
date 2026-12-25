<p align="center"><img src="docs/images/banner.png" alt="CINEFIRETV: live TV, films and series on Android TV and Fire TV" width="100%"></p>

<p align="center"><b>English</b> · <a href="README.pt-BR.md">Português</a></p>

# CINEFIRETV

A remote-first player for Android TV and Fire TV. It brings the live channels, films, series and media servers you configure together in one interface built for the sofa.

The app ships without accounts, playlists or service keys. You add your own sources, and they stay on your device.

<img src="docs/images/home.en.webp" alt="Animation: the remote moves from the Home banner to the services and the trending films and series" width="100%">

> The screens on this page are real captures of the app on an Android 9 TV emulator. Every film, series, channel, service and team in them is fictional, with artwork drawn by a script for this page.

## Features

### Films

A large banner, then shelves by genre, year, popularity, service and collection. Each title keeps its watch progress.

<img src="docs/images/movies.en.webp" alt="Films screen with a banner for North of Nowhere, filter buttons and a shelf of upcoming titles" width="100%">

### Series

Seasons, episodes and the next one to watch, with what you have already seen marked.

| Shelves | Series page | Episodes |
| --- | --- | --- |
| <img src="docs/images/series.en.webp" alt="TV Shows screen with the shelves Currently Airing and Popular" width="100%"> | <img src="docs/images/title.en.webp" alt="Page of the series Night Couriers with rating, synopsis and seasons" width="100%"> | <img src="docs/images/episodes.en.webp" alt="Episode list of season 1 with the first episode highlighted" width="100%"> |

### Live TV

Channels in full-width shelves by category, with the ones you watched last at the top. Programme information appears when you add a guide.

<img src="docs/images/live.en.webp" alt="Live TV with the shelves Recently Played and Sports and a logo for each channel" width="100%">

### Player

Subtitles, audio tracks, quality, picture fit, speed, resume and several channels on one screen. When a title has several sources, the app asks them what they serve before opening one, and moves on when a source is silent.

<img src="docs/images/player.en.webp" alt="Animation: the player controls appear over a live channel and the remote changes to the next one" width="100%">

### One search for everything

Channels, films and series in the same results. Going back returns to the same query, result and position.

<img src="docs/images/search.en.webp" alt="Animation: typing comet on the search screen brings up a series and a film" width="100%">

### Sports

The schedule and live scores, matched to the channels you have.

<img src="docs/images/sports.en.webp" alt="Live sports screen with a featured match, its score and the list of games in progress" width="100%">

### Your sources

M3U, Xtream, Stalker, Jellyfin, Plex, SMB, WebDAV and compatible add-ons, all working together. Each one can be turned on for TV, films or series. Settings, sources and history can be backed up and restored.

<img src="docs/images/settings.en.webp" alt="Settings with the provider list and switches for TV, films and series on each source" width="100%">

## Install and update

Download the APK from [Releases](https://github.com/murilaiooo/CINEFIRETV/releases) and install it on the TV. After that the app checks this page for new versions, and Settings, About has a manual check. An update is installed over the current version, so sources, favourites, history and settings stay.

Do not uninstall the old version first: uninstalling erases that data.

Film and series artwork and descriptions come from TMDB. The published APK has no TMDB key, so the app asks for your own free key when it needs one.

## Build

Requires JDK 17 or later and the Android SDK.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

The plugin-engine tests need the QuickJS native library. They are skipped on a computer without it and run on an Android emulator instead (`-e testMode jsplugins`).

`tools/build-verified-release-win.cmd` runs the unit tests and builds the signed release. Signing material is read from local files that Git ignores. Service keys enter an APK only with `-PembedServiceKeys=true`, and an APK built that way must never be published.

The package name stays `com.lumora`. Changing it would cut existing installations off from their data and updates.

## Visual identity

The **Midnight Sapphire** design uses a near-black navy canvas, soft sapphire actions, bright D-pad focus and distinct live-status red. A custom open-C/play symbol appears in the app icon, TV launcher banner and navigation.

| Role | Color |
| --- | --- |
| Canvas | `#080D18` |
| Surface | `#161E2E` |
| Primary action | `#98AFFF` |
| Focus | `#D4E0FF` |
| Main text | `#F5F7FD` |
| Live status | `#F06472` |

See [DESIGN.md](DESIGN.md) for tokens, typography, components and focus rules.

## Documentation

| Document | Subject |
| --- | --- |
| [DESIGN.md](DESIGN.md) | Tokens, type, components and focus rules |
| [Feature map](docs/FEATURE_AND_CODE_MAP.md) | Which module does what |
| [Product decisions](docs/PROJECT_DECISIONS.md) | Accepted behaviour and compatibility |
| [Operations and recovery](docs/OPERATIONS_AND_RECOVERY.md) | Backup, signing and safe upgrades |
| [Playback findings](docs/PLAYBACK_AND_DEVICE_FINDINGS.md) | Fire OS and Media3 observations |
| [Security and provenance](docs/SECURITY_AND_PROVENANCE.md) | Source lineage and privacy rules |
| [Changelog](CHANGELOG.md) | What changed in each version |

## Credits and licence

CINEFIRETV is a modified version of [Lumora](https://github.com/LumoraPlayer/Lumora) by LumoraPlayer, and a large part of the code comes from that project. Original copyright notices are kept. It is distributed under the same [PolyForm Noncommercial License 1.0.0](LICENSE): noncommercial use only. See [NOTICE.md](NOTICE.md).

This project grants no rights to third-party media, services or trademarks.
