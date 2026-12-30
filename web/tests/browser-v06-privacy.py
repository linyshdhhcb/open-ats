"""Real Vue and Chromium. Standalone uses stub transport. --mvc connects by stdio to PrivacyPanelIT."""
from pathlib import Path
import json
import sys

from playwright.sync_api import sync_playwright

PANEL = Path(__file__).resolve().parents[2] / ".runtime/privacy-panel"
URL = "http://127.0.0.1/privacy-test"
MVC = "--mvc" in sys.argv


def bridge(path, body):
    print(json.dumps({"path": path, "input": body}), flush=True)
    return json.loads(sys.stdin.readline())


def run(page, sample, size, locale, review, execute, title):
    page.set_viewport_size({"width": size, "height": 800})
    page.goto(URL)
    page.evaluate("sample => window.sample = sample", {
        **sample, "operation": "privacy", "language": locale, "permissions": [
            "privacy:query", "privacy:review", "privacy:execute", "privacy:register"
        ]
    })
    page.add_style_tag(path=PANEL / "panel.css")
    page.add_script_tag(path=PANEL / "panel.js")
    page.get_by_text(title, exact=True).first.wait_for()
    # Wrapped Ant Space previously used a negative bottom margin that obscured the
    # lower edge of the registration button with the table heading.
    assert page.locator(".ant-drawer-body").evaluate("""drawer => {
        const controls = drawer.querySelector('.toolbar');
        const table = drawer.querySelector('.ant-table-wrapper');
        return table.getBoundingClientRect().top >= controls.getBoundingClientRect().bottom + 8;
    }""")
    row = page.locator("tbody button", has_text="#" + str(sample["request"]))
    row.click()
    page.get_by_role("button", name=review, exact=True).click()
    form = page.locator("form")
    form.locator("input.ant-input").last.fill("ID-1")
    assert page.locator(".ant-drawer-body").evaluate("e => e.scrollWidth <= e.clientWidth+1")
    form.locator("button[type=submit]").click()
    page.wait_for_function("window.sample.saved === true")
    row.click()
    page.get_by_role("button", name=execute, exact=True).click()
    form.locator("input.ant-input").first.fill("Synthetic correction")
    form.locator("input.ant-input").last.fill("ID-2")
    if not MVC:
        # Session replacement while editing must discard previous form state.
        page.evaluate("() => { window.sample.user.token = 'next'; }")
        form.wait_for(state="detached")
        row.click()
        page.get_by_role("button", name=execute, exact=True).click()
        assert form.locator("input.ant-input").first.input_value() == ""
        form.locator("input.ant-input").first.fill("New name")
        form.locator("input.ant-input").last.fill("ID-3")
    form.locator("button[type=submit]").click()
    page.wait_for_function("window.sample.closed === true")
    page.locator(".ant-drawer-body").wait_for(state="detached")


def main():
    if not __debug__:
        raise RuntimeError("Enable assertions")
    with sync_playwright() as driver:
        browser = driver.chromium.launch(channel="chrome", headless=True)
        try:
            page = browser.new_page()
            page.set_default_timeout(15000)
            page.on("pageerror", lambda error: print(error, file=sys.stderr))
            page.route("**/*", lambda r: r.fulfill(body='<div id="app"></div>',content_type="text/html")
                       if r.request.url == URL else r.abort())
            if MVC:
                page.expose_function("privacyHttp", bridge)
                run(page, json.loads(sys.stdin.readline()), 1280, "en_US",
                    "Review privacy request","Process privacy request","Privacy requests")
                return
            sample = {"actor": 1,"company": {"companyId": 9, "companyName": "Synthetic", "departmentIds": [5],
                "assignments": [{"actions": ["PRIVACY_REVIEW","PRIVACY_EXECUTE","PRIVACY_REGISTER"]}]}, "request": 77}
            state = {}

            def http(path, body):
                assert body["companyId"] == 9
                if state["step"] == 4:
                    return {"code": 30005}
                if path == "/privacy/query":
                    status, action = ("REVIEW","REVIEW") if state["step"] == 2 else ("EXECUTING","EXECUTE")
                    return {"code": 0,"data": {"rules": [],"items": [{"receipt": {
                        "id": 77,"version": state["step"],"status": status,"dueAt": "2031-01-01T00:00:00Z"},
                        "department": 5, "applicationId": 19, "type": "CORRECT", "purpose": "APPLICATION",
                        "actions": [action], "handlers": [],"history": []}]}}
                assert body["version"] == state["step"] and len(body["commandId"]) == 32 and body["id"] == 77
                if path == "/privacy/review":
                    assert body["decision"] == "APPROVE" and body["basis"] == "ID-1"
                    state["step"] = 3
                    return {"code": 0, "data": {"id": 77,"version": 3,"status": "EXECUTING"}}
                assert path == "/privacy/execute" and body["name"] == "New name" and body["basis"] == "ID-3"
                state["step"] = 4
                return {"code": 30005}

            page.expose_function("privacyHttp", http)
            for size in (1280,375):
                for labels in [("zh_CN","审核隐私请求","执行隐私请求","隐私请求"),
                               ("zh_TW","審核隱私請求","執行隱私請求","隱私請求"),
                               ("en_US","Review privacy request","Process privacy request","Privacy requests")]:
                    state["step"] = 2
                    run(page,sample,size,*labels)
                    assert state["step"] == 4
            print("Six privacy UI scenarios passed using synthetic transport.")
        finally:
            browser.close()


if __name__ == "__main__":
    main()
