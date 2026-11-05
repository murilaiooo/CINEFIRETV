#!/usr/bin/env python3
"""Emulator-only first-run D-pad regression; never alters providers or launches playback."""
from __future__ import annotations

import importlib.util
import json
import pathlib
import sys
import time

SCRIPT = pathlib.Path(__file__).resolve().with_name("lumora-emulator.py")
SPEC = importlib.util.spec_from_file_location("lumora_emulator", SCRIPT)
lab = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(lab)

DEBUG = "com.lumora.debug"
TARGETS = ("emptyChooseProvider", "emptyChoosePublic", "emptyChooseBoth")


def main() -> int:
    emulator = lab.Emulator(package=DEBUG)
    if not emulator.doctor()["installed"]:
        raise lab.LabError("Isolated debug package is not installed; release data must not be used.")
    # Reboot only the debug app process, never clear data. Start in touch mode as
    # happens after the user's touch/ADB interaction with the Android launcher.
    emulator.shell("am", "force-stop", DEBUG)
    emulator.tap(4, 4)
    emulator.launch()
    emulator.wait_text("No provider configured", timeout=20)
    time.sleep(0.6)
    emulator.press("DOWN")
    root = emulator.hierarchy(lab.PRIVATE / "issue20_empty_focus_smoke.xml")
    focused = [node for node in root.iter("node") if node.get("focused") == "true"]
    ids = [node.get("resource-id", "") for node in focused]
    passed = any(value.endswith(":id/" + target) for value in ids for target in TARGETS)
    print(json.dumps({
        "avd": lab.AVD_NAME, "package": DEBUG, "input": "DPAD_DOWN",
        "focused_resource_ids": ids, "focus_on_empty_action": passed
    }, indent=2))
    return 0 if passed else 1


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (lab.LabError, OSError, ValueError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        sys.exit(2)
