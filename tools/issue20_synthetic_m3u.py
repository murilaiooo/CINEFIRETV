#!/usr/bin/env python3
"""Generate deterministic offline IPTV UI fixtures for CINEFIRETV issue #20.

Every media URI uses the reserved .invalid TLD: exercising playback is intentionally
out of scope. Output is private and must never be committed to the repository.
"""
from __future__ import annotations

import argparse
import pathlib


def make_playlist(*, movies: int, series: int, live: int) -> str:
    if any(not isinstance(n, int) or n < 0 for n in (movies, series, live)):
        raise ValueError("Fixture sizes must be non-negative integers")

    lines = ["#EXTM3U"]
    for index in range(1, movies + 1):
        genre = ("Action", "Comedy", "Drama", "Sci-Fi")[index % 4]
        lines.append(
            f'#EXTINF:-1 tvg-id="issue20-movie-{index}" tvg-type="movie" '
            f'group-title="{genre}",QA Movie {index:05d}'
        )
        lines.append(f"https://example.invalid/issue20/movie/{index}.mkv")
    for index in range(1, series + 1):
        genre = ("Drama", "Comedy")[index % 2]
        lines.append(
            f'#EXTINF:-1 tvg-id="issue20-series-{index}" tvg-type="series" '
            f'group-title="{genre}",QA Show {(index - 1) // 20 + 1:03d} '
            f'S01E{(index - 1) % 20 + 1:02d}'
        )
        lines.append(f"https://example.invalid/issue20/series/{index}.mkv")
    for index in range(1, live + 1):
        # The first LIVE item intentionally has a film-shaped category and name.
        genre = "Movies" if index == 1 else ("News" if index % 2 else "Sports")
        name = "QA Movie Channel LIVE" if index == 1 else f"QA Live Channel {index:04d}"
        lines.append(
            f'#EXTINF:-1 tvg-id="issue20-live-{index}" tvg-type="live" '
            f'group-title="{genre}",{name}'
        )
        lines.append(f"https://example.invalid/issue20/live/{index}.ts")
    return "\n".join(lines) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=pathlib.Path)
    parser.add_argument("--movies", type=int, default=10000)
    parser.add_argument("--series", type=int, default=31)
    parser.add_argument("--live", type=int, default=1600)
    args = parser.parse_args()
    content = make_playlist(movies=args.movies, series=args.series, live=args.live)
    # Fail closed rather than overwriting an existing playlist or other private file.
    with args.output.open("x", encoding="utf-8", newline="\n") as target:
        target.write(content)
    print(f"Created synthetic fixture: movies={args.movies}, series={args.series}, "
          f"live={args.live}, bytes={len(content.encode('utf-8'))}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
