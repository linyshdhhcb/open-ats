"""Reviewed allowlist, shared by migration checks, export and recovery."""
import csv
from pathlib import Path

HERE = Path(__file__).resolve().parent
LOCAL_ONLY = {"reapprove", "runtime", "sealed", "credentials", "target"}
POLICIES = LOCAL_ONLY | {"identity", "display", "reference", "original", "grant", "material",
                         "case", "challenge", "delivery", "limit"}


def inventory(path=HERE / "inventory.csv"):
    with path.open(encoding="utf8", newline="") as source:
        entries = list(csv.DictReader(source))
    result = {}
    for item in entries:
        name = item["table"]
        if not all(item.values()) or name in result or item["policy"] not in POLICIES:
            raise ValueError(f"Invalid classification: {name}")
        result[name] = item
    return result


def check_inventory(db, entries):
    actual = db.execute("""
        SELECT c.relname, string_agg(a.attname,' ' ORDER BY a.attnum),
               string_agg(a.attname,' ' ORDER BY a.attnum) FILTER (WHERE a.attnum=ANY(i.indkey))
        FROM pg_class c JOIN pg_attribute a ON a.attrelid=c.oid
        LEFT JOIN pg_index i ON i.indrelid=c.oid AND i.indisprimary
        WHERE c.relnamespace='public'::regnamespace AND c.relkind IN ('r','p','f','m')
          AND a.attnum>0 AND NOT a.attisdropped GROUP BY c.relname
    """).fetchall()
    problems = set(entries).symmetric_difference(name for name, _, _ in actual)
    for name, columns, primary in actual:
        item = entries.get(name, {})
        # Historical migrations can place a column at another physical position.
        # COPY always uses the reviewed explicit list, never the table's physical order.
        if (sorted(item.get("columns","").split()) != sorted(columns.split()) or
                sorted(item.get("primary","").split()) != sorted((primary or "snapshot-row").split())):
            problems.add(name)
    if problems:
        raise ValueError("Review inventory before export: " + ", ".join(sorted(problems)))
