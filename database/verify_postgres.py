"""Run against a disposable local PostgreSQL cluster, never a configured database."""
import hashlib
import os
import re
import secrets
import socket
import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager
from pathlib import Path

import psycopg
from psycopg import sql

from create_local_admin import create_admin

HERE = Path(__file__).resolve().parent
LOOPBACK = "127.0.0.1"


@contextmanager
def temporary_database(*, check_upgrade=False, owner_connection=False):
    runtime = HERE.parent / ".runtime"
    runtime.mkdir(exist_ok=True)
    # Do not inherit database selection, login, or service settings.
    env = {k: v for k, v in os.environ.items() if not k.upper().startswith("PG")}
    with tempfile.TemporaryDirectory(dir=runtime, prefix="pg-test-") as tmp:
        root = Path(tmp).resolve()
        if root.parent != runtime.resolve():
            raise RuntimeError("Unexpected temporary database path")
        with socket.socket() as sock:
            sock.bind((LOOPBACK, 0))
            port = sock.getsockname()[1]

        data = root / "data"
        owner = secrets.token_urlsafe(32)
        password_file = root / "init.pw"
        password_file.write_text(owner + "\n", encoding="ascii")
        try:
            subprocess.run([
                "initdb", "-D", data, "-U", "fixture_owner", "--no-locale", "-E", "UTF8",
                "--auth=scram-sha-256", f"--pwfile={password_file}",
            ], env=env, check=True, stdout=subprocess.DEVNULL)
        finally:
            password_file.unlink(missing_ok=True)

        with (data / "postgresql.conf").open("a", encoding="ascii") as config:
            config.write(f"\nlisten_addresses = '{LOOPBACK}'\nport = {port}\n")
            config.write("unix_socket_directories = ''\ntimezone = 'Asia/Shanghai'\n")
        control = ["pg_ctl", "-D", data, "-w"]
        log = root / "postgres.log"
        try:
            subprocess.run([*control, "-l", log, "start"], env=env, check=True, stdout=subprocess.DEVNULL)
        except subprocess.CalledProcessError:
            if log.is_file():
                print(log.read_text(encoding="utf-8", errors="replace")[-800:])
            raise
        try:
            params = dict(host=LOOPBACK, hostaddr=LOOPBACK, port=port, user="fixture_owner",
                          password=owner, connect_timeout=5, autocommit=True)
            with psycopg.connect(**params, dbname="postgres") as admin:
                actual = Path(admin.execute("SHOW data_directory").fetchone()[0])
                if not actual.samefile(data):
                    raise RuntimeError("Refusing to use an existing PostgreSQL cluster")
                admin.execute("CREATE DATABASE openats")
                secret = secrets.token_urlsafe(32)
                admin.execute(sql.SQL("CREATE ROLE fixture_app LOGIN PASSWORD {}").format(sql.Literal(secret)))

            subprocess.run([
                "psql", "-X", "-q", "-v", "ON_ERROR_STOP=1", "-h", LOOPBACK, "-p", str(port),
                "-U", "fixture_owner", "-d", "openats", "-f", HERE / "baseline.sql",
            ], env={**env, "PGPASSWORD": owner, "PGCLIENTENCODING": "UTF8"}, check=True)

            with psycopg.connect(**params, dbname="openats") as admin:
                admin.execute("GRANT USAGE ON SCHEMA public TO fixture_app")
                admin.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO fixture_app")
                admin.execute("GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO fixture_app")
            if check_upgrade:
                with psycopg.connect(**params, dbname="postgres") as owner_db:
                    owner_db.execute("CREATE DATABASE upgrade_test")
                verify_recruiting_upgrade(params)
            if owner_connection:
                yield dict(params, dbname="openats")
            else:
                yield dict(params, dbname="openats", user="fixture_app", password=secret)
        finally:
            subprocess.run([*control, "-m", "fast", "stop"], env=env, check=True, stdout=subprocess.DEVNULL)


def verify_read_permission_upgrade(db):
    """Exercise both an old baseline and a conflicting local customization in the disposable cluster."""
    upgrade = (HERE / "migrations/001_management_read_permissions.sql").read_text(encoding="utf-8")
    definitions = """
        SELECT menu_id, parent_id, menu_name, menu_type, perms_type, api_perms, web_perms,
               context_menu_id, visible_flag, disabled_flag, deleted_flag
        FROM t_menu WHERE menu_id BETWEEN 270 AND 275 ORDER BY menu_id
    """
    baseline = db.execute(definitions).fetchall()
    assert len(baseline) == 6
    db.execute("DELETE FROM t_menu WHERE menu_id BETWEEN 270 AND 275")
    db.execute("INSERT INTO t_role_menu(role_id, menu_id) VALUES (90001, 103), (90001, 275)")
    try:
        db.execute(upgrade)
    except psycopg.errors.RaiseException as conflict:
        db.execute("ROLLBACK")
        assert "275" in str(conflict)
    else:
        raise AssertionError("Migration accepted a stale assignment")
    assert db.execute(definitions).fetchall() == []
    db.execute("DELETE FROM t_role_menu WHERE role_id=90001 AND menu_id=275")
    for _ in range(2):
        db.execute(upgrade)
        assert db.execute(definitions).fetchall() == baseline
        assert db.execute("SELECT role_id, menu_id FROM t_role_menu").fetchall() == [(90001, 103)]
    db.execute("DELETE FROM t_role_menu WHERE role_id=90001")
    print("Read permission upgrade, conflict rollback, repeat and grant preservation passed.")


def snapshot(db):
    """Fingerprint every table, not just row counts. Include identity state and application privileges."""
    tables = db.execute("SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY 1").fetchall()
    result = {}
    for (table,) in tables:
        rows = db.execute(sql.SQL("SELECT to_jsonb(t)::text FROM public.{} t ORDER BY 1")
                          .format(sql.Identifier(table))).fetchall()
        result[table] = hashlib.sha256(repr(rows).encode()).digest()
    result["sequences"] = db.execute("""
        SELECT sequencename, last_value, start_value, increment_by,
               has_sequence_privilege('fixture_app',format('public.%I',sequencename),'USAGE')
        FROM pg_sequences WHERE schemaname='public' ORDER BY 1
    """).fetchall()
    result["grants"] = db.execute("""
        SELECT table_name, privilege_type FROM information_schema.role_table_grants
        WHERE table_schema='public' AND grantee='fixture_app' ORDER BY 1,2
    """).fetchall()
    result["columns"] = db.execute("""
        SELECT table_name,column_name,data_type,is_nullable,column_default,is_identity
        FROM information_schema.columns WHERE table_schema='public' ORDER BY 1,2
    """).fetchall()
    result["constraints"] = db.execute("""
        SELECT conrelid::regclass::text,conname,pg_get_constraintdef(oid) FROM pg_constraint
        WHERE connamespace='public'::regnamespace ORDER BY 1,2
    """).fetchall()
    # pg_restore may move the varchar-to-text cast from each string literal to the whole array.
    # Compare the identical ordered literals, column, operator and destination type.
    def canonical(definition):
        literal = r"'(?:[^']|'')*'::character varying"
        definition = re.sub(r"\((" + literal + r")\)::text", r"\1", definition)
        return re.sub(r"\((ARRAY\[" + literal + r"(?:, " + literal + r")*\])\)::text\[\]", r"\1", definition)
    result["constraints"] = [(table, name, canonical(definition))
                             for table, name, definition in result["constraints"]]
    result["indexes"] = db.execute("SELECT indexdef FROM pg_indexes WHERE schemaname='public' ORDER BY 1").fetchall()
    result["indexes"] = [(canonical(definition),) for (definition,) in result["indexes"]]
    return result


def recovery_tool(owner, tool, *arguments):
    env = {k: v for k, v in os.environ.items() if not k.upper().startswith("PG")}
    subprocess.run([tool, "-w", "-h", LOOPBACK, "-p", str(owner["port"]), "-U", owner["user"], *arguments],
                   env={**env, "PGPASSWORD": owner["password"], "PGCLIENTENCODING": "UTF8"}, check=True)


