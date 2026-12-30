import json
from pathlib import Path
import shutil
import sys
import tempfile
import unittest
import zipfile

sys.path.insert(0,str(Path(__file__).parent))
import release


class ReleaseTest(unittest.TestCase):
    def test_version_mismatch_fails_without_rewriting_or_changing_dependencies(self):
        with tempfile.TemporaryDirectory() as directory:
            root=Path(directory)
            for name in ("release.json","web/package.json","web/package-lock.json","server/pom.xml",
                         "scripts/offline/install.py","database/continuity.py"):
                (root/name).parent.mkdir(parents=True,exist_ok=True)
                shutil.copyfile(release.ROOT/name,root/name)
            spec=release.plan(root)
            lock=root/"web/package-lock.json"
            original=lock.read_bytes()
            lock.write_bytes(original.replace(spec["version"].encode(),b"1.2.999",1))
            with self.assertRaisesRegex(ValueError,"package-lock"):
                release.synchronize(root)
            self.assertNotEqual(lock.read_bytes(),original)
            release.synchronize(root,write=True)
            self.assertEqual(lock.read_bytes(),original)
            with zipfile.ZipFile(root/"app.jar","w") as jar:
                jar.writestr("META-INF/maven/org.openats/openats-server/pom.properties","version=1.2.999\n")
            (root/"openats-release.json").write_text(json.dumps(spec))
            with self.assertRaisesRegex(ValueError,"Server build"):
                release.verify_build(root/"app.jar",root,root)
            (root/"openats-release.json").write_text("{}")
            with self.assertRaisesRegex(ValueError,"Web build"):
                release.verify_build(root/"app.jar",root,root)


if __name__=="__main__":
    unittest.main()
