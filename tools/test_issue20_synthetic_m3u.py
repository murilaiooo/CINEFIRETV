"""Regression tests for deterministic, non-streaming UI scale fixtures."""
import importlib.util
import pathlib
import unittest

MODULE_PATH = pathlib.Path(__file__).with_name("issue20_synthetic_m3u.py")
SPEC = importlib.util.spec_from_file_location("synthetic_m3u", MODULE_PATH)


class SyntheticM3uTest(unittest.TestCase):
    def setUp(self):
        self.assertTrue(MODULE_PATH.exists(), "The deterministic fixture generator is missing")
        self.module = importlib.util.module_from_spec(SPEC)
        SPEC.loader.exec_module(self.module)

    def test_21_movies_31_series_1600_live(self):
        playlist = self.module.make_playlist(movies=21, series=31, live=1600)
        self.assertTrue(playlist.startswith("#EXTM3U\n"))
        self.assertEqual(1652, playlist.count("#EXTINF:"))
        self.assertEqual(21, playlist.count('tvg-type="movie"'))
        self.assertEqual(31, playlist.count('tvg-type="series"'))
        self.assertEqual(1600, playlist.count('tvg-type="live"'))
        self.assertIn('tvg-type="live" group-title="Movies"', playlist)
        self.assertNotIn("https://example.com", playlist)
        self.assertEqual(1652, len({line for line in playlist.splitlines() if line.startswith("https://")}))

    def test_10000_movies_and_zero_edge(self):
        empty = self.module.make_playlist(movies=0, series=0, live=0)
        self.assertEqual("#EXTM3U\n", empty)
        playlist = self.module.make_playlist(movies=10000, series=0, live=0)
        self.assertEqual(10000, playlist.count("#EXTINF:"))
        self.assertIn("QA Movie 10000", playlist)
        self.assertIn("https://example.invalid/issue20/movie/10000.mkv", playlist)

    def test_rejects_negative_counts(self):
        with self.assertRaises(ValueError):
            self.module.make_playlist(movies=-1, series=0, live=0)


if __name__ == "__main__":
    unittest.main()
