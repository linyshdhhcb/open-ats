"""Replay the frozen v0.5 fixtures on two fresh clusters. Run from the repository root.

python -I -B -X utf8 tests/v06/baseline.py
python -I -B -X utf8 tests/v06/baseline.py --upgrade-to 051
"""
import argparse
import hashlib
import subprocess
import sys
import tempfile
from contextlib import contextmanager
from pathlib import Path
from unittest.mock import patch

import psycopg

ROOT = Path(__file__).resolve().parents[2]
V04 = "fc348dace223f99e41678c7b6dd4fc4bb24a2b24"
V05 = "a8d2a4980588555fe812685459dd2a3d06ff042b"
sys.path.insert(0, str(ROOT / "database"))
import verify_postgres

LOCAL = "通用文件，仅用于隔离测试。".encode()


def pdf(text=None):
    """One synthetic page. The image variant has no character or text object."""
    stream = (b"BT /F1 12 Tf 8 20 Td (" + text + b") Tj ET" if text else
              b"q 50 0 0 50 8 8 cm BI /W 2 /H 2 /BPC 8 /CS /G ID \x00\x80\x90\xff EI Q")
    objects = [b"<< /Type /Catalog /Pages 2 0 R >>",
               b"<< /Type /Pages /Count 1 /Kids [3 0 R] >>",
               b"<< /Type /Page /Parent 2 0 R /Resources << /Font << /F1 4 0 R >> >> "
               b"/MediaBox [0 0 120 100] /Contents 5 0 R >>",
               b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
               b"<< /Length %d >>\nstream\n" % len(stream) + stream + b"\nendstream"]
    result = b"%PDF-1.4\n"
    offsets = []
    for n, body in enumerate(objects, 1):
        offsets.append(len(result))
        result += b"%d 0 obj\n" % n + body + b"\nendobj\n"
    start = len(result)
    result += b"xref\n0 6\n0000000000 65535 f \n"
    for offset in offsets:
        result += b"%010d 00000 n \n" % offset
    return result + b"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n" % start


FILES = {"original": pdf(b"sample"), "scan": pdf(), "first": pdf(b"first"), "second": pdf(b"second")}


def historical(version, filename):
    return subprocess.check_output(["git", "show", f"{version}:database/{filename}"], cwd=ROOT).decode("utf8")


def migrations(start, end):
    for version in range(start, end + 1):
        path, = (ROOT / "database/migrations").glob(f"{version:03}_*.sql")
        yield historical(V05, "migrations/" + path.name) if version <= 48 else path.read_text("utf8")


def sample_sql():
    seed = (Path(__file__).parent / "fixtures/048.sql").read_text("utf8")
    for key, content in FILES.items():
        seed = seed.replace(f"@{key}@", content.hex())
    return "SET openats.fixture='v06';\n" + seed.replace("@length@", str(len(LOCAL)))


@contextmanager
def sample(upgrade=False, through=48, *, owner_connection=False):
    # Reuse the project's ephemeral cluster and PG environment isolation, replacing
    # only the input SQL in a private directory. No external DSN is accepted.
    with tempfile.TemporaryDirectory(prefix="v06-") as tmp:
        base = Path(tmp)
        directory = base / "database"
        directory.mkdir()
        local = base / "files/v06/local.txt"
        local.parent.mkdir(parents=True)
        local.write_bytes(LOCAL)
        setup = [historical(V04 if upgrade else V05, "baseline.sql")]
        if upgrade:
            setup.extend(migrations(43, 48))
        setup.append(sample_sql())
        setup.extend(list(migrations(49, through)) * 2)
        (directory / "baseline.sql").write_text("\n".join(setup), encoding="utf8")
        with patch.object(verify_postgres, "HERE", directory), verify_postgres.temporary_database(owner_connection=owner_connection) as db:
            yield db, base / "files"


def require(actual, expected, label):
    if actual != expected:
        raise AssertionError(f"Unexpected result for {label}: {actual!r}, expected {expected!r}")


def fingerprint(data):
    return len(data), hashlib.sha256(data).hexdigest()


def check_files(c, directory):
    material = c.execute("""
        SELECT r.resume_id,r.candidate_id,r.resume_version,a.opening_id,a.original_name,a.pdf
        FROM t_resume_asset a JOIN t_resume r USING(company_id,asset_id) ORDER BY r.resume_id
    """).fetchall()
    require([(*row[:-1],fingerprint(row[-1])) for row in material], [
        (1,1,1,1,"原件.pdf",fingerprint(FILES["original"])),
        (2,1,2,2,"同内容.pdf",fingerprint(FILES["original"])),
        (19,1,3,1,"补件扫描.pdf",fingerprint(FILES["scan"])),
    ], "D originals")
    docs = c.execute("""SELECT n.offer_id,e.material_revision,e.document FROM t_onboarding n
        JOIN t_onboarding_event e USING(onboarding_id) WHERE e.document IS NOT NULL ORDER BY 2""")
    require([(o,v,fingerprint(b)) for o,v,b in docs], [
        (4,1,fingerprint(FILES["first"])), (4,2,fingerprint(FILES["second"]))], "D onboarding")
    require(c.execute("SELECT file_key,file_size,creator_id FROM t_file").fetchall(),
            [("v06/local.txt",len(LOCAL),3)], "D independent files")
    local = directory / "v06/local.txt"
    if local.is_symlink() or not local.is_file() or local.stat().st_size != len(LOCAL):
        raise AssertionError("D local file unavailable")
    require(fingerprint(local.read_bytes()), fingerprint(LOCAL), "D independent bytes")


