"""Exercise the signed-off Web/JAR build with a disposable DB and a loopback, receive-only SMTP fixture."""
import argparse
from contextlib import contextmanager
from email import policy
from email.parser import BytesParser
import hashlib
import json
from pathlib import Path
import queue
import re
import secrets
import shutil
import socketserver
import sys
import tempfile
import threading

import psycopg
from psycopg.types.json import Jsonb
from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[2]
PRIVATE = ROOT / ".runtime" / "v06-live-e2e"
sys.path.insert(0, str(ROOT / "scripts"))
import preview
import verify_postgres

EMAIL = "paper-applicant@example.invalid"
NEW_EMAIL = "paper-next@example.invalid"
MAILBOX = queue.Queue()


class Receiver(socketserver.StreamRequestHandler):
    """Minimal loopback-only sink for one fictional customer. It cannot forward mail."""
    def handle(self):
        self.connection.settimeout(15)
        self.wfile.write(b"220 fixture.invalid ESMTP\r\n")
        valid = False
        while line := self.rfile.readline(4096):
            command = line.split(b" ",1)[0].strip().upper()
            if command in (b"EHLO",b"HELO",b"MAIL",b"RSET",b"NOOP"):
                valid = False
                self.wfile.write(b"250 fixture.invalid\r\n")
            elif command == b"RCPT":
                valid = any(b"<" + address.encode() + b">" in line.lower() for address in (EMAIL,NEW_EMAIL))
                self.wfile.write(b"250 OK\r\n" if valid else b"550 Local fixture only\r\n")
            elif command == b"DATA" and valid:
                self.wfile.write(b"354 Send message\r\n")
                raw = bytearray()
                while block := self.rfile.readline(16384):
                    if block == b".\r\n":
                        break
                    raw.extend(block)
                    if len(raw)>65536:
                        return
                message = BytesParser(policy=policy.default).parsebytes(raw)
                if (message["To"] not in (EMAIL,NEW_EMAIL) or not any(label in str(message["Subject"])
                        for label in ("候选人账号登录","确认更换联系邮箱","确认新联系邮箱","本人访问"))):
                    self.wfile.write(b"550 Unexpected notification\r\n")
                    return
                rows = message.get_content().splitlines()
                if len(rows)<2 or not re.fullmatch("[A-Za-z0-9_-]{15,64}",rows[1]):
                    self.wfile.write(b"550 Unexpected fixture message\r\n")
                    return
                MAILBOX.put(rows[1])
                self.wfile.write(b"250 OK\r\n")
                valid = False
            elif command == b"QUIT":
                self.wfile.write(b"221 Bye\r\n")
                return
            else:
                self.wfile.write(b"502 Unsupported command\r\n")


@contextmanager
def local_mail():
    with socketserver.ThreadingTCPServer(("127.0.0.1", 0), Receiver) as server:
        worker=threading.Thread(target=server.serve_forever,daemon=True)
        worker.start()
        try:
            yield server.server_address[1]
        finally:
            server.shutdown()
            worker.join(10)


def fixture_revision(db, number):
    """Two externally prepared definitions for this isolated publication. R02 UI is exercised separately."""
    def label(value):
        return {key: value for key in ("en_US","zh_CN","zh_TW")}
    first = dict(key="TRACK", type="SINGLE", label=label("方向"),required=True,
                 options=[dict(key="A",label=label("项目研究")),dict(key="B",label=label("业务分析"))])
    detail = dict(key="DETAIL",type="SHORT",maxLength=100,required=True,label=label("项目简介"),when={"key":"TRACK","is":"A"})
    fields=[first,detail]
    if number==2:
        fields.append(dict(key="CITY",type="SHORT",maxLength=80,required=True,label=label("意向城市")))
    definition=dict(fields=fields,notice=label(f"仅用于本次应聘 · 第{number}版"))
    checksum=hashlib.sha256(json.dumps(definition).encode()).hexdigest()
    with psycopg.connect(**db) as conn,conn.transaction():
        assert db["user"]=="fixture_app" and db["hostaddr"]=="127.0.0.1"
        conn.execute("UPDATE t_form_revision SET status='RETIRED',version=version+1 WHERE status='PUBLISHED'")
        revision=conn.execute("""
            INSERT INTO t_form_revision(company_id,kind,code,revision,version,status,definition,created_by,
                created_assignment_id,save_request,save_digest,published_by,published_assignment_id,published_at,
                publish_request,publish_digest)
            SELECT company_id,'APPLICATION','SOCIAL',%s,2,'PUBLISHED',%s,employee_id,assignment_id,%s,%s,
                employee_id,assignment_id,now(),%s,%s FROM t_recruiting_assignment
            WHERE role_code='R02' AND company_id=1 RETURNING form_revision_id
        """,(number,Jsonb(definition),f"save-{number}",checksum,f"publish-{number}",checksum)).fetchone()[0]
        assert conn.execute("UPDATE t_opening_publication SET form_revision_id=%s WHERE company_id=1 AND opening_id=1",
                            (revision,)).rowcount==1
        return revision


