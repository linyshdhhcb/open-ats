"""Run the same historical permission cases using actual v0.5 and upgraded v0.6 services.

Requires offline Maven dependencies and the disposable test tools from database/README.md.
python -I -B -X utf8 tests/v06/baseline_access.py --upgrade-to 056
"""
import argparse
import io
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from baseline import ROOT, V05, FILES, historical, migrations, sample_sql


def prepare(work, version):
    server = work / "server"
    if version == 48:
        archive = subprocess.check_output(["git", "archive", "--format=zip", V05, "server/src", "server/pom.xml"], cwd=ROOT)
        with zipfile.ZipFile(io.BytesIO(archive)) as files:
            files.extractall(work)
    else:
        shutil.copytree(ROOT / "server/src", server / "src")
        shutil.copy2(ROOT / "server/pom.xml", server)
    shutil.copy2(HERE / "fixtures/BaselineAccessTest.java", server / "src/test/java/org/openats/infrastructure/security")
    inputs(work,version)
    return server


def inputs(work,version):
    server = work / "server"
    for key in ("original","scan"):
        (server / f"{key}.pdf").write_bytes(FILES[key])

    seed = sample_sql()
    supplement, = re.findall(r"INSERT INTO t_application_supplement\([^;]+;", seed)
    (server / "supplement.sql").write_text(supplement, encoding="utf8")
    # Delay only the A1 supplement link until after the original download.
    sql = [historical(V05,"baseline.sql"),seed.replace(supplement,""),*migrations(49,version)]
    (work / "database").mkdir(exist_ok=True)
    (work / "database/baseline.sql").write_text("\n".join(sql),encoding="utf8")
    (work / "settings.xml").write_text("<settings/>",encoding="utf8")


def browser_check(server, version):
    from playwright.sync_api import sync_playwright
    data = json.loads((server / "projections.json").read_text("utf8"))
    data["successor"] = json.loads((server / "successor.json").read_text("utf8"))
    panel = ROOT / ".runtime/panel"
    with sync_playwright() as driver:
        browser = driver.chromium.launch(channel="chrome",headless=True)
        try:
            page = browser.new_page()
            route = "http://localhost/test-ats"
            page.set_default_timeout(12000)
            page.route("**/*",lambda r: r.fulfill(body='<div id="app"></div>',content_type="text/html")
                       if r.request.url == route else r.abort())
            for width in (1280,375):
                page.set_viewport_size({"width":width,"height":900})
                for key, projection in data.items():
                    page.goto(route)
                    permissions = ["application:preview"]
                    if key == "a1":
                        permissions.append("application:download")
                    page.evaluate("fixture => window.sample=fixture", {
                        "operation":"resumeDetail", "detail":projection,"contact":key!="reader","permissions":permissions})
                    page.add_style_tag(path=panel / "panel.css")
                    page.add_script_tag(path=panel / "panel.js")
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
                        if version > 48:
                            assert "迁移在途应聘" in body and "回退在途迁移" in body
            roles=json.loads((server / "roles.json").read_text("utf8"))
            assert len(roles)==17
            page.set_viewport_size({"width":1280,"height":900})
            for key,context in roles.items():
                actor=int(key)
                page.goto(route)
                page.evaluate("fixture => window.sample=fixture", {**context,"operation":"openingList"})
                page.add_style_tag(path=panel/"panel.css")
                page.add_script_tag(path=panel/"panel.js")
                page.wait_for_function("document.querySelector('#app').innerText.trim().length>0")
                expected="普通岗" if actor in (3,4,10,18) else ("保密岗" if actor==15 else None)
                if expected:
                    page.get_by_text(expected,exact=True).first.wait_for()
                page.evaluate("() => new Promise(done=>requestAnimationFrame(()=>requestAnimationFrame(done)))")
                body=page.locator("#app").inner_text()
                assert ("保密岗" in body)==(actor==15),actor
                assert ("普通岗" in body)==(actor in (3,4,10,18)),actor
                if version>48:
                    for job in context["jobs"]:
                        page.goto(route)
                        page.evaluate("fixture => window.sample=fixture", {**context,"operation":"flowMigration",
                                      "target":job,"undo":False,"rows":[]})
                        page.add_style_tag(path=panel/"panel.css")
                        page.add_script_tag(path=panel/"panel.js")
                        assert (page.locator("#app button").count()>0)==(actor==3),actor
            print(f"17 staff role projections from {version:03} checked in Chromium.")
        finally:
            browser.close()
    print(f"12 synthetic detail projections from {version:03} passed in the current Vue component.")


