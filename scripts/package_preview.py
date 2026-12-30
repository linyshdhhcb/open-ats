"""Assemble and smoke test the local preview from an explicit file list."""
import hashlib
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / ".runtime"
NAME = "OpenATS-v0.4-internal.1.zip"


def digest(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def package():
    files = [
        "docs/versions/v0.4/delivery.md", "docs/versions/v0.4/acceptance.md",
        "docs/versions/v0.4/tasks.md", "docs/versions/v0.4/technical-design.md",
        "docs/STATUS.md", "docs/versions/v0.3/delivery.md", "docs/versions/v0.3/acceptance.md",
        "docs/versions/v0.3/tasks.md", "docs/versions/v0.3/technical-design.md",
        "LICENSE", "README.md", "THIRD-PARTY-NOTICES.txt", "server/target/openats-server.jar",
        "database/baseline.sql", "database/create_local_admin.py", "database/verify_postgres.py",
        "database/preview_demo_data.py", "database/README.md", "database/requirements.txt", "scripts/preview.py",
        "docs/guides/preview-demo.md", "docs/guides/preview-deployment.md", "docs/versions/v0.2/preview-acceptance.md",
        "docs/archive/foundation/migration-result.md", "docs/versions/v0.2/web-delivery.md", "docs/versions/v0.2/field-verification.md",
        "docs/versions/v0.2/acceptance.md", "docs/versions/v0.2/compatibility.md", "docs/versions/v0.2/field-components.md",
        *(f"docs/versions/v0.2/evidence/t{number:02d}-results.md" for number in range(1, 16)),
    ]
    for pattern in ("database/migrations/*.sql", "web/dist/**/*"):
        for path in sorted(ROOT.glob(pattern)):
            if path.is_file():
                if (not path.resolve().is_relative_to(ROOT) or path.suffix in {".map", ".log"}
                        or any(part.startswith(".") for part in path.relative_to(ROOT).parts)):
                    raise ValueError(path)
                files.append(path.relative_to(ROOT).as_posix())
    OUT.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        archive = Path(tmp) / NAME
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
        archive.replace(OUT / NAME)
        (OUT / (NAME + ".sha256")).write_text(f"{checksum}  {NAME}\n", encoding="ascii")
        print(f"PASS {len(files)} files, clean exit, SHA256 {checksum}")


if __name__ == "__main__":
    package()
