"""Contracts for copyright-free, private, debug-only playback fixtures."""
import importlib.util
import pathlib
import tempfile
import unittest

MODULE_PATH = pathlib.Path(__file__).with_name("issue20_playback_fixture.py")


def load_module():
    spec = importlib.util.spec_from_file_location("issue20_playback_fixture", MODULE_PATH)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class PlaybackFixtureTest(unittest.TestCase):
    def test_playlist_only_has_debug_app_local_media(self):
        fixture = load_module()
        playlist = fixture.playlist_for(
            "file:///data/user/0/com.lumora.debug/files/qa-playback/"
        )
        self.assertEqual(2, playlist.count("#EXTINF:"))
        self.assertIn("QA English Audio Captions", playlist)
        self.assertIn("QA Portuguese Dub No Forced Captions", playlist)
        self.assertIn("qa_english_audio.mp4", playlist)
        self.assertIn("qa_portuguese_audio.mp4", playlist)
        self.assertNotIn("http://", playlist)
        self.assertNotIn("https://", playlist)
        self.assertEqual(2, playlist.count('tvg-type="movie"'))

    def test_reject_non_debug_path(self):
        fixture = load_module()
        for uri in (
            "file:///data/user/0/com.lumora/files/",
            "https://example.invalid/",
            "file:///sdcard/Downloads/",
            "file:///data/user/0/com.lumora.debug/files/../../com.lumora/files/",
        ):
            with self.subTest(uri=uri), self.assertRaises(ValueError):
                fixture.playlist_for(uri)

    def test_write_playlist_refuses_overwrite(self):
        fixture = load_module()
        with tempfile.TemporaryDirectory() as tmp:
            out = pathlib.Path(tmp) / "offline.m3u"
            fixture.write_playlist(out, "file:///data/user/0/com.lumora.debug/files/qa-playback/")
            original = out.read_text(encoding="utf-8")
            with self.assertRaises(FileExistsError):
                fixture.write_playlist(out, "file:///data/user/0/com.lumora.debug/files/qa-playback/")
            self.assertEqual(original, out.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
