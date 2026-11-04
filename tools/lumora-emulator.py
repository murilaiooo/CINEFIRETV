#!/usr/bin/env python3
# Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence.
"""Emulator-only, evidence-driven Lumora UI control. Never targets a physical TV."""
from __future__ import annotations

import argparse
import json
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

REPO = pathlib.Path(__file__).resolve().parents[1]
PRIVATE = REPO.parent / "lumorav2-debug-backups" / "emulator-lab"
GALLERY = REPO / "docs" / "screenshots"
AVD_NAME = "Lumora_FireTV7_API28"
PACKAGE = "com.lumora"
ALLOWED_PACKAGES = frozenset((PACKAGE, PACKAGE + ".debug"))
KEYS = {
    "UP": "DPAD_UP", "DOWN": "DPAD_DOWN", "LEFT": "DPAD_LEFT",
    "RIGHT": "DPAD_RIGHT", "OK": "DPAD_CENTER", "CENTER": "DPAD_CENTER",
    "BACK": "BACK", "HOME": "HOME", "MENU": "MENU",
    "PLAY_PAUSE": "MEDIA_PLAY_PAUSE", "PLAY": "MEDIA_PLAY",
    "PAUSE": "MEDIA_PAUSE", "FAST_FORWARD": "MEDIA_FAST_FORWARD",
    "REWIND": "MEDIA_REWIND",
}
NAME_RE = re.compile(r"^[a-zA-Z0-9][a-zA-Z0-9_-]{0,79}$")



class LabError(RuntimeError):
    pass


def command(args: list[str], *, timeout: int = 45, include_stderr: bool = False) -> bytes:
    result = subprocess.run(args, capture_output=True, timeout=timeout)
    if result.returncode:
        err = (result.stderr or result.stdout).decode("utf-8", "replace").strip()
        raise LabError(f"Command failed ({result.returncode}): {err[:500]}")
    # Android uiautomator can report failure on stderr while returning exit code zero.
    return result.stdout + (result.stderr if include_stderr else b"")


