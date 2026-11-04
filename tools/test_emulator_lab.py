# Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence.
"""Pure unit tests for the emulator-only control and privacy guards."""
import importlib.util
import pathlib
import tempfile
import unittest
from types import SimpleNamespace
import xml.etree.ElementTree as ET
from unittest.mock import patch

SCRIPT = pathlib.Path(__file__).resolve().parent / "lumora-emulator.py"
SPEC = importlib.util.spec_from_file_location("lumora_emulator", SCRIPT)
lab = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(lab)


class EmulatorSafetyTests(unittest.TestCase):
    def test_rejects_physical_tv_even_if_explicitly_selected(self):
        with patch.object(lab, "command", return_value=(
            b"List of devices attached\n"
            b"192.0.2.20:5555\tdevice model:AFTHA001\n"
            b"emulator-5554\tdevice model:sdk_google_atv_x86\n"
        )):
            with self.assertRaisesRegex(lab.LabError, "Physical TVs"):
                lab.Emulator(serial="192.0.2.20:5555")

    def test_auto_selection_requires_correct_avd(self):
        def fake_command(arguments, **_):
            if arguments[1] == "devices":
                return b"List of devices attached\nemulator-5554\tdevice\n"
            return b"Another_AVD\nOK\n"
        with patch.object(lab, "command", side_effect=fake_command):
            with self.assertRaisesRegex(lab.LabError, "Expected exactly one"):
                lab.Emulator()

    def test_selects_named_emulator_with_other_devices_online(self):
        def fake_command(arguments, **_):
            if arguments[1] == "devices":
                return (b"List of devices attached\n192.0.2.20:5555\tdevice\n"
                        b"emulator-5554\tdevice\n")
            return b"Lumora_FireTV7_API28\nOK\n"
        with patch.object(lab, "command", side_effect=fake_command):
            self.assertEqual(lab.Emulator().serial, "emulator-5554")

    def test_accessibility_label_matching_and_clickable_priority(self):
        root = ET.fromstring(
            '<hierarchy><node text="" content-desc="Filmes" clickable="false"/>'
            '<node text="" content-desc="Filmes" clickable="true" enabled="true"/>'
            '</hierarchy>'
        )
        self.assertEqual(lab.Emulator.match_node(root, "FILMES").get("clickable"), "true")
        self.assertIsNone(lab.Emulator.match_node(root, "Unknown"))

    def test_unsupported_remote_key_is_rejected(self):
        emulator = object.__new__(lab.Emulator)
        with self.assertRaisesRegex(lab.LabError, "Unsupported key"):
            emulator.press("ROOT")

    def test_out_of_bounds_tap_is_rejected(self):
        emulator = object.__new__(lab.Emulator)
        with self.assertRaisesRegex(lab.LabError, "1920x1080"):
            emulator.tap(1920, 0)

    def test_command_can_preserve_adb_stderr_even_when_exit_code_is_zero(self):
        fake_process = SimpleNamespace(
            returncode=0, stdout=b"", stderr=b"ERROR: could not get idle state."
        )
        with patch.object(lab.subprocess, "run", return_value=fake_process):
            try:
                result = lab.command(["adb", "shell", "uiautomator", "dump"], include_stderr=True)
            except TypeError:  # RED against the former stdout-only API
                result = b""
        self.assertIn(b"could not get idle state", result)

    def test_private_snapshot_retains_image_when_accessibility_tree_is_unavailable(self):
        emulator = object.__new__(lab.Emulator)
        emulator.serial = "emulator-5554"
        png_header = bytes([137, 80, 78, 71, 13, 10, 26, 10])
        with tempfile.TemporaryDirectory() as temporary, patch.object(lab, "PRIVATE", pathlib.Path(temporary)):
            with patch.object(emulator, "hierarchy", side_effect=lab.LabError("could not get idle state")):
                with patch.object(emulator, "shell", return_value=""):
                    def pull_image(*args, **_):
                        pathlib.Path(args[2]).write_bytes(png_header + b"fixture")
                        return b""
                    with patch.object(emulator, "call", side_effect=pull_image):
                        try:
                            result = emulator.snapshot("search-ui-unavailable")
                        except lab.LabError:  # RED: the old snapshot discarded the screenshot
                            result = {}

            self.assertIn("screenshot", result)
            self.assertTrue(pathlib.Path(result["screenshot"]).is_file())
            self.assertEqual("UNAVAILABLE", result["hierarchy_status"])
            self.assertIsNone(result["hierarchy"])
            self.assertIsNone(result["node_count"])
            self.assertEqual([], result["focused"])
            self.assertIn("idle state", result["hierarchy_error"])

    def test_snapshot_names_cannot_escape_directories(self):
        self.assertIsNone(lab.NAME_RE.fullmatch("../private"))
        self.assertIsNotNone(lab.NAME_RE.fullmatch("10-backup-restore"))


if __name__ == "__main__":
    unittest.main()
