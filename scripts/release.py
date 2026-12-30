"""Synchronize front-end, Maven and standalone metadata with the reviewed release plan."""
import argparse
import json
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def plan(root=ROOT):
    value = json.loads((root / "release.json").read_text(encoding="utf8"))
    if (set(value) != {"version", "schema"} or not re.fullmatch(r"\d+\.\d+\.\d+",value["version"])
            or type(value["schema"]) is not int or value["schema"] < 1):
        raise ValueError("Invalid release.json")
    return value


def synchronize(root=ROOT, *, write=False):
    spec = plan(root)
    version, schema = spec["version"], spec["schema"]
    pending = {}
    # Preserve formatting and CRLF. Never rewrite dependency versions or a DB schema fingerprint.
    def update(name, changes):
        file = root / name
        original = value = file.read_bytes().decode("utf-8")
        for pattern, expected, replacement in changes:
            value, actual = re.subn(pattern, replacement, value, flags=re.MULTILINE)
            if expected != actual:
                raise ValueError(f"Review {name}: unexpected metadata layout")
        if value != original:
            pending[name] = value
    update("server/pom.xml", [(r"(?<=\n    <version>)[^<]+(?=</version>)",1,version)])
    update("web/package.json", [(r'(?<=^  "version": ")[^"]+',1,version)])
    update("web/package-lock.json", [
        (r'(?<=^  "version": ")[^"]+',1,version),
        (r'("": \{\s+"name": "openats-web",\s+"version": ")[^"]+',1,r"\g<1>"+version)])
    update("scripts/offline/install.py", [
        (r'^VERSION = "[^"]+"',1,f'VERSION = "{version}"'),
        (r"^SCHEMA = \d+",1,f"SCHEMA = {schema}")])
    database = (root / "database/continuity.py").read_text(encoding="utf8")
    if not re.search(rf"^SCHEMA = {schema}$",database,re.M):
        raise ValueError("Schema change requires reviewed SQL, inventory and continuity contract")
    if write:
        for name, data in pending.items():
            (root / name).write_bytes(data.encode("utf-8"))
    elif pending:
        raise ValueError("Release drift in "+", ".join(pending)+". Run scripts/release.py --write")
    return spec


def verify_build(jar, dist, root=ROOT):
    spec = synchronize(root)
    web = json.loads((dist / "openats-release.json").read_text(encoding="utf8"))
    if web != spec:
        raise ValueError("Web build does not match release.json")
    with zipfile.ZipFile(jar) as archive:
        props = archive.read("META-INF/maven/org.openats/openats-server/pom.properties").decode("utf8")
        if "version="+spec["version"] not in props.splitlines():
            raise ValueError("Server build does not match release.json")
    return spec


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write",action="store_true",help="sync version metadata only")
    args = parser.parse_args()
    print(synchronize(write=args.write))
