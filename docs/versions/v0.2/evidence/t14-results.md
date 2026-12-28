# V02-T14 全流程回归与证据索引

本表把 [A01～A44](../acceptance.md) 和 [C01～C10](../compatibility.md) 对应到测试及核对记录。链接指向用例所在源码。每一行是证据定位，是否满足整组要求还须看下方边界。T15 另核对升级、恢复及不可降级。

## 已执行

- 开发分支 ats/v0.2/integration，合成数据、临时 PostgreSQL 与 Redis。首次后端全量 clean package 共 574 项，573 成功，0 失败，0 错误，1 跳过。Windows 无法创建符号链接，LocalFileStorageTest 的 deniesSymbolicLinksInFoldersAndFiles 未执行。构建通过，严格零跳过门槛仍未满足。
- 按本轮 Surefire XML 逐个核对授权矩阵，166 个入口测试及 189 个独立证据方法全部找到成功记录。5 个引导脚本测试通过。单独运行 Chrome 组件联调，不与全量数字相加。
- A01 在独立恢复的 010 旧库叠加在办与已拒绝待核实释放样本，升级到 024 前后核对数量、原权限、原件字节、录用答复和占用。迁移样本的 PDF 为字节占位，真实解析与附件绑定另由材料接口用例验证。
- A27 从获权历史与流程映射核算初筛转入面试 2/3，面试按应聘去重 3 次，按访问 4 次。A28 完成真实业务链后回填隔离样本历史日期，申请到接受 8 天，受理到接受 6 天。3 月 2 日当时已知到岗 0，3 日核实后为 1，实际归属 1 日。均是明细复算，未交付未来报表中心。
- A38 旧轮续办到岗不重复提示，满额失效通过隔离席位与到岗记录不一致验证。读取时显示 INVALID，不在读取时改写占用。未验证正式到岗更正入口或旧承诺在新轮恰好补满的组合。
- A29、A44 的浏览器验证使用真实 Vue 组件及受控合成响应。另由 RecruitingPanelIT 通过 Spring MVC 测试桥、隔离数据库和 Chrome 对接实际表单。没有以人工身份进入常驻环境执行整站验收。

## 逐项定位

