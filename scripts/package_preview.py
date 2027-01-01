"""Assemble and smoke test the local preview from an explicit file list."""
import hashlib
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))
from release import verify_build
OUT = ROOT / ".runtime"


def digest(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def package():
    release = verify_build(ROOT/"server/target/openats-server.jar", ROOT/"web/dist")
    name = f"OpenATS-{release['version']}-preview.zip"
    files = [
        "release.json", "LICENSE", "README.md", "THIRD-PARTY-NOTICES.txt", "server/target/openats-server.jar",
        "database/baseline.sql", "database/migrations/057_team.sql", "database/migrations/058_guest.sql", "database/migrations/059_self_service.sql", "database/create_local_admin.py", "database/verify_postgres.py",
        "database/current.py", "database/inventory.py", "database/inventory.csv", "database/continuity.py",
        "database/preview_demo_data.py", "database/README.md", "database/requirements.txt", "scripts/preview.py",
        "database/requirements-continuity.txt", "docs/guides/preview-demo.md", "docs/guides/preview-deployment.md",
        "docs/STATUS.md", "docs/guides/local-development.md",
        *[item.relative_to(ROOT).as_posix() for item in sorted(ROOT.glob("docs/versions/v0.7/*.md"))],
        *[item.relative_to(ROOT).as_posix() for item in sorted(ROOT.glob("docs/versions/v0.8/*.md"))],
        *[item.relative_to(ROOT).as_posix() for item in sorted(ROOT.glob("docs/versions/v0.9/*.md"))],
    ]
    for path in sorted(ROOT.glob("web/dist/**/*")):
        if path.is_file():
            if (path.is_symlink() or not path.resolve().is_relative_to(ROOT) or path.suffix in {".map", ".log"}
                    or any(part.startswith(".") for part in path.relative_to(ROOT).parts)):
                raise ValueError(path)
            files.append(path.relative_to(ROOT).as_posix())
    OUT.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        archive = Path(tmp) / name
        extracted = Path(tmp) / "preview"
        with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED, compresslevel=1) as bundle:
            for item in files:
                bundle.write(ROOT / item, item)
            bundle.writestr("SHA256SUMS", "".join(f"{digest(ROOT / item)}  {item}\n" for item in files))
        with zipfile.ZipFile(archive) as bundle:
            bundle.extractall(extracted)
        for row in (extracted / "SHA256SUMS").read_text(encoding="utf8").splitlines():
            expected, item = row.split("  ", 1)
            if digest(extracted / item) != expected:
                raise ValueError(item)
        subprocess.run([sys.executable, "-I", "-B", "-X", "utf8", "scripts/preview.py", "--demo-data", "--candidate-test-login", "--check"],
                       cwd=extracted, check=True)
        if any((extracted / ".runtime").iterdir()):
            raise RuntimeError("Preview did not clean up")
        checksum = digest(archive)
        archive.replace(OUT / name)
        (OUT / (name + ".sha256")).write_text(f"{checksum}  {name}\n", encoding="ascii")
        print(f"PASS {len(files)} files, clean exit, SHA256 {checksum}")


if __name__ == "__main__":
    package()
