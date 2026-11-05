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

    def test_debug_target_launches_only_the_isolated_debug_package(self):
        def fake_command(arguments, **_):
            if arguments[1] == "devices":
                return b"List of devices attached\nemulator-5554\tdevice\n"
            return b"Lumora_FireTV7_API28\nOK\n"
        with patch.object(lab, "command", side_effect=fake_command):
            try:
                emulator = lab.Emulator(package="com.lumora.debug")
            except TypeError:
                self.fail("Emulator cannot select the installed debug application")
        self.assertEqual("com.lumora.debug", emulator.package)
        with patch.object(emulator, "shell") as shell:
            emulator.launch()
        shell.assert_called_once_with("am", "start", "-n",
                                      "com.lumora.debug/com.lumora.MainActivity")

    def test_launcher_rejects_android_activity_errors_even_when_adb_exits_zero(self):
        emulator = object.__new__(lab.Emulator)
        emulator.package = "com.lumora.debug"
        with patch.object(emulator, "shell", return_value="Error type 3: Activity class does not exist"):
            with self.assertRaisesRegex(lab.LabError, "Activity"):
                emulator.launch()

    def test_arbitrary_application_id_is_never_a_valid_emulator_target(self):
        try:
            lab.Emulator(package="com.untrusted.other")
        except lab.LabError as error:
            self.assertIn("package", str(error).lower())
        except TypeError:
            self.fail("Arbitrary application selection is not validated")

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
        emulator.package = lab.PACKAGE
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

    def test_hierarchy_recovers_from_three_transient_null_root_responses(self):
        emulator = object.__new__(lab.Emulator)
        replies = ["ERROR: null root node returned by UiTestAutomationBridge."] * 3 + [
            "UI hierchary dumped to: /sdcard/Download/lumora-lab-hierarchy.xml"
        ]
        # The platform typo is spelled "hierchary" but the stable suffix is "dumped to:".
        with tempfile.TemporaryDirectory() as temporary:
            destination = pathlib.Path(temporary) / "focus.xml"
            def transfer(*args):
                destination.write_text('<hierarchy><node focused="true"/></hierarchy>', encoding="utf-8")
                return b""
            with patch.object(emulator, "shell", side_effect=replies) as shell:
                with patch.object(emulator, "call", side_effect=transfer):
                    with patch.object(lab.time, "sleep"):
                        root = emulator.hierarchy(destination)
            self.assertEqual("true", next(root.iter("node")).get("focused"))
            self.assertEqual(4, shell.call_count)

    def test_hierarchy_retries_are_finite_when_platform_never_returns_root(self):
        emulator = object.__new__(lab.Emulator)
        with tempfile.TemporaryDirectory() as temporary:
            destination = pathlib.Path(temporary) / "focus.xml"
            with patch.object(emulator, "shell", return_value="ERROR: null root node"):
                with patch.object(lab.time, "sleep"):
                    with self.assertRaisesRegex(lab.LabError, "after 5 attempts"):
                        emulator.hierarchy(destination)

    def test_snapshot_names_cannot_escape_directories(self):
        self.assertIsNone(lab.NAME_RE.fullmatch("../private"))
        self.assertIsNotNone(lab.NAME_RE.fullmatch("10-backup-restore"))


if __name__ == "__main__":
    unittest.main()