def verify_recruiting_upgrade(owner):
    """Only in the disposable cluster, against the previous menu sequence and schema."""
    with psycopg.connect(**owner, dbname="upgrade_test") as db:
        current = (HERE / "baseline.sql").read_text(encoding="utf-8")
        previous, marker, _ = current.partition("CREATE TABLE t_recruiting_company")
        assert marker and "START WITH 398" in previous
        db.execute(previous.replace("START WITH 398", "START WITH 304") + "COMMIT;")
        upgrade = (HERE / "migrations/002_recruiting.sql").read_text(encoding="utf-8")
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,103),(9100,311)")
        try:
            db.execute(upgrade)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("Upgrade adopted a stale grant")
        assert db.execute("SELECT to_regclass('t_recruiting_company')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=311")
        for _ in range(2):
            db.execute(upgrade)
            assert db.execute("SELECT count(*) FROM t_recruiting_member").fetchone()[0] == 0
            assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 310 AND 313").fetchone()[0] == 4
            assert db.execute("SELECT role_id, menu_id FROM t_role_menu").fetchall() == [(9100,103)]
        assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 313
        opening = (HERE / "migrations/003_opening.sql").read_text(encoding="utf-8")
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,322)")
        try:
            db.execute(opening)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("T03 retained grant was adopted")
        assert db.execute("SELECT to_regclass('t_opening')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=322")
        for _ in range(2):
            db.execute(opening)
            assert db.execute("SELECT count(*) FROM t_opening_seat").fetchone()[0] == 0
            assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
        assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 323
        application = (HERE / "migrations/004_application.sql").read_text(encoding="utf-8")
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,332)")
        try:
            db.execute(application)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("T04 retained grant was adopted")
        assert db.execute("SELECT to_regclass('t_candidate')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=332")
        for _ in range(2):
            db.execute(application)
            assert db.execute("SELECT count(*) FROM t_application").fetchone()[0] == 0
            assert db.execute("SELECT count(*) FROM t_application_source").fetchone()[0] == 3
            assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
        assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 332
        board = (HERE / "migrations/005_board.sql").read_text(encoding="utf-8")
        # Exercise the upgrade against an existing T04 screening visit, not just an empty schema.
        db.execute("""
            INSERT INTO t_recruiting_company(company_id,approval_ref,company_name,created_by)
                VALUES(1,'fixture','Example',1);
            INSERT INTO t_recruiting_department VALUES(1,1);
            INSERT INTO t_recruiting_member VALUES(1,2,1);
            INSERT INTO t_recruiting_assignment(assignment_id,company_id,employee_id,role_code,actions,fields,granted_by)
                VALUES(1,1,2,'R04','OPENING_READ,APPLICATION_READ','',1);
            INSERT INTO t_opening(opening_id,company_id,department_id,title,location,owner_employee_id,
                                  owner_assignment_id,seat_count,created_by)
                VALUES(1,1,1,'Sample','Test',2,1,1,2);
            INSERT INTO t_candidate(candidate_id,company_id,name,email,created_by)
                VALUES(1,1,'Sample','sample@example.invalid',2);
            INSERT INTO t_resume(resume_id,company_id,candidate_id,resume_version,name,resume_text,created_by)
                VALUES(1,1,1,1,'Sample','Fixture',2);
            INSERT INTO t_application(application_id,company_id,opening_id,candidate_id,resume_id,source_code,
                                      source_name,applied_date,precision,evidence_ref,created_by,assignment_id)
                VALUES(1,1,1,1,1,'UNKNOWN','Unknown','2025-01-02','DATE','Fixture',2,1);
            INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,entered_by)
                VALUES(1,1,'SCREENING','2025-01-04 10:00:00+08',2);
        """)
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,342)")
        try:
            db.execute(board)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("T05 retained grant was adopted")
        assert db.execute("SELECT to_regclass('t_application_reader')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=342")
        for _ in range(2):
            db.execute(board)
            assert db.execute("""
                SELECT flow_version,recorded_at=entered_at,exited_at IS NULL,entered_at='2025-01-04 10:00:00+08'
                FROM t_stage_visit WHERE application_id=1 AND stage='SCREENING'
            """).fetchall() == [(1, True, True, True)]
            assert db.execute("SELECT count(*) FROM t_advance_receipt").fetchone()[0] == 0
            assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 340 AND 342").fetchone()[0] == 3
            assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
        assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 342
        interview = (HERE / "migrations/006_interview.sql").read_text(encoding="utf-8")
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,353)")
        try:
            db.execute(interview)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("T06 retained grant was adopted")
        assert db.execute("SELECT to_regclass('t_interview')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=353")
        for _ in range(2):
            db.execute(interview)
            assert db.execute("SELECT count(*) FROM t_interview").fetchone()[0] == 0
            assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 350 AND 353").fetchone()[0] == 4
            assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
            assert db.execute("SELECT stage FROM t_application WHERE application_id=1").fetchone() == ("SCREENING",)
        offer = (HERE / "migrations/007_offer.sql").read_text(encoding="utf-8")
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,363)")
        try:
            db.execute(offer)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("T07 retained grant was adopted")
        assert db.execute("SELECT to_regclass('t_offer')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=363")
        for _ in range(2):
            db.execute(offer)
            assert db.execute("SELECT count(*) FROM t_offer").fetchone()[0] == 0
            assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 360 AND 363").fetchone()[0] == 4
            assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
            assert db.execute("SELECT stage FROM t_application WHERE application_id=1").fetchone() == ("SCREENING",)
        issue = (HERE / "migrations/008_issue.sql").read_text(encoding="utf-8")
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,364)")
        try:
            db.execute(issue)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("T08 retained grant was adopted")
        assert db.execute("SELECT to_regclass('t_offer_issue')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=364")
        for _ in range(2):
            db.execute(issue)
            assert db.execute("SELECT count(*) FROM t_offer_issue").fetchone()[0] == 0
            assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id  = 364").fetchone()[0] == 1
            assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
            assert db.execute("SELECT stage FROM t_application WHERE application_id=1").fetchone() == ("SCREENING",)
        # Save the previous working state before T09. The archive is removed with this disposable cluster.
        db.execute("GRANT USAGE ON SCHEMA public TO fixture_app")
        db.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO fixture_app")
        db.execute("GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO fixture_app")
        before = snapshot(db)
        archive = Path(db.execute("SHOW data_directory").fetchone()[0]).parent / "before-t09.dump"
        recovery_tool(owner, "pg_dump", "-Fc", "-d", "upgrade_test", "-f", archive)
        response = (HERE / "migrations/009_response.sql").read_text(encoding="utf-8")
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,368)")
        try:
            db.execute(response)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert "conflicting" in str(error)
        else:
            raise AssertionError("T09 retained grant was adopted")
        assert db.execute("SELECT to_regclass('t_offer_response')").fetchone()[0] is None
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=368")
        for _ in range(2):
            db.execute(response)
            assert db.execute("SELECT count(*) FROM t_offer_response").fetchone()[0] == 0
            assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 365 AND 368").fetchone()[0] == 4
            assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
            assert db.execute("SELECT stage FROM t_application WHERE application_id=1").fetchone() == ("SCREENING",)
        assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 368
        db.execute("CREATE DATABASE restored_test TEMPLATE template0")
        recovery_tool(owner, "pg_restore", "--exit-on-error", "--single-transaction", "-d", "restored_test", archive)
        with psycopg.connect(**owner, dbname="restored_test") as restored:
            assert restored.execute("SELECT to_regclass('t_offer_response')").fetchone()[0] is None
            after = snapshot(restored)
            assert before == after, [k for k in before.keys() | after.keys() if before.get(k) != after.get(k)]
            restored.execute("SET ROLE fixture_app")
            assert restored.execute("SELECT stage FROM t_application WHERE application_id=1").fetchone() == ("SCREENING",)
            assert not restored.execute("SELECT has_schema_privilege(current_user,'public','CREATE')").fetchone()[0]
            restored.execute("RESET ROLE")
            restored.execute(response)
            restored.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO fixture_app")
            restored.execute("GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO fixture_app")
            restored.execute("SET ROLE fixture_app")
            assert restored.execute("""
                SELECT bool_and(has_sequence_privilege(current_user, oid, 'USAGE'))
                FROM pg_class WHERE relnamespace='public'::regnamespace AND relkind='S'
            """).fetchone() == (True,)
            assert not restored.execute("SELECT has_schema_privilege(current_user,'public','CREATE')").fetchone()[0]
            assert restored.execute("SELECT count(*) FROM t_offer_response").fetchone()[0] == 0
        upgrade = (HERE / "migrations/010_resume_assets.sql").read_text(encoding="utf-8")
        before_assets = snapshot(db)
        old = archive.with_name("before-assets.dump")
        recovery_tool(owner, "pg_dump", "-Fc", "-d", "upgrade_test", "-f", old)
        db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,334)")
        try:
            db.execute(upgrade)
        except psycopg.errors.RaiseException:
            db.execute("ROLLBACK")
        else:
            raise AssertionError("Stale resume permission accepted")
        assert db.execute("SELECT to_regclass('t_resume_asset')").fetchone() == (None,)
        db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=334")
        db.execute(upgrade)
        db.execute(upgrade)
        db.execute("CREATE DATABASE restored_assets TEMPLATE template0")
        recovery_tool(owner, "pg_restore", "--exit-on-error", "--single-transaction", "-d", "restored_assets", old)
        with psycopg.connect(**owner, dbname="restored_assets") as rolled_back:
            assert snapshot(rolled_back) == before_assets
            assert rolled_back.execute("SELECT to_regclass('t_resume_asset')").fetchone() == (None,)
            rolled_back.execute(upgrade)
            assert snapshot(rolled_back)["columns"] == snapshot(db)["columns"]
            verify_v02_legacy_fixture(rolled_back, owner, archive)
        print("T12 permission conflict, full pre-010 recovery and repeat upgrade passed.")
        verify_assignment_upgrade(db)
        verify_period_upgrade(db)
        verify_jd_upgrade(db)
        verify_flow_upgrade(db)
        verify_visit_upgrade(db)
        verify_interview_visit_upgrade(db)
        verify_return_upgrade(db)
        verify_terminal_upgrade(db)
        verify_pause_upgrade(db)
        verify_capacity_upgrade(db)
        verify_case_upgrade(db)
        verify_correction_upgrade(db)
        verify_closure_upgrade(db)
        assert db.execute("SELECT body_format, asset_id FROM t_resume LIMIT 1").fetchone() == ("PLAIN", None)
        print("T08 archive restored into a separate empty database, snapshot matched and T09 reapplied.")
    print("T02 through T09 isolated upgrade, stale authorization rollback and repeat passed.")


