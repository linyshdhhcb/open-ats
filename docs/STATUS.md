# 项目现状

**公开预览版为 `v0.3.0-preview.1`**，对应 main 的 `b33f0a6`，面向自行部署的单家企业。范围见 [v0.3 交付核对](versions/v0.3/delivery.md)。

**v0.9 候选人自助** 已合入本地 main，应用 0.9.0、结构 059。[六项决策](versions/v0.9/review.md)已确认。新增个人码、独立人工改绑、退信登记和单场取消。[使用手册](versions/v0.9/operations.md) · [升级与恢复](versions/v0.9/database.md) · [验收记录及限制](versions/v0.9/acceptance.md)。5308 已完成升级、重启和入口验证。

**v0.8 招聘官网** 已合入 main，应用 0.8.0、结构 058。本机 5308 已完成升级和四类岗位浏览器验证。[六项决策](versions/v0.8/review.md)与隔离结构验证已获批准。[使用说明](versions/v0.8/operations.md) · [验收范围](versions/v0.8/acceptance.md)。

**v0.7 团队协作** 已合入 main，应用 0.7.0、结构 057。[六项决策](versions/v0.7/review.md)已获批准。[分工与协作](versions/v0.7/operations.md) · [升级与维护](versions/v0.7/database.md) · [验收记录](versions/v0.7/acceptance.md)。本机 5308 已完成升级、分工更新和浏览器实测。

**v0.6.3 持续开发与质量闭环** 已合入 main，提交 9fd83b2。覆盖[行为地图](feature-map/README.md)、[任务恢复与审查](versions/v0.6.3/usage.md)、[错误防复发](engineering-lessons/README.md)。[本地验证范围](versions/v0.6.3/acceptance.md)。应用版本 0.6.1、结构 056 不变。

**v0.6.2 项目级 Agent 工作流** 已合入本地 main，覆盖分流、设计、开发、审查、验证与交付。见[使用说明](versions/v0.6.2/usage.md)和[验证记录](versions/v0.6.2/acceptance.md)。本次不变更应用版本和数据库结构。

**v0.6.1 专项工程治理已合入 main，结构保持 056。** 先读[任务与退出边界](versions/v0.6.1/tasks.md)、[审查结论](versions/v0.6.1/review.md)和[验证记录](versions/v0.6.1/acceptance.md)。当前代码使用单一空库基线，既有 056 部署先做[同版配置检查](versions/v0.6.1/database.md)。开发分支未发布，未修改日常 5308。离线维护使用[当前安装手册](versions/v0.6.1/offline.md)和[备份与恢复](versions/v0.6.1/operations.md)。

## 既有版本记录

以下记录对应各次验收时的实现。旧升级程序、路由映射和历史快照的最后查阅点为 Git 6c39d43。

**v0.6 已合入 main，功能提交为 295823e，结构版 056。** 已接入三语品牌、申请及面评表单修订、在途迁移和补偿、隐私请求、用途撤回、个人副本、留存清除、企业包与离线恢复工具。日常 5308 已从 048 升级并重启。在本机演示公司通过浏览器发布了三语品牌、两版校招申请表、一版面评表和新招聘流程。在新增的校招职位上保留了 4 份虚构申请、两次迁移、一次回退、一次约面和 4 份隐私请求。清除与灾备破坏性测试只在隔离库中进行。未发布正式版本，仍不用于真实招聘。[验收证据与限制](versions/v0.6/acceptance.md) · [安装](versions/v0.6/offline.md) · [业务权限与恢复](versions/v0.6/operations.md) · [隐私办理](versions/v0.6/privacy.md)

**v0.5 已合入本地 main，完成 [T01–T08 核心隔离验证](versions/v0.5/acceptance.md)。** 支持薪资项、录用模板、草稿修订与授权版本对比。5308 已升级，浏览器已走通免审发放、线下答复、人工交接与到岗；该次未复测单级审批和候选人在线答复。已支持明确免审、R11 资格、送审、改派和本人条款查看。必审单经指定审批人通过后可发放。已验证发放后处置、入职跟踪和人工及文件交接。T08 单级审批跨角色浏览器办理已通过，仅限内部试用，详见[任务清单](versions/v0.5/tasks.md)。

