# CINEFIRETV 5815: Live TV See All and D-pad QA

Date: 2026-11-08. Fire OS 7 / Android 9 API 28 emulator, AVD `Lumora_FireTV7_API28`. Release version `5.8-cinefire.4` (`versionCode=5815`). Source base was the signed 5814 already installed on the Hisense TV.

## Implemented changes

- Live TV shelf headers now expose **Ver tudo / See All**, consistent with Films/Series.
- The action opens a fullscreen **vertically scrolling channel grid** using existing wide channel-logo tiles, preserving categories, channel identities, hidden-channel preferences, favourite state and multi-source versions.
- The Live grid supports right/left/up/down D-pad navigation, partial final rows, a full-width category/count heading, and **Back to the exact original shelf and See All control**. No new provider lists or URL values are baked into the APK.
- Movies/Series vertical navigation is steadier: avoid redundant smooth-scroll resets when focusing already-mounted cards, keep visual focus and screen scroll aligned, and send UP from the hero back to the active tab rather than incorrectly jumping to Home.
- No changes to existing private IPTV lists, movie link indexes, user accounts, source priority or TV hidden-channel settings.

## Emulator evidence

- End-to-end **451/451 Live categories PASS**, with **0 failures**, **25,402/25,402 channel references** mounted and visible in the category grids. Includes the 4,292-item All Channels grid, long sports groups, single-/small-category cases, and deliberately varied category order and navigation paths.
- Full category run lasted ~18 minutes 44 seconds, used **6,584 D-pad Down inputs**, recorded **zero lost-focus samples** and **zero wrong-direction focus steps**. 162 cards required instrumented viewport repositioning to guarantee visibility rather than ordinary D-pad navigation; these are *not* counted as D-pad-reached. This test intentionally does not open or play every channel.
- Separate live See All roundtrip PASS: News, 118 channels, five columns, bottom reached, zero focus losses, UP returns to Live header, Back returns to original See All button, alternate sources unchanged.
- Separate partial last row PASS: Education, 43 channels, five columns, three cells on last row, test from both preceding missing-column positions, then Back to shelves.
- Movies/Series 160-input vertical roundtrip: no lost focus; return-to-top and current-tab highlight corrections captured in screenshots.
- JVM unit suite: **566/566 PASS**, zero skipped, zero failures.
- The TMDB-dependent catalog appeared blank until the emulator DNS/Wi-Fi connectivity was restored. An Android-local TMDB probe subsequently returned HTTP 200 and 20 movie titles. No app key or private URL is printed or committed.

## Deployment boundary and recovery

The physical Hisense TV must only be updated with fresh explicit user authorization. Before any upgrade, verify the package name, signer identity and versionCode, export the TV's current user data, and preserve the installed APK for rollback. The private backup, the movie and Live M3U import files, and logs with user/provider content stay under Git-ignored `private/` on the authorized Windows PC.

This evidence is an emulator QA result. It does **not** constitute proof that all channels deliver playable streams, that TV-specific codecs work, or that every external provider will stay online.
