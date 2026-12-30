# 验证与规则回归

## 按范围运行

命令从相应工作目录执行。运行应用前按 [README](../../README.md) 确认使用独立虚构数据库、Redis 及模拟外部依赖。不执行真实通知或写入上游。没有隔离环境时报告缺口，不临时连默认实例。

| 变更 | 目录和命令 | 核对重点 |
| --- | --- | --- |
| 纯规则文档 | 检查本地链接、锚点、示例类名、命令、`git diff --check` 及新增文件 | 确认入口可找到对应专题，旧链接已更新 |
| 菜单、权限、目录、迁移 | 根目录 `python -I -B -X utf8 scripts/check_migration.py` | 矩阵结构、菜单按钮、页面路径、旧别名及上游快照。MVC 实际映射由 Java 测试验证 |
| 架构与分页 | `server` 运行 `mvn "-Dtest=ArchitectureTest,PageQueryUtilsTest" test` | 编译依赖、环、XML 归属、分页及排序校验。另查实际 SQL、列表及总数 |
| 接口权限与对象 | `server` 运行 `mvn "-Dtest=ManagementAccessTest,PersonalAccessTest,*AccessPostgresTest,PersonalDataPostgresTest" test` | 区分入口准入、本人身份与隔离数据库记录。涉及授权委派时补 `RoleGrantTest` |
| 登录、撤权、异步 | `server` 运行 `mvn "-Dtest=LoginServiceTest,EmployeeAccessServiceTest,StaffSecurityWebTest,StaffIdentityConsumersTest,StaffSecurityErrorsTest,PasswordSessionRevocationTest,RedisStaffSessionsTest" test` | 账号复核、菜单查询、上下文清理、业务码、提交与回滚、Redis 会话 |
| 数据库初始化与升级 | 在根目录按[隔离回归](../../database/README.md#隔离回归)准备环境，使用该环境的 Python 执行 `python -B database/verify_postgres.py` | 临时 PostgreSQL 中复核空库、升级重跑、冲突、授权及初始化。不要用开发库代替 |
| 后端交付 | `server` 运行 `mvn clean package` | 查看 Surefire 执行数、失败和跳过，确认打包。定向测试用于开发时快速定位 |
| 前端交付 | `web` 依次运行 `npm ci --ignore-scripts`、`npm run typecheck`、`node --test 'tests/*.test.mjs'`、`npm run build` | 锁文件、类型、Node 行为测试和生产构建分别核对。交互、刷新、旧地址及账号切换另用浏览器验收 |

### 聚合回归如何判读

按[本地复测](../architecture/spring-security.md#本地复测)准备 JDK 17 或 21、Maven 离线依赖及已安装的 web 依赖。Node 最低版本以[前端清单](../../web/package.json)的 `engines.node` 为准，当前为 `>=22`。聚合回归示例使用 Node.js 24，复现时记录实际小版本。完整测试需要 PATH 可用的 `redis-server`、PostgreSQL 16 的 `initdb` 和 `pg_ctl`。另跑数据库验证还需要 `psql`。按[数据库说明](../../database/README.md#隔离回归)准备 Python 3.12 和依赖。使用下列命令前确认虚拟环境路径存在，其他环境传入相应解释器路径。

```powershell
# 在 open-ats 根目录使用 PowerShell 7
pwsh -File scripts/check-regression.ps1 -Python (Resolve-Path .runtime/venv/Scripts/python.exe).Path
```

[聚合脚本](../../scripts/check-regression.ps1)在临时目录离线构建后端，核对本次 Surefire 报告中的入口执行数和矩阵引用方法，并运行 Node 测试、迁移检查及 Python 管理员初始化单测。前端类型检查、生产构建、`database/verify_postgres.py`、浏览器与真实前后端联调单独执行。

- v0.4 的完整回归额外传 `-V03Snapshot server/target/t01-fixture.sql`，使用 T01 从旧版生成的虚构快照。缺少该快照时，历史兼容用例跳过，聚合结果标为不完整。
- 退出码 `0` 表示脚本覆盖的检查通过。`1` 表示有步骤失败。`2` 表示验证不完整，例如测试跳过、入口执行数不符或缺少引用用例的执行记录。
- 对照输出中的临时目录、`summary.json` 和 Surefire XML 定位缺项。Windows 无法创建符号链接时，记录实际跳过的测试及原因，不通过删用例、弱化断言或忽略退出码获得通过结果。

## 接口变更要同步哪些内容

1. 先用业务规则手工维护[授权矩阵](../../server/src/test/resources/security/api-authorization.md)八列。方法和完整路径模板共同唯一，保留前缀、大小写和路径变量。独立写明入口、按钮、处理方法、对象范围、验证层次和可执行的 `ClassTest#method`。不能从待测注解、路由或菜单自动生成预期。
2. 同步后端、页面调用、权限指令及按钮种子。共用动作沿用同一按钮 ID，校验 `perms_type=1`、API 与 Web 编码一致且启用。字段授权单独核对，例如 275 控制员工角色字段，不能把整个员工分页改为该动作。
3. [ManagementAccessTest](../../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java) 双向核对 MVC 映射、声明、OpenAPI 说明和测试引用。入口测试在业务方法体之前停止。另补进入方法体的允许与拒绝用例，按风险断言参数、返回键、分页总数、提交结果、缓存及外部调用。对事务写入用独立连接读回结果。
4. 接口或动作增减时复核 Java 总数断言、[Python 检查](../../scripts/check_migration.py)、[权限说明](../architecture/spring-security.md#接口授权基线)与数据库升级。引入 GET、POST 以外的方法时同步检查矩阵解析与聚合脚本的过滤条件。运行聚合回归，确认引用用例在本次构建中确实通过。

## 依赖与登录兼容性

升级依赖时核对锁文件、实际打包版本与受影响入口。修改登录编码时，用[兼容样本](../../web/tests/encryption-utils.test.mjs)核对历史格式和 Java 互操作，再验证正常登录、错误密码与刷新。首屏和菜单变更使用同一用户、路由和构建方式复测。

## 交付记录

说明变更及保留的兼容行为，列实际命令、结果、允许与拒绝用例、拒绝后副作用、未测范围及原因。记录位置按[贡献约定](../../CONTRIBUTING.md)选择。测试失效先找原因，不降低断言，不把缺环境写成通过。

## v0.6 独立部署回归

仅在虚构隔离环境执行。运行依赖见[运维说明](../versions/v0.6/operations.md)及[安装说明](../versions/v0.6/offline.md)。仓库根目录运行以下命令。历史对照读取本地 Git 的 a8d2a49 和 fc348da，脚本创建并关闭自己的临时 PostgreSQL。

~~~powershell
python -I -B -X utf8 tests/v06/baseline.py --upgrade-to 056
python -I -B -X utf8 tests/v06/baseline_access.py --upgrade-to 056 --rollback --browser
python -I -B -X utf8 -m unittest discover -v -s tests/v06
python -I -B -X utf8 -m unittest discover -v -s scripts/offline -p test_installer.py
python -B -X utf8 database/verify_postgres.py
python -I -B -X utf8 scripts/check_migration.py
~~~

Web 已使用 VITE_APP_API_URL=/api 构建。浏览器驱动使用 Python Playwright、Chromium 和本机 Chrome。组件传输模拟与真实后端联调分开计数。全量 Maven 回归不包含手工启用的 IT，另行执行。

~~~powershell
python -B -X utf8 tests/v06/brand_browser.py web/dist
python -I -B -X utf8 scripts/offline/verify_forms.py web/dist
Set-Location web
node tests/build-recruiting-panel.mjs --data
python -I -B -X utf8 tests/browser-v06-data.py
node tests/build-recruiting-panel.mjs --privacy
python -I -B -X utf8 tests/browser-v06-privacy.py
node tests/build-recruiting-panel.mjs --talent
node tests/build-recruiting-panel.mjs
python -I -B -X utf8 tests/browser-v06-migration.py
Set-Location ../server
mvn -o "-Dtest=BrandPanelIT,PrivacyPanelIT,PrivacyContinuityIT,OfflineRecruitmentIT" test
~~~

制品核对时提供经独立渠道确认的清单 SHA-256。[媒体验证](../../tests/v06/verify_media.py)逐层验证归档，不连接 Docker。[安装演练](../../tests/v06/offline_rehearsal.py)会导入包内镜像，使用本地新容器、随机回环端口和独立卷，完成后仅清理本次创建且标签匹配的资源。仅在本地 Linux Docker 引擎执行。前者不代替在无缓存目标机器上的安装。

交付版浏览器测试从仓库根目录运行，参数为已经验证过的解压目录。两条命令各用自己的虚构库和临时服务。staff_buttons.py 复用 OfflineRecruitmentIT，两者结果不重复累计。

~~~powershell
python -I -B -X utf8 tests/v06/candidate_http.py 'D:/release/openats-06'
python -I -B -X utf8 tests/v06/staff_buttons.py 'D:/release/openats-06'
~~~
