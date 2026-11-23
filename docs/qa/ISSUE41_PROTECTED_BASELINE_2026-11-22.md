# Issue #41 protected baseline and migration ledger

## Verified baseline

| Check | Result | Evidence |
| --- | --- | --- |
| Source alignment | PASS | Windows `main` advanced from `d453b8c` to GitHub `daab52538b341393565f24046deb43677c6606e0`. The seven incoming commits changed only the four NEXT contract documents. |
| BASE-001 release identity | PASS | API 28 signature validation confirmed `com.lumora`, 10.0.3, code 10003. Both the preserved APK and the emulator readback hash to `5852A6B622A410BE3B9E6B26C58BDA784C012112CD2D0B2F0304AE4E0C1A0F18`. Signer SHA-256 is `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`. |
| BASE-001 private checkpoint | PASS for the available artifacts | The APK and two historical JSON exports were copied to `private/qa/issue41-20261122/`. Their copies match the source SHA-256 hashes and the exports passed the app integrity check. A fresh 244,436-byte export from the installed 10.0.3 emulator app was taken using Settings → Backup → Export with the D-pad. Its device and host SHA-256 matched and the embedded checksum passed. |
| Device scope | PASS | Android 9/API 28 `ranchu`, AVD `Lumora_FireTV7_API28`, serial `emulator-5554`. The Hisense 10.0.3 baseline is the [documented November 9 observation](../CURRENT_TV_BASELINE.md). The physical device was untouched. |
| JVM baseline | PASS | 565 tests, 0 failures, 0 errors, 0 skipped. This is the JVM task result. Debug APK packaging in the same invocation subsequently hit a Windows JDK 17 GC-thread access violation. |
| Android packaging | PASS | Temurin JDK 21 built `:app:assembleDebug` in 2m 48s and the dedicated `:app:assembleQa :app:assembleQaAndroidTest` build in 4m 24s. A combined verification rerun exited 0 in 41s. |
| Basic restore rehearsal | PASS | The existing API 28 `com.lumora.qa` build ran twice. Each run exported 1,928 bytes and restored one synthetic provider and ten settings. Both runs confirmed the populated-store prompt and rejected a tampered checksum before mutation. |
| Isolated export restore | PASS for populated sections | Two historical runs and one run with the fresh **emulator** export matched IPTV providers, settings, scraper settings, EPG sources, favorite series, full preferences and installed files. Zero mismatches. Media servers, custom groups, favorite channels, Room watch history, recording storage and recording schedules were empty in both input files. |
| MIG-001 full data preservation | PARTIAL | The current version-1 app export covers selected stores. The newest located **physical-TV** JSON export predates installation of 10.0.1. See the coverage gaps below. |
| Rollback rehearsal | NOT RUN | The preserved APK can serve as a same-signer recovery reference. A forward-version rebuild from its source and a state-retaining emulator upgrade are still required. |
| SEC-001 | PARTIAL | Pinned reference code and license files were inspected. No reference code or artwork entered the patch. The root license and release rights still require resolution. |

One read-only sample from the existing 10.0.3 emulator process measured **137,333 KiB PSS**, including **82,341 KiB native heap PSS** and **24,756 KiB Dalvik heap PSS**. The emulator reported **2,046,740 KiB total RAM**. A single bring-to-foreground `am start -W` measured **442 ms TotalTime** and **489 ms WaitTime**. The process was already running. The route and workload were uncontrolled. Use a controlled fixture and repeated measurements before deriving a threshold or comparing frameworks.

## Navigation findings for #42 and #47

The signed 10.0.3 APK ran Home → Sports → Back → Movies → Series → Search → Back → Settings → Back → Live using emulator D-pad input in the same app process. The loading header displayed Movies and Series before Sports. The settled header moved Sports ahead of both and used the English label `Sports` in the Portuguese UI. From the Series header, opening Search and pressing Back returned to the Series hero's Play control. The route survived, but focus moved away from the Search action. In Live, one Up from the first card did not reach the top bar. The subsequent Right and OK presses selected a shelf item and opened the player. Back returned to the selected Live card. Playback and the 100-cycle/60-minute acceptance gates remain unverified.

Private captures are under `private/qa/issue41-20261122/` with the `emulator-10003-` prefix. Keep them out of Git and issue attachments.

