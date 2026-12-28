# OpenATS v0.2 内部验收说明

本次判断见 [v0.2 交付记录](evidence/t15-results.md)。[全流程证据](evidence/t14-results.md)按 44 组主用例与 10 组兼容用例定位。下方 30 组仅为 v0.1 历史记录，不计入新版验收数量。

## v0.1 历史验收

本表按 A01 至 A30 的业务断言计组，不把 JUnit 方法数或界面截图数当作通过组数。核对基线为 `6b6788c`，补证测试见 `5b7b004`、`192c98a` 和 `e69d927`。范围仅限开发分支、隔离 PostgreSQL 和 Redis、虚构账号与资料。预览交付另核对[部署与回退](../../guides/preview-deployment.md)、[演示步骤](../../guides/preview-demo.md)和[验证记录](../../archive/foundation/migration-result.md)。

**业务验收共 30 组，完整通过 30 组，部分验证 0 组，未覆盖 0 组。** 本结论仅适用已确认的 v0.1 单负责人、显式复用与同一应聘单次有效发放规则。A08、A12、A29 的样本与模拟边界见下表。

T11 首轮聚合测试 JUnit 455 项，454 通过，1 项 Windows 符号链接测试跳过，Web 81 项通过。取每类最新一轮证据，职位 6 项、应聘 15 项、面试 8 项、录用 30 项、招聘分工 13 项，五类合计 72 项。专项重跑与聚合测试有重复，不能相加作为套件总数。首次聚合有跳过项，最终构建判定单列于交付记录。Windows 跳过的方法已使用同批编译类在本机无网络 Linux 容器补验，LocalFileStorageTest 全部 4 项成功，无跳过。

## 证据索引

以下简称均指 [PostgreSQL 集成测试目录](../../../server/src/test/java/org/openats/infrastructure/security) 中的类，点号后为可搜索的方法名。同一行后续方法沿用前一类。浏览器记录按任务号查 [T02 至 T10 联调记录](../../archive/foundation/migration-result.md)，界面逻辑见 [Web 测试](../../../web/tests)。

| 代号 | 测试类 |
| --- | --- |
| R | RecruitingAccessPostgresTest |
| O | OpeningAccessPostgresTest |
| A | ApplicationAccessPostgresTest |
| I | InterviewAccessPostgresTest |
| F | OfferAccessPostgresTest |

## 逐组结论

