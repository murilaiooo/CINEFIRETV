#!/usr/bin/env python3
"""Broad, non-repeating real-user-catalog QA on the existing TV emulator."""
from __future__ import annotations

import argparse
import json
import pathlib
import re
import time
from datetime import datetime, timezone

from bored_user_stress import Explorer, current_category
from vod_navigation_stress import PRIVATE, card_is_real, focused_title, norm, nodes, signature, title_matches, visible_text

RUN = PRIVATE / "general-catalog-qa-run.json"
SUMMARY = PRIVATE / "general-catalog-qa-summary.json"


class GeneralExplorer(Explorer):
    def __init__(self, seed):
        super().__init__(seed)
        self.unique_titles = {}
        self.category_sample_counts = {}
        self.grid_sessions = []
        self.searches = []
        self.milestones = []
        self.test_phase = "start"
        self.test_start = datetime.now(timezone.utc).isoformat()
        self.last_checkpoint = time.monotonic()
        self.checked_pid = 0
        self.errors = []
        self.category_row_counts = {}

    def flush(self):
        payload = {
            "start_utc": self.test_start, "seconds": round(time.monotonic()-self.started,1),
            "inputs": self.inputs, "verified_transitions": self.transitions,
            "detail_matches": self.matches, "content_mismatches": self.mismatches,
            "blocked": self.blocked, "focus_recoveries": self.recovery,
            "app_pid_start": self.initial_pid, "phase": self.test_phase,
            "categories": self.categories, "bottoms": self.bottoms,
            "unique_titles_per_tab": {k: len(v) for k,v in self.unique_titles.items()},
            "category_samples": self.category_sample_counts,
            "playback_attempts": self.playback_attempts,
            "playback_or_source_dialog": self.player_or_source_dialog,
            "grid_sessions": self.grid_sessions, "searches": self.searches,
            "milestones": self.milestones, "errors": self.errors,
            "events": self.events,
        }
        RUN.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")
        short = {k:v for k,v in payload.items() if k != "events"}
        SUMMARY.write_text(json.dumps(short, ensure_ascii=False, indent=2), encoding="utf-8")

    def checkpoint(self, label):
        self.assert_alive()
        self.checked_pid += 1
        if time.monotonic()-self.last_checkpoint >= 270:
            self.emu.shell("dumpsys","meminfo","com.lumora.debug")
            self.last_checkpoint = time.monotonic()
        entry = {"at_s":round(time.monotonic()-self.started,1), "label":label,
                 "transitions":self.transitions, "matches":self.matches,
                 "unique":{k:len(v) for k,v in self.unique_titles.items()},
                 "categories":{k:len(v) for k,v in self.categories.items()},
                 "mismatches":self.mismatches}
        self.milestones.append(entry)
        print("COVERAGE",json.dumps(entry,ensure_ascii=False),flush=True)
        self.flush()

    def used(self, tab, title):
        return norm(title) in self.unique_titles.setdefault(tab,set())

    def choose_unseen(self, tab, target_offset):
        title = focused_title(self.root)
        if not card_is_real(title):
            for _ in range(5):
                self.key("DOWN",pause=.32)
                title = focused_title(self.root)
                if card_is_real(title):
                    break
        if not card_is_real(title):
            return None
        best = title if not self.used(tab,title) else None
        for i in range(target_offset + 1):
            prev = signature(self.root)
            self.key("RIGHT",pause=.27)
            new = focused_title(self.root)
            if signature(self.root) == prev or not card_is_real(new):
                if new is None or not card_is_real(new):
                    self.key("LEFT",pause=.27)
                break
            if not self.used(tab,new):
                best = new
        current = focused_title(self.root)
        if card_is_real(current) and not self.used(tab,current):
            return current
        if best and title_matches(current or "",best):
            return best
        for _ in range(7):
            self.key("LEFT",pause=.25)
            current = focused_title(self.root)
            if card_is_real(current) and not self.used(tab,current):
                return current
        return None

    def inspect_item(self, tab, cat, row, play=False):
        title = focused_title(self.root)
        if not card_is_real(title) or self.used(tab,title):
            return False
        # Never open synthetic QA content; media must come from this user's catalog.
        if norm(title).startswith("qa "):
            return False
        self.unique_titles.setdefault(tab,set()).add(norm(title))
        group = f"{tab}: {cat or 'unknown'}"
        self.category_sample_counts[group] = self.category_sample_counts.get(group,0)+1
        self.record("unique_catalog_selection",tab=tab,category=cat,row=row,title=title)
        ok = self.verify_detail(title,tab)
        if ok:
            if play:
                self.playback_probe(title,tab)
            else:
                self.key("BACK",pause=.45)
                if not title_matches(title,focused_title(self.root) or ""):
                    self.recovery += 1
                    self.record("focus_drift_after_back",tab=tab,selected=title,
                                returned=focused_title(self.root))
        else:
            self.back_to_browse()
        return ok

    def walk_shelves(self, tab, max_rows, play_stride=5):
        self.test_phase = "categories:"+tab
        if not self.back_to_browse():
            self.errors.append("Cannot enter browse: "+tab)
            return
        self.tab(tab)
        seen = set(self.categories.setdefault(tab,[]))
        last_cat = ""
        same_cat_rows = 0
        stalled = 0
        count_at_start = len(self.unique_titles.get(tab,set()))
        for row in range(max_rows):
            if time.monotonic() >= self.deadline:
                break
            self.assert_alive()
            current = focused_title(self.root)
            if not card_is_real(current):
                self.key("DOWN",pause=.36)
            cat = current_category(self.root) or last_cat or "unclassified"
            if cat != last_cat:
                last_cat, same_cat_rows = cat, 0
            else:
                same_cat_rows += 1
            if cat not in seen and cat != "unclassified":
                seen.add(cat)
                self.categories[tab].append(cat)
                self.record("category_first_visit",tab=tab,category=cat,row=row)
            # Sample far apart positions, never the same title twice within the tab.
            if same_cat_rows <= 5:
                offset = [0,4,9,2,13,6][same_cat_rows % 6]
                title = self.choose_unseen(tab,offset)
                if title:
                    ordinal = len(self.unique_titles.get(tab,set()))
                    self.inspect_item(tab,cat,row,play=(ordinal % play_stride == 0))
            before = signature(self.root)
            if signature(self.root)[0] != "main":
                self.back_to_browse()
            self.key("DOWN",pause=.35)
            if signature(self.root) == before:
                stalled += 1
            else:
                stalled = 0
            if row % 9 == 0:
                self.checkpoint(f"{tab}:row{row}")
            if stalled >= 4:
                self.bottoms[tab]={"reached":True,"row":row,"category":cat}
                break
            if same_cat_rows > 17:
                # Long IPTV shelves can trap focus at the far right; preserve
                # a truthful partial-coverage record instead of claiming bottom.
                self.bottoms[tab]={"reached":False,"row":row,"reason":"shelf_focus_stalled",
                                   "category":cat}
                break
        else:
            self.bottoms[tab]={"reached":False,"row":max_rows,"reason":"row_budget"}
        self.record("shelf_phase_finished",tab=tab,
                    new_unique=len(self.unique_titles.get(tab,set()))-count_at_start,
                    categories=len(seen),bottom=self.bottoms.get(tab))
        self.checkpoint("finished categories:"+tab)

    def exercise_grid(self, tab, depth=35):
        """Expand a named, real-provider category and inspect non-repeated posters."""
        self.test_phase = "grid:"+tab
        self.back_to_browse()
        self.tab(tab)
        visited = 0
        groups = []
        # Continue Watching can contain legacy QA fixtures. Skip its See All and
        # choose the later, actual catalog category action instead.
        for attempt in range(35):
            if time.monotonic() >= self.deadline:
                break
            category = current_category(self.root)
            more = [n for n in nodes(self.root) if n.get("text") == "Ver tudo"]
            broad = any(x in norm(category or "") for x in
                        ("todos os filmes", "todas as series", "other", "outros",
                         "documentary", "documentario"))
            if category and broad and more:
                focus_node = next((n for n in nodes(self.root)
                                   if n.get("focused") == "true"), None)
                focus_y = [int(v) for v in re.findall(
                    r"\d+", focus_node.get("bounds",""))][1] if focus_node is not None else 2000
                in_row = [n for n in more if int(re.findall(
                    r"\d+", n.get("bounds",""))[1]) <= focus_y]
                item = in_row[-1] if in_row else more[-1]
                pos = [int(k) for k in re.findall(r"\d+",item.get("bounds",""))]
                if len(pos) == 4 and pos[2] > pos[0]:
                    self.emu.tap((pos[0]+pos[2])//2,(pos[1]+pos[3])//2)
                    self.inputs += 1
                    time.sleep(.7)
                    self.page()
                    screen_texts = visible_text(self.root)
                    expanded = "Ver tudo" not in screen_texts
                    groups.append({"category":category,"expanded":expanded,
                                   "first_texts":screen_texts[:7]})
                    if expanded:
                        for step in range(depth):
                            if time.monotonic() >= self.deadline:
                                break
                            title = focused_title(self.root)
                            if not card_is_real(title):
                                self.key("DOWN",pause=.29)
                                title = focused_title(self.root)
                            if card_is_real(title) and not self.used(tab,title):
                                self.inspect_item(tab,category+" / expanded",step,
                                                  play=(visited % 9 == 5))
                                visited += 1
                            # Across rows and columns, avoiding the first few
                            # repeated posters that a shallow smoke test covers.
                            self.key("DOWN" if step % 4 == 0 else "RIGHT",pause=.28)
                            if step % 12 == 0:
                                self.checkpoint(f"grid:{tab}:{step}")
                        self.key("BACK",pause=.5)  # explicitly leave expanded grid
                        break
                    self.key("BACK",pause=.5)
            self.key("DOWN",pause=.35)
        self.grid_sessions.append({"tab":tab,"unique_items_opened":visited,"attempts":groups})
        self.checkpoint("grid:"+tab)

    def search_variety(self):
        self.test_phase = "search"
        # Real searchable queries, vary genre/decade/language. No synthetic fixtures.
        for term in ("Dragon","Tunnel","2024","Love","House","Crime","Brasil"):
            if time.monotonic() >= self.deadline:
                break
            before = self.transitions
            try:
                self.search_probe(term)
                self.searches.append({"query":term,"elapsed_s":round(time.monotonic()-self.started,1),
                                      "navigation_transitions":self.transitions-before})
            except Exception as exc:
                self.errors.append("Search "+term+": "+repr(exc))
            self.checkpoint("search:"+term)

    def other_features(self):
        self.test_phase="home_discover_settings_live"
        for label in ("Início","Descobrir","Configurações","TV ao vivo","Esportes","Filmes","Séries"):
            if time.monotonic() >= self.deadline:
                break
            try:
                self.back_to_browse()
                self.tab(label)
                for key in ("DOWN","RIGHT","DOWN","LEFT","UP"):
                    self.key(key,pause=.32)
                self.record("cross_section_browse",section=label,
                            focused=focused_title(self.root),
                            screen=signature(self.root)[0])
                self.checkpoint("section:"+label)
            except Exception as exc:
                self.errors.append("Section "+label+": "+repr(exc))
                self.back_to_browse()

    def additional_unique(self, tab, budget=75):
        self.test_phase="breadth_followup:"+tab
        self.back_to_browse()
        self.tab(tab)
        new_count=0
        last=None
        for i in range(budget):
            if time.monotonic() >= self.deadline:
                break
            if signature(self.root)[0] != "main":
                self.back_to_browse()
            title = self.choose_unseen(tab, (i*7)%18)
            if title:
                if self.inspect_item(tab,current_category(self.root) or "followup",i,
                                     play=(i%8==5)):
                    new_count+=1
            self.key("DOWN" if i%4==3 else "RIGHT",pause=.29)
            now=focused_title(self.root)
            if i%8==0:
                self.checkpoint(f"breadth:{tab}:{i}")
            if now==last and i%3==2:
                self.key("DOWN",pause=.3)
            last=now
        self.record("additional_unique_finished",tab=tab,new=new_count)
        self.checkpoint("finished breadth:"+tab)


def main():
    p=argparse.ArgumentParser()
    p.add_argument("--minutes",type=float,default=50)
    p.add_argument("--max-minutes",type=float,default=60)
    p.add_argument("--transitions",type=int,default=300)
    p.add_argument("--rows",type=int,default=130)
    p.add_argument("--pilot",action="store_true")
    args=p.parse_args()
    run=GeneralExplorer(20261105)
    run.deadline=run.started+args.max_minutes*60
    print("GENERAL CATALOG QA: real providers, no data reset, emulator only",flush=True)
    try:
        if args.pilot:
            run.walk_shelves("Filmes",max_rows=8,play_stride=4)
            run.other_features()
        else:
            run.walk_shelves("Filmes",max_rows=args.rows)
            run.walk_shelves("Séries",max_rows=args.rows)
            run.exercise_grid("Filmes",depth=45)
            run.exercise_grid("Séries",depth=45)
            run.search_variety()
            run.other_features()
            # In remaining time, sample titles not yet opened. No repeated opening.
            while time.monotonic()-run.started < args.minutes*60 or (
                run.transitions < args.transitions and time.monotonic() < run.deadline):
                if time.monotonic() >= run.deadline:
                    break
                run.additional_unique("Filmes",budget=18)
                if time.monotonic() >= run.deadline:
                    break
                run.additional_unique("Séries",budget=18)
                if time.monotonic()-run.started >= args.minutes*60 and run.transitions >= args.transitions:
                    break
        run.assert_alive()
    except Exception as exc:
        run.errors.append(repr(exc))
        run.record("fatal",error=repr(exc))
        print("GENERAL QA ERROR",repr(exc),flush=True)
    finally:
        try:
            run.checkpoint("final")
        except Exception as exc:
            # The process may die on an Android native crash. Preserve the QA
            # findings even when ADB can no longer find the original app PID.
            run.errors.append("Final process check: "+repr(exc))
            run.record("final_process_check_failed",error=repr(exc))
        run.flush()
        print("GENERAL QA END",json.dumps({"minutes":round((time.monotonic()-run.started)/60,2),
              "verified_transitions":run.transitions,
              "unique_titles":{k:len(v) for k,v in run.unique_titles.items()},
              "categories":{k:len(v) for k,v in run.categories.items()},
              "matches":run.matches,"mismatches":run.mismatches,
              "playback":run.playback_attempts,"errors":len(run.errors)},
              ensure_ascii=False),flush=True)


if __name__=="__main__":
    main()
