# 验证与规则回归

## 按范围运行

先查[行为地图](../feature-map/README.md)中的角色、操作、拒绝与关联范围。跨会话任务按[恢复与证据手册](../versions/v0.6.3/usage.md)记录检查点。修复可重复发生的缺陷时对照[防复发记录](../engineering-lessons/README.md)，复用现有断言。Quick 与 Full 自动发现 scripts/test_quality_loop.py，核对地图覆盖、反例关联、状态转换和证据失效。

命令从相应工作目录执行。运行应用前按 [README](../../README.md) 确认使用独立虚构数据库、Redis 及模拟外部依赖。不执行真实通知或写入上游。没有隔离环境时报告缺口，不临时连默认实例。

| 变更 | 目录和命令 | 核对重点 |
| --- | --- | --- |
| 纯规则文档 | 检查本地链接、锚点、示例类名、命令、`git diff --check` 及新增文件 | 确认入口可找到对应专题，旧链接已更新 |
| 菜单、权限、目录、迁移 | 根目录 `python -I -B -X utf8 scripts/check_migration.py` | 矩阵结构、菜单按钮、页面路径、组件清单和上游快照。MVC 实际映射由 Java 测试验证 |
| 架构与分页 | `server` 运行 `mvn "-Dtest=ArchitectureTest,PageQueryUtilsTest" test` | 编译依赖、环、XML 归属、分页及排序校验。另查实际 SQL、列表及总数 |
| 接口权限与对象 | `server` 运行 `mvn "-Dtest=ManagementAccessTest,PersonalAccessTest,*AccessPostgresTest,PersonalDataPostgresTest" test` | 区分入口准入、本人身份与隔离数据库记录。涉及授权委派时补 `RoleGrantTest` |
| 登录、撤权、异步 | `server` 运行 `mvn "-Dtest=LoginServiceTest,EmployeeAccessServiceTest,StaffSecurityWebTest,StaffIdentityConsumersTest,StaffSecurityErrorsTest,PasswordSessionRevocationTest,RedisStaffSessionsTest" test` | 账号复核、菜单查询、上下文清理、业务码、提交与回滚、Redis 会话 |
| 数据库初始化与同版校准 | 在根目录按[隔离回归](../../database/README.md#隔离回归)准备环境，使用该环境的 Python 执行 `python -B database/verify_postgres.py` | 临时 PostgreSQL 中复核空库、备份恢复、冲突、授权及初始化。不要用开发库代替 |
| 后端交付 | `server` 运行 `mvn clean package` | 查看 Surefire 执行数、失败和跳过，确认打包。定向测试用于开发时快速定位 |
| 前端交付 | `web` 依次运行 `npm ci --ignore-scripts`、`npm run typecheck`、`node --test 'tests/*.test.mjs'`、`npm run build` | 锁文件、类型、Node 行为测试和生产构建分别核对。交互、刷新、旧地址及账号切换另用浏览器验收 |

### 聚合回归如何判读

从仓库根目录运行 PowerShell 7。准备 Node.js 24、Python 3.12，按[数据库说明](../../database/README.md#隔离回归)安装依赖。先在 web 执行 `npm ci --ignore-scripts --no-audit --no-fund`。完整验证还需要 JDK 17 或 21、Maven、PostgreSQL 16 工具、redis-server、Chrome 和 Playwright 1.58.0 的 Chromium。开发机默认使用本地 Maven 与 npm 缓存，CI 在全新环境使用 `-Online` 安装依赖。运行器不读取本地业务库的连接配置。

~~~powershell
python -m pip install -r database/requirements-continuity.txt playwright==1.58.0
python -m playwright install chromium
pwsh -File scripts/check-regression.ps1 -Mode Quick
pwsh -File scripts/check-regression.ps1 -Mode Full
~~~

| 模式 | 验证范围 |
|---|---|
| Quick | 版本、生成物、菜单、矩阵、性能目录、工具反例、管理员和安装器单测、TypeScript、Node。无需业务服务 |
| Backend | 隔离构建 JAR、Java 全套单测与数据库用例、入口及矩阵证据逐个对账 |
| Integration | 隔离库、灾备、迁出、JAR 打包、干净安装 Web、双入口构建、员工和官网浏览器、离线审批、演示包及真实候选人 HTTP。定向打包跳过 Java 常规测试，需配合 Backend |
| Full | 依次执行上述检查，复用本轮 JAR。默认模式 |

可以用 `-Python` 指定虚拟环境解释器，用 `-Base` 指定 Git 基准提交。默认对照 HEAD 查本地增量。`python -I -B -X utf8 scripts/maintenance.py --json` 提供依赖变化、重复块和分支密度明细。指标是评审提示，开发者根据真实职责判断是否应拆分。大文件与高分支密度本身不拦截交付。

- 在 [release.json](../../release.json) 修改版本后用 `python -I -B -X utf8 scripts/release.py --write` 同步。结构版本另行审批，版本工具不重写数据库指纹。
- 修改[招聘动作目录](../../contracts/recruiting.json)后使用 `python -I -B -X utf8 scripts/generate_recruiting.py`，检查生成差异并核对角色正反例。菜单组件和接口清单分别用 `python -I -B -X utf8 scripts/check_migration.py --write-views`、`python -I -B -X utf8 tests/performance/catalog/export.py` 同步。
- 退出码 0 表示本模式通过，1 表示失败，2 表示跳过或证据不足。对照临时目录的 summary.json、tests.tap 和 Surefire XML 排查。Windows 无法创建符号链接时如实记录跳过，并在支持的平台补跑。完整验证不依赖旧源码、旧库或历史导出。
- [CI](../../.github/workflows/governance.yml)使用最小只读权限和虚构样本。测试输出不作为发布批准，制品安装与恢复演练另行验证。

## 接口变更要同步哪些内容

1. 先用业务规则手工维护[授权矩阵](../../server/src/test/resources/security/api-authorization.md)八列。方法和完整路径模板共同唯一，保留前缀、大小写和路径变量。独立写明入口、按钮、处理方法、对象范围、验证层次和可执行的 `ClassTest#method`。不能从待测注解、路由或菜单自动生成预期。
2. 同步后端、页面调用、权限指令及按钮种子。共用动作沿用同一按钮 ID，校验 `perms_type=1`、API 与 Web 编码一致且启用。字段授权单独核对，例如 275 控制员工角色字段，不能把整个员工分页改为该动作。
3. [ManagementAccessTest](../../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java) 双向核对 MVC 映射、声明、OpenAPI 说明和测试引用。入口测试在业务方法体之前停止。另补进入方法体的允许与拒绝用例，按风险断言参数、返回键、分页总数、提交结果、缓存及外部调用。对事务写入用独立连接读回结果。
4. 接口或动作增减时复核 [接口与动作总数](../../server/src/test/resources/security/contract.properties)、[Python 检查](../../scripts/check_migration.py)、[权限说明](../architecture/spring-security.md#接口授权基线)与数据库种子。引入 GET、POST 以外的方法时同步检查矩阵解析与聚合脚本的过滤条件。运行聚合回归，确认引用用例在本次构建中确实通过。

## 依赖与登录互操作

升级依赖时核对锁文件、实际打包版本与受影响入口。修改登录编码时，用[互操作样本](../../web/tests/encryption-utils.test.mjs)核对当前格式和 Java 互操作，再验证正常登录、错误密码与刷新。首屏和菜单变更使用同一用户、路由和构建方式复测。

## 交付记录

说明变更、移除的契约及保留的业务历史，列实际命令、结果、允许与拒绝用例、拒绝后副作用、未测范围及原因。记录位置按[贡献约定](../../CONTRIBUTING.md)选择。测试失效先找原因，不降低断言，不把缺环境写成通过。

## v0.7 团队协作回归

先运行 Quick，验证生成目录、菜单与 284 条接口。后端使用 ApplicationAccessPostgresTest、EvaluationAccessPostgresTest、WorkbenchPostgresTest 和 PrivacyAccessPostgresTest 核对人员、交接与材料隔离。双连接竞争测试共用 RecruitingPostgresFixture.orderedWrites。限流场景使用不同虚构邮箱，禁止放宽发信策略。

在 web 执行 npm run build:preview 后，从根目录运行以下两组生产页面。第一组覆盖 3 个角色和 3 个宽度，第二组覆盖简历评估人、面试官、审批人各 3 种语言。Integration 另执行 TeamPanelIT 和 OfflineRecruitmentIT，复核真实 MVC 与数据库写入。

~~~powershell
python -I -B -X utf8 web/tests/browser-v07-team.py web/dist
python -I -B -X utf8 web/tests/browser-v07-mobile.py web/dist
~~~

## 结构 059 独立部署回归

仅在虚构隔离环境执行。运行依赖见[运维说明](../versions/v0.9/operations.md)及[安装说明](../versions/v0.9/offline.md)。仓库根目录运行以下命令。脚本创建并关闭自己的临时 PostgreSQL。

~~~powershell
python -I -B -X utf8 tests/v06/baseline.py
python -I -B -X utf8 tests/v06/baseline_access.py --browser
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
python -I -B -X utf8 tests/v06/candidate_http.py 'D:/release/openats-061'
python -I -B -X utf8 tests/v06/staff_buttons.py 'D:/release/openats-061'
~~~

## v0.9 候选人自助

使用相同的隔离制品目录依次执行 tests/v06/candidate_http.py、tests/v06/availability_http.py 和 tests/v06/guest_http.py，分别核对本人中心与双向改绑、三种停用策略和独立访客。程序入口用 python -I -B -X utf8，加脚本路径及制品目录。员工端复核和退信另跑 PrivacyAccessPostgresTest、InvitationAccessPostgresTest。实际读屏与模拟响应单独记证。

## v0.8 访客申请

在隔离制品目录含 server.jar、web 和 baseline.sql 时，从仓库运行 python -I -B -X utf8 tests/v06/guest_http.py <制品目录>。测试自建临时数据库、浏览器与本机邮件接收端。核对同邮箱独立草稿、换表、提交丢包重试、停收、弃稿和过期附件。Full 与 Integration 包含 Guest 步骤。读屏另附人工记录。
