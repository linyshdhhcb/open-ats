"""Join user journeys to current menu seeds and independently reviewed API evidence."""
import argparse
import csv
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]


def rows(file, width):
    for line in file.read_text("utf8").splitlines():
        if line.startswith("|") and not line.startswith("|---"):
            parts = [part.strip() for part in line.strip("|").split("|")]
            if len(parts) != width or not all(parts):
                raise ValueError("Invalid row in " + file.name)
            yield parts


def match(route, prefixes):
    key = route.strip("/")
    matches = [p for p in prefixes if key == p or key.startswith(p + "/")]
    if not matches:
        raise ValueError("Unmapped endpoint " + route)
    return prefixes[max(matches, key=len)]


def catalog(root=ROOT):
    features, prefixes, pages = {}, {}, {}
    for line in (root/"database/baseline.sql").read_text("utf8").splitlines():
        if line.startswith("INSERT INTO t_menu VALUES ("):
            values = next(csv.reader([line.split("VALUES (")[1]], quotechar="'", skipinitialspace=True))
            if values[2] == "2":
                pages[values[0]] = values[5:7]
    for key, ids, paths, operation, outcome, denied, related in list(rows(root/"docs/feature-map/README.md", 7))[1:]:
        if key in features:
            raise ValueError("Duplicate feature " + key)
        menu = {} if ids == "-" else {i: pages[i] for i in ids.split()}
        features[key] = dict(menu=menu, operation=operation, outcome=outcome, denied=denied,
                             related=related.split(), endpoints=[])
        for prefix in paths.split():
            if prefix in prefixes:
                raise ValueError("Duplicate prefix " + prefix)
            prefixes[prefix] = key
    missing = set(pages) - {i for f in features.values() for i in f["menu"]}
    if missing:
        raise ValueError("Missing menus " + str(sorted(missing)))
    routes = {}
    with (root/"tests/performance/catalog/endpoints.csv").open(encoding="utf-8-sig", newline="") as stream:
        for row in csv.DictReader(stream):
            path = row["路径"]
            key = match(path, prefixes)
            routes[path] = key
            features[key]["endpoints"].append(row)
    for key, feature in features.items():
        if not feature["endpoints"] or set(feature["related"]) - features.keys():
            raise ValueError("Missing evidence or bad reference " + key)
    return features, routes


def lessons(root=ROOT):
    cases = list(rows(root/"docs/engineering-lessons/README.md", 3))[1:]
    if not cases:
        raise ValueError("No regression cases")
    files = {f.stem: f for f in (root/"server/src/test/java").rglob("*Test.java")}
    for _, _, ref in cases:
        cls, method = ref.split("#")
        if cls not in files or not re.search(r"@Test\s+(?:public\s+)?void\s+" + re.escape(method)
                                             + r"\s*\(", files[cls].read_text("utf8")):
            raise ValueError("Missing regression " + ref)
    return len(cases)


def impact(features, routes, paths, endpoints, areas):
    direct, unknown = set(areas), []
    for route in endpoints:
        if route in routes:
            direct.add(routes[route])
        else:
            unknown.append(route)
    for path in paths:
        path = path.replace("\\", "/")
        parts = set(path.split("/"))
        hits = features.keys() & parts
        for key, item in features.items():
            if any(path == "web/src/views" + page[1] for page in item["menu"].values()):
                hits.add(key)
        if "application" in parts:
            hits.update(k for route, k in routes.items() if route.startswith("/application/"))
        if "offer" in parts:
            hits.add("joining")
        if "portal" in path.lower() or path.endswith("careers.vue"):
            hits.update(k for route, k in routes.items() if route.startswith("/portal/"))
        if not hits:
            unknown.append(path)
        direct.update(hits)
    if direct - features.keys():
        raise ValueError("Unknown feature " + str(sorted(direct - features.keys())))
    related = {r for k in direct for r in features[k]["related"]} - direct
    selected = [row for k in direct | related for row in features[k]["endpoints"]]
    tests = sorted({method.strip().split("#")[0] for row in selected
                    for method in row["授权回归用例"].split(",")})
    return dict(direct=sorted(direct), related=sorted(related), manualReview=unknown,
                affectedEndpoints=len(selected), regressionClasses=tests)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    for flag in ("area", "path", "route"):
        cli.add_argument("--"+flag, action="append", default=[])
    args = cli.parse_args()
    features, routes = catalog()
    report = impact(features, routes, args.path, args.route, args.area)
    report.update(features=len(features), endpoints=sum(len(f["endpoints"]) for f in features.values()),
                  lessons=lessons(), details={k: features[k] for k in args.area})
    print(json.dumps(report, ensure_ascii=False, indent=2))