## Persistence inventory and restore gaps

| Data | Authoritative store | Version-1 app export and compatibility gate |
| --- | --- | --- |
| IPTV playlists, provider IDs, ordering and credentials | `IptvProviderStore` in `iptv_prefs`. Local file paths and Android SAF URI grants can also be required. | Provider configs are serialized. Rehearse the matching files and URI access independently, including two playlist entries with the same display name. |
| Personal server sessions | `MediaServerStore` in `iptv_prefs` | Explicit server records and preferences include credentials. Verify that tokens, alternate URLs and provider IDs survive in a synthetic round trip. |
| Favorites and hidden channels | `FavoritesStore` and `LiveChannelHideStore` in `iptv_prefs` | Favorites have typed sections. Hidden channel keys travel in `allPreferences`. Keep identity encodings stable. A populated fixture must verify that another provider with the same display name stays visible. |
| Progress and watched state | Room `watch_history` plus `PlaybackPositionStore` (`playback_positions.json`) and `WatchedStore` (`watched_marks.txt`) | Room history is exported. File-based resume positions, episode snapshots, and watched marks are omitted. Their application readers and pending writes need coordinated restore tests. |
| Local playback and reminder state | `recently_played.json`, `reminders.json`, Room recordings and `downloads.json` | The JSON carries scheduled recordings and some storage configuration. Recent Live IDs, reminders, completed recording metadata and download manifests need separate preservation and stable file locations. |
| Search and catalog | `search_recents`, `catalog_discovery`, runtime focus/query state, bundled `cinejoy_series_sources.txt`, and derived provider/addon caches | Search recents and catalog discovery preferences are outside `allPreferences`. Runtime query and focus require their own versioned state contract. Preserve bundled inputs and source IDs. Cached derivations can be rebuilt when their authoritative inputs survive. |
| Sports, subtitles, audio and display | `iptv_prefs` through `SportsConfig`, `PlayerManager`, and `AvOffsetManager` | The full preferences section carries these values. An export must be private because Sports credentials and account/session data can be present. |
| Plugins, addons, and scraper/TMDB settings | `plugin_prefs`, `lumora_scraper_prefs`, `stremio_addons/`, `plugin_scripts/` | The three full preference stores and two installed-content directories participate. The export omits user files at or above 2 MiB. Stored addon/scraper credentials, enabled state, and paths need isolated verification. |
| EPG, groups and work schedules | Room v6, with migrations 1→2→3→4→5→6 | The export carries EPG source configs and custom groups. Derived EPG programs, OS work state, and device-specific recording grants need an explicit recreate/preserve decision. |

`ProductionLocalRestore` is an independent release startup path for a locally supplied ZIP. It validates each archive entry during extraction and writes directly into the live data directory. A late bad entry or write failure can leave earlier files replaced, and a retained archive is retried on startup. Treat it as a legacy transfer path until bounded validation, staging, recoverable commit and idempotence have been proved on an isolated package. A populated production install requires a stronger safety invariant than a successful import on a clean UID.

## ADR: preserve the storage contract and replace subsystems incrementally

Status is **provisional** pending full MIG-001 and controlled comparison on API 28.

| Strategy | Tradeoff |
| --- | --- |
| Incremental replacement inside the native Views shell | Retains the existing Android 9 entry points, RecyclerView focus routes, Media3, package and Room migrations. Allows one independently reversible catalog–details–player slice with measured focus and resource use. Existing activity coupling must be actively reduced along subsystem boundaries. |
| Modular rebuild with a new shell and data model | Cleaner ownership from day one. Expands simultaneous changes to navigation, player lifecycle and source identity, including file-backed stores beyond the current backup contract. Requires full parity first and a tested route back. |
| Mixed Views/Compose | Allows a targeted isolated screen experiment. Introduces another focus and state lifecycle at the View boundary, requiring exact Back and large-font proof and a same-workload memory comparison. No applicable measurement currently justifies that dependency. |

Use incremental replacement for the first vertical slice while holding Android storage readers, key encodings, package and authorities stable. Extract explicit catalog, source, player and navigation boundaries. Introduce a new schema only when a fixture covers the old and new readers, re-import is deterministic, and a forward-version recovery binary can still read the resulting state. The first framework comparison should capture cold/warm startup, D-pad p50/p95, PSS, decoded first-frame time and focus restoration on the same fixture. The single PSS sample above is for context.