| 组 | 判定 | 主要证据与实测结果 |
| --- | --- | --- |
| A01 | 完整通过 | R.grantChecksApproval、revokeAndRegrant，O.handoffChangesBothOpeningAndSeats，A.handoffRechecksReadAndReplay。禁止自授，改派保留原署名，旧会话及旧回执失权。 |
| A02 | 完整通过 | O.creationChecksScope、repeatedCreationIsAtomic、secondSeatFailureRollsBack。无效席数、部门和负责人被拒，逐席创建保留首次开放时间，第 2 席报错整单回滚。 |
| A03 | 完整通过 | A.invalidInputLeavesNothing、oneCandidateTwoOpenings、reuseAndIndependentSubmissions。意向未确认不落库，同人两版互不覆盖，对方岗位明细和计数不可读。跨岗关系由隔离夹具构造。 |
| A04 | 完整通过 | A.concurrentRegistration、reuseAndIndependentSubmissions。同号并发只建一条应聘和初筛访问，换内容冲突，明确再投另建。离线流程无外发。 |
| A05 | 完整通过 | A.simultaneousAdvances、retryRequiresCurrentAssignment、historyUsesVisitTimes，T10 双标签及对照岗。仅一次推进，重放不新增访问，对照岗不变。 |
| A06 | 完整通过 | I.scheduleAcrossOffsetChange、scheduleReplayAndConflicts、dualRoleNeedsSeparateAssignment，Web interview.test.mjs。时区换算、歧义与缺失时间、本人结果及越权、重复排期均已核对。 |
| A07 | 完整通过 | F.originalQuoteAndIndependentDates、scopeAndWriteRights、fieldRemovalRechecksReadsAndReplay、issueRechecksRulesAndTerms。原币与周期保留，读写分离，无读权响应裁剪，未匹配免审禁止发放。 |
| A08 | 完整通过 | F.independentOwnerCanIssueSameSeat、issueCompetingApplications。甲丙分属两个独立初态，实际竞争按单负责人模型使用同一人的两份有效草稿。仅一席占用，一单仍为草稿，无待入职。 |
| A09 | 完整通过 | F.issueFailureRollsBack、issueRetriesAndHistory，T08 重启重查。占用后故障不留占用、阶段变化或成功回执，成功重放仅取原结果。 |
| A10 | 完整通过 | F.offlineAuthorityAndVersion、refusalReassignmentIsScoped。接受幂等且继续占用，无权或旧版失败，拒绝后可查待处置，改派后旧人失权。 |
| A11 | 完整通过 | F.arrivalRequiresAcceptedVersionAndAuthority、arrivalRollbackAndMissingPlan。计划日期不能触发填补，未接受、越权和重复办理不增加填补。 |
| A12 | 完整通过 | T10 六账号实机复查五入口菜单、深链、刷新、空态、503 重试、换号、撤权及离线双分支。A→B→A 乱序和详情重试使用模拟响应，日志另见 A24。 |
| A13 | 完整通过 | R.initializeOnce。不论相同还是不同请求号，竞争初始化后仅一套有效分工，换名单不能覆盖，管理员未取得业务权限。 |
| A14 | 完整通过 | R.contextAndScopedQueries、departmentFilterAppliesBeforePaginationAndCount，O.visibleRowsAndTotals。管理员和通配角色不绕过分工，过滤后再计数和分页。 |
| A15 | 完整通过 | R.competingManagerRevocationAndGrantLeaveOnlyCommittedResults，F.issueAndRevocationCommitOrder。撤权先提交则不发放，发放先提交则事实保留，两种顺序均拒绝撤权后重放。 |
| A16 | 完整通过 | A.reuseAndIndependentSubmissions、oneCandidateTwoOpenings、invalidInputLeavesNothing。按已确认的岗内显式复用执行，联系方式相同不自动合并，跨岗或错人不能复用。 |
| A17 | 完整通过 | A.readerSeesOnlyOneSubmission、boardFiltersAndOrdersBeforePaging、readerWithoutResumeAccessLosesBoardAfterOwnerRevocation。单条授权同时约束列表、分列、空页、总数和详情。 |
| A18 | 完整通过 | I.independentRolesAndPrivateEvaluation。可排期者不能代评，获派人仅写本人结果，排期者不可读私有结论。 |
| A19 | 完整通过 | F.fieldRemovalRechecksReadsAndReplay、issueRechecksRulesAndTerms。撤销薪资字段后详情、列表及旧回执隐藏金额，免审变化后旧快照不能发放。 |
| A20 | 完整通过 | F.issueCompetingSeats、issueIndependentOpenings。采用同一应聘限一次有效发放的分支，两席只占一席，同人不同岗独立。 |
| A21 | 完整通过 | F.oppositeDecisionsRace、oppositeDecisionsCommitOrder。自然竞争和两种指定提交顺序均只有一个答复，待入职与完整通过实拒绝互斥。 |
| A22 | 完整通过 | F.oldReleaseProtectsLaterOccupation。释放后另轮占用，重放原请求及换号重试均不改变新占用和首次开放日。 |
| A23 | 完整通过 | F.arrivalRollbackAndMissingPlan。写入到岗后故障无部分填补，原号重试仅一条事实，业务日与核实时间分开。 |
| A24 | 完整通过 | A.auditExcludesResumeAndContactOnWriteReadAndRefusal、I.auditExcludesInterviewConclusionOnSubmissionAndReview、F.auditSeparatesMenuDenialFromBusinessDenialWithoutRevealingExistence、auditExcludesEvidenceAcrossDecisionReplayAndRevocation、rejectedBindingHasOnlySafeMetadata。T10 抽查 209 条操作记录，无原文，拒绝响应不揭示目标存在性。 |
| A25 | 完整通过 | A.sourceAndDatePrecision、reuseAndIndependentSubmissions。手录与推荐、活动分开保存，未知来源独立，改名后仍显示旧名。 |
| A26 | 完整通过 | A.sourceAndDatePrecision、historyUsesVisitTimes。2 日仅有日期，未伪造时刻。隔离历史样本 4 日 10 时至 5 日 10 时，初筛恰为 24 小时。 |
| A27 | 完整通过 | I.pendingAndAbsentAreNotEvaluations、independentRolesAndPrivateEvaluation。未知不自动签到，缺席无评分，实际到场后次日评价，重复提交不新增。 |
| A28 | 完整通过 | F.previewUsesCurrentRulesAndOriginalTerms、issueRechecksRulesAndTerms、issueRetriesAndHistory。工作地变化后旧确认不能占用，部门改名不重写已发条款，无薪资权不能读金额。 |
| A29 | 完整通过 | F.plannedAndActualDatesRemainIndependent、arrivalRollbackAndMissingPlan，T03、T09、T10 时区复查。目标 10 日、计划 12 日、实际 15 日。真实办理后以隔离历史样本复查上海 16 日零点半的核实时间，UTC 对应 15 日，计划与实际日期不漂移。无约定不回填。 |
| A30 | 完整通过 | A.invalidInputLeavesNothing、I.mixedCommandsAreAtomic、F.issueRejectsControlledFields。与正常提交对照，夹带阶段、他人评价或免审结论整体拒绝，无部分成功。 |