def verify_v02_legacy_fixture(db, owner, archive):
    """Use the independently restored 010 database, never the configured local development database."""
    assert db.execute("SELECT current_database()").fetchone() == ("restored_assets",)
    db.execute("""
        INSERT INTO t_opening_seat(company_id,opening_id,department_id,seat_no,location,owner_employee_id,
            owner_assignment_id,opened_at,status)
        SELECT company_id,opening_id,department_id,1,location,owner_employee_id,owner_assignment_id,
            opened_at,'OCCUPIED' FROM t_opening WHERE opening_id=1;
        INSERT INTO t_resume_asset(asset_id,company_id,opening_id,assignment_id,uploader_id,original_name,pdf,extracted_text)
            VALUES ('fixture-pdf',1,1,1,2,'fixture.pdf',convert_to('%PDF-1.4 fixture %%EOF','UTF8'),'Fixture');
        UPDATE t_resume SET asset_id='fixture-pdf' WHERE resume_id=1;
        INSERT INTO t_candidate(candidate_id,company_id,name,email,created_by)
            VALUES(2,1,'Second','second@example.invalid',2);
        INSERT INTO t_resume(resume_id,company_id,candidate_id,resume_version,name,resume_text,created_by)
            VALUES(2,1,2,1,'Second','Fixture',2);
        INSERT INTO t_application(application_id,company_id,opening_id,candidate_id,resume_id,source_code,
            source_name,applied_date,precision,evidence_ref,created_by,assignment_id,stage,version)
            VALUES(2,1,1,2,2,'UNKNOWN','Unknown','2025-01-05','DATE','Fixture',2,1,'REJECTED',4);
        INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,entered_by,previous_stage,next_stage,exited_at)
            VALUES (1,2,'SCREENING','2025-01-06',2,NULL,'INTERVIEW','2025-01-07'),
                   (1,2,'INTERVIEW','2025-01-07',2,'SCREENING','WAIT_RESPONSE','2025-01-08'),
                   (1,2,'WAIT_RESPONSE','2025-01-08',2,'INTERVIEW','REJECTED','2025-01-09');
        INSERT INTO t_offer(offer_id,company_id,application_id,opening_id,seat_id,assignment_id,created_by,
            request_id,application_version,status,version)
        SELECT 10,1,2,1,seat_id,1,2,'historical',2,'REJECTED',4 FROM t_opening_seat WHERE opening_id=1;
        INSERT INTO t_offer_content(offer_id,title,department_id,department_name,location,seat_location,
            seat_no,amount,currency,period) VALUES(10,'Role',1,'Unit','West','West',1,100,'CNY','MONTH');
        INSERT INTO t_seat_occupation(company_id,opening_id,seat_id,offer_id,content_version,occupied_by)
        SELECT 1,1,seat_id,10,1,2 FROM t_opening_seat WHERE opening_id=1;
        INSERT INTO t_offer_issue(offer_id,occupation_id,company_id,application_id,content_version,expected_version,
            assignment_id,issued_by,issued_at,rule_version,rule_department_id,request_id)
        SELECT 10,occupation_id,1,2,1,1,1,2,'2025-01-08','fixture',1,'old' FROM t_seat_occupation WHERE offer_id=10;
        INSERT INTO t_offer_response(offer_id,company_id,decision,responded_at,recorded_by,evidence,
            handler_assignment_id,handler_employee_id) VALUES(10,1,'REJECT','2025-01-09',2,'Sample',1,2);
    """)
    def facts():
        return db.execute("""SELECT company_id,stage,count(*) FROM t_application GROUP BY 1,2 ORDER BY 1,2""").fetchall()
    before = snapshot(db)
    source = archive.with_name("v01-010.dump")
    recovery_tool(owner, "pg_dump", "-Fc", "-d", "restored_assets", "-f", source)
    restore_fixture(owner, db, "pre_v02_recovery", source, before)
    groups = facts()
    assert groups == [(1, "REJECTED", 1), (1, "SCREENING", 1)]
    for number in range(11, 25):
        path, = (HERE / "migrations").glob(f"{number:03}_*.sql")
        db.execute(path.read_text(encoding="utf-8"))
    after = snapshot(db)
    assert groups == facts()
    for name in ("t_role_menu", "t_recruiting_assignment", "t_offer_response", "t_offer_issue",
                 "t_resume_asset", "t_resume", "t_seat_occupation"):
        assert before[name] == after[name], name
    assert db.execute("SELECT intake_status FROM t_opening WHERE opening_id=1").fetchone() == ("STOPPED",)
    assert db.execute("SELECT count(*) FROM t_offer o JOIN t_stage_visit v USING(company_id,application_id,visit_id) WHERE v.stage='INTERVIEW'").fetchone() == (1,)
    print("V02-A01 full 010 through 024 preserved active, terminal, pending release, attachment bytes and grants.")
    verify_additive_upgrade(db, "025_opening_publication.sql", ["t_opening_publication"])
    verify_additive_upgrade(db, "026_portal_access.sql", ["t_portal_access", "t_portal_event"])
    intake = (HERE / "migrations/027_portal_intake.sql").read_text(encoding="utf-8")
    preserved = [row for row in db.execute("SELECT application_id,created_by,assignment_id,stage FROM t_application ORDER BY 1")]
    db.execute(intake)
    assert db.execute("SELECT application_id,created_by,assignment_id,stage FROM t_application ORDER BY 1").fetchall() == preserved
    assert db.execute("SELECT count(*) FROM t_portal_intake").fetchone() == (0,)
    installed = snapshot(db)
    db.execute(intake)
    assert snapshot(db) == installed
    print("027 portal intake upgrade and replay passed")
    supplement = (HERE / "migrations/028_application_supplement.sql").read_text(encoding="utf-8")
    db.execute(supplement)
    upgraded = snapshot(db)
    for key, rows in installed.items():
        if isinstance(rows, list):
            expected = [r for r in rows if not (key == "constraints" and r[0] == "t_resume" and "REFERENCES t_portal_intake" in r[2])]
            assert set(expected).issubset(upgraded[key]), key
        else:
            assert rows == upgraded[key], key
    assert db.execute("SELECT count(*) FROM pg_constraint WHERE conrelid='t_resume'::regclass AND confrelid='t_portal_access'::regclass").fetchone() == (1,)
    db.execute(supplement)
    assert snapshot(db) == upgraded
    print("028 supplement upgrade and replay preserved existing records and grants")
    verify_additive_upgrade(db, "029_interview_option.sql", ["t_interview_option"])
    verify_additive_upgrade(db, "030_portal_withdrawal.sql", ["t_portal_withdrawal"])
    responses = db.execute("SELECT offer_id,decision,recorded_by FROM t_offer_response ORDER BY 1").fetchall()
    online = (HERE / "migrations/031_online_offer.sql").read_text(encoding="utf-8")
    db.execute(online)
    assert responses == db.execute("SELECT offer_id,decision,recorded_by FROM t_offer_response ORDER BY 1").fetchall()
    after_online = snapshot(db)
    db.execute(online)
    assert snapshot(db) == after_online
    verify_additive_upgrade(db,"032_screening.sql",["t_screen_round","t_screen_task"])
    verify_additive_upgrade(db,"033_talent.sql",["t_talent_member","t_talent_access","t_talent_invite"])
    old = db.execute("SELECT * FROM t_menu ORDER BY menu_id").fetchall()
    migration = (HERE / "migrations/034_referral.sql").read_text(encoding="utf-8")
    db.execute(migration)
    assert old == db.execute("SELECT * FROM t_menu WHERE menu_id NOT BETWEEN 304 AND 308 ORDER BY menu_id").fetchall()
    assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 304 AND 308").fetchone()[0] == 5
    verify_additive_upgrade(db,"034_referral.sql",["t_referral","t_referral_decision","t_referral_reward"])
    old = db.execute("SELECT * FROM t_menu ORDER BY menu_id").fetchall()
    migration = (HERE / "migrations/035_report.sql").read_text(encoding="utf-8")
    db.execute(migration)
    assert old == db.execute("SELECT * FROM t_menu WHERE menu_id NOT BETWEEN 314 AND 317 ORDER BY menu_id").fetchall()
    assert db.execute("SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 314 AND 317").fetchone()[0] == 4
    verify_additive_upgrade(db,"035_report.sql",["t_report_snapshot"])
    migration = (HERE / "migrations/036_careers_account.sql").read_text(encoding="utf-8")
    db.execute(migration)
    current = snapshot(db)
    db.execute(migration)
    assert current == snapshot(db)
    # No v0.4 business writes yet. Rehearse a complete restore with the old application schema.
    backup_v03 = archive.with_name("pre-v04.dump")
    recovery_tool(owner, "pg_dump", "-Fc", "-d", "restored_assets", "-f", backup_v03)
    prior_v03 = snapshot(db)
    rounds = (HERE / "migrations/037_interview_round.sql").read_text(encoding="utf-8")
    db.execute(rounds)
    migrated = snapshot(db)
    db.execute(rounds)
    assert migrated == snapshot(db)
    arrangement = (HERE / "migrations/038_interview_arrangement.sql").read_text(encoding="utf-8")
    db.execute(arrangement)
    installed = snapshot(db)
    db.execute(arrangement)
    assert snapshot(db) == installed
    permissions = {"041_work_reminders.sql": (318,"t_work_deadline"),
                   "042_interview_invitations.sql": (319,"t_interview_invite_batch")}
    for filename in ("039_interview_evaluation.sql", "040_interview_waiver.sql", *permissions):
        upgrade = (HERE / "migrations" / filename).read_text(encoding="utf-8")
        if filename in permissions:
            menu, table = permissions[filename]
            db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(9100,%s)", (menu,))
            try:
                db.execute(upgrade)
            except psycopg.errors.RaiseException as error:
                db.execute("ROLLBACK")
                assert "residual role grant" in str(error)
                assert db.execute("SELECT to_regclass(%s)", (table,)).fetchone() == (None,)
            else:
                raise AssertionError(f"{filename} accepted a stale role grant")
            db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=%s", (menu,))
            print(filename, "rejected a stale permission and rolled back.")
        db.execute(upgrade)
        installed = snapshot(db)
        db.execute(upgrade)
        assert snapshot(db) == installed
    restore_fixture(owner, db, "pre_v04_recovery", backup_v03, prior_v03)
    before_v05 = snapshot(db)
    backup_v04 = archive.with_name("pre-v05.dump")
    recovery_tool(owner, "pg_dump", "-Fc", "-d", "restored_assets", "-f", backup_v04)
    for number in range(43, 49):
        path, = (HERE / "migrations").glob(f"{number:03}_*.sql")
        upgrade = path.read_text(encoding="utf-8")
        db.execute(upgrade)
        installed = snapshot(db)
        db.execute(upgrade)
        assert snapshot(db) == installed, path.name
    assert db.execute("""SELECT d.offer_id,d.issue_seq,d.deadline,r.decision
        FROM t_offer_dispatch d JOIN t_offer_response r USING(offer_id,issue_seq)
        WHERE d.offer_id=10""").fetchall() == [(10,1,None,"REJECT")]
    restore_fixture(owner, db, "pre_v05_recovery", backup_v04, before_v05)
    current_v05 = archive.with_name("post-v05.dump")
    recovery_tool(owner, "pg_dump", "-Fc", "-d", "restored_assets", "-f", current_v05)
    restore_fixture(owner, db, "post_v05_recovery", current_v05, installed)
    # Existing databases must take every post-048 migration. A second run is data preserving.
    from inventory import check_inventory, inventory
    for number in range(49, 57):
        path, = (HERE / "migrations").glob(f"{number:03}_*.sql")
        migration = path.read_text(encoding="utf8")
        db.execute(migration)
        after = snapshot(db)
        db.execute(migration)
        assert snapshot(db) == after, path.name
    check_inventory(db, inventory())
    assert not db.execute("SELECT 1 FROM t_role_menu WHERE menu_id BETWEEN 400 AND 430").fetchone()
    verify_v02_recovery(db, owner, archive, before)


