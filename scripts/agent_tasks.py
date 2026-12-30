"""Local checkpoint journal. Each CLI invocation reopens the last committed step."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parent))
import agent_workflow as flow
import journey_evidence as journeys

ROOT = flow.ROOT
STEPS = {"start": ("planned",), "checkpoint": ("developing",),
         "verify": ("developing",), "reject": ("review",), "approve": ("review",),
         "complete": ("approved",), "rework": ("verifying", "review", "approved", "done", "failed")}


def revision(root):
    head = subprocess.check_output(["git", "-C", root, "rev-parse", "HEAD"], text=True).strip()
    changes = {}
    for name in flow.changed(root, head):
        file = root / name
        if not file.resolve().is_relative_to(root) or file.is_symlink() or file.is_dir():
            raise ValueError("Inspect unsupported working tree entry")
        changes[name] = journeys.digest(file) if file.exists() else None
    return head + ":" + hashlib.sha256(json.dumps(changes, sort_keys=True).encode()).hexdigest()


def folder(root, task):
    if not re.fullmatch("[A-Z][A-Z0-9-]{1,47}", task):
        raise ValueError("Use a task ID such as V07-T01")
    path = root / ".runtime" / "tasks" / task
    if path.resolve() != path or task in {"CON", "PRN", "AUX", "NUL"}:
        raise ValueError("Invalid task location")
    return path


def latest(path):
    records = sorted(path.glob("*.json"))
    if not records:
        return {"seq": 0, "state": "new"}
    for i, file in enumerate(records, 1):
        if file.name != f"{i:08}.json" or file.is_symlink():
            raise ValueError("Broken checkpoint sequence")
    data = json.loads(records[-1].read_text("utf8"))
    if data["seq"] != len(records):
        raise ValueError("Checkpoint mismatch")
    return data


def save(path, previous, state, actor, note, **updates):
    seq = previous["seq"] + 1
    data = dict(previous, state=state, seq=seq, actor=actor, note=note,
                time=datetime.now(timezone.utc).isoformat(), **updates)
    path.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=path, delete=False, mode="w", encoding="utf8") as stream:
        json.dump(data, stream, ensure_ascii=False, indent=2)
        stream.flush()
        os.fsync(stream.fileno())
    try:
        # Publish only complete files. A competing writer cannot overwrite this sequence.
        os.link(stream.name, path / f"{seq:08}.json")
    finally:
        Path(stream.name).unlink()
    return data


def check(path, data, current):
    if current != data["revision"]:
        raise ValueError("Source changed, use rework")
    run = data["run"]
    if not re.fullmatch("[a-f0-9]{32}", run):
        raise ValueError("Bad evidence handle")
    directory = path / run
    report = directory / "result.json"
    if report.resolve() != report or journeys.digest(report) != data["digest"]:
        raise ValueError("Evidence changed, use rework")
    result = json.loads(report.read_text("utf8"))
    if result["revision"] != current or result["mode"] != data["mode"]:
        raise ValueError("Evidence source mismatch")
    if data["mode"] == "Browser":
        journeys.verify(directory, result["report"])
    elif flow.evidence(data["mode"], result["report"], result["code"])["exitCode"]:
        raise ValueError("Gate incomplete")


def gate(mode, root):
    proc = subprocess.run(["pwsh", "-NoProfile", "-File", "scripts/check-regression.ps1", "-Mode", mode],
                          cwd=root, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    match = re.search(r"(?m)^Isolated build directory (.+)$", proc.stdout.decode("utf8", "replace"))
    if not match:
        raise ValueError("No summary directory")
    source = Path(match[1].strip()).resolve()
    if source.parent != Path(tempfile.gettempdir()).resolve() or not source.name.startswith("ats-tests-"):
        raise ValueError("Unexpected evidence directory")
    print("Regression evidence directory", source, file=sys.stderr, flush=True)
    if proc.returncode:
        raise ValueError(f"Gate exited {proc.returncode}, inspect the isolated regression logs")
    report = json.loads((source/"summary.json").read_text("utf-8-sig"))
    if flow.evidence(mode, report, proc.returncode)["exitCode"]:
        raise ValueError("Gate incomplete")
    return report


def execute(args, root=ROOT):
    path = folder(root, args.task)
    data = latest(path)
    action = args.action
    if action == "resume":
        if not data["seq"]:
            raise ValueError("Unknown task")
        if data["state"] in {"review", "approved", "done"}:
            try:
                check(path, data, revision(root))
            except (OSError, KeyError, ValueError) as error:
                return dict(data, evidenceStatus="STALE", reason=str(error), next="rework")
            return dict(data, evidenceStatus="VALID")
        return data
    if not args.note or not args.note.strip() or len(args.note) > 500:
        raise ValueError("Provide a short, non-sensitive --note")
    if action == "create":
        if data["seq"]:
            raise ValueError("Task already exists")
        return save(path, data, "planned", "planner", args.note, goal=args.note, mode=args.mode)
    if not data["seq"] or args.seq != data["seq"] or data["state"] not in STEPS[action]:
        raise ValueError("Unexpected state or stale --seq, resume first")
    if action in {"start", "checkpoint", "rework"}:
        return save(path, data, "developing", "developer", args.note, digest=None, run=None, review=None,
                    revision=None, reviewNote=None, handoff=None, verifyNote=None)
    if action == "reject":
        return save(path, data, "developing", "reviewer", args.note, digest=None, run=None, review=None,
                    revision=None, reviewNote=None, handoff=None, verifyNote=None)
    current = revision(root)
    if action in {"approve", "complete"}:
        check(path, data, current)
        if action == "approve":
            return save(path, data, "approved", "reviewer", args.note, review=args.review, reviewNote=args.note)
        return save(path, data, "done", "coordinator", args.note)
    run = uuid.uuid4().hex
    mode = data["mode"]
    if mode != "Browser" and (args.video or args.dist is not None):
        raise ValueError("Browser capture options require a Browser task")
    if mode not in {*flow.GATES, "Browser"}:
        raise ValueError("Unknown mode")
    data = save(path, data, "verifying", "verifier", args.note, run=run, revision=current,
                handoff=data["note"], verifyNote=args.note)
    directory = path / run
    try:
        directory.mkdir()
        result = journeys.record(args.dist or root/"web/dist", directory, args.video) if mode == "Browser" else gate(mode, root)
        report = directory / "result.json"
        report.write_text(json.dumps(dict(mode=mode, revision=current, code=0, report=result), indent=2), "utf8")
        data["digest"] = journeys.digest(report)
        check(path, data, revision(root))
    except Exception as failure:
        save(path, data, "failed", "verifier", type(failure).__name__)
        raise
    return save(path, data, "review", "verifier", "Review the recorded evidence")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["create", "resume", *STEPS])
    parser.add_argument("task")
    parser.add_argument("--seq", type=int)
    parser.add_argument("--note")
    parser.add_argument("--mode", choices=[*flow.GATES, "Browser"])
    parser.add_argument("--review", choices=["self", "independent"], default="self")
    parser.add_argument("--dist", type=Path, default=None)
    parser.add_argument("--video", action="store_true")
    args = parser.parse_args()
    if args.mode is not None and args.action != "create":
        parser.error("Set --mode at creation only")
    if args.action == "create" and args.mode is None:
        parser.error("Select an explicit --mode for the task")
    data = execute(args)
    print(json.dumps(data, ensure_ascii=False, indent=2))
    if data.get("evidenceStatus") == "STALE":
        sys.exit(2)


if __name__ == "__main__":
    try:
        main()
    except (ValueError, OSError, KeyError, subprocess.SubprocessError) as error:
        print("INCOMPLETE", error, file=sys.stderr)
        sys.exit(2)
