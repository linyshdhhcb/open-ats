"""Check the two production bundles, using only synthetic responses in an isolated browser context."""
import argparse
from pathlib import Path
import re
import sys
from urllib.parse import urlsplit

from playwright.sync_api import sync_playwright, expect

ORIGIN = "https://openats.invalid"
BOARD = "/application/application-board.vue"
TOKEN = "synthetic-browser"


def install_routes(page, dist, api):
    failures = []
    page.on("pageerror", lambda error: failures.append(type(error).__name__))
    page.set_default_timeout(15000)

    def route(request):
        url = urlsplit(request.request.url)
        if url.scheme != "https" or url.netloc != "openats.invalid":
            failures.append("External request")
            return request.abort()
        if url.path.startswith("/api/"):
            body = request.request.post_data_json if request.request.post_data else {}
            data = api(url.path[4:], body)
            if data is None:
                failures.append("Unexpected request to " + url.path)
                return request.abort()
            return request.fulfill(json={"code": 0, "ok": True, "data": data})
        asset = (dist / (url.path.lstrip("/") or "index.html")).resolve()
        if not asset.is_relative_to(dist) or not asset.is_file():
            failures.append("Missing asset " + url.path)
            return request.fulfill(status=404)
        mime = {".js": "application/javascript", ".mjs": "application/javascript",
                ".css": "text/css", ".html": "text/html; charset=utf-8", ".svg": "image/svg+xml"}
        return request.fulfill(path=asset, content_type=mime.get(asset.suffix))

    page.route("**/*", route)
    return failures


def finish(page, screenshot):
    if screenshot is not None:
        page.screenshot(path=screenshot)
    page.close()


def employee(browser, dist, permission, screenshot=None):
    # No real employee or service. The fixture independently supplies the menu and business grants.
    page = browser.new_page(viewport={"width": 1280, "height": 850}, service_workers="block")
    page.add_init_script("localStorage.setItem('openats_user_token','synthetic-browser')")
    menu = [
        dict(menuId=50, parentId=0, menuType=1, menuName="招聘管理", visibleFlag=True),
        dict(menuId=340, parentId=50, menuType=2, menuName="招聘看板", path="/application",
             component=BOARD, visibleFlag=True),
        dict(menuId=109, parentId=50, menuType=2, menuName="Old", path="/old-menu",
             component="/settings/config/config-list.vue", visibleFlag=True),
        dict(menuId=999, parentId=50, menuType=2, menuName="Unknown", path="/unknown",
             component="/missing/unregistered.vue", visibleFlag=True),
    ]
    for button, action in [(401, "formRead"), (402, "formEdit"), (403, "formPublish")]:
        if permission == "no-menu" and button == 403:
            continue
        menu.append(dict(menuId=button, parentId=340, menuType=3, webPerms="application:" + action,
                         menuName=action, visibleFlag=True))
    actions = ["FORM_READ", "FORM_EDIT"]
    if permission != "no-grant":
        actions.append("FORM_PUBLISH")
    rows, writes = [], []

    def reply(path, body):
        if path == "/login/getLoginInfo":
            return dict(token=TOKEN, employeeId=12, departmentId=45, menuList=menu,
                        actualName="Fixture", administratorFlag=False)
        if path == "/support/message/getUnreadCount":
            return 0
        if path == "/recruiting/context":
            return dict(companies=[dict(companyId=9, companyName="Test", departmentIds=[45], configActions=actions,
                        assignments=[dict(assignmentId=42, companyId=9, employeeId=12, departmentId=None,
                                          status="ACTIVE", roleCode="R02", actions=["MANAGE_ASSIGNMENTS"], fields=[])])])
        if path == "/application/forms/history":
            return rows
        if path == "/application/forms/save":
            writes.append(body)
            rows.append(dict(formRevisionId=71, revision=1, version=1, status="DRAFT", definition=body["definition"]))
            return rows[0]
        if path == "/application/forms/publish":
            writes.append(body)
            rows[0].update(status="PUBLISHED", version=2)
            return rows[0]

    failures = install_routes(page, dist, reply)
    page.goto(ORIGIN + "/index.html#/application", wait_until="networkidle")
    page.get_by_role("button", name="招聘表单", exact=True).click()
    drawer = page.locator(".ant-drawer-content").first
    expect(drawer.get_by_role("button", name="添加字段")).to_be_visible()
    publish = drawer.get_by_role("button", name="发布表单", exact=True)
    if permission != "full":
        expect(publish).to_have_count(0)
        assert not writes
    else:
        drawer.get_by_role("button", name="添加字段").click()
        drawer.get_by_placeholder("字段编号").fill("AREA")
        for language, name in [("简体中文", "方向"), ("繁體中文", "方向"), ("English", "Area")]:
            drawer.get_by_role("tab", name=language, exact=True).click()
            drawer.locator("textarea").first.fill("Test " + language)
            drawer.get_by_placeholder("字段名称").fill(name)
        drawer.get_by_role("button", name="保存为新草稿").click()
        expect(publish).to_be_enabled()
        publish.click()
        expect(page.locator(".ant-popconfirm-buttons")).to_be_visible()
        assert len(writes) == 1 and writes[0]["expectedRevision"] == 0
        page.locator(".ant-popconfirm-buttons .ant-btn-primary").click()
        expect(drawer.get_by_text("v1 · 已发布", exact=True).first).to_be_visible()
        assert len(writes) == 2 and writes[1]["formRevisionId"] == 71 and writes[1]["expectedVersion"] == 1
        assert all(item["companyId"] == 9 and item["requestId"] for item in writes)
        for path in ("old-menu", "unknown"):
            page.goto(ORIGIN + "/index.html#/" + path)
            expect(page.get_by_text("对不起，您访问的内容不存在！", exact=True)).to_be_visible()
    assert not failures, failures
    finish(page, screenshot)