**v0.4 已合入 main 并通过隔离验收，可供内部试用。** [使用与回退说明](versions/v0.4/delivery.md) · [完整验收记录](versions/v0.4/acceptance.md)。下表按实际使用场景区分已发布与开发分支的能力。

| 功能 | 当前可用程度 | 证据 |
|---|---|---|
| v0.4 开发分支 · 批量邀约 | 在候选人单独授权后按场次预览和确认邀约。跨批次去重，明确未受理才能重试，未知结果保留核对。 | [T07 验收](versions/v0.4/acceptance.md#t07-批量邀约事务与权限) |
| v0.4 开发分支 · 站内提醒 | 主管设置期限及催办，内部工作时长随阶段暂停和恢复。自动提醒同事项每日最多一次，改派及办结后按现有办理资格显示。 | [T06 验收](versions/v0.4/acceptance.md#t06-期限催办与消息联调) |
| v0.4 开发分支 · 工作台 | 个人和团队按当前分工查看筛选、补件、面试、面评、Offer 和到岗事项。搜索、计数与日历共享权限，改派后接手人可继续办理。 | [T05 验收](versions/v0.4/acceptance.md#t05-工作台与版本性能基线) |
| v0.4 开发分支 · 独立面评与汇总 | 评分人分别提交后可读同场共享评语，私注仅本人可读。现任经办人在已出席且该轮已有评价时，可逐人说明缺评原因并推进。汇总保留真实提交数。 | [T04 验收](versions/v0.4/acceptance.md#t04-独立面评与汇总) |
| v0.4 开发分支 · 面试兼容与多轮多人 | 原预约、改期、面评和人数已在隔离库对照。同次访问可安排多轮并指定评分人、旁听者，支持跨时区改期和单轮取消。 | [T01–T03 记录](versions/v0.4/acceptance.md) |
| 招聘官网测试账号 | 本机隔离预览可显式开启固定虚构候选人的密码登录，沿用原有候选人会话与申请权限。5309 已用浏览器验证正确密码、错误密码和退出。 | [启用方法](guides/local-development.md#候选人测试登录) |
| 三语界面 · 开发分支 | 官网、候选人和员工端共用简体中文、繁體中文和 English。5308 已实测员工登录和业务页面；候选人提交、预约、Offer 答复使用浏览器虚构响应回归，未验证邮件投递。企业自填内容保留原文。 | [简体中文](../README.md) · [繁體中文](../README.zh-TW.md) · [English](../README.en.md) |
| v0.3 公开预览版 | 41 项有完整功能范围的实现证据，B5 仅内推，7 项渠道暂缓。安装、升级与回退已演练 | [交付判断](versions/v0.3/delivery.md) |
| 官网改版 · 开发分支 | 企业品牌配置、邮箱登录、本人申请列表、旧申请逐份关联。依赖 036 和可用的 SMTP 服务 | [官网维护与登录](guides/preview-demo.md#招聘官网维护与候选人登录) |
| v0.3 预览版 · 主流程联调 | Chrome 走通官网应聘、补件、筛选、面试、在线接受、确认到岗和统计核对。另验满额后收件与手动停收 | [跨模块实测](versions/v0.3/acceptance.md#跨模块集成实测) |
| v0.3 预览版 · 招聘统计 | 授权筛选、同批漏斗、停留周期、席位填补与到岗、内推归属、经办工作量、快照对照及明细。渠道部分暂缓 | [T09 验收](versions/v0.3/acceptance.md#t09-招聘统计实测) |
| v0.3 预览版 · 员工内推 | 公开职位分享、推荐线索、核实与进度、90 天保护、争议裁定、到岗奖励与冲销 | [T08 验收](versions/v0.3/acceptance.md#t08-员工内推实测) |
| v0.3 · 招聘渠道 | T07 整体暂缓，尚无企业渠道测试账号 | [恢复条件](versions/v0.3/acceptance.md#f07-招聘渠道) |
| v0.3 预览版 · 人才库 | 应聘详情授权入库、分类与收藏、限期共享、线下核实意向与转应聘 | [T06 验收](versions/v0.3/acceptance.md#t06-人才库实测) |
| v0.3 预览版 · 简历筛选 | HR 核准匿名摘要、派单和改派，评估人独立评分，HR 可退回补件重评或复核后推进 | [T05 验收](versions/v0.3/acceptance.md#t05-简历筛选实测) |
| v0.3 预览版 · 候选人办理 | 本人查看进度、补充正文和 PDF、预约和改期、撤回、接受或拒绝录用 | [T04 验收](versions/v0.3/acceptance.md#t04-候选人办理实测) |
| v0.3 预览版 · 正式应聘 | 邮箱核验后保存和续填、按岗位免简历提交、回执查询、同岗重复核实与待分配 | [T03 验收](versions/v0.3/acceptance.md#t03-正式受理实测) |
| v0.3 预览版 · 本人访问 | 邮箱核验、单份应聘或草稿访问、改绑、人工核实提示、人才储备用途授权与撤销已联调 | [T02 验收](versions/v0.3/acceptance.md#t02-本人访问实测) |
| v0.3 预览版 · 招聘官网 | 已支持双语职位检索、公开薪资、分类申请规则配置、发布与下架 | [T01 验收](versions/v0.3/acceptance.md#t01-官网发布实测) |
| 公司、部门、招聘分工与授权 | 六个角色已实登；已验证菜单差异、职位范围及原负责人写操作被拒绝 | [角色和权限验收](versions/v0.2/acceptance.md) |
| 职位、JD 与流程配置 | 支持职位移交、保密范围、部门模板、JD 修订、流程版本发布及绑定；有模块验收 | [职位](versions/v0.2/evidence/t03-results.md) · [JD](versions/v0.2/evidence/t04-results.md) · [流程](versions/v0.2/evidence/t05-results.md) |
| 应聘、简历与看板 | 支持人工登记、档案复用、Markdown 正文、私有 PDF、按职位筛选与阶段推进；主流程已联调 | [看板](versions/v0.2/evidence/t06-results.md) · [验收](versions/v0.2/acceptance.md) |
| 面试与评价 | 支持安排、出席、本人评价；候选人、职位及面试官姓名展示已做跨角色浏览器回归 | [验收](versions/v0.2/acceptance.md) |
| Offer、答复与到岗 | 草稿、免审规则匹配、发放占额、线下答复、拒绝释放及到岗确认已实现；周宁到岗有跨页面实测 | [到岗证据](versions/v0.2/acceptance.md) · [接口与席位](versions/v0.2/evidence/t07-results.md) |
| 退回、淘汰、激活、撤回、暂停与恢复 | 有模块及集成验收；接替人办理本人撤回有浏览器证据 | [阶段操作](versions/v0.2/evidence/t08-results.md) · [暂停](versions/v0.2/evidence/t09-results.md) |
| 招聘容量及关岗 | 可停收、冻结和解冻席位、提示满额、关岗处置及重开；有模块验收 | [名额](versions/v0.2/evidence/t10-results.md) · [关岗](versions/v0.2/evidence/t13-results.md) |
| 同主体跨岗转荐、误投更正及统计 | 支持转荐受理、更正替代链、按期改计；验证覆盖跨期回算。v0.2 统计范围限席位和更正口径 | [转荐](versions/v0.2/evidence/t11-results.md) · [更正](versions/v0.2/evidence/t12-results.md) |
| 平台管理 | 组织、员工、角色、登录安全、文件、消息、配置、审计及健康监控已有入口；六角色验收覆盖其中的菜单和招聘权限 | [权限说明](architecture/spring-security.md) · [角色验收](versions/v0.2/acceptance.md) |
| 安装与交付 | 支持源码构建、虚构演示数据、增量迁移及恢复演练；部署范围为本机预览 | [部署](guides/preview-deployment.md) · [交付边界](versions/v0.2/evidence/t15-results.md) |

**使用边界**　公开预览版支持候选人自助办理和在线答复 Offer。外部招聘渠道与相关统计暂缓，Offer 单级审批尚未交付。v0.4 的邀约仅用本地 SMTP 接收器验证。企业生产环境的外部邮箱送达率、实际容量和上线切换需要单独验证。

维护时区分“计划中”“开发中”“已实现待验收”“已验收”，注明验证到接口、浏览器还是部署，并链接证据。分支和发布方式见[贡献约定](../CONTRIBUTING.md)，编码入口见 [AGENTS.md](../AGENTS.md)。
