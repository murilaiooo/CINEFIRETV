#!/usr/bin/env python3
"""Real-catalog Android TV D-pad stress. No app/data reset, no synthetic media."""
from __future__ import annotations
import argparse
import importlib.util
import json
import pathlib
import random
import re
import sys
import time
import unicodedata
from datetime import datetime, timezone

HERE = pathlib.Path(__file__).resolve().parent
LOADER = importlib.util.spec_from_file_location("cinefire_emulator", HERE / "lumora-emulator.py")
lab = importlib.util.module_from_spec(LOADER)
sys.modules[LOADER.name] = lab
LOADER.loader.exec_module(lab)
PRIVATE = HERE.parents[1] / "cinefiretv-audit-private" / "2026-11-05-vod-stress"
PKG = "com.lumora.debug"

def norm(value: str) -> str:
    value = unicodedata.normalize("NFKD", value.casefold())
    value = "".join(c for c in value if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]+", " ", value).strip()

def nodes(root):
    return list(root.iter("node"))

def visible_text(root):
    return [n.get("text", "").strip() for n in nodes(root) if n.get("text", "").strip()]

def focused(root):
    return next((n for n in nodes(root) if n.get("focused") == "true"), None)

def focused_title(root):
    n = focused(root)
    if n is None:
        return None
    y_match = re.search(r"\[(\d+),(\d+)\]", n.get("bounds", ""))
    if y_match and int(y_match.group(2)) < 165:
        return None
    titles = [v.get("text", "").strip() for v in n.iter("node") if v.get("text", "").strip()]
    if titles:
        return next((t for t in titles if t not in ("AO VIVO", "FILME", "SÉRIE")), None)
    return n.get("content-desc", "").strip() or None

def card_is_real(title):
    if not title:
        return False
    low = norm(title)
    return not (low.startswith("qa ") or " qa " in f" {low} " or
                low in ("ver tudo", "reproduzir", "cancel", "voltar", "play",
                        "filmes", "series", "inicio", "continuar", "continuar assistindo"))

def signature(root):
    n = focused(root)
    focus = None if n is None else (n.get("bounds"), n.get("content-desc"), focused_title(root))
    texts = visible_text(root)
    kind = "detail" if any(t.upper() in ("VISÃO GERAL", "OVERVIEW") for t in texts) else (
        "dialog" if any("encontrar stream" in t.casefold() for t in texts) else
        "main" if any(t in ("Filmes", "Séries") for t in texts[:8]) else "other")
    return kind, focus

def title_matches(expected: str, actual: str) -> bool:
    # Similar titles are not proof that the selected item opened. Compare strictly
    # after accent, case, punctuation and whitespace normalization.
    a, b = norm(expected), norm(actual)
    return bool(a) and a == b

