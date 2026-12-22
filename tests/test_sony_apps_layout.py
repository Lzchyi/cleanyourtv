"""Keep the BRAVIA shortcut reversible and isolated from other remote keys."""
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET


MAIN = Path(__file__).resolve().parents[1] / "launcher/app/src/main"
ANDROID = "{http://schemas.android.com/apk/res/android}"


class SonyAppsLayoutTest(unittest.TestCase):
    def test_only_apps_is_overlaid_and_restorable(self):
        manifest = ET.parse(MAIN / "AndroidManifest.xml")
        provider = manifest.find(f"./application/receiver[@{ANDROID}name='.SonyLayouts']")
        self.assertEqual(provider.get(ANDROID + "permission"), "android.permission.WRITE_SECURE_SETTINGS")
        self.assertIsNone(manifest.find(f"./uses-permission[@{ANDROID}name='android.permission.WRITE_SECURE_SETTINGS']"))
        alias = manifest.find(f"./application/activity-alias[@{ANDROID}name='.LibraryKeyActivity']")
        self.assertEqual(alias.get(ANDROID + "enabled"), "false")

        layouts = provider.find("meta-data").get(ANDROID + "resource").lstrip("@")
        entries = ET.parse(MAIN / "res" / (layouts + ".xml")).getroot()
        keys = {"apps_global": "CALCULATOR", "apps_original": "ALL_APPS"}
        self.assertCountEqual([entry.get(ANDROID + "name") for entry in entries], keys.keys())
        for entry in entries:
            key = keys[entry.get(ANDROID + "name")]
            path = entry.get(ANDROID + "keyboardLayout").lstrip("@")
            lines = (MAIN / "res" / (path + ".kcm")).read_text().splitlines()
            rules = [line.partition("#")[0].strip() for line in lines]
            self.assertEqual([rule for rule in rules if rule], [
                "type OVERLAY", f"map key 580 {key}", f"map key usage 0x000c0544 {key}",
            ])