def prewrite_rollback(work):
    """Boot the pinned v0.5 classes from the pre-upgrade image, never from a newer schema."""
    from unittest.mock import patch
    import verify_postgres
    import psycopg
    dump=work/"frozen-048.dump"
    with patch.object(verify_postgres,"HERE",work/"database"), \
            verify_postgres.temporary_database(owner_connection=True) as options, psycopg.connect(**options) as db:
        verify_postgres.recovery_tool(options,"pg_dump","-Fc","-d","openats","-f",dump)
        # Simulate a conflict on the second migration before there is any new application writer.
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(1,401)")
        db.execute(next(migrations(49,49)))
        try:
            db.execute(next(migrations(50,50)))
        except psycopg.errors.RaiseException as failure:
            db.execute("ROLLBACK")
            if "Form menu collision" not in str(failure):
                raise
        else:
            raise AssertionError("Stale grant was not rejected")
    # Change only the isolated test's initial data source. No business code is patched.
    fixture=work/"server/src/test/java/org/openats/infrastructure/security/IsolatedPostgres.java"
    source=fixture.read_text(encoding="utf8")
    loader="new JdbcTemplate(source).execute(schema);"
    if source.count(loader)!=1:
        raise RuntimeError("Unexpected historical test harness")
    fixture.write_text(source.replace(loader, """
        admin.execute("CREATE ROLE fixture_app NOLOGIN");
        run("pg_restore","--exit-on-error","--single-transaction","-h",HOST,"-p",String.valueOf(port),
            "-U","fixture_owner","-d","openats_fixture",Path.of("../frozen-048.dump").toAbsolutePath().toString());
        if (new JdbcTemplate(source).queryForObject("SELECT to_regclass('t_form_revision') IS NOT NULL "
                + "OR EXISTS (SELECT FROM t_menu WHERE menu_id>=400)",Boolean.class))
            throw new IllegalStateException("Rollback schema or menu mismatch");
    """),encoding="utf8")


def run(version, browser, rollback=False):
    with tempfile.TemporaryDirectory(prefix="ats-history-") as tmp:
        server = prepare(Path(tmp),version)
        if rollback:
            prewrite_rollback(Path(tmp))
        subprocess.run([shutil.which("mvn") or "mvn","-o","-gs","../settings.xml","-s","../settings.xml","-Dtest=BaselineAccessTest","test"],
                       check=True,cwd=server)
        report = server / "target/surefire-reports/org.openats.infrastructure.security.BaselineAccessTest.txt"
        if "Tests run: 1, Failures: 0, Errors: 0, Skipped: 0" not in report.read_text("utf8"):
            raise RuntimeError("Expected completed access test")
        print(f"A-D service and permission checks completed at {version:03}.")
        if browser:
            browser_check(server,version)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--upgrade-to", type=int, default=48)
    parser.add_argument("--rollback",action="store_true",help="restore the sealed pre-049 fixture into the v0.5 test application")
    parser.add_argument("--browser",action="store_true",help="verify synthetic projections in Chrome")
    args = parser.parse_args()
    if not __debug__:
        parser.error("assertions must be enabled")
    if args.browser:
        subprocess.run(["node","tests/build-recruiting-panel.mjs"],cwd=ROOT / "web",check=True)
    run(48,args.browser,args.rollback)
    if args.upgrade_to > 48:
        run(args.upgrade_to,args.browser)
