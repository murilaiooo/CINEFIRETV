# CINEFIRETV

<!-- Upstream-derived noncommercial source. Original LumoraPlayer attribution is retained. -->
<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

People accessing their own configured live channels, movies, and series from a sofa with a D-pad remote. Primary hardware target: Hisense 58U6HF / Fire OS 7. Android 9/API 28 emulator is the safe visual test target. Phone and Android Auto variants remain in scope for regression testing.

## Product Purpose

Browse and play content from the user's configured sources, with predictable focus, easy discovery, and reliable return navigation.

## Operating Context

Native Kotlin, Android Views/XML, RecyclerView and Media3. TV emulator: `Lumora_FireTV7_API28`, 1920 × 1080, density 320. Internal package `com.lumora` is intentionally unchanged to preserve existing installed app data and imported backups.

## Capabilities and Constraints

Keep Live TV, Movies, Series, Sports, Catch Up, favorites, multiview, search, plugins, providers, EPG and subtitles. No torrent/magnet playback. Never clear app data or alter the physical Fire TV as a side effect of visual review. A release can replace the existing installed app only when the signing certificate matches.

## Brand Commitments

The visible product name is **CINEFIRETV**, with an original open-C/play icon and Midnight Sapphire color system. Preserve original source authorship, licensing notices, historical references and private/noncommercial context. Do not change Android namespace/applicationId merely to rename the app.

## Evidence on Hand

2026-11-04 emulator observations and private screenshots are recorded in `docs/CINEFIRETV_DESIGN_AUDIT.md`. Source commits and repeatable build/test runs outrank visual assumptions. Do not put personal providers, API keys or backup exports in Git.

## Product Principles

- Content first; interface secondary.
- Focus separate from selection and visible at all times.
- Readable at 8–10 feet, efficient on modest Fire TV hardware.
- Honest empty, loading and error states.
- A working Back path from every overlay.

## Accessibility & Inclusion

Remote-first focus navigation, readable `sp` typography, localized labels and native accessible actions. Test large text, long titles, and localization without altering system settings on the physical device.