class Driver:
    def __init__(self, seed: int):
        self.emu = lab.Emulator(serial="emulator-5554", package=PKG)
        self.random = random.Random(seed)
        self.initial_pid = self.pid()
        self.inputs = 0
        self.transitions = 0
        self.matches = 0
        self.mismatches = 0
        self.blocked = 0
        self.recovery = 0
        self.events = []
        self.root = None
        PRIVATE.mkdir(parents=True, exist_ok=True)
        self.started = time.monotonic()
        self.stamp = datetime.now(timezone.utc).isoformat()
        self.page()

    def pid(self):
        return self.emu.shell("pidof", PKG).strip()

    def assert_alive(self):
        if self.pid() != self.initial_pid:
            raise RuntimeError("App PID changed during uninterrupted stress run")

    def page(self):
        self.root = self.emu.hierarchy(PRIVATE / "_latest.xml")
        return self.root

    def record(self, kind, **fields):
        self.events.append(dict(elapsed_s=round(time.monotonic()-self.started, 1),
                                kind=kind, **fields))
        if len(self.events) % 12 == 0:
            self.flush()

    def flush(self):
        report = dict(start_utc=self.stamp, seconds=round(time.monotonic()-self.started, 1),
                      inputs=self.inputs, verified_transitions=self.transitions,
                      exact_or_similar_title_matches=self.matches,
                      content_mismatches=self.mismatches, blocked=self.blocked,
                      recovery=self.recovery, initial_pid=self.initial_pid,
                      events=self.events)
        (PRIVATE / "run.json").write_text(json.dumps(report, ensure_ascii=False, indent=2),
                                          encoding="utf-8")

    def key(self, key, pause=0.23):
        before = signature(self.root) if self.root is not None else None
        self.emu.press(key)
        self.inputs += 1
        time.sleep(pause)
        after = signature(self.page())
        if before is not None and after != before:
            self.transitions += 1
        self.record("key", key=key, changed=before != after)
        return after

    def tab(self, target):
        root = self.page()
        match = next((n for n in nodes(root)
                      if n.get("clickable") == "true" and n.get("content-desc") == target), None)
        if match is None:
            raise RuntimeError("Main navigation unavailable: " + target)
        coords = list(map(int, re.findall(r"\d+", match.get("bounds", ""))))
        self.emu.tap((coords[0]+coords[2])//2, (coords[1]+coords[3])//2)
        self.inputs += 1
        time.sleep(0.6)
        self.page()
        self.transitions += 1
        self.record("tab", tab=target)

    def real_card(self):
        for _ in range(9):
            candidate = focused_title(self.root)
            if card_is_real(candidate):
                return candidate
            self.key("DOWN")
        return None

    def verify_detail(self, chosen, tab):
        self.key("OK", pause=0.65)
        texts = visible_text(self.root)
        for _ in range(3):
            if "VISÃO GERAL" in texts or "OVERVIEW" in texts:
                break
            time.sleep(0.8)
            texts = visible_text(self.page())
        if not ("VISÃO GERAL" in texts or "OVERVIEW" in texts):
            self.blocked += 1
            self.record("no_detail", tab=tab, chosen=chosen, visible=texts[:8])
            return False
        actual = texts[0] if texts else ""
        matched = title_matches(chosen, actual)
        if matched:
            self.matches += 1
        else:
            self.mismatches += 1
            self.emu.snapshot(f"mismatch-{self.mismatches:03}", metrics=True)
        self.record("detail_assertion", tab=tab, chosen=chosen,
                    actual=actual, matched=matched)
        return True

    def back_to_browse(self):
        for _ in range(3):
            if any(n.get("content-desc") == "Filmes" for n in nodes(self.root)) and (
                signature(self.root)[0] == "main"
            ):
                return True
            self.key("BACK", pause=0.45)
        return signature(self.root)[0] == "main"

    def cycle(self, index):
        self.assert_alive()
        tab = "Filmes" if index % 2 else "Séries"
        if not self.back_to_browse():
            self.blocked += 1
            self.record("cannot_return_to_main", cycle=index)
            return
        self.tab(tab)
        chosen = self.real_card()
        if not chosen:
            self.blocked += 1
            self.record("real_card_unavailable", tab=tab)
            return
        # Move among real user-owned cards. No demo/QA video is intentionally opened.
        for _ in range(self.random.randint(0, 3)):
            self.key("RIGHT")
            value = focused_title(self.root)
            if card_is_real(value):
                chosen = value
            else:
                self.key("LEFT")
                chosen = focused_title(self.root) or chosen
        if self.verify_detail(chosen, tab):
            # Let real episode/film metadata load; avoid marking items watched.
            time.sleep(self.random.uniform(0.6, 2.0))
            self.key("BACK", pause=0.5)
            restored = focused_title(self.root)
            matches_return = restored is not None and title_matches(chosen, restored)
            self.record("back_focus", tab=tab, expected=chosen, actual=restored,
                        matched=matches_return)
            if not matches_return:
                self.recovery += 1
        if index % 12 == 0:
            self.assert_alive()
            mem = self.emu.shell("dumpsys", "meminfo", PKG)
            (PRIVATE / f"mem-{index:04}.txt").write_text(mem, encoding="utf-8")
        if index % 8 == 0:
            print(f"cycles={index} inputs={self.inputs} verified={self.transitions} "
                  f"matches={self.matches} mismatches={self.mismatches} "
                  f"blocked={self.blocked}", flush=True)
            self.flush()

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--minutes", type=float, default=50)
    parser.add_argument("--transitions", type=int, default=300)
    parser.add_argument("--max-minutes", type=float, default=65)
    parser.add_argument("--seed", type=int, default=20261105)
    args = parser.parse_args()
    driver = Driver(args.seed)
    print("Emulator-only stress: package=com.lumora.debug, no resets or synthetic media",
          flush=True)
    cycle = 0
    try:
        while time.monotonic() - driver.started < args.max_minutes*60:
            if (time.monotonic()-driver.started >= args.minutes*60 and
                driver.transitions >= args.transitions):
                break
            cycle += 1
            driver.cycle(cycle)
        driver.assert_alive()
    except Exception as exc:
        driver.record("fatal", error=repr(exc))
        print("STRESS ERROR:", type(exc).__name__, str(exc)[:250], flush=True)
    finally:
        driver.flush()
        print(f"FINISHED elapsed_min={(time.monotonic()-driver.started)/60:.1f} "
              f"inputs={driver.inputs} verified={driver.transitions} "
              f"title_matches={driver.matches} mismatches={driver.mismatches} "
              f"blocked={driver.blocked} recovery={driver.recovery}", flush=True)

if __name__ == "__main__":
    main()
