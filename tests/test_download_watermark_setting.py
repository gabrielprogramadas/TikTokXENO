"""Keep the watermark-free download control connected to its existing hooks."""

import pathlib
import unittest


ROOT = pathlib.Path(__file__).resolve().parents[1]


class WatermarkDownloadSettingTest(unittest.TestCase):
    def test_advanced_toggle_uses_persistent_download_setting(self):
        settings = (ROOT / "inject/java/cat/narezany/margyt/SettingsActivity.java").read_text(
            encoding="utf-8"
        )
        advanced = settings.split("} else if (tab == 2) {", 1)[1].split("} else {", 1)[0]
        self.assertIn('toggleRow("download", Text.DL_NO_WATERMARK', advanced)
        self.assertIn("Download.isEnabled()", advanced)
        self.assertIn("Download.setEnabled(on)", advanced)

    def test_label_is_localized(self):
        text = (ROOT / "inject/java/cat/narezany/margyt/Text.java").read_text(
            encoding="utf-8"
        )
        self.assertIn('"Download without watermark"', text)

    def test_setting_uses_native_clean_address_and_falls_back_safely(self):
        download = (ROOT / "inject/java/cat/narezany/margyt/Download.java").read_text(
            encoding="utf-8"
        )
        self.assertIn("read(KEY, true)", download)
        self.assertIn("if (read == null) return true", download)
        self.assertIn("video.getDownloadNoWatermarkAddr()", download)
        self.assertIn("if (usable(playing))", download)
        self.assertIn("return stamped;", download)


if __name__ == "__main__":
    unittest.main()
