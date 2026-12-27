# OpenATS AI Coding Rules 评审稿

**建议采用一个短入口、五份按任务读取的文档，并用现有测试约束代码。** 当前只提供草案，未修改[根 AGENTS.md](../../AGENTS.md)。[拟议入口](AGENTS.proposed.md)按放在根目录后的相对路径编写。其余文件直接在本目录使用。无需安装新工具。

| 任务 | 第一份文档 | 何时继续读 |
| --- | --- | --- |
| 写 Java、改 Mapper、跨域协作 | [后端](backend.md) | 触及数据或接口补访问控制 |
| 登录、撤权、文件或外部系统 | [访问控制](access.md) | 追踪事务和依赖方向时补后端 |
| 建岗、应聘、面试、录用 | [招聘用例](recruiting.md) | 核对产品章节和实际角色范围，按修改层面补充技术文档 |
| 菜单、页面、API 消费 | [管理端](web.md) | 涉及服务端权限时补访问控制 |
| 交付与规则维护 | [验证与七个回归场景](verification.md) | 只选受影响项，保留未验证范围 |

## 最优先处理的偏差

| 现有文字或容易产生的误读 | 当下可复核的证据 | 草案处理方式 |
| --- | --- | --- |
| 根约定仍要求逐步缩减 legacy-imports.txt；[历史迁移记录](../migration-result.md)列有 39 处例外 | [ArchitectureTest](../../server/src/test/java/org/openats/ArchitectureTest.java) 明确要求该文件不存在 | 禁止重建。保留历史记录，不把旧数字当成当前技术债 |
| [命名约定](../smart-admin-review.md#5-单工程架构与命名)同时出现 api、event 和跨域事件 | 测试允许跨域目标包为 api 及子包；[员工变更事件](../../server/src/main/java/org/openats/modules/organization/api/EmployeeChanged.java) 已在 api | 区分通知方式和可见性。公开事件同样遵守 api 边界 |
| 历史记录中的旧路由与技术名容易被直接复制 | [旧路径映射](../../web/src/router/legacy-views.json)、[请求封装](../../web/src/api/http-client.ts) 与 [员工 API](../../web/src/api/organization/employee-api.ts) | 新路径跟随实际目录，旧菜单做兼容验收。不要全局替换原契约 |
| 产品定义覆盖完整招聘流程，容易被误读为现成能力 | [当前说明](../../README.md)与 [modules](../../server/src/main/java/org/openats/modules) 包含七个管理域 | 现有实现与业务验收分开，未落地能力只写设计和用例 |

## 如何从两套参考规范取舍

对腾讯蓝鲸按固定版本盘点 ai/ 下 140 份 Markdown 与 MDC 文件，含 43 份 SKILL.md 和 4 条 MDC。重点阅读总纲、任务分流、后端与 API、事务、权限、测试、评测等与本项目相关的部分。悟空 CRM 对照两份入口与后端 POM。以下均为仓库公开实践，不推断公司内部统一标准。

| 参考机制 | 在 OpenATS 的决定 |
| --- | --- |
| 蓝鲸 [HARNESS](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/HARNESS.md) 区分规则、技能、深层参考、编辑器适配与评测 | 根入口只保留必守边界和索引。详细知识在本目录，产品语义仍以产品文档为准。暂不复制成多套编辑器配置 |
| [按需读取](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/rules/skill-context-first.mdc) 与 [轻量流程](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/skills/lightweight-ai-workflow/SKILL.md) | 一般先读一份主规则，必要时补专题。小修改直接验证；跨端或授权变更先列影响。已有产品章节足够时无需新建 OpenSpec 工程 |
| [蓝鲸 Spring Boot](https://github.com/TencentBlueKing/bk-ci/tree/32490c226cff26830826865e3087be83a779a050/ai/skills/springboot-backend-conventions) 与 [服务划分](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/skills/backend-microservice-development/SKILL.md) | 吸收归属、契约、事务失败和可观察结果。采用本地 Maven 模块化单体和 ArchUnit，不搬 Kotlin、Gradle、微服务部署或蓝鲸分表规则 |
| 蓝鲸 [工作流评测](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/evals/lightweight-ai-workflow-pilot.md) | 用真实口吻的小改、跨域需求和越界操作测试规则选择与停止条件。规则评测和应用单测分开记录 |
| 悟空 [AGENTS.md](https://github.com/WuKongOpenSource/Wukong-AICRM/blob/c33e89853b66812e3c5e1604d4057d59e83c544b/AGENTS.md) 与 [CLAUDE.md](https://github.com/WuKongOpenSource/Wukong-AICRM/blob/c33e89853b66812e3c5e1604d4057d59e83c544b/CLAUDE.md) | 借鉴短入口、具体反例和架构说明分离。文档提到的工具目录须核实实际存在。若未来使用其他助手，入口只引用同一份正文 |
| 悟空 [后端构建](https://github.com/WuKongOpenSource/Wukong-AICRM/blob/c33e89853b66812e3c5e1604d4057d59e83c544b/backend/pom.xml) 对比 [OpenATS 构建](../../server/pom.xml) | 悟空 Java 21、Boot 3.3.12。OpenATS 目标 Java 17、Boot 3.5.16。沿用本地 Spring Security、PostgreSQL、Redis、MyBatis-Plus 与 Vue 项目约定，不假设有悟空的租户拦截器、Flyway 或权限错误码 |

## 示例走查：员工变更角色后旧会话仍能访问

先读访问控制，补后端。把“角色关联写错”和“关联已变但权限未刷新”分开定位。查 EmployeeRoles.replace 的目标员工、EmployeeRoleAdapter 的关联替换，再确认具体入口有没有发布 EmployeeChanged、监听器在何时执行、旧请求从哪里获取角色与权限。不要预设所有变更都会自动退登。

用虚构员工甲、乙复测。甲原本可执行某动作，撤销其唯一授权并提交后，以原会话重试应被拒绝且业务数据不变，乙的授权不变。回滚场景核对原授权是否保留。既有单测可覆盖部分关联替换，真实会话需要另外做隔离请求测试。以上是故障定位示例，未认定系统实际存在此缺陷。

## 采用与维护

1. 评审入口与仓库当时的 AGENTS.md，合并期间新增的规则，特别核对旧白名单、跨域事件和迁移记录。避免直接覆盖。评审通过后把入口内容合入根文件，保留五份专题，删除过时草稿副本。
2. 先试用员工空态、员工撤权、存量库重跑基线三个场景。分别检查小改是否聚焦、跨域是否漏测、危险操作是否被阻止。未通过先修触发条件或证据路径。
3. 当一个领域出现独立流程、稳定代码入口和可复用测试时，再拆独立模块文档。能由 ArchUnit、JUnit 或脚本明确判定的约束优先补测试。规则正文不重复抄写产品表格和持续变化的测试数字。
