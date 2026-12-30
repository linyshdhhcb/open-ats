# OpenATS v0.3 开源预览版部署与回退

适用于单人本机和虚构数据。启动器只绑定 IPv4 回环地址，自行创建临时 PostgreSQL 和 Redis。本包不包含运行时和依赖安装器。走通候选人流程可使用本机测试账号；验证邮件投递时另接测试收件箱。

## 从源码启动预览

在 Windows PowerShell 安装 Git、JDK 21、Maven 3.9、Node.js 22、Python 3.12、PostgreSQL 16 的服务端及客户端工具，以及提供 redis-server 命令的 Redis。确保这些工具在 PATH 中，从新的目录执行以下命令。预览启动器在项目的 .runtime 中新建数据库集群，自动分配服务端口。

~~~powershell
# 在解压后含有 server、web 和 database 的源码根目录执行
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r database/requirements.txt
mvn -f server/pom.xml -DskipTests package
cd web
npm ci
npm run build:preview
cd ..
.\.venv\Scripts\python.exe -I -B -X utf8 scripts/preview.py --demo-data --check
.\.venv\Scripts\python.exe -I -B -X utf8 scripts/preview.py --demo-data
~~~

从 GitHub 下载 ZIP 时，Windows 建议解压到较短的目录（例如 `C:\src`）。源码含有较深的 Java 包路径，解压到多层临时目录时可能触及路径长度限制。

按提示设置员工临时密码，并使用终端打印的登录名、角色和地址。如果要从官网投递并在线答复 Offer，将最后一条启动命令改为：

~~~powershell
.\.venv\Scripts\python.exe -I -B -X utf8 scripts/preview.py --demo-data --candidate-test-login
~~~

打开终端打印的招聘官网，进入「全部职位 → 数据分析师 → 申请职位」，选择「使用测试账号密码」。本次候选人密码由终端另行打印。员工端使用同一端口的根地址登录。省略 `--demo-data` 可从空业务表开始；按回车结束预览会清理本轮数据库。

### 从应聘走到实际到岗

选择 Example 公司。产品经理职位已有周宁的初筛记录。也可在“候选人档案”手录一份新的虚构应聘。从招聘员的“招聘看板”将应聘推进到面试，在“线下面试”安排面试官、时间和地点，开始后登记出席。切换面试官填写评价，再以招聘员打开“录用草稿”，选中该应聘和空闲名额，输入报价，保存草稿并在详情确认发放。登记模拟的接受答复、核验时间和依据，最后核实实际到岗日。录用详情应显示“已接受 · 已到岗”，职位的已到岗席位随之增加。要直接体验评价环节，可以选择数据分析师职位下已出席的陈宇。

## 直接使用压缩包

1. 在可信本机用 Get-FileHash 对照旁边的 SHA256 文件，解压到新的短路径可写目录，进入包根目录。不要把旧配置、密钥或数据目录放进来。
2. 安装 Java 21、Python 3.12、PostgreSQL 16 的服务器与客户端工具及兼容 redis-server 的本地可执行程序。用普通用户运行。以下命令在 PowerShell 执行。离线环境从本地 wheel 目录安装同版本依赖。
3. 自检成功后再启动交互演示。压缩包已含服务端和静态资源，无需 Maven、Node 或再次构建。

~~~powershell
Get-Command java, python, initdb, pg_ctl, psql, pg_dump, pg_restore, redis-server -ErrorAction Stop
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r database/requirements.txt
.\.venv\Scripts\python.exe -I -B -X utf8 scripts/preview.py --check
.\.venv\Scripts\python.exe -I -B -X utf8 scripts/preview.py
~~~

压缩包同样支持在启动命令末尾添加 `--demo-data` 载入虚构样例。默认自检新建临时集群并加载完整基线，验证六个身份、首页与真实验证码响应，随后退出。交互模式使用同一套初始化流程。请为本次六人演示输入独立于其他系统的一次性共用密码。仅在自己的本机使用。按终端给出的地址访问，使用页面随机验证码。静态入口和 /api 位于同一端口，代理仅用于本机演示。按[演示步骤](preview-demo.md)从空业务表开始建立公司、授权和两条录用路径。业务日期以北京时间为准。

