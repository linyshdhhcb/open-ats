"""Plan OpenATS work without executing the suggested actions. Validate local gate evidence."""
import argparse
import json
import re
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
INTENTS = ("docs", "design", "review", "feature", "bugfix", "refactor", "verify", "deliver")
SKILLS = "workflow architect feature bugfix review database verification browser-test refactor delivery".split()
QUICK = set("Release Recruiting Contracts Inventory ToolTests Maintenance Bootstrap Installer Types Web".split())
BROWSER = set(("PostgreSQL Continuity Baseline WebInstall Build Entrypoints Website Forms Access "
               "Build-privacy Build-talent Build-data Panel-migration Panel-privacy Panel-data "
               "Offer Staff Login Preview Demo Candidate").split())
GATES = {"Quick": QUICK, "Backend": {"Maven"}, "Integration": BROWSER | {"Jar"},
         "Full": QUICK | BROWSER | {"Maven"}}


def changed(root, base):
    def git(*args):
        return subprocess.check_output(["git", "-C", str(root), *args], stderr=subprocess.PIPE, timeout=60)
    rev = git("rev-parse", "--verify", "--end-of-options", base + "^{commit}").decode().strip()
    raw = git("diff", "--no-renames", "--name-only", "-z", rev, "--")
    raw += git("ls-files", "--others", "--exclude-standard", "-z")
    return sorted(set(raw.decode("utf8").split("\0")) - {""})


def plan(intent, paths):
    skills, flags = [], set()
    for path in paths:
        path = path.replace("\\", "/").removeprefix("./")
        top = path.split("/")[0]
        if top == "docs" or ("/" not in path and path.endswith(".md")):
            flags.add("docs")
        elif top in {"server", "web", "database"}:
            flags.add(top)
        elif top in {"contracts", "tests"} or path == "release.json" or path.startswith("scripts/offline/"):
            flags.add("shared")
        elif path.startswith(("scripts/preview", "scripts/package_preview", "scripts/verify_")):
            flags.add("shared")
        elif top in {"scripts", ".agents", ".github"}:
            flags.add("tools")
        else:
            flags.add("unknown")
        if path.endswith(".sql"):
            flags.add("database")
        if "/mapper/" in path or "/api/" in path or "authorization" in path:
            flags.add("contract")
    if not flags and intent != "docs":
        flags.add("unknown")
    readonly = intent in ("review", "design")
    if intent == "design" or (intent == "feature" and
            (flags & {"shared", "database", "contract", "unknown"} or {"web", "server"} <= flags)):
        skills.append("architect")
    if intent in ("feature", "bugfix", "refactor"):
        skills.append(intent)
    if "database" in flags and not readonly:
        skills.append("database")
    if intent != "docs" or flags - {"docs"}:
        if intent != "verify":
            skills.append("review")
        if not readonly:
            skills.append("verification")
            if flags & {"web", "shared", "contract"}:
                skills.append("browser-test")
    if intent == "deliver":
        skills.append("delivery")
    modes = []
    if not readonly and "verification" in skills:
        if (intent == "deliver" or flags & {"database", "shared", "contract", "unknown"}
                or {"server", "web"} <= flags):
            modes = ["Full"]
        else:
            modes = ["Quick"]
            if "server" in flags:
                modes.append("Backend")
            if "web" in flags:
                modes.append("Integration")
    return dict(intent=intent, readOnly=readonly, scope=sorted(flags),
                skills=["openats-" + s for s in skills], modes=modes,
                manualScopeCheck="unknown" in flags or (intent == "docs" and bool(flags - {"docs"})))


def evidence(mode, report, code):
    if not isinstance(report, dict):
        raise ValueError("Expected a JSON object")
    missing = sorted(GATES[mode] - report.keys())
    failed = sorted(k for k, v in report.items() if v != "PASS")
    status = 1 if code not in (0, 2) or "FAIL" in report.values() else 2 if missing or failed or code else 0
    return dict(missing=missing, nonPassing=failed, exitCode=status)


def validate(root):
    for key in SKILLS:
        name = "openats-" + key
        folder = root / ".agents/skills" / name
        body = (folder / "SKILL.md").read_text("utf8")
        ui = (folder / "agents/openai.yaml").read_text("utf8")
        if not body.startswith("---\nname: " + name + "\ndescription: ") or "---\n\n# " not in body:
            raise ValueError("Invalid skill metadata: " + name)
        if "$" + name not in ui or ("allow_implicit_invocation: " + str(key == "workflow").lower()) not in ui:
            raise ValueError("Invalid invocation policy: " + name)
        for target in re.findall(r"\]\(([^)]+)\)", body):
            file = (folder / target).resolve()
            if not file.is_relative_to(root.resolve()) or not file.is_file():
                raise ValueError("Invalid skill link: " + target)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("intent", nargs="?", choices=INTENTS)
    parser.add_argument("--path", action="append", default=[])
    parser.add_argument("--changed", action="store_true")
    parser.add_argument("--base")
    parser.add_argument("--summary", type=Path)
    parser.add_argument("--mode", choices=GATES)
    parser.add_argument("--exit-code", type=int)
    args = parser.parse_args()
    validate(ROOT)
    if args.summary or args.mode or args.exit_code is not None:
        if not args.summary or not args.mode or args.exit_code is None or args.intent or args.path or args.changed or args.base:
            parser.error("Evidence requires only --summary, --mode and --exit-code")
        result = evidence(args.mode, json.loads(args.summary.read_text("utf-8-sig")), args.exit_code)
    elif args.intent:
        result = plan(args.intent, args.path + (changed(ROOT, args.base or "HEAD") if args.changed or args.base else []))
    else:
        parser.error("Choose an intent or supply gate evidence")
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return result.get("exitCode", 0)


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError, subprocess.SubprocessError) as error:
        print("INCOMPLETE", error, file=sys.stderr)
        sys.exit(2)