class Emulator:
    def __init__(self, adb: str = "adb", serial: str | None = None,
                 package: str = PACKAGE):
        if package not in ALLOWED_PACKAGES:
            raise LabError(f"Unsupported application package: {package!r}")
        self.package = package
        self.adb = adb
        lines = command([adb, "devices", "-l"]).decode("utf-8", "replace").splitlines()
        connected = [parts[0] for line in lines if (parts := line.split()) and len(parts) > 1 and parts[1] == "device"]
        candidates = [serial] if serial else [s for s in connected if s.startswith("emulator-")]
        matching = []
        for candidate in candidates:
            if candidate not in connected or not candidate.startswith("emulator-"):
                continue
            try:
                avd = command([adb, "-s", candidate, "emu", "avd", "name"], timeout=8)
                if avd.decode("utf-8", "replace").splitlines()[0].strip() == AVD_NAME:
                    matching.append(candidate)
            except (LabError, IndexError, subprocess.TimeoutExpired):
                pass
        if len(matching) != 1:
            raise LabError(f"Expected exactly one online {AVD_NAME} emulator; found {matching}. "
                           "Physical TVs are never selected as a fallback.")
        self.serial = matching[0]

    def call(self, *args: str, timeout: int = 45, include_stderr: bool = False) -> bytes:
        return command([self.adb, "-s", self.serial, *args],
                       timeout=timeout, include_stderr=include_stderr)

    def shell(self, *args: str, timeout: int = 45, include_stderr: bool = False) -> str:
        return self.call("shell", *args, timeout=timeout,
                         include_stderr=include_stderr).decode("utf-8", "replace")

    def doctor(self) -> dict:
        api = self.shell("getprop", "ro.build.version.sdk").strip()
        size = self.shell("wm", "size").strip()
        density = self.shell("wm", "density").strip()
        package = self.shell("dumpsys", "package", self.package)
        foreground = self.shell("dumpsys", "window", "windows")
        result = {
            "serial": self.serial, "avd": AVD_NAME, "api": api,
            "size": size, "density": density,
            "installed": f"Package [{self.package}]" in package,
            "foreground": next((s.strip() for s in foreground.splitlines()
                                if "mCurrentFocus=" in s), ""),
        }
        if api != "28" or "1920x1080" not in size or "320" not in density:
            result["warning"] = "Emulator differs from the verified Fire OS 7 UI profile."
        return result

    def launch(self) -> None:
        # The manifest Activity class stays com.lumora.MainActivity even when the
        # Gradle debug applicationId is suffixed with ".debug".
        result = self.shell("am", "start", "-n", f"{self.package}/com.lumora.MainActivity")
        if "Error type" in result or "Error: Activity" in result:
            raise LabError(f"Android could not launch {self.package}: {result.strip()[:300]}")

    def press(self, key: str) -> None:
        normalized = key.upper().removeprefix("KEYCODE_")
        code = KEYS.get(normalized, normalized if normalized in KEYS.values() else None)
        if code is None:
            raise LabError(f"Unsupported key: {key}. Allowed: {sorted(KEYS)}")
        self.shell("input", "keyevent", f"KEYCODE_{code}")

    def tap(self, x: int, y: int) -> None:
        if not (0 <= x < 1920 and 0 <= y < 1080):
            raise LabError("Tap coordinates must be inside the 1920x1080 emulator display.")
        self.shell("input", "tap", str(x), str(y))

    def hierarchy(self, output: pathlib.Path) -> ET.Element:
        output.parent.mkdir(parents=True, exist_ok=True)
        remote = "/sdcard/Download/lumora-lab-hierarchy.xml"
        last_error = ""
        # Android 9's accessibility bridge can transiently return no root while the
        # Activity remains focused and alive. Allow two extra bounded reads; never
        # accept a stale XML file as proof of current focus.
        max_attempts = 5
        for attempt in range(max_attempts):
            try:
                result = self.shell("uiautomator", "dump", remote, timeout=35, include_stderr=True)
                if "dumped to:" in result:
                    self.call("pull", remote, str(output))
                    return ET.parse(output).getroot()
                last_error = result.strip()
            except (LabError, ET.ParseError) as exc:
                last_error = str(exc)
            time.sleep(0.4 * (attempt + 1))
        raise LabError(f"UI Automator failed after {max_attempts} attempts: {last_error[:500]}")

    @staticmethod
    def match_node(root: ET.Element, text: str) -> ET.Element | None:
        expected = text.casefold().strip()
        candidates = [
            node for node in root.iter("node")
            if any((node.get(field) or "").casefold().strip() == expected
                   for field in ("text", "content-desc"))
        ]
        # Prefer actionable nodes, but tap the center even for text children.
        candidates.sort(key=lambda node: (node.get("clickable") != "true",
                                          node.get("enabled") != "true"))
        return candidates[0] if candidates else None

    def click_text(self, text: str) -> None:
        root = self.hierarchy(PRIVATE / "_current.xml")
        node = self.match_node(root, text)
        if node is None:
            raise LabError(f"No visible UI element matches {text!r}. Inspect the hierarchy/screenshot.")
        bounds = [int(value) for value in re.findall("[0-9]+", node.get("bounds", ""))]
        if len(bounds) != 4:
            raise LabError(f"Element {text!r} has no usable bounds.")
        x1, y1, x2, y2 = bounds
        self.tap((x1 + x2) // 2, (y1 + y2) // 2)

    def wait_text(self, text: str, timeout: float = 12) -> None:
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            root = self.hierarchy(PRIVATE / "_current.xml")
            if self.match_node(root, text) is not None:
                return
            time.sleep(0.35)
        raise LabError(f"Timed out waiting for visible text {text!r}")

    def snapshot(self, name: str, *, gallery: bool = False, metrics: bool = False) -> dict:
        if not NAME_RE.fullmatch(name):
            raise LabError("Snapshot name must use letters, digits, underscores or hyphens.")
        PRIVATE.mkdir(parents=True, exist_ok=True)
        destination = GALLERY if gallery else PRIVATE
        destination.mkdir(parents=True, exist_ok=True)
        xml_file = PRIVATE / f"{name}.xml"
        root = None
        hierarchy_error = None
        try:
            root = self.hierarchy(xml_file)
        except (LabError, ET.ParseError) as exc:
            hierarchy_error = str(exc)
            if gallery:
                raise LabError("Public gallery capture requires a verified accessibility hierarchy: "
                               + hierarchy_error[:300])
        remote_png = "/sdcard/Download/lumora-lab-screen.png"
        self.shell("screencap", "-p", remote_png)
        screenshot = destination / f"{name}.png"
        self.call("pull", remote_png, str(screenshot))
        if not screenshot.read_bytes().startswith(bytes([137, 80, 78, 71, 13, 10, 26, 10])):
            raise LabError(f"Screenshot is not a valid PNG: {screenshot}")
        nodes = list(root.iter("node")) if root is not None else []
        focused = [node.attrib for node in nodes if node.get("focused") == "true"]
        summary = {
            "timestamp_utc": datetime.now(timezone.utc).isoformat(),
            "serial": self.serial, "package": self.package,
            "screenshot": str(screenshot),
            "hierarchy": str(xml_file) if root is not None else None,
            "hierarchy_status": "CAPTURED" if root is not None else "UNAVAILABLE",
            "hierarchy_error": hierarchy_error,
            "node_count": len(nodes) if root is not None else None,
            "clickable_count": sum(n.get("clickable") == "true" for n in nodes)
                               if root is not None else None,
            "focused": focused[:3],
            "public_gallery": gallery,
        }
        # Keep XML, diagnostics and metadata PRIVATE even when publishing a screenshot.
        if metrics:
            (PRIVATE / f"{name}.gfxinfo.txt").write_text(
                self.shell("dumpsys", "gfxinfo", self.package), encoding="utf-8")
            (PRIVATE / f"{name}.logcat.txt").write_text(
                self.call("logcat", "-d", "-t", "200").decode("utf-8", "replace"),
                encoding="utf-8")
        (PRIVATE / f"{name}.json").write_text(
            json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
        return summary

    def flow(self, path: pathlib.Path, *, gallery: bool = False) -> list[dict]:
        specification = json.loads(path.read_text(encoding="utf-8"))
        steps = specification.get("steps")
        if not isinstance(steps, list) or not steps:
            raise LabError("Flow must contain a non-empty 'steps' array.")
        reports = []
        for index, step in enumerate(steps, start=1):
            action = step["action"]
            if action == "launch":
                self.launch()
            elif action == "key":
                self.press(step["key"])
            elif action == "tap":
                self.tap(int(step["x"]), int(step["y"]))
            elif action == "click_text":
                self.click_text(step["text"])
            elif action == "wait_text":
                self.wait_text(step["text"], float(step.get("timeout", 12)))
            elif action == "capture":
                reports.append(self.snapshot(step["name"], gallery=gallery,
                                             metrics=bool(step.get("metrics", False))))
            else:
                raise LabError(f"Unsupported flow action {action!r} at step {index}")
        return reports


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb", help="Path to adb.exe")
    parser.add_argument("--serial", help="Explicit emulator serial; still verifies AVD identity")
    parser.add_argument("--package", choices=sorted(ALLOWED_PACKAGES), default=PACKAGE,
                        help="Explicitly target the installed release or isolated debug app")
    sub = parser.add_subparsers(dest="action", required=True)
    sub.add_parser("doctor")
    sub.add_parser("launch")
    snap = sub.add_parser("snapshot")
    snap.add_argument("name")
    snap.add_argument("--gallery", action="store_true", help="Publish PNG to docs/screenshots; inspect before git add")
    snap.add_argument("--metrics", action="store_true")
    key = sub.add_parser("key")
    key.add_argument("keys", nargs="+")
    tap = sub.add_parser("tap")
    tap.add_argument("x", type=int)
    tap.add_argument("y", type=int)
    click = sub.add_parser("click")
    click.add_argument("text")
    wait = sub.add_parser("wait")
    wait.add_argument("text")
    flow = sub.add_parser("flow")
    flow.add_argument("path", type=pathlib.Path)
    flow.add_argument("--gallery", action="store_true")
    arguments = parser.parse_args()
    try:
        emulator = Emulator(arguments.adb, arguments.serial, arguments.package)
        if arguments.action == "doctor":
            result = emulator.doctor()
        elif arguments.action == "launch":
            emulator.launch()
            result = {"launched": emulator.package}
        elif arguments.action == "snapshot":
            result = emulator.snapshot(arguments.name, gallery=arguments.gallery,
                                       metrics=arguments.metrics)
        elif arguments.action == "key":
            for item in arguments.keys:
                emulator.press(item)
            result = {"keys": arguments.keys}
        elif arguments.action == "tap":
            emulator.tap(arguments.x, arguments.y)
            result = {"tap": [arguments.x, arguments.y]}
        elif arguments.action == "click":
            emulator.click_text(arguments.text)
            result = {"clicked": arguments.text}
        elif arguments.action == "wait":
            emulator.wait_text(arguments.text)
            result = {"visible": arguments.text}
        else:
            result = {"captures": emulator.flow(arguments.path, gallery=arguments.gallery)}
        print(json.dumps(result, ensure_ascii=False, indent=2))
        return 0
    except (LabError, OSError, subprocess.TimeoutExpired, ET.ParseError, KeyError, ValueError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
