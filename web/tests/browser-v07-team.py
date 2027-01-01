"""Production Vue entry with synthetic HTTP. Verify actions and read-only projections."""
import json
import runpy
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

entry = runpy.run_path(str(Path(__file__).with_name("browser-entrypoints.py")))
ORIGIN = entry["ORIGIN"]


def exercise(browser, dist, width, role, bridge=False):
    page = browser.new_page(viewport={"width":width,"height":850}, service_workers="block")
    page.add_init_script("localStorage.setItem('openats_user_token','synthetic-browser')")
    job = dict(openingId=19, departmentId=45, title="Fixture role", pending=1, version=7,
               manage=role=="R04", canTransfer=False, needsOwner=False)
    menu = [dict(menuId=50,parentId=0,menuType=1,menuName="招聘管理",visibleFlag=True),
            dict(menuId=340,parentId=50,menuType=2,menuName="招聘看板",path="/application",component=entry["BOARD"],visibleFlag=True)]
    if role!="R06":
        menu.append(dict(menuId=341,parentId=340,menuType=3,webPerms="application:board",menuName="看板",visibleFlag=True))
    writes = []
    items = []

    def reply(path, body):
        if bridge and path.startswith("/opening/team/"):
            if path.endswith("/write"):
                writes.append(body)
            print(json.dumps(dict(path=path,body=body)),flush=True)
            result=json.loads(input())
            assert result["code"] == 0
            return result["data"]
        if path=="/login/getLoginInfo":
            return dict(token=entry["TOKEN"],employeeId=12,departmentId=45,menuList=menu,actualName="Fixture",administratorFlag=False)
        if path=="/support/message/getUnreadCount":
            return 0
        if path=="/recruiting/context":
            return dict(companies=[dict(companyId=1 if bridge else 9,companyName="Example",departmentIds=[45],configActions=[],
                assignments=[dict(assignmentId=42,companyId=1 if bridge else 9,employeeId=12,departmentId=45,status="ACTIVE",
                                  roleCode=role,actions=["DEPARTMENT_TOTALS" if role=="R06" else "TEAM_COLLABORATE"],fields=[])])])
        if path=="/opening/team/overview":
            return dict(jobs=[] if role=="R06" else [job],totals=[dict(department=45,stage="SCREENING",openings=2,applications=4,overdue=1)] if role=="R06" else [])
        if path=="/opening/team/thread" and role!="R06":
            return dict(manage=job["manage"],people=[],items=items,applications=[81])
        if path=="/opening/team/write" and role=="R04":
            writes.append(body)
            items.append(dict(id=31,body=body["body"],actor=12,target=12,kind="COMMENT",active=True,version=1))
            return 31

    failures = entry["install_routes"](page,dist,reply)
    page.goto(ORIGIN+"/index.html#/application",wait_until="networkidle")
    page.get_by_role("button",name="招聘协作",exact=True).click()
    drawer = page.locator(".ant-drawer-body").last
    if role=="R06":
        expect(drawer.get_by_text("部门汇总",exact=True)).to_be_visible()
        expect(drawer.get_by_text("查看协作")).to_have_count(0)
    else:
        drawer.get_by_text("查看协作",exact=True).click()
        expect(drawer.get_by_text("协作方式")).to_be_visible()
        heading=drawer.locator("h3").first
        expect(heading).to_be_visible()
        back=drawer.get_by_role("button",name="返回列表",exact=True).bounding_box()
        assert heading.bounding_box()["y"] >= back["y"] + back["height"] + 8
        if role=="R04":
            expect(drawer.get_by_text("派单",exact=True)).to_be_visible()
            drawer.locator("textarea").fill("team-fixture")
            drawer.get_by_text("确认提交",exact=True).click()
            expect(drawer.locator("article").filter(has_text="team-fixture")).to_be_visible()
            assert len(writes)==1 and writes[0]["expectedVersion"]==(1 if bridge else 7) and writes[0]["openingId"]==(1 if bridge else 19)
        else:
            expect(drawer.get_by_text("派单",exact=True)).to_have_count(0)
            expect(drawer.get_by_text("职位成员",exact=True)).to_have_count(0)
    assert role=="R04" or not writes
    assert not failures, failures
    assert drawer.evaluate("e=>e.scrollWidth<=e.clientWidth+1")
    page.close()
    print("PASS",width,role,flush=True,file=sys.stderr)


if __name__=="__main__":
    if not __debug__:
        raise SystemExit("Assertions required")
    with sync_playwright() as driver:
        browser=driver.chromium.launch(channel="chrome",headless=True)
        try:
            if "--mvc" in sys.argv:
                exercise(browser,Path(sys.argv[1]).resolve(strict=True),390,"R04",True)
                sys.exit(0)
            for width in (1280,375,390):
                for role in ("R04","R06","R07"):
                    exercise(browser,Path(sys.argv[1]).resolve(strict=True),width,role)
        finally:
            browser.close()
