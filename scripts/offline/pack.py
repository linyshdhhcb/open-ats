"""Build the offline release on a packaging host. No image pulls or source downloads."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
IMAGES = {"db": "postgres:16-alpine", "cache": "redis:7-alpine",
          "app": "eclipse-temurin:25-jre-noble", "web": "nginx:1.28-alpine"}


def sha256(path):
    with path.open("rb") as data:
        return hashlib.file_digest(data, "sha256").hexdigest()


def package(output, jar, dist, wheels=None):
    if output.exists():
        raise ValueError("Choose a new output directory")
    if not (dist / "index.html").is_file() or not (dist / "careers.html").is_file():
        raise ValueError("Build both web entry points first with VITE_APP_API_URL=/api")
    if any(item.is_symlink() for item in dist.rglob("*")):
        raise ValueError("Refusing symlinks in web release")
    images = {}
    for role, name in IMAGES.items():
        raw = subprocess.check_output(["docker", "image", "inspect", name])
        meta, = json.loads(raw)
        if (meta["Os"], meta["Architecture"]) != ("linux", "amd64"):
            raise ValueError("Expected Linux x86-64 image: " + name)
        images[role] = {"id": meta["Id"], "name": name}
    output.mkdir(parents=True)
    shutil.copytree(dist, output / "web")
    shutil.copyfile(jar, output / "server.jar")
    for file in [HERE / "install.py", HERE / "nginx.conf", ROOT / "database/baseline.sql",
                 ROOT / "LICENSE", ROOT / "THIRD-PARTY-NOTICES.txt", ROOT / "docs/versions/v0.6/offline.md"]:
        shutil.copyfile(file, output / file.name)
    maintenance = output / "maintenance"
    (maintenance / "migrations").mkdir(parents=True)
    for name in ("baseline.sql", "continuity.py", "inventory.py", "inventory.csv", "inventory-048.csv",
                 "requirements.txt", "requirements-continuity.txt", "upgrade.py"):
        shutil.copyfile(ROOT / "database" / name, maintenance / name)
    if wheels is not None:
        bundled = list(wheels.glob("*.whl"))
        if not bundled or any(not item.is_file() or item.is_symlink() for item in bundled):
            raise ValueError("Use a directory of verified, platform-matched wheels")
        (maintenance / "wheels").mkdir()
        for item in bundled:
            shutil.copyfile(item, maintenance / "wheels" / item.name)
    for name in ("operations.md", "inventory.md", "privacy.md"):
        guide = (ROOT / "docs/versions/v0.6" / name).read_text(encoding="utf-8")
        guide = guide.replace("../../../database/", "maintenance/")
        guide = guide.replace("[验收记录](acceptance.md)", "源码仓库 docs/versions/v0.6/acceptance.md")
        (output / name).write_text(guide,encoding="utf-8")
    for number in range(49, 57):
        migration, = (ROOT / "database/migrations").glob(f"{number:03d}_*.sql")
        shutil.copyfile(migration, maintenance / "migrations" / migration.name)
    helper = output / "bootstrap"
    helper.mkdir()
    with zipfile.ZipFile(jar) as source:
        if b"OPENATS_ADMISSION_FILE" not in source.read("BOOT-INF/classes/org/openats/OpenAtsApplication.class"):
            raise ValueError("This server does not enforce maintenance admission")
        for dependency in ("spring-security-crypto", "spring-jcl", "bcprov-jdk18on"):
            entry, = [path for path in source.namelist() if re.fullmatch(
                r"BOOT-INF/lib/" + re.escape(dependency) + r"-[0-9][^/]+\.jar", path)]
            (helper / Path(entry).name).write_bytes(source.read(entry))
    subprocess.run(["javac", "--release", "17", "-encoding", "UTF-8", "-cp", str(helper / "*"),
                    "-d", str(helper), str(HERE / "InitPassword.java")], check=True)
    subprocess.run(["docker", "image", "save", "-o", str(output / "runtime.tar"), *IMAGES.values()], check=True)
    files = {file.relative_to(output).as_posix(): {"size": file.stat().st_size, "sha256": sha256(file)}
             for file in sorted(output.rglob("*")) if file.is_file()}
    manifest = output / "manifest.json"
    manifest.write_text(json.dumps({"format": 1, "version": "0.6", "images": images, "files": files},
                                   ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("Verify these two values over an independent channel before installation")
    print("install.py", sha256(output / "install.py"))
    print("manifest.json", sha256(manifest))


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("output", type=Path)
    cli.add_argument("--jar", type=Path, default=ROOT / "server/target/openats-server.jar")
    cli.add_argument("--dist", type=Path, default=ROOT / "web/dist")
    cli.add_argument("--wheels", type=Path, help="Include verified wheelhouse for the offline maintenance host")
    args = cli.parse_args()
    package(args.output.resolve(), args.jar.resolve(), args.dist.resolve(), args.wheels)
