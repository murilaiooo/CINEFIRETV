# Cinejoy catalog and Android TV verification

2026-11-07 · Windows local checkout · Lumora_FireTV7_API28 · Android 9/API 28 · 1920 × 1080 at 320 dpi.

[Browser research and design measurements](../research/CINEJOY_REFERENCE_2026-11-06.md) cover the EGO Lite visit, the public request evidence and the parts of Cinejoy's implementation that could be observed. The site used TMDB for the primary discovery and provider catalog and requested additional themed lists from a separate list manifest.

## Catalog and playback

- The native Android TV Home, Movies and Series routes share a typed, paginated metadata repository. TMDB provides artwork, search, rankings, dates, genres, and title/episode IDs. The catalog presents provider classifications from TMDB/JustWatch for the selected region. Classification is separate from the app's ability to play an item. [TMDB Discover](https://developer.themoviedb.org/reference/discover-movie) · [TMDB Watch Providers](https://developer.themoviedb.org/reference/watch-providers-movie-list)
- TMDB identities are scoped to movie or series. Catalog entries carry no stream URL. Selecting a title opens the existing detail flow, which checks configured sources, resolves versions and exposes available playback or an unavailable state. Metadata-only series retain season navigation. Existing source-backed episode queues keep their playback metadata and direct sources.
- The browsing path uses bounded metadata pages, cancellable requests, a persistent 32 MiB/256-entry cache and up to seven days of fallback data. The artwork loader cancels recycled requests, bounds concurrent downloads and downsampling, and shares a bounded bitmap cache. Search, filters and pagination query the service incrementally. The service exposes up to 500 pages per query.
- Editorial award picks are selected from documented Academy Awards and Television Academy winners, joined to TMDB IDs. The Home also surfaces TMDB genre collections and history-based recommendations when a suitable viewing history exists. [Academy Awards database](https://www.oscars.org/oscars/awards-databases) · [Television Academy awards search](https://www.televisionacademy.com/awards/nominees-winners)
- TV ao vivo is a first-level action in the native top bar. It opens the existing Live TV surface or its setup state. Source libraries, source search and existing Settings remain accessible. The layout uses the native Android Views/RecyclerView shell and keeps the existing favorites, history, filters and source stores.

## Visual comparison

| Surface | Browser reference | Native adaptation |
| --- | --- | --- |
| Home | Title art and synopsis on a cinematic hero, actions below, seven carousel indicators, first shelf heading near y831 at 1920px wide | 32dp TV-safe gutters, first shelf near y856 at 1920 × 1080, a 72dp top navigation band and a 342dp hero. Midnight Sapphire actions and independent D-pad focus. The requested top-level Live TV sits alongside Home, Movies and Series. My List was excluded from the redesign at the user's request. |
| Provider shelf | Square logos with labels and a rounded hover state | Rounded 56dp service logos, 82dp tiles and a 12dp gap. A fixed sapphire focus outline makes horizontal navigation readable from a sofa. Logos, order and regional availability come from the provider directory. |
| Provider grid | Persistent service heading, movie/series switch, portrait posters | Same service identity across types, a separate active type and focus outline, filters for genre, year, ranking, service and region, and seven portrait columns. |
| Movies and Series | Featured artwork, filter controls, upcoming/airing row, catalog grid | Native hero, remote-friendly filters and collections picker, upcoming film landscapes and airing series, then seven 2:3 portrait columns. Focusable pagination replaces browser infinite scroll. |
| Search and details | Search overlay and dedicated detail pages | Native D-pad keyboard and existing native details, seasons and player. Both support returning to browsing. |

Private evidence lives in `private/cinejoy-20261106/`. `before-loaded.png` records the earlier app. The numbered EGO Lite images record Cinejoy. `delivery-captures/` records the final emulator browse and integration runs, and `final-sourcefree-captures/` records the independently installed QA profile. The independent visual reviewer flagged header overlap, provider selection ambiguity and captures made before artwork arrived. The final comparison uses the corrected navigation band and active provider type. The focused rail now aligns below the header with its heading, focus outline and metadata in frame. Card captions reserve two lines with Android fallback-font spacing.

## Verification

The five-minute Android 9 navigation run on the pre-polish build reported 2,655 key events, 301 rounds, 79 exact detail returns, real repeated key-down events and successful Home, provider, Movies and Series traversal. It ran in one activity without restarting it.

Two isolated catalog runs passed with zero playback channels. Home, Movies and Series loaded TMDB content, a movie detail showed unavailable playback and returned to the originating card, and Live TV exposed its setup state.

| Check | Local result |
| --- | --- |
| Debug APK, Android test APK and JVM suite | Build passed. 516 JVM tests in 73 suites, zero failures, errors or skipped tests. |
| Native browsing with the safe navigation band | Two-minute run passed with 1,268 D-pad events, 139 rounds and 38 exact returns. The final APK then passed 685 events, 71 rounds and 21 exact returns over one minute. The final run selected the featured carousel indicator, reached the provider row header from a card and exercised real repeated key-down events. |
| Filter and detail integration | The final 87-key run opened an editorial collection and exercised genre, year, regional round trip, ranking, provider filtering and type switching, pagination, native keyboard, search results, seasons and three exact detail returns. |
| Hardware Search, Settings and Live TV | 29-key integration passed. Hardware Search opened the native keyboard, D-pad changed keyboard focus and Back dismissed it. Settings and source search returned to the originating catalog card. Live TV opened the existing screen with configured channels and accepted repeated D-pad navigation. |
| Existing playback boundary | An 8-key test matched a catalog film by TMDB ID to a local MP4 source, started Media3 playback, returned to details and restored the originating catalog card. |
| Independent catalog | The separately installed `com.lumora.catalogqa` profile passed with zero configured playback sources and zero playback channels. |
| Data failure modes | The JVM suite exercises cold request failure, stale-cache recovery, malformed responses, key rotation, deduplication and eviction. |


## Reproduce locally

Use the repository's configured JDK 17 and Android SDK. Build with:

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest --offline --no-daemon --max-workers=1
.\gradlew.bat :app:assembleQa :app:assembleQaAndroidTest -PcatalogIsolatedQa=true --offline --no-daemon --max-workers=1
```

Install the matching app and test APKs only on `emulator-5554`. Select `catalog` with `-e durationSeconds 300`, `catalogcontrols`, `catalogintegration`, or `catalogplayback`:

```powershell
adb -s emulator-5554 shell am instrument -w -e testMode catalogcontrols com.lumora.debug.test/com.lumora.qa.Issue20ViewStressInstrumentation
adb -s emulator-5554 shell am instrument -w -e testMode catalogsourcefree com.lumora.catalogqa.test/com.lumora.qa.Issue20ViewStressInstrumentation
```

A passing run emits both `summary=PASS` and `INSTRUMENTATION_CODE: -1`. The playback case reuses the existing [local MP4 fixture](ISSUE20_SYNTHETIC_PLAYBACK_QA.md). Its source is attached only to the activity's in-memory source list for the duration of the test. It exercises the real TMDB-ID match, detail and Media3 playback path.

## Boundaries

- Discovery depends on configured TMDB API credentials and the provider data available for the selected region. An offline first launch with an empty cache needs a connection. Automated repository tests cover stale cache and failed-request behavior.
- The editorial picks and native details differ from Cinejoy's external themed lists and website layout. Source-category exclusions still apply in the existing source libraries. The metadata catalog excludes TMDB adult entries. Provider logos and title lists change as the metadata service updates.
- This verification scope is the API 28 emulator, a controlled local playback fixture and the documented Live TV checks. Physical Hisense rendering, real external provider and media-server playback, source-specific DRM and device performance were outside this run. Live TV browsing was exercised with configured channels. The current playback proof is the local fixture. One populated-emulator PSS snapshot was approximately 223 MiB and does not characterize hardware memory or frame-time performance.

## Imported movie-link experiment (separate branch, 2026-11-07)

Branch: `codex/movie-link-import-20261107`. This experiment is **not** merged into `main`.
The actual user-supplied `cinejoy-top1000-links.txt` was bundled byte-for-byte into the
app assets, with the original `docs/` copy left untouched and untracked.

- 814 distinct HTTPS HLS URLs keyed to movie TMDB IDs, all parsed without inventing a link.
- 178 titles have no confirmed URL and 8 have no record. No URL is assigned to them.
- Metadata discovery and all installed IPTV/plugin/Stremio/servers remain separate. Imported films
  appear as an additional source in the existing film detail/version flow. Original sources win
  default ordering when there is an existing library match.
- Verified original and APK asset file SHA-256 hashes match.
- `app:testDebugUnitTest`: **520 tests, 74 suites, 0 failures**.
- `catalogintegration`: **PASS**, 29 keys; hardware search, Settings, source search,
  exact return, separated Live TV and D-pad navigation.
- `catalogcontrols`: **PASS**, 85 keys; collection, genre, year, region, sorting,
  provider and series switching, pagination/focus, native keyboard/search, seasons and three
  exact detail returns.
- Manual real-data emulator test: searched "The Dark Knight", selected TMDB movie 155
  localized as "O Cavaleiro das Trevas", opened the actual movie detail with "Cinejoy"
  source and pressed Play. Media3 failed with `ERROR_CODE_IO_BAD_HTTP_STATUS / 404`.
- Desktop HTTP checks: six widely separated supplied URLs returned 404 with the supplied
  `Referer` and `Origin`, and curl with browser User-Agent and both headers also returned
  HTTP 404 + response body `Removed`. This is server-side rejection, not a missing TMDB
  association or Media3 decoder issue. **No external stream playback was confirmed.**
- No TV installation, backup restoration, provider reconfiguration, or destructive operation.

Do not promote this experimental source to the production main branch on the assumption that
these third-party links are playable or that their reuse is authorized. Obtain a permitted,
currently working source feed before production activation.

## Correction and confirmed playable streams (2026-11-07)

**This section supersedes the earlier first-pass HTTP 404 and "no external playback"
statements in the experiment section above.** The source URLs were not stale.

### Exact root cause

The user-supplied header instructions contained a malformed HTTP Origin:
`Origin: https://cinejoy.pk/` (trailing slash). HTTP Origin must be only
scheme plus authority. With `Referer: https://cinejoy.pk/` unchanged:

- `Origin: https://cinejoy.pk/` -> HTTP 404, body `Removed`
- `Origin: https://cinejoy.pk` -> HTTP 200 for the **same** master.m3u8
- Actual EGO-LITE browser Network protocol inspection showed the original
  Spider-Verse master URL unchanged, with HTTP 200 for the master, 360p and
  1080p playlists, initialization objects and audio/video segments.
- The user-supplied movie manifest is byte-identical to the bundled index.
- On a real-data, sequential HTTP GET audit of every supplied master manifest:
  **814/814 HTTP 200, zero failures**. This confirms the manifests, not
  that every media segment of every film has been downloaded or decoded.

### Android verification with corrected Origin

- Corrected `ImportedMovieSources.sourceFor` header in the app source and
  updated the JVM regression test to assert no trailing slash.
- `:app:assembleDebug :app:testDebugUnitTest` -> **BUILD SUCCESSFUL**;
  520 JVM tests, 74 suites, zero failures.
- The emulator initially had a DNS/network outage, unrelated to the stream.
  Restarted only the emulator with explicit DNS; networking became validated
  again. No data reset or physical TV interaction.
- Existing local debug HLS lab, Android 9 API 28, **six real third-party
  movie HLS URLs**: The Dark Knight, Interstellar, The Shawshank Redemption,
  Inception, Whiplash and Spider-Man: Into the Spider-Verse all reached
  Media3 `state=READY` and `playing=true` without an observed playback error.
- Full user-facing navigation: Search `The Dark Knight` -> select localized
  catalog title `O Cavaleiro das Trevas` (TMDB 155) -> Detail ->
  `Reproduzir` -> Media3 video. Two 1920x1080 real emulator screenshots
  four seconds apart differed in video content (mean absolute RGB change
  of 13.6 / 37.48 / 41.87), and the player error log was empty.
- Instrumentation on corrected debug build: `catalogintegration` PASS
  (29 keys, Live TV separation, search, settings, source search, focus);
  `catalogcontrols` PASS (87 keys, categories, filters, provider switch,
  seasons and three exact detail returns).
- No mocked video sources, synthetic URLs, provider modifications, TV install,
  `main` merge, backup restore or deletion of local untracked files.

These findings establish technical playback in the Android emulator for six
samples, not license or long-term CDN availability. The integration remains
on `codex/movie-link-import-20261107` for user testing.

### Release artifact prepared

- `:app:assembleRelease --offline --no-daemon --max-workers=1`: **BUILD SUCCESSFUL**.
- `app/build/outputs/apk/release/app-release.apk`: **13,063,691 bytes**, built 2026-11-07.
- APK signature verified using Android APK Signature Scheme v2, one existing signer
  (`CN=Lumora V2 Personal`). Not an unsigned test package.
- Verified the actual user-supplied index is included at
  `assets/cinejoy_movie_sources.txt` (**109,752 bytes**) in the signed release.
- The release was **not installed on the physical Hisense**; the `main` branch and
  installed TV data are unchanged.
