# Lumora V2

<!-- Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence. -->
<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

People browsing their configured TV channels, films and series from a sofa using a D-pad remote. Primary validation device: Hisense AFTHA001, Fire OS 7 / Android 9. Phone and parked Android Auto functionality also exists and must remain usable.

## Product Purpose

Make real, configured media easy to discover and play, with predictable remote navigation, readable information and reliable return to the previous selection.

## Operating Context

Native Kotlin, Android Views/XML, RecyclerView and Media3. The observed TV uses a 1920×1080 UI at density 320 over a 3840×2160 panel. Debug package com.lumora.debug is separate from production com.lumora. Private sources and settings live on the device and outside Git.

## Capabilities and Constraints

Preserve live channels, VOD, sources, addons, search, sports, catch up, recordings, favorites, subtitles and supported multiview. Never enable torrent/magnet playback. Preserve data, identity, integrations and Fire OS playback tuning. Install only Debug after backup; never uninstall or clear data. No launcher, network or system configuration changes. See docs/PROJECT_DECISIONS.md for the current requirements; section 30 of the master spec supersedes historical sidebar/EPG browsing rules.

## Brand Commitments

Retain Lumora name, original logo, package namespace, notices and noncommercial licence. Preserve the implemented dark green and amber design language. This mission refines the existing native app based on observed defects.

## Evidence on Hand

Current source, on-device ADB captures and private Debug APK/data backup from 2026-11-03. Audit captures are intentionally outside Git. Historical docs distinguish requirements from implementation and prior observations.

## Product Principles

- Preserve working media and user data while improving navigation.
- Make current focus and the next action obvious.
- Use real content and honest empty/error states.
- Keep artwork loading, decoding and UI work bounded for Fire TV.

## Accessibility & Inclusion

Remote-first navigation, visible focus independent of selection, readable sofa-distance typography, localized labels and reliable Back behavior. No assumption that the TV's system accessibility settings may be changed by this audit.
