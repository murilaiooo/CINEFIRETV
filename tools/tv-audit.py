#!/usr/bin/env python3
# Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence.
"""Private Fire TV evidence capture. No data reset, install, or system setting changes."""
import argparse
import json
import pathlib
import subprocess
import time
import xml.etree.ElementTree as ET

p = argparse.ArgumentParser(description=__doc__)
p.add_argument("output", type=pathlib.Path, help="Private directory OUTSIDE Git")
p.add_argument("name", help="Capture name")
p.add_argument("--keys", nargs="*", default=[])
p.add_argument("--tap", nargs=2, type=int, metavar=("X", "Y"))
p.add_argument("--text", help="Type a non-sensitive audit query into the focused field")
p.add_argument("--long-key", help="Hold a remote key to inspect a contextual menu")
p.add_argument("--wait", type=float, default=1)
p.add_argument("--serial")
p.add_argument("--hierarchy", action="store_true")
a = p.parse_args()
repo = pathlib.Path(__file__).resolve().parents[1]
out = a.output.resolve()
if out == repo or repo in out.parents:
    p.error("Screenshots and UI hierarchies must stay outside the repository")
if pathlib.Path(a.name).name != a.name:
    p.error("name must be a filename without directories")
out.mkdir(parents=True, exist_ok=True)
adb = ["adb"] + (["-s", a.serial] if a.serial else [])

def run(*args):
    return subprocess.run(adb + list(args), check=True, capture_output=True).stdout

def require_debug():
    window = run("shell", "dumpsys", "window", "windows").decode("utf-8", errors="replace")
    focused = next((line for line in window.splitlines() if "mCurrentFocus=" in line), "")
    focused_app = next((line for line in window.splitlines() if "mFocusedApp=" in line), "")
    owned_popup = "PopupWindow:" in focused and "com.lumora.debug/" in focused_app
    if "com.lumora.debug/" not in focused and not owned_popup:
        raise SystemExit("Stopped remote keys: Lumora Debug is not the focused window")

if a.tap:
    require_debug()
    run("shell", "input", "tap", *map(str, a.tap))
    time.sleep(0.5)
if a.text:
    require_debug()
    run("shell", "input", "text", a.text)
if a.long_key:
    require_debug()
    run("shell", "input", "keyevent", "--longpress", "KEYCODE_" + a.long_key.removeprefix("KEYCODE_"))
for key in a.keys:
    require_debug()
    run("shell", "input", "keyevent", "KEYCODE_" + key.removeprefix("KEYCODE_"))
    time.sleep(0.18)
time.sleep(a.wait)
# Fire OS 7's exec-out screenshot transport can emit an incomplete stream. A remote
# file followed by adb pull is reliable and keeps binary data out of shell redirects.
run("shell", "screencap", "-p", "/sdcard/lumora-audit.png")
run("pull", "/sdcard/lumora-audit.png", str(out / (a.name + ".png")))
if a.hierarchy:
    remote_xml = "/sdcard/lumora-audit-" + a.name + ".xml"
    dumped = run("shell", "uiautomator", "dump", remote_xml)
    if b"dumped to:" not in dumped:
        raise SystemExit("UI hierarchy unavailable; refusing to reuse stale evidence")
    hierarchy_path = out / (a.name + ".xml")
    run("pull", remote_xml, str(hierarchy_path))
    xml = hierarchy_path.read_bytes()
    root = ET.fromstring(xml)
    # Print only the focused control; complete content remains private.
    print(json.dumps([dict(n.attrib) for n in root.iter("node")
                      if n.get("focused") == "true"], ensure_ascii=False))
print(str(out / (a.name + ".png")))
