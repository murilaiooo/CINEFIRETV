#!/usr/bin/env python3
"""Create private, copyright-free media for CINEFIRETV issue #20 player QA.

Requires ffmpeg with libx264 and AAC. The generated fixtures are test signals
(not dialogue or real third-party streams). They are never published to Git.
The M3U points only to the isolated com.lumora.debug emulator sandbox.
"""
from __future__ import annotations

import argparse
import pathlib
import subprocess

DEBUG_FILES = "file:///data/user/0/com.lumora.debug/files/qa-playback/"
VIDEOS = (
    ("qa_english_audio.mp4", "eng", "QA English Audio Captions"),
    ("qa_portuguese_audio.mp4", "por", "QA Portuguese Dub No Forced Captions"),
)
SUBTITLE_SRT = """1
00:00:01,000 --> 00:00:04,000
Legenda de teste em portugues

2
00:00:05,000 --> 00:00:09,000
Uma unica faixa de legenda
"""


def playlist_for(device_base_uri: str) -> str:
    if device_base_uri != DEBUG_FILES:
        raise ValueError("Only the exact isolated debug playback sandbox is permitted")
    rows = ["#EXTM3U"]
    for filename, _language, title in VIDEOS:
        rows.append(
            f'#EXTINF:-1 tvg-id="issue20-{filename}" tvg-type="movie" '
            f'group-title="QA Playback",{title}'
        )
        rows.append(f"{device_base_uri}{filename}")
    return "\n".join(rows) + "\n"


def write_playlist(path: pathlib.Path, device_base_uri: str) -> None:
    content = playlist_for(device_base_uri)
    with path.open("x", encoding="utf-8", newline="\n") as target:
        target.write(content)


def generate_media(out: pathlib.Path, ffmpeg: str) -> None:
    srt = out / "qa_subtitles_ptbr.srt"
    with srt.open("x", encoding="utf-8", newline="\n") as target:
        target.write(SUBTITLE_SRT)
    for filename, language, title in VIDEOS:
        cmd = [
            ffmpeg, "-hide_banner", "-loglevel", "error", "-nostdin", "-n",
            "-f", "lavfi", "-i", "testsrc2=size=640x360:rate=24",
            "-f", "lavfi", "-i", "sine=frequency=440:sample_rate=48000",
            "-i", str(srt),
            "-t", "12", "-map", "0:v:0", "-map", "1:a:0", "-map", "2:s:0",
            "-c:v", "libx264", "-preset", "ultrafast", "-crf", "28",
            "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "64k",
            "-c:s", "mov_text", "-metadata:s:a:0", f"language={language}",
            "-metadata:s:s:0", "language=por", "-metadata", f"title={title}",
            "-movflags", "+faststart", str(out / filename),
        ]
        subprocess.run(cmd, check=True)

    # Extra local-only fixture: two AAC language tracks inside one MP4. Keep it out of
    # the playlist so the 10,002-item catalog acceptance fixture remains unchanged.
    dual_audio = [
        ffmpeg, "-hide_banner", "-loglevel", "error", "-nostdin", "-n",
        "-i", str(out / VIDEOS[0][0]), "-i", str(out / VIDEOS[1][0]),
        "-map", "0:v:0", "-map", "0:a:0", "-map", "1:a:0", "-map", "0:s:0",
        "-c", "copy", "-metadata:s:a:0", "language=eng",
        "-metadata:s:a:1", "language=por", "-metadata:s:s:0", "language=por",
        "-metadata", "title=QA Dual Audio Tracks", "-movflags", "+faststart",
        str(out / "qa_dual_audio.mp4"),
    ]
    subprocess.run(dual_audio, check=True)


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("output_dir", type=pathlib.Path)
    p.add_argument("--ffmpeg", default="ffmpeg")
    args = p.parse_args()
    args.output_dir.mkdir(parents=True, exist_ok=False)
    generate_media(args.output_dir, args.ffmpeg)
    write_playlist(args.output_dir / "qa_playback.m3u", DEBUG_FILES)
    print("Created 2 playlist videos, 1 dual-audio test video, and private debug-only playlist")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
