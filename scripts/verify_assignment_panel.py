"""Render a real grant form with the synthetic responses supplied by RecruitingPanelIT."""
import json
import sys
from pathlib import Path

from playwright.sync_api import sync_playwright


def check_modal(page):
    body = page.locator(".ant-modal-body")
    confirm = page.locator(".ant-modal-footer button.ant-btn-primary")
    for width in (375, 768, 1280):
        page.set_viewport_size({"width": width, "height": 760})
        page.evaluate("() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done)))")
        assert body.evaluate("e => e.scrollWidth <= e.clientWidth + 1"), width
        confirm.scroll_into_view_if_needed()
        assert confirm.evaluate("""e => {
            const r = e.getBoundingClientRect();
            const hit = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
            return r.left >= 0 && r.right <= innerWidth && e.contains(hit);
        }"""), width


def main():
    sample = json.load(sys.stdin)
    assets = Path(__file__).resolve().parents[1] / ".runtime/panel"
    with sync_playwright() as pw:
        browser = pw.chromium.launch(channel="chrome", headless=True)
        try:
            page = browser.new_page(viewport={"width": 1280, "height": 880})
            page.set_default_timeout(6000)
            page.on("pageerror", lambda error: print(error, file=sys.stderr))
            # This isolated component host cannot reach an application or external origins.
            page.route("**/*", lambda r: r.fulfill(content_type="text/html", body='<div id="app"></div>')
                       if r.request.resource_type == "document" else r.abort())
            page.goto("http://127.0.0.1/")
            page.evaluate("data => { window.sample = data }", sample)
            page.add_style_tag(path=assets / "panel.css")
            page.add_script_tag(path=assets / "panel.js")
            if sample.get("operation") in ("close", "reopen"):
                page.get_by_label("办理原因", exact=True).fill("Synthetic hiring cycle")
                page.locator(".ant-modal-footer button.ant-btn-primary").wait_for()
                check_modal(page)
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") in ("caseCreate", "caseDecision"):
                creating = sample["operation"] == "caseCreate"
                page.get_by_label("目标职位" if creating else "办理方式", exact=True).click()
                if creating:
                    page.locator(".ant-select-item-option").filter(has_text="Planner").first.wait_for()
                    page.keyboard.press("Enter")
                else:
                    page.locator(".ant-select-item-option").filter(has_text="拒绝").first.click()
                if sample.get("caseType") == "CORRECTION":
                    page.get_by_label("更正原因", exact=True).fill("Wrong opening recorded")
                page.get_by_label("依据编号", exact=True).fill("transfer-fixture")
                check_modal(page)
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") in ("freezeSeat", "unfreezeSeat"):
                label = "冻结原因" if sample["operation"] == "freezeSeat" else "解冻原因"
                page.get_by_label(label, exact=True).fill("Synthetic capacity change")
                check_modal(page)
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") in ("pause", "resume"):
                if sample["operation"] == "pause":
                    from datetime import date, timedelta
                    page.locator(".ant-select-selector").first.click()
                    page.locator(".ant-select-item-option").first.click()
                    if page.get_by_label("补充说明").count():
                        page.get_by_label("补充说明").fill("Synthetic review")
                    page.get_by_label("恢复条件").fill("Confirm availability")
                    review = page.get_by_label("复核日期")
                    review.click()
                    target = (date.today() + timedelta(days=2)).isoformat()
                    page.locator(f'.ant-picker-cell[title="{target}"]').first.click()
                else:
                    page.get_by_label("恢复依据编号").fill("fixture-resume")
                check_modal(page)
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") in ("eliminate", "reactivate", "withdraw"):
                if sample["operation"] != "withdraw":
                    page.locator(".ant-select-selector").first.click()
                    choice = "Unmatched" if sample["operation"] == "eliminate" else "SCREENING"
                    page.locator(".ant-select-item-option").filter(has_text=choice).click()
                if sample["operation"] != "eliminate":
                    from datetime import datetime, timedelta, timezone
                    verified = datetime.now(timezone(timedelta(hours=8))) - timedelta(seconds=5)
                    page.get_by_label("本人意向依据编号").fill("fixture-approval")
                    page.get_by_label("核实时间（北京）").fill(verified.strftime("%Y-%m-%d %H:%M:%S"))
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") == "returnStage":
                page.locator(".ant-select-selector").nth(1).click()
                page.locator(".ant-select-item-option").filter(has_text="Review").click()
                page.locator("textarea").fill("Synthetic review")
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") == "schedule":
                page.locator(".ant-select-selector").nth(2).click()
                page.locator(".ant-select-item-option").filter(has_text="#41008").click()
                page.get_by_placeholder("面试地点").fill("Room B")
                page.get_by_placeholder("开始时间").fill("2028-03-20 09:30:00")
                page.get_by_placeholder("结束时间").fill("2028-03-20 10:30:00")
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") == "advance":
                page.locator("textarea").fill("Synthetic screening decision")
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") == "bindFlow":
                page.locator(".ant-select-selector").click()
                page.locator(".ant-select-item-option").filter(has_text="· v2").click()
                page.get_by_text("预览影响", exact=True).click()
                page.get_by_text("确认换版", exact=True).click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if sample.get("operation") == "reviseJD":
                marker = '<img src="https://example.invalid/fixture.png">'
                page.get_by_label("岗位职责").fill("## Responsibilities" + chr(10) + marker)
                page.get_by_label("任职要求").fill("**Skills**")
                page.get_by_text("预览正文", exact=True).click()
                page.get_by_text(marker, exact=False).wait_for()
                assert page.locator("img").count() == 0
                page.get_by_text("返回编辑", exact=True).click()
                assert page.get_by_label("任职要求").input_value() == "**Skills**"
                page.get_by_text("Submit JD").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            if "target" in sample:
                page.locator("textarea").fill("Synthetic intake change")
                page.locator(".ant-modal-footer button.ant-btn-primary").click()
                page.wait_for_function("() => !!window.submitted")
                print(json.dumps(page.evaluate("window.submitted")))
                return
            pause = page.get_by_text("暂停应聘", exact=True)
            pause.click()
            page.get_by_text("面试官", exact=True).click()
            pause.wait_for(state="detached")
            page.get_by_text("招聘 HR", exact=True).click()
            pause.wait_for()
            assert page.locator(".ant-checkbox-checked").count() == 0
            for width in [375, 768, 1280]:
                page.set_viewport_size({"width": width, "height": 760})
                assert page.locator(".ant-modal-body").evaluate("e => e.scrollWidth <= e.clientWidth + 1")
                assert page.locator(".ant-modal-footer button.ant-btn-primary").is_visible()
            page.locator(".ant-select-selector").first.click()
            page.locator(".ant-select-item-option").filter(has_text="#41003").click()
            page.get_by_placeholder("企业核准名单的引用编号").fill("main")
            page.locator(".ant-select-selector").nth(1).click()
            page.locator(".ant-select-dropdown:visible .ant-select-item-option").filter(has=page.get_by_text("West", exact=True)).click()
            pause.click()
            page.locator(".ant-modal-footer button.ant-btn-primary").click()
            page.wait_for_function("() => !!window.submitted")
            print(json.dumps(page.evaluate("window.submitted")))
        finally:
            browser.close()


if __name__ == "__main__":
    main()
