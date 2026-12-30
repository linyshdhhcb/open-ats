"""Run via BrandPanelIT after building the --data panel. Fixture communication uses local stdio."""
import json
from pathlib import Path
import sys
from playwright.sync_api import sync_playwright, expect

ROOT=Path(__file__).resolve().parents[2]/".runtime/data-panel"
URL="http://127.0.0.1/brand"


def api(path, body):
    print(json.dumps(dict(path=path,body=body)),flush=True)
    return json.loads(sys.stdin.readline())


def open_editor(context):
    page=context.new_page()
    page.expose_function("dataHttp",api)
    page.goto(URL)
    page.evaluate("window.sample={operation:'brand',language:'zh_CN',actor:41002,permissions:['application:brand']}")
    page.add_style_tag(path=ROOT/"panel.css")
    page.add_script_tag(path=ROOT/"panel.js")
    page.locator("#app button").first.click()
    page.locator(".ant-drawer-body input").first.wait_for()
    return page


if __name__=="__main__":
    with sync_playwright() as driver:
        browser=driver.chromium.launch()
        ctx=browser.new_context()
        ctx.set_default_timeout(20000)
        ctx.route("**/*",lambda route:route.fulfill(body='<div id="app"></div>',content_type="text/html")
                  if route.request.url==URL else route.abort())
        expect.set_options(timeout=15000)
        try:
            first,second=open_editor(ctx),open_editor(ctx)
            field=".ant-drawer-body input"
            submit=".ant-drawer-footer .ant-btn-primary"
            first.locator(field).first.fill("First")
            second.locator(field).first.fill("Local draft")
            first.locator(submit).click()
            expect(first.locator(submit)).not_to_be_visible()
            second.locator(submit).click()
            expect(second.locator(".ant-alert")).to_be_visible()
            expect(second.locator(field).first).to_have_value("Local draft")
            third=open_editor(ctx)
            expect(third.locator(field).first).to_have_value("First")
            second.locator(".ant-alert button").click()
            expect(second.locator(field).first).to_have_value("First")
            second.locator(field).first.fill("No longer authorized")
            second.locator(submit).click()
            expect(second.locator(".ant-alert")).to_be_visible()
        finally:
            browser.close()