def verify_additive_upgrade(db, filename, tables):
    prior = snapshot(db)
    migration = (HERE / "migrations" / filename).read_text(encoding="utf-8")
    for attempt in range(2):
        db.execute(migration)
        for name in tables:
            assert db.execute(sql.SQL("SELECT count(*) FROM {}").format(sql.Identifier(name))).fetchone() == (0,)
        current = snapshot(db)
        for name, value in prior.items():
            if isinstance(value, list):
                assert set(value).issubset(current[name]), name
            else:
                assert current[name] == value, name
        if attempt == 0:
            installed = current
        else:
            assert installed == current
    print(filename, "upgrade and replay preserved all previous records.")


def restore_fixture(owner, db, database, dump, expected):
    db.execute(sql.SQL("CREATE DATABASE {} TEMPLATE template0").format(sql.Identifier(database)))
    recovery_tool(owner, "pg_restore", "--exit-on-error", "--single-transaction", "-d", database, dump)
    with psycopg.connect(**owner, dbname=database) as copy:
        actual = snapshot(copy)
        differences = sorted(key for key in expected.keys() | actual.keys() if expected.get(key) != actual.get(key))
        if "indexes" in differences:
            print("Index delta", sorted(set(expected["indexes"]) ^ set(actual["indexes"])))
        assert not differences, (database, differences)
    print(f"Restored {database} with identical rows, columns, sequences, constraints, indexes and application grants.")


