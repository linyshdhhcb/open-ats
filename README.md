# OpenATS

**v0.3 本地预览候选版**支持招聘官网投递、候选人自助、匿名筛选、面试、在线或线下答复、确认到岗、人才库、员工内推和招聘统计。外部渠道及相关统计暂缓，单级审批未启用。详见[交付判断](docs/versions/v0.3/delivery.md)。

本项目面向单个企业自行部署和二次开发。查看[功能与完成度](docs/STATUS.md)或[单人开发与贡献约定](CONTRIBUTING.md)。

**首次体验**请使用虚构数据。按[从源码启动预览](docs/guides/preview-deployment.md#从源码启动预览)构建并运行，可选载入三个职位、四位候选人和一场待评价面试。六个角色的登录名和本机地址由终端给出。本机预览使用临时数据库，退出即清理。官网入口为同一地址的 /careers.html，核验邮件可接入[本机测试收件箱](docs/guides/preview-demo.md)。预览不对公网开放。

[基础工程结构与依赖](docs/architecture/foundation-normalization.md) · [迁移清单](docs/archive/foundation/migration.md) · [裁剪与命名规范](docs/archive/foundation/smart-admin-review.md) · [迁移结果](docs/archive/foundation/migration-result.md) · [认证与权限](docs/architecture/spring-security.md) · [产品定义](docs/product/definition.md)

## 持久化开发环境

需要 JDK 17 或 21、Maven 3.9、Node.js 22 或更高版本与 npm、PostgreSQL 和隔离 Redis 实例。首次创建开发管理员需 Python 3.12。所有命令从本项目根目录开始。不要把连接信息写到代码或版本库。

1. 按[数据库初始化与授权](database/README.md)在本机 PostgreSQL 16 上创建全新的 UTF-8 开发库 `openats`，导入 `database/baseline.sql`，为应用账号授予表读写和序列使用权限。基线不含默认账号。已有 MySQL 数据不会自动导入。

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
- 文件、日志默认在运行目录 .runtime 下。真实简历接入前须重构本地文件访问与对象授权。SMTP、云存储不随包提供凭据。切勿使用未经验证的邮箱配置开启双因子。
- 原始裁剪附表描述上游工程。当前交付范围、验证结果和风险以迁移结果为准。JAR 和 dist 可重新生成，不需要提交。

## 来源

OpenATS 采用 [MIT 许可证](LICENSE)。项目基于 SmartAdmin 修改，分发时请一并保留[上游版权与许可声明](THIRD-PARTY-NOTICES.txt)。第三方依赖和素材需分别核对分发许可。

文档目录与版本资料见[文档导航](docs/README.md)。
