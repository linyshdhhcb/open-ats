# OpenATS 文档导航

想知道现在能用什么，先看[项目现状](STATUS.md)。要在本地运行项目，看[部署说明](guides/preview-deployment.md)和[演示指南](guides/preview-demo.md)。

| 要查或更新的内容 | 放在哪里 |
| --- | --- |
| 已实现的功能、限制及验收依据 | [STATUS.md](STATUS.md) |
| 长期业务规则、后续版本范围 | [产品定义](product/definition.md)、[开发计划](product/roadmap.md) |
| 跨版本的数据模型、ER 图与基础架构 | [architecture/](architecture/)；招聘领域模型从[全生命周期设计](architecture/lifecycle/README.md)进入 |
| v0.9 候选人自助 | [需求](versions/v0.9/requirements.md) · [计划](versions/v0.9/tasks.md) · [设计](versions/v0.9/technical-design.md) · [已批准决策](versions/v0.9/review.md) · [使用](versions/v0.9/operations.md) · [升级](versions/v0.9/database.md) · [验收](versions/v0.9/acceptance.md) |
| v0.8 招聘官网 | [需求](versions/v0.8/requirements.md) · [计划](versions/v0.8/tasks.md) · [设计](versions/v0.8/technical-design.md) · [已批准决策](versions/v0.8/review.md) · [验收](versions/v0.8/acceptance.md) |
| v0.7 团队协作 | [需求](versions/v0.7/requirements.md) · [计划](versions/v0.7/tasks.md) · [已批准决策](versions/v0.7/review.md) · [使用手册](versions/v0.7/operations.md) · [验收](versions/v0.7/acceptance.md) |
| 任务恢复与业务验收 | [使用说明](versions/v0.6.3/usage.md) · [行为地图](feature-map/README.md) · [防复发记录](engineering-lessons/README.md) · [验收](versions/v0.6.3/acceptance.md) |
| 项目级 Agent 开发 | [v0.6.2 使用与分流](versions/v0.6.2/usage.md) · [设计与审查](versions/v0.6.2/tasks.md) · [验收](versions/v0.6.2/acceptance.md) |
| 当前工程治理与操作 | [v0.6.1 任务](versions/v0.6.1/tasks.md) · [评审](versions/v0.6.1/review.md) · [验收](versions/v0.6.1/acceptance.md) · [空库与配置](versions/v0.6.1/database.md) · [运维](versions/v0.6.1/operations.md) |
| 某个版本如何实现、如何验收 | [v0.4 开发计划](versions/v0.4/tasks.md) · [v0.2 设计](versions/v0.2/technical-design.md) · [任务](versions/v0.2/tasks.md) · [验收](versions/v0.2/acceptance.md)；[v0.1 资料](versions/v0.1/) |
| 安装、升级、演示等持续维护的操作说明 | [guides/](guides/) |
| 接口压测清单、JMeter 场景与结果图表 | [接口压力测试](../tests/performance/README.md) |
| 开发流程、Agent 编码约定 | [贡献指南](../CONTRIBUTING.md) · [Agent 入口](../AGENTS.md) · [技术专题](ai-rules/README.md) |
| 商业 ATS 调研和外部参考原件 | [research/](research/) |
| 早期迁移、评审及历史索引 | [archive/](archive/) |

## 下一版怎么放

v0.6.1 之前的说明和验收仅记录当时行为。旧升级代码与旧操作步骤可在 Git 6c39d43 查阅。当前构建与测试不依赖旧提交。

v0.6 独立部署的[五项业务规则](versions/v0.6/tasks.md#已确认业务规则)已确认，主分支的安装、恢复和交付限制见[运维手册](versions/v0.6/operations.md)及[技术设计](versions/v0.6/technical-design.md)、[单人任务清单](versions/v0.6/tasks.md)和[验收用例](versions/v0.6/acceptance.md)。[v0.5 开发计划](versions/v0.5/tasks.md)列出录用与入职的业务范围及已确认规则。[v0.4 内部验证](versions/v0.4/delivery.md)记录开发分支的试用和回退方式，[v0.3 交付核对](versions/v0.3/delivery.md)记录公开预览版范围和缺口。新版本按 `docs/versions/vX.Y/` 建目录。沿用 `technical-design.md`、`tasks.md`、`acceptance.md`，有实际内容再建文件。验收结果优先写进对应的验收用例；独立报告较多时才建 `evidence/` 并从用例链接。小修复随 Issue、PR 或提交记录即可。

一个主题优先补已有文档。只影响本版的决策留在版本目录；成为长期规则时更新产品定义或架构文档，从版本文档链接过去。版本验收完成后更新项目现状；旧版资料按当时的结论保留。
