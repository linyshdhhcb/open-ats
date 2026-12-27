# OpenATS v0.1 本机预览部署与回退

适用于单人本机、虚构数据和开发分支隔离测试库。请勿连接现有业务库、共享 Redis 或对公网开放。启动器只绑定 IPv4 回环地址。没有租户级隔离、候选人门户或对外通知。本包不包含运行时和依赖安装器。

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

自检新建临时集群并加载完整基线，验证六个身份、首页与真实验证码响应，随后退出。交互模式使用同一套初始化流程。请为本次六人演示输入独立于其他系统的一次性共用密码。仅在自己的本机使用。按终端给出的地址访问，使用页面随机验证码。静态入口和 /api 位于同一端口，代理仅用于本机演示。按[演示步骤](preview-demo.md)从空业务表开始建立公司、授权和两条录用路径。业务日期以北京时间为准。

按回车正常停止。启动器关闭服务并清理本轮临时数据库、缓存目录和日志。重启会重新生成身份与端口。强制断电或杀进程可能遗留临时文件，应先核实进程和本次 .runtime 子目录的归属，确认已停服后仅清理本轮目录。关闭专用浏览器配置文件。不要保留真实人员资料或终端截图。

## 开发分支复建

从源码根目录按 README.md 配置构建环境。执行 scripts/check-regression.ps1 后使用日志首行隔离构建目录下的 server/target/openats-server.jar，复制到工作树相同相对路径。在 web 中执行 npm ci、npm run typecheck 和 npm run build:preview。大资源分块告警不影响本地运行。回到根目录执行上述自检。在专用干净工作树执行 python -I -B -X utf8 scripts/package_preview.py 可重建 .runtime/OpenATS-v0.1-preview.zip。打包脚本先验证解压目录的 SHA256SUMS、启动和临时数据清理，通过后才替换同名包。包内证据表中的源码与测试路径请在对应开发分支查阅。源码回归如退出 2 必须逐项核对跳过项与证据矩阵，不能按全绿处理。

## 隔离库安装、升级与恢复

运行以下命令可自动创建独立实例并复演，不接收存量库连接参数。

~~~powershell
python -B -X utf8 database/verify_postgres.py
~~~

- 新库仅导入 baseline.sql 一次，按[数据库手册](../database/README.md)授予普通应用角色表和序列权限。开发库如需持久管理员才运行 create_local_admin.py。预览启动器已自动初始化。
- 旧测试库先停写、记录版本、角色、权限、前后端制品和配置。使用 pg_dump -Fc 备份，确认归档可读。只在已核对起始版本的隔离副本按序执行缺失迁移，使用 psql -X -v ON_ERROR_STOP=1，逐个检查退出码。T08 至 T09 只需 009_response.sql，T10、T11 无新业务迁移。不可向旧库重放基线。新增表及序列需重新执行数据库手册中的授权，检查应用角色无建表权、既有菜单授权保留，再启用新服务。
- 任一迁移失败、数据差异或授权不符就停止切换。保持停写，使用相同角色环境在另一空库执行 pg_restore --exit-on-error --single-transaction，指定该空库与升级前归档。核对行摘要、列、约束、索引、序列和应用授权，切回同版本旧服务、前端和配置，使用独立空 Redis 并重新登录。保留失败库供判断。备份后的写入不会自动恢复，不能直接覆盖含新增业务的库。
- 自动演练覆盖 T08 归档恢复到新库、核对和再升级，未运行历史版前后端切流。此流程只支持隔离预览验证，不作为生产恢复承诺。
