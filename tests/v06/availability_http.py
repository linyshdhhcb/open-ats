"""Real local HTTP checks for each independent v0.9 deployment switch."""
from pathlib import Path
from unittest.mock import patch
from urllib.request import Request, ProxyHandler, build_opener
import json
import sys

import psycopg
from playwright.sync_api import sync_playwright, expect

sys.path.insert(0, str(Path(__file__).resolve().parent))
import candidate_http as fixture


def run(mode):
    seed = fixture.preview.seed
    def configure(db, secret, env, *args, **kwargs):
        result = seed(db, secret, env, *args, **kwargs)
        config = json.loads(env["SPRING_APPLICATION_JSON"])
        settings = config["openats"]
        settings.setdefault("careers", {})["enabled"] = mode != "careers"
        settings.setdefault("portal", {}).update({"enabled": mode != "portal", "mail-enabled": mode != "mail"})
        env["SPRING_APPLICATION_JSON"] = json.dumps(config)
        return result

    def exercise(url, _port, _names, db):
        assert url.startswith("http://127.0.0.1:") and db["user"] == "fixture_app"
        client = build_opener(ProxyHandler({}))
        def api(path, body=None):
            request = Request(url + "/api/" + path,
                              data=None if body is None else json.dumps(body).encode(),
                              headers={"Content-Type":"application/json"})
            with client.open(request,timeout=20) as response:
                return json.load(response)
        jobs = api("careers/jobs")["data"]
        assert bool(jobs) == (mode != "careers")
        site = api("portal/account/site", {})["data"]
        assert bool(site.get("portalDisabled")) == (mode == "portal")
        assert bool(site.get("mailDisabled")) == (mode == "mail")
        if mode == "careers":
            assert api("portal/draft",{"publicationId":1,"email":fixture.EMAIL})["code"] != 0
        else:
            assert api("portal/account/send",{"email":fixture.EMAIL})["code"] != 0
            assert fixture.MAILBOX.empty()
        with sync_playwright() as pw:
            browser = pw.chromium.launch(headless=True,channel="chrome",args=["--disable-background-networking"])
            try:
                page = browser.new_page(service_workers="block")
                page.route("**/*",lambda route:route.continue_() if route.request.url.startswith(url+"/") else route.abort())
                page.goto(url+"/careers.html?lang=zh-CN&"+("portal" if mode=="careers" else "login"))
                if mode=="careers":
                    expect(page.get_by_label("访问码",exact=True)).to_be_visible()
                else:
                    expect(page.get_by_text("自助已停用，请联系招聘人员" if mode=="portal" else "邮件已停用，请联系招聘人员",exact=True)).to_be_visible()
            finally:
                browser.close()
        with psycopg.connect(**db) as sql:
            assert sql.execute("SELECT count(*) FROM t_application").fetchone()[0] > 0
            assert sql.execute("SELECT count(*) FROM t_interview_invite_item").fetchone()[0] == 0
        print("PASS disabled", mode, flush=True)

    with patch.object(fixture.preview,"seed",configure), patch.object(fixture,"exercise",exercise):
        fixture.main()


if __name__=="__main__":
    if not __debug__:
        raise RuntimeError("Assertions required")
    for option in ("careers","portal","mail"):
        run(option)
