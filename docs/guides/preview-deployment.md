# OpenATS 0.6.1 本机预览

此页适用于 0.6.1 开发源码或用它在本机生成的预览包。该版本尚未合入 main 或对外发布，本轮没有切换日常 5308 环境。已公开的 `v0.3.0-preview.1` 仍按[当时的交付记录](../versions/v0.3/delivery.md)查阅。

[工程计划](../versions/v0.6.1/tasks.md) · [实际验收与限制](../versions/v0.6.1/acceptance.md) · [演示步骤](preview-demo.md)

预览仅供单人在本机使用虚构数据。启动器为每一轮创建独立 PostgreSQL、Redis 和随机回环端口，关闭时清理。若要保留数据，选择[持久化开发环境](local-development.md)或[离线新安装](../versions/v0.6.1/offline.md)。当前源码只支持配套客户端、服务端和 PostgreSQL 结构 056。已停止支持旧版混用、早期数据库的就地升级和降级。

## 从源码启动预览

在短路径下的干净检出中，从包含 `server`、`web`、`database` 和 `release.json` 的仓库根目录运行。建议使用 PowerShell 7、Git、JDK 21、Maven 3.9、Node.js 24、Python 3.12、PostgreSQL 16 及 Redis。以下命令假定 Maven 本地仓库和 npm 缓存已备齐、Python 依赖已安装。依赖准备见[本机开发指南](local-development.md#准备工具和依赖)。

~~~powershell
Get-Command git, java, mvn, node, npm, python, initdb, pg_ctl, psql, pg_dump, pg_restore, redis-server -ErrorAction Stop
python -I -B -X utf8 scripts/release.py
python -I -B -X utf8 scripts/generate_recruiting.py --check
mvn -o -f server/pom.xml "-DskipTests" clean package
Push-Location web
try {
    npm ci --offline --ignore-scripts --no-audit --no-fund
    if ($LASTEXITCODE -ne 0) { throw '请先准备 npm 离线缓存' }
    npm run build:preview
    if ($LASTEXITCODE -ne 0) { throw '前端构建失败' }
} finally {
    Pop-Location
}
python -I -B -X utf8 scripts/preview.py --demo-data --governance-demo --check
~~~

逐条核对退出码，失败时先解决报错。`-DskipTests` 仅用于生成本轮预览 JAR，工程验收另跑[完整检查](local-development.md#分层验证)。前端预览构建固定使用同源 `/api`，检查员工端 `index.html` 和官网 `careers.html`。后端及 Web 产物应分别位于 `server/target/openats-server.jar` 与 `web/dist`。

## 选择演示场景

在交互式终端执行以下一条启动命令，按提示输入本轮独用的员工密码。使用终端给出的登录名和网址，按页面提示输入图形验证码。

~~~powershell
python -I -B -X utf8 scripts/preview.py --demo-data
python -I -B -X utf8 scripts/preview.py --demo-data --governance-demo
python -I -B -X utf8 scripts/preview.py --demo-data --governance-demo --single-approval --candidate-test-login
~~~

| 参数 | 效果 |
|---|---|
| 省略 `--demo-data` | 仅建临时员工和菜单，从空业务表手工初始化公司并授予分工 |
| `--demo-data` | 载入 Example 公司、岗位、应聘和已出席面试，默认按明确免审规则办理录用 |
| `--governance-demo` | 必须同时加 `--demo-data`，提供三语品牌及表单配置权限、两种表单、在途迁移和隐私审核演示 |
| `--single-approval` | 使用单级审批，增加独立 R11。空业务表模式仍需人工赋予分工 |
| `--candidate-test-login` | 仅预览代理开放虚构候选人密码入口。终端显示本轮一次性测试密码 |
| `--mail-port 1025` | 使用事先启动、只监听本机且不转发的 SMTP 测试收件箱。请按实际测试端口填写 |
| `--check` | 自动检查初始化、菜单、临时身份、首页、图形验证码响应和官网，然后退出。不会保留可操作的页面 |

员工端在根地址，官网为同一地址的 `/careers.html`。选择“全部职位 → 数据分析师 → 申请职位”。仅显式启用候选人测试登录时，页面才显示“使用测试账号密码”。每轮结束先退出账户，再在启动终端按回车。强制中断后先确认本轮进程已停，核对临时目录归属，保留其他实例及其数据。

## 生成与使用预览压缩包

只有源码检出提供打包工具。在根目录执行以下命令。打包器核对 `release.json` 与两个构建结果，在临时目录解压后校验文件并执行启动自检。成功时会替换同名本机预览包。

~~~powershell
python -I -B -X utf8 scripts/package_preview.py
Get-FileHash -Algorithm SHA256 .runtime/OpenATS-0.6.1-preview.zip
~~~

将结果与通过独立可信渠道取得的摘要核对。输出目录还包含 `OpenATS-0.6.1-preview.zip.sha256`。本机生成的 ZIP 不代表项目已发布该版本。解压到新的短路径可写目录。包内含 JAR 和编译后的 Web，仍需本机 Java、Python、PostgreSQL、Redis 工具与 `database/requirements.txt` 对应依赖。

在解压目录运行 `python -I -B -X utf8 scripts/preview.py --demo-data --check`。自检通过后，去掉 `--check` 并按上表选用需要的参数。压缩包只附带部分资料，其他开发文档请查阅对应源码。

## 数据与恢复边界

- 临时预览每次从空库初始化，结束后不保留。请勿把日常库、现有员工、真实简历、可用凭据或历史备份放入解压目录。
- 现有 056 数据库按[结构核对及菜单校准](../versions/v0.6.1/database.md)维护。先核对数据库和同版组件路径，再决定是否需要执行已经批准的菜单校准。不得重复导入 `baseline.sql`。
- 真实的备份、隔离恢复与授权复核使用独立维护流程。过往升级脚本和历史版本说明最后可在 Git 提交 `6c39d43` 查阅，当前验证无需检出旧代码。
