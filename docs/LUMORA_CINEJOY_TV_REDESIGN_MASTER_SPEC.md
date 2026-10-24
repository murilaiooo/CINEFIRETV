# Lumora TV: CineJoy-Inspired Full UI/UX Redesign
## Master implementation specification | 2026-10-24 | Version 3.0

**Latest revision (read first):** Sections 25–29 specify the newly supplied Settings and Search references, with measured source pixel bounds and a strict existing-Lumora-feature mapping. Sections 16–24 specify the earlier visual and subtitle references. When instructions conflict, apply the most recent relevant section. Do not add CineJoy-only services, controls or account functionality.

**Status:** Design and implementation plan only. No application code, app data, player configuration, repository branches, backups, or installed TV software is changed by creating this file.

**Primary target:** Hisense 58U6HF, Fire TV / Fire OS 7 / Android 9 (API 28), physical D-pad remote, 16:9 television. **Secondary targets:** Android TV and other 720p/1080p/4K TV displays. Existing phone and parked-only Android Auto behavior must remain functional through separate device-specific layouts.

**Working source tree:** I:\codex\firetv-hisense\lumora-evaluation\lumora-redesign
**Design references:** User-provided full-height screenshot in the ChatGPT conversation on 2026-10-23; https://www.cinejoy.pk/ (public homepage inspected on 2026-10-23).
**Existing Lumora review:** docs/design-review-2026-10.md.
**Source-of-truth behavior:** Current repository implementation, installed-app behavior, and user-configured providers, not mockups or hypothetical API capabilities.

---

# 1. Product brief and desired outcome

Completely redesign the Lumora television interface with the cinematic discovery language seen in the CineJoy reference: a large edge-to-edge hero image; careful dark gradients; elegant compact navigation; horizontal rows of colorful art; light metadata; minimal visual chrome; and a dense but readable catalog. Translate it into a first-class, remote-controlled, 10-foot television experience rather than porting a website or embedding a WebView.

The finished app must combine:
- Fast live channel surfing and a real EPG.
- Easily discovered Movies and Series from all existing configured sources.
- Continue Watching and episode progress.
- Sports and direct access to live event channels.
- Catch Up, DVR/recordings, Favorites, Multiview, and source management.
- Discover/TMDB and Find & Play without misrepresenting actual availability.
- All current player controls, audio/subtitle preferences, plugins, and provider integrations.

**User priorities:** Someone unfamiliar with the app, including a child, should find a channel or movie using a few predictable D-pad actions. Navigation must be fast and visually obvious. The left/category lists in Live TV MUST always be visible; never offer a hide-categories toggle. When the user enters a screen, the next sensible action must already be focused.

**Do not interpret visual redesign as a backend rewrite.** Preserve existing data models, providers, media parsing, database, streams, installed source settings, authentication, APK identity, player engine, media sessions, and backup behavior. Any feature moved to a new UI requires full feature parity and automated navigation tests.

# 2. What the CineJoy reference actually shows

Observation from the supplied screenshot and public homepage:
1. A full-width film backdrop at the very top occupies roughly the first prominent block; the subject is on the right, information and actions are left-aligned.
2. A compact rounded navigation surface floats in the upper-right area rather than a large conventional header.
3. The hero contains recognizable title treatment, small rating/year/genre metadata, 2–3 lines of description, a prominent Play button, compact adjacent actions, and carousel indicators.
4. A vertically blended dark, subtly green/black gradient connects the hero to the rows without a hard border.
5. The first row is Continue Watching with landscape thumbnails and resume/progress affordances.
6. The next row is Browse by Provider with compact logo tiles.
7. Remaining sections form long, closely spaced horizontal poster shelves: Trending Movies, Trending Series, provider groupings, acclaimed titles, themed collections, and personalized recommendation rows.
8. Shelf headings are small and quiet; large posters supply most visual interest; View All sits at the far right when applicable.
9. Cards have consistent ratios, subtly rounded corners, minimal descriptions, and bright art against an almost-black canvas.
10. The page is vertically scrollable while each shelf scrolls horizontally. The layout shows many discoveries without giant empty margins.

**Keep:** Hero composition; soft image fade; visual density; horizontal shelves; large clean posters; unobtrusive labels; personalized rails; source browsing.

**Adapt for TV:** Larger readable type; overscan-safe margins; stronger focus ring; visible remote navigation; fewer items on screen; predictable up/down transitions; reliable Back behavior; native EPG rather than a grid of film posters; no pointer hover, mouse-dependent control, or ultra-small buttons; no autoplay trailer by default.

**Do not copy:** CineJoy's trademarked logo, page source, CSS, icons, proprietary graphics, or its exact content feed. Recreate the visual principles using original Lumora resources and metadata/assets that the app is authorized to display.

# 3. Non-negotiable implementation guardrails

- Preserve Lumora name, icon, package com.lumora, app signing continuity, local databases, provider records, and all existing settings. Keep copyright notices and the noncommercial license.
- Never uninstall the TV app, clear application data, reset provider lists, or overwrite private signing configuration as part of a redesign.
- Do not bake source URLs, provider tokens, playlist credentials, API keys, private QR pairing data, or personalized user data into UI assets, screenshots, commits, or logs.
- Honor provider access limits and service terms; display only content from configured/authorized integrations and distinguish catalog discovery from playable availability.
- Preserve existing Brazilian Portuguese subtitle auto-selection preference, classic yellow subtitles with black stroke when configured, and prevent duplicate simultaneously rendered subtitles.
- Preserve existing release behavior around automatic updates, external-player handoff, EPG sources, quality/source failover, and buffering choices unless specifically approved in a separate functional change.
- Never promise that four simultaneous 4K streams will run: multiview must respect stream connection limits, decoder limits, CPU/RAM, and thermal conditions.
- Keep native Android Views/XML, existing RecyclerView architecture, Kotlin, and Media3/ExoPlayer unless a narrowly scoped migration demonstrably improves performance and passes regression tests.
- No ads, tracking scripts, remote visual-framework downloads, or browser rendering layers for the primary interface.
- Fire TV physical remote first, but accessible touch navigation on mobile must not regress.

# 4. Information architecture and one-screen navigation

## 4.1 Global browse bar

On all browsing pages, draw a shallow, top-mounted, semi-transparent, pill-like navigation bar within the TV-safe rectangle.

Primary destinations, left to right:
**Home | Live TV | Movies | Series | Sports | Discover | Multiview | Search icon | More icon**

Home / Live TV / Movies / Series / Sports / Discover / Multiview are real destinations. Search opens global search; More opens an accessible vertical drawer containing **Catch Up, Guide/EPG, My List/Favorites, Recordings/DVR, Downloads (only where supported), Providers/Sources, Plugins & Addons, Streaming Sites, Settings, and Help/Diagnostics**. Contextual shortcuts can duplicate these actions inside related screens.

If horizontal screen width or translated labels make the bar too long, move Discover or Multiview under More while exposing a prominent shortcut on Home and Live TV. Do NOT allow cropped tabs, marquee labels, tiny text, or offscreen focusable elements. User testing, not screen geometry alone, decides the final breakpoint.

The main navigation remains visible while browsing, including when Home content scrolls. It may use a compact solid dark background after the hero scrolls away, but does not disappear. During fullscreen playback or true modal dialogs it is hidden/disabled and cannot steal focus.

The global navigation needs strong selected-page indication AND a separate focused-item ring. Merely highlighting the current page is not sufficient. No navigation destination may be focusable if it does nothing.

## 4.2 Home layout, top to bottom

1. Cinematic editorial hero with optional rotating featured items.
2. Continue Watching (landscape cards with progress, exact episode, Resume).
3. Your Sources (logos for configured providers; not a row of unconnected external streaming brands).
4. Live Now (small channel-logo cards plus program names, current progress and channel number if available).
5. Your Favorites (channels, movies and series separated visually if necessary).
6. Trending Movies.
7. Trending Series.
8. Recently Added Movies / Recently Added Episodes.
9. Recommended Because You Watched [title] (only when meaningful local watch history exists).
10. Sports On Now / Upcoming Today (only when data is available).
11. Watch Again / Next Up.
12. Genres / themed shelves / high-rated content.
13. Optional provider-specific shelves, user-pinned shelves, and other discover collections.

Never show empty, duplicate, or misleading sections. Continue Watching should appear near the top whenever items exist; missing artwork must not prevent navigation. User-pinned ordering wins over generic recommendations. A user can long-press OK on a shelf header to pin/hide/reorder a shelf from a single simple menu, with undo.

## 4.3 Specific layout rule for Live TV

**Always display channel categories.** Persistent left category column (roughly 180–220dp on TV), persistent channel/program list, and a visible now/next area or program grid. The category panel MUST NOT auto-collapse, disappear, toggle off, or require a hidden remote shortcut.

Open Live TV with focus on the last watched channel, or the first sensible channel/category. Press LEFT from a channel row to return directly to its category list, not through a gratuitous favorite-star stop. Category selection does not have to start playing anything; OK on channel starts playback.

Live content has a dedicated channel-first design, not Home's movie-poster design. Use the same typography, colors, focus ring, and surface treatment.

# 5. Visual design system

## 5.1 Style direction

A cinematic dark-green/charcoal foundation with artwork as the main color source. Distinctively Lumora: retain the brand's amber focus/primary-action accent rather than cloning CineJoy's identity.

Suggested design tokens (final values subject to screenshot-based calibration):
- App canvas: #06100D or #070D0C; near-black green, never pure bright green.
- Raised browse surface: #101B18.
- Floating bar: #CC141D1B, with subtle neutral/white stroke.
- Card surface/placeholder: #16221F.
- Primary text: #F4F5F1.
- Secondary text: #B4BDB7.
- Muted text: #87928C.
- Main action/focus accent: Lumora amber #FFB43C; light focus halo #FFD58A.
- Error: accessible red; Live badge: muted red; positive status: green distinct from the background.
- Hero scrim from left: near-black opaque at text edge to transparent towards artwork; bottom gradient to canvas; optionally a slight top scrim behind navigation.
- Avoid glass effects everywhere. Reserve glass for the global nav, hero button group and player controls.

Use resource selectors and named color/dimension tokens, not isolated arbitrary hex constants in Kotlin. Preserve existing tokens where possible and remap them consistently from app/src/main/res/values/colors.xml.

## 5.2 Television measurements and typography

Design for an effective reference canvas of approximately 960 x 540dp on many 1080p TV setups; measure the actual window bounds and density on the Fire TV rather than hardcoding this assumption. 4K output is not necessarily a 4K UI layout.

Recommended starting measurements:
- Safe rectangle: at least 32dp horizontal, 20–24dp vertical from the physical viewport edges; confirm real overscan.
- Top browse bar: 48–56dp high, logical focus targets at least 48dp high.
- Global spacing scale: 4 / 8 / 12 / 16 / 24 / 32dp.
- Hero: ~240–285dp high on this reference TV canvas, dynamically reduced if needed to keep the beginning of Continue Watching visible without excessive scrolling.
- Hero copy: safe left aligned, maximal width 38–43% of content; do not overlay important faces.
- Hero title: 30–36sp when plain text; if TMDB title artwork is reliable it may replace the typographic title, with readable fallback.
- Hero body: 15–17sp, maximum three lines. Metadata: 13–15sp and adequately contrasted.
- Shelf heading: 18–20sp; row-level secondary controls 14–16sp.
- Standard posters: approximately 96–110dp wide, 144–165dp high, 2:3 aspect ratio, 12–16dp gaps.
- Continue Watching cards: approximately 178–210 x 100–118dp, 16:9.
- TV channel logo tiles: 100–140dp wide with short program title.
- Section separation: 20–30dp; do not let shadows or focus scaling visually eat the row above.
- Entire focused poster including ring must stay within safe content bounds.
- Test labels in pt-BR, English, and a verbose locale.

These are starting values for iterative tuning, not blind fixed dimensions. Implement responsive dimension resources and measured layout constraints.

## 5.3 Card behavior

Poster rows use virtualized RecyclerView instances and recycled holders. Rounded corner radius approximately 8–12dp. Unfocused cards stay clean: no permanent heavy border, badge clutter or giant text label over posters. Focused card gets high-contrast amber or off-white 2–3dp ring, subtle elevation and max ~1.04–1.06 scale, without obscuring neighboring content.

Focus overlay shows title and optionally year/rating where it is useful; never crop long titles without any accessible full-title mechanism. Continue Watching cards show progress and Resume indicator clearly.

Loading: use neutral skeletons with stable dimensions (no shifting focus targets). Missing artwork: deterministic gradient placeholder, title and type icon. Image loading must be cancellable when ViewHolders rebind and must not instantiate full-resolution backdrops for thumbnail tiles.

## 5.4 Animation and comfort

Fast, restrained animation only:
- D-pad focus transition: ~90–140ms.
- Row/page transition: ~140–220ms.
- Hero transition: ~200–300ms crossfade, not zoom-flash.
- No animation after every remote repeat that blocks key input.
- Avoid carousel auto-advance while any child is focused. Default to no auto-advance when screen-reader/accessibility reduce-motion setting is enabled.
- Disable video wallpaper, always-running background previews, autoplay trailers and other expensive decoration by default.
- Respect power-saving/resume lifecycle; no hidden media player playing under the catalog.

# 6. TV wireframes (not literal pixel layouts)

## 6.1 Home

~~~text
[ safe margin ][ LUMORA ] [Home] [Live TV] [Movies] [Series] [Sports] [Discover] [Multiview] [Search] [More]
+--------------------------------------------------------------------------------------------+
|                       HERO ART / BACKDROP (image strongest on right)                       |
|   TITLE ART OR LARGE TITLE                                                                   |
|   Rating  •  Year  •  Duration  •  Genres                                                     |
|   Description, max three readable lines                                                     |
|   [▶ Play / Resume] [Details] [+ My List]          [hero position indicators]                |
+--------- soft gradient blending into dark catalog canvas ---------------------------------+
| Continue Watching                                                    View All               |
| [16:9 resume+progress] [16:9 resume+progress] [16:9 resume+progress] [...]                  |
| Your Sources                                                         Manage                |
| [Xtream/M3U/Jellyfin/Plex/etc actual configured source tiles]                               |
| Live Now                                                             Open Guide            |
| [channel+now] [channel+now] [channel+now] [...]                                             |
| Trending Movies                                                      View All               |
| [poster] [poster] [poster] [poster] [poster] [poster] [poster] ...                          |
+--------------------------------------------------------------------------------------------+
~~~

The physical TV displays only the number of rows that fit. Home scroll is vertical; each shelf scrolls horizontally. Home must be usable with no hero artwork and with empty watch history.

## 6.2 Live TV / Guide

~~~text
[main browse bar, same as Home]
[Search channels] [All sources] [Favorites] [Guide] [Catch Up] [Recordings] [Multiview]
+------------------------+-------------------------------------------+--------------------+
| CATEGORIES (ALWAYS ON) | CHANNELS / PROGRAM GRID                   | PREVIEW / DETAILS  |
| All Channels           | [logo] Channel A | Now       Next         | title, progress    |
| ★ Favorites            | [logo] Channel B | Now       Next         | next program       |
| Sports                 | [logo] Channel C | Now       Next         | optional preview   |
| News                   | [logo] Channel D | Now       Next         | record / reminder  |
| Movies                 | ...                                       |                    |
| Series                 |                                           |                    |
| Music                  |                                           |                    |
| Provider groups        |                                           |                    |
+------------------------+-------------------------------------------+--------------------+
~~~

At narrow widths simplify the right details panel before shrinking or hiding categories. A player preview must be docked and must NEVER overlap focusable EPG cells. Provide an alternate full-width grid guide screen while keeping an explicit category chooser accessible and visible in normal channel browsing.

## 6.3 Movies / Series

~~~text
[global browse bar]
[FEATURED BACKDROP + title/action, shorter than Home hero]
[Genres] [Year] [Language] [Source] [Quality] [Sort] [Favorites] [Search]
Continue Watching / Next Episode          View All
[poster or episode art] ...
Popular / Trending                       View All
[poster] [poster] ...
Recently Added                           View All
[poster] [poster] ...
Genre: Action / Sci-Fi / Comedy / etc    View All
[poster] ...
~~~

The filter bar remains focusable from the top poster row. Long-press on a title opens a context menu, never an unexplained hide/reorder action.

# 7. Screen-level behavior and interaction contracts

## 7.1 Home

- On fresh open, put focus on the primary Play/Resume hero button if hero content is immediately playable; otherwise focus the first meaningful Home item or Live TV navigation item. Do not focus an inactive carousel dot or a logo.
- Heroes come from catalog content that can actually be played through user-configured sources, not arbitrary unreleased movies found only on TMDB. Discover-only recommendations may show a clearly labeled Details / Find & Play action instead.
- Select hero entries from Continue Watching, featured playable items, or explicit user pins. Avoid expensive dynamic recommendation scoring on the main thread.
- First click on Play: start playback from user progress, ask Resume / Start Over only when behavior or preference requires it. Details opens full content page. My List toggles saved state with accessible feedback.
- Hero dots can be non-focusable indicators, with a separate small Next Featured action if manual hero switching is necessary; avoid requiring LEFT/RIGHT through many carousel dot stops.
- Scroll to the next shelf using DOWN from the hero action row. UP from first shelf returns to the nearest hero action, UP again goes to top navigation.
- Only rows with working destination/action expose View All.
- Show installed/configured providers as sources, with friendly names/icons and ability to open their library, never implying unsupported services are integrated.
- Continue Watching ranks actual saved progress across Films/Series, displays title/episode/time remaining, and survives provider deduplication.
- Home focus return from Details/Player restores original card position and shelf scroll offset.

## 7.2 Live TV

