#!/usr/bin/env python3
"""Impeccable remote-first D-pad regression, real user catalog, emulator only."""
from __future__ import annotations
import argparse
import json
import shutil
import time
from bored_user_stress import Explorer
from vod_navigation_stress import PRIVATE, card_is_real, focused, focused_title, title_matches, visible_text

# Actual active Android TV layout: horizontal top navigation (verified in UI hierarchy).
NAV = ("Início", "TV ao vivo", "Filmes", "Séries", "Esportes",
       "Descobrir", "Pesquisar", "Configurações", "Atualizar")

class DpadAudit(Explorer):
    def __init__(self):
        super().__init__(seed=20261105)
        self.nav_assertions = 0
        self.focus_returns = 0
        self.focus_errors = 0

    def nav_name(self):
        n = focused(self.root)
        if n is None:
            return None
        desc = n.get("content-desc", "")
        return desc if desc in NAV else None

    def navigate_remote_only(self, target):
        self.page()
        # The real TV remote has no touch shortcut to a nav tab. Rise out of
        # the shelf until an actual top-navigation button owns focus.
        for step in range(32):
            if self.nav_name() is not None:
                break
            self.key("UP", pause=0.2)
        name = self.nav_name()
        if name is None:
            self.focus_errors += 1
            self.record("nav_unreachable_by_dpad", target=target,
                        after_up=32, focused=focused_title(self.root))
            self.emu.snapshot(f"impeccable-nav-unreachable-{target}")
            return False
        direction = "RIGHT" if NAV.index(target) > NAV.index(name) else "LEFT"
        for _ in range(abs(NAV.index(target) - NAV.index(name))):
            before = self.nav_name()
            self.key(direction, pause=0.18)
            after = self.nav_name()
            self.nav_assertions += 1
            if after is None or NAV.index(after) != NAV.index(before) + (1 if direction == "RIGHT" else -1):
                self.focus_errors += 1
                self.record("nav_focus_jump", target=target, before=before, after=after)
                break
        if self.nav_name() != target:
            self.focus_errors += 1
            return False
        self.key("OK", pause=0.65)
        if self.nav_name() is not None:
            self.key("DOWN", pause=0.45)  # Exit the top navigation into the content pane.
        self.record("dpad_tab_opened", target=target)
        return True

    def check_browse(self, tab, index):
        if not self.navigate_remote_only(tab):
            return
        chosen = self.real_card()
        if not card_is_real(chosen):
            self.focus_errors += 1
            self.record("no_card_from_dpad", tab=tab, focused=chosen)
            return
        # Natural indecision: alternate rapidly, observe actual focus just
        # before OK, never assume D-pad focus stayed on the old poster.
        for _ in range(index % 5 + 4):
            self.key("RIGHT", pause=0.12)
        for _ in range(index % 4 + 2):
            self.key("LEFT", pause=0.12)
        chosen = focused_title(self.root)
        if not card_is_real(chosen):
            self.record("nonposter_focus_after_dpad", tab=tab, focused=chosen)
            self.key("LEFT")
            chosen = focused_title(self.root)
        if not card_is_real(chosen):
            return
        before_file = f"impeccable-before-{index:03}.xml"
        shutil.copyfile(PRIVATE / "_latest.xml", PRIVATE / before_file)
        self.record("dpad_before_open", tab=tab, title=chosen, xml=before_file)
        if not self.verify_detail(chosen, tab):
            self.back_to_browse()
            return
        # Visit inner actions/seasons briefly, then Back to the same poster.
        for _ in range(index % 4):
            self.key("DOWN", pause=0.2)
        self.key("BACK", pause=0.5)
        if self.root is None:
            self.page()
        returned = focused_title(self.root)
        if returned and title_matches(chosen, returned):
            self.focus_returns += 1
        else:
            self.focus_errors += 1
            self.record("dpad_back_focus_error", tab=tab, expected=chosen,
                        actual=returned, index=index)
            self.emu.snapshot(f"impeccable-back-focus-{index:03}")
        self.record("dpad_detail_done", tab=tab, chosen=chosen,
                    returned=returned)

    def run_audit(self, cycles=12):
        # This test never resets the app, clears data or sends a touch tap.
        for i in range(cycles):
            self.assert_alive()
            tab = "Filmes" if i % 2 else "Séries"
            self.check_browse(tab, i)
            if i % 3 == 2:
                self.navigate_remote_only("Início")
                self.navigate_remote_only(tab)
            self.flush()
            print(f"DPAD cycle={i+1}/{cycles} transitions={self.transitions} "
                  f"focus_returns={self.focus_returns} focus_errors={self.focus_errors} "
                  f"mismatches={self.mismatches}", flush=True)
        self.assert_alive()
        results = dict(transitions=self.transitions, title_matches=self.matches,
                       title_mismatches=self.mismatches, focus_returns=self.focus_returns,
                       focus_errors=self.focus_errors, nav_assertions=self.nav_assertions,
                       blocked=self.blocked, app_pid=self.initial_pid,
                       elapsed_sec=round(time.monotonic()-self.started,1))
        (PRIVATE / "impeccable-dpad-summary.json").write_text(
            json.dumps(results, ensure_ascii=False, indent=2), encoding="utf-8")
        self.flush()
        print("IMPECCABLE DPAD FINAL", json.dumps(results, ensure_ascii=False), flush=True)

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--cycles",type=int,default=12)
    args=p.parse_args()
    run=DpadAudit()
    try:
        run.run_audit(args.cycles)
    except Exception as exc:
        run.record("dpad_fatal",error=repr(exc))
        run.flush()
        raise

if __name__ == "__main__":
    main()
