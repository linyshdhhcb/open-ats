# 商业 ATS 接口资料与 OpenATS 设计评审

2026-12-27 本地存档。覆盖上次选定的 11 家产品。6 家提供可下载或从官方文档中直接提取的 OpenAPI 定义，另 5 家保存了参考文档、页面或导航。

## 先看对项目的影响

| 需要解决的问题 | 打开文件 |
|---|---|
| 产品规则还缺什么，哪些能力应该前移 | [产品定义与开发计划评审](01-产品与计划评审.md) |
| F01–F40 分别在哪个版本，下一步补什么 | [40 个模块对照表](02-模块对照.md) |
| v0.1 怎么分五步完成，后续版本如何验收 | [单人开发验收草案](03-验收草案.md) |
| 哪些规范可以导入，原文件有哪些已知问题 | [下载范围和核验说明](catalog/checks.md) |

建议先对照[飞书招聘实体关系图](official/Feishu/01-overview-ER.png)、[Greenhouse 招聘流程](catalog/Greenhouse.md)和 [Moka 需求核销](official/Moka/index.html#-115)。再用验收草案中的一人多岗、退回重进、接受后放弃三组情况检查记录是否足够。通用开放平台仍保留在 v1.9。

## 按厂商阅读

| 本地目录 | 有路径的 OAS 文件 | HTTP 操作 | 适合研究的内容 |
|---|---:|---:|---|
| [Greenhouse](catalog/Greenhouse.md) | 2 | 202 | [Harvest v3](official/Greenhouse/harvest-api.json)、[鉴权](official/Greenhouse/auth-api.json)、[职位发布与申请](official/Greenhouse/job-board.html) |
| [Ashby](catalog/Ashby.md) | 1 | 246 | [主规范](official/Ashby/ashby-api.json)、[增量同步](official/Ashby/guides/pagination-and-incremental-sync.md)、[投递与面试事件](catalog/events.md)。另存一份空分册 |
| [SmartRecruiters](catalog/SmartRecruiters.md) | 30 | 327 | [职位与名额](official/SmartRecruiters/jobs-api.json)、[申请授权](official/SmartRecruiters/job-applications-api.json)、[预约](official/SmartRecruiters/self-scheduling-api.json)、[入职](official/SmartRecruiters/smartonboard.json) |
| [Personio](catalog/Personio.md) | 18 | 75 | [招聘](official/Personio/recruiting-service-v2.yaml)、[回调和重投](official/Personio/webhooks-configuration-service-v2.yaml)，其他人事模块单列 |
| [Workable](catalog/Workable.md) | 104 | 104 | [录入与投递](official/Workable/pages/job-candidates-create.md)、[跨岗复制](official/Workable/pages/copy-candidate.md)、[跨岗迁移](official/Workable/pages/relocate-candidates.md) |
| [Recruitee](catalog/Recruitee.md) | 10 | 10 | [招聘官网](official/Recruitee/pages/intro-to-careers-site-api.md)和[内部添加候选人](official/Recruitee/pages/candidates-post.md) |
| [飞书招聘](catalog/Feishu.md) | — | — | 22 页重点文档及 2 张图。先读[投递详情](official/Feishu/09-application-detail.md)、[面试任务](official/Feishu/12-interview-task.md)、[创建 Offer](official/Feishu/15-offer-create.md) |
| [Moka](catalog/Moka.md) | — | — | [中文离线手册](official/Moka/index.html)，可直接查看[阶段](official/Moka/index.html#-233)、[发放](official/Moka/index.html#offer-6)和[入职](official/Moka/index.html#-298) |
| [北森](official/Beisen/index.md) | — | — | 6 个已核实的广告与异步投递链接。详情需要联网 |
| [Lever](catalog/Lever.md) | — | — | [Data API](official/Lever/data-api.html)、[已删除应聘](official/Lever/data-api.html#list-deleted-applications)、[官网发布](official/Lever/postings-api.md) |
| [Oracle Recruiting](catalog/Oracle.md) | — | — | [应聘操作](official/Oracle/api-recruiting-job-applications.html)、[阶段与状态](official/Oracle/op-recruitingjobapplications-jobapplicationid-action-move-post.html)、[职责权限](official/Oracle/Recruiting__Recruiting_Job_Requisitions.html) |

## 关于统计和使用

**166 份 OAS 文件中有 165 份含路径。** 964 个 HTTP 操作是按原文件相加的结果。按本次阅读分组，招聘及平台 857 项、人事扩展 92 项、整份已弃用分册 15 项。包含合作方实现、单项弃用、同名路径和版本别名。不要按这个数估算开发量，也不要把它当作可直接调用的独立招聘能力总数。

- [全部操作的 JSON 索引](catalog/operations.json)可按厂商、文件、方法及路径搜索。[来源清单](catalog/sources.json)可查每份资料的官网地址及校验值。每个厂商目录也有单独的 sources.json。
- [事件检索](catalog/events.md)分别列出 Ashby 的 32 项顶层 Webhook 和 SmartRecruiters 的 54 个事件枚举。两者表达方式不同，单列在 HTTP 操作之外。
- 优先打开厂商目录下的 JSON 或 YAML。Workable 与 Recruitee 的 pages 目录保存 Markdown，oas 目录保存从页面提取的规范，hr 目录存放人事扩展。每个定义按自身版本单独阅读。原始文件中的路径或引用问题详见[核验说明](catalog/checks.md)。
- 对照结论和验收草案只用于讨论。未更改产品定义、开发计划、工程实现、数据结构或业务规则。
