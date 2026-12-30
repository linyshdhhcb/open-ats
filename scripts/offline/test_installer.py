"""Offline installer checks without invoking Docker or modifying a real installation."""
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parent))
import install


class InstallerTest(unittest.TestCase):
    def setUp(self):
        fixture = tempfile.TemporaryDirectory()
        self.addCleanup(fixture.cleanup)
        self.root = Path(fixture.name)
        self.app = install.Installation(self.root, {}, "oats-0000000000000000", 18436)

    def test_untrusted_or_incomplete_release(self):
        content = self.root / "server.jar"
        content.write_bytes(b"sample")
        manifest = self.root / "manifest.json"
        manifest.write_text(json.dumps({"format": 1, "version": install.VERSION, "schema": install.SCHEMA, "images": {},
            "files": {content.name: {"size": 6, "sha256": install.digest(content)}}}), encoding="utf-8")
        trusted = install.digest(manifest)
        self.assertEqual(install.verify(self.root, trusted), {})
        with self.assertRaises(ValueError):
            install.verify(self.root, "0" * 64)
        content.write_bytes(b"edited")
        with self.assertRaises(ValueError):
            install.verify(self.root, trusted)
        content.unlink()
        with self.assertRaises(ValueError):
            install.verify(self.root, trusted)

    def test_mixed_media_rejected_even_with_matching_digest(self):
        manifest = self.root / "manifest.json"
        document = dict(format=1, version=install.VERSION, schema=install.SCHEMA, images={}, files={})
        for change in (dict(version="0.0.0"), dict(schema=install.SCHEMA - 1)):
            manifest.write_text(json.dumps({**document, **change}), encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "Unsupported distribution"):
                install.verify(self.root, install.digest(manifest))

    def test_new_root_only_and_gate(self):
        with self.assertRaises(ValueError):
            self.app.initialize("", "")
        path = self.root / "admission/ADMISSION"
        path.parent.mkdir()
        for value in (None, "", "ISOLATED", "open", "OPEN backup"):
            if value is not None:
                path.write_text(value, encoding="utf-8")
            with self.assertRaises(ValueError):
                self.app.check_open()
        path.write_text("OPEN\n", encoding="utf-8")
        self.app.check_open()
        with patch.object(self.app, "owned"):
            with self.assertRaises(ValueError):
                self.app.start_db(18437)

    def test_empty_and_invalid_policy(self):
        path = self.root / "policy.json"
        sample = {"recruiting":{"approvals":[]}, "offer":{"rules":[]}}
        path.write_text(json.dumps(sample), encoding="utf-8")
        self.assertEqual(json.loads(install.policy(path)), {"openats": sample})
        sample["offer"]["rules"] = [{"companyId":1, "issueEnabled": True}]
        path.write_text(json.dumps(sample), encoding="utf-8")
        with self.assertRaises(ValueError):
            install.policy(path)

    def test_scoped_resources_only(self):
        with patch.object(install, "docker", return_value="unrelated") as docker:
            with self.assertRaises(ValueError):
                self.app.remove("db")
            self.assertEqual(2, docker.call_count)
            self.assertTrue(all(call.args[1] == "inspect" for call in docker.call_args_list))


if __name__ == "__main__":
    unittest.main()
