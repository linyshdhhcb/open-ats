# 持久化开发环境

需要 JDK 17 或 21、Maven 3.9、Node.js 22 或更高版本与 npm、PostgreSQL 和隔离 Redis 实例。首次创建开发管理员需 Python 3.12。所有命令从本项目根目录开始。不要把连接信息写到代码或版本库。

1. 按[数据库初始化与授权](../../database/README.md)在本机 PostgreSQL 16 上创建全新的 UTF-8 开发库 `openats`，导入 `database/baseline.sql`，为应用账号授予表读写和序列使用权限。基线不含默认账号。已有 MySQL 数据不会自动导入。

2. 在 PowerShell 设置本机连接。默认 PostgreSQL 端口 5432，Redis 端口 6379、库号 1。必须使用独立开发 Redis，避免与其他实例共用会话。默认主机为 127.0.0.1。按需设置 OPENATS_DB_HOST、OPENATS_DB_PORT、OPENATS_DB_NAME、OPENATS_REDIS_PORT、OPENATS_REDIS_DATABASE 和 OPENATS_REDIS_PASSWORD。

```powershell
$env:OPENATS_DB_USER = Read-Host '开发库用户名'
$env:OPENATS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host '开发库密码' -AsSecureString)).Password
```

3. 首次创建 admin。密码由本人在本机交互设置。脚本拒绝向已有员工记录的数据库追加管理员。已有账号直接跳过。

```powershell
python -m venv .runtime/venv
.runtime/venv/Scripts/python.exe -m pip install -r database/requirements.txt
.runtime/venv/Scripts/python.exe database/create_local_admin.py
```

4. 在当前终端启动后端，默认仅监听 127.0.0.1 的 1024 端口。

```powershell
Set-Location server
mvn clean package
java -jar target/openats-server.jar
```

5. 新开终端启动前端，访问 [本地 OpenATS](http://127.0.0.1:8081)。以 admin、本人设置的密码和图形验证码登录。

```powershell
Set-Location web
npm ci --ignore-scripts
npm run dev
```

## 构建和运行边界

- `server/pom.xml` 是唯一后端构建入口。默认 dev，沿用 dev、test、pre、prod 环境名，通过 SPRING_PROFILES_ACTIVE 选择。各环境都需要独立注入连接与存储信息，未复制原生产参数。
- `web` 中先执行 `npm run typecheck` 做严格类型检查，再执行 `npm run build` 输出 dist。默认 API 为同源 /api，反向代理需移除 /api 前缀再转发。开发模式直连本地后端，若自定义地址请在 web/.env.local 设置 VITE_APP_API_URL，并同步 OPENATS_WEB_ORIGIN。
- 招聘简历支持 Markdown 正文和私有 PDF（单份最多 10 MB）。PDF 原件保存在 PostgreSQL 的 `t_resume_asset`，通过 `t_resume` 关联版本。候选人按申请补件，员工通过申请接口读取。预览返回提取文本，下载返回原始 PDF，两项操作分别校验权限。人才库共享另有授权范围和截止时间。
- 备份简历及权限时应备份完整业务数据库。仅复制 `.runtime` 无法恢复简历。还原到独立库后，用接替人和原负责人分别复测同一份材料，并复核已到期的共享。见 [v0.3 简历验收记录](../versions/v0.3/acceptance.md#简历原件与权限恢复专项验收)。
- 本地运行日志默认位于 `.runtime`。SMTP、云存储凭据由使用方配置。
- 原始裁剪附表描述上游工程。当前交付范围、验证结果和风险以迁移结果为准。JAR 和 dist 可重新生成，不需要提交。


### 候选人测试登录

需要在本机跳过邮件投递测试候选人流程时，完成前后端构建后运行 `python scripts/preview.py --demo-data --candidate-test-login`。预览启动器使用临时数据库，只监听本机。终端显示本次生成的候选人密码，账号为 `candidate@example.invalid`。在招聘官网登录页选择「使用测试账号密码」，登录后可从职位详情开始申请。

每次启动生成新密码；退出预览后清理该次数据。省略此参数时只有原有邮箱登录方式。正式后端没有测试密码入口。验证两种模式可分别执行 `python scripts/preview.py --demo-data --check` 和 `python scripts/preview.py --demo-data --candidate-test-login --check`。
