"""Advisory review of local source changes against a Git commit. Only missing evidence fails the command."""
import argparse
import ast
from collections import defaultdict, deque
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import re
import subprocess
import sys
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[1]
CODE = {".py", ".java", ".js", ".mjs", ".cjs", ".ts", ".vue", ".sql"}
SIZE_LIMIT = 2 * 1024 * 1024
LINE_LIMIT, WINDOW, BRANCH_LIMIT, BLOCK = 500, 40, 18, 8
BRANCH = re.compile(r"\b(?:if|elif|else|case|catch|except|for|while|when)\b|&&|\|\|", re.I)
IMPORT = re.compile(r"""^\s*(?:package\s|(?:from|import)\s|export\s+type\s)""")
LITERAL = re.compile(r"""'(?:\\.|[^'\\])*'|"(?:\\.|[^"\\])*"|\x60(?:\\.|[^\x60\\])*\x60""")
ORIGIN = "server/src/main/java/org/openats/modules/recruiting/constant/RecruitingCatalog.java"


def git(root, *args, data=None):
    proc = subprocess.run(["git", "--no-optional-locks", "-C", root, *args], input=data,
                          capture_output=True, timeout=120)
    if proc.returncode:
        if args[0] == "rev-parse":
            raise ValueError("Git baseline unavailable. Check the commit and fetch depth.")
        raise ValueError(f"Git {args[0]} failed. No complete comparison is available.")
    return proc.stdout


def names(raw):
    return [name.decode("utf-8") for name in raw.split(b"\0") if name]


def changes(raw):
    fields = iter(names(raw))
    result = {}
    for status in fields:
        first = next(fields)
        if status[0] in "RC":
            result[next(fields)] = first if status[0] == "R" else None
        else:
            result[first] = None if status[0] == "A" else first
    return result


def kind(name):
    path = PurePosixPath(name)
    if path.is_absolute() or ".." in path.parts or "\n" in name or "\r" in name:
        return "excluded"
    if any(part.startswith(".") or part in {"node_modules", "dist", "target", "vendor"}
           for part in path.parts):
        return "excluded"
    if name == ORIGIN or ".generated." in name or path.name == "package-lock.json":
        return "generated"
    if path.name in {"package.json", "pom.xml"} or re.fullmatch(r"requirements(?:-[\w-]+)?\.txt", path.name):
        return "manifest"
    return "code" if path.suffix in CODE else "excluded"


def read_local(root, name):
    file = root / name
    if not file.exists():
        return ""
    if file.is_symlink() or not file.resolve().is_relative_to(root) or not file.is_file():
        raise ValueError("Not a local source file: " + name)
    if file.stat().st_size > SIZE_LIMIT:
        raise ValueError("Source exceeds 2 MiB: " + name)
    return file.read_text(encoding="utf-8-sig")


def blobs(root, revisions):
    """Read all requested tracked blobs in one Git process. No checkout, filters or history writes."""
    if not revisions:
        return {}
    stream = io.BytesIO(git(root, "cat-file", "--batch", data="".join(x + "\n" for x in revisions).encode()))
    result = {}
    for spec in revisions:
        header = stream.readline().split()
        if len(header) != 3 or header[1] != b"blob":
            raise ValueError("Missing source blob: " + spec)
        length = int(header[2])
        if length > SIZE_LIMIT:
            raise ValueError("Historical source exceeds 2 MiB: " + spec)
        content = stream.read(length)
        if len(content) != length or stream.read(1) != b"\n":
            raise ValueError("Incomplete source blob: " + spec)
        result[spec] = content.decode("utf-8-sig")
    return result


def declared_dependencies(name, text):
    """Compare direct declarations only. Never include registry URLs or raw version values in reports."""
    if not text:
        return {}
    if name.endswith("package.json"):
        package = json.loads(text)
        return {f"{scope}/{dep}": version
                for scope in ("dependencies", "devDependencies", "optionalDependencies", "peerDependencies")
                for dep, version in package.get(scope, {}).items()}
    if name.endswith("pom.xml"):
        if "<!DOCTYPE" in text or "<!ENTITY" in text:
            raise ValueError("Unsupported XML declaration")
        document = ElementTree.fromstring(text)
        properties = {item.tag.split("}")[-1]: item.text for item in document.findall("./{*}properties/*")}
        result = {}
        for item in document.findall(".//{*}dependency"):
            key = f"{item.findtext('{*}groupId')}:{item.findtext('{*}artifactId')}"
            version = item.findtext("{*}version") or ""
            match = re.fullmatch(r"\$\{([\w.-]+)\}", version)
            result[key] = (properties.get(match[1], version) if match else version, item.findtext("{*}scope"))
        return result
    return dict(re.findall(r"^([A-Za-z][A-Za-z0-9_.-]*)([^\r\n]*)", text, re.M))


