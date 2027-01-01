"""One-off rehearsal from a reviewed 056 baseline, with only synthetic A–D records."""
import hashlib
from pathlib import Path
import sys
import tempfile
from unittest.mock import patch

import psycopg

sys.path.insert(0, str(Path(__file__).resolve().parent))
from baseline import ROOT, LOCAL, sample_sql, check
import current
import verify_postgres


def run(old):
    if not __debug__:
        raise RuntimeError("Enable assertions")
    text = old.read_text("utf8")
    if hashlib.sha256(text.encode()).hexdigest() != "5479ad277062cd728ac6647188a6691273d2138fa4942d172c04d53b04d18950":
        raise ValueError("Expected the 056 baseline published at 9fd83b2")
    upgrade = (ROOT / "database/migrations/057_team.sql").read_text("utf8")
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        folder = root / "database"
        folder.mkdir()
        (folder / "baseline.sql").write_text(text + "\n" + sample_sql(), "utf8")
        local = root / "files/v06/local.txt"
        local.parent.mkdir(parents=True)
        local.write_bytes(LOCAL)
        with patch.object(verify_postgres, "HERE", folder), verify_postgres.temporary_database(owner_connection=True) as opts:
            with psycopg.connect(**opts) as db:
                before = db.execute("SELECT * FROM t_application ORDER BY application_id").fetchall()
                assert before
                db.execute(upgrade)
                db.execute((ROOT/"database/migrations/058_guest.sql").read_text("utf8"))
                db.execute((ROOT/"database/migrations/059_self_service.sql").read_text("utf8"))
                current.check_schema(db)
                current.check_role(db, "fixture_app")
                assert before == db.execute("SELECT * FROM t_application ORDER BY application_id").fetchall()
                assert not db.execute("SELECT FROM t_interview WHERE peer_sharing").fetchone()
                assert not db.execute("SELECT FROM t_team_item").fetchone()
                try:
                    db.execute(upgrade)
                except psycopg.errors.RaiseException:
                    db.execute("ROLLBACK")
                else:
                    raise AssertionError("Upgrade replay must stop")
                db.execute((ROOT/"database/migrations/059_self_service.sql").read_text("utf8"))
                current.check_schema(db)
            assert len(check(opts, root / "files", detached=True)) == 97
            print("056 through 057 to 058: current fingerprints, grants, A-D samples, replay refusal passed.")


if __name__ == "__main__":
    run(Path(sys.argv[1]))