def verify_v02_recovery(db, owner, archive, before):
    with psycopg.connect(**owner, dbname="openats") as clean:
        fresh = snapshot(clean)
    upgraded = snapshot(db)
    assert upgraded["columns"] == fresh["columns"], sorted(set(upgraded["columns"]) ^ set(fresh["columns"]))[:5]
    # PostgreSQL names generated constraints differently when a column is added later.
    for key in ("constraints", "indexes"):
        def structural(state):
            if key == "constraints":
                return sorted((table, definition) for table, _, definition in state[key])
            return sorted(definition.split(" ON ", 1)[1] + str(definition.startswith("CREATE UNIQUE"))
                          for (definition,) in state[key])
        assert structural(upgraded) == structural(fresh), (key, list(set(structural(upgraded)) ^ set(structural(fresh)))[:3])

    # Isolate the retired release account. No production accounts or shared clusters are involved.
    db.execute("CREATE ROLE fixture_v02 NOLOGIN")
    db.execute("REVOKE SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public FROM fixture_app")
    db.execute("REVOKE USAGE ON ALL SEQUENCES IN SCHEMA public FROM fixture_app")
    db.execute("GRANT USAGE ON SCHEMA public TO fixture_v02")
    db.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO fixture_v02")
    db.execute("GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO fixture_v02")
    db.execute("SET ROLE fixture_v02")
    try:
        with db.transaction():
            assert db.execute("UPDATE t_opening SET confidential=TRUE,version=version+1 WHERE opening_id=1").rowcount == 1
            assert db.execute("""INSERT INTO t_stage_pause(company_id,application_id,visit_id,created_by,
                created_assignment_id,handler_assignment_id,reason_code,reason_note,resume_condition,review_date)
                SELECT company_id,application_id,visit_id,2,1,1,'OTHER','fixture','review',current_date
                FROM t_stage_visit WHERE application_id=1 AND exited_at IS NULL""").rowcount == 1
            db.execute("UPDATE t_application SET version=version+1 WHERE application_id=1")
            db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=103")
    finally:
        db.execute("RESET ROLE")
    current = snapshot(db)
    assert current["t_role_menu"] != before["t_role_menu"]
    delta = archive.with_name("v02-024.dump")
    recovery_tool(owner, "pg_dump", "-Fc", "-d", "restored_assets", "-f", delta)
    restore_fixture(owner, db, "post_v02_recovery", delta, current)
    with psycopg.connect(**owner, dbname="post_v02_recovery") as copy:
        copy.execute("SET ROLE fixture_app")
        try:
            copy.execute("SELECT opening_id FROM t_opening")
        except psycopg.errors.InsufficientPrivilege:
            pass
        else:
            raise AssertionError("Retired reader retained opening access")
        try:
            with copy.transaction(force_rollback=True):
                copy.execute("UPDATE t_application SET version=version+1 WHERE application_id=1")
        except psycopg.errors.InsufficientPrivilege:
            pass
        else:
            raise AssertionError("Retired writer retained application access")
        finally:
            copy.execute("RESET ROLE")
        copy.execute("SET ROLE fixture_v02")
        assert copy.execute("SELECT confidential FROM t_opening WHERE opening_id=1").fetchone() == (True,)
        assert copy.execute("SELECT count(*) FROM t_stage_pause WHERE ended_at IS NULL").fetchone() == (1,)
        assert copy.execute("SELECT count(*) FROM t_role_menu WHERE role_id=9100 AND menu_id=103").fetchone() == (0,)
        with copy.transaction(force_rollback=True):
            assert copy.execute("UPDATE t_application SET version=version+1 WHERE application_id=1").rowcount == 1
            copy.execute("""INSERT INTO t_recruiting_company(company_id,approval_ref,company_name,created_by)
                         VALUES(95000,'v02seed','Company 95000',1)""")
            assert copy.execute("""SELECT count(*) FROM v_flow_node WHERE company_id=95000 AND flow_version=1
                                AND stage='SCREENING'""").fetchone() == (1,)
    print("V02-A30 fresh/upgrade structure, isolated recovery, retired writer denial and revoked grants passed.")


def verify_closure_upgrade(db):
    migration = (HERE / "migrations/024_opening_disposition.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,397)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted stale disposition grant")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=397")
    db.execute(migration)
    assert db.execute("SELECT count(*) FROM t_role_menu WHERE menu_id BETWEEN 395 AND 397").fetchone() == (0,)
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 397
    before = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before
    with db.transaction(force_rollback=True):
        insert = """INSERT INTO t_opening_disposition(company_id,period_id,object_type,object_id,object_version,
                    decision,handler_assignment_id,status,created_by,created_assignment_id)
                    SELECT company_id,period_id,'APPLICATION',1,1,'CONTINUE',1,'PENDING',2,1
                    FROM t_opening_period WHERE opening_id=1 LIMIT 1"""
        assert db.execute(insert).rowcount == 1
        for sql, error in [
                (insert, psycopg.errors.UniqueViolation),
                ("UPDATE t_opening_disposition SET handler_assignment_id=NULL", psycopg.errors.CheckViolation),
                ("UPDATE t_opening_disposition SET status='RESOLVED'", psycopg.errors.CheckViolation),
                ("UPDATE t_opening_disposition SET object_version=NULL", psycopg.errors.CheckViolation)]:
            try:
                with db.transaction():
                    db.execute(sql)
            except error:
                continue
            raise AssertionError("Invalid disposition accepted")
    print("V02-T13 closure, handler, evidence, menu isolation and repeat passed.")


def verify_correction_upgrade(db):
    migration = (HERE / "migrations/023_correction.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,393)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted stale correction grant")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=393")
    db.execute(migration)
    assert db.execute("SELECT count(*) FROM t_role_menu WHERE menu_id IN (393,394)").fetchone() == (0,)
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 394
    assert db.execute("SELECT count(*) FROM v_flow_node WHERE company_id=1 AND stage='CORRECTED' AND terminal").fetchone() == (1,)
    before = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before
    print("V02-T12 permission rollback, corrected stage and repeat passed.")


def verify_case_upgrade(db):
    migration = (HERE / "migrations/022_application_case.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,391)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted stale transfer grant")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=391")
    db.execute(migration)
    assert db.execute("SELECT count(*) FROM t_role_menu WHERE menu_id BETWEEN 390 AND 392").fetchone() == (0,)
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 392
    before = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before
    try:
        db.execute("""INSERT INTO t_application_case(company_id,case_type,source_application_id,target_opening_id,
                   created_by,created_assignment_id) VALUES(1,'TRANSFER',1,1,2,1)""")
    except psycopg.errors.CheckViolation as error:
        db.execute("ROLLBACK")
        assert "Invalid case identity" in str(error)
    else:
        raise AssertionError("Accepted same-opening case")
    print("V02-T11 case identity, permission rollback and repeat passed.")


def verify_capacity_upgrade(db):
    migration = (HERE / "migrations/021_seat_capacity.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,389)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted stale close grant")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=389")
    seats = db.execute("SELECT seat_id,status FROM t_opening_seat ORDER BY seat_id").fetchall()
    db.execute(migration)
    assert seats and db.execute("SELECT seat_id,status FROM t_opening_seat WHERE version=1 ORDER BY seat_id").fetchall() == seats
    assert db.execute("SELECT count(*) FROM t_role_menu WHERE menu_id BETWEEN 387 AND 389").fetchone() == (0,)
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 389
    before = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before
    with db.transaction(force_rollback=True):
        insert = """INSERT INTO t_opening_seat_freeze(company_id,opening_id,seat_id,created_by,created_assignment_id,freeze_reason)
                    SELECT company_id,opening_id,seat_id,2,1,'fixture' FROM t_opening_seat WHERE opening_id=1 ORDER BY seat_id LIMIT 1"""
        assert db.execute(insert).rowcount == 1
        for sql, error in [
                (insert, psycopg.errors.UniqueViolation),
                ("UPDATE t_opening_seat_freeze SET seat_id=-1", psycopg.errors.ForeignKeyViolation),
                ("UPDATE t_opening_seat_freeze SET ended_at=started_at", psycopg.errors.CheckViolation),
                ("UPDATE t_opening_seat SET version=0", psycopg.errors.CheckViolation)]:
            try:
                with db.transaction():
                    db.execute(sql)
            except error:
                continue
            raise AssertionError("Invalid seat freeze accepted")
    assert db.execute("SELECT count(*) FROM t_opening_seat_freeze").fetchone() == (0,)
    print("V02-T10 legacy seats, conflict rollback, menu isolation and repeat passed.")


