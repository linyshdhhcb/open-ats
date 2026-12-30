"""Browser check of the compiled candidate page. Synthetic API responses only, no external connections."""
from pathlib import Path
from urllib.parse import urlsplit
import sys
from playwright.sync_api import sync_playwright

ORIGIN = "https://openats.invalid"


def label(value):
    return {lang: value for lang in ("zh_CN", "zh_TW", "en_US")}


def exercise(browser, web, size):
    page = browser.new_page(viewport={"width": size, "height": 940}, service_workers="block")
    page.set_default_timeout(15000)
    old = dict(key="OLD", label=label("原稿问题"), type="SHORT", required=False, maxLength=100)
    parent = dict(key="TRACK", label=label("方向"), type="SINGLE", required=True,
                  options=[dict(key="A",label=label("显示追加项")),dict(key="B",label=label("隐藏追加项"))])
    child = dict(key="DETAIL",label=label("追加项"),type="SHORT",maxLength=50,required=True,when={"key":"TRACK","is":"A"})
    draft = dict(publicationId=10, revision=3, status="DRAFT", formChanged=True, answers={"name":"Fixture person"},
                 form=dict(title="Offline internship",publicationId=10,category="INTERN",requiredFields=[],resumeOptional=True),
                 previousForm=dict(formRevisionId=11,revision=1,definition=dict(notice=label("原告知"),fields=[parent,old])),
                 previousAnswers={"OLD":"former answer","TRACK":"A"},formAnswers={"TRACK":"A"},
                 questionnaire=dict(formRevisionId=12,revision=2,definition=dict(notice=label("新版告知"),fields=[parent,child])))
    submissions = []
    unexpected = []

    def handle(route):
        url = urlsplit(route.request.url)
        if url.netloc != "openats.invalid":
            unexpected.append(url.netloc)
            return route.abort()
        if url.path.startswith("/api/"):
            endpoint = url.path[5:]
            data = {
                "careers/jobs": [],
                "portal/account/site": {},
                "portal/verify": "fictional-page",
                "portal/profile": {"email": "example@example.invalid", "publicationId":10},
                "portal/intake": draft,
            }.get(endpoint)
            if endpoint=="portal/submit":
                submissions.append(route.request.post_data_json)
                data = {"publicationId":10, "status":"REVIEW", "revision":4, "receipt":"WEB-1"}
            if data is None:
                unexpected.append(endpoint)
                return route.abort()
            return route.fulfill(json={"code":0, "ok":True, "data":data})
        path = (web / url.path.lstrip("/")).resolve()
        if not path.is_relative_to(web) or not path.is_file():
            return route.fulfill(status=404)
        return route.fulfill(path=path, content_type="application/javascript" if path.suffix==".js" else None)

    page.route("**/*", handle)
    page.goto(ORIGIN + "/careers.html?portal=1", wait_until="networkidle")
    page.get_by_label("访问码",exact=True).fill("fictional-reference")
    page.get_by_label("邮件核验码",exact=True).fill("fixture")
    page.get_by_role("button",name="核验并进入",exact=True).click()
    page.get_by_text("查看原稿",exact=False).first.click()
    page.get_by_text("former answer",exact=True).wait_for()
    page.get_by_label("我已确认新版要求",exact=True).check()
    assert page.get_by_label("姓名",exact=True).input_value()=="Fixture person"
    page.get_by_label("追加项",exact=True).fill("discard when hidden")
    page.get_by_role("radio",name="隐藏追加项").check()
    assert page.get_by_label("追加项",exact=True).count()==0
    evidence = Path("target")/"offline-evidence"
    evidence.mkdir(parents=True,exist_ok=True)
    page.screenshot(path=evidence / f"draft-diff-{size}.png", full_page=True)
    assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")
    page.get_by_role("button",name="下一步",exact=True).click()
    page.locator("#intent").check()
    page.get_by_role("button",name="正式提交",exact=True).click()
    page.get_by_text("WEB-1",exact=False).wait_for()
    submission, = submissions
    assert submission["formRevisionId"]==12 and submission["noticeVersion"]==2 and submission["revision"]==3
    assert submission["formAnswers"]=={"TRACK":"B"} and submission["requestId"]
    assert submission["confirmVersion"] and submission["intentConfirmed"] and not unexpected
    print("Passed draft conversion, hidden answer omission and explicit consent at", size)
    page.close()


if __name__=="__main__":
    if not __debug__:
        raise RuntimeError("Run with assertions enabled")
    with sync_playwright() as driver:
        browser = driver.chromium.launch(channel="chrome",headless=True)
        try:
            for width in (1360,390):
                exercise(browser, Path(sys.argv[1]).resolve(), width)
        finally:
            browser.close()
