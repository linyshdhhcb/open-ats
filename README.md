<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

简体中文 · [繁體中文](README.zh-TW.md) · [English](README.en.md)

**v0.3 开源预览版** · [功能现状](docs/STATUS.md) · [验收记录](docs/versions/v0.3/acceptance.md)

OpenATS 是供单个企业自行部署的招聘管理系统。适合主要通过**招聘官网、HR 人工登记和员工内推**收集简历的中小企业，让招聘员、用人负责人和面试官围绕同一份应聘记录协作。

## 试用前先看两项限制

- **外部招聘渠道暂缓。** 当前无法自动向第三方招聘网站同步职位、接收投递或统计渠道成效。来自外部网站的应聘可由 HR 人工登记。
- **Offer 单级审批尚未实现。** 已支持按免审规则发放 Offer。如果企业要求每份 Offer 都由主管在系统内批准后才能发放，当前版本还不能满足这项要求。

## 已走通的招聘流程

在本地浏览器验收中，候选人从官网投递 PDF 并补件，招聘团队完成筛选、面试和 Offer 发放，候选人在线接受，最后由 HR 确认到岗。全程沿用同一份应聘记录。[查看验收证据](docs/versions/v0.3/acceptance.md)

| 环节 | 候选人和招聘团队可以做什么 |
| --- | --- |
| 发布与投递 | 企业配置官网品牌并发布职位；候选人提交简历、查看进度并补交正文或 PDF |
| 筛选与面试 | 招聘员派发匿名评估、复核并推进；候选人预约或改期，面试官提交评价 |
| Offer 与到岗 | 招聘员起草并发放 Offer；候选人在线接受或拒绝，也可由 HR 登记线下答复；HR 核实实际到岗日 |
| 招聘运营 | 管理人才库和员工内推，按角色控制资料访问，查看招聘统计和操作记录 |

**界面语言**：简体中文、繁體中文、English。可在招聘官网或员工登录页切换，已登录员工可在后台设置中切换。职位描述和候选人填写的材料按原文展示。

## 在本机体验

1. 准备 Git、JDK 21、Maven 3.9、Node.js 22、Python 3.12、PostgreSQL 16 和 Redis。
2. 按[预览启动指南](docs/guides/preview-deployment.md)构建并启动。使用 `--demo-data` 可载入三个职位、四位候选人和一场待评价面试。预览使用临时数据库，退出后清理。
3. 打开终端给出的地址进入员工后台，同一地址的 `/careers.html` 是招聘官网。候选人邮箱核验见[演示数据与测试收件箱](docs/guides/preview-demo.md)。

## 开发与贡献

[持久化本地开发](docs/guides/local-development.md) · [产品蓝图](docs/product/definition.md) · [架构与依赖](docs/architecture/foundation-normalization.md) · [文档导航](docs/README.md) · [贡献指南](CONTRIBUTING.md)

## 许可

OpenATS 使用 [MIT 许可证](LICENSE)，基于 SmartAdmin 开发。再分发时请保留[上游版权声明](THIRD-PARTY-NOTICES.txt)。
