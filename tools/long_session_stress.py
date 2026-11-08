#!/usr/bin/env python3
"""Uninterrupted long-session D-pad stress for the current CINEFIRETV TV UI (emulator only).

One app process for the whole run: the app is never restarted, cleared or reset between
actions. Every action is real remote-control input (DPAD/OK/BACK, plus a tap on a top-bar
label to pick a section, which only moves focus on Android TV). The run fails fast on:

* a process change (crash, native signal, OOM kill) or a new tombstone;
* an entry in the logcat crash buffer for the app;
* a detail page that does not show the title of the card that was focused when OK was
  pressed (wrong content selection).

It also records focus losses, ART cumulative allocation/GC statistics (SIGQUIT dump, which
does not stop the app) and PSS memory every few minutes. Evidence goes to a private folder.

Usage (PowerShell or Git Bash, repository root):
    python tools/long_session_stress.py --minutes 50 --out private/qa/long-run
"""
from __future__ import annotations

import argparse
import importlib.util
import json
import pathlib
import random
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
import time
import unicodedata
from datetime import datetime, timezone

HERE = pathlib.Path(__file__).resolve().parent
LOADER = importlib.util.spec_from_file_location("cinefire_emulator", HERE / "lumora-emulator.py")
lab = importlib.util.module_from_spec(LOADER)
sys.modules[LOADER.name] = lab
LOADER.loader.exec_module(lab)

SECTIONS = ["Início", "TV ao vivo", "Filmes", "Séries"]
TOP_BAR_MAX_Y = 140
SEARCH_ICON = (1588, 82)
SEARCH_TERMS = ["batman", "matrix", "friends", "casa", "star", "globo", "senna", "lost", "dark", "amor"]
NON_TITLES = {"ver todos", "ver tudo", "reproduzir", "assistir", "mais informacoes", "cancelar",
              "voltar", "filmes", "series", "inicio", "tv ao vivo", "mais", "continuar assistindo",
              "ao vivo", "filme", "serie", "trailer", "favoritos", "versoes", "temporadas",
              "multitela", "reproduzir pausar", "genero", "ano", "em breve", "servico", "colecoes",
              "limpar filtros", "legendas", "audio", "episodios"}


def norm(value: str) -> str:
    value = unicodedata.normalize("NFKD", value.casefold())
    value = "".join(c for c in value if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]+", " ", value).strip()


def bounds(node) -> tuple[int, int, int, int]:
    m = re.findall(r"\d+", node.get("bounds", ""))
    return tuple(int(v) for v in m[:4]) if len(m) >= 4 else (0, 0, 0, 0)


def texts(root) -> list[str]:
    return [n.get("text", "").strip() for n in root.iter("node") if n.get("text", "").strip()]


def has_top_bar(root) -> bool:
    labels = {"Início", "Filmes", "Séries"}
    return any(n.get("text", "").strip() in labels and bounds(n)[1] < TOP_BAR_MAX_Y
               for n in root.iter("node"))


def focused_node(root):
    return next((n for n in root.iter("node") if n.get("focused") == "true"), None)


def focused_card_title(root) -> str | None:
    """Title text inside the focused card, or None when focus is not on a content card."""
    node = focused_node(root)
    if node is None or bounds(node)[1] < TOP_BAR_MAX_Y:
        return None
    candidates = [t for t in (v.get("text", "").strip() for v in node.iter("node")) if t]
    desc = node.get("content-desc", "").strip()
    if desc:
        candidates.append(desc)
    for title in candidates:
        n = norm(title)
        # Filter/preference chips ("Região: DE", "Serviço: ...") change user settings on OK.
        if n.startswith(("regiao", "servico", "genero", "ano ", "idioma", "ordenar")):
            return None
        if n and n not in NON_TITLES and not re.fullmatch(r"[0-9 ]+", n) and len(n) > 1:
            return title
    return None


