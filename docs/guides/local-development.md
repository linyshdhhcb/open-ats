# 持久化开发环境

0.7.0 开发版使用 Java 17 兼容源码和 PostgreSQL 结构 057。本轮团队协作版本尚未合入 main 或发布，也未变更日常 5308 实例。下列命令只用于新的本地开发目录及隔离虚构数据。

[工程计划](../versions/v0.7/tasks.md) · [数据库维护](../versions/v0.7/database.md) · [验收记录](../versions/v0.7/acceptance.md) · [离线新安装](../versions/v0.7/offline.md)

## 准备工具和依赖

以下示例在 Windows PowerShell 7 中从仓库根目录执行。准备 Git、JDK 21、Maven 3.9、Node.js 24 和 npm、Python 3.12、PostgreSQL 16 与独立 Redis。本机 PATH 需能找到 `initdb`、`pg_ctl`、`psql`、`pg_dump`、`pg_restore`、`redis-server`。浏览器联验还需 Python Playwright 和已安装的 Chrome。

默认从已有的 Maven 仓库、npm 缓存和已核准的离线 wheel 目录安装。若当前终端已有对应 Python 环境，直接选用该解释器。以下示例新建虚拟环境，先将 wheel 目录换成本机实际位置。

~~~powershell
$wheels = 'D:/offline/wheels'
python -m venv .runtime/venv
$python = (Resolve-Path .runtime/venv/Scripts/python.exe).Path
& $python -m pip install --no-index --find-links $wheels -r database/requirements-continuity.txt playwright
Push-Location web
try {
    npm ci --offline --ignore-scripts --no-audit --no-fund
} finally {
    Pop-Location
}
~~~

`npm ci` 会重建当前检出的依赖目录，宜在干净工作树中运行。缓存缺失时先按组织依赖来源政策准备所需版本，避免将联网下载误记为离线验证。

## 连接开发实例

新库按[初始化与授权](../../database/README.md#建库与授权)创建 UTF-8 数据库及普通应用账号，只在全新空库导入 `database/baseline.sql` 一次。已有 056 库先按手册做 057 升级，已有 057 库先做[结构和菜单检查](../versions/v0.7/database.md)。已停止支持旧版客户端、旧版服务端和更早结构的就地升级或降级，禁止对存量库重放空库基线。

明确指定开发实例。下例端口仅为示例，请先确认 PostgreSQL、Redis 均属于本次开发，缓存也与其他应用隔离。密码在交互式终端输入，避免进入命令历史和版本库。

~~~powershell
$env:OPENATS_DB_HOST = '127.0.0.1'
$env:OPENATS_DB_PORT = '5432'
$env:OPENATS_DB_NAME = 'openats'
$env:OPENATS_DB_USER = 'openats_app'
$env:OPENATS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host '开发库密码' -AsSecureString)).Password
$env:OPENATS_REDIS_HOST = '127.0.0.1'
$env:OPENATS_REDIS_PORT = '6379'
$env:OPENATS_REDIS_DATABASE = '1'
$env:OPENATS_REDIS_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host '开发 Redis 密码' -AsSecureString)).Password
~~~

只在首次初始化且员工表为空时执行下列命令。管理员登录密码与数据库口令分开设置，按提示使用至少 12 位、包含大小写字母、数字和特殊字符的组合。已有员工时跳过此步。

~~~powershell
& $python -I -B -X utf8 database/create_local_admin.py
~~~

## 启动开发服务

在已设置环境变量的终端构建并运行后端。默认监听 `127.0.0.1:1024`。使用专用目录配置 `OPENATS_STORAGE` 和 `OPENATS_LOG_DIR`，避免不同实例混用。开发构建跳过的测试另按下节运行。

~~~powershell
mvn -o -f server/pom.xml "-DskipTests" clean package
if ($LASTEXITCODE -ne 0) { throw '后端构建失败' }
java -jar server/target/openats-server.jar
~~~

在另一个终端从仓库根目录启动前端。

~~~powershell
Set-Location web
npm run dev
~~~

访问 [本机员工端](http://127.0.0.1:8081/) 和 [招聘官网](http://127.0.0.1:8081/careers.html)。开发模式默认连接本机后端。调整端口时同步设置前端 `VITE_APP_API_URL` 和后端 `OPENATS_WEB_ORIGIN`。部署构建使用同源 `/api`，代理转发前移除该前缀。

首次使用 admin、本人设置的密码及页面图形验证码登录。创建非管理员员工后，按实际员工和部门编号配置企业核准项，任命独立 R02，再逐人授予菜单与业务分工。录用策略须明确选择免审或必审。必审另设独立 R11。缺少配置时先完善授权，禁止以演示数据覆盖持久实例。

## 分层验证

从仓库根目录运行。若另开终端，先将 `$python` 指向已准备好依赖的 Python 解释器。命令默认离线，完整检查在临时目录构建，不会自动更新持久开发服务。两项检查均会执行快速检查部分，按需要选择其中一条。

~~~powershell
$python = (Resolve-Path .runtime/venv/Scripts/python.exe).Path
pwsh -File scripts/check-regression.ps1 -Mode Quick -Python $python
pwsh -File scripts/check-regression.ps1 -Mode Full -Python $python
~~~

- `Quick` 检查版本、权限目录、菜单与接口矩阵、工具测试、增量维护提示、类型和 Node 用例。需当前 Git 历史以及已安装的前端依赖。可传 `-Base <提交号>` 指定比较基准。
- `Full` 增加 Maven 打包、后端权限与业务测试、隔离数据库及同版恢复、前端安装与构建、员工和官网两个入口、浏览器业务场景和预览自检。独立断网空机安装仍须按离线手册另行验证。
- `-Online` 仅供明确允许在线准备依赖的环境。默认不传该参数。查看终端打印的临时构建目录、`summary.json`、Surefire 报告及 `tests.tap`。退出码 0 表示本次所选检查完成，1 表示失败，2 表示验证不完整。跳过、缺依赖或未执行的用例不得记为通过。

修改 `contracts/recruiting.json` 后，运行 `python -I -B -X utf8 scripts/generate_recruiting.py` 重新生成 Java 与 Web 权限目录，再加 `--check` 复核。仅调整发行版时才执行 `python -I -B -X utf8 scripts/release.py --write`，平时去掉 `--write` 检查版本一致性。结构版本变更需独立审查。`python -I -B -X utf8 scripts/maintenance.py` 比较当前工作树与 Git 基准，列出新增、已有及消除的维护提示。

## 候选人测试登录

本机临时预览可显式启用 `--candidate-test-login`，详见[启动参数](preview-deployment.md#选择演示场景)。候选人临时密码每轮重新生成，持久化服务没有该测试入口。验证邮件登录请连接只收不转发的本机测试邮箱，不使用真实候选人地址。

## 文件和恢复

简历支持正文及私有 PDF，单份最多 10 MB。原件保存在 PostgreSQL 的 `t_resume_asset`，预览和下载分别鉴权。数据库之外的通用文件、配置及恢复凭证也需按范围保管。仅复制运行目录不能恢复完整业务。异常时先停止写入和外发，再按[057 隔离恢复流程](../versions/v0.7/database.md#同结构备份与迁出)核对最新业务事实和限制事件。
