"""Exercise the production staff pages for three different responsibilities on small screens."""
import json
import runpy
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

entry = runpy.run_path(str(Path(__file__).with_name("browser-entrypoints.py")))
PROFILES = {
    "R08": ("application","application-board",["board"],"SCREEN_EVALUATE"),
    "R09": ("interview","interview-list",["query","result"],"INTERVIEW_RESULT"),
    "R11": ("offer","offer-list",["review"],"OFFER_APPROVE"),
}


def exercise(browser, dist, width, role, locale):
    page = browser.new_page(viewport={"width":width, "height":860}, service_workers="block")
    page.add_init_script("localStorage.setItem('openats_user_token','synthetic-browser');"
                         f"localStorage.setItem('openats_language','{locale}')")
    lang = {"zh_CN":"zh-CN","en_US":"en-US","zh_TW":"zh-TW"}[locale]
    translations = {} if locale=="zh_CN" else json.loads((Path(__file__).parents[1]/"src/i18n/lang"/lang/"ui.json").read_text("utf8"))
    def tr(s):
        return translations.get(s,s)
    def click(s):
        button = page.get_by_role("button",name=tr(s),exact=True)
        if locale=="en_US":
            expect(button).to_be_enabled()
            button.focus()
            expect(button).to_be_focused()
            button.press("Enter")
        else:
            button.click()
    domain,view,buttons,right=PROFILES[role]
    menu=[dict(menuId=50,parentId=0,menuType=1,menuName="Team",visibleFlag=True),
          dict(menuId=80,parentId=50,menuType=2,menuName="Hiring",path="/"+domain,component=f"/{domain}/{view}.vue",visibleFlag=True)]
    for index,action in enumerate(buttons):
        menu.append(dict(menuId=81+index,parentId=80,menuType=3,menuName=action,webPerms=domain+":"+action,visibleFlag=True))
    writes=[]
    offer=dict(offerId=27,contentVersion=4,roundNo=2,taskVersion=3,title="Engineer",ruleVersion="r1",amount="100",currency="CNY",period="MONTH")
    task=dict(taskId=51,version=1,roundNo=1,summary="Analytics",submitted=False)
    interview=dict(interviewId=1,participationId=2,version=4,attendance="PRESENT",canEvaluate=True,
        openingTitle="Engineer",applicationId=10,openingId=8,visitId=5,flowVersion=1,currentVisit=True,
        participantRole="SCORER",interviewerEmployeeId=12,roundNo=1,zoneId="Asia/Shanghai",localDate="2026-08-01",
        startsAt="2026-08-01T00:00:00Z",endsAt="2026-08-01T01:00:00Z",evaluated=False)
    def reply(path,body):
        if path=="/login/getLoginInfo":
            return dict(token=entry["TOKEN"],employeeId=12,departmentId=45,menuList=menu,actualName="Fixture",administratorFlag=False)
        if path=="/support/message/getUnreadCount":
            return 0
        if path=="/recruiting/context":
            return dict(companies=[dict(companyId=9,companyName="Example",departmentIds=[45],configActions=[],
                assignments=[dict(assignmentId=42,companyId=9,employeeId=12,departmentId=45,status="ACTIVE",
                                  roleCode=role,actions=[right],fields=["SALARY"] if role=="R11" else [])])])
        if path=="/application/screen/mine":
            return [task]
        if path=="/application/screen/rate":
            writes.append(body)
            task.update(version=2,score=body["score"],comment=body["comment"],submitted=True)
            return {}
        if path=="/interview/queryPage":
            return dict(list=[interview],total=1)
        if path=="/interview/reviewSummary":
            return dict(entries=[dict(participationId=3,interviewerEmployeeId=33,score=1,conclusion="Other"),
                                 dict(participationId=2,interviewerEmployeeId=12,score=4,conclusion="Evidence",privateNote="Personal")])
        if path=="/interview/result":
            writes.append(body)
            if body.get("draft"):
                interview.update(version=5,draft=dict(conclusion=body["conclusion"]))
            else:
                interview.update(version=6,draft=None,evaluated=True,canEvaluate=False,canCorrect=True)
            return dict(interviewId=1,participationId=2,version=interview["version"])
        if path=="/offer/myReviews/9":
            return [] if writes else [offer]
        if path=="/offer/review/27/2/3":
            return offer
        if path=="/offer/decide":
            writes.append(body)
            return dict(decision="APPROVED")

    errors=entry["install_routes"](page,dist,reply)
    page.goto(entry["ORIGIN"]+"/index.html#/"+domain,wait_until="networkidle", timeout=60000)
    if role=="R08":
        click("我的简历评估")
        page.locator(".ant-drawer-body button").filter(has_text="51").click()
        page.locator(".ant-drawer-body .ant-radio-wrapper").nth(4).click()
        page.locator(".ant-drawer-body textarea").fill("Evidence")
        click("提交评分")
        page.wait_for_function("() => !document.querySelector('.ant-drawer-body textarea')")
        assert writes == [dict(taskId=51,version=1,score=4,comment="Evidence",submit=True)]
    elif role=="R09":
        click("填写评价")
        modal=page.locator(".ant-modal-content")
        modal.locator("textarea").first.fill("Evidence")
        modal.locator(".ant-checkbox-wrapper").click()
        click("保存草稿")
        click("继续草稿")
        expect(modal.locator("textarea").first).to_have_value("Evidence")
        modal.locator(".ant-radio-button-wrapper").nth(3).click()
        click("提交评价")
        expect(page.get_by_role("button",name=tr("更正评价"),exact=True)).to_be_visible()
        assert len(writes)==2 and writes[0]["draft"] and writes[0]["expectedVersion"]==4
        assert writes[1]["expectedVersion"]==5 and writes[1]["score"]==4
        click("更正评价")
        expect(modal.locator("textarea").first).to_have_value("Evidence")
        expect(modal.locator("textarea").last).to_have_value("Personal")
        expect(modal.locator(".ant-radio-button-wrapper-checked")).to_have_text("4")
        assert len(writes)==2
    else:
        click("详情")
        click("通过审批")
        expect(page.locator(".ant-modal-content")).to_have_count(0)
        assert len(writes)==1 and writes[0]["roundNo"]==2 and writes[0]["taskVersion"]==3
        assert writes[0]["contentVersion"]==4 and writes[0]["decision"]=="APPROVED"
    assert not errors,errors
    assert page.evaluate("document.documentElement.scrollWidth<=innerWidth+1")
    page.close()
    print("PASS",width,locale,role,flush=True)


if __name__=="__main__":
    if not __debug__:
        raise RuntimeError("Assertions required")
    with sync_playwright() as driver:
        browser=driver.chromium.launch(channel="chrome",headless=True)
        try:
            for locale,width in (("zh_CN",375),("zh_TW",390),("en_US",375)):
                for role in PROFILES:
                    exercise(browser,Path(sys.argv[1]).resolve(strict=True),width,role,locale)
        finally:
            browser.close()
