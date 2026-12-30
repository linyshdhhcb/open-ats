"""Check decision boundaries and actual Git discovery in a disposable repository."""
import shutil
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parent))
import agent_workflow as flow


class WorkflowTests(unittest.TestCase):
    def test_repository(self):
        flow.validate(flow.ROOT)
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            shutil.copytree(flow.ROOT / ".agents", root / ".agents")
            with self.assertRaisesRegex(ValueError, "Invalid skill link"):
                flow.validate(root)

    def test_local_links(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "AGENTS.md"
            (root / "views").mkdir()
            (root / "rules.md").write_text("# 1. 开发规则\n~~~\n# Example\n~~~\n", encoding="utf8")
            source.write_text("[ok](rules.md#1-开发规则) [web](https://example.invalid)\n"
                              "```\n[example](missing.md)\n```", encoding="utf8")
            self.assertEqual(flow.local_links(root, source), {root / "rules.md"})
            source.write_text("[directory](views/)", encoding="utf8")
            self.assertEqual(flow.local_links(root, source), {root / "views"})
            for target in ("rules.md#removed", "rules.md#example", "missing.md", "../outside", "Rules.md"):
                with self.subTest(target=target):
                    source.write_text("text\n[broken](" + target + ")", encoding="utf8")
                    with self.assertRaisesRegex(ValueError, "AGENTS.md:2"):
                        flow.local_links(root, source)

    def test_docs(self):
        self.assertEqual(flow.plan("docs", ["docs/STATUS.md"])["modes"], [])
        self.assertTrue(flow.plan("docs", ["server/src/main/App.java"])["manualScopeCheck"])

    def test_readonly(self):
        for task in ("review", "design"):
            result = flow.plan(task, ["database/baseline.sql", "web/src"])
            self.assertTrue(result["readOnly"])
            self.assertEqual(result["modes"], [])
            self.assertNotIn("openats-delivery", result["skills"])
            self.assertNotIn("openats-database", result["skills"])

    def test_feature(self):
        result = flow.plan("feature", ["database/baseline.sql", "web/src", "server/src"])
        self.assertEqual(result["skills"], ["openats-" + s for s in
            ("architect", "feature", "database", "review", "verification", "browser-test")])
        self.assertEqual(result["modes"], ["Full"])

    def test_scoped_change(self):
        self.assertEqual(flow.plan("refactor", ["server/src"])["modes"], ["Quick", "Backend"])
        self.assertEqual(flow.plan("bugfix", ["web/src"])["modes"], ["Quick", "Integration"])
        self.assertEqual(flow.plan("verify", ["web/src/api/file.ts"])["modes"], ["Full"])
        self.assertEqual(flow.plan("deliver", ["release.json"])["skills"][-1], "openats-delivery")
        self.assertTrue(flow.plan("verify", ["new-tool/code"])["manualScopeCheck"])

    def test_git_paths(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            def git(*cmd):
                subprocess.run(["git", "-C", tmp, *cmd], capture_output=True, check=True)
            git("init")
            (root / "server").mkdir()
            path = root / "server/base"
            path.write_text("initial")
            git("add", ".")
            git("-c", "user.name=Fixture", "-c", "user.email=test@example.invalid",
                "-c", "commit.gpgsign=false", "-c", "core.hooksPath=disabled", "commit", "-m", "base")
            path.unlink()
            git("add", "-u")
            (root / "web").mkdir()
            (root / "web/新 文件").touch()
            self.assertEqual(flow.changed(root, "HEAD"), ["server/base", "web/新 文件"])
            with self.assertRaises(subprocess.CalledProcessError):
                flow.changed(root, "missing-ref")

    def test_fail_closed(self):
        for mode, keys in flow.GATES.items():
            report = dict.fromkeys(keys, "PASS")
            self.assertEqual(flow.evidence(mode, report, 0)["exitCode"], 0)
            self.assertEqual(flow.evidence(mode, report, 1)["exitCode"], 1)
            self.assertEqual(flow.evidence(mode, report, 2)["exitCode"], 2)
            key = sorted(report)[0]
            for status in ("INCOMPLETE", "NOT_RUN", "SKIPPED", "unknown"):
                report[key] = status
                self.assertEqual(flow.evidence(mode, report, 0)["exitCode"], 2)
            report[key] = "FAIL"
            self.assertEqual(flow.evidence(mode, report, 0)["exitCode"], 1)
            del report[key]
            self.assertEqual(flow.evidence(mode, report, 0)["missing"], [key])


if __name__ == "__main__":
    unittest.main()
