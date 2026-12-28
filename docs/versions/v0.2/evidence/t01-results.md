# V02-T01 旧版基线联调和收尾记录

[任务](../tasks.md) · [验收](../acceptance.md) · [迁移映射及恢复点](t01-mapping.md) · [前端基线](t01-web.md)

2026-12-28，本机开发工作树 open-ats-v02，分支 ats/v0.2/integration，起点 1988d4b。沿用已评审文档，未在原主分支工作区实施测试改动。范围只含 v0.1 行为固定、映射风险识别及 v0.2 后续迁移的验收前提。没有实施新业务表或切换产品规则。

**收尾通过**。A01、A02、A31 的 T01 基线检查已完成。旧版后端选定套件 81 项；引入映射及材料用例后 85 项；补充跨分工反例后重跑全部 19 项应聘测试。按各类最终 Surefire XML 去重为架构 6、组织 14、职位 7、应聘 19、面试 9、录用 31，共 86 项，失败、错误和跳过均为零。前端 86 项通过。后端新增 5 项、前端新增 4 项。未将重复执行累加为总数。故障注入用例出现预期约束错误日志，断言和回滚检查通过。

## 环境和依赖

- 后端通过 [IsolatedPostgres](../../../../server/src/test/java/org/openats/infrastructure/security/IsolatedPostgres.java) 在临时目录运行 PostgreSQL，以回环随机端口和独立 Redis 验证。先校验 data_directory，再初始化空夹具。Spring MVC 测试请求经过实际授权、业务、Mapper 和 PostgreSQL，JDBC 独立取数。异常样本显式回滚，测试结束销毁临时实例。
- JDK 21、Java 17 编译目标、Maven 3.9.6。第一次离线解析因默认镜像与缓存来源不一致而终止。按项目聚合回归方式指定本工作树临时空 settings，未修改用户配置或远端仓库。基线执行前后保留相同构建依赖。
- 前端 Node 24.16.0，类型检查、生产构建、同源预览构建均成功。既有包弃用提示及大分块警告保留。未调整打包策略。
- 打包应用与页面单独使用项目临时实例。scripts/preview.py --check 确认六个虚构身份、打包首页和验证码响应。scripts/verify_login_page.py 通过 Chrome 无头验证登录页、二次验证开关、验证码渲染、匿名深链与刷新。未使用既有预览端口或真实业务数据。

## 核对记录

| 组别 | 样本、入口与证据 | 实测 |
|---|---|---|
| A01 材料与身份 | [应聘测试](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java) 的 privateOriginal、markdownVersion、baselineCombinedMaterialKeepsPriorVersionAndReceipt | 仅正文、仅 PDF、二者并存可回查；组合样本同一人两版简历，旧版正文保留。重复受理回执不变，非经办预览与下载拒绝。失去字段或下载授权后按权限拒绝 |
| A01 席位及承诺 | [录用测试](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java) 的 baselineFiveSeatGroupsAndMultipleDrafts | 一个五席职位经接口产生四次发放，待答复、待释放、待入职、已到岗、空闲各一席。每次发放同参重试结果一致。非经办确认到岗被拒，真实到岗只计一次 |
| A02 旧回执 | simultaneousAdvances、retryRequiresCurrentAssignment、markdownVersion | 并发提交只有一条有效推进。同号同参返回原结果，异参或撤权后重放拒绝。拒绝不增加阶段访问或材料 |
| A02 两岗半授权 | baselineSeparateOpeningAssignmentsCannotCombineAdvanceRights | 同一 HR 在两岗分别持有读取与推进权限，合并办理被拒，无回执且原访问不变。原责任分工补齐后仅推进一次 |
| A31 按公司和负责人 | [职位测试](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningAccessPostgresTest.java) 的 baselinePartitionsCompaniesAndDetectsBrokenOwnership、handoffChangesBothOpeningAndSeats | 两家公司分别 2、1 个职位。正常交接差异为零；人为制造版本断链仅第一家公司报 1 个异常，回滚后归零 |
| A31 面试访问 | [面试测试](../../../../server/src/test/java/org/openats/infrastructure/security/InterviewAccessPostgresTest.java) 的 baselineRejectsMissingOrAmbiguousInterviewVisit | 一场对应一次访问时通过。增加第二次访问或去掉全部匹配均报 1 场异常，快照不匹配另计流程异常。回滚后归零 |
| A31 多稿映射 | [只读核验](../../../../server/src/test/resources/v02/t01-baseline.sql) 由录用测试执行 | 5 份录用单，1 条应聘存在多稿。映射异常初始为零；人为制造归属不唯一后两份关联单据均报异常。回滚后逐项等于原快照 |

## 复测方法

开发分支根目录按[回归规范](../../../ai-rules/verification.md)配置隔离环境。server 下运行 Maven test，选择 ArchitectureTest、RecruitingAccessPostgresTest、OpeningAccessPostgresTest、ApplicationAccessPostgresTest、InterviewAccessPostgresTest、OfferAccessPostgresTest。离线镜像冲突时按 scripts/check-regression.ps1 使用临时 settings。再完成后端 package，web 下运行类型检查、Node 测试及 build:preview，在项目根目录运行上面两个 Python 自检。只读 SQL 由测试夹具自动加载，无需对本机开发库手动运行。

本次仅验证迁移前的可映射性、合成反例和旧行为。A01、A31 在目标结构落地后仍需用实际增量升级复验。浏览器级检查限于登录入口，完整招聘业务由服务端集成测试及前端行为测试分层覆盖。未执行全部 v0.2 用例、生产数据迁移或 T15 恢复演练。
