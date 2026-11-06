#!/usr/bin/env python3
"""Bored-user exploratory stress over real configured catalog; emulator only."""
from __future__ import annotations
import argparse
import json
import pathlib
import random
import re
import shutil
import time
from datetime import datetime, timezone
from vod_navigation_stress import (
    Driver, PRIVATE, card_is_real, focused_title, nodes, norm,
    signature, title_matches, visible_text,
)

def current_category(root):
    focus = next((n for n in nodes(root) if n.get("focused") == "true"), None)
    if focus is None:
        return None
    parts = [int(s) for s in re.findall(r"\d+", focus.get("bounds", ""))]
    y = parts[1] if len(parts) == 4 else 2000
    candidates = []
    for n in nodes(root):
        t = n.get("text", "").strip()
        if not re.search(r"\(\d+\)$", t):
            continue
        xy = [int(s) for s in re.findall(r"\d+", n.get("bounds", ""))]
        if len(xy) == 4 and xy[1] < y and xy[1] >= 120:
            candidates.append((xy[1], t))
    return max(candidates)[1] if candidates else None

class Explorer(Driver):
    def __init__(self, seed):
        super().__init__(seed)
        self.categories = {}
        self.bottoms = {}
        self.playback_attempts = 0
        self.player_or_source_dialog = 0
        self.browse_returns = 0
        self.explored = []
        self.deadline = float('inf')

    def flush(self):
        super().flush()
        summary = dict(seconds=round(time.monotonic()-self.started, 1),
                       transitions=self.transitions, matches=self.matches,
                       mismatches=self.mismatches, blocked=self.blocked,
                       visited_categories=self.categories,
                       bottom_reached=self.bottoms,
                       playback_attempts=self.playback_attempts,
                       playback_or_source_dialog=self.player_or_source_dialog,
                       browse_returns=self.browse_returns,
                       explored=self.explored)
        (PRIVATE / "explorer-summary.json").write_text(
            json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")

    def verify_detail(self, chosen, tab):
        self.key("OK", pause=0.6)
        texts = visible_text(self.root)
        for _ in range(3):
            if texts and (title_matches(chosen, texts[0]) or "VISÃO GERAL" in texts):
                break
            time.sleep(0.65)
            texts = visible_text(self.page())
        # A metadata-poor title can have no Overview; the detail pane still shows its
        # own title and hides the main nav. That is a valid detail, not a missing screen.
        if texts and signature(self.root)[0] == "detail" and not title_matches(chosen, texts[0]):
            self.mismatches += 1
            self.record("content_mismatch", chosen=chosen, actual=texts[0], tab=tab)
            self.emu.snapshot(f"content-mismatch-{self.mismatches:03}")
            return False
        if not texts or not title_matches(chosen, texts[0]) or texts[0] == "CINEFIRETV":
            self.blocked += 1
            self.record("bad_detail", chosen=chosen, visible=texts[:9], tab=tab)
            self.emu.snapshot(f"invalid-detail-{self.blocked:03}")
            return False
        self.matches += 1
        self.record("detail_match", tab=tab, chosen=chosen, actual=texts[0])
        return True

    def playback_probe(self, title, tab):
        texts = visible_text(self.root)
        if "Reproduzir" not in texts and "Play" not in texts:
            return
        try:
            self.emu.click_text("Reproduzir" if "Reproduzir" in texts else "Play")
            self.inputs += 1
            self.playback_attempts += 1
            time.sleep(6)
            self.page()
            current = visible_text(self.root)
            if any("nenhuma fonte" in t.casefold() or "no source" in t.casefold()
                   for t in current):
                result = "source_unavailable"
            elif any("encontrar stream" in t.casefold() for t in current):
                result = "source_dialog"
            elif signature(self.root)[0] == "main":
                result = "returned_to_browse"
            else:
                result = "player_or_overlay"
            self.player_or_source_dialog += 1
            self.record("playback_probe", tab=tab, title=title, result=result)
            if result == "player_or_overlay":
                self.key("OK", pause=0.7)
                self.record("player_controls", visible=visible_text(self.root)[:12])
                time.sleep(3)
            self.back_to_browse()
        except Exception as exc:
            self.record("playback_probe_error", error=type(exc).__name__,
                        title=title)
            self.back_to_browse()

    def sweep(self, tab, max_rows=180):
        if not self.back_to_browse():
            self.blocked += 1
            self.record("no_main_before_sweep", tab=tab)
            return
        self.tab(tab)
        self.categories.setdefault(tab, [])
        seen = set(self.categories[tab])
        stalled = 0
        sampled = 0
        last_new_category_row = 0
        for row in range(max_rows):
            if time.monotonic() >= self.deadline:
                self.bottoms[tab] = dict(reached=False, rows=row,
                                         sampled=sampled, reason='session_deadline')
                break
            self.assert_alive()
            title = focused_title(self.root)
            if not card_is_real(title):
                self.key("DOWN")
                title = focused_title(self.root)
            category = current_category(self.root)
            if category and category not in seen:
                seen.add(category)
                self.categories[tab].append(category)
                last_new_category_row = row
                self.record("category", tab=tab, name=category, row=row)
            if card_is_real(title):
                # Many shelves are broad. Random walks simulate indecision without
                # scanning an entire 10,000-title row.
                for _ in range(self.random.randint(0, 3)):
                    self.key("RIGHT")
                    nxt = focused_title(self.root)
                    if not card_is_real(nxt):
                        self.key("LEFT")
                        title = focused_title(self.root)
                        break
                    title = nxt
                focused_now = focused_title(self.root)
                if not card_is_real(focused_now):
                    self.record("no_card_before_open", tab=tab, previous=title,
                                focused=focused_now, row=row)
                    self.key("DOWN")
                    continue
                if title != focused_now:
                    self.record("focus_changed_before_open", tab=tab, previous=title,
                                focused=focused_now, row=row)
                title = focused_now
                evidence = f"before-open-{len(self.events):05}.xml"
                shutil.copyfile(PRIVATE / "_latest.xml", PRIVATE / evidence)
                self.record("before_open", tab=tab, chosen=title,
                            category=category, focus_xml=evidence)
                if self.verify_detail(title, tab):
                    sampled += 1
                    self.explored.append(dict(tab=tab, category=category,
                                              title=title, row=row))
                    # Play some genuine user catalog titles, stop, search elsewhere.
                    if row % 4 == 2:
                        self.playback_probe(title, tab)
                    else:
                        self.key("BACK", pause=0.5)
                        self.browse_returns += 1
                        returned = focused_title(self.root)
                        if not returned or not title_matches(title, returned):
                            self.record("wrong_back_focus", tab=tab, expected=title,
                                        got=returned, category=category)
                            self.recovery += 1
                else:
                    self.back_to_browse()
            if signature(self.root)[0] != "main":
                self.back_to_browse()
            before = signature(self.root)
            self.key("DOWN", pause=0.45)
            after = signature(self.root)
            if before == after:
                stalled += 1
            else:
                stalled = 0
            if row % 10 == 0:
                print(f"SWEEP {tab} row={row} categories={len(seen)} "
                      f"sampled={sampled} transitions={self.transitions} "
                      f"mismatches={self.mismatches}", flush=True)
                self.flush()
            if stalled >= 3:
                self.bottoms[tab] = dict(reached=True, rows=row+1,
                                         category=category, sampled=sampled)
                self.record("bottom", tab=tab, rows=row+1)
                break
            if row - last_new_category_row >= 14 and sampled >= 3:
                # A focus loop at the bottom of a nested TV shelf can keep moving
                # between the final poster and the See All action forever. Move on
                # to Series and record this as an *unverified* bottom.
                self.bottoms[tab] = dict(reached=False, rows=row+1,
                                         sampled=sampled,
                                         reason="no_category_progress")
                self.record("category_navigation_stalled", tab=tab, row=row,
                            last_category=category)
                break
        else:
            self.bottoms[tab] = dict(reached=False, rows=max_rows,
                                     sampled=sampled, reason="safety_cap")
        self.flush()

    def search_probe(self, query):
        # The animated TV keyboard never reaches UIAutomator's idle state on
        # Android 9. Use real remote-equivalent input and a direct screenshot;
        # only request an accessibility dump after closing Search.
        if not self.back_to_browse():
            self.record("search_skipped", query=query, reason="no_main")
            return
        try:
            self.emu.tap(1550, 95)
            self.emu.shell("input", "text", query)
            self.inputs += 2
            time.sleep(1.6)
            name = f"search-explorer-{query.lower()}-{len(self.explored):03}"
            remote = f"/sdcard/Download/{name}.png"
            self.emu.shell("screencap", "-p", remote)
            self.emu.call("pull", remote, str(PRIVATE / f"{name}.png"))
            self.emu.tap(1712, 263)
            self.inputs += 1
            time.sleep(0.7)
            self.page()
            if signature(self.root)[0] == "main":
                self.transitions += 2
                self.record("search_probe", query=query, screenshot=name + ".png",
                            closed_to_browse=True)
            else:
                self.blocked += 1
                self.record("search_probe", query=query, screenshot=name + ".png",
                            closed_to_browse=False)
                self.back_to_browse()
        except Exception as exc:
            self.blocked += 1
            self.record("search_probe_error", query=query,
                        error=type(exc).__name__)

    def wander(self):
        # Only navigate into non-destructive top-level areas. Do not edit user
        # providers, favourites, watch marks, settings, add-ons or accounts.
        for label in ("Início", "Descobrir", "Configurações"):
            if not self.back_to_browse():
                break
            try:
                self.tab(label)
                self.key("DOWN", pause=0.55)
                self.key("RIGHT", pause=0.4)
                # Back from the normal Home screen exits the app. Only dismiss
                # an overlay here; a tab switch handles ordinary navigation.
                if signature(self.root)[0] != "main":
                    self.key("BACK", pause=0.5)
                self.record("other_screen", label=label)
            except Exception as exc:
                self.blocked += 1
                self.record("other_screen_blocked", label=label,
                            error=type(exc).__name__)
        self.back_to_browse()

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--minutes",type=float,default=50)
    p.add_argument("--transitions",type=int,default=300)
    p.add_argument("--max-minutes",type=float,default=60)
    p.add_argument("--max-rows",type=int,default=180)
    p.add_argument("--seed",type=int,default=20261105)
    a=p.parse_args()
    run=Explorer(a.seed)
    run.deadline = run.started + a.max_minutes*60
    print("BORED USER: existing providers only; emulator, no restart/reset",flush=True)
    round_no=0
    try:
        while time.monotonic() < run.deadline:
            round_no += 1
            run.sweep("Filmes",max_rows=a.max_rows)
            if time.monotonic() >= run.deadline:
                break
            run.sweep("Séries",max_rows=a.max_rows)
            if time.monotonic() >= run.deadline:
                break
            run.wander()
            run.search_probe('Dragon' if round_no % 2 else 'Tunnel')
            run.assert_alive()
            if time.monotonic()-run.started >= a.minutes*60 and run.transitions >= a.transitions:
                break
    except Exception as exc:
        run.record("fatal",error=repr(exc))
        print("EXPLORER ERROR:",type(exc).__name__,str(exc)[:250],flush=True)
    finally:
        run.flush()
        print(f"FINISHED minutes={(time.monotonic()-run.started)/60:.1f} "
              f"transitions={run.transitions} categories={sum(map(len,run.categories.values()))} "
              f"matches={run.matches} mismatches={run.mismatches} "
              f"playback={run.playback_attempts} bottoms={run.bottoms}",flush=True)

if __name__ == "__main__":
    main()