def verify_pause_upgrade(db):
    migration = (HERE / "migrations/020_stage_pause.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,386)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted stale resume grant")
    assert db.execute("SELECT to_regclass('t_stage_pause')").fetchone() == (None,)
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=386")
    db.execute(migration)
    assert db.execute("SELECT count(*) FROM t_stage_pause").fetchone() == (0,)
    assert db.execute("SELECT count(*) FROM t_role_menu WHERE menu_id IN (385,386)").fetchone() == (0,)
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 386
    before = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before
    with db.transaction(force_rollback=True):
        insert = """INSERT INTO t_stage_pause(company_id,application_id,visit_id,created_by,created_assignment_id,
                    handler_assignment_id,review_date,reason_code,resume_condition)
                    SELECT company_id,application_id,min(visit_id),2,1,1,current_date,'CHECK','review'
                    FROM t_stage_visit WHERE company_id=1 AND application_id=1 GROUP BY company_id,application_id"""
        assert db.execute(insert).rowcount == 1
        for sql, error in [
                (insert, psycopg.errors.UniqueViolation),
                ("UPDATE t_stage_pause SET handler_assignment_id=-1", psycopg.errors.ForeignKeyViolation),
                ("UPDATE t_stage_pause SET ended_at=started_at", psycopg.errors.CheckViolation),
                ("UPDATE t_stage_pause SET dispositions='{}'::jsonb", psycopg.errors.CheckViolation),
                ("UPDATE t_stage_pause SET visit_id=-1", psycopg.errors.ForeignKeyViolation)]:
            try:
                with db.transaction():
                    db.execute(sql)
            except error:
                continue
            raise AssertionError("Invalid pause accepted")
    assert db.execute("SELECT count(*) FROM t_stage_pause").fetchone() == (0,)
    print("V02-T09 pause, residual grants, rollback and repeat passed.")


def verify_terminal_upgrade(db):
    migration = (HERE / "migrations/018_eliminate_reactivate.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,382)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted residual elimination permission")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=382")
    db.execute(migration)
    assert db.execute("SELECT stage,terminal_at,terminal_recorded_at,terminal_reason_code FROM t_application").fetchall() == [
        ('ARRIVED', None, None, None)]
    assert db.execute("SELECT count(*) FROM v_flow_node WHERE company_id=1 AND stage='ELIMINATED' AND terminal").fetchone() == (1,)
    for stmt in ["UPDATE t_application SET stage='ELIMINATED'",
                 "UPDATE t_stage_visit SET reactivated_from_visit_id=visit_id",
                 "UPDATE t_advance_receipt SET command='REACTIVATE' WHERE object_type='FLOW'"]:
        try:
            db.execute(stmt)
        except psycopg.errors.CheckViolation:
            db.execute("ROLLBACK")
        else:
            raise AssertionError("Invalid elimination or reactivation evidence accepted")
    before = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 383
    migration = (HERE / "migrations/019_withdraw.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,384)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted stale withdrawal grant")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=384")
    db.execute(migration)
    assert db.execute("SELECT count(*) FROM v_flow_node WHERE company_id=1 AND stage='WITHDRAWN' AND terminal").fetchone() == (1,)
    assert db.execute("SELECT count(*) FROM t_role_menu WHERE menu_id=384").fetchone() == (0,)
    try:
        db.execute("UPDATE t_advance_receipt SET evidence_ref='invalid' WHERE object_type='FLOW'")
    except psycopg.errors.CheckViolation:
        db.execute("ROLLBACK")
    else:
        raise AssertionError("Unrelated flow received evidence")
    before = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 384
    print("V02-T08 terminal timestamps, withdrawal evidence, legacy facts and repeat passed.")


def verify_return_upgrade(db):
    migration = (HERE / "migrations/017_return_stage.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,381)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted stale stage return permissions")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=381")
    db.execute(migration)
    assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
    old = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == old
    try:
        db.execute("UPDATE t_advance_receipt SET command='RETURN' WHERE request_id='legacy'")
    except psycopg.errors.CheckViolation:
        db.execute("ROLLBACK")
    else:
        raise AssertionError("Return accepted on legacy receipt")
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 381
    print("V02-T08 return permissions, legacy receipt protection and repeat passed.")


def verify_interview_visit_upgrade(db):
    migration = (HERE / "migrations/016_interview_offer_visit.sql").read_text(encoding="utf-8")
    db.execute("""
        UPDATE t_stage_visit SET exited_at=statement_timestamp(),next_stage='INTERVIEW' WHERE application_id=1;
        INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,entered_by,previous_stage,next_stage,exited_at)
        VALUES (1,1,'INTERVIEW',statement_timestamp(),2,'SCREENING','WAIT_RESPONSE',statement_timestamp()),
               (1,1,'WAIT_RESPONSE',statement_timestamp(),2,'INTERVIEW','PENDING_ARRIVAL',statement_timestamp()),
               (1,1,'PENDING_ARRIVAL',statement_timestamp(),2,'WAIT_RESPONSE','ARRIVED',statement_timestamp());
        UPDATE t_application SET stage='ARRIVED',version=5 WHERE application_id=1;
        INSERT INTO t_interview(company_id,opening_id,department_id,application_id,starts_at,ends_at,zone_id,local_date,location,
            scheduled_by,scheduler_assignment_id)
        VALUES(1,1,1,1,now(),now()+interval '30 minutes','UTC',current_date,'Fixture',2,1);
        INSERT INTO t_interview_participation(company_id,interview_id,interviewer_employee_id,interviewer_assignment_id)
        SELECT company_id,interview_id,2,1 FROM t_interview WHERE application_id=1;
        INSERT INTO t_offer(offer_id,company_id,application_id,opening_id,seat_id,assignment_id,created_by,
            request_id,application_version,status,version)
        SELECT n,1,1,1,s.seat_id,1,2,'sample-'||n,2,CASE WHEN n=3 THEN 'ACCEPTED' ELSE 'DRAFT' END,
            CASE WHEN n=3 THEN 4 ELSE 1 END
        FROM t_opening_seat s CROSS JOIN generate_series(1,3) n WHERE s.opening_id=1;
        INSERT INTO t_offer_content(offer_id,title,department_id,department_name,location,seat_location,
            seat_no,amount,currency,period)
        SELECT offer_id,'Role',1,'Unit','West','West',1,100,'CNY','MONTH' FROM t_offer;
        INSERT INTO t_seat_occupation(company_id,opening_id,seat_id,offer_id,content_version,occupied_by)
        SELECT 1,1,seat_id,3,1,2 FROM t_opening_seat WHERE opening_id=1;
        INSERT INTO t_offer_issue(offer_id,occupation_id,company_id,application_id,content_version,expected_version,
            assignment_id,issued_by,issued_at,rule_version,rule_department_id,request_id)
        SELECT 3,occupation_id,1,1,1,1,1,2,now(),'fixture',1,'issue' FROM t_seat_occupation WHERE offer_id=3;
        INSERT INTO t_offer_response(offer_id,company_id,decision,responded_at,recorded_by,evidence,
            handler_assignment_id,handler_employee_id) VALUES(3,1,'ACCEPT',now(),2,'Sample',1,2);
        INSERT INTO t_onboarding(offer_id,actual_date,verified_at,verified_by) VALUES(3,current_date,now(),2);
        UPDATE t_opening_seat SET status='FILLED' WHERE opening_id=1;
    """)
    ambiguous = db.execute("""INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,entered_by,exited_at)
        VALUES(1,1,'INTERVIEW',statement_timestamp(),2,statement_timestamp()) RETURNING visit_id""").fetchone()[0]
    before = snapshot(db)
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "Ambiguous legacy" in str(error)
    else:
        raise AssertionError("Ambiguous legacy visit upgraded")
    assert snapshot(db) == before
    db.execute("DELETE FROM t_stage_visit WHERE visit_id=%s", (ambiguous,))
    original = snapshot(db)
    db.execute(migration)
    assert db.execute("""SELECT count(*) FROM t_offer o JOIN t_interview i USING(company_id,application_id,visit_id)
        JOIN t_stage_visit v USING(company_id,application_id,visit_id) WHERE v.stage='INTERVIEW'""").fetchone() == (3,)
    assert db.execute("SELECT count(*) FROM t_offer WHERE status='DRAFT'").fetchone() == (2,)
    after = snapshot(db)
    for name in ('t_onboarding','t_offer_response','t_offer_issue','t_offer_content','t_stage_visit','t_seat_occupation'):
        assert original[name] == after[name]
    try:
        db.execute("""INSERT INTO t_interview(company_id,opening_id,department_id,application_id,starts_at,
            ends_at,zone_id,local_date,location,scheduled_by,scheduler_assignment_id,visit_id)
            SELECT company_id,opening_id,department_id,application_id,starts_at,ends_at,zone_id,local_date,
                location,scheduled_by,scheduler_assignment_id,visit_id FROM t_interview""")
    except psycopg.errors.UniqueViolation as error:
        db.execute("ROLLBACK")
        assert error.diag.constraint_name == "uq_interview_visit"
    else:
        raise AssertionError("Duplicate interview allowed on a visit")
    before_repeat = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == before_repeat
    assert db.execute("SELECT count(*) FROM t_interview").fetchone() == (1,)
    print("V02-T07 ambiguous rollback, two drafts, verified arrival, unique interview and repeat passed.")