def dependencies(name, text):
    if not text:
        return set()
    if kind(name) == "manifest":
        return set(declared_dependencies(name, text))
    if name.endswith(".java"):
        return set(re.findall(r"^\s*import\s+(?:static\s+)?([\w.]+)\.[\w*]+;", text, re.M))
    if name.endswith(".py"):
        try:
            nodes = list(ast.walk(ast.parse(text)))
        except SyntaxError:
            # Partially edited files can still surface simple import changes.
            return set(re.findall(r"^\s*(?:from|import)\s+([\w.]+)", text, re.M))
        return ({item.name for node in nodes if isinstance(node, ast.Import) for item in node.names} |
                {"."*node.level + (node.module or "") for node in nodes if isinstance(node, ast.ImportFrom)})
    return set(re.findall(r"""(?:\bfrom\s+|\bimport\s*\(?\s*)['"]([^'"\s]+)['"]""", text))


def metrics(text):
    """Count branch tokens over a moving source window. This is not a cyclomatic complexity score."""
    lines = text.splitlines()
    scores = deque(maxlen=WINDOW)
    peak = position = 0
    blocks = {}
    block = deque(maxlen=BLOCK)
    for index, raw in enumerate(lines, start=1):
        line = " ".join(raw.split())
        comment = line.startswith(("#", "//", "*", "/*", "--", "<!--"))
        scores.append(0 if comment else len(BRANCH.findall(LITERAL.sub("", line))))
        if sum(scores) > peak:
            peak, position = sum(scores), max(1, index - WINDOW + 1)
        if comment or len(line) < 6 or IMPORT.match(line):
            continue
        block.append((index, line))
        if len(block) == BLOCK:
            body = [part for _, part in block]
            if len(set(body)) < 4 or sum(map(len, body)) < 140:
                continue
            key = hashlib.sha256("\n".join(body).encode()).digest()
            blocks.setdefault(key, []).append(block[0][0])
    return len(lines), peak, position, blocks


def category(before, after, threshold):
    if after < threshold:
        return "resolved" if before >= threshold else None
    return "existing" if before >= threshold else "introduced"


def assess(pairs, references=()):
    """Compare each touched source and only its matching blocks against unchanged references."""
    hints, imports = [], []
    old, new = defaultdict(list), defaultdict(list)
    for path, (before, after) in pairs.items():
        if kind(path) == "manifest":
            old_deps, new_deps = declared_dependencies(path, before), declared_dependencies(path, after)
            a, b = set(old_deps), set(new_deps)
            updated = sorted(key for key in a & b if old_deps[key] != new_deps[key])
        else:
            a, b = dependencies(path, before), dependencies(path, after)
            updated = []
        if a != b or updated:
            imports.append({"file": path, "added": sorted(b - a), "removed": sorted(a - b), "updated": updated})
        if kind(path) != "code":
            continue
        prior, current = metrics(before), metrics(after)
        for index, label, threshold in [(0, "lines", LINE_LIMIT), (1, "branches/40 lines", BRANCH_LIMIT)]:
            status = category(prior[index], current[index], threshold)
            if status:
                hints.append({"status": status, "metric": label, "file": path, "before": prior[index],
                              "after": current[index], "line": (prior[2] if status == "resolved" else current[2]) if index else 1})
        for target, values in ((old, prior[3]), (new, current[3])):
            for key, positions in values.items():
                target[key].extend((path, n) for n in positions)
    candidates = set(old) | set(new)
    if candidates:
        for path, text in references:
            for key, positions in metrics(text)[3].items():
                if key in candidates:
                    for target in (old, new):
                        target[key].extend((path, n) for n in positions)
    hints.extend(duplicate_hints(old, new, pairs))
    return {"hints": hints, "dependencies": imports}


