# Daily featured movies on CINEFIRETV Home (2026-11-09)

The native Home carousel uses the public TMDB `/trending/movie/day` ranking, taking the first seven titles and rotating the visible highlight every 12 seconds. This feature is independent of stream availability and of the owner's media providers.

## New daily behavior (build 5821)

- Check for a new **local calendar day** on Home entry, on app foreground return to Home, and at most **15 minutes after the date changes** if Home remains open overnight.
- Fetch the latest TMDB top seven on the first successful check of each day. **Bypass the 30-minute cache for that daily fetch** so a request made just after midnight never reuses yesterday's still-fresh response.
- Persist the successful date per region/type in private app preferences. Do not re-fetch merely because the 12-second carousel rotation advances.
- Update the `Trending Movies` shelf together with the hero when fresh TMDB data arrives. Reuse retained metadata/logos for film identities that stay in the list, and retain the previously selected film when it changes position.
- If TMDB is unavailable, keep the visible hero untouched. A prior disk snapshot can populate an empty Home on an offline launch. **A cache fallback never counts as a successful daily update.**
- Avoid request floods: after a failed attempt, wait one hour to retry while Home is visible; requests from other movie catalog screens still follow their own cache rules.
- No new channel playlists, private provider data, hidden-channel decisions or favorites are touched by this change.
- The polling coroutine belongs to the Activity scope and runs only when the native Home is shown in the foreground. There is no persistent OS background job, so an app that is closed or suspended checks again on its next Home visit.

## Implementation and tests

- `CatalogHeroDailyPolicy.kt`: local-calendar date, 1-hour retry gate and stable highlight index.
- `CatalogBrowserView.kt`: first-visit checks, foreground Home poll, TMDB refresh and fallback.
- `CatalogRepository.kt`: optional `forceRefresh` bypasses recent disk cache for the daily hero only.
- `CatalogHeroView.kt`: preserve the highlighted film across ranking changes.
- `CatalogHeroDailyPolicyTest.kt` and `CatalogRepositoryTest.kt`: midnight rollover, success suppression, retry bounds, selection stability, forced fresh fetch and offline fallback.
- Build/test logs and crash diagnostics kept privately under `private/builds/20261109-hero-daily/`.

## Validation status: BLOCKED, not ready for release

The first Gradle invocation completed `:app:testDebugUnitTest` but its JVM crashed later while assembling release. After additional Kotlin/UI modifications, **four build/test attempts failed due to native JVM crashes** (`EXCEPTION_ACCESS_VIOLATION 0xc0000005` in `jvm.dll` and `VCRUNTIME140.dll`) under both Microsoft OpenJDK 17 and Temurin 21, including serial GC, a single worker and reduced JIT/AVX settings. This is an infrastructure blocker, **not a confirmed Kotlin error**, but the final revision has not passed the required regression tests and APK build. **Do not merge to main or deploy as a release yet.**

The physical Hisense TV was **not updated** as part of this development/test task. Version 5820 remains the known-good installed release.
