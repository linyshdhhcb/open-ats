"""Run both JMeter plans against a disposable packaged OpenATS backend."""
import argparse
import csv
import datetime
import json
import math
import os
import platform
import secrets
import subprocess
import sys
from collections import Counter
from pathlib import Path

from playwright.sync_api import sync_playwright

import fixtures
import candidate_reads
from reports.render import render

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "scripts"))
import preview


def recruiter(browser, url, name, password, out):
    page = browser.new_page()
    page.goto(url + "/#/login")
    page.get_by_placeholder("请输入用户名").fill(name)
    page.get_by_placeholder("请输入密码").fill(password)
    page.wait_for_function("document.querySelector('img.captcha-img')?.naturalWidth>0")
    captcha = out / "captcha.png"
    try:
        page.locator("img.captcha-img").screenshot(path=str(captcha))
        page.get_by_placeholder("请输入验证码").fill(input(f"Enter the demo captcha shown in {captcha}: ").strip())
        with page.expect_response(lambda r: r.url.endswith("/api/login")) as response:
            page.locator(".login-submit button").click()
        result = response.value.json()
        if result["code"] != 0:
            raise RuntimeError("Recruiter sign-in failed")
        return result["data"]["token"]
    finally:
        captcha.unlink(missing_ok=True)
        page.close()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--jmeter-home", required=True, type=Path)
    parser.add_argument("--seconds", type=int, default=15)
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--repeat-jobs", action="store_true", help="Repeat the 1,000-job read at alternating concurrency")
    modes.add_argument("--candidate-reads", action="store_true", help="Verify and load eight independent candidate accounts")
    args = parser.parse_args()
    jar = (args.jmeter_home / "bin/ApacheJMeter.jar").resolve(strict=True)
    if not 5 <= args.seconds <= 300:
        parser.error("--seconds must be between 5 and 300")
    out = ROOT / ".runtime/performance" / datetime.datetime.now().strftime("%Y%m%d-%H%M%S-%f")
    out.mkdir(parents=True)
    password = "Aa1!" + secrets.token_hex(20)
    print(f"Run directory: {out}", flush=True)

    def measure(url, port, names, db):
        if port in (5308, 5309) or db["dbname"] != "openats" or db["user"] != "fixture_app":
            raise RuntimeError("Expected disposable preview endpoints")
        def jmeter(plan, label, properties, token=None, identities=None):
            target = out / (label + ".csv")
            cmd = ["java", "-Xmx512m", "-jar", str(jar), "-n", "-t", str(HERE / "scenarios" / (plan + ".jmx")),
                   "-l", str(target), "-j", str(out / (label + ".log")), f"-Jport={port}",
                   "-Jjmeter.save.saveservice.output_format=csv", "-Jjmeter.save.saveservice.print_field_names=true"]
            cmd.extend(f"-J{k}={v}" for k, v in properties.items())
            env = dict(os.environ)
            if token:
                env["OPENATS_PERF_SESSION"] = token
            if identities is not None:
                env["OPENATS_PERF_IDENTITIES"] = json.dumps(identities)
            with (out / (label + ".stdout")).open("wb") as stream:
                subprocess.run(cmd, env=env, stdout=stream, stderr=subprocess.STDOUT, check=True, timeout=args.seconds+120)
            with target.open(encoding="utf-8-sig") as stream:
                samples = list(csv.DictReader(stream))
            if not samples or (not label.startswith("jobs-") and any(s["success"] != "true" for s in samples)):
                raise RuntimeError(f"{label} failed; inspect {target}")
            print(label, len(samples), "samples", flush=True)
            return samples

        if args.candidate_reads:
            with preview.psycopg.connect(**db) as conn:
                identities = candidate_reads.prepare(url, conn)
            samples = jmeter("candidate-reads","candidate-reads",dict(seconds=args.seconds),identities=identities)
            candidate_reads.summarize(samples,out)
            return
        if args.repeat_jobs:
            results = []
            with preview.psycopg.connect(**db) as conn:
                with conn.transaction():
                    fixtures.publish(conn, 1000)
                jmeter("careers-jobs", "warmup-1000", dict(rows=1000, users=1, seconds=5))
                for phase, users in enumerate((1,8,1,8,1,8), 1):
                    samples = jmeter("careers-jobs", f"repeat-{phase}-{users}", dict(rows=1000, users=users, seconds=args.seconds))
                    elapsed = sorted(int(s["elapsed"]) for s in samples)
                    first = min(int(s["timeStamp"]) for s in samples)
                    end = max(int(s["timeStamp"])+int(s["elapsed"]) for s in samples)
                    results.append(dict(phase=phase, users=users, samples=len(samples), errors=0,
                        p95_ms=elapsed[math.ceil(.95*len(samples))-1], rps=round(1000*len(samples)/(end-first),2),
                        autoanalyze=conn.execute("SELECT last_autoanalyze::text FROM pg_stat_user_tables WHERE relname='t_opening_publication'").fetchone()[0]))
            (out/"repeat.json").write_text(json.dumps(results,indent=2),encoding="utf8")
            return

        with sync_playwright() as pw, preview.psycopg.connect(**db) as conn:
            browser = pw.chromium.launch(channel="chrome")
            token = recruiter(browser, url, names[3], password, out)
            client = browser.new_context(extra_http_headers={"Authorization": "Bearer " + token}).request
            def call(path, data=None):
                method = client.get if data is None else client.post
                response = method(url + "/api" + path, **({} if data is None else {"data": data})).json()
                if response["code"] != 0:
                    raise RuntimeError(f"{path}: {response.get('msg')}")
                return response["data"]

            with conn.transaction():
                fixtures.publish(conn, 30)
            for number in range(1,4):
                with conn.transaction():
                    seat, visits = fixtures.competing_applications(conn, 3+number)
                offers = [call("/offer/create", dict(applicationId=a, expectedVersion=2, flowVersion=flow, visitId=visit,
                          seatId=seat, amount="12000",
                          currency="CNY", period="MONTH", requestId=f"draft-{a}"))["offerId"] for a,flow,visit in visits]
                for oid in offers:
                    if not call(f"/offer/detail/{oid}")["canIssue"]:
                        raise RuntimeError("A competing draft is not eligible")
                samples = jmeter("offer-last-seat", f"race-{number}", {"offers": ",".join(map(str, offers))}, token)
                if Counter(s["label"] for s in samples) != {"offer-issued":1,"seat-conflict":1}:
                    raise RuntimeError("Expected one accepted issue and one business conflict")
                fixtures.verify_race(conn, seat, offers)
            (out/"race.json").write_text(json.dumps({"pairs":3,"issued":3,"expected_conflicts":3,
                "active_occupations":3,"application_stages_verified":True},indent=2),encoding="utf8")
            for rows in (30,1000):
                if rows != 30:
                    with conn.transaction():
                        fixtures.publish(conn, rows)
                jmeter("careers-jobs", f"warmup-{rows}", dict(rows=rows, users=1, seconds=5))
                for users in (1,8,24):
                    jmeter("careers-jobs", f"jobs-{rows}-{users}", dict(rows=rows,users=users,seconds=args.seconds))
            browser.close()
        revision = subprocess.run(["git","rev-parse","HEAD"], cwd=ROOT, text=True, capture_output=True)
        info = dict(commit=revision.stdout.strip() if revision.returncode == 0 else "source archive",
                    system=platform.platform(), cpu=platform.processor(), logical_cpus=os.cpu_count(),
                    seconds=args.seconds, race_rounds=3, jmeter=jar.parent.parent.name,
                    java=subprocess.check_output(["java","-version"],stderr=subprocess.STDOUT,text=True).splitlines()[0],
                    postgres=subprocess.check_output(["pg_ctl","--version"],text=True).strip(),
                    topology="localhost, backend and load generator on same machine")
        (out/"environment.json").write_text(json.dumps(info,indent=2),encoding="utf8")
        render(out)
        if any(row["errors"] for row in json.loads((out/"summary.json").read_text(encoding="utf8"))):
            raise RuntimeError("Read workload had errors; inspect the generated report")

    preview.run(password, False, demo_data=True, on_ready=measure)


if __name__ == "__main__":
    main()
