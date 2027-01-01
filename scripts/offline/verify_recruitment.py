"""V56/V57. Only runs as a child of OfflineRecruitmentIT. No live server or login secrets."""
from datetime import datetime, timedelta, timezone
import json
from pathlib import Path
import sys
from urllib.parse import parse_qs, urlsplit

from playwright.sync_api import sync_playwright

ORIGIN = "http://openats.invalid"


def send(actor, path, data=None, method="POST"):
    print(json.dumps({"actor": actor, "method": method, "path": path, "data": data or {}}), flush=True)
    return json.loads(input())


def capture(page, mode, step):
    evidence=Path("target/offline-evidence")
    evidence.mkdir(parents=True,exist_ok=True)
    page.screenshot(path=evidence / (mode+"-"+step+".png"), full_page=True, animations="disabled")


def save(page, mode, label, endpoint, step):
    modal=page.locator(".ant-modal:visible").last
    capture(page,mode,step)
    with page.expect_response("**/api/"+endpoint,timeout=15000) as received:
        modal.get_by_role("button",name=label,exact=True).click()
    result=received.value.json()
    assert result.get("code")==0, (step,result.get("code"),result.get("msg"))
    modal.wait_for(state="hidden",timeout=10000)
    print("PASS browser button",mode,label,flush=True,file=sys.stderr)
    return result["data"]


def create_opening(page, sample):
    mode=sample["mode"]
    try:
        page.get_by_role("button",name="新建职位").click()
        dialog=page.locator(".ant-modal:visible").last
        dialog.get_by_placeholder("请输入职位名称").fill("Offline Analyst")
        dialog.get_by_placeholder("城市、办公地点或门店").fill("Local office")
        picker=dialog.locator(".ant-select").filter(has_text="搜索姓名、部门或编号")
        picker.locator(".ant-select-selector").click()
        option=page.locator(".ant-select-dropdown:visible .ant-select-item-option-content").filter(
                has_text="#"+str(sample["owner"]))
        option.first.click(timeout=10000)
        return save(page,mode,"创建职位","opening/create","create")
    except Exception:
        capture(page,mode,"failed-create")
        raise


def register(page, sample):
    mode=sample["mode"]
    try:
        page.get_by_role("button",name="手录应聘").click()
        dialog=page.locator(".ant-modal:visible").last
        dialog.get_by_label("候选人姓名",exact=True).fill("Offline Candidate")
        dialog.locator(".ant-select-selector").first.click()
        page.locator(".ant-select-dropdown:visible").get_by_text("员工推荐",exact=True).first.click()
        dialog.get_by_label("邮箱",exact=True).fill("offline@example.invalid")
        dialog.get_by_label("简历正文",exact=True).fill("Synthetic profile")
        date=dialog.locator(".ant-picker input").first
        date.click()
        page.locator(".ant-picker-dropdown:visible .ant-picker-today-btn").click()
        dialog.get_by_placeholder("填写凭证编号，无需粘贴原文").fill("manual-proof")
        dialog.get_by_text("已确认候选人本人有意应聘此职位",exact=True).click()
        return save(page,mode,"确认登记","application/register","register")
    except Exception:
        capture(page,mode,"failed-register")
        raise


def advance(page, sample):
    mode=sample["mode"]
    try:
        page.get_by_role("button",name="推进到面试",exact=True).first.click()
        dialog=page.locator(".ant-modal:visible").last
        dialog.get_by_placeholder("请勿填写联系方式等敏感信息").fill("Ready")
        return save(page,mode,"确认推进","application/advance","advance")
    except Exception:
        capture(page,mode,"failed-advance")
        raise


