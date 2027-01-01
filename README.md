<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

简体中文 · [繁體中文](README.zh-TW.md) · [English](README.en.md)

OpenATS 是供单个企业自行部署的招聘管理系统。候选人通过招聘官网投递，HR 也可以手录应聘或受理员工内推。招聘员、用人负责人、面试官和审批人围绕同一份应聘记录协作。

**当前源码为 0.7.0 开发版，数据库结构为 057。** 本次团队协作版本尚未合入 main 或对外发布，日常 5308 环境未切换。请仅使用隔离环境和虚构数据。[工程计划](docs/versions/v0.7/tasks.md) · [验收与限制](docs/versions/v0.7/acceptance.md) · [项目现状](docs/STATUS.md)

已发布的开源预览版仍是 `v0.3.0-preview.1`。[该版验收记录](docs/versions/v0.3/acceptance.md)中的流程和限制只对应当时的制品。当前源码已停止支持旧版客户端、旧版服务端以及从早期数据库结构就地升级或降级。

## 选择运行方式

| 目的 | 操作 |
|---|---|
| 临时体验 | 按[预览启动指南](docs/guides/preview-deployment.md)构建，使用 `--demo-data` 载入三岗、四份应聘和一场待评价面试。退出时清理本轮数据 |
| 演示新版能力 | 在 `--demo-data` 后加 `--governance-demo`，按[演示步骤](docs/guides/preview-demo.md)核对三语品牌、表单修订、在途迁移和隐私审核。加 `--single-approval` 可另设独立录用审批人 |
| 保留本地开发数据 | 按[持久化开发指南](docs/guides/local-development.md)配置专用数据库、缓存、管理员与招聘分工 |
| 隔离安装与恢复 | 新安装看[离线手册](docs/versions/v0.7/offline.md)。已有 056 升级或 057 维护看[数据库核对及同版菜单校准](docs/versions/v0.7/database.md)，请勿重导基线 |

## 招聘流程

企业可发布职位，按申请保留原件和补件，派发匿名筛选，安排多轮面试并收集评分。录用须明确配置免审或单级审批。候选人可在线答复，HR 也可登记线下答复、核实交接及到岗。外部招聘网站的自动发布、投递导入和渠道统计仍暂缓。

界面支持简体中文、繁體中文和 English。可在招聘官网、员工登录页或登录后的设置中切换。企业文案和候选人资料按原文保存。

## 本机快速启动

1. 准备 PowerShell 7、Git、JDK 21、Maven 3.9、Node.js 24、Python 3.12、PostgreSQL 16 及 Redis。按[构建步骤](docs/guides/preview-deployment.md#从源码启动预览)准备依赖。
2. 体验时运行临时启动器，无需配置持久库。持久开发则按[连接开发实例](docs/guides/local-development.md#连接开发实例)设置 `OPENATS_DB_USER` 和 `OPENATS_DB_PASSWORD`。
3. 打开终端显示的员工端地址，同源 `/careers.html` 是招聘官网。邮箱核验仅接本机测试收件箱。

在已备依赖的源码根目录，运行 `pwsh -File scripts/check-regression.ps1 -Mode Quick` 检查本次改动，交付前使用 `-Mode Full`。两种模式默认离线。[验证说明](docs/guides/local-development.md#分层验证)

## 开发与贡献

[产品定义](docs/product/definition.md) · [架构与依赖](docs/architecture/foundation-normalization.md) · [文档导航](docs/README.md) · [贡献指南](CONTRIBUTING.md)

## 许可

OpenATS 使用 [MIT 许可证](LICENSE)，基于 SmartAdmin 开发。再分发时请保留[上游版权声明](THIRD-PARTY-NOTICES.txt)。
