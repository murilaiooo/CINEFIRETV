# Sports screen rebuild, 2026-11-09

The previous Sports board (header card, mode pills, sport chips, card grid) was removed at the owner's request and replaced by a new screen. Only the non-visual data layer was kept.

## What changed

- **Navigation:** Esportes now sits directly after TV ao vivo in the shared `CatalogTopBar` (Início | TV ao vivo | Esportes | Filmes | Séries | Search | Settings | Mais). It uses the same gate as before (a live IPTV provider and the Settings switch). Indices are named constants (`CatalogTopBar.HOME` … `MORE`). The Sports entry was removed from the Mais dialog.
- **Screen:** `com.lumora.sports.ui.SportsScreenView` is one vertical list built from the catalog's own surfaces, controls and image loader:
  - Featured match hero: competition, both crests and names, live score with minute or half-time, status pill, the provider's crests as faint background artwork, **Assistir** (only when a verified broadcast exists) and **Detalhes**. When no fixture is worth featuring, the hero shows the sport the guide says is on air.
  - Sport categories: Todos plus every sport present today. Selecting one re-cuts the list in place, and focus stays on the chip.
  - **Ao vivo agora**, **Próximos jogos**, **Esporte nos seus canais agora** (guide listings no feed covers) and **Encerrados**, as full-width rows: competition, crests, score or local kick-off, status (live minute, Intervalo, Hoje/Amanhã/Em N min, Adiado, Cancelado, Encerrado) and the verified channel or "Sem transmissão".
  - Details dialog with every verified source and the guide title that proved it. MENU or a long press on a row opens it.
  - Loading, stale-data (with Tentar novamente), error, empty and provider-outage states.
- **Data:** `SportsFixture` now carries provider crest URLs (SportAPI.ai `/logos/<file>`, API-Sports `logo`), and the cache format moved to version 3. While the screen is open, the board refreshes every 2 minutes when games are live, every 3 minutes just before a kick-off, and every 10 minutes otherwise. There is a 90-second floor, and nothing refreshes while the player is open or after the screen is closed.
- **Broadcast verification:** a channel is offered only when one of its guide listings names both sides (`ChannelShowing.isVerified`, title or description tier). Competition-only and channel-name-only hits are never offered as a broadcast.

## Verification (Lumora_FireTV7_API28 emulator only)

- Signed release build, matching certificate (SHA-256 `fbf069e5…78e3`), installed in place with `adb -s emulator-5554 install -r`. User data was preserved. The physical TV was not touched.
- Live data: SportAPI.ai returned 20 fixtures with live minutes and crests. The API-Sports key is suspended by the provider, and the screen shows that as a footnote. 3 of 20 fixtures had verified broadcasts.
- Playback: FA Cup Plymouth Parkway v Berkhamsted → source chooser (TNT Sports 1 / TNT Sports 2, with guide evidence) → TNT Sports 1 played real video. Back returned focus to the same row.
- D-pad: hero → chips → rows → bottom; Back scrolls to top and focuses the hero; UP from hero reaches Esportes in the top bar; Back from the bar leaves to Início. Category filtering kept focus on the chip. Six scripted rounds of entering and leaving Sports through Home, Live, Movies and Series finished with no crash entries in the log, and focus was still visible.
- Offline: with Wi-Fi and data disabled, a forced refresh kept the last good matches and showed "Não foi possível atualizar…" with Tentar novamente. After the network came back, a retry cleared the notice and the scores updated.
- Unit tests: full `testDebugUnitTest`, 558 tests and 0 failures, including the new `SportsScreenModelTest`.

Private captures: `private/qa/sports-redesign-20261109/` (before_*, after_*, s*_*, final_*).

## Not verified / known limits

- There is no physical Fire TV acceptance, and no performance measurement on real hardware.
- Upcoming matches cover today's local day, so the feeds' daily allowance is not doubled.
- SportAPI.ai sends no competition logos. Rows show the sport glyph instead of guessing.
- The reference image from the request was not available to this session. The layout follows the written description.

## Reference-image pass, 2026-11-09

After the reference image arrived, the screen was reworked to follow its composition: a page title (Esportes ao vivo + subtitle); a shorter hero with the AO VIVO pill and competition, `Home vs Away` title, meta line, score with a green period (football minute rendered as `47' (2º tempo)`), Assistir/Detalhes (with info icon), and the provider crests as artwork on the right; equal-width category tiles with icon and label; compact full-width rows (competition, crest + team, score box or `Hoje, 19:30`, green `● AO VIVO` pill, period or verified channel, TV icon, chevron). The nav label is `Sports`, as requested. Re-verified on the emulator: filter keeps focus, a row without a source opens details, the FA Cup row played TNT Sports 1 (Berkhamsted pre-match), and Back returned to the same row. Unit tests: 558 run, 0 failures. Captures: `ref_*` in the private QA folder.


## Hero, official logos and event playback pass, 2026-11-09 (evening)

