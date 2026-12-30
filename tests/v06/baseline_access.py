"""Check current 056 service permissions on an isolated fixture. Add --browser for Vue projections."""
import argparse
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from baseline import ROOT, FILES, sample_sql


def prepare(work):
    server = work / "server"
    shutil.copytree(ROOT / "server/src", server / "src")
    shutil.copy2(ROOT / "server/pom.xml", server)
    shutil.copy2(HERE / "fixtures/BaselineAccessTest.java", server / "src/test/java/org/openats/infrastructure/security")
    inputs(work)
    return server


def inputs(work):
    server = work / "server"
    for key in ("original","scan"):
        (server / f"{key}.pdf").write_bytes(FILES[key])

    seed = sample_sql()
    supplement, = re.findall(r"INSERT INTO t_application_supplement\([^;]+;", seed)
    (server / "supplement.sql").write_text(supplement, encoding="utf8")
    # Delay only the A1 supplement link until after the original download.
    sql = [(ROOT/"database/baseline.sql").read_text("utf8"),seed.replace(supplement,"")]
    (work / "database").mkdir(exist_ok=True)
    (work / "database/baseline.sql").write_text("\n".join(sql),encoding="utf8")
    (work / "settings.xml").write_text("<settings/>",encoding="utf8")


def browser_check(server):
    from playwright.sync_api import sync_playwright
    data = json.loads((server / "projections.json").read_text("utf8"))
    data["successor"] = json.loads((server / "successor.json").read_text("utf8"))
    panel = ROOT / ".runtime/panel"
    with sync_playwright() as driver:
        browser = driver.chromium.launch(channel="chrome",headless=True)
        try:
            host = browser.new_page()
            route = "http://127.0.0.1/test-ats"
            host.set_default_timeout(30000)
            host.route("**/*",lambda r: r.fulfill(body='<body style="margin:0"></body>',content_type="text/html")
                       if r.request.url == route else r.abort())
            host.goto(route,wait_until="domcontentloaded")
            # Load the same local Vite bundle once. Each assertion gets an independent window,
            # DOM and Vue instance, without repeating cross-process transfers of the full bundle.
            host.evaluate("assets => { window.assets=assets; }",{
                "css":(panel/"panel.css").read_text("utf8"),
                "js":(panel/"panel.js").read_text("utf8")
            })

            def render(fixture):
                host.evaluate("""() => {
                    const frame=document.createElement('iframe');
                    frame.name='sample';
                    frame.style.cssText='width:100vw;height:100vh;border:0;display:block';
                    document.body.replaceChildren(frame);
                }""")
                frame=host.frame(name="sample")
                frame.evaluate("""fixture => {
                    window.sample=fixture;
                    const app=document.createElement('div');
                    app.id='app';
                    document.body.appendChild(app);
                    const style=document.createElement('style');
                    style.textContent=parent.assets.css;
                    document.head.appendChild(style);
                    const script=document.createElement('script');
                    script.textContent=parent.assets.js;
                    document.head.appendChild(script);
                }""",fixture)
                return frame

            for width in (1280,375):
                host.set_viewport_size({"width":width,"height":900})
                for key, projection in data.items():
                    permissions = ["application:preview"]
                    if key == "a1":
                        permissions.append("application:download")
                    page=render({
                        "operation":"resumeDetail", "detail":projection,"contact":key!="reader","permissions":permissions})
                    page.get_by_text(projection["name"],exact=True).first.wait_for()
                    body = page.locator(".ant-drawer-body").inner_text()
                    if key == "reader":
                        assert "example.invalid" not in body and "PDF" not in body
                    if key in ("a1","successor"):
                        assert "预览 PDF 文字" in body and ("下载 PDF 原件" in body) == (key == "a1")
                    if key == "a3":
                        assert "旧版提交" in body
                    if key == "paused":
                        assert "2024-03-12" in body
                    if key == "history":
                        assert "#101" in body and "#103" in body and "已退回" in body
                        assert "迁移在途应聘" in body and "回退在途迁移" in body
            roles=json.loads((server / "roles.json").read_text("utf8"))
            assert len(roles)==17
            host.set_viewport_size({"width":1280,"height":900})
            for key,context in roles.items():
                actor=int(key)
                page=render({**context,"operation":"openingList"})
                page.wait_for_function("document.querySelector('#app').innerText.trim().length>0")
                expected="普通岗" if actor in (3,4,10,18) else ("保密岗" if actor==15 else None)
                if expected:
                    page.get_by_text(expected,exact=True).first.wait_for()
                page.evaluate("() => new Promise(done=>requestAnimationFrame(()=>requestAnimationFrame(done)))")
                body=page.locator("#app").inner_text()
                assert ("保密岗" in body)==(actor==15),actor
                assert ("普通岗" in body)==(actor in (3,4,10,18)),actor
                for job in context["jobs"]:
                    page=render({**context,"operation":"flowMigration",
                                  "target":job,"undo":False,"rows":[]})
                    assert (page.locator("#app button").count()>0)==(actor==3),actor
            print("17 staff role projections from 056 checked in Chromium.")
        finally:
            browser.close()
    print("12 synthetic detail projections from 056 passed in the current Vue component.")


def run(browser):
    with tempfile.TemporaryDirectory(prefix="ats-current-") as tmp:
        server=prepare(Path(tmp))
        subprocess.run([shutil.which("mvn") or "mvn","-o","-gs","../settings.xml","-s","../settings.xml","-Dtest=BaselineAccessTest","test"],
                       check=True,cwd=server)
        report = server / "target/surefire-reports/org.openats.infrastructure.security.BaselineAccessTest.txt"
        if "Tests run: 1, Failures: 0, Errors: 0, Skipped: 0" not in report.read_text("utf8"):
            raise RuntimeError("Expected completed access test")
        print("A-D service and permission checks completed at 056.")
        if browser:
            browser_check(server)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--browser",action="store_true",help="verify synthetic projections in Chrome")
    args = parser.parse_args()
    if not __debug__:
        parser.error("assertions must be enabled")
    if args.browser:
        subprocess.run(["node","tests/build-recruiting-panel.mjs"],cwd=ROOT / "web",check=True)
    run(args.browser)
