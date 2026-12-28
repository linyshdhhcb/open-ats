# 项目现状

**v0.2 开源预览版**已合入 main。目标用户是自行部署的一家企业的招聘团队。当前有本机安装、六角色及真实数据库验收证据；企业生产部署验收仍待完成。以下进度按可验证的使用场景记录。

| 功能 | 当前可用程度 | 证据 |
|---|---|---|
| 公司、部门、招聘分工与授权 | 六个角色已实登；已验证菜单差异、职位范围及原负责人写操作被拒绝 | [角色和权限验收](versions/v0.2/acceptance.md) |
| 职位、JD 与流程配置 | 支持职位移交、保密范围、部门模板、JD 修订、流程版本发布及绑定；有模块验收 | [职位](versions/v0.2/evidence/t03-results.md) · [JD](versions/v0.2/evidence/t04-results.md) · [流程](versions/v0.2/evidence/t05-results.md) |
| 应聘、简历与看板 | 支持人工登记、档案复用、Markdown 正文、私有 PDF、按职位筛选与阶段推进；主流程已联调 | [看板](versions/v0.2/evidence/t06-results.md) · [验收](versions/v0.2/acceptance.md) |
| 面试与评价 | 支持安排、出席、本人评价；候选人、职位及面试官姓名展示已做跨角色浏览器回归 | [验收](versions/v0.2/acceptance.md) |
| Offer、答复与到岗 | 草稿、免审规则匹配、发放占额、线下答复、拒绝释放及到岗确认已实现；周宁到岗有跨页面实测 | [到岗证据](versions/v0.2/acceptance.md) · [接口与席位](versions/v0.2/evidence/t07-results.md) |
| 退回、淘汰、激活、撤回、暂停与恢复 | 有模块及集成验收；接替人办理本人撤回有浏览器证据 | [阶段操作](versions/v0.2/evidence/t08-results.md) · [暂停](versions/v0.2/evidence/t09-results.md) |
| 招聘容量及关岗 | 可停收、冻结和解冻席位、提示满额、关岗处置及重开；有模块验收 | [名额](versions/v0.2/evidence/t10-results.md) · [关岗](versions/v0.2/evidence/t13-results.md) |
| 同主体跨岗转荐、误投更正及统计 | 支持转荐受理、更正替代链、按期改计；验证覆盖跨期回算。统计范围限已实现的席位和更正口径 | [转荐](versions/v0.2/evidence/t11-results.md) · [更正](versions/v0.2/evidence/t12-results.md) |
| 平台管理 | 组织、员工、角色、登录安全、文件、消息、配置、审计及健康监控已有入口；六角色验收覆盖其中的菜单和招聘权限 | [权限说明](architecture/spring-security.md) · [角色验收](versions/v0.2/acceptance.md) |
| 安装与交付 | 支持源码构建、虚构演示数据、增量迁移及恢复演练；部署范围为本机预览 | [部署](guides/preview-deployment.md) · [交付边界](versions/v0.2/evidence/t15-results.md) |

**当前边界**：候选人自助门户、对外通知和通用 Offer 审批流尚未交付。发放及答复用于登记线下办理事实。SaaS 多租户运营不属于本项目定位。

维护时区分“计划中”“开发中”“已实现待验收”“已验收”，注明验证到接口、浏览器还是部署，并链接证据。分支和发布方式见[贡献约定](../CONTRIBUTING.md)，编码入口见 [AGENTS.md](../AGENTS.md)。
