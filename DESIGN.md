---
name: Lumora V2 native TV
description: Existing cinematic dark-green interface with amber remote focus
colors:
  canvas: "#04120B"
  surface: "#102019"
  elevated: "#14261D"
  primary: "#FFB43C"
  focus: "#FFD58A"
  text-primary: "#F5F7F3"
  text-secondary: "#B9C5BC"
  text-tertiary: "#90A499"
---

<!-- Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence. -->

## Overview

This records the existing native implementation, not completion of the proposed redesign. Authority: res/values/colors.xml, dimens.xml, styles.xml, TV resource overrides and physical screenshots. Product mode: Operate. Preserve Lumora's artwork-led dark surfaces and amber identity.

## Colors

Canvas and layered green surfaces recede behind artwork. Amber identifies primary actions; pale amber outlines remote focus. Selected destination fill and focused ring must remain distinct. Text uses named primary/secondary/tertiary tokens. Focus on amber uses a white outline. Error and live status have separate semantic colors.

## Typography

Use existing bundled font resources and text roles in styles.xml. Sizes are sp; TV-specific settings and catalog sizes use dimension overrides. Headings, titles, labels and metadata remain visually distinct. Long text wraps or ellipsizes within a bounded region; it must never obscure the focused action. Native TV readability and D-pad operation take precedence over phone Material layout recipes.

## Layout

Use the established 4/8/12/16/24/32dp spacing scale. At the observed 960×540dp reference canvas, keep navigation in its reserved top band, cinematic spotlight in its own region, and rows/grids below it. Avoid sibling FrameLayout overlap. Category shelves use virtualized horizontal RecyclerViews. Portrait-phone layouts retain their own resources. Text and focus outlines must fit inside the viewport with safe gutters.

## Components

Existing rounded navigation and buttons, poster cards, landscape channel cards, details panels, native dialogs and settings rows share named colors and focus selectors. Source artwork preserves its intended aspect ratio. Missing art keeps a stable placeholder and title. No decorative autoplay decoder while browsing.

## Motion

Keep existing short focus transitions responsive to remote repeat. Cancel/reset transforms on recycled holders. Avoid persistent decorative motion, costly blur and additional decoding. Respect native animation settings without changing them during testing.

## Do's and Don'ts

Preserve existing content and real actions. Separate spotlight, shelves and overlays structurally. Verify from actual TV captures. Never insert fake providers, new branding, torrent paths, or production package operations. Treat master-spec proposals as requirements to verify against code, not proof of implemented behavior.