def translation(value):
    return {lang: value for lang in ("zh_CN", "zh_TW", "en_US")}


def applicant(browser, dist, width, screenshot=None):
    page = browser.new_page(viewport={"width": width, "height": 880}, service_workers="block")
    fields = []
    for kind in ("SHORT", "LONG", "NUMBER", "DATE", "SINGLE", "MULTI"):
        field = dict(key=kind, type=kind, label=translation(kind), required=True)
        if kind in ("SHORT", "LONG"):
            field["maxLength"] = 150
        if kind in ("SINGLE", "MULTI"):
            field["options"] = [dict(key="OPT", label=translation(kind + "-OPT"))]
        fields.append(field)
    form = dict(formRevisionId=71, revision=3, definition=dict(fields=fields, notice=translation("Fixture notice")))
    draft = dict(publicationId=10, revision=1, status="DRAFT", answers={"name": "Test Applicant"},
                 form=dict(title="Offline", publicationId=10, category="SOCIAL", requiredFields=[], resumeOptional=True),
                 questionnaire=form, formAnswers={})
    submissions = []

    def reply(path, body):
        if path == "/portal/submit":
            submissions.append(body)
            return dict(publicationId=10, status="REVIEW", revision=2, receipt="WEB-123")
        return {"/careers/jobs": [], "/portal/account/site": {}, "/portal/verify": "test",
                "/portal/profile": {"email": "candidate@example.invalid", "publicationId": 10},
                "/portal/intake": draft}.get(path)

    failures = install_routes(page, dist, reply)
    page.goto(ORIGIN + "/careers.html?portal=1", wait_until="networkidle")
    page.get_by_label("访问码", exact=True).fill("fixture")
    page.get_by_label("邮件核验码", exact=True).fill("sample")
    page.get_by_role("button", name="核验并进入").click()
    next_step = page.get_by_role("button", name="下一步", exact=True)
    next_step.click()
    assert not submissions
    page.locator('[data-field="SHORT"] input').fill("Sample")
    page.locator('[data-field="LONG"] textarea').fill("Synthetic answer")
    page.locator('[data-field="NUMBER"] input').fill("12")
    page.locator('[data-field="DATE"] input').click()
    page.locator(".ant-picker-dropdown:visible .ant-picker-today-btn").click()
    page.get_by_role("radio", name="SINGLE-OPT").check()
    page.get_by_role("checkbox", name="MULTI-OPT").check()
    assert page.evaluate("document.documentElement.scrollWidth <= innerWidth")
    next_step.click()
    submit = page.get_by_role("button", name="正式提交", exact=True)
    submit.click()
    assert not submissions
    page.locator("#intent").check()
    submit.click()
    expect(page.get_by_text("WEB-123", exact=False)).to_be_visible()
    response, = submissions
    assert response["formRevisionId"] == 71 and response["noticeVersion"] == 3 and response["intentConfirmed"]
    values = response["formAnswers"]
    assert re.fullmatch(r"\d{4}-\d{2}-\d{2}", values["DATE"])
    assert values == dict(SHORT="Sample", LONG="Synthetic answer", NUMBER=12, DATE=values["DATE"],
                          SINGLE="OPT", MULTI=["OPT"])
    assert not failures, failures
    finish(page, screenshot)


