"""Local Chromium regression for brand conflicts, conditional input, and enterprise delivery."""
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

ROOT=Path(__file__).resolve().parents[2]/".runtime/data-panel"
URL="http://127.0.0.1/data-ui"
LABELS={"zh_CN":"方式","zh_TW":"方式","en_US":"Method"}
GRANT=dict(assignmentId=22,companyId=1,employeeId=3,departmentId=None,status="ACTIVE",
           validUntil="2099-01-01T00:00:00Z",actions=["TRANSFER_EXPORT"],roleCode="R04")
FIELDS=[dict(key="choice",type="SINGLE",label=LABELS,options=[
    dict(key=n,label={lang:n for lang in LABELS}) for n in ["YES","NO"]]),
    dict(key="extra",type="SHORT",label=LABELS,when={"key":"choice","is":"YES"})]


def case(page,width,lang):
    writes=[]
    def prepare(operation):
        page.goto(URL)
        page.evaluate("fixture => window.sample=fixture",dict(operation=operation,actor=3,language=lang,grant=GRANT,
            permissions=["application:brand","recruiting:transfer"],answers={"choice":"YES","extra":"draft"},
            definition={"fields":FIELDS}))
        page.evaluate("""() => {
            window.dataHttp=async (path,body) => {
                if (path==='/application/brand/read') return {code:0,data:{site:{name:'Original'},digest:'a'.repeat(64)}};
                if (path==='/recruiting/transfer/list') return {code:0,data:window.batches||[]};
                window.lastCommand=body;
                if (path==='/application/brand/publish') return {code:10001};
                if (path==='/recruiting/transfer/download') window.batches[0].status='CLAIMED';
                if (path==='/recruiting/transfer/acknowledge') window.batches[0].status='DELIVERED';
                if (path==='/recruiting/transfer/request') {
                    window.batches=[{...body,packageId:'batch-001',status:'READY',validUntil:'2099-01-01T00:00:00Z'}];
                }
                return {code:0};
            };
        }""")
        page.add_style_tag(path=ROOT/"panel.css")
        page.add_script_tag(path=ROOT/"panel.js")
    page.set_viewport_size({"width":width,"height":900})
    prepare("brand")
    page.locator("#app button").first.click()
    drawer=page.locator(".ant-drawer-body")
    expect(drawer.locator("input").first).to_have_value("Original")
    drawer.locator("input").first.fill("Unsaved")
    page.locator(".ant-drawer-footer .ant-btn-primary").click()
    expect(drawer.locator(".ant-alert")).to_be_visible()
    expect(drawer.locator("input").first).to_have_value("Unsaved")
    assert page.evaluate("window.lastCommand.site.name")== "Unsaved"
    drawer.locator(".ant-alert button").click()
    expect(drawer.locator("input").first).to_have_value("Original")
    drawer.locator(".ant-tabs-tab").nth(1).click()
    drawer.locator("input").first.fill("繁中品牌")
    expect(drawer.locator(".preview")).to_contain_text("繁中品牌")
    assert drawer.evaluate("e=>e.scrollWidth<=e.clientWidth+2")
    prepare("fields")
    expect(page.locator("[data-field=extra] input")).to_have_value("draft")
    page.locator(".ant-radio-wrapper").nth(1).click()
    expect(page.locator("[data-field=extra]")).to_have_count(0)
    assert page.evaluate("window.sample.answers")=={"choice":"NO"}
    prepare("transfer")
    page.locator("#app button").first.click()
    drawer.locator("input").fill("team-A")
    drawer.locator(".ant-btn-primary").click()
    page.locator(".ant-popconfirm .ant-btn-primary").click()
    expect(drawer.locator(".ant-list-item")).to_contain_text("batch-001")
    writes.append(page.evaluate("window.lastCommand"))
    drawer.locator(".ant-list-item button").click()
    assert writes[0]["scope"]=="COMPANY_WITH_ORIGINALS"
    assert page.evaluate("window.lastCommand")==dict(companyId=1,assignmentId=22,recipient="team-A",packageId="batch-001")
    receipt=drawer.locator(".ant-list-item input")
    receipt.fill("incomplete")
    expect(drawer.locator(".ant-list-item button")).to_be_disabled()
    receipt.fill("b"*64)
    drawer.locator(".ant-list-item button").click()
    expect(receipt).to_have_count(0)
    assert page.evaluate("window.lastCommand.digest")=="b"*64


if __name__=="__main__":
    with sync_playwright() as pw:
        browser=pw.chromium.launch()
        page=browser.new_page()
        page.set_default_timeout(20000)
        expect.set_options(timeout=15000)
        errors=[]
        page.on("pageerror",lambda error:errors.append(str(error)[:100]))
        page.route("**/*",lambda route:route.fulfill(body='<div id="app"></div>',content_type="text/html")
                   if route.request.url==URL else route.abort())
        try:
            for lang in LABELS:
                for width in (1280,390):
                    print(lang,width,flush=True)
                    case(page,width,lang)
                    assert not errors,errors
        finally:
            if errors:
                print(errors[:3])
            browser.close()
        print("Brand, form and transfer UI: 3 languages × 2 widths passed with controlled responses.")
