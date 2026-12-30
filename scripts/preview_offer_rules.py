"""Read only the offer rules array from stdin. No database, environment or config writes."""
import json
import sys
from collections import Counter


def field(row, key, alias):
    if key in row and alias in row:
        raise ValueError("Duplicate setting")
    return row.get(key, row.get(alias))


def preview(rows):
    if not isinstance(rows, list) or not all(isinstance(r, dict) for r in rows):
        raise ValueError("Expected openats.offer.rules array")
    scopes = [(field(r, "companyId", "company-id"), field(r, "departmentId", "department-id")) for r in rows]
    if not all(type(i) is int and i > 0 for pair in scopes for i in pair):
        raise ValueError("Invalid company or department")
    counts = Counter(scopes)
    for (company, department), row in zip(scopes, rows):
        version = row.get("version")
        enabled = field(row, "issueEnabled", "issue-enabled")
        mode = field(row, "approvalMode", "approval-mode")
        if counts[company, department] > 1:
            state = "CONFLICT"
        elif not isinstance(version, str) or not version.strip() or len(version) > 64:
            state = "INVALID_VERSION"
        elif enabled is not True:
            state = "BLOCKED"
        else:
            state = mode if mode in ("EXEMPT", "SINGLE") else "UNMAPPED"
        yield dict(companyId=company, departmentId=department, status=state)


if __name__ == "__main__":
    try:
        report = list(preview(json.load(sys.stdin)))
    except (ValueError, TypeError):
        sys.exit("Invalid rules array. Check company, department and duplicate settings.")
    print(json.dumps(report, indent=2))
    if not report or any(r["status"] not in ("EXEMPT", "SINGLE", "BLOCKED") for r in report):
        sys.exit(1)
