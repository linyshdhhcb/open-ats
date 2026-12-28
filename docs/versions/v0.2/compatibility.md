# v0.2 终审 · 旧流程、面试与录用兼容清单

[总体设计](technical-design.md) · [流程详设](flow.md) · [职位及跨岗](opening-transfer.md) · [主验收](acceptance.md)

依据 1988d4b 静态追踪。以下是待实施契约。保留现有单体和原入口，升级时在所有写入路径都能解释新语义后才开放新版绑定与重入。这里不预设多轮群面、任意条件脚本、历史审批重发或外部消息。

## 1　版本与访问的单一含义

| 值 | 产生和使用 | 不允许 |
|---|---|---|
| flow_revision_id、flow_version | 前者为职位当前选版的内部引用，后者在公司内唯一，受理时固定在应聘及每次访问；从绑定快照解释节点 | 拿职位最新选版覆盖在途实例，或用流程序号代替并发版本 |
| visit_id、应聘 version | 每次进入生成新访问号；暂停与恢复不换访问但增加应聘版。预约和拟稿输入同时校验两者 | 按阶段名或最近一行找回原访问。退回重入后不能把旧页当新请求 |
| participation_id、参与 version | 出席和评价只落到该场参与人，服务端从参与关系反查场次及访问。每次写按参与版本比较 | 用应聘版代替参与版，允许新经办人替面试官评价 |
| application_version、Offer version、content_version | 拟稿固定当时应聘版及访问；发放 expectedVersion 指 Offer 本身，另核对条款版和免审规则版本 | 把流程 2 当作条款 2。v0.2 [锁定条款](../../../server/src/main/resources/mapper/offer/OfferMapper.xml#L73)仍按原单版约束处理 |
| occupation_id、发放与答复 | 发放占用轮次是释放、改派、答复、到岗核对依据。v0.2 沿用每应聘一条发放的保护 | 用当前席位号替代原占用号，或重新绑定后来占用。改稿重发仍属 v0.5 |

**节点能力**。一个节点可同时具备约面与拟稿、发放资格，不能用单选互斥能力替换原 INTERVIEW。节点类型单选，普通办理节点能力受控多选。v0.2 拟稿和发放必须允许在同一访问完成，禁止发布只能先离开拟稿节点才能发放的流程。面试结论不自动改变应聘，不能因缺少某个评价在版本 1 追加原规则没有的普遍发放条件。系统保留待答复、待入职和终态动作，管理员仅可配置允许的业务路径。校验每个可办理节点有通向正常业务出口的路径，不能用“可淘汰”掩盖死循环。限制重复边、保留键冲突、未知能力与越权动作。

## 2　按现有调用链检查

| 现状和位置 | 变更要求 |
|---|---|
| [应聘受理及首访](../../../server/src/main/resources/mapper/application/ApplicationMapper.xml#L80)、[受理响应](../../../server/src/main/java/org/openats/modules/application/service/ApplicationService.java#L152) | SQL 省略流程版和起点，成功响应固定 SCREENING。受理和跨岗目标新建必须共用一条首访写入路径。锁职位确认可接收，显式写实际起点和公司内版本，首访取受理时刻，回执、原次响应一致。已有同次 B 不建首访。重试按旧请求号返回原结果，不重新取最新起点 |
| [看板筛选](../../../server/src/main/java/org/openats/modules/application/dto/BoardQueryDTO.java)、[分页和明细](../../../server/src/main/resources/mapper/application/ApplicationMapper.xml#L20) | 取消固定四阶段白名单，改按有权职位关联的流程版验键。活动列表连接对应版未关闭访问，终态列表直接按快照与结束证据，不要求开放访问。受限用户先按应聘读权缩小集合，未知版或无权版不能泄露全岗列数。材料列表、详情和访问历史同时解释自定义名称 |
| [推进、待答复、接受与到岗](../../../server/src/main/resources/mapper/application/ApplicationMapper.xml#L54) | 同步替换 advance、finishScreening、startInterview、waitForResponse、finishInterview、startResponse、transition、exitVisit、enterVisit 中的固定版、源键或缺省版。按公司、应聘、当前访问、绑定版和源节点更新，关闭精确访问，写新访问时带真实 previous_stage。由同一业务时刻完成前后访问交接。任一受影响行数异常整单回滚 |
| [预约](../../../server/src/main/java/org/openats/modules/interview/service/InterviewService.java#L72)、[面试写入](../../../server/src/main/resources/mapper/interview/InterviewMapper.xml#L52) | [InterviewAccess](../../../server/src/main/java/org/openats/modules/application/api/InterviewAccess.java) 增加按用途取当前授权访问的结果，带流程版、访问、应聘版、是否暂停与可办性。预约按访问唯一，冲突提示“本轮已有安排”。校验时区、时段与面试官分工，返回和列表同时标明所属访问。按参与人登记结果，单场一参与和一份评价的既有限制保留 |
| [参与读取和写入](../../../server/src/main/resources/mapper/interview/InterviewMapper.xml#L31)、[出席和本人评价](../../../server/src/main/java/org/openats/modules/interview/service/InterviewService.java#L136) | 把访问带入列表、对象定位和锁后校验。现有录入人校验依赖原安排人或面试官，交接前核实实际可续办人员。无合资格记录人时先处理任务或阻断交接，不能把新负责人伪装为历史安排人。已发生事实可按原场次及授权补录，绝不作为新轮结论 |
| [拟稿、发放及列表](../../../server/src/main/java/org/openats/modules/offer/service/OfferService.java#L40)、[DraftAccess](../../../server/src/main/java/org/openats/modules/application/api/DraftAccess.java) | 拟稿绑定访问和应聘版。列表与详情批量取得当前访问可办性，沿用原条款、免审、分工及金额字段权。旧 canIssue 未核对活动访问、冻结、暂停及更正关系，须补齐；服务端提交时再核。切回原阶段或暂停后恢复，旧稿因应聘版不符不可发，可查原稿并重新拟稿 |
| [答复、释放和到岗](../../../server/src/main/java/org/openats/modules/offer/service/OfferActionService.java#L43) | 从锁内发放链定位当前应聘和对应待答复或待入职访问，专用流转契约传入锁定的版本与访问。拒绝结束访问，核实释放不再推进；接受新建同版待入职访问，到岗后终结。阶段切换用登记时刻，另保留业务事实对应的 responded_at、actual_date 和 verified_at，防倒填访问或把计划日当真实到岗 |
| [名额](../../../server/src/main/resources/mapper/opening/OpeningMapper.xml#L79)、[录用范围](../../../server/src/main/resources/mapper/offer/OfferMapper.xml#L43) | 条款读取与实际占用同时校验冻结、轮次、关岗及席位并发版。停收不代替冻结。原有主管按部门查看待释放的分支也必须核对保密与具体任务，列表与总数先做同样过滤，禁止仅在 VO 删除无权行。已有承诺的答复与到岗按已确认续办权执行 |

**面试未结判定**。原参与为 PENDING，或 PRESENT 且本人评价未交，均列未结；ABSENT 或 PRESENT 且已交评价为已处理。不能靠超过结束时间判定已完成。退回、淘汰前须先处理未结场次。本人撤回、既有承诺及关岗续办按真实事实和指定责任办理，保留必要历史，不伪造缺席或评价。无资格接续时应在影响预览列出并转人工核实，不能因无权读取正文把任务统计为空。

## 3　读写顺序与重试

1. **先定位再验证**。预读仅取公司、职位、人员和资源 ID，不能作为授权结论。按公司与任职、职位、席位、应聘、后续单据的顺序处理，同类按 ID 升序。多个任职应一次收集后锁定。已知需要锁的部门、面试官、替补人不得到持有下游单据时再逆序获取。锁后重新读取关系和授权，若资源集合变化则结束本次请求，禁止临时反向补锁。
2. **存量写入口同时收口**。现有拟稿先取应聘再取席位，发放先取应聘和草稿再取席位，答复流程先锁录用再取席位，预约先取应聘后核面试官，出席直接锁参与。新旧路径须同时迁移，单改关岗入口不足以保证一致。跨表连接的 FOR UPDATE 不等于约定锁序，拆分有序的根对象锁和子项锁，再通过公开 api 做一次完整复查。对锁前读过的记录，锁后保证读取新值，避免会话缓存返回旧预览。
3. **复查当前权限，再查历史回执，最后核验新命令状态**。预约现先比应聘版，导致原请求在换阶段后无法重试。改为校验请求人仍拥有对应资源、分工和原结果可见范围，原键同参只读回执，不要求历史节点今天仍可办理。异参冲突，撤权拒绝。新键则校验当前访问、暂停、有效授权及目标合法性。不得因回放重新生成面试、草稿、阶段访问或占用。
4. **同库提交**。实际办理前重查资格。写入名额、履历、单据、回执和成功审计任一步失败整体回滚，发生写入后不能仅返回业务错误导致部分提交。并发唯一冲突先回滚，在新事务重新核权查询已提交结果。关岗清单变更、同号异参、无资格或状态不匹配不得自动重放为新命令。

## 4　数据升级与管理端

- [旧面试](../../../database/baseline.sql#L933)和[旧录用](../../../database/baseline.sql#L1009)分别增加 visit_id，按公司、应聘、访问复合引用同版阶段访问。旧版本按唯一可证明的原 INTERVIEW 访问回填，即使已经终结也不能取当前待入职访问。无法唯一定位、异公司或职位不符均隔离。核对旧场次与参与、评价、录用、发放、占用、答复及到岗数。收紧非空并替换旧唯一键前禁止重入。仅面试按访问唯一，同次访问仍可有多个草稿。
- 预约回执增加 digest_version，旧行识别为 1，新预约为 2，原出席与评价原样解释。新摘要包括访问和流程版，旧请求只按旧格式比较。旧格式无访问号的新办请求仅在版本 1、未重入、唯一可证明原路径且并发版匹配时兼容。不能由服务端猜测新版或重入场景。拟稿沿用原内容逐项比对并加查原访问。
- [看板](../../../web/src/views/application/components/stage-board.vue)、[动作策略](../../../web/src/views/application/board-policy.ts)、[推进确认](../../../web/src/views/application/components/advance-dialog.vue)、[类型](../../../web/src/types/application/application-types.ts)、[API](../../../web/src/api/application/application-api.ts)、[阶段名](../../../web/src/utils/application-stage-utils.ts)及[档案](../../../web/src/views/candidate/components/resume-table.vue)同步移除固定四列、起点及目标键判断。公司、职位、流程版和阶段共同标识列，切换范围清空旧数据，未知节点禁办并提示刷新。
- [预约弹窗](../../../web/src/views/interview/components/schedule-dialog.vue)、[预约策略](../../../web/src/views/interview/schedule-policy.ts)、[拟稿弹窗](../../../web/src/views/offer/components/draft-dialog.vue)及[发放策略](../../../web/src/views/offer/offer-policy.ts)按服务端允许动作选取。沿用 /application/queryPage，按“公司内职位＋流程版＋阶段”查列，或按用途 capability 取 SCHEDULE、DRAFT 可选应聘，两种筛选方式互斥。先按授权、版本化节点能力、当前访问和暂停状态筛选再计数分页。已有场次在预约时按访问唯一兜底。提交沿用 requestId，携带 applicationId、expectedVersion、flowVersion 和 visitId，不开放手工编辑技术标识。

## 5　联调补充场景（均待执行）

| 编号 | 验收切片 | 期待结果 |
|---|---|---|
| C01 | 版本 2 起点为自定义键，复用旧版角色，受理后职位换版并重放 | 原回执、首访、详情均为真实起点，旧版可继续办结 |
| C02 | 自定义可约面节点不叫 INTERVIEW，同时具备拟稿和发放能力 | 预约、拟稿候选分页正确，普通不可办节点不入选，终态可另查 |
| C03 | 同访问两次不同请求约面；退回再入后重放首次成功请求 | 同轮仅一场，获权重放返回原场，另一次访问可新增一场 |
| C04 | 面试官与经办人交接，旧标签页试图代评 | 原场的出席和评价按实际分工办理，未授权者不能写入，不吞掉待评任务 |
| C05 | 暂停前拟稿，恢复后访问未换；退回重入再查旧稿 | 两种情况下旧稿均不可发，列表、详情和实际命令判断一致 |
| C06 | 第二版单报价分别走接受到岗与拒绝释放 | content_version 保持 1，每次阶段访问 flow_version 保持 2，释放不再新增终态访问 |
| C07 | 末席冻结或关岗与发放竞争，在领取占用后注入失败 | 串行胜者唯一，失败方无孤立占用、发放、访问或成功审计 |
| C08 | 预约与退回竞争，关岗预览后补交出席或评价 | 已有未结预约阻断退回；退回先行时旧访问预约冲突。旧预览须重新确认 |
| C09 | 保密岗存在待释放记录，同部门无任务主管试列表、详情、动作及重试 | 无明细、无金额和计数差异，无改派或释放副作用 |
| C10 | 升级同一应聘多个旧稿、唯一面试、已完成到岗及一条模糊访问 | 旧稿可共用原访问，面试按访问唯一，模糊项令该批停止。重入产生后不允许旧写入 |
