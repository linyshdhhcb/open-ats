"""Run after node tests/build-recruiting-panel.mjs in web. No backend or external requests."""
from pathlib import Path

from playwright.sync_api import sync_playwright


def verify(browser, operation):
    assets = Path(__file__).resolve().parents[1] / ".runtime/panel"
    page = browser.new_page()
    errors = []
    page.on("pageerror", lambda error: errors.append(str(error)))
    page.route("**/*", lambda r: r.fulfill(content_type="text/html", body='<div id="app"></div>')
               if r.request.resource_type == "document" else r.abort())
    page.goto("http://127.0.0.1/")
    sample = dict(operation=operation, permissions=["application:download", "offer:issue", "offer:create"],
                  row=dict(offerId=1, version=2, delayReason="Fixture relocation", canExport=True, canManageIssue=True, canCorrect=True,
                           status="ISSUED", dispatchState="LIVE", issueSeq=1, deadline="2030-01-02T12:00:00Z",
                           joining=dict(offerId=1, version=2, plannedDate="2030-01-01",
                                        requestedDate="2030-01-20", materialRevision=2)))
    page.evaluate("data => { window.sample = data }", sample)
    page.add_style_tag(path=assets / "panel.css")
    page.add_script_tag(path=assets / "panel.js")
    assert not errors, errors
    for width in (375, 1280):
        page.set_viewport_size(dict(width=width, height=812))
        for locale, expected in [("zh_CN", ("发放后处置", "入职交接")),
                                 ("zh_TW", ("發放後處置", "入職交接")),
                                 ("en_US", ("Manage issued offer", "Onboarding handoff"))]:
            page.evaluate("locale => window.switchPanelLanguage(locale)", locale)
            page.wait_for_timeout(200)
            body = page.locator("body").inner_text()
            assert expected[operation == "joining"] in body, (locale, body)
            assert not page.evaluate("document.documentElement.scrollWidth > innerWidth+1"), (operation, width, locale)
            if operation == "joining":
                assert "Fixture relocation" in body
            if locale == "en_US":
                assert not any("一" <= c <= "鿿" for c in body), body
            assert not errors, errors
    page.close()
    print(operation, "desktop/mobile x three locales passed")


if __name__ == "__main__":
    with sync_playwright() as p:
        browser = p.chromium.launch(channel="chrome", headless=True)
        try:
            for operation in ("dispatch", "joining"):
                verify(browser, operation)
        finally:
            browser.close()
