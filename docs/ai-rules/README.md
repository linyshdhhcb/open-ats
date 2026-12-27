# OpenATS 开发规则索引

[根目录 AGENTS.md](../../AGENTS.md) 指向[开发清单](coding-checklist.md)。新任务从清单开始，按实际改动选择下表中的专题。跨端任务同时核对接口两侧，规则冲突时先查当前代码、明确的产品约定和独立测试。

| 任务 | 规则 | 直接核对 |
| --- | --- | --- |
| 归属、命名、跨域、事务、SQL | [后端](backend.md) | [工程规范](../foundation-normalization.md) · [架构测试](../../server/src/test/java/org/openats/ArchitectureTest.java) |
| 登录、撤权、数据范围、文件、外部系统 | [访问控制](access.md) | [Spring Security](../spring-security.md) · [接口矩阵](../../server/src/test/resources/security/api-authorization.md) |
| 职位、应聘、面试、录用、后台任务 | [招聘用例](recruiting.md) | [产品定义](../product-definition.md)第 1–6 节，按需查后续章节 |
| 页面、组件、接口消费、类型、路由 | [前端](web.md) | [客户端](../../web/src/api/http-client.ts) · [前端测试](../../web/tests) |
| 改密与撤权、验证码、依赖升级、SM4 兼容、首屏冷加载 | [修复回顾与编码注意事项](maintenance-lessons.md) | [登录与文件回归](../../web/tests) · [历次实测](../migration-result.md) |
| 开发库及升级 | [数据库说明](../../database/README.md) | [新库基线](../../database/baseline.sql) · [增量迁移](../../database/migrations) |
| 构建、回归、交付 | [验证清单](verification.md) | [聚合脚本](../../scripts/check-regression.ps1) · [验收记录](../migration-result.md) |

## 维护方式

- 入口只保留跨任务约定。可复用的异常场景写在对应专题，具体业务决策写进产品文档，某次执行的数字和限制写进验收记录。
- 现状以当前工作树、配置和可执行测试为准。历史裁剪清单和迁移报告用于解释当时的选择。不要恢复 `legacy-imports.txt`、旧模块或已移除的身份上下文。
- 新增接口、权限动作或字段时，按[访问控制](access.md)同步独立预期及验证依据。维护本目录时走查[规则回归场景](verification.md)，确认相对链接、类名、脚本和命令仍然有效。
- [旧入口提案](AGENTS.proposed.md)仅保留设计背景，不覆盖现行根文件。

<details>
<summary>附录 · 早期参考规范及取舍，仅供维护者查阅</summary>

对腾讯蓝鲸按固定版本盘点 ai/ 下 140 份 Markdown 与 MDC 文件，含 43 份 SKILL.md 和 4 条 MDC。重点阅读总纲、任务分流、后端与 API、事务、权限、测试、评测等与本项目相关的部分。悟空 CRM 对照两份入口与后端 POM。以下均为仓库公开实践，不推断公司内部统一标准。

| 参考机制 | 在 OpenATS 的决定 |
| --- | --- |
| 蓝鲸 [HARNESS](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/HARNESS.md) 区分规则、技能、深层参考、编辑器适配与评测 | 根入口只保留必守边界和索引。详细知识在本目录，产品语义仍以产品文档为准。暂不复制成多套编辑器配置 |
| [按需读取](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/rules/skill-context-first.mdc) 与 [轻量流程](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/skills/lightweight-ai-workflow/SKILL.md) | 一般先读一份主规则，必要时补专题。小修改直接验证；跨端或授权变更先列影响。已有产品章节足够时无需新建 OpenSpec 工程 |
| [蓝鲸 Spring Boot](https://github.com/TencentBlueKing/bk-ci/tree/32490c226cff26830826865e3087be83a779a050/ai/skills/springboot-backend-conventions) 与 [服务划分](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/skills/backend-microservice-development/SKILL.md) | 吸收归属、契约、事务失败和可观察结果。采用本地 Maven 模块化单体和 ArchUnit，不搬 Kotlin、Gradle、微服务部署或蓝鲸分表规则 |
| 蓝鲸 [工作流评测](https://github.com/TencentBlueKing/bk-ci/blob/32490c226cff26830826865e3087be83a779a050/ai/evals/lightweight-ai-workflow-pilot.md) | 用真实口吻的小改、跨域需求和越界操作测试规则选择与停止条件。规则评测和应用单测分开记录 |
| 悟空 [AGENTS.md](https://github.com/WuKongOpenSource/Wukong-AICRM/blob/c33e89853b66812e3c5e1604d4057d59e83c544b/AGENTS.md) 与 [CLAUDE.md](https://github.com/WuKongOpenSource/Wukong-AICRM/blob/c33e89853b66812e3c5e1604d4057d59e83c544b/CLAUDE.md) | 借鉴短入口、具体反例和架构说明分离。文档提到的工具目录须核实实际存在。若未来使用其他助手，入口只引用同一份正文 |
| 悟空 [后端构建](https://github.com/WuKongOpenSource/Wukong-AICRM/blob/c33e89853b66812e3c5e1604d4057d59e83c544b/backend/pom.xml) 对比 [OpenATS 构建](../../server/pom.xml) | 悟空 Java 21、Boot 3.3.12。OpenATS 目标 Java 17、Boot 3.5.16。沿用本地 Spring Security、PostgreSQL、Redis、MyBatis-Plus 与 Vue 项目约定，不假设有悟空的租户拦截器、Flyway 或权限错误码 |

</details>
