# OpenATS 本机 PostgreSQL 058

当前发行版使用 PostgreSQL 16 和 UTF-8。仅在新建的空数据库中执行一次 [baseline.sql](baseline.sql)，由数据库所有者初始化。现有 057 通过[升级手册](../docs/versions/v0.8/database.md)操作；058 环境直接使用[结构核对和菜单校准](../docs/versions/v0.8/database.md)。请勿在已有数据库重复导入基线。此前的升级与降级工具最后可在 Git 提交 `6c39d43` 查阅。当前安装与验证不依赖历史检出。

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

账号或库名冲突时先核实目标，保留已有实例及数据。成功后按[连接开发实例](../docs/guides/local-development.md#连接开发实例)设置 `OPENATS_DB_USER` 和 `OPENATS_DB_PASSWORD`，使用刚创建的应用账号。首次初始化只能在本机交互式终端运行，`OPENATS_DB_HOST` 须为 `127.0.0.1`。管理员的登录密码单独设置。

## 维护现有 058

- 仅支持结构 058，业务数据版本、初始流程、历史访问和授权事件按原事实保留。遇到其他结构、部分结构或不匹配的菜单时停止并由维护者确认。
- 运行账号需要 public 的 USAGE、表级读写、流程视图 SELECT、序列 USAGE 及业务函数执行权限。不要给运行账号超级用户、建库、建角色、复制、绕过行级控制或建表权限。核对继承权限和 public 默认权限。
- 应用层权限独立配置。先初始化本地管理员，再由企业核准另一名 R02、办理员工、部门、配置动作和业务分工。业务角色不自动拥有表单发布、隐私办理、迁出、薪资或原件权限。必审录用另行指定独立 R11。
- [当前数据清单](inventory.csv)按表、字段和主键核对。企业迁出、灾备与个人副本分别办理。现行备份格式为 `OpenATS-058-v1`，用于相同结构的隔离还原。操作顺序见[同版运维](../docs/versions/v0.8/operations.md)。[初始化说明](../docs/guides/local-development.md)和[离线安装](../docs/versions/v0.8/offline.md)分别覆盖本机和离线容器。
- 普通时间戳保持应用与数据库会话时区一致，业务日按北京时间复核。备份工具以 UTC 核对实际时刻。私有文件路径、数据库导出、见证密钥和运行凭据均保留在仓库外。

## 隔离回归

从仓库根目录运行。准备 Python 3.12、经核准的 [维护依赖](requirements-continuity.txt) 及 PostgreSQL 16 的 initdb、pg_ctl、psql、pg_dump 和 pg_restore。使用普通系统账号执行。测试启动自己的回环实例和随机端口，不继承现有数据库地址。

~~~powershell
python -B database/verify_postgres.py
python -I -B -X utf8 tests/v06/baseline.py
python -I -B -X utf8 -m unittest discover -s database -p test_create_local_admin.py
python -I -B -X utf8 -m unittest discover -s tests/v06 -v
~~~

第一项核对空库、应用角色、事务约束、并发初始化、逻辑快照及独立恢复。第二项用当前虚构夹具核对应聘人、岗位、阶段、时限、轮次、审批、席位和原件。其余两项核对管理员初始化、清单、同版校准、业务增量、失败隔离与回导。测试会创建和清理自身的临时实例，不能把数据库连接参数指向日常环境。
