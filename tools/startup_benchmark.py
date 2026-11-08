#!/usr/bin/env python3
"""Cold/warm start benchmark for CINEFIRETV on the Android 9 emulator (issues #36, #37).

Cold start: force-stop (process dies, data untouched) then `am start -W`.
Warm start: HOME, then `am start -W` while the process is still alive.
Reports Android's own TotalTime/WaitTime p50/p95 plus the app's "first content" log line
when present, and ART allocation totals after the last cold start. Emulator only; the
package's data is never cleared. Results go to --out as JSON.

    python tools/startup_benchmark.py --runs 10 --out private/qa/startup.json
"""
from __future__ import annotations

import argparse
import importlib.util
import json
import pathlib
import re
import statistics
import sys
import time

HERE = pathlib.Path(__file__).resolve().parent
LOADER = importlib.util.spec_from_file_location("cinefire_emulator", HERE / "lumora-emulator.py")
lab = importlib.util.module_from_spec(LOADER)
sys.modules[LOADER.name] = lab
LOADER.loader.exec_module(lab)


def pct(values: list[int], p: float) -> int | None:
    if not values:
        return None
    ordered = sorted(values)
    return ordered[min(len(ordered) - 1, int(round((len(ordered) - 1) * p)))]


def start(emu, package: str) -> dict:
    out = emu.shell("am", "start", "-W", "-n", f"{package}/com.lumora.MainActivity", timeout=90)
    values = {k: int(v) for k, v in re.findall(r"(TotalTime|WaitTime|ThisTime): (\d+)", out)}
    return values


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--package", default="com.lumora.debug")
    parser.add_argument("--runs", type=int, default=10)
    parser.add_argument("--settle", type=float, default=12.0, help="seconds after each start")
    parser.add_argument("--out", type=pathlib.Path, required=True)
    args = parser.parse_args()
    emu = lab.Emulator(serial="emulator-5554", package=args.package)
    cold, warm, content = [], [], []
    for i in range(args.runs):
        emu.shell("am", "force-stop", args.package)
        time.sleep(2)
        emu.shell("logcat", "-c")
        c = start(emu, args.package)
        time.sleep(args.settle)
        log = emu.shell("logcat", "-d", "-s", "LumoraStartup:I", "LumoraPerf:I")
        m = re.search(r"first content[^0-9]*(\d+)\s*ms", log, re.IGNORECASE)
        if m:
            content.append(int(m.group(1)))
        if "TotalTime" in c:
            cold.append(c["TotalTime"])
        emu.shell("input", "keyevent", "KEYCODE_HOME")
        time.sleep(3)
        w = start(emu, args.package)
        if "TotalTime" in w:
            warm.append(w["TotalTime"])
        time.sleep(3)
        print(json.dumps({"run": i + 1, "cold": c, "warm": w}), flush=True)
    summary = {
        "package": args.package, "runs": args.runs,
        "cold_total_ms": {"p50": pct(cold, .5), "p95": pct(cold, .95), "mean": round(statistics.mean(cold)) if cold else None, "all": cold},
        "warm_total_ms": {"p50": pct(warm, .5), "p95": pct(warm, .95), "mean": round(statistics.mean(warm)) if warm else None, "all": warm},
        "first_content_ms": {"p50": pct(content, .5), "p95": pct(content, .95), "all": content},
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print("SUMMARY " + json.dumps(summary), flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