## Pinned provenance

| Reference | License evidence | Behavior studied |
| --- | --- | --- |
| [NuvioTV AddonRepositoryImpl.kt at a740755](https://github.com/NuvioMedia/NuvioTV/blob/a740755e0f5a43874b3fee1ac808fdfc4c3884e7/app/src/main/java/com/nuvio/tv/data/repository/AddonRepositoryImpl.kt) | [GPLv3](https://github.com/NuvioMedia/NuvioTV/blob/a740755e0f5a43874b3fee1ac808fdfc4c3884e7/LICENSE) | Persists installed URLs, names and enablement separately from a TTL manifest cache. Inspect the cache refresh lock and disabled placeholders. Preserve CINEFIRETV identities and keep provider URLs out of diagnostic logs. |
| [IPVIO PlaylistStore.kt at f4a0360](https://github.com/Emrodev/IPVIO-Stream/blob/f4a0360665db92d303b3cca4c55776b56f060256/app/src/main/java/com/ipvio/stream/PlaylistStore.kt) | [GPLv3](https://github.com/Emrodev/IPVIO-Stream/blob/f4a0360665db92d303b3cca4c55776b56f060256/LICENSE) | Tracks cached playlist generations and computes filtered views separately from raw channels. Multiple collections and per-collection refresh inform an adapter-backed design without copying the singleton. |
| CINEFIRETV `d453b8c`, `BackupManager.kt`, `ProductionLocalRestore.kt`, `LumoraDatabase.kt` | [Upstream Lumora notice and PolyForm Noncommercial 1.0.0](https://github.com/LumoraPlayer/Lumora/blob/93b73251f7a89f1ea265b23208d10a7b8564aa13/LICENSE) | Preserve source attribution and existing wire formats. The tracked CINEFIRETV `LICENSE` is two bytes. The exact imported snapshot and redistribution rights need separate provenance review. |

## Rehearsal and recovery

The app's checksum verifies integrity of the raw JSON text with the checksum field blanked. The SHA-256 checkpoint protects against accidental file replacement. Neither encrypts a backup. Keep JSON and APK artifacts under the ignored local `private/` directory.

The historical replay runner uses `-PmigrationIsolatedQa=true` to build `:app:assembleQa :app:assembleQaAndroidTest`. It requires `com.lumora.migrationqa` and its test APK on `emulator-5554`, and stages the historical backup into that package's private cache via `tools/qa_issue41_historical_restore.ps1`. It imports without opening the UI and re-exports in-process. The result reports section names and marks mismatches and absent data explicitly. The input and temporary output files are removed by the probe. Imported state is held by the dedicated QA UID for inspection.

For an in-place recovery rehearsal, build the known-good source with a versionCode greater than the package installed in the isolated target, verify the signer, perform an update and compare before/after data at every listed store. Keep the original APK available as a reference. A same-signer lower versionCode may be rejected by Android. Any schema change must also keep its older data readable or provide a tested forward-port of the older application behavior. Keep the production UID and physical TV outside the rehearsal.

## Resume from this checkpoint

- Issue #41 is open. The verified baseline is `daab525` and the review branch is `codex/issue41-protected-baseline`. The branch contains a QA-only package, test runner, PowerShell driver and this ledger. Production data schemas and playback behavior are unchanged.
- Emulator `emulator-5554` is running API 28. The release `com.lumora` remains 10.0.3 / 10003 and is in the foreground after leaving Backup with Back. The separate migration app and instrumentation are installed. Test input cleanup was confirmed. The QA UID retains restored state from the replay runs.
- Next executable step is to build a full synthetic fixture containing the six empty sections plus local playlist files, search recents, watched marks, resume positions, reminders, and a same-name favorite/hidden channel pair. Run it in a fresh isolated UID to establish a complete before/after comparison. Cover the file-backed state with its actual readers and exercise same-signer forward update and recovery. A current complete physical-state export remains unavailable under the no-physical-access boundary.
- Once the preservation and rollback gate passes, start #42 with one vertical slice. Reproduce the loading/settled header mismatch and Search focus return with the pinned Nuvio stable-row/content-key model as a behavioral reference. Keep focus identity independent of the selected tab and visual order.