def exercise(url, _port, _names, db):
    old = fixture_revision(db,1)
    denied = []
    checkpoints = []
    with sync_playwright() as api:
        browser=api.chromium.launch(channel="chrome",headless=True,args=["--disable-background-networking"])
        page=browser.new_page(viewport={"width":1360,"height":920}, service_workers="block")
        def local(route):
            if route.request.url.startswith(url+"/"):
                route.continue_()
            else:
                denied.append("unexpected external request")
                route.abort()
        page.route("**/*", local)
        page.set_default_timeout(20000)
        def click(label):
            page.get_by_role("button",name=label,exact=True).click()
        def event(name):
            checkpoints.append(name)
            print("PASS",name,flush=True)
        def shot(name):
            page.screenshot(path=PRIVATE/(name+".png"),full_page=True)
        try:
            page.goto(url,wait_until="networkidle")
            page.locator(".captcha-img").wait_for()
            assert page.get_by_placeholder("请输入用户名").count()==1
            event("Real staff sign-in screen loaded. No staff challenge attempted.")
            page.goto(url+"/careers.html",wait_until="networkidle")
            page.locator("nav").get_by_role("link",name="全部职位").click()
            page.locator("a.job").filter(has_text="数据分析师").click()
            event("Selected published opening")
            page.locator(".apply").click()
            page.get_by_label("电子邮箱").fill(EMAIL)
            event("Opened candidate e-mail sign-in")
            assert page.get_by_text("使用测试账号密码").count()==0
            with page.expect_response("**/api/portal/account/send") as result:
                click("发送核验码")
            assert result.value.json()["code"]==0, "Local SMTP delivery failed"
            event("Login e-mail received by local SMTP")
            page.get_by_label("邮件核验码",exact=True).fill(MAILBOX.get(timeout=5))
            click("首次使用，生成个人码")
            key=page.locator(".identity textarea[readonly]").input_value()
            assert len(key)==64 and key not in page.url
            page.get_by_label("我已保存个人码").check()
            with page.expect_response("**/api/portal/account/login") as result:
                page.locator(".identity form button[type=submit]").click()
            assert result.value.json()["code"]==0
            page.get_by_role("button",name=re.compile("新建申请")).click()
            event("Authenticated and selected a new application")
            page.get_by_label("姓名",exact=True).fill("虚构测试人")
            page.get_by_label("教育经历",exact=False).fill("虚构学院")
            page.get_by_role("radio",name="项目研究").check()
            page.get_by_label("项目简介",exact=True).fill("synthetic project")
            event("Public job selected and candidate authenticated via local SMTP")
            with page.expect_response("**/api/portal/save") as result:
                click("保存草稿")
            assert result.value.json()["code"]==0
            page.get_by_text("草稿已保存",exact=False).wait_for()
            shot("candidate-draft")
            with psycopg.connect(**db) as independent:
                assert independent.execute("SELECT revision,form_revision_id,status FROM t_portal_intake").fetchall()==[(1,old,"DRAFT")]
            event("Draft saved under form 1 and verified on a second connection")
            click("返回我的申请")
            page.locator(".entry").first.wait_for()
            new=fixture_revision(db,2)
            page.set_viewport_size({"width":390,"height":860})
            page.locator(".entry").first.click()
            page.get_by_text("请先核对并确认表单变化",exact=True).wait_for()
            assert page.get_by_label("姓名",exact=True).input_value()=="虚构测试人"
            page.get_by_text("查看原稿",exact=False).click()
            page.get_by_text("synthetic project",exact=True).wait_for()
            page.get_by_role("radio",name="业务分析").check()
            assert page.get_by_label("项目简介",exact=True).count()==0
            page.get_by_label("意向城市",exact=True).fill("上海")
            page.get_by_label("我已确认新版要求").check()
            shot("candidate-diff")
            click("下一步")
            page.locator("#intent").check()
            with page.expect_response("**/api/portal/submit") as result:
                click("正式提交")
            data=result.value.json()
            assert data["code"]==0 and data["data"]["status"]=="ACCEPTED", "Intake was not accepted"
            page.get_by_text("WEB-",exact=False).wait_for()
            shot("candidate-receipt")
            event("New notice confirmed, retired answer excluded, public application accepted")
            click("返回我的申请")
            page.locator(".entry").first.wait_for()
            with page.expect_response("**/api/portal/account/logout") as result:
                click("退出登录")
            assert result.value.json()["code"]==0
            page.locator("header .sign").filter(has_text="登录").wait_for()
            page.locator("header .sign").click()
            page.get_by_label("电子邮箱").fill(EMAIL)
            with page.expect_response("**/api/portal/account/send") as resent:
                click("发送核验码")
            assert resent.value.json()["code"]==0
            page.get_by_text("请查收登录核验码",exact=False).wait_for()
            page.get_by_label("邮件核验码",exact=True).fill(MAILBOX.get(timeout=10))
            page.get_by_label("个人码",exact=True).fill(key)
            with page.expect_response("**/api/portal/account/login") as again:
                page.locator(".identity form button[type=submit]").click()
            assert again.value.json()["code"]==0, "Returning account login failed"
            event("Returning account verified")
            page.locator(".entry").first.click()
            page.get_by_text("应聘进度",exact=True).wait_for()
            page.get_by_label("新邮箱",exact=True).fill(NEW_EMAIL)
            click("核验两个邮箱")
            page.get_by_label("原邮箱核验码",exact=True).fill(MAILBOX.get(timeout=10))
            page.get_by_label("新邮箱核验码",exact=True).fill(MAILBOX.get(timeout=10))
            click("确认更换并退出")
            rotated=page.get_by_label("新访问码",exact=True).input_value()
            assert rotated and rotated not in page.url
            click("已保存并退出")
            page.get_by_text("暂无已关联的草稿或应聘。",exact=True).wait_for()
            click("退出登录")
            page.locator("header .sign").filter(has_text="登录").wait_for()
            page.goto(url+"/careers.html?portal")
            page.get_by_label("访问码",exact=True).fill(rotated)
            with page.expect_response("**/api/portal/request") as sent:
                click("发送核验邮件")
            assert sent.value.json()["code"]==0
            verification=MAILBOX.get(timeout=10)
            page.goto(url+"/careers.html?portal&lang=zh-CN#proof="+verification)
            page.get_by_label("访问码",exact=True).fill(rotated)
            assert verification not in page.url
            click("核验并进入")
            page.get_by_text("应聘进度",exact=True).wait_for()
            event("Personal code, independent login, double verification, detachment and new reference confirmed")
            for label in ("同意接收面试预约邮件","撤销面试邮件授权","同意人才储备联系","撤销授权"):
                with page.expect_response("**/api/portal/consent") as consent:
                    click(label)
                assert consent.value.json()["code"]==0
            page.get_by_label("新版简历正文",exact=False).fill("Synthetic supplemental experience")
            with page.expect_response("**/api/portal/supplement") as saved:
                click("提交补件")
            assert saved.value.json()["code"]==0
            page.get_by_text("本次应聘已保存新材料版本").wait_for()
            page.once("dialog",lambda dialog:dialog.accept())
            with page.expect_response("**/api/portal/withdraw/*") as removed:
                click("撤回本次应聘")
            assert removed.value.json()["code"]==0
            page.get_by_text("已撤回应聘",exact=True).first.wait_for()
            event("Independent consent grants and revocations, supplement and withdrawal confirmed")
            with psycopg.connect(**db) as independent:
                assert independent.execute("SELECT count(*) FROM t_portal_access WHERE email=%s AND account_id IS NULL AND contact_version=2",(NEW_EMAIL,)).fetchone()==(1,)
                row=independent.execute("""
                    SELECT i.original_form_revision_id,i.form_revision_id,i.notice_version,i.form_answers,
                           i.prior_form_answers::text LIKE '%%synthetic project%%',i.status,a.stage
                    FROM t_portal_intake i JOIN t_application a ON a.portal_access_id=i.access_id
                """).fetchall()
                assert row==[(old,new,2,{"TRACK":"B","CITY":"上海"},True,"ACCEPTED","WITHDRAWN")]
                assert independent.execute("SELECT count(*) FROM t_application WHERE entry_mode='CAREERS'").fetchone()[0]==1
                assert independent.execute("SELECT count(*) FROM t_interview_invite_item").fetchone()[0]==0
                assert independent.execute("SELECT count(*) FROM t_portal_account WHERE session_hash IS NOT NULL").fetchone()[0]==0
            assert not denied and MAILBOX.empty()
            event("Logout and independent SQL evidence confirmed. No external requests or invitation tasks.")
            (PRIVATE/"candidate-result.json").write_text(json.dumps(checkpoints,indent=2),encoding="utf-8")
        except Exception as failure:
            print("Browser failure:",type(failure).__name__,"safe assertion step",len(checkpoints),flush=True)
            raise
        finally:
            browser.close()


def main():
    if not __debug__:
        raise RuntimeError("Assertions must be enabled")
    parser=argparse.ArgumentParser()
    parser.add_argument("package",type=Path)
    args=parser.parse_args()
    package=args.package.resolve(strict=True)
    PRIVATE.mkdir(mode=0o700,parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(dir=PRIVATE) as work, local_mail() as port:
        folder=Path(work)
        preview.ROOT=folder
        preview.JAR=package/"server.jar"
        preview.DIST=package/"web"
        verify_postgres.HERE=folder/"database"
        verify_postgres.HERE.mkdir()
        shutil.copyfile(package/"baseline.sql",verify_postgres.HERE/"baseline.sql")
        # Protected by fixture-only connection settings; no default dev datastore is used.
        preview.run("Aa1!" + secrets.token_hex(8), False, demo_data=True, mail_port=port, on_ready=exercise)


if __name__=="__main__":
    main()