def verify_visit_upgrade(db):
    migration = (HERE / "migrations/015_board_visits.sql").read_text(encoding="utf-8")
    db.execute("UPDATE t_advance_receipt SET digest_version=3 WHERE object_type='APPLICATION'")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "Unknown legacy" in str(error)
    else:
        raise AssertionError("Unexpected digest upgraded")
    db.execute("UPDATE t_advance_receipt SET digest_version=1 WHERE object_type='APPLICATION'")
    db.execute(migration)
    assert db.execute("""SELECT object_type,source_visit_id,result_visit_id,reason_code
        FROM t_advance_receipt ORDER BY object_type""").fetchall() == [
            ('APPLICATION', None, None, None), ('FLOW', None, None, None)]
    for stmt in ["UPDATE t_stage_visit SET exit_action='ADVANCE'",
                 "UPDATE t_advance_receipt SET source_visit_id=1 WHERE object_type='FLOW'",
                 "UPDATE t_advance_receipt SET digest_version=2 WHERE object_type='APPLICATION'"]:
        try:
            db.execute(stmt)
        except psycopg.errors.CheckViolation:
            db.execute("ROLLBACK")
        else:
            raise AssertionError("Incomplete visit evidence accepted")
    old = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == old
    assert db.execute("""SELECT stage,can_schedule,can_draft,terminal FROM v_flow_node
        WHERE company_id=1 AND flow_version=1 AND stage='INTERVIEW'""").fetchall() == [('INTERVIEW', True, True, False)]
    assert db.execute("SELECT count(*) FROM v_flow_node WHERE company_id=1 AND terminal").fetchone() == (2,)
    print("V02-T06 legacy receipt, partial exit, target separation, node projection and repeat passed.")


def verify_flow_upgrade(db):
    migration = (HERE / "migrations/014_flow_revision.sql").read_text(encoding="utf-8")

    def reject(message):
        try:
            db.execute(migration)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert message in str(error), error
        else:
            raise AssertionError("Accepted inconsistent flow state")
        assert db.execute("SELECT to_regclass('t_flow_revision')").fetchone() == (None,)

    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,378)")
    reject("stale permission")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=378")
    db.execute("UPDATE t_stage_visit SET flow_version=2")
    reject("Unexpected legacy")
    db.execute("UPDATE t_stage_visit SET flow_version=1")
    db.execute("""INSERT INTO t_advance_receipt(company_id,actor_id,request_id,content_digest,application_id,
        assignment_id,version,stage) VALUES(1,2,'legacy','sample',1,1,1,'SCREENING')""")
    db.execute(migration)
    assert db.execute("""SELECT object_type,command,digest_version,application_id,flow_revision_id,stage
        FROM t_advance_receipt WHERE request_id='legacy'""").fetchone() == (
            'APPLICATION', 'ADVANCE', 1, 1, None, 'SCREENING')
    assert db.execute("""SELECT count(*) FROM t_opening JOIN t_flow_revision USING(company_id,flow_revision_id)
        WHERE flow_version=1 AND status='PUBLISHED'""").fetchone() == (2,)
    db.execute("""INSERT INTO t_recruiting_company(company_id,approval_ref,company_name,created_by)
        VALUES(2,'second','Other',1)""")
    assert db.execute("""SELECT company_id,jsonb_array_length(definition->'nodes'),jsonb_array_length(definition->'edges')
        FROM t_flow_revision WHERE flow_version=1 ORDER BY company_id""").fetchall() == [(1, 6, 5), (2, 6, 5)]
    db.execute("""INSERT INTO t_advance_receipt(company_id,actor_id,request_id,content_digest,assignment_id,
        version,object_type,command,digest_version,flow_revision_id)
        SELECT 1,2,'flow','fixture',1,1,'FLOW','FLOW_PUBLISH',2,flow_revision_id FROM t_flow_revision WHERE company_id=1""")
    for statement, failure in [
        ("UPDATE t_opening SET flow_revision_id=(SELECT flow_revision_id FROM t_flow_revision WHERE company_id=2)",
         psycopg.errors.ForeignKeyViolation),
        ("UPDATE t_stage_visit SET flow_version=2", psycopg.errors.ForeignKeyViolation),
        ("UPDATE t_advance_receipt SET application_id=1 WHERE object_type='FLOW'", psycopg.errors.CheckViolation),
        ("UPDATE t_advance_receipt SET stage=NULL WHERE object_type='APPLICATION'", psycopg.errors.CheckViolation),
        ("UPDATE t_advance_receipt SET flow_revision_id=NULL WHERE object_type='FLOW'", psycopg.errors.CheckViolation),
    ]:
        try:
            db.execute(statement)
        except failure:
            db.execute("ROLLBACK")
        else:
            raise AssertionError("Invalid flow reference accepted")
    after = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == after
    assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 380
    print("V02-T05 company defaults, mixed targets, legacy receipts, stale grants and repeat passed.")


def verify_jd_upgrade(db):
    migration = (HERE / "migrations/013_opening_jd.sql").read_text(encoding="utf-8")
    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,374)")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "stale permission" in str(error)
    else:
        raise AssertionError("Accepted pre-existing template grant")
    assert db.execute("SELECT to_regclass('t_opening_jd_template')").fetchone() == (None,)
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=374")
    db.execute(migration)
    assert db.execute("SELECT count(*) FROM t_opening WHERE jd_revision_no IS NULL").fetchone() == (2,)
    db.execute("""
        INSERT INTO t_opening_jd_template(company_id,template_id,revision_no,department_id,name,body_format,
            responsibilities,requirements,status,request_id,content_digest,created_by,created_assignment_id)
        VALUES (1,nextval('t_opening_jd_template_id_seq'),1,1,'Sample','MARKDOWN','Old','Skills','ACTIVE','x','a',2,1);
        INSERT INTO t_opening_jd_revision(company_id,opening_id,revision_no,template_id,template_revision_no,
            body_format,responsibilities,requirements,created_by,created_assignment_id)
        SELECT company_id,1,1,template_id,revision_no,body_format,responsibilities,requirements,created_by,
            created_assignment_id FROM t_opening_jd_template;
        UPDATE t_opening SET jd_revision_no=1 WHERE opening_id=1;
        INSERT INTO t_opening_jd_template(company_id,template_id,revision_no,department_id,name,body_format,
            responsibilities,requirements,status,request_id,content_digest,created_by,created_assignment_id)
        VALUES (1,1,2,1,'Sample','MARKDOWN','New','Skills','ACTIVE','y','b',2,1);
    """)
    for statement, failure in [
        ("UPDATE t_opening SET jd_revision_no=1 WHERE opening_id=2", psycopg.errors.ForeignKeyViolation),
        ("UPDATE t_opening_jd_revision SET template_revision_no=NULL", psycopg.errors.CheckViolation),
        ("UPDATE t_opening_jd_template SET request_id='x' WHERE revision_no=2", psycopg.errors.UniqueViolation),
    ]:
        try:
            db.execute(statement)
        except failure:
            db.execute("ROLLBACK")
        else:
            raise AssertionError("Invalid JD relation accepted")
    after = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == after
    assert db.execute("SELECT responsibilities FROM t_opening_jd_revision").fetchall() == [('Old',)]
    assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 375
    print("V02-T04 grants, legacy openings, template revision reference, JD isolation and repeat passed.")