- **Hero:** rebuilt as an editorial column plus a scoreboard that always shows both sides (provider crest, or a name monogram when the feed has none), the score or kick-off, the period, and the verified broadcast. It rotates through up to 5 picks (live matches, the next kick-off and a guide listing), with dots like the Home spotlight. Checked with long names (Sportivo San Lorenzo, Plymouth Parkway), a missing crest (Berkhamsted), several leagues and a guide-only pick.
- **Competition logos:** SportAPI.ai sends none. `SportsLeagueLogos` maps 99 of its 147 competitions (every competition on today's board except National League N/S) to official marks from ESPN (dark-background variant where available) or TheSportsDB. Each URL was fetched, ESPN placeholder images were rejected, and all marks were reviewed on a contact sheet. The rest show the sport glyph.
- **Why events did not open channels:** a trail for every unmatched match (`adb logcat -s SportsMatch`) showed that the user's guide never names either side for 16 of 18 of today's matches; the other 2 hits were an archery highlights show and a news bulletin, correctly rejected. Matching stays strict (both sides named). The guide read was also capped at 4,000 rows over a 44-hour window and was truncating a 396-channel sports lineup; it now reads a 32-hour window, capped at 20,000 rows.
- **Stale frame bug (player):** switching from a working channel to a failing one (HTTP 403) kept showing the previous channel's picture under the new title, which made events look like they opened the wrong channel. A black shutter now covers the surface from each new source until that source renders its own first frame. Verified on the emulator: Sky Sport Bundesliga (live video) → Willow Cricket (403) shows black with the error state, not the Bundesliga frame.
- **Playback checked:** TNT Sports 1 (FA Cup, verified match) and Sky Sport Bundesliga play real video. Willow Cricket and Sky Sport 2/3/9 NZ return HTTP 403 or no video from their sources, which is the source, not the screen.
- API-Sports is skipped for the rest of the day once the provider refuses the account (it is suspended), instead of spending the request allowance on the same refusal.
- Unit tests: 560, 0 failures.

## ESPN and SportAPI.ai follow-up

The Claude branch and its GitHub ref both pointed at `d4a9e56` before this pass. That commit introduced ESPN scoreboards, retained SportAPI.ai as supplemental football coverage, and removed the suspended provider client, build fields and fixtures. The preceding commits supplied the approved layout and player shutter.

- ESPN boards cover its soccer directory, NBA, WNBA, men's and women's NCAA basketball, NFL, NCAA football, NHL and MLB. Verified real payloads for soccer, NBA, NFL, NHL and both NCAA basketball boards on November 9, college football on November 7, MLB on September 20 and WNBA on August 21. SportAPI.ai returned November 9 football from 15 competitions. The app retained three supplemental events in El Salvador's Primera División, Nigeria's Premier League and England's National League North/South after local-day filtering and deduplication.
- Each feed uses its own calendar. The app keeps ESPN's fixture when both normalized team identities and the kickoff window uniquely agree. A real emulator board held 49 ESPN and three SportAPI.ai fixtures. Plymouth Parkway, Manta, Kristiansund and Sportivo San Lorenzo each appeared once with the ESPN record. Broadcast names, region and TV type survived the cache round trip.
- An active guide listing that identifies both teams near kickoff takes precedence. The ESPN path needs a linear TV listing, a matching region and an exact network identity or explicit alias in the existing live catalog. Conflicting live listings and guide titles for other programming suppress candidates. Streaming service names and unqualified legacy listings are informational in match details. Upcoming matches open details. The player still owns source selection and stream errors.
- Verified on `Lumora_FireTV7_API28` (`emulator-5554`, API 28) using the existing signed `com.lumora` installation. The emulator clock was synced to host UTC before validating live status and guide times. The APK's certificate matched the installed 5821 APK. The emulator catalog and Sports preferences were retained.
- A scoped HTTPS packet drop forced both feeds to time out. The board retained its last successful fixtures with a stale notice. Removing the rule and retrying cleared the notice and repopulated the board. Malformed and valid empty envelopes, regional aliasing, conflicting broadcasts and cache serialization are covered by JVM regressions.
- D-pad details checks covered live and upcoming NCAA soccer. The broadcast metadata appeared in details without a playback action for the ESPN+ listing. Closing the upcoming details returned to the same row. The live clock advanced from 79' to 83' during the recovery test.
- The final signed build passed the Back regression from a scrolled match list, restoring visible hero focus. Eleven D-pad tab entries across Sports, Live TV, Home, Movies and Series completed in the same app process. The final captures show the approved layout with actual score and crest data.
- `:app:assembleDebug`, `:app:assembleRelease` and the full `:app:testDebugUnitTest` passed. The final unit report recorded 558 tests, zero failures, zero errors and zero skips. The private release APK retains version code 5821 and the matching release certificate.
- The live API fixtures during QA had no reliable matching source in the emulator catalog. Three independent guide-backed playback attempts exercised the existing player. ESPN rendered a first frame after automatic failover, but the feed did not establish that it carried the named fixture. Sky Sport 1 NZ and ESPN2 returned HTTP 403. Manual ESPN version selection changed the active source, with no video from the selected backup during the observation. Back returned to the originating Sports rows. End-to-end playback of API-matched events and physical TV acceptance remain unverified.

Private build, test logs and captures are in `private/qa/sports-finish-20261109/`.