def offer_round(browser, dist, screenshot=None):
    page = browser.new_page(viewport={"width": 390, "height": 880}, service_workers="block")
    offer = dict(offerId=27, contentVersion=3, occupationId=71, version=4, title="Offer Example",
                 currency="CNY", period="MONTH", amount=1000, location="Test")
    base = dict(applicationId=77, activeVersion=4, email="test@example.invalid", progress=[], options=[], history=[])
    answers = []

    def reply(path, body):
        if path == "/portal/respond":
            answers.append(body)
            return base
        return {"/careers/jobs": [], "/portal/account/site": {}, "/portal/verify": "sample",
                "/portal/profile": dict(base, offer=offer), "/portal/intake": {}}.get(path)

    failures = install_routes(page, dist, reply)
    page.goto(ORIGIN + "/careers.html?portal=1", wait_until="networkidle")
    page.get_by_label("访问码", exact=True).fill("fixture")
    page.get_by_label("邮件核验码", exact=True).fill("sample")
    page.get_by_role("button", name="核验并进入").click()
    expect(page.get_by_text("发放轮次缺失，请刷新后核实录用通知")).to_be_visible()
    expect(page.get_by_text("Offer Example", exact=False)).to_be_visible()
    accept = page.get_by_role("button", name="接受录用", exact=True)
    expect(accept).to_have_count(0)
    assert not answers
    offer["issueSeq"] = 2
    page.get_by_role("button", name="刷新", exact=True).first.click()
    page.once("dialog", lambda dialog: dialog.accept())
    accept.click()
    expect(accept).to_have_count(0)
    assert answers == [dict(offerId=27, contentVersion=3, occupationId=71, version=4, issueSeq=2, decision="ACCEPT")]
    assert not failures, failures
    finish(page, screenshot)