def check(db, directory):
    with psycopg.connect(**db) as c, c.transaction():
        c.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ READ ONLY")

        def rows(label, sql, expected):
            require(c.execute(sql).fetchall(), expected, label)

        rows("A identity", """SELECT a.application_id,a.candidate_id,a.opening_id,p.account_id,p.access_id
            FROM t_application a LEFT JOIN t_portal_access p USING(company_id,application_id)
            WHERE a.application_id<=4 ORDER BY 1""", [(1,1,1,1,1),(2,1,2,1,2),(3,3,1,None,3),(4,4,1,None,None)])
        rows("D1 old draft", """SELECT revision,answers->>'EDUCATION',application_id FROM t_portal_intake
            JOIN t_portal_access USING(company_id,access_id) WHERE status='DRAFT'""", [(7,"原答案",None)])
        rows("A3 accepted", """SELECT revision,answers->>'EDUCATION',application_id FROM t_portal_intake
            JOIN t_portal_access USING(company_id,access_id) WHERE status='ACCEPTED'""", [(3,"旧版提交",3)])
        rows("A1 supplement", "SELECT application_id,candidate_id,resume_id FROM t_application_supplement", [(1,1,19)])
        rows("A1 temporary rights", """SELECT m.application_id,t.employee_id,t.downloadable,
            t.until_at > timestamptz '2024-03-12 00:00+08' FROM t_talent_access t
            JOIN t_talent_member m USING(member_id) ORDER BY 2""", [(1,5,False,True),(1,11,True,False)])
        rows("B funnel", """SELECT stage,count(*) FROM t_application WHERE opening_id=1 GROUP BY 1 ORDER BY 1""",
             [("ARRIVED",1),("INTERVIEW",3),("PENDING_ARRIVAL",1),("REJECTED",1),("SCREENING",8),("WAIT_RESPONSE",2)])
        rows("B historical/current visits", """SELECT a.application_id,a.version,a.flow_version,v.visit_id
            FROM t_application a LEFT JOIN t_stage_visit v ON v.application_id=a.application_id
            AND a.company_id=v.company_id AND v.exited_at IS NULL AND v.stage=a.stage AND v.flow_version=a.flow_version
            WHERE a.application_id BETWEEN 5 AND 17 ORDER BY 1""", [
            (5,1,2,51),(6,2,2,61),(7,1,2,71),(8,2,2,82),(9,2,2,92),(10,3,2,103),(11,1,2,111),
            (12,2,2,122),(13,3,2,133),(14,4,2,144),(15,5,2,None),(16,4,2,None),(17,3,2,173)])
        rows("B contiguous visits", """SELECT visit_id FROM (SELECT *,lead(entered_at) OVER
            (PARTITION BY application_id ORDER BY entered_at,visit_id) nxt FROM t_stage_visit) v
            WHERE nxt IS NOT NULL AND nxt IS DISTINCT FROM exited_at""", [])
        rows("B history", """SELECT source_visit_id,result_visit_id,command FROM t_advance_receipt
            WHERE application_id=10 ORDER BY version""", [(101,102,"ADVANCE"),(102,103,"RETURN")])
        rows("B pause and clock", """SELECT d.visit_id,d.remaining_ms,extract(epoch from d.due_at-p.started_at)::int
            FROM t_stage_pause p JOIN t_work_deadline d USING(company_id,application_id,visit_id)
            WHERE d.paused_at=p.started_at AND p.ended_at IS NULL""", [(61,3600000,3600)])
        rows("B two rounds", """SELECT i.round_no,p.interviewer_employee_id,p.participant_role,e.score,
            e.private_note IS NOT NULL FROM t_interview i JOIN t_interview_participation p USING(interview_id)
            LEFT JOIN t_interview_evaluation e USING(participation_id) WHERE i.visit_id=92 ORDER BY 1,2""",
            [(r,p,role,score,score is not None) for r in (1,2)
             for p,role,score in [(6,"SCORER",5),(8,"OBSERVER",None),(9,"SCORER",4)]])
        rows("C non-composable grants", """SELECT DISTINCT g.employee_id,m.menu_id FROM t_recruiting_assignment g
            JOIN t_role_employee e USING(employee_id) JOIN t_role_menu m USING(role_id)
            LEFT JOIN t_application_reader r ON r.assignment_id=g.assignment_id AND r.application_id=1
            WHERE g.company_id=1 AND g.role_code='R04' AND (g.assignment_id=3 OR r.owner_assignment_id=3)
              AND g.revoked_at IS NULL AND coalesce(g.valid_until,'infinity')>'2024-03-12 11:00+08'
              AND string_to_array(g.actions,',') @> ARRAY['APPLICATION_READ','RESUME_READ']
              AND m.menu_id IN (333,334) ORDER BY 1,2""", [(3,333),(3,334),(5,333)])
        rows("B approvals", """SELECT offer_id,round_no,reviewer_id,status FROM t_offer_review ORDER BY 1""",
             [(1,1,7,"PENDING"),(4,1,7,"APPROVED")])
        rows("B dispatch/seat", """SELECT o.offer_id,d.issue_seq,d.content_version,c.amount::text,d.approval_mode,
            d.state,s.status,i.occupation_id,r.decision,n.actual_date::text,h.channel
            FROM t_offer o JOIN t_offer_issue i USING(offer_id) JOIN t_offer_dispatch d USING(offer_id)
            JOIN t_offer_content c ON c.offer_id=d.offer_id AND c.content_version=d.content_version
            JOIN t_seat_occupation z ON z.occupation_id=i.occupation_id AND z.released_at IS NULL
            JOIN t_opening_seat s ON s.seat_id=z.seat_id LEFT JOIN t_offer_response r ON r.offer_id=d.offer_id
            LEFT JOIN t_onboarding n ON n.offer_id=r.offer_id LEFT JOIN t_onboarding_handoff h USING(onboarding_id)
            ORDER BY 1,2""", [
            (2,1,1,'10001.11','EXEMPT','REPLACED','OCCUPIED',1,None,None,None),
            (2,2,2,'10002.11','EXEMPT','LIVE','OCCUPIED',1,None,None,None),
            (3,1,1,'10001.11','EXEMPT','LIVE','OCCUPIED',2,'ACCEPT',None,None),
            (4,1,1,'10001.11','SINGLE','LIVE','FILLED',3,'ACCEPT','2024-03-09','MANUAL'),
            (5,1,1,'10001.11','EXEMPT','LIVE','OCCUPIED',4,'REJECT',None,None),
            (6,1,1,'10001.11','EXEMPT','ABANDONED','OCCUPIED',5,None,None,None)])
        check_files(c,directory)
        return c.execute("""SELECT table_name FROM information_schema.tables
            WHERE table_schema='public' AND table_type='BASE TABLE' ORDER BY 1""").fetchall()


