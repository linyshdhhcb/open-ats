"""Create the first OpenATS administrator on a fresh local PostgreSQL baseline."""
import getpass
import os
import re
import secrets
import sys

import psycopg
from argon2 import PasswordHasher


def create_admin(connection: psycopg.Connection, password: str) -> None:
    if len(password) < 12 or not all(re.search(pattern, password) for pattern in
                                    (r"[a-z]", r"[A-Z]", r"[0-9]", r"[^a-zA-Z0-9]")):
        raise ValueError("请使用至少 12 位的大小写字母、数字和特殊字符组合")
    with connection.transaction(), connection.cursor() as cursor:
        # Even on an empty table, the check and insert must exclude concurrent writers.
        cursor.execute("SET LOCAL lock_timeout = '5s'")
        cursor.execute("LOCK TABLE public.t_employee IN SHARE ROW EXCLUSIVE MODE")
        cursor.execute("SELECT 1 FROM public.t_employee LIMIT 1")
        if cursor.fetchone() is not None:
            raise RuntimeError("已有用户，拒绝再次初始化")
        cursor.execute("SELECT department_name FROM public.t_department WHERE department_id = 1 FOR SHARE")
        if cursor.fetchone() != ("OpenATS",):
            raise RuntimeError("请先导入全新 OpenATS 基线")
        uid = secrets.token_hex(16)
        # Keep the employee-bound credential format used by EmployeeService and PasswordService.
        salt_password = f"{password}_{uid.upper()}_{uid.lower()}"
        encoded = PasswordHasher(time_cost=2, memory_cost=16384, parallelism=1).hash(salt_password)
        cursor.execute(
            """INSERT INTO public.t_employee
               (employee_id, employee_uid, login_name, login_pwd, actual_name,
                department_id, disabled_flag, deleted_flag, administrator_flag)
               VALUES (1, %s, 'admin', %s, 'OpenATS Admin', 1, FALSE, FALSE, TRUE)""",
            (uid, encoded),
        )


def main() -> None:
    if not sys.stdin.isatty() or os.environ.get("OPENATS_DB_HOST", "127.0.0.1") != "127.0.0.1":
        sys.exit("仅允许在交互式终端初始化本机开发库")
    if not os.environ.get("OPENATS_DB_USER") or not os.environ.get("OPENATS_DB_PASSWORD"):
        sys.exit("请先设置 OPENATS_DB_USER 和 OPENATS_DB_PASSWORD")
    try:
        port = int(os.environ.get("OPENATS_DB_PORT", "5432"))
    except ValueError:
        sys.exit("请检查 OPENATS_DB_PORT")
    if not 1 <= port <= 65535:
        sys.exit("请检查 OPENATS_DB_PORT")
    password = getpass.getpass("设置首个管理员密码（12 位以上，含大小写、数字和特殊字符）: ")
    if password != getpass.getpass("确认密码: "):
        sys.exit("两次输入不一致")
    try:
        with psycopg.connect(
            # Pin both values so libpq cannot inherit a different PGHOSTADDR.
            host="127.0.0.1", hostaddr="127.0.0.1", port=port,
            user=os.environ["OPENATS_DB_USER"], password=os.environ["OPENATS_DB_PASSWORD"],
            dbname=os.environ.get("OPENATS_DB_NAME", "openats"), connect_timeout=5,
        ) as db:
            create_admin(db, password)
    except (ValueError, RuntimeError) as error:
        sys.exit(str(error))
    except psycopg.Error as error:
        # PostgreSQL error detail can contain the entire row, including the password hash.
        sys.exit(f"PostgreSQL 初始化失败（{error.sqlstate or '连接错误'}），请检查本机连接、空库基线及账号权限")
    print("已初始化本机 admin 账号。")


if __name__ == "__main__":
    main()