def verify_period_upgrade(db):
    migration = (HERE / "migrations/012_opening_period.sql").read_text(encoding="utf-8")

    def reject(reason):
        try:
            db.execute(migration)
        except psycopg.errors.RaiseException as error:
            db.execute("ROLLBACK")
            assert reason in str(error), error
        else:
            raise AssertionError("Expected " + reason)
        assert db.execute("SELECT to_regclass('t_opening_period')").fetchone() == (None,)

    db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (9100,369)")
    reject("stale permission")
    db.execute("DELETE FROM t_role_menu WHERE role_id=9100 AND menu_id=369")
    reject("seat or handoff")
    db.execute("INSERT INTO t_recruiting_member VALUES(1,3,1)")
    db.execute("""
        INSERT INTO t_recruiting_assignment(assignment_id,company_id,employee_id,role_code,actions,fields,granted_by)
            VALUES(2,1,3,'R04','OPENING_READ','',1);
        INSERT INTO t_opening(opening_id,company_id,department_id,title,location,owner_employee_id,
                              owner_assignment_id,seat_count,created_by,version)
            VALUES(2,1,1,'Second','Test',3,2,1,2,2);
        INSERT INTO t_opening_handoff(company_id,opening_id,previous_employee_id,previous_assignment_id,
            new_employee_id,new_assignment_id,reason,changed_by,version) VALUES(1,2,2,1,3,2,'Sample',1,2);
        INSERT INTO t_opening_seat(company_id,opening_id,department_id,seat_no,location,owner_employee_id,
            owner_assignment_id,opened_at,status)
        SELECT company_id,opening_id,department_id,1,location,owner_employee_id,owner_assignment_id,
            opened_at,CASE WHEN opening_id=1 THEN 'OCCUPIED' ELSE 'OPEN' END FROM t_opening;
    """)
    db.execute("UPDATE t_opening_handoff SET version=3 WHERE opening_id=2")
    reject("seat or handoff")
    db.execute("UPDATE t_opening_handoff SET version=2 WHERE opening_id=2")
    db.execute(migration)
    assert db.execute("""
        SELECT o.intake_status,o.confidential,p.owner_assignment_id,p.created_assignment_id,p.opened_at=o.opened_at
        FROM t_opening o JOIN t_opening_period p USING(company_id,opening_id) ORDER BY opening_id
    """).fetchall() == [('STOPPED', False, 1, None, True), ('ACCEPTING', False, 1, None, True)]
    assert db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall() == [(9100,103)]
    db.execute("UPDATE t_opening SET intake_status='ACCEPTING' WHERE opening_id=1")
    after = snapshot(db)
    db.execute(migration)
    assert snapshot(db) == after
    for invalid, failure in [
        ("""INSERT INTO t_opening_period(company_id,opening_id,period_no,opened_at,owner_assignment_id,
                created_by,open_reason) VALUES(1,1,2,now(),1,2,'Repeat')""", psycopg.errors.UniqueViolation),
        ("UPDATE t_opening_period SET closed_at=now() WHERE opening_id=1", psycopg.errors.CheckViolation),
        ("""INSERT INTO t_opening_receipt(company_id,actor_id,command,request_id,content_digest,opening_id,
                version,period_id,assignment_id,before_status,after_status,reason)
            SELECT 1,2,'STOP_INTAKE','cross-period','fixture',1,2,period_id,1,'ACCEPTING','STOPPED','Sample'
            FROM t_opening_period WHERE opening_id=2""", psycopg.errors.ForeignKeyViolation),
    ]:
        try:
            db.execute(invalid)
        except failure:
            db.execute("ROLLBACK")
        else:
            raise AssertionError("Invalid opening history accepted")
    assert db.execute("SELECT count(*) FROM t_opening_period").fetchone() == (2,)
    assert db.execute("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id'))").fetchone()[0] > 372
    print("V02-T03 stale grants, missing seats, first owner, zero capacity and repeat upgrade passed.")


def verify_assignment_upgrade(db):
    migration = (HERE / "migrations/011_assignment_actions.sql").read_text(encoding="utf-8")
    old = snapshot(db)
    assert db.execute("SELECT actions FROM t_recruiting_assignment WHERE assignment_id=1").fetchone() == (
        "OPENING_READ,APPLICATION_READ",)
    # Shape drift must not silently turn a partial upgrade into a successful migration.
    db.execute("BEGIN")
    db.execute("ALTER TABLE t_recruiting_assignment ALTER COLUMN actions DROP NOT NULL")
    try:
        db.execute(migration)
    except psycopg.errors.RaiseException as error:
        db.execute("ROLLBACK")
        assert "Expected complete" in str(error)
    else:
        raise AssertionError("Accepted a nullable grant column")
    assert snapshot(db) == old
    for _ in range(2):
        db.execute(migration)
        current = snapshot(db)
        assert current["columns"] == [
            (table, column, "text" if (table, column) == ("t_recruiting_assignment", "actions") else kind, *rest)
            for table, column, kind, *rest in old["columns"]
        ]
        assert {k for k in current if current[k] != old[k]} == {"columns"}
    print("V02-T02 invalid shape rollback, repeat upgrade, old rows and privileges preserved.")


def verify(params):
    with psycopg.connect(**params) as db:
        def scalar(statement):
            return db.execute(statement).fetchone()[0]

        assert scalar("SELECT count(*) FROM pg_tables WHERE schemaname='public'") == 95
        assert scalar("SELECT count(*) FROM information_schema.columns WHERE table_schema='public'") == 1125
        assert scalar("SELECT count(*) FROM t_employee") == 0
        assert scalar("""SELECT count(*) FROM information_schema.columns
                         WHERE table_schema='public' AND table_name='t_recruiting_assignment'
                         AND column_name='actions' AND data_type='text' AND is_nullable='NO'""") == 1
        assert scalar("SELECT count(*) FROM t_menu") == 148
        assert scalar("SELECT count(*) FROM t_menu WHERE menu_type=2 AND NOT deleted_flag") == 21
        assert scalar("SELECT count(*) FROM t_config WHERE jsonb_typeof(config_value::jsonb)='object'") == 2
        assert not scalar("SELECT has_schema_privilege(current_user, 'public', 'CREATE')")
        assert not scalar("SELECT has_table_privilege('t_employee', 'TRUNCATE')")
        assert scalar("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id')) > max(menu_id) FROM t_menu")
        assert scalar("SELECT count(*) FROM information_schema.columns WHERE table_schema='public' AND is_identity='YES'") == 63

        # Timestamp trigger, Unicode text, booleans, a failed write and full rollback.
        with db.transaction(force_rollback=True):
            result = db.execute("""
                INSERT INTO t_dict (dict_name, dict_code, update_time)
                VALUES ('验证🧪', 'Code_A', '2000-01-01')
                RETURNING dict_id, dict_name, disabled_flag
            """).fetchone()
            assert result[0] > 0 and result[1:] == ("验证🧪", False)
            assert scalar("UPDATE t_dict SET disabled_flag=TRUE RETURNING update_time > '2000-01-01'")
            try:
                with db.transaction():
                    db.execute("INSERT INTO t_dict (dict_name, dict_code) VALUES ('重复', 'code_a')")
            except psycopg.errors.UniqueViolation:
                pass
            else:
                raise AssertionError("Case-insensitive unique constraint missing")
        assert scalar("SELECT count(*) FROM t_dict") == 0
        verify_read_permission_upgrade(db)

    def bootstrap():
        with psycopg.connect(**params) as db:
            try:
                create_admin(db, secrets.token_urlsafe(20) + "1a!A")
                return True
            except RuntimeError:
                return False

    with ThreadPoolExecutor(max_workers=2) as pool:
        attempts = [pool.submit(bootstrap) for _ in range(2)]
        assert sorted(job.result() for job in attempts) == [False, True]
    with psycopg.connect(**params) as db:
        assert db.execute("SELECT employee_id, administrator_flag FROM t_employee").fetchall() == [(1, True)]
    print("PostgreSQL baseline, grants, defaults, Unicode, uniqueness, rollback and concurrent bootstrap passed.")


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Run without Python -O to enable test assertions")
    with temporary_database(check_upgrade=True) as options:
        verify(options)