- Default visible tabs or quick filters: All, Favorites, Sports, News, Cinema, Music, Kids, provider-specific user categories; categories derive from actual playlists and EPG mapping. No phantom empty categories.
- Pin Favorites first, followed by useful auto-organized categories. Remember selected category, channel, scroll position, and last channel across visits.
- Display each row with channel name, logo or stable fallback, program title, current/next time, progress bar, source or quality only if pertinent.
- OK on row plays; long OK brings simple context actions: Favorite/Unfavorite, Channel Information, Alternative Source/Quality, Add to Multiview, Remind Me/Record Program when supported.
- On idle browse, optionally show lightweight docked preview. Preview is muted until explicitly activated and is disabled automatically under low-memory/multiview conditions. Never spawn a second decoder by default.
- Preserve native EPG grid and schedule scrolling with synchronized time ruler; do not substitute the website's content rows for program navigation.
- When EPG is missing: show Channel name + "Schedule unavailable" (localized), maintain playable channel and invite user to refresh/add EPG sources in Settings. Do not show invented schedules or extrapolate unknown program titles.
- Keep global EPG mapping and multilingual metadata intact. EPG scheduling, reminders, catch-up program selection, and recording scheduling remain accessible by remote.
- Fullscreen TV: OK reveals controls without pausing; when controls are hidden, UP/DOWN channel-surfs; LEFT opens the existing player side drawer or an equivalent explicit action. BACK dismisses controls before leaving playback. Preserve previous proven behavior.
- An erroring stream can fall back to alternate copies of the same channel per existing provider rules. The UI should show an unobtrusive status and accessible manual alternative.
- Never let Favorite star become a mandatory focus stop between channel row and categories. Channel-level context menu is an acceptable replacement for row-level tiny buttons.

## 7.3 Movies

- Show a shorter cinematic spotlight, then pinned genre/source filters and personalized catalog shelves.
- Source filter: All, one or more configured IPTV libraries, Jellyfin, Silo, Plex, accessible shares, enabled plugins where appropriate. Preserve merged duplicate versions under one title card with a version picker.
- Default filters: Genres, Release year, Language, Quality, Source, Sort and Favorites; a filter must be D-pad accessible and reversible with a single Clear All option.
- Playable title OK opens the Detail page; long OK offers Play, Resume, Add/Remove Favorite, Find Another Source, Mark Watched/Unwatched, and relevant download action if supported.
- Trending/top-rated rows from TMDB discovery must not automatically appear as playable titles when no configured source has them; use a distinct "Find & Play" badge/action.
- Incomplete catalogs: render progressive shelves without freezing the Home or Movie screen; maintain deterministic source ordering and stable item keys.

## 7.4 Series

- Same visual system as Movies, with clear "Next Episode", "Continue Series", Recently Added Episodes and Complete Series rows.
- Detail page supports Season selector, Episode list, resume at exact episode and timestamp, watched markers, runtime, audio/subtitle metadata where known.
- Special episodes ("Specials") remain accessible; skip missing seasons rather than inserting empty controls.
- Episode selection works using LEFT/RIGHT on seasons and UP/DOWN on episode rows; no broken transition between action row, provider/version chips, season chips, and episode list.
- Autoplay Next Episode preserves existing user setting; the episode card shows watched/progress even when multiple providers have the same episode.
- Synchronize saved watched state as existing provider integrations already do, without duplicate-marking or merging unrelated series by title alone.

## 7.5 Content details (Films/Series/People)

- Full-width backdrop behind a gradient, readable title block in left safe zone, poster optional at far left, metadata and long summary revealed below.
- Main actions in stable order: Play/Resume, Source/Quality picker (when multiple), My List, Trailer, Find & Play, Download (supported devices only).
- Below hero: versions/providers, seasons/episodes, cast, related titles, recommendations, details, audio/subtitle preview, and sources where relevant.
- Source chooser must show meaningful labels: provider, media quality, track compatibility, connection conditions; never expose a private credential or complete source URL.
- Cast/person detail navigation works through the same focus system, including clean focus restore on Back.
- Use one stable scroll container strategy per content screen; avoid unbounded RecyclerView-inside-ScrollView combinations that trap focus or inflate every episode.
- Missing metadata is quietly omitted, never replaced with false ratings or a broken-action label.

## 7.6 Discover and Search

- Discover is visual discovery (TMDB data and existing library/metadata). Its home-style shelves can include Trending, Genre Picks, Top Rated and user-curated collections.
- Separate states: "In your library", "Available from a configured provider", and "Discover only / Find & Play". Do not imply the user already has access to external catalog content.
- Global Search should be reachable from every browse screen via one top-level control; input needs the existing TV onscreen keyboard with a large search field and fast results.
- Search filter chips: All, Live, Movies, Series, optionally People; focusable, reachable by UP from search results and DOWN from the keyboard/header.
- Search retains query and results focus on returning from Details. Provide recent searches that can be removed and a clear search affordance.
- Empty result shows specific next steps: modify filters, check providers, or try Discover; never show a nonworking Play CTA.
- IMDb/TMDB metadata may populate descriptions/ratings, but do not merge incompatible identifier spaces or substitute metadata for actual stream verification.

## 7.7 Sports

- Dedicated Sports screen, not hidden deep inside Live TV. Featured Live Now tiles, Today's Fixtures grouped by sport/league, Upcoming, and EPG-matched channels.
- Day/date picker and sport filters use D-pad. Show local start time, event status, league and team names; live scores only when actual configured upstream data exists.
- Clicking a confirmed EPG-matched event opens channel picker if multiple options, then existing Live player. If unmatched, show "Channel not identified" and manual Live TV search; never guess a broadcast.
- Missing API-Sports or SportAPI.ai credentials: retain EPG-derived sports listings and offer explanatory settings without breaking the screen.
- Favorite team/league feature is optional future enhancement, not a new dependency for the redesign.
- Distinguish streaming source categories from editorial sports schedules.

## 7.8 Multiview

- Provide a dedicated obvious top-nav entry and a shortcut from Live TV. Start with a clean selector showing 2 / 3 / 4 panes only when the app/provider/device can support them.
- Initial screen: channel chooser using the same persistent channel categories and favorites. Every pane has a selected/focused indicator and exact currently assigned channel.
- D-pad LEFT/RIGHT/UP/DOWN selects pane; OK shows pane controls: Change Channel, Audio to This Pane, Fullscreen, Swap, Close Pane.
- One audible pane at a time; UI displays a clear sound icon, not just a faint border.
- Validate provider simultaneous-stream restrictions before starting each extra stream.
- Hardware capability: first test current 2-pane behavior, then 3, then 4 with controlled resource checks. Reduce decoder resolution or gracefully deny an extra pane if hardware budget is exceeded. A 4-pane layout is a capability, NOT a promised performance level.
- Suspend redundant animated backdrops, trailers, preload artwork, and invisible player instances while Multiview is active.
- Back returns to the previously focused Live/Multiview control without accidentally stopping all channels; use a clear confirmation only for intentionally closing an active session.
- Keep current per-pane quality fallback and stream error handling. Show unobtrusive pane-specific buffering/error state.

## 7.9 Catch Up, DVR, Recordings, Reminders

- Catch Up accessible from Live TV toolbar and More. Filter by channel, date and program; play provider-supported archived broadcasts only.
- EPG program details expose Watch from Start / Catch Up / Set Reminder / Record only when actually supported.
- Recordings screen: Scheduled, In Progress, Completed, Failed; usable with D-pad and clear playback/delete/stop confirmation.
- Reminders: visual calendar/time label, consistent add/remove action, existing notification/scheduling rules preserved.
- Timeshift/seeking in live streams may depend on provider support; indicate clearly when not available.
- Do not lose saved schedules or recordings during UI migrations.

## 7.10 Sources, Plugins, Shares, and Settings

- Sources page shows configured providers as large, legible focusable cards with simple status chips and content type summary; credentials remain masked.
- Add Source wizard: first choose Xtream / M3U / Stalker / Jellyfin / Silo / Plex / SMB / WebDAV as supported by current build, then QR phone pairing or TV entry, then Test Connection, then content scopes / save.
- Respect existing simultaneous providers; no forced single-source simplification. Keep browse, edit, enable/disable, remove, and import/export behaviors.
- Provider card focus should target the entire card. The first OK opens details; secondary context menu offers Edit, Refresh, Enable, and Remove with confirmation. Avoid six or seven tiny horizontal buttons.
- Keep Plugin manager, Stremio add-ons, installed JS extensions, catalog, and Streaming Sites, but present with explanatory labels and visible action focus, not raw technical rows.
- After an async plugin/store load, move focus to the first result (unless user has already moved elsewhere); not to a bottom Close button.
- Settings landing screen groups: Playback & Subtitles; Live TV & EPG; Providers; Movies & Series; Interface & Accessibility; Sports; Plugins & Add-ons; Data & Backup; Advanced & Diagnostics.
- Show current values and clear toggles. Never render a permanent Save/Cancel footer on auto-saving screens. Use Save/Cancel only for staged input forms.
- Advanced controls must be reachable without confusing the average viewer; explain side effects and provide Reset to Defaults with narrow scope.
- Preserve original backup/restore, language, PIN/parental control, non-English filters, Trakt/Simkl integrations where configured, and internal diagnostics.
- Keep update behavior as configured by the user; redesign does not reactivate recurring update prompts.

## 7.11 Player and accessibility

- Player graphics: minimal charcoal glass controls over video, readable title/clock, large scrubber and transport targets. Preserve the existing Media3 playback logic.
- One OK with controls hidden reveals controls; second OK activates focused transport; BACK first hides overlays, then exits only when no overlay is open.
- Live remote gestures remain consistent with previous working flow. Content player can focus seek bar and source/quality/track menus without making the stream pause unexpectedly.
- The settings menu exposes audio language, subtitle track, subtitle size and color, black outline, delay, playback speed, aspect/zoom, sleep timer and external player when available.
- Respect subtitle track forced/default metadata, PT-BR preference, and text-vs-image subtitle limitations; ensure no doubled subtitle renderer or duplicate track overlay.
- Protect high bitrate playback on this particular Fire TV: the previous experimental 4K fix has a 128MiB target for normal buffer and 160MiB for extra buffer. Do not regress that behavior as an incidental UI refactor or launch an additional video decoder underneath 4K playback.
- Continue supporting HLS, DASH, RTSP and server transcoding where the current app already does.
- All text and control labels have content descriptions and appropriate contrast; no information is conveyed by color alone.
- Accessibility focus and D-pad focus agree, and long-press-only actions also have an explicit visible menu alternative.

# 8. Remote-control focus model (mandatory)

Design navigation as an explicit graph, not merely Android's default geometric FocusFinder.

## 8.1 Key behavior

| Input | Catalog browse | Live TV list | Fullscreen Live | Dialog/detail |
|---|---|---|---|---|
| UP / DOWN | Previous/next shelf or vertical item; top shelf UP -> nav | Move in categories/channels/programs, with explicit boundaries | With controls hidden: change channel | Move among logical controls |
| LEFT / RIGHT | Next/previous card, nav tab, or enter left menu at left edge | LEFT on first channel column -> selected category | LEFT with controls hidden -> player menu where already supported | Change season/filter/button within row |
| OK | Open highlighted title / perform labeled action | Play channel / activate program | Reveal controls first; then activate | Activate current control |
| Long OK | Context menu for card/shelf | Favorite, sources, multiview, program actions | Existing player-specific context if supported | Only where safe; alternate visible action |
| BACK | Close drawer or go to parent / return same focus | Exit filter/picker before leaving Live | Close overlay first, then return to last browsed channel | Close top dialog first; restore invoker focus |
| HOME | Defer to TV/Fire OS and installed launcher | Same | Same | Same |
| Repeated arrows | Scroll/focus continuously, no lost keys | Scroll virtualized channel list | Debounce channel changes only if needed | No focus escape |

## 8.2 Focus invariants

1. Exactly one visually apparent focused control in the active TV window.
2. The selected page is distinct from the focused button. A selected/unfocused item must not look as if it owns the remote.
3. Every reachable control has a meaningful activation.
4. No arrow key leads into invisible, GONE, hidden-under-overlay, or offscreen content.
5. No focus trap at the end of a RecyclerView, within nested scrolling, on a dialog footer or in an empty list.
6. Focus returns to the originating poster/channel and exact scroll offset on Back from details/player.
7. Each page restores its previous focus on revisiting, but only if that item still exists. Otherwise pick nearest sensible replacement.
8. Modal dialogs disable focus on the page beneath them and provide initial focus on the primary safe action.
9. RIGHT from last poster of a shelf may stop at last poster; DOWN changes row without resetting to unrelated positions. LEFT from first poster reaches the intended edge action or top-level navigation, not a dead zone.
10. Changing providers, filters, or content asynchronously cannot steal focus from an action the user has already selected.
11. Live categories remain shown and focusable even after multiple visits, guide toggles, source changes, Back navigation, and app suspend/resume.
12. On Fire TV, menu/Back/Home remote events must not be intercepted in a way that breaks system navigation or the working dumbtv launcher.
13. Test physical Fire remote and ADB DPAD key events; emulators alone are not adequate.

## 8.3 Focusing explicit edges

- Top bar DOWN -> hero primary action or first active control of the selected page.
- Hero primary action UP -> selected main nav tab; DOWN -> first Continue Watching card or next existing shelf.
- First poster row UP -> its shelf header View All (when action exists), then nav/hero, never skipping header.
- Poster row DOWN -> closest card in next shelf; preserve approximate horizontal index and avoid O(n) scans.
- On focused View All, DOWN -> first poster; UP -> next logical previous section.
- Search results UP -> selected result filter chip; filter UP -> search input/header.
- Live channel LEFT -> selected category directly; category RIGHT -> first channel in that category.
- Guide topmost cell UP -> guide toolbar or selected tab; never disappear behind preview.
- Details action row DOWN -> provider versions (if present), then seasons (if present), then episodes; UP reverses.
- Player track list and submenu: BACK -> player controls, restoring selection; BACK again -> clean playback, no stack overflow.

# 9. Architecture-specific implementation guide

## 9.1 Verified existing project shape

The current local codebase is Kotlin + native Android Views/XML with responsive resource qualifiers. Key files/directories verified during this task:

