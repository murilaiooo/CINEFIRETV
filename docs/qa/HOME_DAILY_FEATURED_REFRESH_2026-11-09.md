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
- Latest build/rollover evidence and signed release are kept privately in `private/current/`. Older temporary build logs and crash diagnostics were cleaned after successful validation.

## Validation status: PASSED (Windows release + Android 9 emulator)

- Windows: `:app:testDebugUnitTest :app:assembleRelease` completed with **BUILD SUCCESSFUL** (81 Gradle tasks, including signed release packaging, release lint and R8).
- `CatalogHeroDailyPolicyTest`: 3 passed, 0 failures; `CatalogRepositoryTest`: 11 passed, 0 failures, including forced daily refresh and offline cache fallback.
- Release artifact: `private/current/releases/CINEFIRETV-5821-signed.apk`; versionCode 5821, versionName `5.8-cinefire.10`; SHA-256 `73A1C8A856AF743A17BC9D917ACBC3A0DE3640CC533CCBDE8444EFF68D7AD842`. Signing certificate matched the previously installed app.
- Android 9 / API 28 emulator `Lumora_FireTV7_API28`: installed in place with `adb -s emulator-5554 install -r`; existing app data retained, pre-upgrade internal snapshot kept privately (`emulator-pre5821-internal.tar`).
- On first Home load, the private preferences recorded `hero_daily_success_movie_US=2026-11-09`. Returning to Home after navigation did **not** change the existing attempt timestamp; no duplicate refresh occurred that day.
- D-pad tests in the same app process (PID 3924, without app restarts): Home → Films → Home; Home highlighted title → Details → Back; highlight dots via LEFT/RIGHT/OK; automatic carousel rotation after approximately 14 seconds with focus on Home navigation; Home → Live TV → Back. Focus and catalog state remained usable. No app crash was observed.
- **Actual date-rollover test without restarting the app:** temporarily disabled emulator auto-time, changed only the emulator to 2026-11-10, returned to Home with the D-pad, and observed the successful preference date and attempt timestamp update to November 10. Restored real date, re-enabled original auto-time setting, revisited Home and confirmed the preference returned to November 9. The same app PID was maintained throughout. This validates the daily trigger end to end. Evidence `private/current/qa/date-rollover-5821-results.json` and screenshots are local and private.
- The overnight 15-minute periodic check was not separately observed for a full 15-minute window; its calendar and retry conditions are covered by unit tests and the date-change Home-entry test.
- During the initial emulator test, the physical TV was not touched. **Later on November 9, 2026, the owner explicitly authorized and completed the signed in-place update of the Hisense to release 5821.** The installed package and current Home were verified; the original private playlists and Continue Watching data remained present. See [current TV baseline](../CURRENT_TV_BASELINE.md).

## Windows Java build workaround

Previous Windows attempts crashed with native `EXCEPTION_ACCESS_VIOLATION (0xc0000005)` in both Microsoft OpenJDK 17 and Temurin 21. A diagnostic run with Java 17 + ParallelGC and `-Xmx1280m` completed the debug compilation and tests but explicitly ran out of heap in release Kotlin compilation. Increasing the Gradle heap to **3072 MB**, keeping `ParallelGC`, `ActiveProcessorCount=2`, `UseAVX=0`, one worker and in-process Kotlin, completed the entire release successfully.

The verified build configuration is committed as `tools/build-verified-release-win.cmd`; its successful build log is retained privately in `private/current/qa/gradle-5821-success.log`. The reusable script was rerun with **BUILD SUCCESSFUL** in 10 seconds (cached compilation), proving that it works for subsequent incremental builds. It is a working workaround, not proof that underlying CPU/RAM/Windows instability has been fully eliminated. The successful build log remains in the current private QA folder; obsolete crash logs and the temporary heap dump were removed during the November 9 cleanup.
