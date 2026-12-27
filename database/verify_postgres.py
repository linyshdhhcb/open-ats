"""Run against a disposable local PostgreSQL cluster, never a configured database."""
import os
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
def temporary_database():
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


def verify(params):
    with psycopg.connect(**params) as db:
        def scalar(statement):
            return db.execute(statement).fetchone()[0]

        assert scalar("SELECT count(*) FROM pg_tables WHERE schemaname='public'") == 22
        assert scalar("SELECT count(*) FROM information_schema.columns WHERE table_schema='public'") == 198
        assert scalar("SELECT count(*) FROM t_employee") == 0
        assert scalar("SELECT count(*) FROM t_menu") == 63
        assert scalar("SELECT count(*) FROM t_menu WHERE menu_type=2 AND NOT deleted_flag") == 13
        assert scalar("SELECT count(*) FROM t_config WHERE jsonb_typeof(config_value::jsonb)='object'") == 1
        assert not scalar("SELECT has_schema_privilege(current_user, 'public', 'CREATE')")
        assert not scalar("SELECT has_table_privilege('t_employee', 'TRUNCATE')")
        assert scalar("SELECT nextval(pg_get_serial_sequence('t_menu','menu_id')) > max(menu_id) FROM t_menu")
        assert scalar("SELECT count(*) FROM information_schema.columns WHERE table_schema='public' AND is_identity='YES'") == 19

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
    with temporary_database() as options:
        verify(options)
