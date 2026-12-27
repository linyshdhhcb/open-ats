# OpenATS 本机 PostgreSQL

以 PostgreSQL 16 为例，从 OpenATS 根目录运行 PowerShell。`baseline.sql` 只用于**全新的独立 UTF-8 开发库**，仅执行一次。不要在已有库执行或叠加旧脚本。应用启动时不会自动建表，也不会读取或迁移已有 MySQL 数据。

## 建库与授权

确认当前端口指向自己的开发实例。示例使用数据库管理员 `postgres` 建库，用普通账号 `openats_app` 运行应用。请将 PostgreSQL 的 `bin` 目录加入 PATH。`createuser` 会要求输入新账号的密码，后续连接提示输入的是管理员密码。

```powershell
& {
    $env:PGCLIENTENCODING = 'UTF8'
    $conn = @('-h', '127.0.0.1', '-p', '5432', '-U', 'postgres')
    createuser @conn --pwprompt --no-superuser --no-createdb --no-createrole openats_app
    if ($LASTEXITCODE -ne 0) { throw '账号创建失败，停止初始化' }
    createdb @conn --encoding=UTF8 --template=template0 openats
    if ($LASTEXITCODE -ne 0) { throw '建库失败，停止初始化' }
    psql @conn -X -v ON_ERROR_STOP=1 -d openats -f database/baseline.sql
    if ($LASTEXITCODE -ne 0) { throw '基线导入失败，停止授权' }
    $grants = @'
GRANT USAGE ON SCHEMA public TO openats_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO openats_app;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO openats_app;
'@
    psql @conn -X -v ON_ERROR_STOP=1 -d openats -c $grants
    if ($LASTEXITCODE -ne 0) { throw '授权失败，检查开发库权限' }
}
```

账号或库名冲突时先核实目标，保留已有实例及数据。成功后按[快速启动](../README.md#本机快速启动)第 2 步设置 `OPENATS_DB_USER` 和 `OPENATS_DB_PASSWORD`，使用刚创建的应用账号。首次初始化只能在本机交互式终端运行，`OPENATS_DB_HOST` 须为 `127.0.0.1`。管理员的登录密码单独设置。

## 升级已有的 OpenATS 库

本次增加 270–275 六个管理端读取按钮，不改表结构。已有 OpenATS PostgreSQL 库只应用[增量脚本](migrations/001_management_read_permissions.sql)。全新库导入当前基线即可。

```powershell
$env:PGCLIENTENCODING = 'UTF8'
psql -X -v ON_ERROR_STOP=1 -h 127.0.0.1 -p 5432 -U openats_app -d openats -f database/migrations/001_management_read_permissions.sql
```

脚本在同一事务中校验父菜单、编号及权限编码。重复执行会跳过一致的按钮，遇到编号冲突或残留授权会回滚，请先核对本地自定义项。不会授予任何角色新权限，也不清理旧成员。切换前先核对自定义通配权限，在角色管理页按[操作分工](../docs/spring-security.md#菜单角色与成员读取)配置需要的读取按钮。仅有员工建档、消息选人权限时不需要查看全局角色目录。同步发布前后端并刷新登录资料。

## 隔离回归

需要 Python 3.12 及同一版本的 `initdb`、`pg_ctl`、`psql`。以普通用户运行。验证脚本新建仅监听回环地址的临时实例，使用随机端口和临时账户，结束后停止并清理，不使用 `OPENATS_DB_*` 指定的库。

```powershell
python -m venv .runtime/venv
.runtime/venv/Scripts/python.exe -m pip install -r database/requirements.txt
.runtime/venv/Scripts/python.exe -I -B -m unittest discover -s database -v
.runtime/venv/Scripts/python.exe -B database/verify_postgres.py
```

## 数据兼容范围

- 时间列为 `timestamp(0) without time zone`，按本地业务时间读写。保持 JVM 和数据库会话时区一致，当前接口使用东八区。按日期查询包含结束日全天。
- 文本查询与唯一索引对相关字段使用 `lower`。若日后导入历史数据，需额外核对重音字符、大小写、尾随空格、时区、布尔值及主键序列起点。保留备份，先在独立副本演练并核对行数、唯一约束和关联关系。
- 开发实例使用独立的 Redis，避免复用旧会话和缓存。回退时停止新服务并恢复原应用及其原有连接配置，禁止清空任一已有库。
