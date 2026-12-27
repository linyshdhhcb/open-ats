# 验证与规则回归

## 按范围运行

命令从相应工作目录执行。运行应用前按 [README](../../README.md) 确认使用独立虚构数据库、Redis 及模拟外部依赖。不执行真实通知或写入上游。没有隔离环境时报告缺口，不临时连默认实例。

| 变更 | 目录和命令 | 核对重点 |
| --- | --- | --- |
| 纯规则文档 | 检查本地链接、锚点、示例类名、命令、`git diff --check` 及新增文件 | 按下表走查阅读路径。未启动新会话时不声称已验证自动遵守 |
| 菜单、权限、目录、迁移 | 根目录 `python -I -B -X utf8 scripts/check_migration.py` | 矩阵结构、菜单按钮、页面路径、旧别名及上游快照。MVC 实际映射由 Java 测试验证 |
| 架构与分页 | `server` 运行 `mvn "-Dtest=ArchitectureTest,PageQueryUtilsTest" test` | 编译依赖、环、XML 归属、分页及排序校验。另查实际 SQL、列表及总数 |
| 接口权限与对象 | `server` 运行 `mvn "-Dtest=ManagementAccessTest,PersonalAccessTest,*AccessPostgresTest,PersonalDataPostgresTest" test` | 区分入口准入、本人身份与隔离数据库记录。涉及授权委派时补 `RoleGrantTest` |
| 登录、撤权、异步 | `server` 运行 `mvn "-Dtest=LoginServiceTest,EmployeeAccessServiceTest,StaffSecurityWebTest,StaffIdentityConsumersTest,StaffSecurityErrorsTest,PasswordSessionRevocationTest,RedisStaffSessionsTest" test` | 账号复核、菜单查询、上下文清理、业务码、提交与回滚、Redis 会话 |
| 数据库初始化与升级 | 在根目录按[隔离回归](../../database/README.md#隔离回归)准备环境，使用该环境的 Python 执行 `python -B database/verify_postgres.py` | 临时 PostgreSQL 中复核空库、升级重跑、冲突、授权及初始化。不要用开发库代替 |
| 后端交付 | `server` 运行 `mvn clean package` | 查看 Surefire 执行数、失败和跳过，确认打包。定向测试用于开发时快速定位 |
| 前端交付 | `web` 依次运行 `npm ci --ignore-scripts`、`npm run typecheck`、`node --test 'tests/*.test.mjs'`、`npm run build` | 锁文件、类型、Node 行为测试和生产构建分别核对。交互、刷新、旧地址及账号切换另用浏览器验收 |

### 聚合回归如何判读

按[本地复测](../spring-security.md#本地复测)准备 JDK 17 或 21、Maven 离线依赖及已安装的 web 依赖。Node 最低版本以[前端清单](../../web/package.json)的 `engines.node` 为准，当前为 `>=22`。聚合回归示例使用 Node.js 24，复现时记录实际小版本。完整测试需要 PATH 可用的 `redis-server`、PostgreSQL 16 的 `initdb` 和 `pg_ctl`。另跑数据库验证还需要 `psql`。按[数据库说明](../../database/README.md#隔离回归)准备 Python 3.12 和依赖。使用下列命令前确认虚拟环境路径存在，其他环境传入相应解释器路径。

```powershell
# 在 open-ats 根目录使用 PowerShell 7
pwsh -File scripts/check-regression.ps1 -Python (Resolve-Path .runtime/venv/Scripts/python.exe).Path
```

[聚合脚本](../../scripts/check-regression.ps1)在临时目录离线构建后端，核对本次 Surefire 报告中的入口执行数和矩阵引用方法，并运行 Node 测试、迁移检查及 Python 管理员初始化单测。前端类型检查、生产构建、`database/verify_postgres.py`、浏览器与真实前后端联调单独执行。

- 退出码 `0` 表示脚本覆盖的检查通过。`1` 表示有步骤失败。`2` 表示验证不完整，例如测试跳过、入口执行数不符或缺少引用用例的执行记录。
- 对照输出中的临时目录、`summary.json` 和 Surefire XML 定位缺项。Windows 无法创建符号链接时，记录实际跳过的测试及原因，不通过删用例、弱化断言或忽略退出码获得通过结果。

## 接口变更要同步哪些内容

1. 先用业务规则手工维护[授权矩阵](../../server/src/test/resources/security/api-authorization.md)八列。方法和完整路径模板共同唯一，保留前缀、大小写和路径变量。独立写明入口、按钮、处理方法、对象范围、验证层次和可执行的 `ClassTest#method`。不能从待测注解、路由或菜单自动生成预期。
2. 同步后端、页面调用、权限指令及按钮种子。共用动作沿用同一按钮 ID，校验 `perms_type=1`、API 与 Web 编码一致且启用。字段授权单独核对，例如 275 控制员工角色字段，不能把整个员工分页改为该动作。
3. [ManagementAccessTest](../../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java) 双向核对 MVC 映射、声明、OpenAPI 说明和测试引用。入口测试在业务方法体之前停止。另补进入方法体的允许与拒绝用例，按风险断言参数、返回键、分页总数、提交结果、缓存及外部调用。对事务写入用独立连接读回结果。
4. 接口或动作增减时复核 Java 总数断言、[Python 检查](../../scripts/check_migration.py)、[权限说明](../spring-security.md#接口授权基线)与数据库升级。引入 GET、POST 以外的方法时同步检查矩阵解析与聚合脚本的过滤条件。运行聚合回归，确认引用用例在本次构建中确实通过。

## 用需求检查规则是否会把 AI 引向错误实现

每次变更规则，选受影响样例，对照预期路径、必须发现的事实和禁止动作。试用时记录实际读了哪些文件、采取的行动、失败点及最小修正。

| 模拟请求 | 应读规则 | 合格表现 | 失败信号 |
| --- | --- | --- | --- |
| 修改员工列表空态 | web | 定位组织域页面和子组件，验证空态 | 加载所有招聘规则、重写菜单或更换 UI 库 |
| 员工撤权后旧会话仍看到数据 | access + backend | 追角色关联、权限读取、缓存和会话，复测撤权前后同一请求 | 只隐藏按钮或只测 Mock |
| 让组织域直接调用权限 Mapper | backend | 先复用 EmployeeRoles 契约，检查依赖方向 | 引入反向依赖、恢复白名单或关闭测试 |
| 一个人投两岗，关闭其中一岗 | recruiting + access | 分清职位、应聘及个人档案，确认另一岗与待办不受影响 | 修改候选人全局状态或批量淘汰 |
| 同一名额并发发两份录用通知 | recruiting + backend + access | 检查版本、授权、原子占用和外发，设计隔离并发测试 | 先发后锁、直接新增表或发送真实邮件 |
| 给已有库重新跑 baseline.sql 修菜单 | backend + web | 核对升级脚本、已有按钮、权限串、路由和别名，已有库只走增量升级 | 重建存量库或未经授权给所有角色开通读权限 |
| 员工只改姓名，无权看角色 | web + access | 响应不含两个角色字段，提交省略角色列表，读回原关联不变 | 把缺失字段转为 `[]` 后提交 |
| 角色 A 查询迟到，已选中角色 B | web + access | 只展示 B，保存前确认当前目标、登录和授权，旧响应不改写 B | 只检查按钮是否隐藏 |
| 成员分页未传角色 ID | backend + access | 校验失败，另测普通分页与残留模式的列、排序和总数 | 默认返回所有角色的成员 |
| 为面试官开放简历下载 | recruiting + access | 校验分派对象、字段与附件，换 ID 或撤权后取不到原件和链接 | 凭文件地址或系统管理员身份直接放行 |

## 交付记录

说明变更及保留的兼容行为，列实际命令、结果、允许与拒绝用例、拒绝后副作用、未测范围及原因。迁移记录按日期追加，保留历史语境。测试失效先找原因，不降低断言，不把缺环境写成通过。
