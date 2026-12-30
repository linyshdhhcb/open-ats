"""V32. The parent fixture handles requests through MockMvc, without browser credentials or an HTTP server."""
import json
from pathlib import Path
import sys

from playwright.sync_api import sync_playwright

PANEL = Path(__file__).resolve().parents[2] / ".runtime/talent-panel"
ORIGIN = "http://127.0.0.1/talent-test"


def bridge(path, data):
    print(json.dumps({"path": path, "input": data}), flush=True)
    return json.loads(sys.stdin.readline())


def main():
    if not __debug__:
        raise RuntimeError("Use assertions")
    sample = json.loads(sys.stdin.readline())
    with sync_playwright() as pw:
        browser = pw.chromium.launch(channel="chrome", headless=True)
        try:
            page = browser.new_page(viewport={"width": 1152, "height": 875})
            page.set_default_timeout(10000)
            page.on("pageerror", lambda exc: print(exc, file=sys.stderr))
            page.route("**/*", lambda r: r.fulfill(content_type="text/html", body='<div id="app"></div>')
                       if r.request.url == ORIGIN else r.abort())
            page.goto(ORIGIN)
            page.expose_function("privacyHttp", bridge)
            page.evaluate("data => window.sample=data", {**sample, "operation": "talent",
                "roles": {"talent": {"data": {"people": []}}}, "permissions": ["application:register"]})
            page.add_style_tag(path=PANEL / "panel.css")
            page.add_script_tag(path=PANEL / "panel.js")
            page.get_by_role("button", name="人才库").click()
            page.get_by_role("button", name="Fictional").click()
            page.get_by_text("Synthetic original").wait_for()
            page.get_by_text("本人同意投递").click()
            page.get_by_placeholder("线下核实依据").fill("V32-verified")
            page.get_by_role("button", name="记录核实结果").click()
            page.get_by_role("button", name="转为正式应聘").click()
            page.get_by_text("已转应聘", exact=False).first.wait_for()
            page.get_by_text("应聘 #", exact=False).first.wait_for()
            # A second unconverted invitation is created by an authorized staff request in the other session.
            result = bridge("fixture/queue", {})
            assert result["code"] == 0
            page.get_by_role("button", name="刷新资料").click()
            page.get_by_text("本人同意投递").wait_for()
            assert page.get_by_text("已转应聘", exact=False).count() > 0
            # The applicant now withdraws talent consent. The stale detail call must be denied.
            result = bridge("fixture/revoke", {})
            assert result["code"] == 0
            page.get_by_role("button", name="刷新资料").click()
            page.get_by_text("Synthetic original").wait_for(state="detached")
            page.get_by_role("button", name="Fictional").wait_for(state="detached")
            assert not page.get_by_text("V32-verified").is_visible()
        finally:
            browser.close()


if __name__ == "__main__":
    main()
