# 项目现状

**v0.2 开源预览版**已合入 main。目标用户是自行部署的一家企业的招聘团队。当前有本机安装、六角色及真实数据库验收证据；企业生产部署验收仍待完成。以下进度按可验证的使用场景记录。

| 功能 | 当前可用程度 | 证据 |
|---|---|---|
| 三语界面 · 开发分支 | 官网、候选人和员工端共用简体中文、繁體中文和 English。5308 已实测员工登录和业务页面；候选人提交、预约、Offer 答复使用浏览器虚构响应回归，未验证邮件投递。企业自填内容保留原文。 | [简体中文](../README.md) · [繁體中文](../README.zh-TW.md) · [English](../README.en.md) |
| v0.3 本地预览候选版 | 41 项有完整功能范围的实现证据，B5 仅内推，7 项渠道暂缓。安装、升级与回退已演练，未发布 | [交付判断](versions/v0.3/delivery.md) |
| 官网改版 · 开发分支 | 企业品牌配置、邮箱登录、本人申请列表、旧申请逐份关联。依赖 036 和可用的 SMTP 服务 | [官网维护与登录](guides/preview-demo.md#招聘官网维护与候选人登录) |
| v0.3 开发分支 · 主流程联调 | Chrome 走通官网应聘、补件、筛选、面试、在线接受、确认到岗和统计核对。另验满额后收件与手动停收 | [跨模块实测](versions/v0.3/acceptance.md#跨模块集成实测) |
| v0.3 开发分支 · 招聘统计 | 授权筛选、同批漏斗、停留周期、席位填补与到岗、内推归属、经办工作量、快照对照及明细。渠道部分暂缓 | [T09 验收](versions/v0.3/acceptance.md#t09-招聘统计实测) |
| v0.3 开发分支 · 员工内推 | 公开职位分享、推荐线索、核实与进度、90 天保护、争议裁定、到岗奖励与冲销 | [T08 验收](versions/v0.3/acceptance.md#t08-员工内推实测) |
| v0.3 · 招聘渠道 | T07 整体暂缓，尚无企业渠道测试账号 | [恢复条件](versions/v0.3/acceptance.md#f07-招聘渠道) |
| v0.3 开发分支 · 人才库 | 应聘详情授权入库、分类与收藏、限期共享、线下核实意向与转应聘 | [T06 验收](versions/v0.3/acceptance.md#t06-人才库实测) |
| v0.3 开发分支 · 简历筛选 | HR 核准匿名摘要、派单和改派，评估人独立评分，HR 可退回补件重评或复核后推进 | [T05 验收](versions/v0.3/acceptance.md#t05-简历筛选实测) |
| v0.3 开发分支 · 候选人办理 | 本人查看进度、补充正文和 PDF、预约和改期、撤回、接受或拒绝录用 | [T04 验收](versions/v0.3/acceptance.md#t04-候选人办理实测) |
| v0.3 开发分支 · 正式应聘 | 邮箱核验后保存和续填、按岗位免简历提交、回执查询、同岗重复核实与待分配 | [T03 验收](versions/v0.3/acceptance.md#t03-正式受理实测) |
| v0.3 开发分支 · 本人访问 | 邮箱核验、单份应聘或草稿访问、改绑、人工核实提示、人才储备用途授权与撤销已联调 | [T02 验收](versions/v0.3/acceptance.md#t02-本人访问实测) |
| v0.3 开发分支 · 招聘官网 | 已支持双语职位检索、公开薪资、分类申请规则配置、发布与下架 | [T01 验收](versions/v0.3/acceptance.md#t01-官网发布实测) |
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

**v0.2 主分支边界**　候选人自助门户、对外通知和通用 Offer 审批流尚未交付。发放及答复用于登记线下办理事实。SaaS 多租户运营不属于本项目定位。

维护时区分“计划中”“开发中”“已实现待验收”“已验收”，注明验证到接口、浏览器还是部署，并链接证据。分支和发布方式见[贡献约定](../CONTRIBUTING.md)，编码入口见 [AGENTS.md](../AGENTS.md)。
