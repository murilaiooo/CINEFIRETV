# Cinejoy reference investigation — 2026-11-06

Status: actual public website inspected in installed EGO Lite, TaskSpace 9. This supersedes the older proposed master spec wherever the current user's catalog-first brief differs. My List was explicitly removed from this task by the user; existing favorites remain intact.

## Evidence and measurements

Original captures, DOM snapshots, sanitized request summaries and measurement JSON are retained locally in `private/cinejoy-20261106/`. They are intentionally not published: the browser's Home includes existing viewing history. No account, cookie, credential or source configuration was changed.

| Reference | Capture | Observed structure |
| --- | --- | --- |
| Initial Home | 01-home.png | Full-width cinematic hero, title art, rating/year/genre, synopsis, Play/list/info actions, seven indicators; floating top-right navigation |
| Provider hover | 03-provider-row-hover.png | 80×80 logos in 92×103 tiles; 16px logo corners; 24px gaps; caption below; hover scale/ring transition 300ms |
| Netflix movies/series | 04-provider-netflix.png, 05-provider-series.png | Dedicated provider page, Movies/Series switch, portrait grid; not a playback account selector |
| Movies | 06-movies.png, 08-movies-genres.png, 16-movies-browse.png | Hero followed by Genre, Year, ranking, Provider, Country; Upcoming rail then grid |
| Sort/pagination | 17-sort-loaded.png, 18-movies-pagination.png | Popular, Top Rated, In Theaters, Upcoming; scroll triggers another discover page |
| TV Shows | 09-series.png | Same hero/filter grammar; New Seasons Airing rail before grid |
| Search | 10-search.png, 11-search-results.png | Separate search surface, history, trending and combined movie/show results |
| Movie details | 12-movie-details.png | Back, backdrop/poster/title art, genre, actions, runtime/year/rating, director, synopsis, cast and recommendations |
| Series details | 13-series-details.png | Same hierarchy, season chooser, horizontal episode stills, status/air dates, cast |
| My List/settings | 14-my-list.png, 15-settings-region.png | Lists and account-oriented settings inspected; list implementation excluded by user's follow-up |
| Full Home | 19-home-providers.png through 22-home-curated.png | Provider row, provider-specific shelves, awards, top-rated and thematic collections |

Measured at 1920px browser width (viewport height varied between 921 and 943): horizontal gutter 64px; section headings Inter/system 600 20px/28px; posters 200×300px with 16px gaps; section pitch about 448px; body 16px/24px; poster captions 14px/17.5px. Toolbar approximately 511×48px at right 60px, y12 after scrolling, translucent near-black pill. Continue Watching heading y831, providers y1167, recommendations y1401, trending films y1849. The website uses soft left and bottom artwork gradients. The native TV adaptation uses 32dp safe gutters at density 320, readable text, clear sapphire focus, recycled shelves and bounded image decoding.

## Confirmed catalog architecture

Observed public browser resource requests establish:

- TMDB `/trending/movie/day`, `/trending/tv/day`, `/movie/top_rated`, `/tv/top_rated` supply primary discovery rankings.
- TMDB title details append credits, images, watch/providers, external IDs and series metadata. Artwork is served from `image.tmdb.org`.
- TMDB `/watch/providers/movie` and `/watch/providers/tv` supply streaming-service metadata. Provider URLs use TMDB provider IDs (Netflix 8 was observed).
- `/discover/movie` uses `watch_region=US`, `sort_by=popularity.desc`, `include_adult=false`, and incremental `page`. Scrolling grew the observed grid and requested `page=2`.
- `/movie/324857/recommendations` populated the observed Because You Watched row. This is history-dependent, not evidence of a proprietary recommendation model.
- `https://lists.wing.st/joy` returns a seven-collection manifest. Individual list URLs request `limit=25`. The manifest names Oscar nominees, psychological thrillers, Cannes winners, Halloween, Rotten Tomatoes, twist films and true stories. This is an additional curation service; it is not evidence that Rotten Tomatoes supplies live ratings through an official API.
- Separate watch URLs and footer statements distinguish metadata browsing from third-party playback. No streaming subscription was required to inspect catalog pages.
- The page is a SvelteKit client application and registers a service worker. Network loading and lazy artwork are observable; exact server caching, index structure, ingestion pipelines and backend code are not known.

Unconfirmed: the provenance/maintenance of every wing.st list, full award selection rules, complete playback-source inventory, internal backend database, server TTLs and whether any secondary ratings are independently licensed. None is assumed in the Android implementation. No site credentials or backend code are reused.

## Documented provider choices

Use TMDB for primary metadata, stable typed IDs, localized genres, recommendations, search, provider directory and region-specific discovery. It already integrates with CINEFIRETV's details and source matching. [Discover](https://developer.themoviedb.org/reference/discover-movie) and [provider directory](https://developer.themoviedb.org/reference/watch-providers-movie-list) document these operations. Watch data requires JustWatch attribution; catalog classification does not establish playback rights or a resolvable stream.

[TMDB daily ID exports](https://developer.themoviedb.org/docs/daily-id-exports) are ID lists, not full metadata dumps; downloading millions of entries is inappropriate for Fire TV. Keep paginated access and honest service page limits, with search/filter refinement beyond the page window. Respect [rate limiting](https://developer.themoviedb.org/docs/rate-limiting), key failures and cancellation.

[TVmaze](https://www.tvmaze.com/api) is a documented alternative for series schedules/episode coverage, but adds separate identifiers and CC BY-SA obligations. It is not needed to replace existing working TMDB episode metadata. Wikidata is a possible source of award facts; an independent, source-attributed editorial manifest is more predictable than live SPARQL queries on a TV. Never call wing.st or undocumented JustWatch endpoints from the app. Do not label popularity as award-winning.

## Native architecture decision

Add a dedicated metadata repository and native discovery surface inside the existing MainActivity. Keep `Channel` as the existing detail boundary, using `tmdb:movie:<id>`/`tmdb:tv:<id>` and an empty playback URL. Discovery never reads IPTV availability to decide title inclusion. Reuse the existing detail/version matching and stream resolver only on user selection/action. Keep Live TV and source settings on their existing paths. Preserve package/signing/data identities and all stores. No WebView, schema migration, source reimport or destructive setup step.
