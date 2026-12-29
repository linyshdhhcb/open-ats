<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

简体中文 · [繁體中文](README.zh-TW.md) · [English](README.en.md)

OpenATS 是面向单个企业的开源招聘管理系统。候选人通过企业招聘官网投递，招聘团队在同一份应聘记录上完成筛选、面试、Offer 答复和到岗确认。企业可以自行部署、维护品牌和扩展业务流程。

**当前版本为 v0.3 本地预览候选版。** [查看功能完成度](docs/STATUS.md) · [版本验收与已知限制](docs/versions/v0.3/delivery.md)

## 招聘流程

| 环节 | 可以做什么 |
| --- | --- |
| 发布与投递 | 配置官网品牌、发布职位、接收官网申请和员工内推 |
| 筛选与面试 | 匿名筛选简历、推进招聘阶段、预约或改期、记录面试评价 |
| Offer 与到岗 | 起草和发放 Offer、记录线上或线下答复、释放名额、确认到岗 |
| 招聘运营 | 管理人才库、按角色分工、追踪招聘统计与操作记录 |

外部招聘渠道及对应统计暂缓，单级审批尚未启用。

**界面语言**：简体中文、繁體中文、English。可在招聘官网或员工登录页切换，已登录员工可在后台设置中切换。职位描述和候选人填写的材料按原文展示。

## 在本机体验

1. 准备 Git、JDK 21、Maven 3.9、Node.js 22、Python 3.12、PostgreSQL 16 和 Redis。
2. 按[预览启动指南](docs/guides/preview-deployment.md)构建并启动。使用 `--demo-data` 可载入三个职位、四位候选人和一场待评价面试。预览使用临时数据库，退出后清理。
3. 打开终端给出的地址进入员工后台，同一地址的 `/careers.html` 是招聘官网。候选人邮箱核验见[演示数据与测试收件箱](docs/guides/preview-demo.md)。

## 开发与贡献

[持久化本地开发](docs/guides/local-development.md) · [产品蓝图](docs/product/definition.md) · [架构与依赖](docs/architecture/foundation-normalization.md) · [文档导航](docs/README.md) · [贡献指南](CONTRIBUTING.md)

## 许可

OpenATS 使用 [MIT 许可证](LICENSE)，基于 SmartAdmin 开发。再分发时请保留[上游版权声明](THIRD-PARTY-NOTICES.txt)。
