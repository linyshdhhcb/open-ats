"""Packaged OpenATS local demonstration on disposable PostgreSQL and Redis."""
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

import getpass
import http.client
import json
import psycopg

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "database"))
from verify_postgres import temporary_database
from create_local_admin import create_admin, PasswordHasher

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


def run(secret, check):
    if not __debug__:
        raise SystemExit("Run without Python optimization so checks are enabled.")
    if not JAR.is_file() or not (DIST / "index.html").is_file():
        raise SystemExit("Build the backend JAR and web distribution first.")
    env = {k: v for k, v in os.environ.items()
           if not k.upper().startswith(("OPENATS_", "SPRING_", "SERVER_", "PG", "REDIS_", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"))}
    with temporary_database() as db, tempfile.TemporaryDirectory(dir=ROOT / ".runtime") as tmp:
        names = seed(db, secret, env)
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
                serve(port, names, check)


LABELS = ["", "平台管理员", "公司管理员", "招聘员", "负责人", "接替人", "面试官"]


def seed(db, secret, env):
    names = {1: "admin"}
    with psycopg.connect(**db) as c, c.transaction():
        create_admin(c, secret)
        for n in range(2, 7):
            names[n] = f"p{n}{secrets.token_hex(4)}"
            uid = secrets.token_hex(16)
            hashed = PasswordHasher(time_cost=2, memory_cost=16384, parallelism=1).hash(
                f"{secret}_{uid.upper()}_{uid.lower()}")
            c.execute("""INSERT INTO t_employee(employee_id, employee_uid, login_name, login_pwd,
                actual_name, department_id, disabled_flag, deleted_flag, administrator_flag)
                VALUES (%s,%s,%s,%s,%s,1,false,false,false)""", (n, uid, names[n], hashed, LABELS[n]))
        for code, users, menus in [
            ("manager", [2], [50,310,311,312,313]),
            ("staff", [3,4,5], [50,310,320,321,322,323,330,331,332,333,334,340,341,342,
                               350,351,352,353,360,361,362,363,364,365,366,367,368]),
            ("reviewer", [6], [50,350,351,353]),
        ]:
            role = c.execute("INSERT INTO t_role(role_name, role_code) VALUES (%s,%s) RETURNING role_id",
                             (LABELS[users[0]], code)).fetchone()[0]
            for user in users:
                c.execute("INSERT INTO t_role_employee(role_id, employee_id) VALUES (%s,%s)", (role, user))
            for menu in menus:
                c.execute("INSERT INTO t_role_menu(role_id, menu_id) VALUES (%s,%s)", (role, menu))
        assert c.execute("SELECT count(*) FROM t_employee").fetchone() == (6,)
    approval = dict(approvalRef="sample", companyName="Example", departmentIds=[1], adminEmployeeId=2,
                    memberEmployeeIds=[2,3,4,5,6], interviewerEmployeeIds=[6], managerEmployeeIds=[4],
                    fields=["CONTACT", "SALARY"], actions="""
                        OPENING_READ OPENING_CREATE APPLICATION_READ RESUME_READ RESUME_REUSE
                        APPLICATION_REGISTER APPLICATION_ADVANCE OPENING_REASSIGN INTERVIEW_RESULT
                        INTERVIEW_SCHEDULE INTERVIEW_ATTENDANCE OFFER_READ OFFER_CREATE SALARY_WRITE
                        OFFER_ISSUE OFFER_RESPOND OFFER_REASSIGN OFFER_RELEASE OFFER_ARRIVAL""".split())
    rule = dict(companyId=1, departmentId=1, version="fixture-v1", issueEnabled=True)
    env["SPRING_APPLICATION_JSON"] = json.dumps({"openats": {
        "offer": {"rules": [rule]}, "recruiting": {"approvals": [approval]}}})
    return names


def serve(port, names, check):
    class Handler(SimpleHTTPRequestHandler):
        extensions_map = {".js": "application/javascript", ".css": "text/css", ".mjs": "application/javascript"}

        def __init__(self, *args):
            super().__init__(*args, directory=str(DIST))

        def log_message(self, *args):
            pass

        def list_directory(self, path):
            self.send_error(403)

        def do_GET(self):
            if self.headers.get("Host") != address or self.headers.get("Origin", url) != url:
                return self.send_error(403)
            if not self.path.startswith("/api/"):
                if self.command != "GET":
                    return self.send_error(405)
                return super().do_GET()
            size = self.headers.get("Content-Length", "0")
            if not size.isdecimal() or len(size) > 8 or int(size) > 14680064 or "Transfer-Encoding" in self.headers:
                return self.send_error(413)
            headers = {k: self.headers[k] for k in ("Authorization", "Content-Type", "User-Agent")
                       if k in self.headers}
            upstream = http.client.HTTPConnection(HOST, port, timeout=30)
            try:
                upstream.request(self.command, self.path[4:], self.rfile.read(int(size)), headers)
                response = upstream.getresponse()
                body = response.read()
            except (OSError, http.client.HTTPException):
                return self.send_error(502)
            finally:
                upstream.close()
            try:
                self.send_response(response.status)
                self.send_header("Cache-Control", "no-store")
                for key in ("Content-Type", "X-Audit-Id"):
                    if response.getheader(key):
                        self.send_header(key, response.getheader(key))
                self.end_headers()
                self.wfile.write(body)
            except (ConnectionAbortedError, ConnectionResetError, BrokenPipeError):
                # Navigating away can close the browser socket after the request succeeded.
                return

        do_POST = do_GET

    ThreadingHTTPServer.request_queue_size = 128
    with ThreadingHTTPServer((HOST, 0), Handler) as server:
        address = f"{HOST}:{server.server_port}"
        url = "http://" + address
        threading.Thread(target=server.serve_forever, daemon=True).start()
        try:
            opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
            with opener.open(url, timeout=10) as page:
                assert page.read() == (DIST / "index.html").read_bytes()
            with opener.open(url + "/api/login/getCaptcha", timeout=15) as response:
                assert json.load(response)["data"]
            if check:
                print("PASS ephemeral database, six identities, packaged web and captcha")
                return
            print(url)
            for n, name in names.items():
                print(n, LABELS[n], name)
            input("按回车停止演示并清理本次数据。")
        finally:
            server.shutdown()


if __name__ == "__main__":
    if sys.argv[1:] == ["--check"]:
        run("Aa1!" + secrets.token_hex(16), True)
    elif len(sys.argv) == 1 and sys.stdin.isatty():
        secret = getpass.getpass("本次本机演示专用临时密码（至少12位，含大小写、数字和特殊字符） ")
        if secret != getpass.getpass("再次输入 "):
            sys.exit("两次输入不一致")
        run(secret, False)
    else:
        sys.exit("Use an interactive terminal or --check")
