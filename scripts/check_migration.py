"""Read-only checks for the migrated scaffold. Run with Python 3.10+."""
import csv
import hashlib
import json
import posixpath
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT.parent / "smart-admin"
server = ROOT / "server"
web = ROOT / "web" / "src"


def check(condition, message):
    if not condition:
        sys.exit(message)


def read(file):
    return file.read_text(encoding="utf-8-sig")


def unique_aliases(pairs):
    aliases = dict(pairs)
    check(len(aliases) == len(pairs), "Duplicate historical view path")
    return aliases


if SOURCE.is_dir():
    snapshot = dict(line.split("  ", 1)[::-1] for line in read(ROOT / "docs/archive/foundation/upstream.sha256").splitlines())
    for name, expected in snapshot.items():
        f = SOURCE / name
        check(f.is_file() and hashlib.sha256(f.read_bytes()).hexdigest() == expected, f"Upstream changed: {name}")
    print(f"Verified {len(snapshot)} upstream files")

check(list(server.rglob("pom.xml")) == [server / "pom.xml"], "Expected one server POM")
sql = read(ROOT / "database/baseline.sql")
# A cyclic FK can only be added once both the opening and its immutable revisions exist.
current_jd_fk = ("ALTER TABLE t_opening ADD CONSTRAINT fk_opening_current_jd FOREIGN KEY(company_id,opening_id,jd_revision_no)\n"
                 "    REFERENCES t_opening_jd_revision(company_id,opening_id,revision_no);")
check(sql.count(current_jd_fk) == 1, "Missing or duplicate current JD foreign key")
original, marker, versioned = sql.partition("-- v0.6 verified upgrade sections\n")
check(marker, "Missing v0.6 schema additions")
# Only the reviewed 050–056 scripts may change the historical constraints. Verify exact
# correspondence and keep the destructive-operation guard over the pre-upgrade baseline.
sections = []
for number in range(50, 57):
    migration, = (ROOT / "database/migrations").glob(f"{number:03}_*.sql")
    sections.append(f"-- {migration.name}\n{read(migration).strip()}\n")
check(versioned == "".join(sections), "Upgrade and fresh installation differ")
check(not re.search(r"(?im)^\s*(?:DROP\s+(?:TABLE|SCHEMA|DATABASE)|TRUNCATE)\b", versioned),
      "Destructive operation in v0.6 migrations")
ddl = original.replace(current_jd_fk, "")
# t_message predates recruiting. Allow only this additive FK column after its parent exists.
work_column = "ALTER TABLE t_message\n    ADD COLUMN work_company_id bigint REFERENCES t_recruiting_company,"
check(ddl.count(work_column) == 1, "Missing or duplicate work message owner column")
ddl = ddl.replace(work_column, "")
for table in ("offer_response", "candidate", "resume", "application", "stage_visit", "resume_asset"):
    target = "t_portal_access(company_id,access_id) ON DELETE CASCADE" if table == "resume_asset" else ("t_portal_access(company_id,access_id)" if table in ("resume", "offer_response") else "t_portal_intake(company_id,access_id)")
    fk = f"ALTER TABLE t_{table} ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES {target};"
    check(ddl.count(fk) == 1, f"Missing or duplicate portal foreign key for {table}")
    ddl = ddl.replace(fk, "")
check(not re.search(r"(?im)^\s*(DROP|TRUNCATE|DELETE|ALTER|UPDATE)\b", ddl),
      "Destructive SQL in baseline")
check(not re.search(r"(?i)INSERT INTO \x60?t_(employee|role_employee|role_menu)\b", sql), "Account or grant in baseline")
check(not re.search(r"(?i)\x60|AUTO_INCREMENT|ENGINE\s*=|utf8mb4", sql), "MySQL syntax in PostgreSQL baseline")
check("org.postgresql.Driver" in read(server / "src/main/resources/application.yaml"), "Expected PostgreSQL JDBC driver")
menus = {}
for line in re.findall(r"INSERT INTO t_menu VALUES \((.*?)\)(?: ON CONFLICT \(menu_id\) DO NOTHING)?;", sql):
    r = next(csv.reader([line], quotechar="'", skipinitialspace=True))
    check(len(r) == 22 and r[0] not in menus, "Bad or duplicate menu")
    menus[r[0]] = r

