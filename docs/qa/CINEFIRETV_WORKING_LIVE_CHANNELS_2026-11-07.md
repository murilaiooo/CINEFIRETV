# CINEFIRETV: real playable Live TV channel selection and two-pane verification

Date: 2026-11-07, local time America/Phoenix. Platform: Android 9 API 28 emulator `emulator-5554`, CINEFIRETV debug build, real imported Live TV catalogs.

## Result and methodology

The earlier `realliveplayback` instrumentation picked the first item in each category; it found 2/8 confirmed, and had 5 shelf-holder timeouts. That result does **not** indicate that six actual channels were down.

New `liveworking` Android instrumentation tested 35 **distinct** existing channel tiles from the Sports, News, Music and Cinema shelves, on the **real application interface**. For each sample it selected the actual visible tile, checked channel identity, confirmed Media3 PLAYING + READY + video dimensions and **increasing decoded output frames**, and took screenshots for the first twelve channels passing playback. It never treats HTTP responses or playback position alone as sufficient, and does not change hidden-channel settings.

**Outcome: 35 tile clicks, 30 distinct channels with verified decoded video, 29 also showing non-black image in captured screen, 5 not confirmed, 0 UI shelf/card timeouts, 12 screenshots, 226 seconds.** `INSTRUMENTATION_CODE: -1`. The one frame-decoding case with inconclusive captured image is Filmes Suspense; count as playback technically verified but **not visually confirmed**.

### Sources verified during this run (no URLs or credentials stored in this report)

- **Sports 9/9:** CazeTV, ESPN 4 Brasil, ESPN Brasil, FIFA+ Portuguese, Pluto TV Esportes, Red Bull TV BR, ACC Digital Network, American Ninja Warrior, beIN Sports USA.
- **News 7/9:** AgroMais, Aratu On, BM&C News, Canal Metropolitano de Noticias, CNN Brasil, GloboNews, J3NEWS TV.
- **Music 7/9:** +MaisUm, Lamore Rock Show WebTV, MCM Top France, MTV Biggest Pop BR, MTV Classic BR, Pluto TV Shows por Stingray, TikTok Radio Brasil.
- **Cinema 7/8 (6 visually confirmed):** Adrenalina Pura TV Brazil, AMC Latin America Brazil, Cine Terror BR, Classique TV, Filmes Suspense (captured image inconclusive), MyTime Movie Network Brazil, Pluto TV Bang Bang.

Five not confirmed within the 14-second per-source rendering window: Canal 38, Jovem Pan News, KpopTV Play, MCM Pop, AXN Brazil. **Do not automatically hide or delete these channels**, and do not assert they never work. Live streams can change over time and can show a static holding screen even when the decoder works.

## Multiview with previously verified live streams

Follow-up instrumented `knownmultiview` test on Android 9: **PASS**, `INSTRUMENTATION_CODE: -1`.

1. Start one Multiview pane using CazeTV, confirm actual playing decoded frames.
2. Add Red Bull TV BR as second pane; assert both panes independently READY + PLAYING with decoded video and visible TextureViews. Capture screenshot.
3. Select pane 2 and open the actual existing **Trocar** channel picker.
4. Select AgroMais in the real picker and replace pane 2.
5. Assert pane 1 retains the CazeTV channel ID, pane 2 now has AgroMais, and both streams resume decoded playback. Capture screenshot. Exit and release the panes.

This **proves the 2-pane playback and replacement path with 3 confirmed good channels**; it does **not** approve the existing picker UX or complete the 50-action multiview stress test. The user-reported flat picker and inconsistent selection UI remain release blockers per `CINEFIRETV_SEARCH_MULTIVIEW_RELEASE_BACKLOG_2026-11-07.md`.

## Private evidence and privacy

- Host private log: `I:\codex\CINEFIRETV\private\qa-liveworking-run-20261107.log`
- Host private full title/outcome list: `I:\codex\CINEFIRETV\private\qa-live-working-results-20261107.txt` (no URLs)
- Host private multiview log: `I:\codex\CINEFIRETV\private\qa-known-multiview-20261107.log`
- Host screenshots: `private\qa-live-working-*-20261107.png`, `private\qa-multiview-*-20261107.png`
- App debug external files: `qa-live-working-channels/` (images, outcomes).

The screenshot of CazeTV shows a sports broadcast; the screenshot of AgroMais shows the Legados rural program. Screenshots of two panes and after channel replacement show both pictures visibly rendered. Do not put personal provider URLs, keys, user backups, or full playback screenshots in GitHub.

The physical Hisense TV was **never connected to or modified by this work**. Public release is still **NO-GO** pending Search return stress, Multiview UX and long stress, full Live coverage, licensing/provenance, and final release regression.
