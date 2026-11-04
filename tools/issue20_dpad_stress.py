#!/usr/bin/env python3
"""Finite Android TV remote stress on the isolated synthetic debug movie catalog.

The script will NEVER press OK unless the focused subtree contains a synthetic
QA Movie poster. It never selects Play/Search or changes any configured provider.
Run after importing issue20_synthetic_m3u.py's output into com.lumora.debug.
"""
from __future__ import annotations

import argparse
import importlib.util
import json
import pathlib
import re
import sys
import time
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

SCRIPT = pathlib.Path(__file__).resolve().with_name("lumora-emulator.py")
SPEC = importlib.util.spec_from_file_location("lumora_emulator_stress", SCRIPT)
lab = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(lab)
DEBUG = "com.lumora.debug"
DURATION_LIMIT = 3600


def validate_duration(value: int) -> int:
    if not isinstance(value, int) or not 10 <= value <= DURATION_LIMIT:
        raise ValueError("Duration must be an integer between 10 and 3600 seconds")
    return value


def focus_type(root: ET.Element) -> str:
    focused = [node for node in root.iter("node") if node.get("focused") == "true"]
    if len(focused) != 1:
        return "other"
    node = focused[0]
    resource = node.get("resource-id", "")
    if resource.endswith(":id/detailPlayButton"):
        return "detail"
    if node.get("clickable") == "true" and any(
        (child.get("text") or "").startswith("QA Movie ")
        for child in node.iter("node")
    ):
        return "movie"
    return "other"


def focused_title(root: ET.Element) -> str | None:
    return next((
        (child.get("text") or "")
        for node in root.iter("node") if node.get("focused") == "true"
        for child in node.iter("node")
        if (child.get("text") or "").startswith("QA Movie ")
    ), None)


def read_pss_kb(emulator) -> int | None:
    info = emulator.shell("dumpsys", "meminfo", DEBUG, timeout=25)
    match = re.search(r"^\s*TOTAL\s+(\d+)\s+", info, flags=re.MULTILINE)
    return int(match.group(1)) if match else None


def current_focus(emulator) -> ET.Element:
    return emulator.hierarchy(lab.PRIVATE / "issue20_stress_current.xml")


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--duration-seconds", type=int, default=2700)
    args = p.parse_args()
    duration = validate_duration(args.duration_seconds)

    emulator = lab.Emulator(package=DEBUG)
    doctor = emulator.doctor()
    if not doctor["installed"] or doctor["api"] != "28":
        raise lab.LabError("Expected the installed debug build on the verified API 28 emulator")
    if DEBUG not in doctor["foreground"]:
        raise lab.LabError("Bring com.lumora.debug to the foreground before starting stress")

    root = current_focus(emulator)
    if focus_type(root) != "movie":
        raise lab.LabError("Start with a focused synthetic QA Movie poster; refusing blind OK")

    lab.PRIVATE.mkdir(parents=True, exist_ok=True)
    record = lab.PRIVATE / "issue20_dpad_stress.jsonl"
    summary_path = lab.PRIVATE / "issue20_dpad_stress_summary.json"
    if record.exists() or summary_path.exists():
        raise lab.LabError("Stress evidence already exists; refusing to overwrite earlier run")

    started = time.monotonic()
    start_utc = datetime.now(timezone.utc).isoformat()
    deadline = started + duration
    original_pid = emulator.shell("pidof", DEBUG).strip()
    iterations = 0
    keys = 0
    max_pss = 0
    min_pss = None
    last_sample = -60.0
    failure = None
    print(json.dumps({"status": "STARTED", "package": DEBUG,
                      "duration_seconds": duration, "started_utc": start_utc}), flush=True)
    try:
        with record.open("x", encoding="utf-8") as logfile:
            while time.monotonic() < deadline:
                before = current_focus(emulator)
                if focus_type(before) != "movie":
                    raise lab.LabError("Lost synthetic poster focus before OK")
                title = focused_title(before)
                emulator.press("OK")
                keys += 1
                detail = current_focus(emulator)
                if focus_type(detail) != "detail":
                    raise lab.LabError("OK failed to open detail with a focused Play button")
                # Do not press the focused Play action. Return only with BACK.
                emulator.press("BACK")
                keys += 1
                after = current_focus(emulator)
                if focus_type(after) != "movie" or focused_title(after) != title:
                    raise lab.LabError("BACK failed to restore the exact poster focus")
                emulator.press("RIGHT")
                emulator.press("LEFT")
                keys += 2
                iterations += 1
                # Exercise the vertical shelf/focus graph every fifth pass; validate
                # before the next OK and fail early rather than masking a focus trap.
                if iterations % 5 == 0:
                    emulator.press("UP")
                    emulator.press("DOWN")
                    keys += 2
                elapsed = time.monotonic() - started
                if elapsed - last_sample >= 45 or elapsed >= duration:
                    last_sample = elapsed
                    pid = emulator.shell("pidof", DEBUG).strip()
                    if not pid or pid != original_pid:
                        raise lab.LabError("Debug app process died or restarted during navigation")
                    foreground = emulator.doctor()["foreground"]
                    if DEBUG not in foreground:
                        raise lab.LabError("The debug app lost foreground during navigation")
                    pss = read_pss_kb(emulator)
                    if pss is not None:
                        max_pss = max(max_pss, pss)
                        min_pss = pss if min_pss is None else min(min_pss, pss)
                    event = {"elapsed_s": round(elapsed, 1), "cycles": iterations,
                             "keys": keys, "pss_kb": pss, "movie": title}
                    logfile.write(json.dumps(event) + "\n")
                    logfile.flush()
                    print(json.dumps({"status": "RUNNING", **event}), flush=True)
                if iterations % 40 == 0:
                    emulator.snapshot(f"issue20_stress_cycle_{iterations:04d}")
    except (lab.LabError, OSError, ET.ParseError, ValueError) as exc:
        failure = str(exc)
        print(json.dumps({"status": "FAILED", "reason": failure}), flush=True)
        try:
            emulator.snapshot("issue20_stress_failure", metrics=True)
        except (lab.LabError, OSError):
            pass
    actual = time.monotonic() - started
    summary = {"status": "FAIL" if failure else "PASS",
               "duration_requested_s": duration, "elapsed_s": round(actual, 1),
               "cycles": iterations, "key_events": keys,
               "min_pss_kb": min_pss, "max_pss_kb": max_pss,
               "failure": failure, "started_utc": start_utc,
               "completed_utc": datetime.now(timezone.utc).isoformat()}
    summary_path.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(json.dumps(summary), flush=True)
    return 1 if failure else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (lab.LabError, OSError, ValueError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        sys.exit(2)
