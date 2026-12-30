"""Local bundled UI, fixture network only. python -B tests/v06/brand_browser.py web/dist"""
from pathlib import Path
import json
import sys
from urllib.parse import urlsplit

from playwright.sync_api import sync_playwright, expect

ROOT = Path(sys.argv[1]).resolve(strict=True)
ORIGIN = "http://127.0.0.1:59361"
JOB = dict(title="测试岗位",englishTitle="Sample job",location="上海",category="SOCIAL",
           description="职责",englishDescription="Work",requiredFields=["EDUCATION"],
           resumeOptional=False,disclosePay=True,minimum=1200,maximum=1600,currency="CNY",payPeriod="MONTH")
SITE = dict(name="测试企业",nameTw="測試機構",nameEn="Example",intro="默认文案",
            headline="加入我们",headlineTw="加入我們",headlineEn="Join us",logo="/brand/missing.png")
seen=[]
errors=[]


def respond(route):
    url=urlsplit(route.request.url)
    if not route.request.url.startswith(ORIGIN+"/"):
        errors.append("external connection blocked")
        return route.abort()
    path=url.path
    if path.startswith("/api/"):
        if path=="/api/portal/account/site":
            data=SITE
        elif path=="/api/portal/verify":
            data="synthetic"
        elif path=="/api/portal/request":
            return route.fulfill(json={"code":10001,"msg":"请重新核验"})
        elif path=="/api/portal/profile":
            data=dict(applicationId=9,activeVersion=3,email="sample@example.invalid",noticeVersion="TALENT-1",history=[],
                progress=[dict(label="面试",enteredAt="2030-03-04T08:30:00Z")],
                options=[dict(optionId=525,arrangementVersion=1,roundNo=2,startsAt="2030-03-05T07:00:00Z",
                    endsAt="2030-03-05T08:00:00Z",zoneId="Asia/Shanghai",location="Shanghai",selected=True)],
                offer=dict(offerId=10,contentVersion=1,version=1,issueSeq=1,occupationId=1,title="Offline role",
                    deadline="2030-03-06T09:00:00Z",currency="CNY",period="MONTH",amount=1600,location="Shanghai"))
        elif path=="/api/careers/jobs":
            data=[dict(publicationId=9,revisionNo=1,companyName="Sample",content=json.dumps(JOB))]
        else:
            data={}
        seen.append(path)
        return route.fulfill(json={"code":0,"ok":True,"data":data})
    file=(ROOT/(path.lstrip("/") or "index.html")).resolve()
    if file.is_relative_to(ROOT) and file.is_file():
        types={".js":"text/javascript", ".css":"text/css", ".html":"text/html; charset=utf-8",".svg":"image/svg+xml"}
        return route.fulfill(path=file,content_type=types.get(file.suffix))
    return route.fulfill(status=404,body="")


def check(page,width):
    page.set_viewport_size({"width":width,"height":890})
    for lang,name,headline in (("zh-CN","测试企业","加入我们"),("zh-TW","測試機構","加入我們"),("en","Example","Join us")):
        page.goto(ORIGIN+"/careers.html?lang="+lang)
        expect(page.locator(".brand strong")).to_have_text(name)
        expect(page.locator(".brand img")).to_have_attribute("src","/brand/openats.svg")
        expect(page.locator("h1").first).to_have_text(headline)
        assert page.evaluate("document.documentElement.scrollWidth<=innerWidth")
        page.locator("nav a").nth(1).click()
        page.locator(".job").first.click()
        expect(page.locator("article h2")).to_have_text("Sample job" if lang=="en" else "测试岗位")
        assert "id=9" in page.url
        page.reload()
        expect(page.locator(".brand strong")).to_have_text(name)
        expect(page.locator("article").first).to_contain_text("CNY")
        page.locator(".mast .sign").click()
        expect(page.locator(".access-bg")).to_be_visible()
        assert "login" in page.url
        page.goto(ORIGIN+"/#/login")
        expect(page.locator(".login-brand")).to_contain_text(name)
        expect(page.locator(".login-brand img")).to_have_attribute("src","/brand/openats.svg")
    page.goto(ORIGIN+"/careers.html?portal=1&lang=zh-CN")
    access=page.locator('form[autocomplete="off"]')
    access.locator("input").first.fill("sample-only")
    access.locator("button").first.click()
    expect(page.locator('[role="alert"]')).to_contain_text("请重新核验")
    access.locator("input").last.fill("isolated")
    access.locator("button").last.click()
    slot=page.locator("label[for=slot-525]")
    expect(slot).to_contain_text("Asia/Shanghai")
    expect(slot).to_contain_text("America/New_York")
    page.locator("#slot-525").check()
    for index,lang in ((1,"zh-TW"),(2,"en-US"),(0,"zh-CN")):
        page.locator(".mast .language-select").click()
        page.locator(".ant-select-item-option").nth(index).click()
        when=page.evaluate("lang=>new Date('2030-03-06T09:00:00Z').toLocaleString(lang)",lang)
        expect(page.locator(".access-bg")).to_contain_text(when)
        expect(page.locator(".access-bg")).to_contain_text("1600 CNY")
        expect(page.locator(".access-bg h2").first).to_contain_text("9")
        assert page.locator("#slot-525").is_checked()
    page.goto(ORIGIN+"/careers.html?lang=zh-CN")
    page.locator(".language-select").click()
    page.locator(".ant-select-item-option").nth(1).click()
    expect(page.locator(".brand strong")).to_have_text("測試機構")
    page.reload()
    expect(page.locator(".brand strong")).to_have_text("測試機構")
    assert not errors,errors


if __name__=="__main__":
    with sync_playwright() as p:
        browser=p.chromium.launch()
        page=browser.new_page(timezone_id="America/New_York",locale="en-US")
        page.set_default_timeout(15000)
        expect.set_options(timeout=15000)
        page.route("**/*",respond)
        page.on("pageerror",lambda e:errors.append(str(e)[:100]))
        page.on("console",lambda msg: print(msg.text[:180],flush=True) if msg.type=="error" and "404" not in msg.text else None)
        for width in (1440,390):
            try:
                check(page,width)
            except Exception:
                print(width,page.url,seen[-6:],errors[:4],flush=True)
                raise
        SITE.pop("nameTw")
        page.goto(ORIGIN+"/careers.html?lang=zh-TW")
        expect(page.locator(".brand strong")).to_have_text("测试企业")
        SITE.clear()
        page.reload()
        expect(page.locator(".brand strong")).to_have_text("OpenATS")
        assert "/api/portal/account/site" in seen and not errors, errors
        browser.close()
        print("Chromium branding checks passed at 1440 and 390 in three languages (fixture API).")
