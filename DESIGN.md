---
name: CINEFIRETV
description: Cinematic, remote-first Android TV experience
colors:
  canvas: "#080D18"
  surface: "#161E2E"
  surface-elevated: "#1B2537"
  primary: "#98AFFF"
  focus: "#D4E0FF"
  text-primary: "#F5F7FD"
  text-secondary: "#C3CCDB"
  text-tertiary: "#9AA8BB"
  live: "#F06472"
  error: "#EF6D80"
  success: "#5FD3A9"
rounded:
  card: "12dp"
  control: "12dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  xl: "24dp"
  xxl: "32dp"
---

# CINEFIRETV Design System

## Overview

**Creative direction: Midnight Sapphire.** A quiet midnight-blue frame for user-owned films, shows and live channels. Artwork leads; interface chrome stays subordinate. The original open-C/play monogram anchors the launcher icon, TV banner and navigation.

Mode: **Operate**, optimized for D-pad navigation on 1080p and 4K television screens. The palette is explicitly not the earlier green/amber theme.

Three directions assessed:

| Direction | Canvas / accent | Decision |
| --- | --- | --- |
| Midnight Sapphire | #080D18 / #98AFFF | **Selected**: clear focus, low visual noise, distinct from live red |
| Graphite & Bronze | #111316 / #C29A71 | Rejected: warm focus is too close to previous amber |
| Blackberry & Coral | #100E18 / #FF8B86 | Rejected: accent competes with the live/error semantic colors |

## Colors

Semantic resources live in `app/src/main/res/values/colors.xml` and are the source of truth. Reuse existing token names such as `primary`, `focus`, `surface`, and `text_secondary` to keep Kotlin/XML components synchronized.

- Canvas #080D18, a near-black navy that recedes behind artwork.
- Surface #161E2E, raised #1B2537, focus fill #354563.
- Accent #98AFFF, reserved for primary actions and selection.
- Focus #D4E0FF, independent of selection, with a visible outline even on an accent-filled button.
- Text #F5F7FD / #C3CCDB / #9AA8BB for primary, secondary and tertiary roles.
- Live #F06472, error #EF6D80, success #5FD3A9. Never repurpose these for branding.

Focus and selection must remain distinguishable without relying on hue alone. Body text should meet 4.5:1 contrast; large text, 3:1.

## Typography

The bundled Inter Regular, Medium, Semibold and Bold faces remain in place. Android `sp` dimensions define Display, Title, Body and Caption roles. Keep TV titles legible from a sofa. Permit two lines for longer hero titles, three for summaries where space allows, and ellipsize secondary card captions only when needed.

## Layout

The baseline reference is 1920 × 1080 at density 320 (960 × 540dp). Safe horizontal gutters are at least 32dp at TV size. A single top navigation band anchors Home, Live TV, Movies, Series, Sports, Discover, Search and Settings. TV catalogs use RecyclerView shelves; preserve a distinct portrait-phone configuration.

The Movie/Series spotlight is primed from the first real item when opening a tab, instead of reserving an empty artwork band. Avoid gratuitous blank space above the first shelf.

## Elevation & Depth

Tonal separation and a narrow, visible focus outline establish hierarchy. Reserve scrims for text over real artwork. No perpetual blur, decorative glass, large bloom or GPU-heavy animations.

## Shapes

Posters preserve their source aspect ratio with 8–12dp corner rounding. Controls use restrained rounded rectangles. Avoid oversized pill containers except for short chips or section selection. The CINEFIRETV logo uses one open C aperture with a play wedge in its negative space.

## Components

- **Global navigation:** selected destination uses a muted fill; current D-pad focus receives a separate, bright contour.
- **Poster/channel cards:** stable placeholders, readable labels, no layout shift when artwork arrives, clear focused state.
- **Spotlight:** title, metadata, summary and actionable controls for a real selected item. No fake playback action.
- **Player:** video stays the focal surface. Controls appear on user input, are reachable by D-pad, and use semantic subtitle/audio/quality labels.
- **Dialogs and settings:** share native typography and color roles, with consistent focus and Back dismissal.

## Do's and Don'ts

- Do test before/after screenshots on the emulator and D-pad traversal through every screen.
- Do preserve `com.lumora` as the Android applicationId, namespace, and backup identity until a separately tested migration exists.
- Do preserve providers, plugins, EPG, favorites, playback settings and signing compatibility.
- Do keep screenshots containing personal sources outside Git.
- Don't use green/amber legacy accents for new controls, introduce unverified functionality or silently alter playback/network code.
- Don't claim physical Fire TV performance from an emulator-only run.
