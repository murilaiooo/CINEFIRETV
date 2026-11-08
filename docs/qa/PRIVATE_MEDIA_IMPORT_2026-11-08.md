# Private media sources integration, 2026-11-08

## Scope

User supplied two private lists. The source links, playlists, provider credentials and device backups are intentionally **not committed** to GitHub. Initial integration and QA were performed on `emulator-5554` (`com.lumora.debug`); the subsequent explicitly authorized release build was installed and opened on the physical Hisense Fire TV. See the deployment notes below.

## Imported and preserved

- Private Live TV input: 257 rows. Imported **256** valid-pattern `zLive` HLS URLs and excluded the row explicitly labelled broken. Generated a private on-device M3U with explicit LIVE type and basic categories. The existing 9 IPTV providers, media/plugin data and hidden-channel decisions were retained. One additional, stable-id M3U provider appears in Settings (`zLive (canais verificados)`, 10 configured providers total).
- New movies: **3,256** title/year/TMDB/movie URL records in the supplementary list; only entries with a supplied HLS link are imported. **5,614** without a confirmed link are not assigned a source. A private overlay index merges with **814** existing packaged movie links, for **4,070** indexed TMDB movie sources in the emulator. Existing movie sources take precedence on duplicate IDs.
- Existing Live TV version grouping now treats trailing `Backup`, `Backup 3` and `Test` as alternate-feed designators instead of independent cards, preserving raw names in the version/failover picker. Among the 256 imported stream URLs, group processing showed **242** cards and **10** groups with alternate URLs. Existing channels from other providers may gain additional versions.
- The prior debug-profile app state, databases and files were backed up under Git-ignored `private/imports/20261108/` before modification and checksum verified. Import is additive and repeatable; the stable source ID prevents duplicate provider creation.

## Automated verification

- `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest`: PASS, **563** unit tests, zero failures/errors; debug and instrumentation APK builds PASS.
- `privateimport`: PASS (`addedMovieLinks=3256`, `totalMovieLinks=4070`, `liveImported=256`, `liveCards=242`, `alternateGroups=10`, providers 9→10 on first import).
- Fresh-process `privateverify`: PASS (`providersBefore=10`, `providersAfter=10`), confirms persisted provider, M3U parsing and 256 source-tagged Live TV entries in the merged catalog, with imported versions/cards accessible.
- `privateprobe` checks three new movie sources and three new live URLs with the app's Media3-independent HLS/segment probe. Source mapping and `Cinejoy` version-chip metadata: PASS. The six network checks returned **UNKNOWN** in the emulator, so media-byte delivery and actual playback are **not confirmed**. UNKNOWN does not imply that a source is dead; the source server, connectivity, DRM/codec and stream availability remain outside this check.
- `topheader`: PASS (same seven navigation buttons, Live/Movies/Series/Home/Sports, no duplicate headers). `nativelifecycle`: PASS (Home/Movies/Series D-pad, Series → Back → Home, three launcher resumes, no hidden focus). `privateverify` rerun after these checks: PASS.

## Architecture and limits

- The app continues using the existing per-source version picker and failover; no duplicate top-level cards are necessary for alternate Live feeds.
- Supplemental movie links are read from the app-specific private `files/imports/cinejoy_movie_sources.txt` on cold launch. The new M3U provider refers to app-specific `files/imports/zlive_verified.m3u`. Their bytes are *not* in the APK or repository.
- On 2026-11-08 the user explicitly authorized deployment to the physical Hisense Fire TV. The **signed CINEFIRETV `5.8-cinefire.3` (versionCode `5814`)** was compiled, verified against the existing installed release certificate, and installed with `adb install -r` without uninstalling or clearing data. The app was opened on the TV, and its startup log confirmed the private playlist initialization with **256** entries. The TV is running the updated `com.lumora` release.
- The two private import files were transferred to the release app's private external files directory before the first launch and verified using SHA-256. The app automatically registered the new Live M3U source alongside all existing providers and consumed the additional movie index from the same private directory. These files are **not embedded in the APK**, and must be transferred separately when setting up another device.
- A fresh backup was exported from the TV immediately before installing; a second export after installing confirmed **all 9 prior IPTV providers were unchanged**, plus **1 new Live provider**, with **15 EPG sources, 2 favorite series and 20 user files** retained. Both exports and the previous installed APK backup are private under `private/imports/20261108/tv-before-deploy/`.
- The app's updated TV activity was confirmed as resumed/foreground, with no observed AndroidRuntime fatal exception during the installation smoke test. Playback of all individual streams on TV was **not** claimed or exhaustively tested; earlier six emulator media probes were UNKNOWN.