| 编号 | 核对依据 |
|---|---|
| A01 | [数据库验证](../../../../database/verify_postgres.py) verify_interview_visit_upgrade、[baselineFiveSeatGroupsAndMultipleDrafts](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java)、[baselineCombinedMaterialKeepsPriorVersionAndReceipt](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java) |
| A02 | [legacyAdvanceReceiptStillReplaysAfterUpgrade](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java)、[baselineSeparateOpeningAssignmentsCannotCombineAdvanceRights](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java)、[retryRequiresCurrentAssignment](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java) |
| A03 | [confidentialScopeAndIntakeControl](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningAccessPostgresTest.java)、[confidentialParticipantScope](../../../../server/src/test/java/org/openats/infrastructure/security/InterviewAccessPostgresTest.java)、[confidentialOriginalScope](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java)、[confidentialReleaseScope](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java) |
| A04 | [confidentialScopeAndIntakeControl](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningAccessPostgresTest.java)、[stoppedAndChangedTargetRequiresNewVerification](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[intakeReplay](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java) |
| A05 | [templateScopeAndSnapshots](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningAccessPostgresTest.java)、[concurrentTemplateAndJdReplay](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningAccessPostgresTest.java) |
| A06 | [invalidGraphsStayDraftAndExplicitReturnPublishes](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A07 | [bindingAndRetirementSerializeAcrossCompanies](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[flowLifecycleAndBinding](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[dynamicBoardAndFirstVisit](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A08 | [returnAndScheduleRace](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[simultaneousAdvances](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java) |
| A09 | [interviewEvidenceIsVisitSpecific](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[returnAndScheduleRace](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A10 | [customVisitOfferLifecycle](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A11 | [eliminateAndReactivate](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[withdrawAndVerify](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A12 | [pauseAndResume](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[pauseRaceAndHandoff](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A13 | [pauseRaceAndHandoff](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[pauseAndResume](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[oldDraftDoesNotSurvivePause](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A14 | PauseIntervalsTest |
| A15 | [freezeAndIssueRace](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java)、[takeoverRejectsFormerOwnerAndStaleSeatVersion](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java) |
| A16 | [mixedFrozenAndInconsistentSeats](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java) |
| A17 | [capacityGroupsAndNotice](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java) |
| A18 | [transferAcrossOwners](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A19 | [sameSubmissionAndDenial](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[foreignAndConfidentialDestinationsStayHidden](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[trustedSubmissionAndExpiration](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A20 | [independentMaterials](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[transferAcrossOwners](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A21 | [correctionPreviewAndMetrics](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A22 | [appointmentAfterPreviewBlocksCorrection](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[correctionRaceAndDenial](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[correctionEndsPauseAndRejectsStalePreview](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A23 | [correctionChainAndReplay](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[oppositeCorrectionsCannotCycle](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A24 | [fullSnapshotAndDenial](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java)、[transferAndCloseRace](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| A25 | [oldCommitmentArrivalAndNoVacancy](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java)、[continueAndResolve](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| A26 | [closeAndReopen](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java)、[oldCommitmentArrivalAndNoVacancy](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| A27 | [authorizedFunnelCounts](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A28 | [knownArrivalCutoff](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| A29 | [界面核对](../field-verification.md)、[stageFailureRollsBack](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java)、[issueFailureRollsBack](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java)、[receiptFailureRollsBack](../../../../server/src/test/java/org/openats/infrastructure/security/InterviewAccessPostgresTest.java) |
| A30 | [恢复演练](t15-results.md) |
| A31 | [数据库验证](../../../../database/verify_postgres.py) verify_interview_visit_upgrade、[baselineRejectsMissingOrAmbiguousInterviewVisit](../../../../server/src/test/java/org/openats/infrastructure/security/InterviewAccessPostgresTest.java) |
| A32 | [configurationRequiresCurrentAdminPolicyAndMatchingMenu](../../../../server/src/test/java/org/openats/infrastructure/security/RecruitingAccessPostgresTest.java)、[flowLifecycleAndBinding](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A33 | [approvedActionCapacityRoleBoundariesAndLegacyScope](../../../../server/src/test/java/org/openats/infrastructure/security/RecruitingAccessPostgresTest.java) |
| A34 | [数据库验证](../../../../database/verify_postgres.py) verify_period_upgrade、[intakeReplay](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationAccessPostgresTest.java) |
| A35 | [templateScopeAndSnapshots](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningAccessPostgresTest.java)、[concurrentTemplateAndJdReplay](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningAccessPostgresTest.java) |
| A36 | [数据库验证](../../../../database/verify_postgres.py) verify_flow_upgrade、[bindingAndRetirementSerializeAcrossCompanies](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A37 | [pauseRaceAndHandoff](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| A38 | [capacityGroupsAndNotice](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java)、[oldCommitmentArrivalAndNoVacancy](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| A39 | [transferAcrossOwners](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[independentMaterials](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A40 | [independentMaterials](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[expiredMaterialAndCleanupRace](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A41 | [oppositeCorrectionsCannotCycle](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java)、[revokeAndAcceptRace](../../../../server/src/test/java/org/openats/infrastructure/security/ApplicationCasePostgresTest.java) |
| A42 | [fullSnapshotAndDenial](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java)、[missingSourceFailsClosed](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| A43 | [handoffAndRetry](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java)、[continueAndResolve](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| A44 | [界面核对](../field-verification.md) |
| C01 | [dynamicBoardAndFirstVisit](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| C02 | [dynamicBoardAndFirstVisit](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[customVisitOfferLifecycle](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| C03 | [returnAndScheduleRace](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[legacyScheduleReceiptKeepsItsOriginalVisit](../../../../server/src/test/java/org/openats/infrastructure/security/InterviewAccessPostgresTest.java)、[scheduleReplayAndConflicts](../../../../server/src/test/java/org/openats/infrastructure/security/InterviewAccessPostgresTest.java) |
| C04 | [customVisitOfferLifecycle](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[independentRolesAndPrivateEvaluation](../../../../server/src/test/java/org/openats/infrastructure/security/InterviewAccessPostgresTest.java) |
| C05 | [oldDraftDoesNotSurvivePause](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[versionChangeInvalidatesDraftWithoutChangingVisit](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java) |
| C06 | [customVisitOfferLifecycle](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java) |
| C07 | [freezeAndIssueRace](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java)、[closeAndIssueRace](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java)、[issueFailureRollsBack](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java)、[rollbackAfterCloseReceipt](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| C08 | [returnAndScheduleRace](../../../../server/src/test/java/org/openats/infrastructure/security/FlowAccessPostgresTest.java)、[attendanceInvalidatesClosure](../../../../server/src/test/java/org/openats/infrastructure/security/OpeningClosurePostgresTest.java) |
| C09 | [confidentialReleaseScope](../../../../server/src/test/java/org/openats/infrastructure/security/OfferAccessPostgresTest.java) |
| C10 | [数据库验证](../../../../database/verify_postgres.py) verify_interview_visit_upgrade、[恢复演练](t15-results.md) |

## 复查修复与边界

[146 行字段映射](../field-verification.md)复查后，补充轮次序号、关岗人、解冻人、暂停结束信息、事项决定信息、事件历史、退出登记时间。修复转荐切换后旧凭据残留及失效输入定位。权限控制在后端按实际分工过滤。复跑 14 项通过，含真实组件 Chrome 2 项。前端 142 项、类型检查、两种构建通过。Vite 仍有大分块提示。

[请求约束测试](../../../../server/src/test/java/org/openats/infrastructure/security/RecruitingInputContractTest.java)对 41 个请求模型执行 943 次内部审计字段拒绝和 209 个必填属性空值检查。这是序列化及校验层验证，不等同于 943 次权限接口请求。Chrome 覆盖 375、768、1280 像素及 100%、125% 缩放、双页面异步响应、切公司、撤权和错误焦点。A44 尚未逐字段组合穷举伪造、并发、键盘和每一表单的所有尺寸，不能认定全量无缺口。