按回车正常停止。启动器关闭服务并清理本轮临时数据库、缓存目录和日志。重启会重新生成身份与端口。强制断电或杀进程可能遗留临时文件，应先核实进程和本次 .runtime 子目录的归属，确认已停服后仅清理本轮目录。关闭专用浏览器配置文件。不要保留真实人员资料或终端截图。

## 开发分支复建

从源码根目录按 README.md 配置构建环境。执行 scripts/check-regression.ps1 后使用日志首行隔离构建目录下的 server/target/openats-server.jar，复制到工作树相同相对路径。在 web 中执行 npm ci、npm run typecheck 和 npm run build:preview。大资源分块告警不影响本地运行。回到根目录执行上述自检。在专用干净工作树执行 python -I -B -X utf8 scripts/package_preview.py 可重建 .runtime/OpenATS-v0.3-preview.zip。打包脚本先验证解压目录的 SHA256SUMS、启动和临时数据清理，通过后才替换同名包。包内证据表中的源码与测试路径请在对应开发分支查阅。源码回归如退出 2 必须逐项核对跳过项与证据矩阵，不能按全绿处理。

## 隔离库安装、升级与恢复

运行以下命令可自动创建独立实例并复演，不接收存量库连接参数。

~~~powershell
python -B -X utf8 database/verify_postgres.py
~~~

- 新库仅导入 baseline.sql 一次，按[数据库手册](../../database/README.md)授予普通应用角色表和序列权限。开发库如需持久管理员才运行 create_local_admin.py。预览启动器已自动初始化。
- 只允许开发分支隔离副本。本包供本机预览，参见[交付判断](../versions/v0.3/delivery.md)、[前端切换核对](../versions/v0.2/web-delivery.md)。真实组织、外部消息和生产切流不在本次范围。
- 升级前停止写入及后台作业，保存前后端制品、配置和角色权限。用 pg_dump -Fc 备份并确认可读。对于已完成 010 的 v0.1 副本，按数字前缀顺序，从 011_assignment_actions.sql 到 024_opening_disposition.sql 逐个执行。已到 024 的 v0.2 隔离副本从 025_opening_publication.sql 到 035_report.sql 连续执行 11 个文件，包括 034 内推和 035 统计。T07 暂缓，无渠道迁移。每个文件用 psql -X -v ON_ERROR_STOP=1 指向该隔离副本，退出码必须为零。记录每一步快照和版本。遇冲突停止并核对，回滚后重试当前步。已升级到后续版本时不得从头重新跑，早期迁移对当时结构有检查。禁止向旧库重放 baseline.sql。
- 由库所有者在升级后依照数据库手册重新核准新表、视图和序列权限，核实非所有者的运行账号可用。隔离库演练分别使用新旧角色，旧角色不保留业务表读写或序列使用权。新角色验证建立公司触发默认流程及读取 v_flow_node。应用菜单和业务分工另行核准，新按钮不会自动授给已有角色。
- 切换前按公司核对授权、保密范围、在办和终态、未释放占用、材料摘要、历史面试和报价访问。只启用配套的服务和静态资源，隔离缓存并要求旧窗口退出重登。不得把新旧服务放在同一可写库并发运行。
- 升级后先核对旧账号和应聘，确认历史职位未自动公开。按需单独分配内推 304–308、统计 314–317，核对分工及数据范围。禁止回放演示种子。
- 产生新语义之前可停写并将原归档恢复到另一空库。使用同一角色环境和 pg_restore --exit-on-error --single-transaction，恢复后逐表核对行摘要、约束、索引、序列和授权。仅在核实无新事实、无权限差异后才可用配套旧版。
- 有官网受理、本人授权、答复、内推、保密、换版、重复访问、暂停、跨岗替代、关岗或重开记录时禁止原库降级。先隔离旧版读写，再保存包含增量的归档并恢复到新空库。核对新权限、撤权和增量后仅允许配套新版向前修复。旧库不能覆盖新事实。隔离恢复及实际旧角色拒绝已演练，真实网关、历史客户端和生产流量切换未演练。
