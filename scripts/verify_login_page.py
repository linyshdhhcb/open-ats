"""Packaged OpenATS login-page smoke check on disposable PostgreSQL and Redis."""
import os
import secrets
import socket
import subprocess
import sys
import tempfile
import threading
import time
import urllib.request
from contextlib import contextmanager
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "database"))
from verify_postgres import temporary_database

HOST = "127.0.0.1"
JAR = ROOT / "server/target/openats-server.jar"
DIST = ROOT / "web/dist"


def free_port():
    with socket.socket() as sock:
        sock.bind((HOST, 0))
        return sock.getsockname()[1]


@contextmanager
def launch(args, work, env, name):
    with (work / (name + ".log")).open("wb") as log:
        proc = subprocess.Popen(args, cwd=work, env=env, stdout=log, stderr=subprocess.STDOUT)
        try:
            yield proc
        finally:
            if proc.poll() is None:
                proc.terminate()
                try:
                    proc.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    proc.kill()
                    proc.wait()


def main():
    if not __debug__:
        raise SystemExit("Run without Python optimization so checks are enabled.")
    if not JAR.is_file() or not (DIST / "index.html").is_file():
        raise SystemExit("Build the backend JAR and web distribution first.")
    env = {k: v for k, v in os.environ.items()
           if not k.upper().startswith(("OPENATS_", "SPRING_", "SERVER_", "PG", "REDIS_"))}
    with temporary_database() as db, tempfile.TemporaryDirectory(dir=ROOT / ".runtime") as tmp:
        work = Path(tmp)
        redis_port = free_port()
        password = secrets.token_hex(24)
        conf = work / "redis.conf"
        conf.write_text(f'bind {HOST}\nport {redis_port}\nrequirepass {password}\nsave ""\nappendonly no\n')
        with launch(["redis-server", str(conf)], work, env, "redis") as redis:
            for _ in range(100):
                if redis.poll() is not None:
                    raise RuntimeError("Temporary Redis failed to start")
                if "ready to accept connections" in (work / "redis.log").read_text(errors="replace").lower():
                    break
                time.sleep(.1)
            else:
                raise RuntimeError("Temporary Redis not ready")
            conf.unlink(missing_ok=True)
            port = free_port()
            url = f"http://{HOST}:{port}"
            java_env = dict(env, OPENATS_DB_HOST=HOST, OPENATS_DB_PORT=str(db["port"]),
                            OPENATS_DB_NAME=db["dbname"], OPENATS_DB_USER=db["user"],
                            OPENATS_DB_PASSWORD=db["password"], OPENATS_REDIS_HOST=HOST,
                            OPENATS_REDIS_PORT=str(redis_port), OPENATS_REDIS_PASSWORD=password,
                            OPENATS_BIND=HOST, SERVER_PORT=str(port))
            with launch(["java", "-jar", str(JAR)], work, java_env, "app") as java:
                for _ in range(180):
                    if java.poll() is not None:
                        raise RuntimeError("Packaged server exited")
                    if "Started OpenAtsApplication" in (work / "app.log").read_text(errors="replace"):
                        break
                    time.sleep(.5)
                else:
                    raise RuntimeError("Packaged server not ready")
                verify_browser(url)


def verify_browser(url):
    public = {"/login/getCaptcha", "/login/getTwoFactorLoginFlag"}
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))

    class UI(SimpleHTTPRequestHandler):
        extensions_map = {".js":"application/javascript", ".css":"text/css", ".mjs":"application/javascript"}

        def __init__(self, *args, **kwargs):
            super().__init__(*args, directory=str(DIST), **kwargs)

        def log_message(self, *_):
            pass

        def do_GET(self):
            path = self.path.split("?")[0]
            if not path.startswith("/api/"):
                return super().do_GET()
            if path[4:] not in public:
                return self.send_error(404)
            with opener.open(url + path[4:], timeout=10) as response:
                data = response.read()
                self.send_response(response.status)
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(data)

    with ThreadingHTTPServer((HOST, 0), UI) as server:
        threading.Thread(target=server.serve_forever, daemon=True).start()
        try:
            with sync_playwright() as pw:
                browser = pw.chromium.launch(channel="chrome", headless=True)
                page = browser.new_page()
                origin = f"http://{HOST}:{server.server_port}"
                page.route("**/*", lambda r: r.continue_() if r.request.url.startswith(origin + "/") else r.abort())
                def check_page(navigate):
                    # Login is lazy-loaded. Both requests must originate from this navigation.
                    with page.expect_response(lambda r: r.url.split("?")[0] == origin + "/api/login/getCaptcha",
                                              timeout=60000) as image, page.expect_response(
                            lambda r: r.url.split("?")[0] == origin + "/api/login/getTwoFactorLoginFlag",
                            timeout=60000) as flag:
                        navigate()
                    for event in (image, flag):
                        response = event.value
                        body = response.json()
                        assert response.status == 200 and body["code"] == 0 and body["ok"] is True
                        if event is image:
                            assert body["data"]["captchaBase64Image"] and body["data"]["captchaUuid"]
                        else:
                            assert isinstance(body["data"], bool)
                    page.locator("img.captcha-img").wait_for(timeout=45000)
                    page.wait_for_function("document.querySelector('img.captcha-img')?.naturalWidth > 0", timeout=15000)
                    assert page.url == origin + "/#/login"

                check_page(lambda: page.goto(origin + "/#/login", wait_until="domcontentloaded", timeout=45000))
                print("PASS packaged login page, two-factor setting, rendered challenge")
                page.goto(origin + "/#/system/employee")
                page.wait_for_url(origin + "/#/login", timeout=30000)
                check_page(lambda: page.reload(wait_until="domcontentloaded", timeout=45000))
                print("PASS anonymous deep link and login refresh")
                browser.close()
        finally:
            server.shutdown()


if __name__ == "__main__":
    main()
