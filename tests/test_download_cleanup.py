"""Checks that the Xeno download path stays aligned with the imported MargyT flow."""
import pathlib
import tempfile
import unittest

from margyt import dexpatch


ROOT = pathlib.Path(__file__).resolve().parents[1]
JAVA = ROOT / "inject" / "java" / "cat" / "narezany" / "margyt"


class MargyTDownloadPortTest(unittest.TestCase):
    def test_native_video_model_path_and_fallback_match_margyt(self):
        helper = (JAVA / "Download.java").read_text(encoding="utf-8")
        self.assertIn("UrlModel stamped = video.getDownloadAddr()", helper)
        self.assertIn("video.getDownloadNoWatermarkAddr()", helper)
        self.assertIn("video.getPlayAddr()", helper)
        self.assertIn("return stamped;", helper)
        self.assertNotIn("namespaceCacheKey", helper)
        model_rules = {label: target for label, _pattern, target in dexpatch.model_rules()}
        self.assertIn("Video->getDownloadAddr", model_rules)
        self.assertIn("Download;->getDownloadAddr", model_rules["Video->getDownloadAddr"])

    def test_photo_acl_and_native_save_sheet_hooks_are_registered(self):
        model_rules = {label: target for label, _pattern, target in dexpatch.model_rules()}
        for label in ("ACLCommonShare->getCode", "ACLCommonShare->getShowType",
                      "ACLCommonShare->getTranscode", "Aweme->isPreventDownload",
                      "User->isPreventDownload", "Dialog->show"):
            self.assertIn(label, model_rules)
        fields = {label: target for label, _pattern, target in dexpatch.model_rules()
                  if "." in label}
        self.assertIn("VideoControl.allowDownload", fields)
        self.assertIn("PhotoModeImageUrlModel.ownerWatermarkImage", fields)
        self.assertIn("PhotoModeImageUrlModel.userWatermarkImage", fields)
        anchors = {label: target for _anchor, label, _pattern, target in dexpatch.anchored_rules()}
        watermark = next(target for label, target in anchors.items() if "[tiktok_logo]" in label)
        self.assertIn("Watermark;->drawBitmap", watermark)

    def test_download_port_rewrites_the_actual_native_callsite(self):
        with tempfile.TemporaryDirectory() as root:
            path = pathlib.Path(root) / "DownloadCaller.smali"
            path.write_text(
                ".class public Lx/DownloadCaller;\n"
                "    invoke-virtual {v3}, Lcom/ss/android/ugc/aweme/feed/model/Video;"
                "->getDownloadAddr()Lcom/ss/android/ugc/aweme/base/model/UrlModel;\n"
                "    invoke-virtual {v0, v1, v2, v3}, Landroid/graphics/Canvas;"
                "->drawBitmap(Landroid/graphics/Bitmap;FFLandroid/graphics/Paint;)V\n"
                "    # [tiktok_logo]\n",
                encoding="utf-8")
            counts = dexpatch.rewrite_download_port(root)
            rewritten = path.read_text(encoding="utf-8")
        self.assertEqual(counts.get("Video->getDownloadAddr"), 1)
        self.assertIn("Download;->getDownloadAddr(", rewritten)

    def test_toggle_and_download_pipeline_use_margyt_components(self):
        settings = (JAVA / "SettingsActivity.java").read_text(encoding="utf-8")
        backup = (JAVA / "Backup.java").read_text(encoding="utf-8")
        actions = (JAVA / "VideoActions.java").read_text(encoding="utf-8")
        sheet = (JAVA / "DownloadSheet.java").read_text(encoding="utf-8")
        self.assertIn("Download.isEnabled()", settings)
        self.assertIn("Download.setEnabled(on)", settings)
        self.assertIn("Download.KEY", backup)
        self.assertIn("Download.KEY_ALWAYS", backup)
        self.assertIn("VideoActions.WINDOW_KEY", backup)
        self.assertIn("DownloadQuality.photos", actions)
        self.assertIn("DownloadSheet.show", actions)
        self.assertIn("Net.download", actions)
        self.assertIn("MediaFiles.save", actions)
        self.assertIn("DownloadQuality.videoFormat", actions)
        self.assertIn("DownloadQuality.imageFormat", actions)
        self.assertIn("DownloadQuality.audioFormat", actions)
        self.assertTrue(sheet)


if __name__ == "__main__":
    unittest.main()
