"""Unit-level safety and focus checks for the bounded emulator stress runner."""
import importlib.util
import pathlib
import unittest
import xml.etree.ElementTree as ET

SCRIPT = pathlib.Path(__file__).with_name("issue20_dpad_stress.py")
SPEC = importlib.util.spec_from_file_location("issue20_dpad_stress", SCRIPT)


class DpadStressSafetyTest(unittest.TestCase):
    def setUp(self):
        self.assertTrue(SCRIPT.exists(), "The bounded D-pad runner is missing")
        self.module = importlib.util.module_from_spec(SPEC)
        SPEC.loader.exec_module(self.module)

    @staticmethod
    def tree(focused_id="", child_title="", focused=True):
        root = ET.Element("hierarchy")
        card = ET.SubElement(root, "node", {
            "focused": str(focused).lower(),
            "resource-id": focused_id,
            "class": "android.widget.LinearLayout",
            "clickable": "true",
        })
        ET.SubElement(card, "node", {"text": child_title, "focused": "false"})
        return root

    def test_only_synthetic_movie_card_allows_ok(self):
        self.assertEqual("movie", self.module.focus_type(self.tree(child_title="QA Movie 00001")))
        self.assertEqual("movie", self.module.focus_type(self.tree(child_title="QA Movie 10000")))
        self.assertEqual("other", self.module.focus_type(self.tree(child_title="Personal Movie")))
        self.assertEqual("other", self.module.focus_type(self.tree(child_title="QA Live Channel 0002")))

    def test_detail_play_never_allows_ok(self):
        self.assertEqual("detail", self.module.focus_type(
            self.tree(focused_id="com.lumora.debug:id/detailPlayButton", child_title="QA Movie 00001")
        ))
        self.assertEqual("other", self.module.focus_type(self.tree(focused=False)))
        self.assertEqual("other", self.module.focus_type(self.tree(focused_id="android:id/content")))

    def test_duration_is_finite_and_rejects_invalid_values(self):
        self.assertEqual(2700, self.module.validate_duration(2700))
        self.assertEqual(15, self.module.validate_duration(15))
        for bad in (0, -1, 3601, 2.5):
            with self.subTest(value=bad), self.assertRaises(ValueError):
                self.module.validate_duration(bad)


if __name__ == "__main__":
    unittest.main()
