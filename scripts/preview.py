"""Packaged OpenATS local demonstration on disposable PostgreSQL and Redis."""
import argparse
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
import hashlib
import http.client
import json
import psycopg

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "database"))
from preview_demo_data import GOVERNANCE_GRANTS, populate_demo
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


def run(secret, check, demo_data=False, mail_port=None, candidate_password=None, on_ready=None,
        single_approval=False, *, governance_demo=False):
    if governance_demo and not demo_data:
        raise ValueError("--governance-demo requires --demo-data")
    if not __debug__:
        raise SystemExit("Run without Python optimization so checks are enabled.")
    if not JAR.is_file() or not (DIST / "index.html").is_file():
        raise SystemExit("Build the backend JAR and web distribution first.")
    env = {k: v for k, v in os.environ.items()
           if not k.upper().startswith(("OPENATS_", "SPRING_", "SERVER_", "PG", "REDIS_", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"))}
    with temporary_database() as db, tempfile.TemporaryDirectory(dir=ROOT / ".runtime") as tmp:
        names = seed(db, secret, env, check, single_approval,governance_demo=governance_demo)
        if mail_port is not None:
            if not 1024 <= mail_port <= 65535:
                raise ValueError("Expected a local SMTP test port between 1024 and 65535")
            config = json.loads(env["SPRING_APPLICATION_JSON"])
            config["spring"] = {"mail": {"host": HOST, "port": mail_port, "username": "preview@example.invalid",
                "password": "", "properties": {"mail.smtp.auth": "false", "mail.smtp.ssl.enable": "false",
                                              "mail.smtp.ssl.socketFactory.class": ""}}}
            env["SPRING_APPLICATION_JSON"] = json.dumps(config)
        if demo_data:
            populate_demo(db, BUSINESS, single_approval,governance_demo=governance_demo)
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
                serve(port, names, check, demo_data, db, candidate_password, on_ready)


LABELS = ["", "平台管理员", "公司管理员", "招聘员", "负责人", "接替人", "面试官", "录用审批人"]


# Synthetic identities. Default roles and building blocks stay unchanged when the extra fixture is disabled.
DEMO_MENUS = {
    2: ("manager", [50, 310, 311, 312, 313, 320, 340, 373, 374, 376, 377, 378, 379]),
    3: ("recruiter", [50, 319, 304, 305, 306, 307, 308, 314, 315, 316, 317, 310, 320, 321, 322, 330, 331, 332, 333, 334, 340, 341, 342,
                       350, 351, 352, 353, 360, 361, 362, 363, 364, 365, 367, 368,
                       369, 370, 371, 372, 373, 375, 376, *range(380, 397)]),
    4: ("lead", [50, 318, 304, 305, 314, 315, 310, 320, 321, 323, 340, 341, 360, 361, 362, 366, 369, 397]),
    5: ("successor", [50, 310, 320, 321, 330, 331, 332, 340, 341, 342, 360, 361, 362,
                       367, 368, *range(381, 387), *range(390, 395), 396]),
    6: ("reviewer", [50, 350, 351, 353]),
}
CONFIG = {"TEMPLATE_QUERY": 373, "TEMPLATE_SAVE": 374, "FLOW_READ": 376,
          "FLOW_EDIT": 377, "FLOW_PUBLISH": 378, "FLOW_RETIRE": 379}
GOVERNANCE_CONFIG = {"BRAND_CONFIG":400, "FORM_READ":401, "FORM_EDIT":402, "FORM_PUBLISH":403}
GOVERNANCE_MENUS = {2:list(GOVERNANCE_CONFIG.values()),3:[404,405,406,410,411],4:[410,411,412,413]}
BUSINESS = """
    OPENING_READ OPENING_CREATE OPENING_REASSIGN OPENING_CONFIDENTIAL_READ OPENING_CONFIDENTIALITY
    OPENING_BIND_FLOW OPENING_REVISE_JD OPENING_STOP_INTAKE OPENING_RESUME_INTAKE
    OPENING_FREEZE_SEAT OPENING_UNFREEZE_SEAT OPENING_CLOSE OPENING_REOPEN
    OPENING_RESOLVE_DISPOSITION OPENING_REASSIGN_DISPOSITION APPLICATION_READ RESUME_READ RESUME_REUSE
    APPLICATION_REGISTER APPLICATION_ADVANCE APPLICATION_RETURN_STAGE APPLICATION_ELIMINATE
    APPLICATION_REACTIVATE APPLICATION_WITHDRAW APPLICATION_PAUSE APPLICATION_RESUME
    APPLICATION_CASE_READ APPLICATION_CASE_CREATE APPLICATION_CASE_DECISION APPLICATION_CORRECT
    APPLICATION_METRIC_ADJUST INTERVIEW_RESULT INTERVIEW_SCHEDULE INTERVIEW_ATTENDANCE
    OFFER_READ OFFER_CREATE SALARY_WRITE OFFER_ISSUE OFFER_RESPOND OFFER_REASSIGN OFFER_RELEASE OFFER_ARRIVAL ONBOARD_EXPORT
""".split()


def check_demo(c, env, menus_by_employee, *, governance_demo=False):
    policy, = json.loads(env["SPRING_APPLICATION_JSON"])["openats"]["recruiting"]["approvals"]
    assert policy["adminEmployeeId"] == 2 and policy["memberEmployeeIds"] == list(menus_by_employee)
    assert policy["managerEmployeeIds"] == [4] and policy["interviewerEmployeeIds"] == [6]
    assert policy["departmentIds"] == [1] and policy["fields"] == ["CONTACT", "SALARY"]
    expected_config=set(CONFIG) | (set(GOVERNANCE_CONFIG) if governance_demo else set())
    assert set(policy["configActions"]) == expected_config and len(policy["configActions"]) == len(expected_config)
    assert len(set(policy["actions"])) == len(policy["actions"]) == 43 + int(7 in menus_by_employee) + 8*governance_demo
    assert policy.get("privacyEmployeeIds",[]) == ([4] if governance_demo else [])
    assert not set(policy["actions"]).intersection({"TRANSFER_EXPORT","PRIVACY_POLICY","PRIVACY_EXECUTE","PRIVACY_DOWNLOAD"})
    assert not set(CONFIG).intersection(policy["actions"])
    assert {"OPENING_REASSIGN_DISPOSITION", "APPLICATION_METRIC_ADJUST", "APPLICATION_CORRECT",
            "INTERVIEW_RESULT", "OFFER_ARRIVAL"}.issubset(policy["actions"])
    actual = {}
    for employee, menu, api, web in c.execute("""
            SELECT re.employee_id,m.menu_id,m.api_perms,m.web_perms
            FROM t_role_employee re JOIN t_role_menu rm USING(role_id)
            JOIN t_menu m USING(menu_id)
            WHERE re.employee_id BETWEEN 2 AND 7 AND NOT m.disabled_flag AND NOT m.deleted_flag"""):
        actual.setdefault(employee, set()).add(menu)
        if menu in (318, 319) or 369 <= menu <= 397 or menu >= 400:
            assert api and api == web
    assert actual == {n: set(menus) for n, (_, menus) in menus_by_employee.items()}
    for employee,menus in actual.items():
        extra=GOVERNANCE_MENUS.get(employee,[]) if governance_demo else []
        assert {m for m in menus if m>=400}==set(extra)
    assert set(range(369, 398)).issubset(set.union(*actual.values()))
    assert set(CONFIG.values()).issubset(actual[2]) and actual[2].isdisjoint({321, 331, 341, 361})
    for employee in (3, 4, 5, 6):
        assert actual[employee].isdisjoint({311, 312, 313, 374, 377, 378, 379})
    assert all((397 in menus) == (n == 4) for n, menus in actual.items())
    assert all((318 in menus) == (n == 4) and (319 in menus) == (n == 3) for n, menus in actual.items())
    assert {304, 305, 306, 307, 308, 314, 315, 316, 317} <= actual[3]
    assert {304, 305, 314, 315} <= actual[4]
    for employee in (2, 4, 5, 6):
        assert actual[employee].isdisjoint({306, 307, 308, 316, 317})
    assert actual[5].isdisjoint({333, 334, 363, 364, 366}) and actual[6] == {50, 350, 351, 353}
    assert c.execute("SELECT count(*) FROM t_recruiting_assignment").fetchone() == (0,)


def seed(db, secret, env, check=False, single_approval=False, *, governance_demo=False):
    menus_by_employee = dict(DEMO_MENUS)
    if governance_demo:
        for employee, menus in GOVERNANCE_MENUS.items():
            code,standard=menus_by_employee[employee]
            menus_by_employee[employee]=(code,standard+menus)
    if single_approval:
        menus_by_employee[7] = ("offer_approver", [50, 360, 359])
    names = {1: "admin"}
    with psycopg.connect(**db) as c, c.transaction():
        create_admin(c, secret)
        for n in menus_by_employee:
            names[n] = f"p{n}{secrets.token_hex(4)}"
            uid = secrets.token_hex(16)
            hashed = PasswordHasher(time_cost=2, memory_cost=16384, parallelism=1).hash(
                f"{secret}_{uid.upper()}_{uid.lower()}")
            c.execute("""INSERT INTO t_employee(employee_id, employee_uid, login_name, login_pwd,
                actual_name, department_id, disabled_flag, deleted_flag, administrator_flag)
                VALUES (%s,%s,%s,%s,%s,1,false,false,false)""", (n, uid, names[n], hashed, LABELS[n]))
        for employee, (code, menus) in menus_by_employee.items():
            role = c.execute("INSERT INTO t_role(role_name, role_code) VALUES (%s,%s) RETURNING role_id",
                             (LABELS[employee], code)).fetchone()[0]
            c.execute("INSERT INTO t_role_employee(role_id, employee_id) VALUES (%s,%s)", (role, employee))
            for menu in menus:
                c.execute("INSERT INTO t_role_menu(role_id, menu_id) VALUES (%s,%s)", (role, menu))
        assert c.execute("SELECT count(*) FROM t_employee").fetchone() == (1 + len(menus_by_employee),)
        approval = dict(approvalRef="sample", companyName="Example", departmentIds=[1], adminEmployeeId=2,
                        memberEmployeeIds=list(menus_by_employee), interviewerEmployeeIds=[6], managerEmployeeIds=[4],
                        fields=["CONTACT", "SALARY"], actions=BUSINESS, configActions=list(CONFIG))
        rule = dict(companyId=1, departmentId=1, version="fixture-v1", issueEnabled=True, approvalMode="EXEMPT")
        if single_approval:
            approval.update(approverEmployeeIds=[7], actions=BUSINESS + ["OFFER_APPROVE"])
            rule.update(approvalMode="SINGLE", version="fixture-single-v1")
        if governance_demo:
            additional=sorted(set().union(*GOVERNANCE_GRANTS.values(),{"DEPARTMENT_TOTALS","SCREEN_EVALUATE"}))
            approval.update(privacyEmployeeIds=[4],actions=approval["actions"]+additional,
                            configActions=list(CONFIG)+list(GOVERNANCE_CONFIG))
        env["SPRING_APPLICATION_JSON"] = json.dumps({"openats": {
            "offer": {"rules": [rule]}, "recruiting": {"approvals": [approval]}}})
        if check:
            check_demo(c, env, menus_by_employee,governance_demo=governance_demo)
    return names


def serve(port, names, check, demo_data, db=None, candidate_password=None, on_ready=None):
    candidate_email = "candidate@example.invalid"
    preview_personal = secrets.token_hex(32)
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
            if self.path.startswith("/api/portal/") and "X-Portal-Session" in self.headers:
                headers["X-Portal-Session"] = self.headers["X-Portal-Session"]
            upstream = http.client.HTTPConnection(HOST, port, timeout=30)
            try:
                path = self.path[4:]
                if path == "/portal/account/test-login":
                    if not candidate_password or self.command != "POST":
                        return self.send_error(404)
                    if int(size) > 1024:
                        return self.send_error(413)
                    try:
                        form = json.loads(self.rfile.read(int(size)))
                    except (UnicodeError, ValueError):
                        return self.send_error(400)
                    if (not isinstance(form, dict) or form.get("email") != candidate_email
                            or not isinstance(form.get("password"), str)
                            or not secrets.compare_digest(form["password"].encode(), candidate_password.encode())):
                        self.send_response(200)
                        self.send_header("Content-Type", "application/json")
                        self.send_header("Cache-Control", "no-store")
                        self.end_headers()
                        self.wfile.write(json.dumps({"code": 1, "msg": "测试账号或密码错误"}).encode())
                        return
                    # Only this launcher's disposable database and fixed fictional identity.
                    proof = secrets.token_urlsafe(24)
                    with psycopg.connect(**db) as conn:
                        conn.execute("""INSERT INTO t_portal_account(email,proof_hash,proof_until)
                            VALUES (%s,%s,now()+interval '1 minute') ON CONFLICT(email) DO UPDATE
                            SET proof_hash=excluded.proof_hash,proof_until=excluded.proof_until""",
                            (candidate_email, hashlib.sha256(proof.encode()).hexdigest()))
                        enroll = not conn.execute("select personal_hash is not null from t_portal_account where email=%s",(candidate_email,)).fetchone()[0]
                    path = "/portal/account/login"
                    payload = json.dumps({"email": candidate_email, "proof": proof, "personal":preview_personal, "enroll":enroll}).encode()
                    headers = {"Content-Type": "application/json"}
                else:
                    payload = self.rfile.read(int(size))
                upstream.request(self.command, path, payload, headers)
                response = upstream.getresponse()
                body = response.read()
                if candidate_password and path == "/portal/account/site" and response.status == 200:
                    site = json.loads(body)
                    if site.get("code") == 0:
                        site["data"]["testCandidateEmail"] = candidate_email
                        body = json.dumps(site).encode()
            except (OSError, http.client.HTTPException):
                return self.send_error(502)
            finally:
                upstream.close()
            try:
                self.send_response(response.status)
                self.send_header("Cache-Control", "no-store")
                for key in ("Content-Type", "X-Audit-Id", "Content-Security-Policy", "Referrer-Policy"):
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
                def account(action, data, session=None):
                    headers = {"Content-Type": "application/json"}
                    if session:
                        headers["X-Portal-Session"] = session
                    req = urllib.request.Request(url + "/api/portal/account/" + action,
                                                 json.dumps(data).encode(), headers)
                    with opener.open(req, timeout=10) as result:
                        return json.load(result)

                assert account("site", {})["data"].get("testCandidateEmail") == (candidate_email if candidate_password else None)
                if candidate_password:
                    for email, password in [(candidate_email, "incorrect"), ("other@example.invalid", candidate_password)]:
                        assert account("test-login", {"email": email, "password": password})["code"] != 0
                    login = account("test-login", {"email": candidate_email, "password": candidate_password})
                    assert login["code"] == 0
                    assert account("mine", {}, login["data"])["data"] == []
                    assert account("logout", {}, login["data"])["code"] == 0
                    assert account("mine", {}, login["data"])["code"] != 0
                else:
                    try:
                        account("test-login", {})
                    except urllib.error.HTTPError as error:
                        assert error.code == 404
                    else:
                        raise AssertionError("Disabled test login must be unavailable")
                with opener.open(url + "/careers.html", timeout=10) as page:
                    assert page.read() == (DIST / "careers.html").read_bytes()
                with opener.open(url + "/api/careers/jobs", timeout=15) as response:
                    result = json.load(response)
                    assert result["code"] == 0
                    assert len(result["data"]) == int(demo_data)
                    if demo_data:
                        assert json.loads(result["data"][0]["content"])["title"] == "数据分析师"
                print(f"PASS ephemeral database, {len(names)} identities, current menus, packaged web, captcha and careers")
                return
            if on_ready is not None:
                return on_ready(url, port, names, db)
            print(url)
            print("招聘官网", url + "/careers.html")
            for n, name in names.items():
                print(n, LABELS[n], name)
            input("按回车停止演示并清理本次数据。")
        finally:
            server.shutdown()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mail-port", type=int, help="optional loopback-only SMTP test inbox port (no relay)")
    parser.add_argument("--check", action="store_true", help="verify startup and exit")
    parser.add_argument("--candidate-test-login", action="store_true", help="enable a disposable candidate password")
    parser.add_argument("--single-approval", action="store_true", help="enable an independent R11 demo approver")
    parser.add_argument("--demo-data", action="store_true", help="add fictional openings, candidates and one interview")
    parser.add_argument("--governance-demo",action="store_true",
                        help="with --demo-data, include approved form, migration and privacy-review fixtures")
    args = parser.parse_args()
    if args.governance_demo and not args.demo_data:
        parser.error("--governance-demo requires --demo-data")
    candidate_password = secrets.token_urlsafe(24) if args.candidate_test_login else None
    if args.check:
        run("Aa1!" + secrets.token_hex(16), True, args.demo_data, args.mail_port, candidate_password, single_approval=args.single_approval,
            governance_demo=args.governance_demo)
    elif sys.stdin.isatty():
        secret = getpass.getpass("本次本机演示专用临时密码（至少12位，含大小写、数字和特殊字符） ")
        if secret != getpass.getpass("再次输入 "):
            sys.exit("两次输入不一致")
        if candidate_password:
            print("候选人测试账号 candidate@example.invalid，临时密码", candidate_password)
        run(secret, False, args.demo_data, args.mail_port, candidate_password, single_approval=args.single_approval,
            governance_demo=args.governance_demo)
    else:
        sys.exit("Use an interactive terminal or --check")
