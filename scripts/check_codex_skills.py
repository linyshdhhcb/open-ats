"""Optional local Codex discovery smoke test. No model turn, plugin installation or sign-in."""
import json
from pathlib import Path
import shutil
import subprocess
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
from agent_workflow import ROOT, SKILLS, validate


def check():
    validate(ROOT)
    executable = shutil.which("codex")
    if not executable:
        raise RuntimeError("Codex CLI unavailable")
    directories = [ROOT, ROOT / "server", ROOT / "web"]
    requests = [
        dict(id=1, method="initialize", params=dict(clientInfo=dict(name="openats_verify", version="1"))),
        dict(method="initialized"),
        dict(id=2, method="skills/list", params=dict(cwds=list(map(str, directories)), forceReload=True)),
    ]
    with subprocess.Popen([executable, "app-server"], cwd=ROOT, stdin=subprocess.PIPE,
                          stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
                          text=True, encoding="utf8") as process:
        from threading import Timer
        timer = Timer(45, process.kill)
        timer.start()
        try:
            for request in requests:
                process.stdin.write(json.dumps(request) + "\n")
                process.stdin.flush()
                if "id" not in request:
                    continue
                for line in process.stdout:
                    reply = json.loads(line)
                    if reply.get("id") == request["id"]:
                        if "result" not in reply:
                            raise RuntimeError("Codex rejected " + request["method"])
                        break
                else:
                    raise RuntimeError("No response from Codex")
        finally:
            timer.cancel()
            process.terminate()
    for directory in directories:
        row, = [r for r in reply["result"]["data"] if Path(r["cwd"]).resolve() == directory]
        for suffix in SKILLS:
            name = "openats-" + suffix
            expected = ROOT / ".agents/skills" / name / "SKILL.md"
            paths = [Path(s["path"]).resolve() for s in row["skills"] if s["name"] == name and s["enabled"]]
            if paths != [expected]:
                raise RuntimeError("Missing, disabled or shadowed skill: " + name)
        print(directory.name, len(SKILLS), "repository skills enabled")


if __name__ == "__main__":
    try:
        check()
    except (RuntimeError, OSError, ValueError, KeyError) as error:
        print("INCOMPLETE", error, file=sys.stderr)
        sys.exit(2)
