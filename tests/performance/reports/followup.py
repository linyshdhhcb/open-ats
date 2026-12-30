"""Make a comparison figure using aggregate results only."""
import argparse
import json
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt


def plot(repeat, candidate, target):
    reads = json.loads(repeat.read_text(encoding="utf8"))
    accounts = json.loads(candidate.read_text(encoding="utf8"))
    fig, (jobs, portal) = plt.subplots(1, 2, figsize=(10, 4), layout="constrained")
    for users in (1, 8):
        phases = [row for row in reads if row["users"] == users]
        jobs.plot([row["phase"] for row in phases], [row["p95_ms"] for row in phases],
                  marker="o", label=f"{users} concurrent")
    jobs.set(title="1,000 public jobs", xlabel="Measurement order", ylabel="P95 (ms)", xticks=range(1, 7))
    jobs.legend()
    bars = portal.bar([r["endpoint"] for r in accounts], [r["p95_ms"] for r in accounts], color="#28789a")
    portal.bar_label(bars, padding=2)
    portal.set(title="8 independent candidates", ylabel="P95 (ms)")
    for ax in (jobs, portal):
        ax.set_ylim(bottom=0)
        ax.grid(axis="y", alpha=.2)
    fig.savefig(target, dpi=150)
    plt.close(fig)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    for name in ("repeat", "candidate", "target"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    plot(args.repeat, args.candidate, args.target)