| Concern | Current code entry point / resources | Redesign guidance |
|---|---|---|
| Main application UI + remote dispatch | app/src/main/java/com/lumora/MainActivity.kt | Keep lifecycle/player behaviors, replace presentation and focus routing incrementally |
| Home/content spotlight | MainActivitySpotlight.kt and existing activity_main.xml | Rebuild hero layout and content binding using existing content model |
| Global app navigation | app/src/main/java/com/lumora/ui/NavRail.kt; activity_main.xml | Choose top navigation or a hybrid shortcut drawer; do not leave two competing permanent navigation systems |
| Shelves and poster lists | adapter/ShelfAdapter.kt; PosterGridAdapter.kt; item_shelf.xml; item_shelf_poster.xml; item_poster_grid.xml | One reusable TV shelf/card system, explicit focus rules, recycled image jobs |
| Catalog and category grouping | MainActivityCatalog.kt; MainActivityCategories.kt; model/ContentShelf.kt; util/* | Reuse original category/progress/provider merging logic |
| Live TV and EPG | MainActivityEpg.kt; adapter/LiveGuideAdapter.kt; item_guide_channel_row.xml | Permanent category column and non-overlapping guide/preview |
| Content details | MainActivityLists.kt; MainActivityCast.kt; activity_main.xml | Improve hero and action/season/episode focus transitions |
| Search | MainActivitySearch.kt; dialog_search.xml; ui/OnScreenKeyboard.kt; adapter/SearchResultsAdapter.kt | Preserve custom keyboard; repair filter focus routing |
| Discover | MainActivityDiscover.kt; dialog_discover_search.xml | Reuse metadata pipeline; distinguish playable vs discover-only |
| Sports | MainActivitySports.kt; adapter/SportsAdapter.kt; item_sports_* XML | Cinematic match tiles, accurate EPG channel matching |
| Multiview | MainActivityMultiview.kt; item_multiview_pane.xml; item_multiview_picker_row.xml | Keep player implementation, replace chooser and pane chrome |
| Catch Up | MainActivityCatchup.kt; adapter/CatchupAdapter.kt; item_catchup_row.xml | New visual list, old provider semantics |
| Player | MainActivityPlayer.kt; PlayerManager.kt; PlayerTrackController.kt; ui/OutlineTextView.kt | Retain decoder/track behavior and subtitle handling |
| Subtitles | MainActivitySubs.kt; player/PortugueseSubtitleLanguage.kt | Preserve PT-BR priority and avoid duplicate subtitle rendering |
| Provider/settings | MainActivityProviders.kt; MainActivitySettings.kt; activity_settings.xml; item_iptv_provider_row.xml | Simplify rows, use focused states, keep all scopes |
| Plugins and sites | MainActivityPlugins.kt; MainActivityScraperSettings.kt; plugin/* | Same engines, redesigned chooser and clear test/status states |
| SMB/WebDAV | MainActivityShares.kt; MainActivityFileBrowser.kt | Keep shares and directory browsing accessible |
| Watched / integrations | MainActivityWatched.kt; MainActivityTrakt.kt; MainActivitySimkl.kt | Preserve history and sync |
| Cache / persisted state | cache/*; data/local/*; data/backup/BackupManager.kt | Do not change schemas for visual-only change |
| Brand style tokens | res/values/colors.xml; res/values/dimens_lumora.xml; res/values-sw540dp/*; res/drawable/* | Create consistent 10-foot design tokens |
| Tests + visual references | app/src/test/*; docs/screenshots/*; docs/design-review-2026-10.md | Add interaction tests and baseline captures |

The current NavRail expands on focus and tracks last content focus. This behavior should be deliberately replaced/reused, not accidentally duplicated, if implementing the proposed top bar. Current UI uses the Lumora Nightfall amber palette. Keep the recognizable Lumora brand identity while changing overall layout.

**Before editing files:** Enumerate all code-defined screens and conditional actions, and check the actual installed build against current repository HEAD. The latest installed 5.8-personal.10 version may differ from another checked-out branch. No file name in this guide is permission to overwrite a more recent implementation.

## 9.2 Component plan

Build shared primitives, not dozens of independent screen-specific patterns:
1. TvNavigationBar: safe bounds, visible page state, optional overflow, predictable focus.
2. TvHero: artwork, gradient, metadata, actions, manual indicators, fallback art.
3. TvShelf: one title, optional View All, keyed RecyclerView, row focus memory.
4. TvPosterCard / TvLandscapeCard / TvChannelCard: consistent selectable states and progress.
5. TvFilterChip and TvFilterRow: readable chips and focus restoration.
6. TvScreenHeader and TvStatusBanner: empty/loading/error states without modal spam.
7. TvSideCategoryPane: always-present category navigation for Live and multiview channel chooser.
8. TvGuideRow and TvProgramCell: accessible program grid with non-overlapping preview.
9. TvModalSheet: title, single primary action, explicit Back and focus restoration.
10. TvFocusCoordinator: route-focused navigation graph, saved focus anchors and RecyclerView handoff.

Prefer shared drawable selectors for focused, selected, focused+selected, disabled, and error states. Add tests of color and focus resolution. Each ViewHolder must reset scaleX/scaleY/translationZ and cancel stale image jobs on rebind/recycle.

## 9.3 Presentation/data separation

- Kotlin adapter/view binding translates the existing model into renderable cards; source clients and media engines remain outside view code.
- A HomeShelfDefinition stores id, section type, sort order, display title and content collection, with stable keys and local persisted pin/hide order.
- Keep program timestamps as true instants in data; localize display times only in formatting layer.
- No repeated network fetching from onFocusChange. Focus may update visible backdrop from already cached artwork.
- Never block the UI thread on playlist parsing, metadata, EPG sync or thumbnail decoding.
- Incremental paging and diffing for massive playlists; do not keep full expanded thumbnail bitmaps for hundreds of offscreen entries.
- Restore row/column indices by stable content/channel IDs rather than just numeric positions, so updates don't focus the wrong item.
- If a source is removed or disabled, remove stale visual recommendations and restore nearest valid focus; do not corrupt other provider data.
- Unified title cards keep an internal list of viable versions; source picker enumerates only versions matching the selected title.

## 9.4 Compatibility strategy

- TV first: implement TV values-sw540dp resources and TV-focused controllers. Retain current phone layouts/scale until explicitly redesigned.
- Preserve Android Auto stationary-only warning, host gating and rotary navigation; don't ship an untested new TV-only focus graph into car display mode.
- Native app only, no remote web dependency for the visual shell.
- Keep existing translations and add new localized strings, initially English and pt-BR, then support remaining locales with tested fallback.
- No feature gated behind user account, paywall or additional mandatory cloud service.
- Maintain backward compatibility with saved XML backup/settings and provider credentials.

# 10. Performance and reliability specifications

The Hisense 58U6HF is a constrained Fire OS device. Earlier diagnostic notes reported only approximately 342–357 MB free during playback and some high-bitrate 4K streams around 38–44 Mb/s; these are situational observations, not hardware guarantees. Treat GPU memory, image decoding, video decoder count, and focus responsiveness as hard design constraints.

## 10.1 Performance budgets (engineering targets, not existing measured facts)

| Metric | Initial acceptance target | How to validate |
|---|---|---|
| Warm Home revisit | Visually interactive in about 1–2 seconds | Fire TV ADB timing across 10 repeats |
| DPAD focus reaction | Feels immediate, target <=100ms for most moves | Input timestamps to focused-state draw |
| Normal focus animation | <=150ms, no blocked repeats | Slow-motion camera/ADB focus log |
| Smooth shelf navigation | Aim 50–60fps on device; no systemic multi-frame stalls | FrameStats / profile GPU rendering |
| Memory growth | No steadily increasing RSS across 10-minute browsing loops | dumpsys meminfo and repeat trials |
| Background catalog | No invisible media decoder in use without explicit preview | dumpsys media.codec + process state |
| Bitmap behavior | Downsample to card target size; bounded cache and recycled holders | Memory profiler / heap spot checks |
| Multiview | Admission check before extra pane; no silent OOM | Incremental 2 -> 3 -> 4 trials |
| Network | Lazy metadata load, bounded concurrent image loads; no repeated full-catalog pull on every focus | Per-screen request counts and app logs |

Avoid imposing extremely strict numeric budgets without measuring hardware baseline; improve and report real before/after values. Prefer responsiveness and stream stability over decorative animations.

## 10.2 Design for adverse conditions

- Slow/failed artwork: deterministic placeholders with intact navigation.
- Offline provider: status tile with Retry/Edit, other providers stay available.
- TMDB rate limit/missing key: gracefully disable Discover-dependent shelves, keep local library and Live TV working.
- No EPG: live channels still playable, clearly labeled schedule unavailable.
- Multiple providers with overlapping catalog: dedupe cards, preserve all alternatives.
- Provider stream 404/timeout: existing fallback and meaningful error state, no infinite spinner.
- Subtitles absent: no blank permanent overlay; subtitle selector accurately reflects availability.
- Memory pressure: disable extra previews/animations first, reduce images, maintain main stream and input handling.
- Unsupported codec/audio: keep external player handoff/transcoding fallback, no new forced player.
- Background/foreground and TV sleep/wake: persist focus and playback state, avoid duplicate sessions.
- Rapid DPAD repeat: no focus teleport, ghost border, stuck animations or view recycling races.
- App language/font-scale changes: no clipped labels, inaccessible actions, or hardcoded English UI text.

# 11. Required verification of existing UX defects

Treat docs/design-review-2026-10.md as the starting audit. The redesign must explicitly resolve at least the following previously identified issues:

| Audit ID | Verification outcome required |
|---|---|
| F-01 | Settings/provider/plugin rows AND selected nav item show visible ring whenever focused |
| F-02 | Search filter chips accessible directly with UP/DOWN between keyboard and result grid |
| F-03 | First shelf View All reachable; Home View All never a dead action |
| F-04 | Browsing nav disabled behind Settings; no misleading global Save/Cancel on instant-save panes |
| F-05 | First Live Guide row UP escapes to toolbar; category reached with one LEFT from channel |
| F-06 | Detail actions <-> versions <-> seasons <-> episodes all connected in both directions |
| F-07 | Plugin results can be focused after async load; entire plugin row legibly highlighted |
| F-08 | All recycled adapter views reset focus transforms and cancel pending artwork jobs |
| Other F-09 to F-17 | Review the full audit again and either fix every applicable issue or document justified non-applicability |

After screen refactor, rerun focus graph tests on all currently existing screen modes, not just the newly rendered Home. Do not claim audit closure without actual TV evidence.

# 12. Mandatory regression and acceptance tests

## 12.1 Navigation smoke tests (physical Fire remote)

- [ ] Cold launch with at least one provider; initial control has a visible ring.
- [ ] Home -> Live -> Movies -> Series -> Sports -> Discover -> Multiview -> More -> Settings and Back using only arrows, OK, Back.
- [ ] All top-level tabs reachable without clipping on Hisense display.
- [ ] TOP nav UP/DOWN and LEFT/RIGHT always make predictable transitions.
- [ ] Home hero Play, Details and Favorite work, and Back restores original focus.
- [ ] From first Continue Watching poster UP reaches working shelf header/hero, not a focus trap.
- [ ] Every shelf View All actually opens corresponding grid; Back restores card index.
- [ ] No item in Home / Movies / Series is focusable without a working action.
- [ ] Long titles, long translations and missing artwork remain usable.
- [ ] Rapid 50 consecutive D-pad inputs do not leave a ghost ring or lose scrolling.
- [ ] Settings overlay cannot pass focus to background navigation.
- [ ] Restore last focused item after Home -> Details -> Player -> Back -> Back.
- [ ] Fire OS physical HOME still returns to the configured dumbtv launcher; no key interception changes.

## 12.2 Live TV, EPG, DVR

- [ ] Category column always visible on initial entry, after relaunch, after leaving guide, and after Back.
- [ ] LEFT from focused channel goes directly to its selected category.
- [ ] RIGHT from category returns to its channel list.
- [ ] Watch channel, navigate away, revisit and resume last channel/focus.
- [ ] Live player OK reveals controls without pausing.
- [ ] With hidden live controls UP/DOWN changes channel; LEFT opens designated drawer.
- [ ] EPG timeline/program cells focus without being covered by preview.
- [ ] Unavailable EPG is shown as unavailable, channel still playable.
- [ ] Program reminder sets, survives restart, can be canceled.
- [ ] Recordable program can be scheduled, viewed and canceled.
- [ ] Catch Up available only when provider supports program/archive.
- [ ] Manual alternate channel/source remains available after stream failure.
- [ ] Channel Favorites pin/unpin and persist.

## 12.3 Movies / Series / Sources

- [ ] Multiple source versions merge without losing the ability to select a version.
- [ ] Playable vs Discover-only titles have accurate action labels.
- [ ] Movie Resume position stays correct through Details/Back.
- [ ] Series next episode, season picker, specials and watch marks work.
- [ ] Original subtitles defaults remain in PT-BR when available; track picker shows one selected track.
- [ ] Classic yellow subtitles with black border work at chosen size without doubles.
- [ ] Jellyfin/Silo/Plex progress sync where configured stays intact.
- [ ] IPTV Xtream/M3U/Stalker catalog and all configured playlists survive.
- [ ] SMB/WebDAV folder navigation and playable file seek work.
- [ ] Add/Edit/Disable/Delete source flow respects confirmations and masking.
- [ ] Backup/export/import round trip preserves source/user settings.
- [ ] JS Plugins and Stremio addons open, install and can be managed.
- [ ] Plugin store loading restores focus to first result rather than Close.
- [ ] Search filters and discover Find & Play remain functional without false results.
- [ ] Original app signing and package identity remain unchanged.

## 12.4 Multiview, stability and compatibility

- [ ] Existing two-channel Multiview works and audio pane selection is obvious.
- [ ] Test three/four channels only if hardware/source admission checks allow.
- [ ] Low-memory admission failure is explained, not a crash/restart.
- [ ] No audio plays from more than one pane unexpectedly.
- [ ] High-bitrate 4K playback regression tested separately from 2-pane multiview.
- [ ] 10-minute poster-scroll endurance run shows bounded memory usage.
- [ ] 10-minute live TV category-scroll and guide-scroll endurance run.
- [ ] 10 launch/suspend/resume cycles preserve focus and avoid orphan playback.
- [ ] TV disconnected from Internet: still navigable and shows actionable errors.
- [ ] 720p screen, 1080p screen, 4K TV output, different Android density, and overscan tests.
- [ ] English, Brazilian Portuguese, and one long-text language tested visually.
- [ ] Phone and Android Auto (parked-only) old layouts/behavior not accidentally broken.
- [ ] Automated unit/navigation tests and signed release build verified before TV installation.

# 13. Delivery plan (incremental, reviewable, no big-bang swap)

**Phase 0: Inventory / baseline.** Read README, AGENTS, existing audit, the installed build and current git branch. Capture full existing Home/Live/Movies/Series/Settings/Player screenshots and focus-state video. List all feature entry points, baseline warm navigation timings and memory. Identify backup and rollback instructions. No modification before baseline evidence.

**Phase 1: Design tokens + TV primitives.** Introduce palette/dimensions, focusable cards, one shared selector, predictable focus coordinator and section layouts behind feature flags. Keep existing navigation as fallback while testing the new one.

**Phase 2: New Home + global browse navigation.** Implement responsive compact top nav, CineJoy-inspired hero, Continue Watching, Sources and shelves. Wire View All and fallback states. Verify Back focus restore. Perform user screenshot review.

**Phase 3: Live TV and EPG.** Create always-visible categories, redesigned channel rows/toolbar, dock preview and guide interactions. Test last channel restore, remote arrows, live player controls and EPG. This is a P0 independent acceptance gate.

**Phase 4: Movies / Series / Details / Discover / Search.** Convert posters and collections to shared primitives; fix season/episode/source focus; preserve progress sync; add Discover status distinctions; repair search chip navigation.

**Phase 5: Sports / Multiview / Catch Up / DVR / Settings / Sources / Plugins.** Reuse existing engines, redesign each reachable surface and its empty/error states, never hide any current feature.

**Phase 6: QA and performance.** Full D-pad traversal, memory, 4K, EPG, 2-pane multiview, responsive layouts, translations, and player regressions. Fix crashes/focus traps, profile image decode and avoid unnecessary players. Run unit tests, record existing unrelated failures separately.

**Phase 7: Release.** Build signed APK with original permitted user-owned key and incremented version, verify package/cert continuity, install via update without data wipe, smoke test actual Hisense physical remote. Do not publish externally or overwrite the user's stable backup. Provide change log, performance comparison, visual before/after screenshots, and rollback procedure.

Deliver each phase in a small local git branch/commit with code review and a precise checklist. Avoid combining UX, network source migrations and player buffer experiments into one unreviewable commit.

# 14. Definition of done

The redesign is complete only when all of these are true:
1. A person can open the Home screen and immediately recognize how to watch a movie, resume a show, or open Live TV without instructional text.
2. The visual style is faithful to the supplied CineJoy reference's cinematography, density, green-black backdrop gradient and poster shelves, while remaining distinctively Lumora.
3. D-pad navigation is reliable across every real screen and modal, including edge transitions.
4. Live TV categories are permanently visible. No "hide category bar" mode exists on TV.
5. Every original Lumora function is reachable and works in the redesign or its original validated backend path.
6. Multiple providers, favorites, watch positions, EPG, QR/pairing, plugin configuration, subtitle preference and backups are preserved.
7. No app crashes, orphaned players, unreadable controls, empty dead actions, unexplained focus moves or new 4K regressions are introduced.
8. User has personally reviewed screenshots and physically navigated the Fire TV before the redesign is designated final release.

# 15. Implementation handoff instruction for a coding agent

You are implementing a complete TV-first visual and UX overhaul of Lumora. Use this document as a product/interaction specification, not as license to delete or replace backend features. First inspect the actual current checkout and installed version, read the existing design audit and identify differences between the specification and code. Create a small staged implementation plan, prioritize the Home visual system and the always-visible Live TV categories, build and validate one screen at a time. Keep the source integrations, player, data, identity and personalization intact. Use the supplied CineJoy screenshot as inspiration, not as a copied webpage. Do not mark a milestone complete without a physically demonstrated D-pad focus traversal and screenshot evidence. Preserve existing private user configuration and allow rollback through reinstalling a correctly signed higher-version build, never by wiping app data.

---

## Reference/source notes

- CineJoy reference inspected: https://www.cinejoy.pk/ (homepage layout and publicly visible browsing section names; site contents can change).
- Visual reference: user-uploaded full-page screenshot in the request initiating this document, 2026-10-23.
- Lumora README and verified local source: I:\codex\firetv-hisense\lumora-evaluation\lumora-redesign.
- UX issue inventory: docs/design-review-2026-10.md (October 2026).
- Current experimental playback notes: I:\codex\firetv-hisense\lumora-production-20261021\LUMORA-4K-FIX-20261022.md.
- Hardware context: Hisense 58U6HF, Fire OS 7 / Android 9 (API 28); verify hardware before changing performance-critical behavior.

**This file is a design/build specification, not evidence that its recommended changes have already been implemented or tested.**


---

# 16. REVISION 2: measured visual reference and mandatory redlines (2026-10-23)

**Interpretation rule:** Sections 16 onward are the authoritative V2 redline and take precedence over qualitative or conflicting measurements in Sections 1–15. Keep the earlier feature-preservation requirements. This revision used the exact uploaded screenshot, existing Lumora repository screenshots and inspected source files. It is a design specification, not proof that the app has been changed.

**Safety of reference:** Multiple third-party scanners flagged cinejoy.pk as potentially malicious in October 2026. Do not execute or embed its scripts, ad code, CSS bundles, APKs or player components. Use the user-supplied picture for visual observation and build ORIGINAL native Android UI, using legally available poster/backdrop assets.

## 16.1 Coordinate methodology: be precise without false precision

The supplied entire-page raster is **480 x 2048 pixels**. It is a downscaled screenshot of an unknown browser viewport. We can quantify pixels IN THIS IMAGE, not recover the original website CSS, native asset resolution or DOM measurements. The measured rectangles have approximately +/- 2 to 5 source-pixel uncertainty for high-contrast edges and greater uncertainty for gradients. Never call these original site CSS pixels.

Measurement units: SRP = source raster pixel (x=0..479, y=0..2047). TV-DP = Android logical density-independent pixels obtained from actual TV display metrics. SCREEN-PX = screenshot device pixels, not interchangeable with dp. On a test 960 x 540dp TV canvas, a reference horizontal proportion converts by a factor of ~2, but do not multiply source font sizes or tiny web hit targets blindly. Re-measure on the Hisense device. Reference horizontal percentages are usually more reliable than full-page normalized heights.

## 16.2 Top-fold coordinate inventory: user image

| Component | Approximate image coordinates (SRP) | Actual visual property | Android TV target |
|---|---|---|---|
| Background hero | x 0-479, y 0-200 | Full bleed, no outer card shape | Hero 240-270dp tall on 960x540, bottom blend |
| Minimal logo | x 11-23, y 8-21 | Small white brand icon on artwork | Keep original Lumora brand; safe margin >=32dp |
| Floating upper navigation | x ~341-470, y ~5-20 | Subtle rounded translucent pill at far right | 48-54dp high with D-pad sized controls |
| Title artwork | x ~16-162, y ~83-111 | Large movie wordmark, left half | Title image optional; readable fallback |
| Metadata row | x ~16-150, y ~119-125 | Rating, year and short tags | 13-15sp legible, concise, truthful |
| Summary text | x ~16-158, y ~130-157 | Three short lines on darkened artwork | 2-3 lines, 15-17sp, max 380-430dp width |
| Hero actions | x ~16-84, y ~165-179 | Dominant white Play pill and secondary circular actions | >=48dp focusable buttons, not tiny icons |
| Carousel indicators | x ~432-465, y ~165-171 | Very small horizontal marks | Noninteractive indicators unless remote actions added |
| Hero transition | y ~186-231 across full width | Dark green translucent fade, no hard border | Multi-stop scrim into catalog canvas |
| Continue Watching heading | x ~16, y ~216-222 | Small white label directly after fade | 18-20sp TV, align with card leading edge |
| Resume images | x ~16-245, y ~230-279 | Landscape frames, third card with progress bar | 16:9 thumbnails 180-210dp wide |
| Provider heading | x ~16, y ~299-306 | Quiet label | Show enabled real sources only |
| Provider logos | y ~311-342, repeated x positions | Square branded logo tiles | 60-70dp focusable, show source name on focus |
| Personalized shelf header | x ~16, y ~359-366 | Content-specific title and optional chevron | Only if viewing history actually supports it |
| First poster track | x ~16-479+, y ~371-448 | Dense full-image portrait tiles | 100x150dp-ish cards, no padded dark wrappers |
| Section View All | Right edge x ~448-465, recurring | Quiet small secondary action | True reachable TV focus target |
| Catalog body | y >=250, broad blank margins | Almost uniform near-black green | Primary canvas #04120B |

**Measured actual RGB:** Dominant exact pixel across lower image is RGB(4,18,11), **#04120B**. Repeated nearby shades are #04100A, #031009 and #04110A. At source x=0,y=250, the pixel is #04120B. These are screenshot pixels, not proof of the website stylesheet. **Use #04120B as first-pass Lumora cinematic canvas** rather than the existing navy #07090E; retain Lumora amber #FFB43C for focus and key actions. Do not use bright green buttons, panel backgrounds or heavy neon outlines.

## 16.3 Quantified poster geometry

Across several shelves: left gutter about 16 SRP = 3.3% of width; poster about 49-51 SRP wide, 75-78 SRP high, approximately 2:3; gap about 4-6 SRP; around eight complete cards and a partial next card visible. Track headings align precisely to poster x. Page-level View All aligns to the right safe edge. No giant poster containers or large permanent labels below each image.

For 960dp TV width: outer gutter 32dp; poster width 98-106dp; poster height 147-159dp; gap 9-12dp; approximately 8 full cards per row. Formula: floor((availableWidth - 2*outerGutter + interCardGap)/(posterWidth + interCardGap)). Choose dimensions based on real measured viewport. A ninth card teaser may appear partially, but its focused ring must be scrollable fully into the safe area. Never clip or shrink the focused poster just to maintain the teaser. On 720dp logical width use 86-94dp posters and 24dp gutter; on 1280dp use 112-130dp with 36-40dp gutter and recompute visible count.

Source image shelf heading spacing often repeats after ~105-120 SRP vertically. This proves a dense editorial rhythm, not a rigid TV vertical layout. On TV, aim to show hero and the start of first row on the initial fold. Once scrolled, keep content rails compact and evenly spaced.

## 16.4 Actual screenshot shelf sequence and locations

| Reference row | Heading y (SRP) | Image y (SRP) | Translation to Lumora |
|---|---:|---:|---|
| Featured title | 83-178 | 0-200 | Playable hero with true source |
| Continue Watching | 216-222 | 230-279 | Highest-priority user history |
| Browse by Provider | 299-306 | 311-342 | Your Sources, only configured source logos |
| Because You Watched... | 359-366 | 371-448 | Recommendation only if supported by history |
| Trending Movies | 471-476 | 485-561 | TMDB/library aware |
| Trending Series | 573-580 | 592-668 | True series items |
| New on Netflix example | 695-702 | 709-785 | Label by genuine configured source, not assumed |
| TV Series on Netflix example | 809-815 | 823-899 | Same source authenticity rule |
| Award Winning Movies | 912-918 | 927-1004 | Metadata-backed |
| Award Winning Shows | 1021-1028 | 1037-1111 | Metadata-backed |
| Top Rated Movies | 1132-1140 | 1149-1227 | Defined rating/source |
| Top Rated Series | 1247-1254 | 1261-1338 | Defined rating/source |
| Oscar Winners | 1364-1371 | 1377-1455 | Licensed/curated metadata |
| Psychological Thrillers | 1473-1480 | 1490-1569 | Genre-based |
| Cannes Film Festival | 1579-1587 | 1593-1670 | Curated source only |
| Top Halloween Movies | 1702-1711 | 1718-1794 | Seasonal/personalized |
| Rotten Tomatoes Best Movies | 1809-1818 | 1823-1897 | Only with valid rights/metadata |
| Mindfuck Movies | 1919-1928 | 1934-2013 | Family-safe naming as needed |
| Based on a True Story | ~2030 | offscreen | Optional curation |

Key composition characteristics: almost no large section borders, sparse text, consistent poster heights, continuous background, carefully darkened hero rather than all-black wall, grouped personalized and generic shelves.

## 16.5 Observed differences from current Lumora

Repository historical screenshot films.png (1920x1080) shows a very tall two-row page header, a roughly 400px permanent left category panel, large poster containers of roughly 260px width and only about five visible title tiles. Reference screenshot packs much more content in the same horizontal space. **Movies and Series should give their width to shelves and move category control to a horizontal chip row; Live TV is the deliberate exception with ALWAYS VISIBLE categories.**

Historical live-tv.png has category column and program grid, but top-right preview overlays EPG blocks; docking is necessary. Historical settings-providers.png retains a giant generic bottom Cancel/Save footer and visible browse tabs behind an overlay; remove those structural defects. Existing screenshots do not prove current installed personal.10 screen state: capture actual build before editing.

## 16.6 Exact differences in graphical grammar

**Website**: artwork is the container, text mostly belongs outside the art except progress or editorial hero. **Old Lumora**: posters sit inside thick padded containers, large gray labels overlay bottoms, large header buttons repeat on every row. **New Lumora**: focus outline outside poster, bottom dark title overlay only when artwork requires it or on focus, metadata in Details. Content breathes via fine gaps, not huge dark boxes.

**Website**: heading plus tiny View All. **New TV**: small clean heading with a predictable 48dp focus target on the right, but do not show View All for empty/nonlinked rows.

**Website**: thin floating top nav. **New TV**: same floating spirit, larger focusable targets, explicit selected vs focused states.

**Website**: film imagery fills hero with right-weighted bright subject. **New TV**: preserve film subject by art-directed crop and left multi-stop scrim; never cover a face with a default title plate.

**Website**: tight logo row for platforms. **New TV**: configured provider shortcuts only, not brand logos implying subscriptions the user lacks.



# 17. Detailed TV artboards, geometry and optical alignment

The following dimensions are recommended first-pass implementation tokens, not claims about the original website's CSS. Use screenshots from the physical Fire TV to calibrate final values.

## 17.1 Home in a 960 x 540dp reference window

Safe content x=32..928dp and y=22..518dp. Artwork may bleed into unsafe edges; buttons, text and selected poster focus rings cannot. Draw the background across the full 960 x 540dp area, then layer a LEFT directional scrim, BOTTOM catalog fade and optionally a slight TOP nav contrast scrim.

Recommended vertical regions:
- Floating navigation row: top 22-78dp. Use 50-54dp click targets. Reserve at least 32dp from the right physical edge.
- Backdrop: top 0-260dp; image focal subject ideally within x=480..905.
- Wordmark/title fallback: x=42..420, approx y=94..146. Prefer title graphics only when high-quality and rights-compatible; never require them.
- Secondary metadata: x=43..423, approx y=154..174.
- Overview: x=43..423, approx y=178..221. Max 3 lines, fade or ellipsize rather than overlaying buttons.
- Hero primary and secondary actions: x=42 onward, approx y=223..273; each action has visible focus treatment.
- Seamless fade into shelf canvas: y=228..300. The fade should remove detail behind shelf headings without making half the hero gray.
- First section heading: around y=284..310; card row around y=320..435.
- On a 540dp-high display, do NOT force the Providers row fully on first fold. It is acceptable to glimpse the next heading near screen bottom, provided no focused poster is cut off and Home can scroll to it instantly.

Adjust hero height for the longest translated title or for a featured item that has no metadata. Make section y dynamic through measured heights: the sample above is an artboard, not an invitation to hardcode overlapping negative margins.

## 17.2 Optical alignment and text rules

- All shelf headings, poster left edges, hero copy and source row should share one primary x-axis, with at most 8dp intentional offset for emphasis.
- Align top nav to the right-safe edge, independent of hero copy; long locales may replace labels with a More overflow menu, never shrink font below 13sp to squeeze them.
- Poster surfaces maintain true artwork aspect ratio using centerCrop only if it does not cut essential title art excessively; optionally use fitCenter with blended background for highly unusual aspect ratios.
- Cast portraits, channel logos, episode stills, backdrops and film posters have separate crop policies and separate caches. Never transform a landscape frame into a stretched poster.
- Reserve 3-4dp external focus ring space. A 1.05x focused poster must not overlap a text heading, change its parent layout, or occlude another row's focus.
- Remove routine permanently visible captions over poster artwork. On focused card, show a small black gradient and accessible title if artwork is missing/ambiguous. The title must also be spoken by accessibility services.
- Shelf header baseline is consistent; text measure rather than guessing visual centering around thumbnail row.
- Do not render a provider logo on top of a poster unless user-selected and purposeful; multiple providers for the same title belong in the details/source picker.
- Keep images saturated, but never automatically tint or recolor actual film poster artwork to green. The page chrome is green-black; the posters provide color.

## 17.3 Component dimensional tokens

| Token | 960x540dp candidate | Why / behavior |
|---|---:|---|
| tv_safe_x | 32dp | Overscan and right focus ring |
| tv_safe_y | 22dp | Overscan top/bottom |
| tv_page_left | 32dp | Align title and shelves |
| nav_height | 52dp | TV focus target |
| nav_gap | 2-6dp | Compact but usable |
| hero_height | 260dp | Cinema framing, first shelf peek |
| hero_copy_max | 392dp | Prevent text over faces |
| hero_title_max_lines | 2 | Preserve visual hierarchy |
| hero_summary_max_lines | 3 | Readable, concise |
| hero_primary_min_width | 96dp | Play/Resume prominent |
| tv_focus_stroke | 2.5dp | Consistent focused state |
| tv_focus_max_scale | 1.05 | Avoid card collisions |
| poster_width | 102dp | Eight-ish cards visible |
| poster_height | 153dp | 2:3 poster |
| poster_gap | 10dp | Dense shelf |
| poster_corner | 7dp | Clean minimal rounded card |
| episode_wide_width | 184dp | 16:9 still + label |
| episode_wide_height | 104dp | 16:9 |
| provider_tile | 64dp | Source image, focus-sized |
| provider_gap | 12dp | Readable logo row |
| shelf_header_sp | 18sp | Establish hierarchy |
| hero_title_sp | 34sp | Strong visual hierarchy |
| body_sp | 15sp | 10-foot readability |
| metadata_sp | 13sp | Concise secondary data |
| shelf_section_gap | 24dp | Dense but non-overlapping |
| dialog_max_width | 740dp | Legible overlays, preserve video context |
| settings_rail_width | 240dp | Simple two-pane settings |
| live_category_width | 196dp | MUST stay visible |
| live_channel_width | 240dp | Channel identification |
| live_program_cell_height | 49-56dp | Dense EPG with remote focus |

These values are not universal. Use dimension qualifiers for 720dp, 960dp and wider device classes, dynamically calculating the guide area from remaining width.

## 17.4 Color and gradients

Reference's measured dominant catalog raster is #04120B. Starting tokens:

| Role | Hex / design |
|---|---|
| Canvas | #04120B |
| Canvas raised | #0B1A13 |
| Panel/card surface | #102019 |
| Glass nav | #CC17251D |
| Hover/focus fill | #263025 or light neutral with alpha |
| Primary text | #F5F7F3 |
| Secondary text | #B9C5BC |
| Tertiary metadata | #90A499 |
| Divider | #26FFFFFF |
| Brand/focus | #FFB43C |
| Focus light ring | #FFD58A |
| Watch progress | Brand amber or high-contrast white |
| Live indicator | #F25E63 |
| Positive/tuned | #5EDDA0 |
| Danger | #EF6770 |

Hero compositing stack, order: image -> subtle image tone layer -> left-to-right black/green scrim (left alpha 0.85, midpoint 0.35, right 0.02) -> bottom-to-top canvas scrim (bottom alpha 1.0, near y=0.63 alpha 0.0) -> content. These percentages are design starting values, tune per screenshot and title brightness. Use hardware-safe static gradient drawables, not runtime shader compilation on every draw.

Body canvas is intentionally nearly uniform, not an emerald radial gradient under each row. Each shelf should look embedded into a single flowing feed.

## 17.5 Input-dependent focus presentation

Unfocused: no outline, no pulsing, no permanent luminous halo. Focused: 2-3dp amber/light ring, subtle shadow and scale; selected tab indicates current destination separately using filled pill/short underline. Selected but not focused retains page indication but no full focus ring. Pressed: scale ~0.98 momentarily then return. Disabled: no animation, dimmed, non-focusable. Loading card: focus stays within stable placeholder, does not jump when image resolves. Context menu: backdrop dim 30-50%, menu panel clearly above, background disabled.

## 17.6 Text contrast and motion

Run contrast calculator on text placed above actual bright and dark backdrops. A white subtitle/title on the hero without directional scrim fails in bright scenes. Headings/body target >=4.5:1 (or AA appropriate thresholds for large text) over all art. Manual option to reduce animations. Defer poster transitions while D-pad is repeatedly held. Never autoplay a silent trailer over Home as an aesthetic prerequisite.

# 18. Eight additional screenshot references: translating the visual language

The eight later reference images are **new examples** supplied by the user. Treat them as additional visual design direction for menu organization, detail/episode selection, player control overlays, browsing, and especially the richer subtitle-control concept. Do not assume every action shown in the reference belongs in Lumora. In each screen screenshot review, annotate: rectangular regions, spacing, content order, color, backdrop/crop, button states, selected vs focus states, small icon usage, category positions, scroll affordances, dialog hierarchy, and labels.

**Important verification boundary:** The original eight additional image binaries were not exported into this local repo during creation of this specification, so numeric coordinates of their elements are NOT asserted. Before implementation, the coding agent should place the user-approved screenshots in a private/untracked reference folder, assign reference IDs R1-R8 in upload order, record actual native pixel dimensions and visually inspect/crop at 100%-200%. Do not claim that the extra screenshots were pixel-measured until that step. The supplied main full-page raster has been measured separately in Section 16.

## 18.1 Per-reference transcription checklist (R1 through R8)

For EACH screenshot separately produce a short design-redline sheet with:
1. Screenshot dimensions and scale source; physical crop and safe regions.
2. What screen/situation it represents: landing, shelf browse, detail, episode picker, overlay, media player, subtitle UI, or advanced control. Infer only what is visible.
3. Region-by-region bounds: nav/header, backdrop, context actions, content area, buttons, modal/bottom sheet, explanatory copy and system chrome.
4. Exact visible control names, icons, value ranges, selected/disabled states and their order. Transcribe only visible strings.
5. Gap/margin ratios, corner radius estimates, overlay opacity and text alignment.
6. D-pad target graph: initial focus, arrow transitions, OK action, BACK action, entry and exit state.
7. Actual matching Lumora feature and source Kotlin/XML file.
8. Unmatched reference controls marked REMOVE/IGNORE unless explicitly approved as a new feature.
9. Accessibility treatment: minimum focus size, readable text, locale/RTL, screen reader labels.
10. An implementation screenshot side-by-side and a table of mismatches for a second iteration.

Never simply paste a screenshot behind a WebView. The intent is to reproduce visual structure as native controls.

## 18.2 Feature filter: what to copy, adapt, and reject

**COPY CONCEPT / ADAPT:** cinema hero; minimal top bar; tidy provider/logo shortcuts; high-density shelves; detail backdrop; direct Play/Resume; metadata; cast/episodes/related content; quick filters; live source chooser; compact player menu; richer subtitle selection/settings; fine progress indicator; consistent button states; easily dismissible popup.

**ONLY IF ACTUALLY PRESENT IN LUMORA:** account-dependent history sync, trailers, source mirrors, downloads, cloud sync, review data, notifications, cast, streaming source discovery. Keep existing functionality and accurately gate by platform/source.

**IGNORE/REMOVE:** Watch Party, group chat, invite friends, social presence, collaborative viewing, user profile follows, rating/social feed, unsupported recommendation engines, provider subscriptions not configured, unrelated commerce/upgrades and any website-only control. Do not implement or show a mock Watch Party button.

**LEGITIMATE NEW FEATURE EXCEPTION:** The user specifically wants more **subtitle personalization options** than Lumora currently offers. Therefore Section 19 defines approved proposed extensions; the subtitle feature is not restricted to currently existing buttons.

# 19. Complete subtitles and captions redesign: priority user-requested enhancement

## 19.1 Current real implementation (confirmed by source inspection)

Relevant files:
- MainActivitySubs.kt: external subtitle search, language picker, subtitle variant picker, cached download/attach, sync presets, size presets and style application.
- MainActivityPlayer.kt: player subtitle button, player controls and subtitle event wiring.
- player/PlayerTrackController.kt: embedded audio/subtitle track enumeration, selecting or disabling subtitles.
- player/PortugueseSubtitleLanguage.kt: Brazilian Portuguese/Portuguese language ranking.
- subtitles/SubtitleSearch.kt and subtitles/SubtitleFiles.kt: provider querying and file handling.
- player/PlayerManager.kt and the Media3 SubtitleView: sidecar attachment and actual rendering.

**Existing confirmed capabilities:** embedded subtitle tracks; Off option; automatic Portuguese lookup when configured; manual external subtitle search from multiple providers; language selection; choosing release/file variant; downloaded sidecar track pinned during retries; external subtitle offset presets from -5000 to +5000ms; three-size Small/Medium/Large; classic yellow text with black outline; subtitle provider settings.

**Existing limitations requiring design/coding:** style currently hard-coded yellow + black outline with size based on only three presets; timing control is explicitly limited to downloaded subtitles, not every embedded stream track; existing subtitle search uses a multi-dialog chain; no single rich live-preview appearance editor is apparent from inspected source; Web/CC vs embedded/forced bitmap support varies by format. Do not label unimplemented capabilities as already functioning.

## 19.2 One understandable top-level subtitle menu

Player -> OK to reveal controls -> Subtitles icon -> a single right-side slide-over with **four tabs or grouped sections**:

**Track** | **Find Subtitles** | **Appearance** | **Synchronization**

Keep player paused state exactly as it was before opening: opening the menu should not automatically pause. Background video continues unless user pauses. Side drawer must not cover entire film. Prefer a right-side panel width 320-420dp on a 960dp TV reference screen, inside overscan. Dim video behind it only enough to provide contrast. Focus starts on currently chosen tab or current track, not a generic Close button. The menu uses vertical scroll and clear directional cues.

Subtitle menu shortcut row: Current status ("Português (Brasil) • Embedded" or "External • English"), one tap/OK OFF, preferred language and gear icon. The selected track has a check mark and never appears selected twice.

### Track tab
Rows in exact order:
1. **Off**
2. **Automatic (preferred languages)** when user enabled auto selection
3. Embedded subtitle tracks grouped by language and descriptive release labels
4. External subtitle currently loaded (if any)
5. **Search online...** (goes to Find Subtitles tab)
6. **Browse local subtitle file...** only if platform's Storage Access Framework/local file picker can actually select a permitted SRT/VTT/ASS file
7. **Appearance settings...** and **Sync...** deep links, or keep as visible tabs

Labels always show language: "Português (Brasil) – SRT – Embedded", "English – CC – Embedded" or "Português – External – filename", as metadata allows. Track flags only when verifiable: Forced, SDH/CC, Default, External, Embedded. For unknown tags: "Unknown language (Track 2)" rather than guessing Portuguese.

Changing selected track atomically disables the old track/renderer. If a pinned external track is active, clear conflicting embedded text overrides and vice versa. Do not allow two text layers without an explicitly different, separately approved dual-subtitle mode (NOT in scope). Persist choice for this video/session according to user policy, without overriding PT-BR global preference unexpectedly.

### Find Subtitles tab
Unified remote-friendly search experience instead of three blocking platform dialogs:
- Film/series resolved title, season, episode, release year and known metadata ID in a read-only header.
- Preferred language chips: Portuguese (Brazil), Portuguese, English, All languages, customizable additional languages.
- Simple provider filter: All available, OpenSubtitles integration, Subdl, Wyzie, or the actual installed providers. Display which provider requires an API key and make missing-key provider disabled with "Configure" action, not a misleading empty list.
- Search button and loading status; cancel/back without hanging the player.
- Results list of subtitle candidates: language, title/release filename, provider, format, SDH/CC or Forced flag, downloads/reliability if legitimately provided, release match/season/episode and availability.
- A confidence hint (Exact episode match / Likely match / Unknown) can be shown only when supported by actual metadata, not an invented percentage.
- Sort: Best Match; Portuguese first; Download/Popularity only when data actually contains such values; provider.
- One OK on result -> download -> attach to current playing title -> restore player timestamp if replay necessary -> display "Subtitle loaded" without losing focus/context. If an external subtitle fails, return to list with a reason.
- Up to 30 results rendered initially but support pagination/load more rather than silently losing remaining candidates.
- Never keep source credential/API key in UI logs.
- Preserve race guards: completing search/download for an old title must not attach subtitles to new playback.
- Display "No subtitles found" with actionable Change language, Try another provider, Check your key, not an empty screen.

### Appearance tab: user-facing controls and implementation spec

Create a dedicated, native TV-focused settings panel with a **live preview sentence**, e.g. "This is how your subtitles will look." plus the same sentence translated when locale changes. Preview uses the ACTUAL renderer styling mechanism, or a documented faithful replica if bitmap/ASS format ignores styling. Place preview over both simulated dark and bright photo backgrounds switchable via a clearly labeled button. Do not pause or restart media just to preview text styling.

| Control | Suggested options or range | Default / behavior |
|---|---|---|
| Subtitle language preference | pt-BR first, pt second, then user-selected list | Existing user preference preserved |
| Text size | XS / S / M / L / XL / XXL plus numeric 70-200% step 10% | Existing Large maps to similar readable TV size |
| Font family | System Sans, Sans Bold, Serif, Monospace; others only if bundled/licensed | System Sans / robust Android fallback |
| Font weight | Regular / Medium / Bold | Regular or Medium |
| Text color | White, Yellow, Amber, Cyan, Green; Custom RGB picker optional | **Yellow** by current user preference |
| Edge effect | None / Black Outline / Drop Shadow / Raised / Depressed | **Black Outline** |
| Edge color | Black, White, customizable | Black |
| Outline thickness | Thin / Normal / Thick, or 1-4dp where supported | Normal 2dp equivalent |
| Text background | Off / Semi-transparent black / Solid black | Off |
| Subtitle window | None / Transparent dark box (adjustable opacity) | None |
| Background opacity | 0-100% in 10% steps | 0% |
| Text opacity | 40-100% in 10% steps | 100% |
| Vertical position | Bottom / Low / Center-low / High, or slider with safe bounds | Bottom safe |
| Bottom margin | 2-15% of video height, configured in steps | ~7% baseline |
| Text alignment | Center / Left / Right | Center |
| Max displayed lines | 2 / 3, preserving meaningful cue content | 2-3 |
| Line spacing | Compact / Normal / Loose | Normal |
| Case transform | Original / Uppercase | Original; optional |
| Reset | "Restore Subtitle Appearance Defaults" | Only subtitle appearance, not other preferences |
| Preview style | Dark scene / Bright scene | Both supported |

**Feasibility note:** Media3 CaptionStyleCompat exposes foreground/background/window colors, edge type and edge color, but it does not guarantee programmable outline thickness, arbitrary fonts, precise line spacing or arbitrary cue placement on every format. Implement a custom safe text rendering layer only for plain text cues if necessary, and document which controls apply to Media3/native, WebVTT/SRT, styled ASS, CEA-608/708 or PGS/VobSub bitmap tracks. Do not promise per-format universal control. Subtitle changes must never rewrite a movie's original stream or destroy native embedded styles without a user choice. Preserve forced captions for accessibility and ensure style overrides respect language selection.

**Live preview implementation detail:** Each slider step is reflected in a preview on the next frame if renderable; apply with no stream restart; save preference only after action (or clear autosave notice). Provide per-control "Reset" and global subtitle appearance reset. Maintain focus on active slider after value change. Left/right arrows modify step without jumping to neighboring control; OK toggles edit mode or confirms a swatch. BACK exits edit mode before closing entire subtitle menu.

### Synchronization tab
- Show signed current delay: "-250 ms" or "+500 ms"; clearly explain **Positive = show subtitle later; Negative = show earlier** after confirming the implementation's sign convention with unit tests.
- Coarse step +/-500ms; fine +/-50ms; reset 0; preset buttons -5s..+5s.
- Save per current title/episode when supported, optional "Remember for this source" only after data model change and explicit user approval.
- Apply instantly if engine permits; if external file rewrite/replay is required, warn discreetly and resume identical playback timestamp.
- For embedded formats Media3 cannot offset with existing pipeline, disable control and explain limitations or implement a tested cue-timestamp transformer; never present a slider that has no effect.
- Ensure no subtitles rendered twice after applying offset or switching between embedded and external.

## 19.3 Accessibility / international support

- Separate SDH/CC preference from ordinary subtitles. "Português [CC]" and "Português" may be different tracks.
- Forced subtitles should not disappear accidentally when user disables ordinary subtitles if source/track flags and preferences require forced captions.
- Treat language tags BCP-47, e.g. pt-BR, pt-PT, pt, en, eng; do not parse only exact string equality.
- Mixed Arabic/Hebrew/CJK: test glyph coverage, right-to-left layout and line breaks.
- Support long subtitle lines without covering player transport bar: when controls appear, subtitles rise above them or temporarily reposition in safe region.
- Viewport safe area: subtitle box must not clip under TV overscan or cut across black bars when aspect mode changes.
- For live TV streams with embedded captions, Track and Appearance remain usable; Find Subtitles for VOD-only content should be disabled clearly.
- Never use yellow as the sole selection indicator; focus and state labels remain visible.
- Persist user-selected subtitle appearance across app restart; do not make the user change it for every film.

## 19.4 New subtitle feature acceptance tests

1. Existing PT-BR user auto-selection remains preferred over Portuguese generic and English when a PT-BR track truly exists.
2. Opening player subtitle drawer during 4K playback does not create another video decoder or restart stream.
3. Selecting "Off" removes exactly the intended active text subtitle; subtitle search is not auto-launched afterward.
4. External subtitle search result attaches to correct film/episode even with async source fallback; stale result cannot attach to newer title.
5. Switching embedded->external->embedded leaves exactly ONE visible subtitle cue source.
6. Slider values size/color/edge/background/position update preview correctly and survive playback/app restart.
7. Embedded/burned-in/PGS/ASS styles display explicit unsupported-feature notice for unavailable changes, never fake UI feedback.
8. Text with shadow and outline remains readable over white, black and busy frames.
9. Long Portuguese caption wraps without video/canvas clipping, and dialogue remains visible when controls open.
10. Timing positive/negative behavior verified by synthetic subtitle cue timing and frame timestamp, not guessed.
11. Fast remote LEFT/RIGHT on a slider cannot escape focus or change random neighboring controls.
12. BACK from editor -> subtitle menu -> player without unintentional stop/pause.
13. No API token/stream URL leaks in subtitle search UI logs or failure dialogs.
14. Preserve color/outline defaults already preferred by the user unless appearance explicitly changed.
15. Reuse existing subtitle providers; any new provider API/key integration is a separately scoped feature, not a side effect of design work.



# 20. Detailed visual contracts for all interaction states

No screen is "done" merely because its static screenshot looks good. Every primary surface needs five states: Initial / Focused / Active / Loading / Empty-or-error. The styling rules below are deliberately fine-grained.

## 20.1 Shared remote navigation header

Background: subtle dark translucent rounded bar only behind nav items; no huge solid 160dp tall banner. Logo is independently focusable and opens Home (or displays app info on long OK). Exact selected-tab styling: filled off-white/amber-soft pill OR thin amber underline, but avoid using both a heavy fill and a heavy glow. Current page un-focused state ≠ focused state. The active page should have a stable indicator while arrows move focus elsewhere.

Possible remote horizontal order in compact mode:
Home, Live TV, Movies, Series, Sports, Discover, Multiview, Search, More.
At 960dp, actual text widths will not all fit in a pill. Responsive collapse algorithm: keep Home, Live TV, Movies, Series, Search visible; place Sports, Discover, Multiview and advanced entries in clearly named More drawer as needed. The feature still needs direct shortcuts on its parent screen. Use measured width after translation, not a static list of breakpoints.

Top nav focus:
- UP from navigation stays on same nav item, does not wrap to system status chrome.
- LEFT/RIGHT moves to adjacent displayed destination, does not change page until OK.
- DOWN leaves header into current page's first meaningful control.
- BACK on Home yields standard app behavior; elsewhere returns to previous page without wiping focus memory.
- Focus restore targets the last tab when a menu closes, but does not unexpectedly auto-select that tab.
- TV time/clock is optional and low priority; never crowd the navigation with diagnostic text.

## 20.2 Home hero: ten-point visual acceptance checklist

1. Backdrop fills full screen width without letterbox, sudden edge or visible square container.
2. Subject composition stays readable; image focus point can be manually adjusted per selected backdrop if metadata supports, else use tested centerCrop.
3. Left gradient protects synopsis and buttons against maximum image brightness.
4. Title art/fallback has strong hierarchy with synopsis significantly smaller.
5. Metadata has bounded width and consistent separators, no random icon sizes.
6. Play action is the clearest and first focused action. Details and My List are secondary.
7. Hero actions have at least 10dp gaps and adequate focus halo clearance.
8. Carousel controls never steal focus automatically when hero changes.
9. Hero bottom blends seamlessly with #04120B catalog at both far left and far right.
10. On app cold start, first Continue Watching row can be glimpsed; no floating art or controls cover its header.

No automatic horizontal hero motion while user is actively moving through Home. If image fade is needed, transition only the backdrop layer and matching metadata without stopping remote input. If artwork fetch fails, hero uses dark panel with title text and original actions, never an empty full-width rectangle.

## 20.3 Poster shelf "micro-layout"

Exact hierarchy: parent shelf -> quiet header text left / conditional View All right -> 8-12dp header-card spacing -> horizontal RecyclerView -> posters with 2:3 aspect -> no background container around entire row -> next shelf vertical gap.

- Header height target 26-34dp; View All receives a 48dp invisible touch/focus box but visually reads as small label. Focus ring should cover action appropriately.
- A focused card may be 5% larger without clipping. Ensure extra spacing via ItemDecoration and padding, not by shifting sibling views through layout thrash.
- With focus on a card, metadata may appear in a compact contextual strip BELOW the row or in an unchanged preview region, but do not make every card permanently overlay a big 3-line title.
- Cards share same top and bottom baselines for every item, even if artwork missing.
- Preserve the horizontal scroll offset for each shelf separately across page visits.
- Virtualize: at any moment only visible posters plus a small prefetch margin should have active image loading jobs.
- Distinguish movie poster, series poster and landscape episode frame by actual media type, not inferred aspect.
- If source names include unrelated platform marketing labels, keep them in source filter, not as misleading editorial shelf names.
- For rows fewer than four items, lay them out left-aligned; do not distribute them across the screen with giant unpredictable gaps.
- Some category headings in CineJoy are themed and personal. For Lumora build editorial rails from real metadata/watch history; hide if insufficient matches.

## 20.4 Content details: backdrop, CTA, metadata and episodes

Desired hierarchy:

A. Blended cinematic backdrop occupying upper half to two-thirds.
B. Back affordance and small context label within safe top margin.
C. Title treatment on left plus score/year/runtime/content rating/genres.
D. Clear synopsis, no more than six visible lines without "Read more".
E. Primary Play/Resume button, then Source/Versions, My List, Trailer/Find & Play, as supported.
F. Source/status badges kept beneath CTA, not replacing headline text.
G. For series: immediately reachable Seasons selector and horizontal/vertical episode selector, each with strong selected-vs-focused state.
H. Lower content rails: Cast, More Like This, Related Collections and actual supported recommendations.

D-pad choreography:
- Opening Details from a focused poster focuses Play or Resume.
- UP to Back/action header, DOWN to available source chips and season chips.
- RIGHT across action row, DOWN goes to the vertical content underneath the corresponding horizontal position.
- Selecting a season refreshes episodes without teleporting to app top.
- One OK on episode opens episode details/plays per consistent user expectation, and a clear Resume affordance prevents accidental restart.
- Episode thumbnail includes episode number, title, duration, last-played progress, watched marker; synopsis appears in a panel or on focus, not squeezed to 2px under the still.
- Series without metadata still list episodes from provider; no reliance on TMDB for basic playback.
- List of alternate sources is available with remote and shows real format/quality if known.

Visual guard: avoid full-screen opaque details page with tiny poster on a vast empty background. Details backdrop should visually belong to the same app as hero.

## 20.5 Search screen: information hierarchy

Preferred TV visual:
- Transparent/dark overlay or full-screen Search panel with consistent page background.
- Large, real focusable text input at top; custom on-screen D-pad keyboard occupying ~42% left panel when entering text.
- Search results grid occupying right ~58%, with filter row directly above results (not bypassed by UP key).
- Before entry: recent queries and trending suggestions only if available, with one Clear Recent action.
- During typing: show live result count or "Searching..." in stable space to avoid layout jumps; debounce API requests appropriately.
- Search filters: All, Live, Movies, Series. Additional providers as optional second-level filter, not 50 chips in first row.
- Item result: poster/logo, name, year/type, provider/playability status.
- Search results preserve current query/focus after visiting detail or playback.
- No advertising banners, search sponsorship tiles or floating website URL controls.

## 20.6 Movies/Series catalog filters without website clutter

Primary catalog header: abbreviated backdrop or simple title; filter strip immediately visible above first shelf. Filters should be a native bottom sheet/modal selector, not a web-style tiny dropdown with 7px click target.
- Genre, Source, Language, Release Year, Quality, Favorites, Sort.
- Default chips show selected value only if it changes the dataset; 1-tap Clear All.
- Focus DOWN from filters enters first poster shelf. UP from first shelf returns to currently active filter or nav.
- Provider-only category grouping is a named tab/filter; content rows can still be curated across providers.
- Avoid endless metadata refresh while user scrolls. Use cache + stable list diff.

## 20.7 Live EPG aesthetic adaptation

Persistent category column is a deliberate structural exception to the website's dense poster layout:
- Category sidebar has fixed width and scroll state, typeface and color consistent with hero/shelves.
- Selected category: subtle tinted background and fine amber vertical marker; focused category: real ring. Do not make every category a giant filled pill.
- Channels: logo 38-48dp, name in 15-17sp, current title and progress on second line when space allows.
- EPG now/next program cells: very dark green raised surfaces, tiny 1dp separators, live program progress line rather than bright thick cards.
- Timeline ruler starts after category + channel columns and stays synchronized on horizontal scrolling.
- If a preview exists: docked above guide or at a reserved right panel; never over grid cells.
- Filtering controls use one row and clear labels, not a full 30%-height header.
- Active stream preview pauses when user leaves Live or opens multiple video panes to prevent hidden decoding.
- Essential actions Record, Catch Up, Reminder and Source chooser open lightweight context panel from selected program/channel.

## 20.8 Multiview aesthetic and selection

Selection screen uses channel grid + categories, not a confusing list of open URLs. Pane border style: selected pane amber 3dp outline and sound icon. Inactive pane no permanent neon frame. Fullscreen action labeled. Pane swap uses stable numbers (1..4) and DPAD, never drag/drop requirement. Preview source chooser opens as an overlay with focus return. If third/fourth pane is unsupported, show disabled control with concise reason rather than blank tile.

## 20.9 Player controls micro-layout

With controls hidden: pure content, no continuously displayed top info bar. When OK pressed, fade in bottom gradient dock:
- Upper part of dock: small title, episode/channel, current resolution if known, and an accessible subtitle/audio/status hint.
- Timeline: thin but high-contrast progress line, clearly styled scrubber thumb on focus; elapsed/remaining labels outside scrubber.
- Primary central controls: rewind, play/pause, forward, next episode/channel as context supports.
- Secondary actions: Subtitles (CC), Audio, Quality/Source, Aspect, Sleep Timer, More.
- Bottom control line within safe area; no tiny icons at very bottom pixel.
- In live TV, channel up/down behavior takes precedence when controls hidden.
- Each icon opens a popover/side sheet aligned and sized to keep movie visible.
- Timeout hides controls after inactivity but never while a focused menu, subtitle editor or voice/screen reader mode is open.
- BACK closes deepest popover first; input always acts on the visually focused control.

## 20.10 Source selection and server versions

The source picker should look like a media-app choice panel:
- Title and optional thumbnail at top.
- Rows of source names, actual resolution label, container/codec if known, HLS/MP4/DASH if known, provider kind and current status.
- Recommend "Auto / Best Compatible" instead of blindly "Highest 4K" on this hardware; preserve manual version choice.
- Never guess bitrate or a codec from a title alone. Show Unknown if unavailable.
- The previous selected source remains marked until a new source truly starts.
- A failed source selection leaves the picker available for retry; failed items get a meaningful error label without printing a full private stream URL.
- If multiple sources map to one title, choose consistently according to user preference/provider and preserve fallback alternatives.

# 21. Feature parity matrix: implement or intentionally hide

| UI area | Existing feature | New access | Scope |
|---|---|---|---|
| Home | Continue Watching & Next Up | First rows, deep link from nav | Preserve and polish |
| Home | Sources / multiple playlists | Logo shelf / Manage Sources | Preserve |
| Live | Provider channel categories | Permanent sidebar | P0, no hide toggle |
| Live | EPG + reminders | Guide and program menu | Preserve and polish |
| Live | Catch Up / timeshift | Guide/program menu + More | Preserve |
| Live | Recordings/DVR | Guide/program menu + More | Preserve |
| Live | Favorites | Category and long OK | Preserve |
| Live | Source / quality fallback | Source panel | Preserve |
| Sports | Matches and EPG match | Sports nav and Live shortcut | Preserve |
| Multiview | Multi-channel layout | Nav and Live shortcut | Preserve with device limits |
| Movies | Posters, categories, duplicate merged versions | Full-width shelves and filters | Preserve |
| Series | Seasons, episodes, resume, auto next | Detail panel / Next Up row | Preserve |
| Discover | TMDB metadata and recommendations | Discover rails | Preserve with playability status |
| Search | Universal content search | Nav Search and keyboard | Preserve |
| Player | Audio track/video quality/source/aspect/timer | Bottom controls | Preserve |
| Player | Embedded subtitles | Track tab | Preserve |
| Player | External subtitle search | Find Subtitles tab | Preserve and reorganize |
| Player | Subtitle offset & S/M/L yellow/black | Sync + Appearance | Preserve |
| Player | Expanded fonts, colors, outlines, position | Appearance editor | **User-approved proposed new controls, requires coding** |
| Settings | Providers + QR pairing + content scopes | Simplified provider cards & wizard | Preserve |
| Settings | Plugins / Stremio addons / streaming sources | Advanced subpanes | Preserve |
| Settings | EPG sources | TV & EPG subpane | Preserve |
| Settings | Local backup/restore | Data & Backup | Preserve |
| Settings | Privacy, parental controls, languages | Settings sections | Preserve |
| Media servers | Jellyfin, Silo, Plex watch state | Merged content with sources | Preserve |
| Local shares | SMB/WebDAV navigation | Sources / Files entry | Preserve |
| Mobile | Offline downloads | Mobile-specific UI only | Preserve and not falsely offer on TV |
| Social | Watch Party / friends / chat | **No entry** | **Reject, absent from Lumora** |
| Subscription store | Purchase/upgrades | **No entry** | **Reject** |

## 21.1 Zero-hidden-feature release audit

Before final release compare reachable actions in old APK with new APK. Check each MainActivity*.kt feature controller and each visible action ID in activity_main.xml/activity_settings.xml. Every old action must either:
(a) have a new visible navigation path; (b) remain accessible from an explicit Advanced submenu; or
(c) be absent from the device because it was already unsupported in the old build.
No active feature can be dismissed as "too complicated" or moved to an undocumented key chord.

# 22. Render-ready pseudo layouts: pixel hierarchy, not vague adjectives

## 22.1 Movie Details screen

~~~text
┌─ Safe TV bounds ───────────────────────────────────────────────────────────┐
│ [< Back]                                [Lumora logo] [Search] [More]     │
│                                                                          │
│   [Original wordmark / large movie title]                 CINEMA ART       │
│   ★ 8.2  •  2025  •  2h 04m  •  Drama / Adventure          focal face     │
│   Short synopsis, max 5 lines, readable over directional backdrop.         │
│                                                                          │
│   [▶ RESUME / PLAY]  [SOURCE]  [+ MY LIST]  [TRAILER]                   │
│   [Provider available • quality known/unknown]                             │
│──────────────── hero dissolves to green-black background ─────────────────│
│  Versions / Audio / Subtitles                          [See all sources] │
│  ┌───────────────────────────────────────────────────────────────────┐   │
│  │  Version A  •  1080p  •  audio: English  •  subtitles: PT-BR          │   │
│  └───────────────────────────────────────────────────────────────────┘   │
│  Cast                                                                      │
│  [face] [face] [face] [face] ...                                           │
│  More Like This                                                            │
│  [poster] [poster] [poster] ...                                            │
└──────────────────────────────────────────────────────────────────────────┘
~~~

**Strict rule:** labels here are illustrative, not authorized ratings/quality data. Populate only from actual metadata and tracks. Omit unsupported actions rather than show disabled decorative CTAs everywhere.

## 22.2 Series Details / Episode List

~~~text
[back] [series backdrop / title / synopsis]
[▶ Continue S03:E04] [+ My List] [Sources]
[Season 1] [Season 2] [Season 3 selected] [Specials]
Episodes
[16:9 still]  1. Episode Title      45 min   [Watched]
[16:9 still]  2. Episode Title      43 min   [Watched]
[16:9 still]  3. Episode Title      48 min   [Resume 17:22]
[16:9 still]  4. Episode Title      41 min   [Play]
[16:9 still]  5. Episode Title      44 min   [...]
[Related series shelves]
~~~

One transition graph controls tab -> season -> episode -> playback -> Back, with exact focus/scroll memory and no accidental play when navigating.

## 22.3 Subtitle Editor side sheet

~~~text
FULLSCREEN VIDEO (left 60%)             SUBTITLES (right 40%, safe bounds)
                                        [Track] [Find] [Appearance] [Sync]
                                        ┌─────────────────────────────────┐
  ┌────────────────────────────────┐    │ Appearance                      │
  │ [Dark/Bright preview sample]   │    │ Text size        [L] - +        │
  │  "This is how subtitles look." │    │ Text color       [Yellow]       │
  │                                │    │ Edge effect      [Outline]      │
  │                                │    │ Outline color    [Black]        │
  │                                │    │ Background       [Off]          │
  │                                │    │ Vertical pos.    [Bottom]       │
  └────────────────────────────────┘    │ Bottom margin    [7%]           │
                                        │ Font             [Sans]         │
                                        │ [Reset appearance]              │
                                        └─────────────────────────────────┘
~~~

Bottom of sheet may scroll independently, with a small scroll indicator. Left/right on value modifies it; UP/DOWN switches row. BACK never closes media playback directly while sheet is open. For alternative text tracks, preview update may be limited to plain text, see Section 19 feasibility notes.

## 22.4 Browse all grid

~~~text
[Back] [Category: Psychological Thrillers] [Sort] [Source]
[Filter chips, single row or two compact lines]
[poster] [poster] [poster] [poster] [poster] [poster] [poster] [poster]
[poster] [poster] [poster] [poster] [poster] [poster] [poster] [poster]
[poster] [poster] [poster] [poster] [poster] [poster] [poster] [poster]
[... virtualized, stable card IDs, Back restores shelf position]
~~~

Use grid adapter with exact row/column focus (no default Android geometry surprises). Header remains accessible when scrolling to top. Fast DPAD held down virtualizes without loading everything.

# 23. Final comparison workflow for the additional references

Each reference image (R1-R8) requires its own matched mockup/test screenshot. On the local computer, create an untracked comparison directory outside the release APK/commits. Inspect screenshots at 100% native pixels, then write one concise report per reference:

| Check | Source requirement | Lumora output evidence |
|---|---|---|
| Regions | UI regions and visible hierarchy measured | Same major proportions adapted for 10-foot TV |
| Palette | Sample neutral/green/white regions | Actual sampled RGB delta with visual comparison |
| Typography | Relative size and text density | 10-foot readable, same hierarchy |
| Artwork | Crop, placement and safe subject | Same focal balance, no text blocking face |
| Spacing | Compare major x/y alignment, gaps | Within declared TV token tolerances |
| Controls | Icon shape, pill treatment, focus | Readable and D-pad controllable |
| Secondary state | Selected / active / hovered if visible | Translate hover to focus (do not rely on cursor) |
| Empty/loading | Not always present in source | Lumora-specific meaningful states |
| Function mapping | What screenshot suggests | Real Lumora-backed destination; unknown features omitted |
| Accessibility | Contrast, remote hit targets | Pass on real Fire remote |

No acceptance based only on a screenshot at 25% zoom. At minimum include full screenshot, 200% crop of hero buttons/top bar, 200% crop of shelf heading/poster spacing, 200% crop of subtitle controls, and a D-pad traversal video for each redesigned interaction surface.

# 24. Implementation handoff: how to execute this revision

1. Read all sections of this file, paying special attention to V2 overrides in Sections 16-24.
2. Inspect actual installed Lumora version/build and do not assume current repository screenshots match newest release.
3. Keep stable backup, package identity, user data and current providers.
4. Establish a pixel-baseline asset pack containing all user-supplied reference screenshots only with user-approved local copies. Name ref-home, ref-details, ref-library, ref-player, ref-subtitles etc based on their ACTUAL visible content, not guesses.
5. Produce native TV wireframes at effective Fire TV dp size, then per-screen screenshots on the physical Hisense.
6. Compare and iterate at the granularity of 2-4dp padding changes, card/title baseline, per-line text wrap, focus outline and gradient stops.
7. Implement current-feature-preserving visual changes independently from newly added subtitle customization functionality.
8. Do not add Watch Party. Do not add placeholder/social buttons.
9. Keep category sidebar perpetually visible on Live TV and multiview channel picker as applicable.
10. Verify old action coverage and physical D-pad tests, plus 4K and memory baselines.
11. Deliver a concise mismatch report after every visual pass, including exact pixel coordinates on real output images and assigned priority.
12. Only mark final release after stable signed update, zero data loss, controller validation and user screenshot approval.

**Revision summary:** The CineJoy design should be treated as a precise visual language, not as a promise to reproduce website code. Lumora becomes a purpose-built Fire TV client with the same cinematic art hierarchy but stronger D-pad controls, real EPG, fully usable source management and more capable subtitle appearance/search features. Every reference-only action lacking a real Lumora purpose is omitted.



---

# 25. REVISION 3 (2026-10-24): two new reference screenshots, strict existing-feature-only mapping

**This section extends V2, not the core feature set.** The user supplied two additional CineJoy screenshots: a full-page Settings screen and a Search/Trending screen. Translate their composition, density, typography and controls to the REAL Lumora feature inventory. Do not introduce capabilities that are present only in CineJoy.

Source images (conversation attachments, not bundled with this repository):
- R9 SETTINGS: image(20261024-065253).png, original source raster **1173 × 2048 px**.
- R10 SEARCH: image(20261024-065257).png, original source raster **1920 × 1711 px**.

Coordinates below are measured or visually estimated in the PROVIDED RASTERS, not original CineJoy CSS or Android dp. Use pixel units prefixed **R9 px** or **R10 px**; design instructions use **TV dp**. Rectangle estimates generally have ±5–12 source pixel uncertainty (more for blurred edges and the animated-looking artistic background). The images appear downscaled from a website at different screenshot widths. They MUST NOT be naïvely downscaled and used as full-screen Android layouts.

**Important scope clarification:** Existing Lumora features verified in current code can be redesigned and re-exposed. All new extra customization in Section 19 is a PREVIOUSLY USER-REQUESTED subtitle-specific exception; these two new reference screenshots DO NOT authorize implementing any other new feature or third-party integration. A visual toggle must never exist without corresponding working backend. If a feature is absent, do not show a greyed-out teaser or a fake setting.

## 25.1 R9 Settings screenshot: high-level composition

Screenshot dimensions: 1173×2048. Its overall balance is deliberately different from a settings dashboard full of sidebars and giant form fields.

Visual hierarchy in source:
1. Entire top ~470–505px is a high-contrast, satin-like green fabric/smoke artwork, folding diagonally and swirling under the header.
2. Beneath this artwork the surrounding page canvas becomes the previously measured EXACT dominant raster **#04120B**, solid and very dark.
3. Small back arrow and brand mark in upper left. A compact rounded top navigation floats at the upper right; Settings is visually selected.
4. A centrally aligned heading "Settings" with a gear icon, followed by a tiny anchor/tab row: Account, Appearance, Playback, Servers, Subtitles, Ads, Febbox.
5. Main content is a relatively narrow centered vertical stack of raised rounded dark panels. Most page width remains empty on both sides. Panels do not extend edge to edge.
6. Each panel begins with short white title + small gray description; each item is a left-aligned label with explanatory subtitle, and its control aligns to the far right.
7. Fine horizontal rules separate individual settings rows, not big outlined cards around each toggle.
8. Controls include small white selected pills, small gray unselected pills, green toggles, compact sliders, swatches, a two-state segmented control, drag-handle markers and a masked text input.
9. The page continues below the artwork on a still #04120B canvas. Green is reserved for the backdrop and active switches; titles are white, surfaces dark graphite-green.
10. A very small logo/footer at the bottom is website chrome, NOT a pattern to reproduce inside a Fire TV app.

## 25.2 R9 measured geometry: actual supplied raster

| Source element | Approx R9 source rectangle | Relationship worth copying |
|---|---|---|
| Top image region | x=0..1172, y=0..~495 | Full width, bleeds behind header, blends into canvas |
| Back + site icon | x~28..83, y~19..48 | Tiny icon at upper left |
| Floating top pill | x~835..1140, y~17..56 | Right-aligned, shallow, clearly separate from cards |
| Settings title | x~368..475, y~61..85 | Left aligned to central content, NOT centered page-wide |
| Inner anchor tabs | x~368..815, y~102..124 | Small single-row text nav; selected underline |
| First panel: Account | x~347..822, y~136..355 | Same width as other panels, rounded dark surface |
| Second panel: Appearance | x~347..822, y~371..779 | Taller because more rows; same x boundaries |
| Third panel: Playback | x~347..822, y~795..1117 | Medium panel, no giant dead space |
| Fourth panel: Server Order | x~347..822, y~1132..1324 | Separated rows with drag handles |
| Fifth panel: Subtitles | x~347..822, y~1340..1608 | Thin row separators, aligned controls |
| Sixth panel: Advertisements | x~347..822, y~1624..1750 | Ignore feature; visually a standard settings section |
| Seventh panel: Febbox | x~347..822, y~1765..1865 | Ignore feature; input field not used |
| Footer | about y~1920..2000 | Website disclaimer/footer, no native-TV analogue |
| Dominant flat canvas | e.g. x=0,y=520 | EXACT pixel RGB(4,18,11), HEX **#04120B** |
| Dominant panel interior | e.g. x=450,y=520 | EXACT pixel RGB(14,19,16), HEX **#0E1310** |

Panel column width around 475px = **40.5% of raster width**. Large lateral negative space is intentional on desktop. BUT Fire TV must not duplicate this narrow website column while requiring 10-foot reading: on a 960dp TV use left settings navigation + a generous right settings content panel. Preserve central compositional calm, NOT the website's tiny text.

Relevant sampled reference: #04120B body canvas and #0E1310 flat card interiors. The upper bright greens vary widely with image position, sometimes >RGB(150,255,75). They belong ONLY to the decorative background artwork, NOT to form text, active focus outlines or panel solid fill.

## 25.3 R9: item-by-item visible control audit, with NO invented Lumora settings

The screenshots expose many items unrelated to Lumora. The following table is an explicit include/transform/exclude instruction, not a desired feature list.

| Screenshot section/control | Actual screenshot role | Real Lumora mapping | Required redesign decision |
|---|---|---|---|
| Account / "Sign In" | Proprietary CineJoy account and sync | Lumora has no matching global CineJoy account | **EXCLUDE**. Do not invent a Lumora account/login |
| Connect Trakt | External watch progress/history | Existing Trakt screen and authentication/sync | **KEEP**; place inside "Connections & Sync" |
| Connect Simkl | External watch progress/history | Existing Simkl screen and authentication/sync | **KEEP**; same group as Trakt |
| Appearance: Theme picker | User-chosen website palette | No verified Lumora theme-selection setting | **EXCLUDE** as a new preference; apply fixed redesigned style |
| Episode View Style Carousel/Grid | Configurable episode presentation | Not confirmed as persisted selectable Lumora mode | **EXCLUDE**; choose one superior TV episode layout |
| Detail View Type Page/Modal | Configurable detail mode | Not confirmed in Lumora | **EXCLUDE**; use native Details screen consistently |
| Use Image Logos switch | Runtime title-art toggling | Not confirmed as separate user setting | **EXCLUDE** switch; use fallback artwork in UI automatically |
| Trailers autoplay switch | Automatic trailer/hover previews | Manual trailer action may exist, no verified autoplay preference | **EXCLUDE** autoplay switch; keep manual Trailer where working |
| Spoiler-Free Mode | Hides episode information | Not verified as Lumora feature | **EXCLUDE**; do not create fake toggle |
| Reduce Motion switch | Website animation preference | Not verified as Lumora setting | **EXCLUDE** a new UI toggle; still respect Android accessibility system policy internally |
| Playback: Autoplay | Next-episode behavior | Existing next-episode autoplay | **KEEP**, label clearly "Play Next Episode Automatically" |
| Playback: Auto Skip Intro | Automatically skip intro/recap | Existing PREF_SKIP_AUTO + IntroDB behavior verified | **KEEP**; explain only works where timestamps are available |
| Player Controls Customize | User reorder/hide player buttons | No verified customization setting | **EXCLUDE**; arrange default controls well |
| Seek Time 10 seconds | User-configured seek step | Current player uses fixed -15s and +30s buttons, no verified preference | **EXCLUDE** new 10s dropdown; keep real functionality, do not lie |
| Auto Subtitles | Automatically choose captions | Existing enabled/pref language + PT selection logic | **KEEP**; link to existing preferences and Section 19 subtitle scope |
| Server Order drag-and-drop | Manually reorder remote playback servers | Lumora has several providers/fallbacks, not verified drag priority | **EXCLUDE** drag reorder; retain actual provider management/failover |
| Subtitles: Font picker | CineJoy/Netflix/Montserrat choices | Only 3 size presets + hardcoded style today | **DO NOT COPY font names/assets**; optional upgrade only under previously approved Section 19 |
| Subtitles: Text Size slider | Continuous control | Existing Small/Medium/Large | **KEEP** 3 presets initially; upgraded range only when Section 19 is implemented and tested |
| Subtitles: Text Color swatches | Select colors | Existing yellow/black stroke is hardcoded | **KEEP current yellow/black**; add palettes only under Section 19, never a cosmetic dummy |
| Subtitles: Background Blur switch | Website-specific blur | Not confirmed, expensive in native TV player | **EXCLUDE** blur; optional static text background from Section 19 is a DIFFERENT feature |
| Advertisements / Enable Ads | Website monetization | Not a Lumora setting | **EXCLUDE ENTIRE SECTION** |
| Febbox Integration / cookie | Proprietary website integration | Not a verified Lumora provider | **EXCLUDE ENTIRE SECTION**; never ask for external auth cookies |
| CineJoy footer/disclaimer | Website brand/hosting disclosure | Lumora has own branding/legal disclaimer | **EXCLUDE copied footer**; preserve Lumora about/license within About |

Verification evidence used: current MainActivitySkip.kt checks PREF_SKIP_AUTO for intro/recap; MainActivitySettings.kt has Trakt and Simkl integration and subtitle options; activity_settings.xml exposes navTrakt, navSimkl, providers, playback, filters, backup, EPG, sports, plugins, diagnostics; MainActivityPlayer.kt currently wires 15s rewind and 30s forward actions. These are source-based observations, not imagined new features.

## 25.4 Lumora Settings information architecture: fewer sections, no lost functions

Native TV SETTINGS screen:
- Left navigation column **persistent and visible** while browsing Settings, width around 210–240dp.
- Right content region **scrolls vertically independently**, visible bounds x~270..925dp on a 960dp logical canvas.
- Top Settings title and focused category name anchored above the cards. Do not leave the old Home/Discover tabs focusable behind Settings.
- Place existing settings in coherent groups below. These are group names, not new feature flags:

**General & Interface:** existing UI language/locale, applicable existing general display preferences, existing privacy controls. Do not add a Theme picker or Reduce Motion toggle unless separately approved.

**Playback:** existing next-episode behavior, intro button and verified auto-skip behavior, video/audio controls already available, player preferences, allowed external-player behavior. Seek-step controls only if the app already implements them; otherwise explain currently fixed seek actions in Help, not a dropdown.

**Subtitles & Languages:** current preferred language, auto-selection, size Small/Medium/Large and provider keys; appearance/sync upgrades from Section 19 only when implemented. One clear entry to player-time subtitle selector; avoid duplicated contradictory toggles scattered across Filters and Playback.

**Providers & Media Servers:** configured Xtream/M3U/Stalker/Jellyfin/Silo/Plex, SMB/WebDAV shares, enable/disable/edit/remove and source capabilities. No imaginary Server Order UI.

**Live TV & EPG:** existing EPG feeds, refresh rules, mapping, favorites, existing catch-up/recording preferences.

**Sports:** only options backed by actual Sports code/configured providers.

**Plugins & Streaming Sites:** existing JS/Stremio/source manager entries, with readable descriptions and warnings.

**Connections & Sync:** Trakt and Simkl, in compact separate rows, with truthful statuses (Connected / Disconnected / Needs Setup) and working Connect/Disconnect actions. Never show universal "Sign in to Lumora".

**Data, Privacy & Advanced:** backup/restore, filters, privacy, diagnostics, About/license and any device-specific advanced options already in Settings.

Phone-only Download controls remain in the supported device variant, not as inoperable Fire TV actions.

## 25.5 R9: the new TV Settings layout in 960×540dp

Example target composition, not a pixel-exact website resize:

    (TV safe area begins at 32dp)
    [ < Back ]   SETTINGS                         [Help / relevant context]
    +--------------------------+--------------------------------------------------+
    | General & Interface      | PLAYBACK                                         |
    | Playback  [selected]     | Short explanation, no wasted banner height     |
    | Subtitles & Languages    | +----------------------------------------------+ |
    | Providers & Servers      | | Next Episode Autoplay                  [ON]   | |
    | Live TV & EPG            | | Advances after an episode finishes            | |
    | Sports                   | +----------------------------------------------+ |
    | Plugins & Sources        | | Auto Skip Intros                       [OFF]  | |
    | Connections & Sync       | | Only when intro timing exists                 | |
    | Backup & Privacy         | +----------------------------------------------+ |
    | Advanced & About         | | Skip Intro button                      [ON]   | |
    |                          | | Shown when provider metadata permits         | |
    +--------------------------+--------------------------------------------------+

Recommended TV measurements:
- Safe margins 32dp X and 22dp Y. Fixed category list 210–240dp; gutter 18–24dp.
- Main panel width 640–680dp as available; 12–16dp corner radius; interior 18–24dp.
- Section heading 20–23sp, row label 15–17sp, secondary description 12–14sp; each row min 58–66dp high, taller when translated text wraps.
- Row-level 1px/1dp separator #20FFFFFF; no thick outlined card for every row.
- Toggle visible width around 46–54dp, height around 26–30dp but HIT AREA at least 48dp; exact ON/OFF announced accessibly.
- Selected segmented option has a filled contrast pill; focused option has separate amber ring. Do not use green switch color as the only state indicator.
- No permanent Save/Cancel bottom bar on automatically persisted panes; forms retain local Save/Cancel.
- Each side-nav destination only appears if it has real child settings.
- List motion uses native scroll and shared D-pad focus graph. Category LEFT/RIGHT moves into/out of content; UP/DOWN scrolls within current column.

Backdrop: use static optimized green satin/aurora treatment only behind top 90–140dp or a low-opacity atmospheric texture that fades into #04120B. The original R9 intense artwork is deliberately confined to header, because a busy persistent green backdrop behind white setting text would damage legibility and consume resources. Default to no animated background; all Settings controls must remain readable with decoration disabled.

## 25.6 R9 focus, states and error cases

- Enter Settings: focus selected left section or first actionable option, with a visibly separate current-section marker.
- LEFT from right row returns to selected nav category; RIGHT from selected category returns to last focused right row.
- UP from first right row focuses Settings heading/navigation only if actionable, otherwise remains on row; never jumps into Home top bar under overlay.
- DOWN over last right row scrolls until last reachable option; no scrollable blank footer trap.
- OK on checkbox toggles actual persisted backend and provides explicit ON/OFF feedback; does not pop a Save snackbar falsely.
- OK on Trakt/Simkl invokes current real QR/auth flow, Back aborts gracefully, status reflects actual auth result only.
- On any provider network failure keep other settings usable and expose retry, not a full-window error.
- Settings language switching must not erase state or hide focus; preserve scroll anchors and labels localized.
- If connecting to remote service requires PIN, show secure native pairing view, mask any tokens and do not copy user auth cookies into documentation.
- Returning to Settings after player: reopen the previously visited section and row, not reset to first item each time.
- If a setting is not implemented, REMOVE the control; never show an inert toggle that only changes color.



# 26. R10 Search screenshot: exact visual analysis and mapping to EXISTING global search

## 26.1 Full image anatomy

The user-supplied R10 reference is **1920×1711 source pixels**. This is a designed Search landing page, not the active typed-query search results screen. The composition is intentionally calmer than a results list despite using a lively luminous green textured background.

Observed hierarchy:
1. Tiny Back + brand mark upper-left, shallow floating global nav upper-right; Search circular icon is the selected destination.
2. The question "What would you like to watch?" is large, bold, visually centered horizontally, placed high but beneath the navigation. This is the primary visual hierarchy.
3. A single broad, understated dark/translucent rounded search field is directly under the heading, with subtle Search icon at left and gray placeholder text.
4. A single little oval suggestion/history chip sits beneath the search box, centered; this is NOT another permanently required social provider.
5. Large intentional vertical air between the search controls and the next section's centered small heading "Trending Today".
6. A very large five-column 2:3 poster grid (first row has five cards, second row has five cards), oversized compared with Home's tight horizontal shelves. Artwork fills each card with minimal surrounding frame.
7. Poster artwork edges are gently rounded, dark shadow near bottom, no permanent large captions beneath each card and no huge badge overlays.
8. Strong luminous green satin/smoke background continues between cards but darkens near lower end; the first row begins near the green middle of the screen and second row overlaps darker portions.
9. A tiny branded website footer appears at bottom. Lumora must NOT copy this footer or the CineJoy branding.
10. Bright saturated poster colors are untouched by the green background tint.

The search screen is different from Home on purpose: Home is many short horizontal shelves; empty Search is a bold prompt followed by a large open discovery grid.

## 26.2 R10 pixel-coordinate design ledger

Approximate bounding rectangles within original 1920×1711 raster:

| Component | Approx rectangle (R10 source px) | Percent / relationship | TV design implication |
|---|---|---|---|
| Page artwork | x=0..1919, y=0..1710 | Full-bleed green satin texture | Keep low-memory static or gradient-based backdrop |
| Back/brand icon | x~47..125, y~29..76 | Upper-left minimal icons | Lumora logo + Back, safe X/Y |
| Top navigation | x~1380..1870, y~24..80 | Right floating pill | Shared compact native navigation |
| Search heading | x~704..1215, y~128..172 | Centered white bold headline | 26–32sp TV; actual localization flexible |
| Search input outer bounds | x~675..1247, y~192..242 | Width ~572px ≈30% source width | On TV 430–600dp depending layout |
| Recent/suggestion chip | x~905..1019, y~272..306 | ~115×34 px, centered | Only actual recent query or user history |
| "Trending Today" heading | x~890..1040, y~452..480 | Small centered light text | Heading above first poster row |
| Grid first row | y~502..960 | Tall posters ~450px | Show first row below Search header on TV |
| Grid second row | y~976..1431 | Same card size/vertical rhythm | Scroll vertically, do not clip focus |
| Poster 1 (first row) | x~160..460 | ~300px width | Actual art, 2:3 ratio |
| Poster 2 | x~486..785 | ~300px width | 24–27px gap |
| Poster 3 | x~810..1111 | ~300px width | Consistent alignment |
| Poster 4 | x~1136..1436 | ~300px width | Consistent alignment |
| Poster 5 | x~1461..1760 | ~300px width | Right outer margin ~160px |
| Footer | y~1530..1660 | Large breathing room + tiny logo | Remove on native app |

Grid source calculation: five roughly 300px wide posters + four roughly 25px gaps + two roughly 160px outer margins ≈1920px. Poster ratio ~300:450 ≈ **2:3**. Unlike Home's ~3.3% left gutter, this grid is centered with **8.3% left/right gutter**. Use separate reusable components for Home shelf vs Search grid.

**Estimated source Search header-to-grid spacing:** Headline at y~128, search field at y~193, suggestion at y~274, title at y~456, posters at y~502. The ~150px gap from suggestion to heading is a deliberate editorial pause, not an invitation to place unrelated options in the empty area.

Backdrop color caution: R10 is mostly an image with changing greens, so a single sampled HEX cannot reproduce it. Deep image samples around its bottom include RGB(2,10,5), RGB(5,15,8), RGB(7,18,10). Build an optimized locally bundled static image or multi-gradient approximation with a fallback flat #04120B. **Do not animate this backdrop continuously on the Hisense.** Only use artwork that can be legally reused or created for Lumora; do not copy protected site graphics.

## 26.3 R10 adaptation: keep the empty-search experience but use real Lumora data

When opening the global Search destination and the query is EMPTY, show:
- The same simple question at the top: **"What would you like to watch?"** in English, or localized natural equivalent such as **"O que você quer assistir?"** in pt-BR.
- One large search field with magnifying glass. Placeholder must reflect **real searchable types: channels, movies, series and EPG programs when indexed**. Do NOT promise person/cast search unless the current Search implementation actually supports it. Recommended placeholder: "Search channels, movies and series...".
- Below input, show the saved search history as up to ten small chips using the existing local searchRecents() preference, and a clear history action. A screenshot chip labeled "the social rec" is merely content in the source picture, not a new fixed recommendation category or service.
- If cached/integrated existing Discover/TMDB trending catalog is available, show a heading "Trending Movies & Series" or the accurate category from Discover and a grid of real metadata cards, marking catalog-only/unavailable items before playback actions.
- If Discover/TMDB is not configured or cannot provide recent items, DO NOT create a new trending API or fake trending list. Instead show previously browsed content/favorites from local library IF the existing application provides it, or a simple empty state: "Start typing to search your channels, movies and series." Empty state has no dead cards.
- No blank full-screen keyboard at launch unless user explicitly requested search entry; initial focus is search input. On OK, open the existing native D-pad on-screen keyboard and current split result layout.
- As the query becomes non-empty, transition to existing global search results, not a second unrelated search backend. Filter by All, Live, Movies, Series and EPG as existing code permits.

**Search results engine already verified in MainActivitySearch.kt:** current active implementation queries liveChannels, filmList, seriesList; has All/Live/Movie/Series filters and EPG matching; stores up to 10 search recents; its dialog_search.xml has custom OnScreenKeyboard, recents block, filter chips and results grid. Reuse it. The new R10 Search landing is a new PRESENTATION for current capabilities, not a new content source.

## 26.4 R10 TV geometry on 960×540dp screen

The R10 source screenshot is a full scrolling webpage. Its two full 450px-tall poster rows cannot fit at 540dp with an accessible header. The correct TV translation:

- Global nav: safe top y=20–74dp, unchanged from Home.
- Search heading: top about y=96dp, center x=480dp, maximum two lines if localized.
- Large input: y=138–192dp, x≈210..750dp, width≈540dp, height 52–56dp.
- Recent chips (when any): y≈202–238dp, horizontal strip, small-looking but 44–48dp focus targets.
- Trending/Recently Watched heading: around y=265–293dp when chips exist, earlier if none; visually centered or aligned with grid based on chosen TV hierarchy. Do not leave 150dp of dead scroll above first results on a 540dp TV.
- Grid row starts around y=310dp and continues below fold; scroll vertically to reveal rest, never make lower posters unfocusable merely because cropped.
- On empty landing, use 5–6 larger poster cards across width, about 135–150dp wide and 203–225dp high, 10–14dp gaps. This is intentionally larger than Home's 100×150dp shelf cards.
- With 960dp logical canvas, a five-card 145dp width grid plus four 14dp gaps occupies 781dp and leaves 89.5dp each side. This mirrors source's centered 8.3% lateral margins while retaining focus clearance.
- At narrower effective TV widths choose four columns, never shrink 10-foot poster tiles below legible widths to force five columns.
- Search results after typing use the existing two-pane keyboard/results composition; in that mode, resize poster cards to fit results pane rather than preserving the large empty-search grid.
- Keep top nav and title from overlapping a focused input/keyboard. Back from keyboard closes keyboard and returns to input before leaving Search.

These values define relative hierarchy and accessible focus targets; adjust based on actual TV metrics, not only screenshot resolution.

## 26.5 Search: exact interaction state machine

**S0 Empty landing, no query:**
- Focus search input on first open.
- UP from input -> Search nav tab / Back only when meaningful.
- DOWN -> first real recent query chip if available, else first poster in contextual grid, else remains on input with meaningful empty hint.
- LEFT/RIGHT among recent chips, OK reuses saved text and starts current engine.
- OK on large poster opens current Lumora title details or Discover/Find & Play as applicable. Never instant-play a TMDB-only item.

**S1 Editing with TV keyboard:**
- Existing custom keyboard is visible on left and result pane on right; title/input stays accessible.
- Keyboard click inserts/deletes text without scroll state resets.
- Text updates results using existing debounce; no new external query loops on every D-pad focus move.
- UP and DOWN between keyboard, query, filter chips and results use explicit focus links from MainActivitySearch.kt.
- Filter chips All/Live/Movies/Series are reachable both directions; active filter persists until changed.
- Escape/Back closes keyboard and retains typed query; subsequent Back returns Search landing if appropriate.
- Focus ring is visible on keyboard key and not mistaken for active filter.

**S2 Query with results:**
- Results are real Live channel, VOD, series, and indexed EPG result types.
- Movie and series item OK routes to existing Details; live channel OK routes to existing Live player; EPG result OK routes to program/channel context as implemented.
- Preserve query, filter and focused result on returning from details.
- Empty results show "No results for [query]" and a clear filter reset; no fake image tiles.
- Long queries ellipsize input viewport while remaining editable; result list updates without jumping from row 5 to row 1 on minor metadata refresh.
- Returning from player restores search state and scroll row without creating duplicate player instances.

**S3 Network/catalog error:**
- Local search still functions when TMDB offline; trending rail hides or shows cached catalog with appropriately stale context, NEVER empty black playback.
- Busy state shows skeleton row or small spinner outside focus path; no overlay that blocks Back.
- Missing provider content displays explanatory local empty message, not "sign in to CineJoy".

## 26.6 Search typography, input and posters

- Heading large white bold. Source phrase is visually confident but brief; no 5-line subtitle or promotional copy.
- Search input surface is dark desaturated green/charcoal, rounded pill, fine translucent border; icon on left, hint text in light gray, visible active focus ring amber, sufficient contrast even over bright green background.
- Prompt text about 27–31sp on TV, hint 16–18sp, section heading 17–19sp, metadata only on focused cards/details.
- Recent query chip: thin translucent border, rounded pill; label 13–15sp; 44–48dp actual focus height even if visual chip is 32dp.
- Poster radius 8–12dp; 2:3 crop; art spans full rectangle; avoid logo pill or permanently pinned label beneath.
- Section vertical spacing carefully balanced: Search field is close to question, chip close to field, grid heading isolated as next section.
- Poster metadata appears on focus or through details, not permanent unneeded text that breaks source screenshot silhouette.
- Use identical item art components in Browse and Search but different size presets, avoiding duplicating image decoders or new data models.

## 26.7 Content source truth and licensing

The R10 screenshot lists unrelated movie/show posters from CineJoy. They are only visual examples. On Lumora, use legally displayed title art and actual configured provider libraries, plus the existing Discover metadata where available. Do not hardcode "Clayface", "Spider-Man", "Lupin", "Yaga", etc as playable sources or trending results. No guarantee that any movie in the image exists in the user's playlists. Do not copy CineJoy art/static site background/logo into distributed APK; build an original stylized dark-green textured gradient or separately licensed reference artwork. Avoid downloading anything executable from the reference site.



# 27. Code-level map for implementing only current Settings and Search capabilities

## 27.1 Settings existing screen and data, verified read-only

Primary implementation references:
- app/src/main/res/layout/activity_settings.xml: provider forms, Playback, Filters, Privacy, backup/restore, EPG Sources, Sports, Plugins, Trakt, Simkl, diagnostics, etc.
- app/src/main/java/com/lumora/MainActivitySettings.kt: section wiring, provider configuration, settings persistence and UI interactions.
- app/src/main/java/com/lumora/MainActivityTrakt.kt and MainActivitySimkl.kt: existing connected watch-state and PIN/QR-related flows.
- app/src/main/java/com/lumora/MainActivitySkip.kt: intro button and PREF_SKIP_AUTO, including real handling for intro/recap segment types.
- app/src/main/java/com/lumora/MainActivityPlayer.kt: actual player settings and controls, including fixed -15,000ms rewind and +30,000ms forward handlers.
- app/src/main/java/com/lumora/MainActivitySubs.kt: existing subtitle enabled/preferred language, 3 preset sizes, yellow text and black outline, external search and timing.
- app/src/main/java/com/lumora/ui/NavRail.kt: previous focus tracking and explicit arrow behavior.

**Do not override verified current behavior with R9's decorative labels.** Check checkbox defaults and persistence keys before altering settings. Keep key names unchanged. If a settings setting currently auto-saves, do not introduce fake staged save semantics. New visual subsection headings must map to existing IDs/actions without migrating Preferences/Room schemas unnecessarily.

Recommended strategy:
1. Build a UI-only ViewModel/presenter adapter that describes each EXISTING setting with key, heading, description, enabled state, selection value, icon, callback and focus ID.
2. Render cards using shared selector drawables and native focus chains.
3. Move layout controls into grouped sections without creating duplicate preference keys.
4. Preserve all old dialogs/wizards first; skin them later in controlled commits.
5. Test source settings with a state snapshot before/after toggling and Back/relaunch.
6. For Trakt/Simkl show connection state from actual live client/store, not a fabricated generic Lumora account.
7. For video preference rows distinguish settings affecting Playback engine from purely visual UI; never mix up a frontend selected pill with source/player state.

## 27.2 Search code, existing behavior and redesigned landing-only shell

Current files:
- app/src/main/java/com/lumora/MainActivitySearch.kt.
- app/src/main/res/layout/dialog_search.xml.
- app/src/main/java/com/lumora/ui/OnScreenKeyboard.kt.
- app/src/main/java/com/lumora/adapter/SearchResultsAdapter.kt.
- app/src/main/java/com/lumora/MainActivityDiscover.kt for existing Discover/trending catalogue metadata when available.

Existing Search in source has references to:
- searchKeyboard, searchRecentsBlock, searchRecentsRow, searchRecentsClear.
- searchFiltersRow, searchFilterAll, searchFilterLive, searchFilterFilms, searchFilterSeries.
- searchResults, SearchResultsAdapter, buildEpgSearchResults, searchRecents, runSearch, loadMoreSearchResults.
- selectedFilterChipId() and explicit result->filter focus transitions; preserve current fixes and avoid overwriting them with old audit pseudocode.

**Do not rewrite MainActivitySearch business logic just to reproduce R10.** Build a new, original native SearchLanding container used only when query is blank; transition to current proven search engine on input. If shared dialog behavior is enough, extend it cleanly rather than introduce a duplicate search activity. State machine and return focus rules in Section 26 take priority.

Search catalog for initial poster grid should come from the existing collection/Discover data provider, and be strictly optional. Avoid a new hourly polling process, cloud personalization backend or person-search implementation. Trending is an accurate heading only when source/metadata supports ordering. Local watch history or recent searches are acceptable fallbacks.

## 27.3 TV safety, high bitrate and screenshots

- Hisense Fire TV renders on resource-constrained Fire OS. New vivid green textured background must be a static bitmap with an appropriate downsampled resolution, compressible WebP/AVIF where compatible, and an image decoding strategy that never decodes full-size 6MB screenshot as a UI background every frame.
- The two uploaded reference images are evidence snapshots, NOT permitted production design assets. Do not ship them in the APK.
- Do not run a looping background video or blur shader in Settings or Search. Reduce motion/animation internally when accessibility setting indicates or the device is low on memory.
- Suspend large poster image requests immediately on leaving Search or starting fullscreen playback.
- Catalog-only poster tile must never acquire a live video decoder.
- Background opacity/contrast should be tested with image texture and with solid #04120B fallback.
- Preserve all current live/4K playback improvements and 2-pane Multiview; Settings visual changes must not interact with player buffer or codec.
- Any UI style test must include the actual user's English and Brazilian Portuguese strings, especially long terms "Configurações", "Legendas", "Provedores", "Reprodução", "Gerenciar fontes", "Continuar assistindo".

# 28. R9/R10 acceptance tests and pixel-match scoring

## 28.1 Required design review artifacts for EACH of R9 and R10

Create the following implementation-time artifacts in an untracked, user-owned reference/test folder:
1. Original screenshot source metadata (resolution, color space, screenshot date and checksum), if available at implementation time.
2. Target Fire TV screenshot at exact native SCREEN-PX resolution.
3. Separate overlay indicating safe bounds, measured anchor coordinates and focusable hitbox bounds.
4. 1:1 / 200% crops of nav, header, controls, separators, poster corners and focused row.
5. Computed percent-width/height table where source and actual TV dimensions differ.
6. Feature mapping table with implemented backend function or explicit EXCLUDED marker.
7. Video/screenshot proof of remote navigation across every actionable row.
8. A sorted discrepancy list: P0 invisible/dead actions, P1 incorrect layout, P2 optical polish.
9. Before-and-after baseline for memory, dropped frames and held-DPAD smoothness.
10. A user screenshot approval checkbox before declaring Settings/Search visuals final.

Do NOT judge pixel delta for entire images: site content/artwork and TV density differ, so raw difference imaging can penalize correct adaptation. Instead compare named semantic regions and quantitative layout tokens. Be accurate when saying something is "pixel-matched": source proportions can be matched, but the unknown original website CSS cannot be reverse-engineered from a downscaled screenshot alone.

## 28.2 Settings appearance acceptance checklist

- [ ] Safe header title and selected category visually align, with no crowded multi-line title bar.
- [ ] Only a small static artwork header uses bright green; scrolling settings remain readable over dark canvas.
- [ ] Exact canvas target sampled near #04120B, not accidentally bright navy/gray.
- [ ] Main settings cards use consistent dark #0E1310-ish surface, near-invisible fine border, rounded radius.
- [ ] Row label white and description gray, aligned to stable left baseline.
- [ ] Toggle always right-aligned and displays true persisted state.
- [ ] Fine separators span correct interior width without crossing rounded corners.
- [ ] A long pt-BR text label can wrap without overlapping right-side toggle or other row.
- [ ] Scroll position remembered after closing and reopening a settings subpane.
- [ ] No global bottom Save/Cancel bar on instantly saved screens.
- [ ] No simultaneous underlay top-nav focus from a modal settings pane.
- [ ] Trakt and Simkl buttons perform real flows and reveal connection state only after actual result.
- [ ] No CineJoy account Sign In, Server Order drag UI, Febbox, Ads or fictitious settings.
- [ ] Existing intro skip toggles, subtitle language/size, providers, EPG, diagnostics, privacy and backups remain reachable.
- [ ] No fake font/color/blur control appears before the separately approved subtitle redesign is implemented.

## 28.3 Search appearance acceptance checklist

- [ ] Empty Search prompt centered, visually dominant and legible in pt-BR and English.
- [ ] Search field has subtle pill background, 48dp+ target and distinct focused state.
- [ ] The hint names actual searchable media types; it does not claim People search without actual indexing.
- [ ] Recent query chips appear only for real saved search history, not a hard-coded "the social rec" chip.
- [ ] Empty Search displays actual optional curated/local posters or useful guidance when none available.
- [ ] Grid posters use stable 2:3 bounds; no stretching/cropped focused card.
- [ ] Posters display title via focus/context, do not permanently clutter cards with gray captions.
- [ ] Search landing grid is visually larger and more spacious than dense Home shelves.
- [ ] Existing OnScreenKeyboard opens from search input and does not block filter chips.
- [ ] UP from results reaches currently selected All/Live/Movies/Series filter.
- [ ] With EPG indexed, valid program search results still work.
- [ ] No random new streaming provider, API key or social recommendation feature added.
- [ ] Fast typing/search and Back -> Details -> Back preserve query, filters and focused result.
- [ ] Loading and offline behavior remain responsive, no repeated artwork fetch on every key event.
- [ ] Static textured green backdrop is optional/low cost; no continuous background video.
- [ ] Fire TV HOME/Back interactions and dumbtv launcher behavior unchanged.

## 28.4 Quantitative inspection matrix

| Attribute | Settings target | Search target | Pass criterion |
|---|---|---|---|
| Background | Dark #04120B with small green header art | Vivid static green texture softly darkening to canvas | Text always legible; no sustained background decoding |
| Panel | #0E1310-ish graphite-green | Only search bar and poster surfaces | No bright border around every element |
| Corner treatment | Cards 12–16dp, controls pill | Search 26dp+, poster ~8–12dp | Consistent screenshot-scale radii |
| Header | Compact settings heading | Bold centered question | No layout overlap in pt-BR |
| Navigation | Existing settings category rail | Global nav with active Search | Predictable unique D-pad focus |
| Main content density | 3–6 visible settings rows, scroll if necessary | 5 large posters across if 960dp layout permits | No giant empty panels beyond intentional art |
| Accent usage | Lumora amber for focus, state green only where useful | Lumora amber for focus, backdrop green | State != focus, never color-only |
| Empty state | Empty subpane omitted | Helpful input prompt | No inert controls or fake data |
| Backend | Existing prefs, providers, Trakt/Simkl, EPG | Existing search over Live/Movies/Series/EPG | No new unsupported service |
| First focus | Current selected category or action | Search input | Remote works without mouse |

# 29. V3 instructions for the implementation agent (addendum to previous handoff)

Your mission is a visually faithful, television-native Lumora redesign. Read all existing sections, then apply **Sections 25–29 as the latest authority for SETTINGS and SEARCH**. The new references are useful for composition, not permission to implement all controls visible on CineJoy.

**Settings:** Recreate the dark graphite-green cards over a small luminous green header, fine separators, readable row descriptions, right-edge toggles, rounded segmented controls only when a real setting exists, and coherent category navigation. Keep every current Lumora Settings backend. Do not add CineJoy account, ads, Febbox, site-only server ordering, theme selector, spoiler-free toggle or drag-based custom control mapping.

**Search:** Recreate the bold central prompt, wide pill input, optional real search-history chips and carefully spaced large poster grid over an optimized green textured static backdrop. Retain the existing global search engine and on-screen keyboard. Search only the media types Lumora can index. Do not hard-code trending titles from the screenshot or create a new provider.

**Scope:** The user has separately requested improved subtitle personalization in an earlier step; that is governed by Section 19 and must be implemented as its own validated feature project. The two images in this revision otherwise request NO NEW FEATURES. Visual polish and reliable D-pad navigation are the work, not functional expansion.

**Definition of completion for these two references:** Pixel-coordinate/proportion audit, working native focus navigation, zero inaccessible old features, verified signed update without data loss, actual TV screenshots and user sign-off. New reference files should be retained privately during implementation if available; do not ship or redistribute CineJoy screenshots/assets in the APK.


---

# 30. Revision 4, 2026-10-24: six-image verified reference set and CINEFIRETV decision

This section is a new **audit addendum**. It does NOT authorize an all-screen implementation in this branch. Read the [per-image pixel audit](AUDIT_2026-10-24_VISUAL_REFERENCES.md), [technical findings](AUDIT_2026-10-24_TECHNICAL.md) and [implementation gates](CINEFIRETV_IMPLEMENTATION_PLAN.md) before future work.

## 30.1 The six newly supplied raster references
- Search, `image(20261024-080052).png`: 1920×1711. Source composition and top-nav/search/poster geometry confirmed; use current native Search only.
- Settings variant A, `image(20261024-080056).png`: 1173×2048. Fixed narrow web content column with changing satin-green header.
- Settings variant B, `image(20261024-080101).png`: 1173×2048. Same functional layout as A; upper decorative art differs markedly but lower control region is effectively unchanged. **Do not infer a need for continuous animation.**
- Movie Details, `image(20261024-080106).png`: 949×2048. Film hero, cast, trailers, website comments, related posters. Comments are visual-only and MUST NOT be invented.
- Series Details, `image(20261024-080114).png`: 1442×2048. Brighter hero, season selector, 16:9 episodes, cast, website comments, suggestions. Restore focus after entering/back from an episode.
- Long Home, `image(20261024-080119).png`: 480×2048. Website hero, Continue Watching, provider logos and many shelves. Preserve actual configured providers and virtualize native catalog rails.

Source raster pixels **are not Fire TV dp**. No screenshot is an asset license or a code source. Do not ship source screenshots, site identity/footers, actors' photography or CineJoy scripts. TV geometry must be independently measured. This revision supplements R1-R10 nomenclature from historical screenshots; different attachment filenames or raster framing do not imply newly implemented features.

## 30.2 User-approved new presentation identity
The current owner explicitly authorized using **CINEFIRETV** as the future visual/product identity. Older imported documentation (e.g., README/AGENTS and DEC-01) currently requires retaining Lumora name/logo, while `verifyLumoraIdentity` and source copyrights also enforce historic app identity. This is a **known unresolved change-control conflict**, not a reason to silently rename `com.lumora` or bypass checks.

Future independent identity PR should define whether title, launcher icon, TV banner, app strings and About wording change; verify originality, upstream credit, noncommercial license and any trademark restrictions; adapt source identity checks in a reviewed/tested manner; and **preserve existing applicationId, signer and persisted data** for in-place updates unless a separately proven migration is approved. Neither user-facing branding nor app identifiers are changed by this audit.

## 30.3 Newly grounded design decisions
- Settings' two source variants share fixed controls and only change backdrop. Choose a static/downsampled subtle green header, not a continuously decoded or animated screen-wide material.
- Bright hero photography in Series and dark photography in Film need independent adaptive gradient scrims; a single fixed alpha will fail one case.
- Search's five-column web poster grid is a spacious landing state, while long Home's tight poster rails are separate densities. Adjust by measured 960×540dp-ish TV effective bounds, not literal website width.
- No website comments, people search, streaming-brand icon row, synthetic server ordering, Ads or Febbox unless a current backed capability exists.
- Prioritize correct native focus, artwork bitmap bounds and poster recycling before tiny color/spacing refinements. Preserve default yellow text/black outline/PT-BR captions and bounded 4K buffer.

---

# 30. AUDIT ADDENDUM (2026-10-24): six new supplied image files, CINEFIRETV naming request, test baseline

**Status: reference audit only, not completed UI and not a release.** The current message supplies six additional web reference captures V1-V6, independently catalogued in [AUDIT_2026-10-24_VISUAL_REFERENCES.md](AUDIT_2026-10-24_VISUAL_REFERENCES.md). Detailed P0/P1 audit and incremental plan: [AUDIT_2026-10-24_TECHNICAL.md](AUDIT_2026-10-24_TECHNICAL.md) and [CINEFIRETV_IMPLEMENTATION_PLAN.md](CINEFIRETV_IMPLEMENTATION_PLAN.md).

## 30.1 User identity decision and compatibility gate

The user now explicitly permits a **CINEFIRETV** visual/app identity instead of the earlier requested Lumora presentation. The inherited README, AGENTS.md and Gradle `verifyLumoraIdentity` task still constrain current source identity and differ from this request. This revision records the decision for **future, separate, reviewed work**, and does not bypass those checks now. Evaluate original-source licensing, required copyright/provenance attribution, trademarks, update signature and app-data preservation before any rebranding implementation. Prefer leaving `applicationId=com.lumora` and signing identity unchanged for an in-place upgrade unless an independently verified migration preserves all data and user settings. The user's name preference is not a legal conclusion.

## 30.2 Screen-by-screen references

- **V1 Search (1920×1711 px):** centered title and pill input, only real history chips, five-across large poster grid when feasible. Adapt search hint to actual Live, Films, Series and EPG indexing, **not people search**. Static optimized green backdrop; never animated continuous effect.
- **V2 Settings (1173×2048 px):** x≈347-822 web content column with small controls, transparent floating top nav and vivid satin header. For TV, use larger fonts/targets and two-column native Settings, not a 40%-wide desktop web form.
- **V3 Settings (1173×2048 px):** same UI proportions/positions as V2 but materially different green top artwork state. Infer decorative variation only, **not a requirement to animate the background**. Preserve all currently wired settings and user preferences.
- **V4 Film Details, Animals (949×2048 px):** film-specific full-width hero with strong scrim, supported real Play/Source/List/Trailer actions, actual cast and relevant recommendations. No CineJoy comment/social backend copied.
- **V5 Series Details, Grey's Anatomy (1442×2048 px):** art-led hero and 16:9 episode row, actual seasons, progress/watched state, cast and relevant recommendations, separate focus graph. No fictional episode ratings/sort/actions.
- **V6 Home (480×2048 px):** cinematic featured hero, Continue Watching, configured sources and horizontally scrollable shelves. Implement only real sources, no hard-coded OTT brand icons or gratuitous decoding.

Images' hashes, proportions and shared tokens are in the visual audit. These captures are **source raster px**, not Android dp. No image content may be included in the shipping APK.

## 30.3 Nonnegotiable functionality and performance

- Live TV categories remain always visible on TV; no collapse control or focus dead end.
- Preserve PT-BR preferred subtitles, yellow text/black outline, existing player buffering for AFTHA001, and exactly one visible subtitle track/layer. Actual duplicate-layer behavior still requires testing.
- Torrent/magnet are blocked at currently observed resolver stub; remaining plugin/Stremio/infoHash/debrid routes require audited denial tests before any stronger claim.
- Never introduce CineJoy-only sign-in, Febbox, advertising, Watch Party, comments, people-search or social recommendations.
- Maintain sports, catch-up, EPG, DVR, real configured providers, settings, favorites, Multiview, plugins and existing data.

## 30.4 Explicit baseline gates

The local Windows suite reproduced **378 tests and 16 failures** on the imported baseline. A separate test-only branch/PR #9 corrects two host path assertions; full rerun on that branch is **378 tests, 14 failures**, all QuickJS desktop-native test setup. The documentation branch does **not** contain those test fixes. An ADB device was not connected, so installed APK/version, current 4K performance and actual TV screenshot delta are not verified. Before implementing any screen, follow the incremental plan and use fresh physical-remote evidence.
