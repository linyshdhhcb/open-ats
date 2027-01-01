"""Guest-only production entry: real HTTP/SQL, independent browsers, no external mail."""
import json
from pathlib import Path
import secrets
import shutil
import sys
import tempfile
from unittest.mock import patch
from psycopg.types.json import Jsonb

from playwright.sync_api import sync_playwright, expect
import psycopg

sys.path.insert(0,str(Path(__file__).resolve().parent))
from candidate_http import ROOT, MAILBOX, local_mail, fixture_revision, preview, verify_postgres

PRIVATE=ROOT/".runtime/v08-guest"
EMAIL="two-drafts@example.invalid"
ORIGIN="https://employer.example.invalid"


def exercise(url, _port, _names, db):
    first=fixture_revision(db,1)
    assert db["hostaddr"]=="127.0.0.1" and db["user"]=="fixture_app"
    with psycopg.connect(**db) as sql, sync_playwright() as pw:
        browser=pw.chromium.launch(channel="chrome",headless=True,args=["--disable-background-networking"])
        failures=[]
        def local(route):
            if route.request.url.startswith(url+"/"):
                return route.continue_()
            failures.append("non-local request")
            route.abort()
        def page(width):
            p=browser.new_page(viewport=dict(width=width,height=900),service_workers="block")
            p.route("**/*",local)
            p.on("pageerror",lambda err:failures.append(type(err).__name__))
            p.set_default_timeout(16000)
            return p
        def click(p,text):
            button=p.get_by_role("button",name=text,exact=True)
            expect(button).to_be_enabled(timeout=16000)
            button.focus()
            expect(button).to_be_focused()
            button.press("Enter")
        def start(p,email=EMAIL):
            p.goto(url+"/careers.html?page=jobs&lang=zh-CN")
            p.locator("a.job").first.press("Enter")
            click(p,"免注册申请")
            p.get_by_label("联系邮箱",exact=True).fill(email)
            click(p,"开始填写")
            code=p.locator(".guest textarea[readonly]").input_value()
            assert len(code)==64 and code not in p.url
            p.get_by_label("我已保存续填码").check()
            click(p,"继续填写")
            expect(p.get_by_label("姓名",exact=True)).to_be_visible()
            return code
        def resume(p,code):
            p.goto(url+"/careers.html",wait_until="domcontentloaded")
            click(p,"续填与回执")
            p.get_by_label("续填码",exact=True).fill(code)
            click(p,"核验续填码")
            assert code not in p.url
        try:
            from urllib.request import build_opener, ProxyHandler
            client = build_opener(ProxyHandler({}))
            with client.open(url+"/api/careers/embed?lang=en",timeout=20) as response:
                assert response.headers["Content-Security-Policy"].endswith("frame-ancestors "+ORIGIN)
                html=response.read().decode("utf8")
                assert 'target="_blank"' in html and 'Data Analyst' in html and '<form' not in html
                headers={k:response.headers[k] for k in ("Content-Security-Policy","Content-Type")}
            for parent,allowed in ((ORIGIN,True),("https://another.example.invalid",False)):
                framed=browser.new_page(service_workers="block")
                def documents(route):
                    if route.request.url==parent+"/":
                        return route.fulfill(content_type="text/html",body='<iframe src="https://careers.example.invalid/embed"></iframe>')
                    if route.request.url=="https://careers.example.invalid/embed":
                        return route.fulfill(headers=headers,body=html)
                    return route.abort()
                violations=[]
                framed.on("console",lambda msg: violations.append(msg.text) if "frame-ancestors" in msg.text else None)
                framed.route("**/*",documents)
                framed.goto(parent+"/",wait_until="load")
                link=framed.frame_locator("iframe").get_by_text("Data Analyst",exact=False)
                if allowed:
                    expect(link).to_be_visible()
                else:
                    expect(link).to_have_count(0)
                    assert violations, [frame.url for frame in framed.frames]
                framed.close()
            print("PASS embedding policy enforced in Chromium with actual response headers",flush=True)
            p=page(1440)
            p.goto(url+"/careers.html?page=jobs&lang=en")
            p.locator(".filters button").nth(1).click()
            p.locator("a.job").first.press("Enter")
            expect(p.locator(".detail")).to_be_focused()
            p.go_back()
            expect(p.locator("a.job")).to_be_focused()
            expect(p.locator(".filters button").nth(1)).to_have_attribute("aria-pressed","true")
            print("PASS keyboard listing and restored filter",flush=True)
            code=start(p)
            p.get_by_label("姓名",exact=True).fill("访客甲")
            p.get_by_label("教育经历",exact=False).fill("样例学院")
            p.get_by_role("radio",name="项目研究").check()
            with p.expect_response("**/api/portal/save") as saved:
                p.get_by_label("项目简介",exact=True).fill("old answer")
            assert saved.value.json()["code"]==0
            expect(p.get_by_text("草稿已保存",exact=True)).to_be_visible()
            click(p,"退出本次申请")
            expect(p.locator(".guest")).to_have_count(0)
            other=page(375)
            second=start(other)
            assert second!=code and not other.get_by_label("姓名",exact=True).input_value()
            other.route("**/api/portal/save",lambda route:route.abort(),times=1)
            other.get_by_label("姓名",exact=True).fill("访客乙")
            expect(other.get_by_text("保存失败，请核对后重试",exact=True)).to_be_visible(timeout=12000)
            expect(other.get_by_label("姓名",exact=True)).to_have_value("访客乙")
            click(other,"保存草稿")
            expect(other.get_by_text("草稿已保存",exact=True)).to_be_visible()
            click(other,"退出本次申请")
            print("PASS separate drafts, automatic and manual save",flush=True)
            new=fixture_revision(db,2)
            mobile=page(390)
            resume(mobile,code)
            expect(mobile.get_by_label("姓名",exact=True)).to_have_value("访客甲")
            expect(mobile.get_by_text("请先核对并确认表单变化",exact=True)).to_be_visible()
            mobile.get_by_role("radio",name="业务分析").check()
            mobile.get_by_label("意向城市",exact=True).fill("上海")
            mobile.get_by_label("我已确认新版要求").check()
            click(mobile,"下一步")
            expect(mobile.get_by_text("old answer",exact=True)).not_to_be_visible()
            expect(mobile.locator("#intent")).to_be_visible()
            mobile.locator("#intent").press("Space")
            attempts=[]
            def drop_reply(route):
                attempts.append(route.request.post_data_json["requestId"])
                reply=route.fetch()
                assert reply.json()["code"]==0
                route.abort()
            mobile.route("**/api/portal/submit",drop_reply,times=1)
            click(mobile,"正式提交")
            expect(mobile.locator(".guest [role=alert]")).to_be_visible(timeout=15000)
            with mobile.expect_response("**/api/portal/submit") as response:
                click(mobile,"正式提交")
            assert attempts==[response.value.request.post_data_json["requestId"]]
            receipt=response.value.json()["data"]["receipt"]
            expect(mobile.get_by_text(receipt,exact=False)).to_be_visible()
            expect(mobile.get_by_text(receipt,exact=False)).to_be_focused()
            assert mobile.evaluate("document.documentElement.scrollWidth<=innerWidth+1")
            mobile.screenshot(path=PRIVATE/"guest-receipt.png",full_page=True)
            click(mobile,"退出本次申请")
            resume(p,code)
            expect(p.get_by_text(receipt,exact=False)).to_be_visible()
            assert p.get_by_label("姓名",exact=True).count()==0
            print("PASS independent resume, new notice, no resume file, receipt-only return",flush=True)
            sql.execute("UPDATE t_opening SET intake_status='STOPPED' WHERE opening_id=1")
            resume(other,second)
            expect(other.get_by_text("职位已停止收件，草稿只读",exact=True)).to_be_visible()
            assert "访客乙" in other.locator(".guest").inner_text()
            click(other,"放弃草稿")
            click(other,"确认放弃")
            expect(other.locator(".guest")).to_have_count(0)
            assert sql.execute("SELECT count(*) FROM t_guest_access WHERE revoked_at IS NOT NULL").fetchone()==(1,)
            assert sql.execute("SELECT count(*) FROM t_portal_account").fetchone()==(0,)
            assert sql.execute("""SELECT i.original_form_revision_id,i.form_revision_id,i.form_answers,
                r.resume_text,r.asset_id FROM t_portal_intake i JOIN t_application a ON a.portal_access_id=i.access_id
                JOIN t_resume r ON r.resume_id=a.resume_id""").fetchall()==[(first,new,{"TRACK":"B","CITY":"上海"},None,None)]
            assert MAILBOX.empty() and not failures, failures
            print("PASS inactive read-only, discard, SQL, no outbound messages",flush=True)
            sql.execute("UPDATE t_opening SET intake_status='ACCEPTING' WHERE opening_id=1")
            sql.execute("""UPDATE t_opening_publication SET content=jsonb_set(content,'{resumeOptional}','false')
                            WHERE opening_id=1""")
            hard=page(375)
            token=start(hard,"required@example.invalid")
            click(hard,"下一步")
            expect(hard.get_by_label("姓名",exact=True)).to_be_focused()
            hard.get_by_label("姓名",exact=True).fill("访客丙")
            for lang in ("English","繁體中文","简体中文"):
                hard.locator(".language-select").click()
                hard.locator(".ant-select-item-option").filter(has_text=lang).click()
                assert hard.evaluate("document.documentElement.scrollWidth<=innerWidth+1")
            expect(hard.get_by_label("姓名",exact=True)).to_have_value("访客丙")
            hard.get_by_label("教育经历",exact=False).fill("样例学校")
            hard.get_by_role("radio",name="业务分析").check()
            hard.get_by_label("意向城市",exact=True).fill("上海")
            sample=page(800)
            sample.set_content("<p>Fictional resume</p>")
            pdf=sample.pdf()
            sample.close()
            with hard.expect_response("**/api/portal/upload") as uploaded:
                hard.locator('input[type=file]').set_input_files(dict(name="fixture.pdf",mimeType="application/pdf",buffer=pdf))
            assert uploaded.value.json()["code"]==0
            expect(hard.get_by_text("fixture.pdf",exact=False)).to_be_visible()
            click(hard,"保存草稿")
            expect(hard.get_by_text("草稿已保存",exact=True)).to_be_visible()
            click(hard,"退出本次申请")
            expect(hard.locator(".guest")).to_have_count(0)
            sql.execute("UPDATE t_resume_asset SET expires_at=now()-interval '1 minute' WHERE portal_access_id IS NOT NULL")
            resume(hard,token)
            expect(hard.get_by_text("PDF 已过期",exact=False)).to_be_visible()
            expect(hard.get_by_label("姓名",exact=True)).to_have_value("访客丙")
            click(hard,"下一步")
            hard.locator("#intent").press("Space")
            click(hard,"正式提交")
            expect(hard.get_by_text("请填写简历正文或上传 PDF",exact=False)).to_be_visible()
            click(hard,"返回修改")
            hard.get_by_label("简历正文",exact=False).fill("Sample experience")
            click(hard,"下一步")
            hard.locator("#intent").press("Space")
            click(hard,"正式提交")
            expect(hard.get_by_text("WEB-",exact=False)).to_be_focused()
            assert MAILBOX.empty() and not failures
            print("PASS required resume, expired PDF, text fallback, language switching and focus",flush=True)
            def label(s):
                return dict(zh_CN=s,zh_TW=s,en_US=s)
            definition=dict(fields=[dict(key="SHIFT",type="SINGLE",label=label("可工作班段"),required=True,
                options=[dict(key="DAY",label=label("早班")),dict(key="NIGHT",label=label("晚班"))])],
                notice=label("仅用于本次应聘"))
            shift=sql.execute("""
                INSERT INTO t_form_revision(company_id,kind,code,revision,version,status,definition,created_by,
                  created_assignment_id,save_request,save_digest,published_by,published_assignment_id,published_at,
                  publish_request,publish_digest)
                SELECT company_id,kind,'HOURLY',1,version,status,%s,created_by,created_assignment_id,
                  'hourly-save',save_digest,published_by,published_assignment_id,now(),'hourly-publish',publish_digest
                FROM t_form_revision WHERE form_revision_id=%s RETURNING form_revision_id""",(Jsonb(definition),new)).fetchone()[0]
            for category in ("CAMPUS","INTERN","HOURLY"):
                current=sql.execute("""UPDATE t_opening_publication SET withdrawn_at=now(),withdrawn_by=created_by
                    WHERE opening_id=1 AND withdrawn_at IS NULL RETURNING publication_id""").fetchone()[0]
                hourly=category=="HOURLY"
                config=dict(category=category,resumeOptional=True,requiredFields=[] if hourly else ["EDUCATION"])
                pub=sql.execute("""INSERT INTO t_opening_publication(company_id,opening_id,period_id,revision_no,
                    created_by,starts_at,ends_at,content,form_revision_id)
                    SELECT company_id,opening_id,period_id,revision_no,created_by,starts_at,ends_at,content || %s,%s
                    FROM t_opening_publication WHERE publication_id=%s RETURNING publication_id""",
                    (Jsonb(config),shift if hourly else None,current)).fetchone()[0]
                job=page(390)
                start(job,category.lower()+"@example.invalid")
                assert job.get_by_label("工作经历",exact=False).count()==0
                job.get_by_label("姓名",exact=True).fill("虚构申请人")
                if hourly:
                    assert job.get_by_label("教育经历",exact=False).count()==0
                    job.get_by_role("radio",name="晚班").check()
                else:
                    job.get_by_label("教育经历",exact=False).fill("样例学院")
                click(job,"下一步")
                job.locator("#intent").press("Space")
                click(job,"正式提交")
                expect(job.get_by_text("WEB-",exact=False)).to_be_focused(timeout=15000)
                row=sql.execute("SELECT form_answers FROM t_portal_intake WHERE publication_id=%s AND submitted_at IS NOT NULL",(pub,)).fetchone()
                assert row and (row[0]=={"SHIFT":"NIGHT"} if hourly else not row[0])
                job.close()
                print("PASS distinct publication",category,flush=True)
            assert MAILBOX.empty() and not failures
        finally:
            browser.close()


def main(package):
    PRIVATE.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(dir=PRIVATE) as temp, local_mail() as port:
        preview.ROOT=Path(temp)
        preview.JAR=package/"server.jar"
        preview.DIST=package/"web"
        verify_postgres.HERE=preview.ROOT/"database"
        verify_postgres.HERE.mkdir()
        shutil.copyfile(package/"baseline.sql",verify_postgres.HERE/"baseline.sql")
        seed=preview.seed
        def with_embedding(db, secret, env, *args, **kwargs):
            result=seed(db, secret, env, *args, **kwargs)
            config=json.loads(env["SPRING_APPLICATION_JSON"])
            config["openats"]["careers"]={"embed-origins":[ORIGIN]}
            env["SPRING_APPLICATION_JSON"]=json.dumps(config)
            return result
        with patch.object(preview,"seed",with_embedding):
            preview.run("Aa1!"+secrets.token_hex(8),False,demo_data=True,mail_port=port,on_ready=exercise)


if __name__=="__main__":
    if not __debug__:
        raise RuntimeError("Assertions required")
    main(Path(sys.argv[1]).resolve(strict=True))