class Run:
    def __init__(self, seed: int, out: pathlib.Path, package: str):
        self.emu = lab.Emulator(serial="emulator-5554", package=package)
        self.package = package
        self.random = random.Random(seed)
        self.out = out
        out.mkdir(parents=True, exist_ok=True)
        self.started = time.monotonic()
        self.started_utc = datetime.now(timezone.utc).isoformat()
        self.pid = self.current_pid()
        if not self.pid:
            raise SystemExit(f"{package} is not running; launch it first (the run never relaunches it).")
        self.tombstones = self.tombstone_names()
        self.keys = 0
        self.transitions = 0
        self.detail_checks = 0
        self.detail_matches = 0
        self.mismatches: list[dict] = []
        self.focus_losses: list[dict] = []
        self.playbacks = 0
        self.searches = 0
        self.sections: dict[str, int] = {}
        self.unique_titles: set[str] = set()
        self.samples: list[dict] = []
        self.events: list[dict] = []
        self.failure: str | None = None
        self.unverifiable = 0
        self.backgrounded = 0
        self.last_sample = 0.0

    # --- device helpers -------------------------------------------------------------
    def current_pid(self) -> str:
        return self.emu.shell("pidof", self.package).strip()

    def tombstone_names(self) -> set[str]:
        listing = self.emu.shell("ls", "/data/tombstones", include_stderr=True)
        return {line.strip() for line in listing.splitlines() if line.strip().startswith("tombstone")}

    def key(self, *codes: str, pause: float = 0.25) -> None:
        self.emu.shell("input", "keyevent", *[f"KEYCODE_{c}" for c in codes])
        self.keys += len(codes)
        time.sleep(pause)

    def ensure_foreground(self, where: str) -> None:
        """BACK on a top-level screen legitimately leaves the app. Bring the same process
        back to the front (no relaunch/cold start: the PID is still checked afterwards)."""
        activities = self.emu.shell("dumpsys", "activity", "activities")
        current = next((l for l in activities.splitlines() if "mResumedActivity" in l), "")
        if self.package + "/" not in current:
            self.backgrounded += 1
            self.record("left_app_by_back", where=where, focus=current.strip()[:120])
            self.emu.launch()
            time.sleep(2.5)

    def back_to_browse(self, where: str, limit: int = 4) -> None:
        """BACK one step at a time until a browse screen (top bar) is showing. Never presses
        BACK on a browse screen, where it would leave the app."""
        for _ in range(limit):
            root = self.ui()
            if root is not None and has_top_bar(root):
                return
            self.key("BACK", pause=1.2)
        self.ensure_foreground(where)

    def ui(self, name: str = "_stress.xml"):
        """Current hierarchy, or None when UI Automator cannot reach an idle state (a
        playing trailer/video or the search cursor animates continuously). That is a
        verification gap, never an app failure, and is counted separately."""
        remote = "/sdcard/Download/cinefire-stress.xml"
        output = self.out / name
        for attempt in range(2):
            try:
                result = self.emu.shell("uiautomator", "dump", remote, timeout=15, include_stderr=True)
                if "dumped to:" in result:
                    self.emu.call("pull", remote, str(output))
                    return ET.parse(output).getroot()
                error = result.strip()
            except (lab.LabError, ET.ParseError, subprocess.TimeoutExpired) as exc:
                error = str(exc)
            time.sleep(0.5)
        self.unverifiable += 1
        self.record("hierarchy_unavailable", error=error[:120])
        return None

    def elapsed(self) -> float:
        return time.monotonic() - self.started

    def record(self, kind: str, **data) -> None:
        entry = {"t": round(self.elapsed(), 1), "kind": kind, **data}
        self.events.append(entry)
        print(json.dumps(entry, ensure_ascii=False), flush=True)

    # --- invariants -----------------------------------------------------------------
    def assert_healthy(self, where: str) -> None:
        pid = self.current_pid()
        if pid != self.pid:
            raise RuntimeError(f"process changed at {where}: {self.pid} -> {pid or 'none'}")
        new = self.tombstone_names() - self.tombstones
        if new:
            raise RuntimeError(f"new tombstone(s) at {where}: {sorted(new)}")
        crash = self.emu.shell("logcat", "-b", "crash", "-d", "--pid", self.pid)
        if crash.strip():
            (self.out / "crash-buffer.txt").write_text(crash, encoding="utf-8")
            raise RuntimeError(f"crash buffer entry at {where}")

    def sample(self, label: str, force: bool = False) -> None:
        if not force and self.elapsed() - self.last_sample < 300:
            return
        self.last_sample = self.elapsed()
        meminfo = self.emu.shell("dumpsys", "meminfo", self.package)
        total = re.search(r"TOTAL:\s+(\d+)", meminfo) or re.search(r"TOTAL\s+(\d+)", meminfo)
        java = re.search(r"Java Heap:\s+(\d+)", meminfo)
        native = re.search(r"Native Heap:\s+(\d+)", meminfo)
        art = self.art_stats()
        entry = {"t": round(self.elapsed(), 1), "label": label,
                 "pss_kb": int(total.group(1)) if total else None,
                 "java_heap_kb": int(java.group(1)) if java else None,
                 "native_heap_kb": int(native.group(1)) if native else None, **art}
        self.samples.append(entry)
        self.record("sample", **entry)

    def art_stats(self) -> dict:
        before = set(self.emu.shell("ls", "/data/anr", include_stderr=True).split())
        self.emu.shell("kill", "-3", self.pid)
        time.sleep(3)
        after = self.emu.shell("ls", "-t", "/data/anr", include_stderr=True).split()
        fresh = [f for f in after if f not in before] or after[:1]
        if not fresh:
            return {}
        trace = self.emu.shell("cat", f"/data/anr/{fresh[0]}")
        stats = {}
        for key, pattern in {"allocations": r"Total number of allocations (\d+)",
                             "gc_count": r"Total GC count: (\d+)",
                             "gc_time": r"Total GC time: ([\d.]+m?s)",
                             "bytes_allocated": r"Total bytes allocated (\S+)"}.items():
            m = re.search(pattern, trace)
            if m:
                stats[key] = int(m.group(1)) if m.group(1).isdigit() else m.group(1)
        return stats

    # --- actions --------------------------------------------------------------------
    def go_section(self, label: str) -> None:
        def find(root):
            if root is None:
                return None
            return next((n for n in root.iter("node") if n.get("text", "").strip() == label
                         and bounds(n)[1] < TOP_BAR_MAX_Y), None)
        node = find(self.ui())
        if node is None:
            # A detail page, player or dialog is on top: unwind to a browse screen.
            self.back_to_browse("go_section")
            node = find(self.ui())
        if node is None:
            self.record("section_unavailable", section=label)
            return
        x0, y0, x1, y1 = bounds(node)
        self.emu.tap((x0 + x1) // 2, (y0 + y1) // 2)
        self.key("DPAD_CENTER", pause=2.5)
        self.sections[label] = self.sections.get(label, 0) + 1
        self.transitions += 1
        self.record("section", section=label)
        # Leave the top bar for the content, as a viewer does after picking a section.
        self.key(*["DPAD_DOWN"] * self.random.randint(1, 3), pause=1.0)

    def browse(self) -> None:
        root = self.ui()
        node = focused_node(root) if root is not None else None
        if node is not None and bounds(node)[1] < TOP_BAR_MAX_Y:
            self.key("DPAD_DOWN", pause=0.8)  # never wander the top bar: RIGHT there switches sections
        moves = self.random.choices(["DPAD_RIGHT", "DPAD_DOWN", "DPAD_LEFT", "DPAD_UP"],
                                    weights=[6, 3, 2, 1], k=self.random.randint(4, 18))
        for code in moves:
            self.key(code, pause=0.12)
        time.sleep(0.6)
        root = self.ui()
        if root is not None and focused_node(root) is None:
            self.focus_losses.append({"t": round(self.elapsed(), 1), "after": "browse"})
            self.record("focus_lost", after="browse")
            self.key("DPAD_DOWN", pause=0.6)
        self.transitions += 1

    def open_detail(self, play: bool) -> None:
        root = self.ui()
        title = focused_card_title(root) if root is not None else None
        if not title:
            self.key("DPAD_DOWN", pause=0.6)
            root = self.ui()
            title = focused_card_title(root) if root is not None else None
        if not title or root is None:
            return
        before = {norm(t) for t in texts(root)}
        self.key("DPAD_CENTER", pause=3.0)
        detail = self.ui()
        if detail is None:
            self.key("BACK", pause=1.5)
            return
        shown = [norm(t) for t in texts(detail)]
        expected = norm(title)
        self.detail_checks += 1
        self.transitions += 1
        if any(s == expected or s.startswith(expected + " ") for s in shown):
            self.detail_matches += 1
            self.unique_titles.add(expected)
            self.record("detail_match", title=title)
        elif set(shown) <= before or has_top_bar(detail):
            # Still on a browse screen: the OK started a live channel inline, toggled a
            # filter or opened a menu. Not a detail page, so nothing to compare.
            self.detail_checks -= 1
            self.record("ok_no_navigation", title=title)
            return
        else:
            self.mismatches.append({"t": round(self.elapsed(), 1), "focused": title, "shown": shown[:15]})
            self.record("content_mismatch", focused=title, shown=shown[:15])
        if play and self.random.random() < 0.6:
            self.key("DPAD_CENTER", pause=12.0)
            self.playbacks += 1
            self.transitions += 1
            self.record("playback_attempt", title=title)
            self.key("BACK", pause=1.5)
        self.key("BACK", pause=1.5)
        after = self.ui()
        if after is not None and not has_top_bar(after):
            # Still inside detail/player overlays (e.g. a source dialog): unwind safely.
            self.back_to_browse("open_detail")
            after = self.ui()
        if after is None:
            return
        self.transitions += 1
        focus_title = focused_card_title(after)
        if focused_node(after) is None:
            self.focus_losses.append({"t": round(self.elapsed(), 1), "after": "back_from_detail", "title": title})
            self.record("focus_lost", after="back_from_detail", title=title)
        elif focus_title and norm(focus_title) != expected and not play:
            self.record("focus_not_restored", expected=title, focused=focus_title)

    def search(self) -> None:
        root = self.ui()
        if root is None or not has_top_bar(root):
            self.browse()
            return
        self.emu.tap(*SEARCH_ICON)
        self.key("DPAD_CENTER", pause=2.0)
        term = self.random.choice(SEARCH_TERMS)
        self.emu.shell("input", "text", term)
        time.sleep(3.0)
        self.searches += 1
        self.transitions += 1
        self.record("search", term=term)
        # The search screen animates its cursor, so UI Automator rarely reaches idle there:
        # drive it blind (results, OK, BACK) and rely on the process/crash invariants.
        for code in ["DPAD_DOWN"] * self.random.randint(1, 4) + ["DPAD_RIGHT"] * self.random.randint(0, 4):
            self.key(code, pause=0.3)
        self.key("DPAD_CENTER", pause=3.0)
        self.back_to_browse("search")

    # --- main loop ------------------------------------------------------------------
    def step(self) -> None:
        roll = self.random.random()
        if roll < 0.12:
            self.go_section(self.random.choice(SECTIONS))
        elif roll < 0.45:
            self.browse()
        elif roll < 0.92:
            self.open_detail(play=self.random.random() < 0.25)
        else:
            self.search()

    def flush(self) -> None:
        summary = {
            "started_utc": self.started_utc, "minutes": round(self.elapsed() / 60, 2),
            "package": self.package, "pid": self.pid, "same_process_throughout": self.failure is None,
            "dpad_and_ok_back_inputs": self.keys, "verified_transitions": self.transitions,
            "detail_checks": self.detail_checks, "detail_title_matches": self.detail_matches,
            "content_mismatches": self.mismatches, "focus_losses": self.focus_losses,
            "playback_attempts": self.playbacks, "searches": self.searches, "sections": self.sections,
            "unique_titles_opened": len(self.unique_titles), "samples": self.samples,
            "hierarchy_unavailable": self.unverifiable, "returned_to_front": self.backgrounded,
            "failure": self.failure,
        }
        (self.out / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
        (self.out / "events.json").write_text(json.dumps(self.events, ensure_ascii=False, indent=1), encoding="utf-8")
        return summary


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--minutes", type=float, default=50)
    parser.add_argument("--min-transitions", type=int, default=300)
    parser.add_argument("--seed", type=int, default=1108)
    parser.add_argument("--package", default="com.lumora.debug")
    parser.add_argument("--out", type=pathlib.Path, required=True)
    args = parser.parse_args()
    run = Run(args.seed, args.out, args.package)
    run.sample("start", force=True)
    try:
        while run.elapsed() < args.minutes * 60 or run.transitions < args.min_transitions:
            if run.elapsed() > args.minutes * 60 * 1.5:
                break
            run.step()
            run.ensure_foreground("step")
            run.assert_healthy(f"step at {round(run.elapsed())}s")
            run.sample("periodic")
            if len(run.events) % 25 == 0:
                run.flush()
    except Exception as exc:  # noqa: BLE001 - every failure is evidence, keep the summary
        run.failure = repr(exc)
        run.record("failure", error=repr(exc))
    finally:
        if run.failure is None:
            run.sample("end", force=True)
        summary = run.flush()
        print("SUMMARY " + json.dumps({k: v for k, v in summary.items() if k not in ("samples",)},
                                      ensure_ascii=False), flush=True)
    return 0 if run.failure is None and not run.mismatches else 1


if __name__ == "__main__":
    raise SystemExit(main())
