import argparse
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parent))
import agent_tasks as tasks
import feature_map as features
import journey_evidence as media


class MapTest(unittest.TestCase):
    def test_coverage_and_scope(self):
        areas, routes = features.catalog()
        self.assertEqual(routes["/position/add"], "organization")
        self.assertEqual(routes["/application/advance"], "board")
        self.assertEqual(routes["/application/migration/execute"], "flow")
        self.assertEqual(routes["/portal/respond"], "offer")
        result = features.impact(areas, routes, ["web/src/views/interview/interview-list.vue",
            "outside.py"], ["/application/advance"], [])
        self.assertIn("board", result["direct"])
        self.assertIn("interview", result["direct"])
        self.assertIn("screen", result["related"])
        self.assertEqual(result["manualReview"], ["outside.py"])
        self.assertGreaterEqual(features.lessons(), 6)

    def test_isolated_cli(self):
        result = subprocess.check_output([sys.executable, "-I", "-B", "-X", "utf8",
            str(features.ROOT/"scripts/agent_workflow.py"), "bugfix", "--path",
            "web/src/views/interview/interview-list.vue"])
        self.assertIn("interview", json.loads(result)["impact"]["direct"])

    def test_unmapped_and_removed_regression(self):
        with self.assertRaises(ValueError):
            features.match("/offerOther", {"offer": "offer"})
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            shutil.copytree(features.ROOT/"docs/engineering-lessons", root/"docs/engineering-lessons")
            with self.assertRaisesRegex(ValueError, "Missing regression"):
                features.lessons(root)


class TaskTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        self.path = tasks.folder(self.root, "V07-A")
        mock = patch.object(tasks, "revision", return_value="work")
        self.rev = mock.start()
        self.addCleanup(mock.stop)
        self.step("create", 0)
        self.step("start", 1)

    def step(self, action, seq):
        args = argparse.Namespace(action=action, seq=seq, task="V07-A", note="fixture",
                                  mode="Quick", review="self", video=False, dist=None)
        return tasks.execute(args, self.root)

    def verified(self):
        with patch.object(tasks, "gate", return_value=dict.fromkeys(tasks.flow.QUICK, "PASS")):
            return self.step("verify", 2)

    def test_new_process_recovers_interrupted_verification(self):
        script = """
import os, sys
from pathlib import Path
from argparse import Namespace
sys.path.insert(0, sys.argv[1])
import agent_tasks as tasks
tasks.revision = lambda root: "work"
tasks.gate = lambda *args: os._exit(77)
args = Namespace(task="V07-A", action=sys.argv[3], note="test", seq=2, dist=None, video=False)
data = tasks.execute(args, Path(sys.argv[2]))
print(data["state"], data["seq"], data["handoff"])
"""
        cmd = [sys.executable, "-I", "-B", "-c", script, str(tasks.ROOT / "scripts"), str(self.root)]
        self.assertEqual(subprocess.run([*cmd, "verify"]).returncode, 77)
        self.assertEqual(subprocess.check_output([*cmd, "resume"]).strip(), b"verifying 3 fixture")
        with self.assertRaises(ValueError):
            self.step("complete", 3)
        self.assertEqual(self.step("rework", 3)["state"], "developing")

    def test_interrupted_writer(self):
        before = tasks.latest(self.path)
        tasks.save(self.path, before, "verifying", "verifier", "interrupted")
        with self.assertRaises(FileExistsError):
            tasks.save(self.path, before, "done", "other", "stale")
        self.assertEqual(self.step("resume", None)["state"], "verifying")
        self.assertEqual(self.step("rework", 3)["state"], "developing")

    def test_gate_failure(self):
        with patch.object(tasks, "gate", return_value={}):
            with self.assertRaises(ValueError):
                self.step("verify", 2)
        self.assertEqual(self.step("resume", None)["state"], "failed")

    def test_changed_sources(self):
        self.verified()
        self.rev.return_value = "another"
        with self.assertRaisesRegex(ValueError, "Source changed"):
            self.step("approve", 4)
        self.assertIsNone(self.step("rework", 4)["run"])

    def test_roles_and_evidence(self):
        with self.assertRaises(ValueError):
            self.step("complete", 2)
        record = self.verified()
        self.assertEqual(record["actor"], "verifier")
        self.assertEqual(self.step("approve", 4)["review"], "self")
        self.assertEqual(self.step("complete", 5)["state"], "done")
        (self.path / record["run"] / "result.json").write_text("{}")
        stale = self.step("resume", None)
        self.assertEqual(stale["evidenceStatus"], "STALE")
        self.assertEqual(stale["next"], "rework")
        reopened = self.step("rework", 6)
        for key in ("reviewNote", "review", "run", "digest", "handoff", "verifyNote"):
            self.assertIsNone(reopened[key])

    def test_rejection_and_stale_sequence(self):
        self.verified()
        self.assertIsNone(self.step("reject", 4)["digest"])
        with self.assertRaises(ValueError):
            self.step("approve", 4)

    def test_paths_and_capture(self):
        with self.assertRaises(ValueError):
            tasks.folder(self.root, "../other")
        report = dict(kind="synthetic-http", video=False, files={})
        for name in media.CASES:
            file = self.root / (name + ".png")
            file.write_bytes(b"synthetic")
            report["files"][file.name] = media.digest(file)
        media.verify(self.root, report)
        file.write_bytes(b"changed")
        with self.assertRaisesRegex(ValueError, "Changed evidence"):
            media.verify(self.root, report)


if __name__ == "__main__":
    unittest.main()
