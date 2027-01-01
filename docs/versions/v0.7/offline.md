# 单企业断网安装与维护

仅用隔离的虚构数据验证。启用真实资料前核对 0.7.0 验收记录。制品面向一台 Linux x86-64 Docker 主机或使用 Linux 容器的 Windows Docker Desktop。安装机预装 Python 3.11 或 3.12、本地 Docker Engine 和现代浏览器，均可来自企业离线介质。预留至少 3 GiB 磁盘空间及业务数据、日志和备份的增长余量，同时核对 Docker 虚拟磁盘剩余量。

## 制包

制包机准备 JDK 17 或 21、Maven 离线缓存、Node 22 以上和 Web 锁文件对应的依赖。核对本地镜像 postgres:16-alpine、redis:7-alpine、eclipse-temurin:25-jre-noble、nginx:1.28-alpine。先在 web 目录执行 npm run build:preview，在 server 目录执行 mvn clean package。核对 release.json、JAR 中的 Maven 元数据和双入口构建中的 openats-release.json。在仓库根目录执行以下命令，输出目录须为新目录。

```powershell
python -I -B -X utf8 scripts/offline/pack.py D:/release/openats-070 --wheels D:/verified/maintenance-wheels
```

按实际制品和测试报告登记版本。通过独立可信渠道交付 install.py 及 manifest.json 两个 SHA-256 摘要。包内包含四个指定镜像、编译后的应用和空库基线，不包含企业数据、管理员密码或审批名单。

运维 wheel 目录可省略，此时需另备维护端依赖。使用与目标维护机平台、架构和 Python 小版本匹配的离线依赖。维护工具使用 3.12。仅运行安装器可使用 3.11。将虚拟环境建在安装介质之外，在制品目录执行以下命令，然后使用虚拟环境中的 Python 按[运维手册](operations.md)执行备份、同版维护、回导和验证。

~~~powershell
python -m venv D:/private/maintenance-env
D:/private/maintenance-env/Scripts/python.exe -m pip install --no-index --only-binary=:all: --find-links maintenance/wheels -r maintenance/requirements-continuity.txt
D:/private/maintenance-env/Scripts/python.exe -m pip check
~~~

## 新机安装

完整复制制品目录并限制写入。在本地交互终端进入制品目录，先用 Get-FileHash 或 sha256sum 独立核对安装器和清单，再代入上述可信清单摘要。数据目录使用单独受限的父目录，Windows 预先设置仅运维人员可访问的 ACL。安装前核对 Docker 主机上的同名镜像，避免覆盖其他业务的镜像标签。

```powershell
$manifest = '<可信清单摘要>'
$root = 'D:/private/openats-data'
python -I -B -X utf8 install.py verify --sha256 $manifest
python -I -B -X utf8 install.py init --root $root --sha256 $manifest --port 18436
python -I -B -X utf8 install.py status --root $root
```

初次安装手动设置 admin 密码，使用大小写字母、数字和特殊符号。仅新建空库初始化管理员，业务数据库账号无建库或建角色权限。容器在独立内部网络中运行，仅 Web 入口发布到 127.0.0.1。访问 http://127.0.0.1:18436/ 。离线办理走员工手录、站内待办、线下答复和人工交接。门户验证码需要实际发件服务。安装包没有演示用户或候选人测试口令。跨机器访问需企业单独部署 TLS 和访问控制。

## 开通招聘

1. admin 初始化部门和员工。另设独立 R02 负责招聘分工和配置，R04 负责职位、应聘、面试、录用，R09 仅处理本人面试。必审时另设独立 R11 审批。按角色分配对应菜单动作，记下人员和部门编号。
2. 本机核准清单为数据目录的 policy.json。初值为空数组。recruiting.approvals 每项填写 approvalRef、companyName、adminEmployeeId、departmentIds、memberEmployeeIds、managerEmployeeIds、interviewerEmployeeIds、approverEmployeeIds、actions、fields 和 configActions。按实际核准填写编号、业务范围和字段授权。R02 表单管理需在 configActions 核准 FORM_READ、FORM_EDIT 和 FORM_PUBLISH，隐私及迁出另行授予。
3. 重启加载名单。admin 在招聘分工初始化公司，R02 逐人授予分工。取得公司编号后，运维在 offer.rules 指定 companyId、departmentId、version、issueEnabled 和 approvalMode。由企业明确选择 EXEMPT 或 SINGLE，必审还需独立审批人及 OFFER_APPROVE 授权。重启后逐角色核查允许和拒绝路径，不得为解决审批人缺位自行改为免审。

## 重启和隔离

安装器提供 restart、stop、start、status、seal 子命令，均使用上述 --root 参数。常规重启保留独立 PostgreSQL 命名卷和 uploads 目录，员工需重新登录。容器前缀和端口见 instance.json。日志按 Docker 容器名查阅，应用文件日志位于 logs。安装失败先保留现场，核对镜像、挂载、卷、端口和空间。init 拒绝已有目录。

灾备或同版校准前执行 seal，等待入口、应用、缓存和数据库停止。准入标记 admission/ADMISSION 存放在数据库之外并只读挂载，缺失或内容不是 OPEN 时禁止启动。只在核对恢复水位、业务增量、已生效限制、旧端封闭和授权签字后，才能在唯一目标端恢复该标记并启动。旧程序禁止直接连接新结构，须配套恢复程序、数据库、配置、文件和独立限制证据。

## 隔离维护窗口

seal 将数据库之外的 admission/ADMISSION 写成 ISOLATED 并停机。确认没有仍在处理的写入或外发后，再执行以下命令，只有 PostgreSQL 在本机回环地址临时监听。常规运行时仅 Nginx 接入独立的回环端口桥接网络，数据库、Redis 和 Java 均只有内部网络。

```powershell
python -I -B -X utf8 install.py seal --root $root
python -I -B -X utf8 install.py maintenance --root $root --maintenance-port 18437
```

维护库为 openats，运维登录用户为 postgres，应用登录角色 openats_app。凭据保存在数据目录受限的 db-owner 文件，避免打印、复制到命令行或写入历史。使用独立准备的离线 wheels 满足 maintenance/requirements.txt 和 requirements-continuity.txt。进入 maintenance 目录，按 continuity.py 和 current.py 的 --help 指引操作。数据库连接参数为 --database openats --user postgres --port 18437。文件目录为数据目录下的 uploads，Web 目录为制品下的 web，准入标记位于数据目录的 admission/ADMISSION。经批准产生的加密迁出包放在数据目录下的 transfers，仅挂载给 Java 只读访问，禁止将该目录公开为静态资源。密钥另行保管。

维护结束使用 stop 关闭数据库维护端口。保留 ISOLATED 直到核准开放，再把标记内容写成无 BOM 的 OPEN 并使用 start。切勿在维护实例存在时启动常规服务。

## 复测

制包机可运行以下命令。浏览器测试需要本地 Chrome 和 Playwright，员工身份、PostgreSQL 和 Redis 使用项目的隔离测试夹具。浏览器只载入本地已编译 Web 资源，业务请求通过进程管道交由 Spring MVC 处理，不向外部服务传送测试数据。测试分别演练免审和必审，截图存放在 server/target/offline-evidence。制品安装、真实登录页加载、隔离和重启仍需在独立容器中另外验证。

```powershell
python -I -B -X utf8 scripts/offline/test_installer.py
Set-Location server
python -I -B -X utf8 ../scripts/offline/verify_forms.py ../web/dist
mvn -o "-Dtest=OfflineRecruitmentIT" "-Dopenats.web=../web/dist" test
```