def denied(db, directory):
    with psycopg.connect(**db) as c:
        if c.execute("SELECT to_regclass('t_flow_migration_item')").fetchone()[0]:
            for sql, error in [
                ("UPDATE t_stage_visit SET company_id=2 WHERE visit_id=51", psycopg.errors.ForeignKeyViolation),
                ("UPDATE t_stage_visit SET flow_version=99 WHERE visit_id=51", psycopg.errors.ForeignKeyViolation),
                ("UPDATE t_stage_visit SET flow_version=3 WHERE visit_id=51", psycopg.errors.CheckViolation),
                ("UPDATE t_stage_visit SET exited_at=entered_at WHERE visit_id=51", psycopg.errors.CheckViolation),
                ("""INSERT INTO t_stage_visit(company_id,application_id,stage,entered_by,flow_version)
                    SELECT company_id,application_id,stage,entered_by,flow_version FROM t_stage_visit
                    WHERE visit_id=51""", psycopg.errors.UniqueViolation),
            ]:
                try:
                    with c.transaction():
                        c.execute(sql)
                except error:
                    continue
                raise AssertionError("invalid visit accepted")
        try:
            with c.transaction():
                c.execute("UPDATE t_offer_review SET reviewer_id=3, reviewer_assignment=3 WHERE offer_id=1")
        except psycopg.errors.CheckViolation:
            pass
        else:
            raise AssertionError("self approval accepted")
        local = directory / "v06/local.txt"
        for data in (None, LOCAL + b"!", b"x"*len(LOCAL)):
            if data is None:
                local.unlink()
            else:
                local.write_bytes(data)
            try:
                check_files(c,directory)
            except AssertionError as exc:
                if "D local file" not in str(exc) and "D independent bytes" not in str(exc):
                    raise
            else:
                raise AssertionError("missing or changed file accepted")
        local.write_bytes(LOCAL)
        with c.transaction(force_rollback=True):
            c.execute("UPDATE t_file SET file_key='https://storage.invalid/not-local'")
            try:
                check_files(c,directory)
            except AssertionError as exc:
                if "D independent files" not in str(exc):
                    raise
            else:
                raise AssertionError("URL accepted in place of an independent file")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--upgrade-to", type=int, default=48)
    end = parser.parse_args().upgrade_to
    if end < 48:
        parser.error("expected version 048 or later")
    with sample(through=end) as (db, files):
        baseline = check(db,files)
        denied(db,files)
        require(check(db,files), baseline, "unchanged after denied actions")
    with sample(True, end) as (db, files):
        require(check(db,files), baseline, "042 to 048 table coverage")
    print(f"v0.6 A-D database/file checks passed on 048 and 042->048 through {end:03}; {len(baseline)} tables.")


if __name__ == "__main__":
    main()
