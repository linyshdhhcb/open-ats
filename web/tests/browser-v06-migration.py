"""After node tests/build-recruiting-panel.mjs, verify the actual Vue component with synthetic HTTP fixtures."""
from pathlib import Path

from playwright.sync_api import sync_playwright

PANEL = Path(__file__).resolve().parents[2] / ".runtime/panel"
ROUTE = "http://localhost/test-ats"


def load(page, locale, undo, allowed=True):
    page.goto(ROUTE)
    permissions = ["application:board", "application:advance"]
    if allowed:
        permissions += ["application:migrateRevert"] if undo else ["application:migrate","application:migrateExecute"]
    fixture = {
        "operation": "flowMigration", "language": locale, "permissions": permissions, "undo": undo,
        "target": {"openingId": 12, "title": "Synthetic", "allowedActions": ["APPLICATION_MIGRATE_REVERT" if undo
                                                                               else "APPLICATION_MIGRATE"]},
        "stageLabels": {"2":{"CHECK":"履历核验"}, "3":{"INTERVIEW":"研究案例讨论"}},
        "rows": [{"applicationId": 5, "version": 2, "visitId": 51, "sourceFlow": 1, "sourceStage": "SCREENING",
                  "targetFlow": 2, "targetStage": "CHECK", "compensates": 18 if undo else None},
                 {"applicationId": 6, "version": 2, "visitId": 61, "sourceFlow": 1, "sourceStage": "SCREENING",
                  "blocker": "PAUSED"},
                 {"applicationId": 7, "version": 4, "sourceFlow": 1, "sourceStage": "INTERVIEW",
                  "targetFlow": 1, "targetStage": "INTERVIEW", "blocker": "INTERVIEW"},
                 {"applicationId": 8, "version": 4, "sourceFlow": 2, "sourceStage": "WITHDRAWN", "blocker": "TERMINAL"},
                 {"applicationId": 9, "version": 4, "sourceFlow": 3, "sourceStage": "WAIT_RESPONSE", "blocker": "COMMITMENT"},
                 {"applicationId": 10, "version": 4, "sourceFlow": 3, "sourceStage": "INTERVIEW",
                  "targetFlow": 3, "targetStage": "LONG_CUSTOM_STAGE_123456", "blocker": "GATE"}],
    }
    page.evaluate("data => window.sample=data",fixture)
    page.add_style_tag(path=PANEL / "panel.css")
    page.add_script_tag(path=PANEL / "panel.js")


def run(page, width, language, view, confirm, undo):
    page.set_viewport_size({"width": width, "height": 810})
    load(page,language,undo)
    page.get_by_role("button").click()
    dialog = page.get_by_role("dialog")
    assert dialog.get_by_role("checkbox",name="#6").is_disabled()
    expected = {
        "zh_CN": ("初筛","面试","本人已撤回","待回应"),
        "zh_TW": ("初篩","面試","本人已撤回","待回應"),
        "en_US": ("Initial screening","Interview","Withdrawn by candidate","Awaiting response"),
    }
    def rows():
        return dialog.locator("tbody tr[data-row-key]").evaluate_all(
            "rs => rs.map(row => [...row.cells].map(cell => cell.innerText.trim()))")
    def check_labels(locale):
        screening, interview, withdrawn, wait = expected[locale]
        items = rows()
        assert items[0][1].startswith("v1 · " + screening) and "#51" in items[0][1]
        assert items[0][2] == "v2 · 履历核验"
        assert items[2][1:3] == ["v1 · " + interview, "v1 · " + interview]
        assert items[3][1] == "v2 · " + withdrawn and items[3][2] == "—"
        assert items[4][1] == "v3 · " + wait
        assert items[5][1:3] == ["v3 · 研究案例讨论", "v3 · LONG_CUSTOM_STAGE_123456"]
    check_labels(language)
    alternate = "zh_CN" if language == "en_US" else "en_US"
    page.evaluate("lang => window.switchPanelLanguage(lang)", alternate)
    check_labels(alternate)
    page.evaluate("lang => window.switchPanelLanguage(lang)", language)
    check_labels(language)
    assert dialog.evaluate("d => d.scrollWidth <= d.clientWidth + 1 && d.getBoundingClientRect().right <= innerWidth + 1")
    assert dialog.locator(".ant-table-body").evaluate("body => body.scrollWidth <= body.clientWidth + 1 || ['scroll','auto'].includes(getComputedStyle(body).overflowX)")
    preview = dialog.get_by_role("button",name=view)
    assert preview.is_disabled()
    dialog.get_by_role("checkbox",name="#5").check()
    preview.click()
    confirm_button = dialog.get_by_role("button",name=confirm)
    assert confirm_button.is_disabled()
    assert dialog.get_by_role("checkbox").count() == 0
    assert dialog.evaluate("d => d.scrollWidth <= d.clientWidth+1")
    dialog.get_by_role("textbox").fill("核实编号 A")
    confirm_button.click()
    page.wait_for_function("window.submitted !== undefined")
    sent = page.evaluate("window.submitted")
    assert [item["applicationId"] for item in sent["mappings"]] == [5]
    assert sent["mappings"][0]["visitId"] == 51 and sent["mappings"][0]["targetStage"] == "CHECK"
    assert sent["mappings"][0]["sourceFlow"] == 1 and sent["mappings"][0]["sourceStage"] == "SCREENING"
    assert sent["mappings"][0]["targetFlow"] == 2
    assert "stageLabels" not in sent and "stageLabels" not in sent["mappings"][0]
    assert sent["previewDigest"] == 'b' * 64 and sent["reason"] == "核实编号 A"
    assert sent["openingId"] == 12 and len(sent["requestId"]) == 32
    page.get_by_role("dialog").wait_for(state="detached")
    load(page,language,undo,False)
    assert page.get_by_role("button").count() == 0


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Enable assertions for browser tests")
    with sync_playwright() as driver:
        browser = driver.chromium.launch(channel="chrome",headless=True)
        try:
            page = browser.new_page()
            page.set_default_timeout(8000)
            page.route("**/*",lambda route: route.fulfill(body='<div id="app"></div>',content_type="text/html")
                       if route.request.url==ROUTE else route.abort())
            for locale, view, apply, revert in [
                ("zh_CN","预览所选应聘","确认迁移","确认回退"),
                ("zh_TW","預覽所選應徵","確認遷移","確認回退"),
                ("en_US","Preview selection","Confirm migration","Confirm reversal"),
            ]:
                for width in (1280,375):
                    run(page,width,locale,view,apply,False)
                    run(page,width,locale,view,revert,True)
            print("12 migration and compensation UI cases passed including denied, paused and required fields.")
        finally:
            browser.close()