# The router resolves aliases only once. Pin each historical component to its
# intended page, so even swapping two otherwise valid targets fails this check.
# Baseline component -> (original component, current component or None if unchanged).
page_history = {
    "/authorization/menu/menu-list.vue": ("/system/menu/menu-list.vue", "/permission/menu/menu-list.vue"),
    "/organization/employee/employee-list.vue": ("/system/employee/index.vue", None),
    "/authorization/role/role-list.vue": ("/system/role/index.vue", "/permission/role/role-list.vue"),
    "/audit/operate-log/operate-log-list.vue": (
        "/support/operate-log/operate-log-list.vue", "/audit/operation/operation-list.vue"
    ),
    "/settings/config/config-list.vue": ("/support/config/config-list.vue", "/system/config/config-list.vue"),
    "/settings/dict/dict-list.vue": ("/support/dict/index.vue", "/system/dictionary/dictionary-list.vue"),
    "/identity/login-log/login-log-list.vue": ("/support/login-log/login-log-list.vue", "/auth/history/history-list.vue"),
    "/file/file-list.vue": ("/support/file/file-list.vue", None),
    "/operations/heartbeat/heartbeat-list.vue": (
        "/support/heart-beat/heart-beat-list.vue", "/system/health/health-list.vue"
    ),
    "/identity/login-fail/login-fail-list.vue": (
        "/support/login-fail/login-fail-list.vue", "/auth/login-fail/login-fail-list.vue"
    ),
    "/organization/department/department-list.vue": ("/system/department/department-list.vue", None),
    "/settings/security-policy/security-policy.vue": (
        "/support/level3protect/level3-protect-config-index.vue", "/system/security-policy/security-policy.vue"
    ),
    "/notification/message/message-list.vue": ("/support/message/message-list.vue", None),
}
views = {"/" + p.relative_to(web / "views").as_posix() for p in (web / "views").rglob("*.vue")}
aliases = json.loads(read(web / "router/legacy-views.json"), object_pairs_hook=unique_aliases)
check(isinstance(aliases, dict), "Expected a JSON object of historical view paths")
seeded_views = {r[6] for r in menus.values() if r[2] == "2"}
expected_aliases = {}
for seed, (original, moved) in page_history.items():
    check(seed in seeded_views, f"Missing baseline menu: {seed}")
    expected_aliases[original] = moved or seed
    if moved:
        expected_aliases[seed] = moved
check(aliases.keys() == expected_aliases.keys(),
      f"Missing or unexpected view aliases: {sorted(aliases.keys() ^ expected_aliases.keys())}")
for old, target in aliases.items():
    check(old not in views and target == expected_aliases[old], f"Incorrect alias: {old} -> {target}")
    check(target in views and target not in aliases, f"Missing or indirect alias target: {target}")

for r in menus.values():
    check(r[3] == "0" or r[3] in menus, "Missing parent for " + r[0])
    if r[2] == "2":
        check(r[12].upper() == "FALSE" and aliases.get(r[6], r[6]) in views, "Broken menu " + r[0])
# Pin each action to its reviewed button ID, including actions shared by multiple routes.
# check-regression.ps1 also runs ManagementAccessTest against the actual MVC declarations.
matrix = read(server / "src/test/resources/security/api-authorization.md")
# Employee search remains STAFF. Only its two role fields use this separate action.
expected_buttons = {"275": "system:employee:role:query"}
routes = set()
for row in matrix.splitlines():
    if not row.startswith("|") or row.startswith(("| 方法 ", "| --- ")):
        continue
    fields = [cell.strip() for cell in row.split("|")]
    check(len(fields) == 10 and not fields[-1] and all(fields[1:-1]), f"Invalid authorization matrix row: {row}")
    _, method, path, rule, button, handler, scope, coverage, evidence, _ = fields
    check(method in {"GET", "POST"} and path.startswith("/") and (method, path) not in routes,
          f"Invalid or duplicate route: {method} {path}")
    routes.add((method, path))
    if rule in {"PUBLIC", "STAFF", "ADMIN"}:
        check(button == "-", f"Unexpected button for {method} {path}")
        continue
    check(button.isdecimal() and rule and expected_buttons.setdefault(button, rule) == rule,
          f"Missing or conflicting button for {method} {path}")
