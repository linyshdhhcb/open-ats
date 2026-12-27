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
def temporary_database(*, check_upgrade=False):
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
        assert marker and "START WITH 369" in previous
        db.execute(previous.replace("START WITH 369", "START WITH 304") + "COMMIT;")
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
        print("T12 permission conflict, full pre-010 recovery and repeat upgrade passed.")
        assert db.execute("SELECT body_format, asset_id FROM t_resume LIMIT 1").fetchone() == ("PLAIN", None)
        print("T08 archive restored into a separate empty database, snapshot matched and T09 reapplied.")
    print("T02 through T09 isolated upgrade, stale authorization rollback and repeat passed.")


def verify(params):
    with psycopg.connect(**params) as db:
        def scalar(statement):
            return db.execute(statement).fetchone()[0]

        assert scalar("SELECT count(*) FROM pg_tables WHERE schemaname='public'") == 51
        assert scalar("SELECT count(*) FROM information_schema.columns WHERE table_schema='public'") == 473
        assert scalar("SELECT count(*) FROM t_employee") == 0
        assert scalar("SELECT count(*) FROM t_menu") == 92
        assert scalar("SELECT count(*) FROM t_menu WHERE menu_type=2 AND NOT deleted_flag") == 19
        assert scalar("SELECT count(*) FROM t_config WHERE jsonb_typeof(config_value::jsonb)='object'") == 1
        assert not scalar("SELECT has_schema_privilege(current_user, 'public', 'CREATE')")
        assert not scalar("SELECT has_table_privilege('t_employee', 'TRUNCATE')")
        assert scalar("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id')) > max(menu_id) FROM t_menu")
        assert scalar("SELECT count(*) FROM information_schema.columns WHERE table_schema='public' AND is_identity='YES'") == 35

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
