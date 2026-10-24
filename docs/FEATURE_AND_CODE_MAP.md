# Source inventory and feature-to-code map

Read before replacing screens. Confirm at build-time because implementations evolve. Paths are relative to app/src/main/java/com/cinefiretv unless specified. Presence of code is NOT automatic proof that the installed TV build includes an enabled feature.

| Existing capability | Primary implementation files | UI redesign rule |
| --- | --- | --- |
| App lifecycle/nav/focus/settings preferences | MainActivity.kt, MainActivityCategories.kt, MainActivityLists.kt, ui/NavRail.kt | Preserve Android Activity state and remote bindings. |
| Home hero, posters, shelved catalogs | MainActivitySpotlight.kt, MainActivityCatalog.kt, MainActivityLists.kt, adapter/ShelfAdapter.kt, adapter/PosterGridAdapter.kt | New hero and 2:3 shelf components without backend rebuild. |
| Live TV categories | MainActivityCategories.kt, adapter/CategoryAdapter.kt | Categories ALWAYS visible on TV. |
| Live Guide and EPG | MainActivityEpg.kt, adapter/LiveGuideAdapter.kt, cache/EpgListCache.kt, data/sync/EpgSyncWorker.kt, data/sync/EpgChannelMapping.kt | Keep program times, sources and category focus; preview cannot overlap grid. |
| Channel/program reminders | reminder/ReminderScheduler.kt, reminder/ReminderBootReceiver.kt, reminder/ReminderAlarmReceiver.kt, cache/ReminderStore.kt | Preserve alarm/boot behavior, not just button labels. |
| DVR/recording | recording/ directory, MainActivityEpg.kt | Verify support per provider; do not create fake recording control. |
| Films/series seasons, episodes, versions and cast | MainActivityLists.kt, MainActivityCast.kt, MainActivityCatalog.kt | Full remote paths through sources/seasons/episode list. |
| Search | MainActivitySearch.kt, ui/OnScreenKeyboard.kt, adapter/SearchResultsAdapter.kt, res/layout/dialog_search.xml | Existing All/Live/Films/Series and indexed EPG; do not invent cast-person indexing. |
| Discover | MainActivityDiscover.kt, TmdbCredentialDialog.kt, MainActivityFindStream.kt | Distinguish metadata-discovered title vs stream actually available. |
| Sports | MainActivitySports.kt, sports/ package, adapter/SportsAdapter.kt | Accurate EPG mapping and source support. |
| Catch Up | MainActivityCatchup.kt, adapter/CatchupAdapter.kt | Existing provider archive rules. |
| Multiview | MainActivityMultiview.kt, res/layout/item_multiview_pane.xml | Retain working decoder/audio behavior; test load before increasing panes. |
| Media3 playback/source variants | MainActivityPlayer.kt, player/PlayerManager.kt, player/PlayerTrackController.kt, StreamResolver.kt | Keep Fire OS 4K buffer/codec changes, source failover, external player. |
| Subtitles | MainActivitySubs.kt, subtitles/SubtitleSearch.kt, subtitles/SubtitleFiles.kt, player/PortugueseSubtitleLanguage.kt | Current PT-BR auto, yellow/black outline, native/external track and offset; future editor separate. |
| Intro/recap skip | MainActivitySkip.kt, skip/ | Existing manual skip, optional auto skip via PREF_SKIP_AUTO. |
| IPTV providers | MainActivityProviders.kt, data/IptvProviderStore.kt, parser/, data/remote/ | No provider credentials in Git. |
| Media servers & network shares | MainActivityJellyfin.kt, MainActivityPlex.kt, MainActivityShares.kt, shares/ | Keep Jellyfin/Silo/Plex and SMB/WebDAV, provider IDs and progress. |
| Plugins/add-ons | MainActivityPlugins.kt, plugin/js/, plugin/stremio/ | Preserve JS/Stremio behavior; no invented Watch Party. |
| Third-party streaming/Find Stream | MainActivityScraper.kt, MainActivityScraperSettings.kt, MainActivityFindStream.kt, scraper/ | Must not misrepresent availability; audit allowed providers. |
| Offline/phone downloads | download/ | Phone capability cannot become a fake TV action. |
| Trakt/Simkl | MainActivityTrakt.kt, MainActivitySimkl.kt, MainActivityWatched.kt | No proprietary CINEFIRETV account, keep legitimate connection paths. |
| Stored state, DB and backup | data/local/, data/backup/BackupManager.kt, cache/ | No schema migration merely for cosmetics; never embed actual backup data. |
| Android Auto | auto/ and tools/CINEFIRETVAndroidAuto/ | Keep parked-only device-specific safety/UX; TV redesign must not break it. |
| App updates | data/update/AppUpdateChecker.kt, MainActivity.kt | PERSONAL_UPDATES_DISABLED must remain effective in personal build. |

## Torrent restriction: important audit finding

Past user requirement: no torrent playback. Current MainActivityPlugins.kt includes a resolveTorrentStream method that ALWAYS returns a failure saying torrent/magnet playback is disabled. However MainActivityPlayer.kt, MainActivityPlugins.kt, StreamResolver.kt and debrid/DebridManager.kt still reference magnet/torrent result paths and outdated TorrentEngine comments. This is a residual code-level surface and should be reviewed and tested; do not assume no torrent route exists purely because an engine directory was removed. Do not reintroduce local BitTorrent, peer downloads or torrent playback during the UI refactor. Any debrid and magnet metadata routing needs explicit review against the user's restriction.

## Actual user configuration and source counts are deliberately absent

A historical backup inventory recorded eight IPTV sources and fifteen EPG inputs. Exact usernames/passwords/URLs, TV watch history, installed addon URLs, TMDB key, router settings and generated stream links belong only in authorized private device state. The application should load them from its own persisted configuration, not from hard-coded repo defaults.