check(len(routes) == 270, f"Expected 270 API routes, found {len(routes)}")
check(len(set(expected_buttons.values())) == len(expected_buttons), "One action must use a single button ID")
seed_buttons = {r[0]: r for r in menus.values() if r[2] == "3"}
check(seed_buttons.keys() == expected_buttons.keys(),
      f"Unexpected or missing button IDs: {sorted(seed_buttons.keys() ^ expected_buttons.keys())}")
for button, rule in expected_buttons.items():
    seed = seed_buttons[button]
    check(seed[7:10] == ["1", rule, rule] and seed[16:18] == ["FALSE", "FALSE"],
          f"Expected active button {button} with permission type 1 and API/Web action {rule}")

counts = [sum(r[2] == k for r in menus.values()) for k in ("1", "2", "3")]
check(all(counts), "Missing menu seeds")
print("Verified one POM, %d groups, %d pages, %d actions" % tuple(counts))
print(f"Verified {len(routes)} matrix rows against menu seeds. Run ManagementAccessTest for MVC declarations and test links.")


# Compare exact POSIX strings even when run on Windows. Filesystem lookups alone miss case errors.
sources = {f.relative_to(web).as_posix() for f in web.rglob("*") if f.is_file()}
modules = server / "src/main/java/org/openats/modules"
domains = {p.name for p in modules.iterdir() if p.is_dir()}
retired = {"identity", "authorization", "operations", "settings"}
check({"auth", "permission", "system"} <= domains, "Missing backend module for web owner")
check(not domains.intersection(retired), "Retired backend module still present")
check((modules / "system/health").is_dir(), "Missing backend health feature")
check("api/http-client.ts" in sources, "Missing shared HTTP client")
ts_suffixes = {
    "constants": ("-constants.ts", "-enums.ts"),
    "directives": ("-directive.ts",),
    "plugins": ("-plugin.ts",),
    "store": ("-store.ts",),
    "types": ("-types.ts", ".d.ts"),
    "utils": ("-utils.ts",),
}
local_import = re.compile(r"""(?:\bfrom\s+|\bimport\s*(?:\(\s*)?|@import\s+)['"]((?:/@/|\.\.?/)[^'"]+)['"]""")
for name in sorted(sources):
    path = web / name
    check(path.name == "App.vue" or re.fullmatch(r"[a-z0-9]+(?:[.-][a-z0-9]+)*", path.name),
          f"Expected kebab-case file: {name}")
    parts = name.split("/")
    for i, directory in enumerate(parts[:-1]):
        locale = i == 2 and parts[:2] == ["i18n", "lang"] and re.fullmatch(r"[a-z]{2}-[A-Z]{2}", directory)
        check(locale or re.fullmatch(r"[a-z0-9]+(?:-[a-z0-9]+)*", directory), f"Unexpected directory: {name}")
    check(path.name != "index.vue", f"Use a descriptive Vue filename: {name}")
    if path.suffix == ".ts" and path.name != "index.ts" and not name.endswith(".spec.ts"):
        if parts[0] in ts_suffixes:
            check(name.endswith(ts_suffixes[parts[0]]), f"Unexpected TypeScript filename: {name}")
        if path.parent.name == "composables":
            check(path.name.startswith("use-"), f"Expected use-* composable: {name}")
    if parts[0] in {"api", "components", "constants", "store", "types", "views"}:
        check(parts[1] not in retired, f"Retired web domain: {name}")
    if parts[0] == "api" and name != "api/http-client.ts":
        check(len(parts) == 3 and parts[1] in domains and name.endswith("-api.ts"), f"Unexpected API: {name}")
    if parts[0] == "views":
        check(parts[1] in domains | {"workspace", "error"}, f"Unknown view owner: {name}")
    if path.suffix not in {".ts", ".vue", ".less"}:
        continue
    content = read(path)
    check(not re.search(r"(?i)\bsmart[-_]?admin\b|\bsmart-|/@/(?:views|components|api|constants)/support/", content),
          f"Stale scaffolding reference: {name}")
    for identifier in local_import.findall(content):
        target = identifier[3:] if identifier.startswith("/@/") else posixpath.join(posixpath.dirname(name), identifier)
        target = posixpath.normpath(target.split("?")[0])
        check(any(target + suffix in sources for suffix in ("", ".ts", ".d.ts", ".vue", "/index.ts", "/index.vue")),
              f"Unresolved local import in {name}: {identifier}")
print(f"Verified {len(page_history)} original pages, {len(aliases)} direct aliases, "
      f"{len(sources)} web source files and local imports")
