"""Render aggregate measurements from a completed run. No payloads or session data."""
import argparse
import csv
import html
import json
import math
from pathlib import Path
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt


def render(directory, previous=None):
    records = []
    for path in directory.glob("jobs-*-*.csv"):
        _, rows, users = path.stem.split("-")
        with path.open(encoding="utf-8-sig") as stream:
            samples = list(csv.DictReader(stream))
        elapsed = sorted(int(s["elapsed"]) for s in samples)
        starts = [int(s["timeStamp"]) for s in samples]
        ends = [start + int(s["elapsed"]) for start,s in zip(starts,samples)]
        duration = (max(ends)-min(starts))/1000
        records.append(dict(rows=int(rows),users=int(users),samples=len(samples),p95_ms=elapsed[math.ceil(.95*len(samples))-1],
                            rps=round(len(samples)/duration,2),errors=sum(s["success"]!="true" for s in samples),
                            mean_bytes=round(sum(int(s["bytes"]) for s in samples)/len(samples))))
    records.sort(key=lambda r:(r["rows"],r["users"]))
    for r in records:
        r["error_pct"] = round(100*r["errors"]/r["samples"], 3)
    (directory/"summary.json").write_text(json.dumps(records,indent=2),encoding="utf8")
    baseline = []
    if previous:
        baseline = json.loads((previous/"summary.json").read_text(encoding="utf8"))
        old_env = json.loads((previous/"environment.json").read_text(encoding="utf8"))
        new_env = json.loads((directory/"environment.json").read_text(encoding="utf8"))
        if any(old_env.get(key) != new_env.get(key) for key in ("seconds","system","cpu","logical_cpus","jmeter","topology")):
            raise ValueError("Comparison requires matching environment and load duration")
        if {(r["rows"], r["users"]) for r in baseline} != {(r["rows"], r["users"]) for r in records}:
            raise ValueError("Comparison requires matching public jobs and concurrency")
    fig,axes=plt.subplots(1,3,figsize=(12,3.5),layout="constrained")
    for ax,key,title in zip(axes,["p95_ms","rps","error_pct"],["P95 latency (ms)","Throughput (requests/s)","Failed requests (%)"]):
        for size in sorted({r["rows"] for r in records}):
            series=[r for r in records if r["rows"]==size]
            line, = ax.plot([r["users"] for r in series],[r[key] for r in series],marker="o",label=f"{size} jobs")
            if baseline:
                old = sorted((r for r in baseline if r["rows"]==size),key=lambda r:r["users"])
                ax.plot([r["users"] for r in old],[r[key] for r in old],linestyle="--",
                        color=line.get_color(),label=f"{size} jobs (previous)")
        ax.set(xlabel="Concurrent users",ylabel=title,xticks=[1,8,24])
        ax.grid(alpha=.25)
        ax.legend()
    fig.savefig(directory/"baseline.png",dpi=150)
    plt.close(fig)
    headers=["rows","users","samples","p95_ms","rps","errors","error_pct","mean_bytes"]
    table="<tr>"+"".join(f"<th>{k}</th>" for k in headers)+"</tr>"
    for r in records:
        table+="<tr>"+"".join(f"<td>{r[k]}</td>" for k in headers)+"</tr>"
    meta=html.escape((directory/"environment.json").read_text(encoding="utf8"))
    race=html.escape((directory/"race.json").read_text(encoding="utf8"))
    (directory/"report.html").write_text('<meta charset="utf-8"><title>OpenATS performance baseline</title>'
        '<h1>OpenATS performance baseline</h1><img src="baseline.png" alt="P95 and throughput by workload">'
        '<table cellpadding="6">'+table+'</table><h2>Offer race</h2><pre>'+race+
        '</pre><h2>Environment</h2><pre>'+meta+'</pre>',encoding="utf8")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("directory", type=Path)
    parser.add_argument("--compare", type=Path)
    args = parser.parse_args()
    render(args.directory, args.compare)