## 并发复核方法与范围

A04、A08、A13、A15、A20、A21 由 RecruitingPostgresFixture.concurrently 在两个工作线程同步起跑，真实请求各用应用连接和事务。ManagementPostgresFixture 的独立 JDBC 连接复核提交结果。A15 和 A21 另用 orderedRace 保持第一笔事务未提交，等 PostgreSQL 报告第二个连接被它阻塞后才提交，再交换先后顺序。未观察到阻塞则测试失败。A09、A22 和 A23 分别核对失败回滚或旧请求迟到后的业务记录。

A08 不授予同一职位两个同时有效的负责人。另一负责人样本仅在隔离夹具内同步切换职位和名额归属，分别验证新旧负责人可办与拒绝。真实改派接口另见 A01。该结论不外推到多人共管职位。A29 的指定核实日为历史读回样本，真实提交仍由服务器记录当前时间。

### 关键请求与最终状态

仅列隔离测试的合成请求号。计数表示业务事实数，同一事实的多次幂等响应不重复计数。自由竞争只断言唯一胜者，不指定哪个请求先获得锁。

| 组 | 请求与顺序 | 独立读回结果 |
| --- | --- | --- |
| A04 | once 双请求，再同号换内容 | 同一结果返回两次，换内容拒绝。1 档案、1 应聘、1 版简历、1 次初筛访问。 |
| A08 | issue-a 与 issue-b 自由竞争 | 应聘 1 待答复、1 面试中，录用 1 已发、1 草稿，1 占用、0 待入职。 |
| A09 | issue-rollback 占用后约束报错 | 1 应聘仍在面试，1 草稿，0 占用、0 待入职、0 发放事实。 |
| A13 | start 同号竞争，new-request、another-request、new-owner 依次重试 | 1 企业、3 成员、1 原分工、1 回执。不同获权人及名单不能覆盖。 |
| A15 | issue-ordered、ordered-stop 交换顺序 | 撤权先完成保留 1 草稿及面试阶段，0 占用。发放先完成保留 1 已发及待答复，1 占用。均为 0 待入职。 |
| A20 | issue-first 与 issue-second 同岗，issue-one 与 issue-two 跨岗 | 同应聘 1 待答复、1 已发、1 草稿、1 占用、1 空席。跨岗 2 待答复、2 已发、2 占用。均为 0 待入职。 |
| A21 | reply-ACCEPT 与 reply-REJECT 自由竞争后分别控序 | 接受胜出时应聘待入职、录用已接受、1 待入职。拒绝胜出时两者均为拒绝、0 待入职。均保留 1 占用、1 答复、1 动作。 |
| A22 | release 后 issue-replacement，再 release 与 late-release | 第一轮拒绝且已释放，第二轮待答复且已发放，仍有 1 有效占用、0 待入职。 |
| A23 | arrival 注入失败再同号重试 | 失败保留待入职、已接受、占用及 1 条无实际日期的待入职记录。重试后该记录核实，1 席填补、1 次到岗。 |
