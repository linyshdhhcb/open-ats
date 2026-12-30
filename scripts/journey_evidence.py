"""Record only the six synthetic production-bundle scenarios, never a user browser."""
import hashlib
import json
from pathlib import Path
import runpy
import sys

ROOT = Path(__file__).resolve().parents[1]
CASES = ("full", "no-menu", "no-grant", "1360", "390", "offer")


def digest(file):
    with file.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def bundle(folder):
    files = {}
    for file in sorted(folder.rglob("*")):
        if file.is_symlink() or not file.resolve().is_relative_to(folder):
            raise ValueError("Unexpected link in build")
        if file.is_file():
            files[file.relative_to(folder).as_posix()] = digest(file)
    if not {"index.html", "careers.html", "openats-release.json"} <= files.keys():
        raise ValueError("Missing build entry")
    return hashlib.sha256(json.dumps(files, sort_keys=True).encode()).hexdigest()


def record(dist, target, video=False):
    if not __debug__:
        raise ValueError("Enable assertions")
    from playwright.sync_api import sync_playwright
    dist = dist.resolve(strict=True)
    before = bundle(dist)
    if json.loads((dist/"openats-release.json").read_text("utf8")) != json.loads((ROOT/"release.json").read_text("utf8")):
        raise ValueError("Unexpected release")
    tests = runpy.run_path(str(ROOT/"web/tests/browser-entrypoints.py"))
    results = {}
    with sync_playwright() as pw:
        browser = pw.chromium.launch(channel="chrome" if sys.platform == "win32" else None,
                                     args=["--disable-background-networking"])
        try:
            for name in CASES:
                shot = target / (name + ".png")
                class Recorder:
                    def new_page(self, **kwargs):
                        if video:
                            kwargs["record_video_dir"] = target
                        self.page = browser.new_page(**kwargs)
                        return self.page
                recorder = Recorder()
                print("Running synthetic case", name, flush=True)
                if name == "offer":
                    tests["offer_round"](recorder, dist, shot)
                elif name.isdecimal():
                    tests["applicant"](recorder, dist, int(name), shot)
                else:
                    tests["employee"](recorder, dist, name, shot)
                results[shot.name] = digest(shot)
                if video:
                    clip = target / (name + ".webm")
                    recorder.page.video.save_as(clip)
                    recorder.page.video.delete()
                    results[clip.name] = digest(clip)
        finally:
            browser.close()
    if before != bundle(dist):
        raise ValueError("Build changed during capture")
    return dict(kind="synthetic-http", build=before, video=video, files=results)


def verify(target, result):
    expected = {name + ".png" for name in CASES}
    if result["video"]:
        expected.update(name + ".webm" for name in CASES)
    if set(result["files"]) != expected or result["kind"] != "synthetic-http":
        raise ValueError("Incomplete journey set")
    for name in expected:
        file = target / name
        if file.is_symlink() or not file.stat().st_size or digest(file) != result["files"][name]:
            raise ValueError("Changed evidence " + name)