def self_service(browser, dist, reader=False):
    """Synthetic single-application journey. Optional pauses for supervised screen reader checks."""
    page = browser.new_page(viewport={"width": 390, "height": 880}, service_workers="block")
    profile = dict(applicationId=77, activeVersion=4, email="test@example.invalid", progress=[], options=[], history=[])
    claims = []
    def option(number):
        return dict(arrangementVersion=2, roundNo=1, optionId=number, startsAt=f"2031-02-0{number}T02:00:00Z",
                    endsAt=f"2031-02-0{number}T03:00:00Z", zoneId="Asia/Shanghai", location="演示会议室", selected=False)

    def reply(path, body):
        if path == "/portal/supplement":
            claims.append("supplement")
            profile["options"] = [option(1), option(2)]
            return {}
        if path == "/portal/book":
            claims.append(body.copy())
            if body.get("cancel"):
                profile.update(options=[], cancelledRounds=[1], offer=dict(offerId=27, contentVersion=3, occupationId=71,
                    version=4, issueSeq=2, title="数据分析师", currency="CNY", period="MONTH", amount=1000, location="上海"))
            else:
                for item in profile["options"]:
                    item.update(selected=item["optionId"] == body["optionId"], arrangementVersion=item["arrangementVersion"]+1)
            return profile
        if path == "/portal/respond":
            claims.append(body["decision"])
            profile.pop("offer")
            profile.update(joining=dict(offerId=27,version=5,plannedDate="2031-04-08",materialRevision=0,
                                         planConfirmed=False,materialVerified=False))
            return profile
        if path == "/portal/joining":
            claims.append(body["operation"])
            profile["joining"]["planConfirmed"] = True
            return profile
        return {"/careers/jobs": [], "/portal/account/site": {}, "/portal/verify": "sample",
                "/portal/profile": profile, "/portal/intake": {}}.get(path)

    failures = install_routes(page, dist, reply)
    def listen(ms=3000):
        if reader:
            page.wait_for_timeout(ms)
    def press(label, duration=2000):
        button=page.get_by_role("button", name=label, exact=True)
        expect(button).to_be_enabled()
        button.focus()
        listen(duration)
        button.press("Enter")
    if reader:
        page.set_content("<title>OpenATS A34</title><button onclick='this.remove()'>开始自助读屏</button>")
        print("A34 ready",flush=True)
        page.locator("button").wait_for(state="detached",timeout=240000)
    page.goto(ORIGIN + "/careers.html?portal=1", wait_until="networkidle")
    page.get_by_label("访问码",exact=True).fill("fixture")
    page.get_by_label("邮件核验码",exact=True).fill("sample")
    press("核验并进入")
    expect(page.get_by_text("应聘进度",exact=True)).to_be_visible()
    listen()
    field=page.get_by_label("新版简历正文",exact=False)
    field.focus()
    listen()
    field.fill("演示材料")
    page.route("**/api/portal/supplement",lambda route:route.fulfill(status=503),times=1)
    press("提交补件")
    expect(page.get_by_role("alert")).to_contain_text("服务暂不可用")
    listen(4200)
    expect(field).to_have_value("演示材料")
    press("提交补件")
    for n in (1,2):
        slot=page.locator(f"#slot-{n}")
        slot.press("Space")
        listen(4500)
        press("确认预约")
        expect(page.get_by_text("已约",exact=False).first).to_be_visible()
        expect(page.get_by_text("面试预约已更新",exact=True)).to_be_focused()
        listen()
    page.once("dialog",lambda dialog:dialog.accept())
    press("取消本场面试")
    expect(page.get_by_text("已取消本场面试，应聘继续有效。",exact=True)).to_be_focused()
    listen(4300)
    page.once("dialog",lambda dialog:dialog.accept())
    press("接受录用")
    expect(page.get_by_text("入职计划",exact=True)).to_be_visible()
    expect(page.get_by_text("已接受录用，待到岗",exact=True)).to_be_focused()
    listen(4000)
    press("确认计划日")
    expect(page.get_by_text("2031-04-08",exact=False)).to_contain_text("已确认")
    assert not page.get_by_role("button",name="确认到岗").count()
    assert claims==["supplement",dict(optionId=1,arrangementVersion=2),
        dict(optionId=2,previous=1,arrangementVersion=3),dict(optionId=2,arrangementVersion=4,cancel=True),
        "ACCEPT","CONFIRM"], claims
    assert not failures,failures
    listen(3500)
    if reader:
        print("A34 done",flush=True)
        page.set_content("<title>OpenATS A34</title><p>读屏结束</p>")
        listen(30000)
    page.close()


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Assertions must be enabled")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("dist", type=Path)
    parser.add_argument("--channel", default="chrome" if sys.platform == "win32" else None,
                        help="Installed Chromium channel. Defaults to Chrome on Windows, Playwright Chromium elsewhere.")
    args = parser.parse_args()
    dist = args.dist.resolve(strict=True)
    if not all((dist / name).is_file() for name in ("index.html", "careers.html")):
        raise SystemExit("Both compiled entry points are required")
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(channel=args.channel, headless=True, args=["--disable-background-networking"])
        try:
            for permission in ("full", "no-menu", "no-grant"):
                employee(browser, dist, permission)
            for width in (1360, 390):
                applicant(browser, dist, width)
            offer_round(browser, dist)
            self_service(browser, dist)
            print("Compiled entry points: 3 employee and 4 candidate cases passed (synthetic HTTP fixtures).")
        finally:
            browser.close()
