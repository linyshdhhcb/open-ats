"""Run both hiring branches in a compiled Web release against the isolated MVC fixture."""
from pathlib import Path
import os
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[2]


def exercise(package):
    if not __debug__:
        raise RuntimeError("Run with assertions enabled")
    if not (package / "web/index.html").is_file() or not (package / "baseline.sql").is_file():
        raise ValueError("Expected a compiled offline package")
    env = {name: value for name, value in os.environ.items()
           if not name.upper().startswith(("PG", "REDIS_", "OPENATS_", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "SPRING_"))}
    env["JAVA_TOOL_OPTIONS"] = "-XX:ActiveProcessorCount=2 -Xmx1024m"
    evidence = ROOT / ".runtime/v06-live-e2e/staff-evidence"
    evidence.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="run-", dir=evidence.parent) as temp:
        work = Path(temp)
        server = work / "server"
        shutil.copytree(ROOT / "server/src", server / "src")
        shutil.copy2(ROOT / "server/pom.xml", server)
        (work / "database").mkdir()
        shutil.copy2(package / "baseline.sql", work / "database/baseline.sql")
        (work / "scripts/offline").mkdir(parents=True)
        shutil.copy2(ROOT / "scripts/offline/verify_recruitment.py", work / "scripts/offline")
        (work / "settings.xml").write_text("<settings/>", encoding="utf-8")
        with (evidence / "result.txt").open("wb") as log:
            result = subprocess.run([shutil.which("mvn") or "mvn", "-o", "-gs", "../settings.xml", "-s",
                                     "../settings.xml", "-Dtest=OfflineRecruitmentIT", "-Dopenats.web="+str(package / "web"),
                                     "test"], cwd=server, env=env, stdout=log, stderr=subprocess.STDOUT)
        captures = server / "target/offline-evidence"
        if captures.is_dir():
            for capture in captures.glob("*.png"):
                shutil.copy2(capture, evidence)
        return result.returncode


if __name__ == "__main__":
    sys.exit(exercise(Path(sys.argv[1]).resolve(strict=True)))