def exercise(browser, web, sample):
    company, owner = sample["company"], sample["owner"]
    mode = sample["mode"]
    seen = []
    failures = []
    staff = "first" if mode=="SINGLE" else "owner"

    def intercept(route):
        url = urlsplit(route.request.url)
        if url.netloc != "openats.invalid":
            failures.append("unexpected outbound request")
            return route.abort()
        if url.path.startswith("/api/"):
            path = url.path[4:]
            body = route.request.post_data_json if route.request.post_data else {}
            if route.request.method == "GET":
                body = {key: values[0] for key, values in parse_qs(url.query).items()}
            actor = route.request.headers.get("x-fixture-actor", staff)
            result = send(actor, path, body, route.request.method)
            seen.append(path)
            return route.fulfill(json=result)
        file = (web / (url.path.lstrip("/") or "index.html")).resolve()
        if not file.is_relative_to(web) or not file.is_file():
            return route.fulfill(status=404)
        if file.suffix in (".js",".mjs"):
            return route.fulfill(path=file,content_type="application/javascript")
        return route.fulfill(path=file)

    page = browser.new_page(viewport={"width": 1440, "height": 960}, service_workers="block")
    page.route("**/*", intercept)
    # Opaque fixture marker only. No server session is sent into the browser.
    page.add_init_script("localStorage.setItem('openats_user_token','synthetic-browser')")
    page.set_default_timeout(30000)
    page.on("pageerror", lambda error: print("UI", str(error)[:180], file=sys.stderr, flush=True))
    page.goto(ORIGIN + "/#/opening/list", wait_until="networkidle")

    def call(path, body=None, actor=None, *, reject=False, method="POST"):
        if actor is None:
            actor=staff
        response = page.evaluate("""async ({path,body,actor,method}) => {
            const reply = await fetch('/api/' + path, { method,
                headers: {'Content-Type':'application/json','X-Fixture-Actor':actor},
                body: method === 'POST' ? JSON.stringify(body ?? {}) : undefined });
            return reply.json();
        }""", {"path": path, "body": body, "actor": actor, "method": method})
        if reject:
            assert response["code"] != 0 and not response.get("data"), (path, "denial required")
        else:
            assert response["code"] == 0, (path, response.get("code"), response.get("msg"))
        return response.get("data")

    def screen(path, text):
        page.goto(ORIGIN + "/#/" + path, wait_until="networkidle")
        page.reload(wait_until="networkidle")
        evidence=Path("target")/"offline-evidence"
        evidence.mkdir(parents=True,exist_ok=True)
        try:
            page.get_by_text(text, exact=False).first.wait_for(state="visible", timeout=10000)
        finally:
            page.screenshot(path=evidence / (mode+"-"+path.replace("/","-")+".png"),full_page=True)
        print("Verified UI", mode, path, file=sys.stderr, flush=True)

    job = create_opening(page, sample)
    opening = job["openingId"]
    screen("opening/list", "Offline Analyst")
    screen("candidate", "手录应聘")
    candidate = register(page, sample)
    app = candidate["applicationId"]
    screen("candidate", "Offline Candidate")
    panel = "application/screen/panel/" + str(app)
    context = call(panel)
    call("application/screen/dispatch", dict(applicationId=app, visitId=context["visitId"],
         resumeId=context["resumeId"], roundId=0, employees=[sample["interviewer"],sample["lead"]] if mode=="SINGLE" else [sample["interviewer"]], summary=["数据分析"], approved=True))
    task, = call("application/screen/mine", actor="interviewer")
    call("application/screen/rate", dict(taskId=task["taskId"], version=1, score=4, comment="Meets role", submit=True),
         "interviewer")
    if mode=="SINGLE":
        other,=call("application/screen/mine",actor="reviewer")
        assert "Meets role" not in str(other) and "Offline Candidate" not in str(other)
        rate = dict(taskId=other["taskId"],version=1,score=3,comment="Draft",submit=False)
        call("application/screen/rate",rate,"reviewer")
        assert "Meets role" not in str(call(panel))
        call("opening/team/write",dict(openingId=opening,applicationId=app,kind="COMMENT",body="handover",
             expectedVersion=job["version"],requestId="team-note"))
        command = dict(batchId="offline",preview=True,items=[dict(openingId=opening,expectedVersion=job["version"],
            previousAssignmentId=sample["initialAssignment"],ownerEmployeeId=sample["successor"],
            reason="transfer",requestId="handover")])
        preview,=call("opening/team/handoff",command,"reviewer")
        assert preview["allowed"],preview
        command["preview"]=False
        done,=call("opening/team/handoff",command,"reviewer")
        assert done["state"]=="DONE",done
        call(panel,actor="first",reject=True)
        staff="owner"
        call("application/screen/rate",dict(rate,version=2,submit=True,comment="Ready"),"reviewer")
    round_id = call(panel)["history"][0]["round"]["roundId"]
    call("application/screen/review", dict(applicationId=app, roundId=round_id, decision="PASS", basis="screened"))
    screen("application", "推进到面试")
    visit = advance(page, sample)
    for n in (1, 2):
        planned = call("interview/schedule", dict(applicationId=app, expectedVersion=2,
                       interviewerEmployeeId=sample["interviewer"], startLocal=f"2025-02-0{n}T10:00:00",
                       endLocal=f"2025-02-0{n}T11:00:00", zoneId="Asia/Shanghai", location="Meeting room",
                       requestId=f"schedule-{n}", flowVersion=1, visitId=visit["visitId"], roundNo=n))
        present = call("interview/result", dict(participationId=planned["participationId"], expectedVersion=1,
                     requestId=f"attendance-{n}", operation="ATTENDANCE", attendance="PRESENT",
                     actualAt=f"2025-02-0{n}T02:00:00Z"))
        review = dict(participationId=present["participationId"], expectedVersion=present["version"],
                      requestId=f"score-{n}", operation="EVALUATION", conclusion="Reviewed", score=4)
        call("interview/result", review, reject=True)
        call("interview/result", review, "interviewer")
    screen("interview", "Offline Analyst")
    draft = call("offer/create", dict(applicationId=app, expectedVersion=visit["version"], seatId=job["seatIds"][0],
                                      flowVersion=visit["flowVersion"], visitId=visit["visitId"],
                 amount="17000.00", currency="CNY", period="MONTH", agreedDate="2035-03-12", requestId="draft"))
    offer = draft["offerId"]
    issue = dict(offerId=offer, expectedVersion=1, contentVersion=1, ruleVersion="f1", requestId="issue")
    if mode == "SINGLE":
        call("offer/issue", issue, reject=True)
        assert not call("offer/reviewOptions/" + str(offer), method="GET")["reviewers"]
        reviewers = send("manager", "/fixture/reviewer")
        request = dict(issue, roundNo=0, taskVersion=0, reason="Verify terms", reviewerAssignment=reviewers["self"])
        call("offer/submitReview", request, reject=True)
        request["reviewerAssignment"] = reviewers["reviewer"]
        approval = call("offer/submitReview", request)
        decision = dict(decision="APPROVED", offerId=offer, contentVersion=1, taskVersion=1,
                        roundNo=approval["roundNo"], ruleVersion="f1", requestId="decision")
        work = dict(companyId=company, scope="MINE", kind="OFFER", pageNum=1, pageSize=10)
        assert call("workbench/queryPage", work, "reviewer")["total"] == 1
        call("offer/decide", decision, reject=True)
        call("offer/decide", decision, "reviewer")
        assert call("workbench/queryPage", work, "reviewer")["total"] == 0
    sent = call("offer/issue", issue)
    assert call("offer/issue", issue) == sent
    common = dict(offerId=offer, occupationId=sent["occupationId"], contentVersion=1, evidence="Offline verification")
    call("offer/respondOffline", dict(common, expectedVersion=2, requestId="accept", decision="ACCEPT",
                                       issueSeq=1, respondedAt=sent["issuedAt"]))
    detail = call("offer/detail/" + str(offer), method="GET")
    for operation in ("MANUAL", "RECEIVED"):
        call("offer/handoff", dict(companyId=company, offerId=offer, version=3, operation=operation, evidence="Paper receipt"))
    day = datetime.fromisoformat(sent["issuedAt"]).astimezone(timezone(timedelta(hours=8))).date()
    arrival = dict(common, expectedVersion=3, requestId="joined", actualDate=day.isoformat(), onboardingId=detail["onboardingId"])
    receipt = call("offer/confirmArrival", arrival)
    assert receipt == call("offer/confirmArrival", arrival)
    seats = call("opening/detail/" + str(opening), method="GET")
    assert seats["arrivedCount"] == 1 and seats["idleCount"] == 0 and seats["effectiveCount"] == 1
    report = call("application/report/query", dict(company=company, openings=[opening], start="2025-01-01", end="2099-01-01"))
    assert all(report["result"][key] == 1 for key in ("applications", "people", "accepted", "arrivals"))
    screen("offer", "Offline Analyst")
    if mode == "EXEMPT":
        # A separate R02 fixture edits and publishes from the actual compiled UI.
        staff = "manager"
        page.goto(ORIGIN + "/#/application", wait_until="networkidle")
        page.reload(wait_until="networkidle")
        page.get_by_role("button",name="招聘表单",exact=True).click()
        drawer = page.locator(".ant-drawer-content").first
        drawer.get_by_role("button",name="添加字段",exact=True).click()
        drawer.get_by_placeholder("字段编号").fill("TRACK")
        for lang, notice, label in [("简体中文","请核对本次资料","意向方向"),
                                    ("繁體中文","請核對本次資料","意向方向"),
                                    ("English","Check your application","Area of interest")]:
            drawer.get_by_role("tab",name=lang,exact=True).click()
            drawer.locator("textarea").first.fill(notice)
            drawer.get_by_placeholder("字段名称").fill(label)
        drawer.get_by_role("button",name="保存为新草稿",exact=True).click()
        drawer.get_by_role("button",name="发布表单",exact=True).click()
        page.locator(".ant-popconfirm-buttons .ant-btn-primary").click()
        drawer.get_by_text("v1 · 已发布",exact=True).first.wait_for(state="visible")
        page.screenshot(path=Path("target/offline-evidence/form-v1.png"),full_page=True)
        print("Verified form editor and publication",file=sys.stderr,flush=True)
    assert not failures and "/login/getLoginInfo" in seen
    print("Passed browser, MVC and workflow checks", mode, file=sys.stderr, flush=True)
    page.close()


if __name__ == "__main__":
    if not __debug__:
        raise RuntimeError("Run with assertions enabled")
    data = json.loads(input())
    with sync_playwright() as driver:
        client = driver.chromium.launch(channel="chrome", headless=True)
        try:
            exercise(client, Path(sys.argv[1]).resolve(), data)
        finally:
            client.close()