def duplicate_hints(old, new, pairs):
    """Report a representative copied region per file pair, not every overlapping window."""
    seen = set()
    for key in dict.fromkeys([*old, *new]):
        previous, current = old[key], new[key]
        if max(len(previous), len(current)) < 2:
            continue
        if len(current) > len(previous):
            status = "introduced"
        elif len(current) < 2:
            status = "resolved"
        else:
            status = "existing"
        places = previous if status == "resolved" else current
        for pos, (file, line) in enumerate(places):
            if file not in pairs:
                continue
            other, at = places[1 if pos == 0 else 0]
            marker = (status, *sorted((file, other)))
            if marker not in seen:
                seen.add(marker)
                yield {"status": status, "metric": "duplicate block", "file": file, "line": line,
                       "other": other, "otherLine": at}


def review(root, base):
    root = root.resolve()
    commit = git(root, "rev-parse", "--verify", "--end-of-options", (base or "HEAD") + "^{commit}").decode().strip()
    flags = ("--no-ext-diff", "--no-textconv", "--name-status", "--find-renames", "-z")
    net = changes(git(root, "diff", *flags, commit, "--"))
    staged = changes(git(root, "diff", "--cached", *flags, "HEAD", "--"))
    working = changes(git(root, "diff", *flags, "--"))
    extra = names(git(root, "ls-files", "--others", "--exclude-standard", "-z"))
    for path in extra:
        net.setdefault(path, None)
    tracked = names(git(root, "ls-files", "-z"))
    changed = set(net) | set(staged) | set(working)
    active = {path: old for path, old in net.items() if kind(path) in {"code", "manifest"}}
    originals = {name: f"{commit}:{prior}" for name, prior in active.items() if prior and kind(prior) in {"code", "manifest"}}
    previous = blobs(root, list(originals.values()))
    pairs = {name: (previous.get(originals.get(name), ""), read_local(root, name)) for name in sorted(active)}
    references = ((name, read_local(root, name)) for name in tracked if name not in changed and kind(name) == "code")
    summary = {"base": commit, "staged": len(staged), "unstaged": len(working), "untracked": len(extra),
               "net": len(net), "reviewed": len(active),
               "generated": sorted(path for path in changed if kind(path) == "generated"),
               "excluded": sum(kind(path) == "excluded" for path in changed)}
    summary.update(assess(pairs, references))
    # The index can differ from both HEAD and the working copy. Surface that version independently.
    overlap = {p: prev for p, prev in staged.items() if p in working and kind(p) in {"code", "manifest"}}
    if overlap:
        specs = [f"HEAD:{prev}" for prev in overlap.values() if prev and kind(prev) in {"code", "manifest"}]
        specs += [":" + path for path in overlap if path in tracked]
        index = blobs(root, specs)
        summary["indexOnly"] = assess({p: (index.get(f"HEAD:{prev}", ""), index.get(":" + p, ""))
                                        for p, prev in overlap.items()})
    return summary


def report(result):
    print("Maintenance hints (advisory)", result["base"][:12])
    print(" ".join(f"{key}={result[key]}" for key in ("staged", "unstaged", "untracked", "net", "reviewed", "excluded")))
    print("Generated (excluded from metrics):", ", ".join(result["generated"]) or "none")
    for title, section in (("Worktree", result), ("Overlapping staged content", result.get("indexOnly"))):
        if not section:
            continue
        print(title, f"· {LINE_LIMIT} lines, {BRANCH_LIMIT} branch tokens per {WINDOW} lines, {BLOCK} repeated source lines")
        for status in ("introduced", "existing", "resolved"):
            rows = [item for item in section["hints"] if item["status"] == status]
            print(status, len(rows))
            for item in rows[:12]:
                detail = (f"{item['before']} -> {item['after']}" if "after" in item else
                          f"also {item['other']}:{item['otherLine']}")
                print(f"  {item['file']}:{item['line']} {item['metric']} {detail}")
        print("Dependency/import changes:", len(section["dependencies"]), "(--json for all details)")
        for entry in section["dependencies"][:12]:
            print(" ", entry["file"], "+", entry["added"][:4], "-", entry["removed"][:4], "~", entry["updated"][:4])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", help="Git commit for comparison (default HEAD)")
    parser.add_argument("--json", action="store_true", help="Print the complete machine-readable report")
    args = parser.parse_args()
    try:
        result = review(ROOT, args.base)
    except (OSError, ValueError, ElementTree.ParseError, subprocess.TimeoutExpired) as failure:
        print("INCOMPLETE:", failure, file=sys.stderr)
        return 2
    if args.json:
        print(json.dumps(result, ensure_ascii=False, indent=2))
    else:
        report(result)
    return 0


if __name__ == "__main__":
    sys.exit(main())
