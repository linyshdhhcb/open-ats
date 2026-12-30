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
def temporary_database(*, owner_connection=False):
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
            if owner_connection:
                yield dict(params, dbname="openats")
            else:
                yield dict(params, dbname="openats", user="fixture_app", password=secret)
        finally:
            subprocess.run([*control, "-m", "fast", "stop"], env=env, check=True, stdout=subprocess.DEVNULL)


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


def verify_restore(owner):
    """Use only this invocation's empty local cluster and a separate restore database."""
    with psycopg.connect(**owner) as source, tempfile.TemporaryDirectory() as tmp:
        before=snapshot(source)
        backup=Path(tmp)/"synthetic.dump"
        recovery_tool(owner,"pg_dump","-Fc","-d","openats","-f",backup)
        source.execute("CREATE DATABASE isolated_restore TEMPLATE template0")
        recovery_tool(owner,"pg_restore","--exit-on-error","--single-transaction","-d","isolated_restore",backup)
        with psycopg.connect(**dict(owner,dbname="isolated_restore")) as restored:
            actual=snapshot(restored)
            assert actual==before, sorted(k for k in set(before)|set(actual) if before.get(k)!=actual.get(k))
    print("056 logical backup restored with matching facts, constraints, sequences and grants.")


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
        assert scalar("SELECT count(*) FROM t_menu WHERE menu_type=3") == 123
        assert scalar("SELECT count(*) FROM t_role_employee") == scalar("SELECT count(*) FROM t_role_menu") == 0
        assert scalar("SELECT has_table_privilege('v_flow_node','SELECT')")
        assert scalar("SELECT count(*) FROM pg_constraint WHERE connamespace='public'::regnamespace AND NOT convalidated") == 0
        assert scalar("SELECT count(*) FROM pg_trigger WHERE tgname='recovery_fact' AND tgenabled='O'") == 31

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
    with temporary_database(owner_connection=True) as owner:
        verify_restore(owner)
    with temporary_database() as options:
        verify(options)
