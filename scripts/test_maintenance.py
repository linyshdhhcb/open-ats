"""Isolated regression checks for maintenance hints; no repository writes or external services."""
import contextlib
from io import StringIO
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parent))
import maintenance as subject


def block():
    return "\n".join(f"  selected[{index}] = values[{index}] + {index};" for index in range(subject.BLOCK)) + "\n"


class MaintenanceTest(unittest.TestCase):
    def test_size_hints_distinguish_preexisting_and_new_findings(self):
        old = "\n" * subject.LINE_LIMIT
        report = subject.assess({"new.java": ("", old), "growing.java": (old, old + "\n"), "gone.java": (old, "")})
        changes = {hint["file"]:hint["status"] for hint in report["hints"]}
        self.assertEqual({"new.java": "introduced", "growing.java": "existing", "gone.java": "resolved"}, changes)

    def test_branch_hints_are_source_local_and_literal_aware(self):
        choices = "\n".join(f"if (condition{n}) return {n};" for n in range(subject.BRANCH_LIMIT))
        text = '\n'.join(['const text = "if else case catch";', '// if else', '# if else'] * 28)
        hints = subject.assess({"one.vue": (text, choices)})["hints"]
        self.assertEqual(1, len(hints))
        self.assertEqual("introduced", hints[0]["status"])
        self.assertEqual(0, hints[0]["before"])
        self.assertEqual(subject.BRANCH_LIMIT, hints[0]["after"])

    def test_repetition_within_changes_and_against_unchanged_code(self):
        before = block()
        pairs = {"current.ts": ("", before), "unchanged.ts": (before, before)}
        copies = subject.assess(pairs)["hints"]
        self.assertEqual(["introduced"], [item["status"] for item in copies])
        self.assertNotIn("selected[", json.dumps(copies))
        self.assertEqual("existing", subject.assess({"one.py": (before*2, before*2)})["hints"][0]["status"])
        self.assertEqual("resolved", subject.assess({"one.py": (before*2, before)})["hints"][0]["status"])
        matches = subject.assess({"one.ts": ("", before)}, [("two.ts", before)])["hints"]
        self.assertEqual("two.ts", matches[0]["other"])

    def test_imports_and_dependencies(self):
        self.assertEqual({"vue"}, subject.dependencies("panel.vue", "import { ref } from 'vue';"))
        self.assertEqual({"sys","json"}, subject.dependencies("example.py", "import sys, json\n"))
        self.assertEqual({"java.time"}, subject.dependencies("A.java", "import java.time.Instant;"))
        self.assertEqual({"org.example:api"}, subject.dependencies("pom.xml",
            "<project><dependency><groupId>org.example</groupId><artifactId>api</artifactId></dependency></project>"))
        self.assertEqual({"dependencies/vue","devDependencies/vite"}, subject.dependencies("web/package.json",
            '{"dependencies":{"vue":"3"},"devDependencies":{"vite":"5"}}'))
        self.assertEqual({"psycopg"},subject.dependencies("requirements.txt","psycopg==3\n"))
        change, = subject.assess({"a.py":("import first", "import last")})["dependencies"]
        self.assertEqual(["first"], change["removed"])
        self.assertEqual(["last"], change["added"])

    def test_version_updates_keep_only_the_package_name(self):
        pairs = {"package.json": ('{"dependencies":{"vue":"3.4"}}', '{"dependencies":{"vue":"3.5"}}'),
                 "requirements.txt": ("sample==1.0", "sample==2.0"),
                 "pom.xml": tuple("<project><properties><dep.version>"+v+"</dep.version></properties>"
                                  "<dependency><groupId>org.example</groupId><artifactId>demo</artifactId>"
                                  "<version>${dep.version}</version></dependency></project>" for v in ("1", "2"))}
        entries = subject.assess(pairs)["dependencies"]
        self.assertEqual([["dependencies/vue"], ["sample"], ["org.example:demo"]], [row["updated"] for row in entries])
        self.assertNotIn("3.5", json.dumps(entries))

    def test_scope_and_renames(self):
        for path in ("web/package-lock.json", "data.generated.json", subject.ORIGIN):
            self.assertEqual("generated",subject.kind(path))
        for path in ("../private.py", ".runtime/sample.vue", ".env.local", "Photo.jpg", "dist/app.js"):
            self.assertEqual("excluded", subject.kind(path))
        self.assertEqual({"server/new name.java":"server/old name.java","test.py":None},
                         subject.changes(b"R095\0server/old name.java\0server/new name.java\0A\0test.py\0"))

    def test_cli_partial_staging_and_untracked_in_one_readonly_run(self):
        original = b"import first\n"
        modified = b"import pending\n"

        def fake_git(root, command, *flags, data=None):
            if command == "rev-parse":
                self.assertIn("HEAD^{commit}", flags)
                return b"a"*40
            if command == "diff":
                return b"M\0a.py\0"
            if command == "ls-files":
                if "--others" in flags:
                    return b"b.py\0generated.generated.json\0"
                return b"a.py\0"
            if command == "cat-file":
                return b"".join(b"a blob %d\n" % len(value) + value + b"\n"
                    for value in (modified if path.startswith(b":") else original for path in data.splitlines()))
            raise AssertionError(command)

        with tempfile.TemporaryDirectory() as tmp, patch.object(subject,"git",side_effect=fake_git):
            root = Path(tmp).resolve()
            (root/"a.py").write_text("import current\n",encoding="utf-8")
            (root/"b.py").write_text("\n" * 800,encoding="utf-8")
            output = StringIO()
            with patch.object(subject,"ROOT",root), patch.object(sys,"argv",["maintenance.py", "--json"]), \
                    contextlib.redirect_stdout(output):
                self.assertEqual(0, subject.main())
            summary = json.loads(output.getvalue())
            self.assertEqual(1,summary["unstaged"])
            self.assertEqual(1,summary["staged"])
            self.assertEqual(2,summary["untracked"])
            self.assertEqual(["generated.generated.json"],summary["generated"])
            self.assertEqual(["pending"],summary["indexOnly"]["dependencies"][0]["added"])
            self.assertEqual(["current"],summary["dependencies"][0]["added"])
            self.assertEqual("introduced",summary["hints"][0]["status"])

    def test_absent_base_is_not_a_clean_result(self):
        error = StringIO()
        with patch.object(subject,"git",side_effect=ValueError("Baseline unavailable")), \
                patch.object(sys,"argv",["maintenance.py","--base","deadbeef"]), contextlib.redirect_stderr(error):
            self.assertEqual(2,subject.main())
        self.assertIn("INCOMPLETE",error.getvalue())


if __name__ == "__main__":
    unittest.main()
