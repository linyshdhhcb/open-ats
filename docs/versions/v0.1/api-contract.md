# OpenATS v0.1 前后端接口契约

[技术设计第 5 节](technical-design.md) · [任务看板](task-board.md) · [验收方法](acceptance.md)

**[T02](T02-handoff.md)、T03、T04、T05、T06、T07、T08 和 T09 采用 R1，后续轮次保留 D0。** 26 个方法与路径组合均来自技术设计，含 1 个待确认的线下交付接口。这里约定协作输入和响应语义，T02 五个接口已通过真实联调，T03 至 T09 字段见本页 R1 补充。面向 P01 管理端使用，外部 OpenAPI 和 Webhook 保留到 v1.9。

## 1. 共用约定

| 内容 | 前后端与验收约定 |
| --- | --- |
| 请求与身份 | 路径相对现有 HTTP 客户端基址。GET 只读，POST 查询与写入分开。沿用 Spring Security 和 CurrentStaff。companyId 仅用于选择已授权范围。当前员工、审批结果、核实人及最终状态由服务端确定 |
| 标识与类型 | 新接口建议以不透明字符串传业务 ID，引用既有员工和部门 ID 时核对项目实际序列化类型。布尔值区分未提供与 false。金额用十进制字符串，连同 currency 和 payPeriod 传递，不用浮点换算。枚举值、长度、精度和必填项逐轮冻结 |
| 日期时间 | 纯日期按 YYYY-MM-DD 传递，时刻带偏移量，约面同时保留原时区标识。只知投递日时使用日期和精度标识，不填零点。实际、计划、提交和录入时间分开 |
| 统一响应 | 沿用 [ApiResponse](../../../server/src/main/java/org/openats/common/response/ApiResponse.java) 的 code、ok、msg、data、level、dataType。成功 code 为 0 且 ok 为真。使用[现有客户端](../../../web/src/api/http-client.ts)处理错误，不另外包装第二层成功对象 |
| 分页 | 查询使用 pageNum、pageSize 和获准筛选项。data 沿用 [PageResult](../../../server/src/main/java/org/openats/common/response/PageResult.java) 的 pageNum、pageSize、total、pages、list、emptyFlag。列表和计数同一授权条件，排序以稳定 ID 收尾。空集合与无权分别处理 |
| 写入 | 新命令携带 requestId。修改已有对象带 expectedVersion，涉及报价另给 offerVersion，释放再核对 occupationId。查询不产生业务回执。非本动作允许的受控写入字段一律拒绝，不能只保存其余部分 |
| 返回字段 | 写入成功只返回获准的对象 ID、版本和结果摘要。字段无权时省略，禁止以 0 或空字符串替代薪资。可见但未知的值按字段约定返回空值。B 不能把未返回的字段当成清空指令 |
| 页面与菜单 | 目录、组件名与技术设计第 6 节保持一致。A 提供菜单 path、component、按钮编号和动作码。B 用 hasWebPermission 和 useAuthorizedQuery 控制请求与过期结果。C 依据业务预期编写[授权矩阵](../../../server/src/test/resources/security/api-authorization.md)，复核 MVC 方法、完整路径、动作和菜单编号 |

## 2. 接口清单

表中列出每个动作的最小业务信息。读取时先按真实资源归属核验分工。创建、修改与查看相互独立授权，不能用菜单可见性代替动作检查。每行的用例编号用于定位主要联调场景，完整分段范围以[任务清单](tasks.md)为准。

| 任务 | 方法与路径 | 输入及返回 data | 授权及关键反例 |
| --- | --- | --- | --- |
| T02 | POST /recruiting/initialize | 请求号、核准引用、公司名、部门编号列表、受任员工编号 → 初始化摘要 | 按首任核准依据办理，不能自授或重复覆盖。A13 |
| T02 | GET /recruiting/context | 当前会话 → 本人公司和动作摘要 | 仅限本人，缺少分工不返回全量。A01、A14 |
| T02 | POST /recruiting/assignments | 公司、可选部门、分页 → 获准分工页 | R02 按委派范围查，不返回候选人材料。A14 |
| T02 | POST /recruiting/grant | 目标员工、范围、动作、字段、期限、核准依据 → 新分工编号及版本 | R02 禁止自授和超范围委派。A01、A15 |
| T02 | POST /recruiting/revoke | 分工编号、版本和处置依据 → 撤销结果 | 仅获权管理者，旧会话和回执重新核权。A15 |
| T03 | POST /opening/queryPage | 公司、部门、筛选、分页 → 职位及名额摘要页 | 仅获权职位，计数不泄露。A14 |
| T03 | GET /opening/detail/{id} | 职位号 → 本岗信息、逐席状态及版本 | 无权与不存在使用一致提示。A01 |
| T03 | POST /opening/create | 名称、部门、工作地、负责人、席数、可选目标日 → 职位和名额编号 | R03 或 R04 按 D01 建岗，失败全部回滚。A02、A29 |
| T03 | POST /opening/reassign | 职位、原分工、接手人、版本 → 新责任关系 | R03 核实接手范围，旧经办人失权。A01 |
| T04 | POST /application/register | 职位、获准档案引用或新资料、当次简历、来源、意向依据、投递日期及精度 → 应聘号、版本、初始阶段 | R04 有本岗代录权。拒绝跨人材料与指定阶段。A03、A04、A16、A25、A30 |
| T04 | POST /application/resumes | 职位、分页 → 当次简历版本摘要页 | 只读获派应聘材料，不能从档案号反查他岗。A03 |
| T04 | GET /application/detail/{id} | 应聘号 → 当次简历、可见进度、版本，T05 增加阶段历史 | 分别核验材料与应聘读取权。A03、A26 |
| T05 | POST /application/queryPage | 职位、阶段、分页 → 该列卡片和同范围计数 | 单应聘授权不扩展为全岗。A17 |
| T05 | POST /application/advance | 应聘、目标阶段、版本 → 新阶段及版本 | 仅允许人工推进步骤，拒绝过期页面。A05 |
| T06 | POST /interview/queryPage | 获派范围、时间区间、分页 → 场次及本人任务 | 无排期范围不读取另一场。A06 |
| T06 | POST /interview/schedule | 应聘、起止、时区、场地、获派人 → 场次与参面编号、版本 | R04 排期权，核实应聘状态、时区和分工。A06 |
| T06 | POST /interview/result | 参面号、版本、操作类型 → 出席状态或本人提交结果、新版本 | 出席登记仅收出席事实与实际时间，评价仅收本人结论。两项分别授权，拒绝混写。A18、A27、A30 |
| T07 | POST /offer/queryPage | 公司、可选职位、分页 → 获准录用摘要页，T09 增加待处置筛选 | 薪资单独授权，办结应聘仍能跟踪原占用。A07、A10 |
| T07 | GET /offer/detail/{id} | 录用单号 → 获准条款、内容及记录版本、规则预览，后续按阶段增加办理状态 | 无薪资权省略金额，历史显示已发内容。A07、A28 |
| T07 | POST /offer/create | 应聘、名额、条款、报价、币种、周期、约定日 → 草稿号和版本 | 核实创建、经办及字段写权。草稿不占席。A07、A29 |
| T08 | POST /offer/issue | 单号、记录及内容版本、所见规则版本 → 发放结果与本轮占用引用 | 当前经办、发放权及免审依据同时成立。A08、A09、A19、A20 |
| T08 | POST /offer/recordDelivery | 待确认。已发版本、交付时刻、结果及依据 → 交付事实 | 未批准不注册路由、菜单或客户端调用。批准后随 A28 验证，不生成本人接受 |
| T09 | POST /offer/respondOffline | 所发版本、本人答复、发生时间和依据 → 办理回执，详情读取待入职或待释放引用 | 有线下登记权且本人答复有效。相反决定互斥。A10、A21 |
| T09 | POST /offer/reassign | 待处置单、原分工、新经办人、版本 → 接手结果 | R03 改派不改变原答复与占用。A10 |
| T09 | POST /offer/confirmRelease | 录用单、内容版本、原占用轮次、拒绝记录和核实依据 → 办理回执，详情展示本轮释放结果 | 仅有处置权者，旧轮不能释放新占用。A22 |
| T09 | POST /offer/confirmArrival | 待入职编号、版本、实际日期、依据 → 已核实到岗与填补结果 | HR 另有核实权。计划日不自动填补。A11、A23 |

## 3. 错误与交互

| 情况 | A 返回的语义 | B 操作与 C 断言 |
| --- | --- | --- |
| 动作未授权 | 沿用 30005，目标不可见时采用统一不可用提示 | 保留会话，清空受限内容，禁止返回存在性、数量或旧缓存 |
| 会话失效 | 30007、30008、30012 按现有客户端处理 | 只结束对应旧会话。通用 10001 不当作退出信号 |
| 请求响应丢失 | 同身份、范围、动作、编号和内容重放原结果，先复核现有权限 | 保留原请求号及原内容。首次成功后版本已变化也不再执行。撤权后不回放敏感字段 |
| 同号换内容、旧版本新动作 | 分别返回请求冲突、版本过期 | 显示冲突并刷新，内容变更由人重新确认并使用新编号。不自动覆盖 |
| 名额不可用、规则失效、答复冲突 | 明确展示可办理的下一步，保留既有事实 | 重新选席、核对规则或查看已处理结果。禁止重试成另一份发放 |
| 网络超时、结果未知 | 未获得确定结果前不声明成功或失败 | 用原编号核实，禁止自动新建命令。C 检查最终只有一次生效 |

## 4. 逐轮冻结与变更

D0 未分配正式业务码、菜单编号和最终 DTO。A 在上述对应行下补本轮差异，使用 T 编号加修订号标识，记录共同提交。冻结前逐个接口列齐字段名、类型、必填与可空、枚举、长度、金额精度、日期精度、分页上限、排序白名单、权限串、返回可见字段、错误码及示例。具体名称遵守[后端规范](../../ai-rules/backend.md)，不得复用登录错误码表示业务冲突。

**样例核对**　以 T03 为例，甲被授权在本部门创建两席。B 需要成功时的职位号和两个不同席号、无数据的分页和无权限提示。C 另验外部门、无效负责人、重复请求和第二席写入失败。失败后无孤立职位，成功重放仍返回原两个席号。

B 逐项确认与 TypeScript 类型、页面及现有客户端一致，C 独立确认正反例和副作用。A 登记两方确认后方可将该轮标为已冻结。任何破坏性变化都要提升修订号、列出受影响调用和测试，旧样例失效后重新确认。

## T03 R1 实施契约

| 请求 | 菜单权限 | 请求字段 | 成功数据 |
| --- | --- | --- | --- |
| POST /opening/queryPage | 321 opening:query | companyId、departmentId?、keyword?、pageNum、pageSize | PageResult<Opening> |
| GET /opening/detail/{id} | 321 opening:query | 职位编号 | Opening 及按席号排序的 seats |
| POST /opening/create | 322 opening:create | companyId、departmentId、title、location、ownerEmployeeId、seatCount、targetDate?、requestId | openingId、seatIds、version |
| POST /opening/reassign | 323 opening:reassign | openingId、ownerEmployeeId（接手人）、previousAssignmentId（原负责人分工）、expectedVersion、reason、requestId | openingId、seatIds、version |

- Opening 返回 openingId、companyId、departmentId、title、location、ownerEmployeeId、ownerAssignmentId、seatCount、availableCount、version、openedAt、targetDate。每席返回 seatId、seatNo、status、seatType、ownerEmployeeId、openedAt、targetDate。
- 职位名称和地点各 1–100 字，原因 1–200 字，请求号 1–64 字。每次 1–100 席，默认 STANDARD 和 OPEN。目标日可空，格式 YYYY-MM-DD。首次开放时间使用 UTC 时间戳，改派不重置。
- 页面 320 位于父菜单 50，路径 /opening/list，组件 /opening/opening-list.vue。菜单与业务分工必须分别授权。无权返回 30005，详情不区分无权与不存在。
- R02 授权可传 roleCode，默认 R04。授予 R03 时目标必须同时属于公司成员和 managerEmployeeIds 核准名单。OPENING_REASSIGN 只可授予 R03。
- R03、R04 凭 OPENING_CREATE 建岗，负责人须具备目标范围 OPENING_READ。R03 可按读取范围查看，R04 只可读当前分工负责的职位。改派要求同一 R03 分工具备读取和改派动作，禁止改派给自己。接手人的分工按有效且符合范围的最大编号确定。
- 先锁公司并复核授权，再写职位、名额、交接历史和回执。公司、经办人、动作、请求号共同识别重试。内容变化拒绝，原分工和版本过时拒绝。失败不保留部分名额或成功回执。

## T04 R1 实施契约

入口 /candidate，菜单 330，组件 /candidate/resume-list.vue。先通过 opening:query 选择获权职位。所有操作均要求当前负责人对应的同一条有效 R04 分工包含 OPENING_READ，且同时通过菜单动作和业务范围检查。无权或不存在均返回 30005。

| 调用 | 菜单动作 | 分工动作 | 成功数据 |
| --- | --- | --- | --- |
| POST /application/register | 332 application:register | APPLICATION_REGISTER | applicationId、version、stage |
| POST /application/resumes | 331 application:query | APPLICATION_READ 和 RESUME_READ | 输入 openingId、pageNum、pageSize，返回 PageResult 摘要页 |
| GET /application/detail/{id} | 331 application:query | APPLICATION_READ 和 RESUME_READ | 应聘摘要及当次获准字段 |

- 手录必填 openingId、requestId、name、resumeText、sourceCode、intentConfirmed、evidenceRef、appliedDate 和 precision。phone、email 至少一项。请求号 1–64 字，姓名 1–80 字，电话最多 32 字，邮箱最多 120 字，正文 1–10000 字，凭证编号 1–120 字。意向须为 true。来源 REFERRAL、EVENT、UNKNOWN 分别表示员工推荐、线下活动、未知。
- 时间按北京时间解释。DATE 仅保留日期，不接受 appliedAt。INSTANT 要求提供一致的 UTC 时间。拒绝未来日期和未来时刻。系统受理时间用于首次 SCREENING 访问，HR_MANUAL 由服务端指定。不发通知。
- 有读取、代录和 RESUME_REUSE 权限时，可从同岗原应聘传 reuseApplicationId，核对姓名并重新登记当次意向和材料。未指定时建新档案，联系方式不参与自动关联。拒绝档案号、简历号、阶段和其他契约外字段。不开放跨岗引用。
- 摘要含 applicationId、openingId、name、resumeVersion、sourceCode、sourceName、appliedDate、precision、stage、version。详情增加 entryMode、appliedAt（如有）、acceptedAt、createdAt。仅持有 CONTACT 才可读详情的 phone、email、resumeText。列表永不返回这三项。
- 按公司、经办人和请求号识别手录重试。相同请求号内容变化拒绝，回放亦需原分工仍有效。同人明确再投使用新请求号。建档、简历、应聘、初筛和回执在同一事务中完成。

## T05 R1 招聘看板与阶段推进

看板位于 /application，菜单 340，组件 /application/application-board.vue。卡片由应聘与唯一开放的阶段访问生成。初筛、面试各自分页，不存第二套卡片状态。

| 操作 | 菜单权限 | 输入 | 成功数据 |
| --- | --- | --- | --- |
| POST /application/queryPage | 341 application:board | openingId、stage、pageNum、pageSize | PageResult，返回当列可见总数及列表 |
| POST /application/advance | 342 application:advance | applicationId、expectedVersion、targetStage、requestId、可选 reason | applicationId、version、stage |
| GET /application/detail/{id} | 331 application:query | 应聘号 | T04 详情增加 history，沿用材料读取权限 |

- stage 只允许 SCREENING 或 INTERVIEW。按本次进入阶段时间倒序，再按应聘编号倒序。卡片字段为 applicationId、openingId、name、stage、version、appliedDate、enteredAt、canAdvance。查询不附带简历和联系方式。
- 当前 R04 负责人分工须同时具有 OPENING_READ 和 APPLICATION_READ。列表按岗选取时另需 321。协助者可按已获准职位编号查询，必须在 t_application_reader 有与该应聘、当前负责人分工和本人有效分工均匹配的记录。先按授权过滤，再排序、计数和分页。无权或不存在返回 30005，已获权但本列无数据返回空页。
- 详情还需 RESUME_READ。history 按进入时间升序，返回 visitId、stage、previousStage、nextStage、enteredAt、exitedAt、durationSeconds、flowVersion 和可见的 reason。时长按访问时间差取整秒，开放阶段计算至查询时刻，投递补录等待不计入初筛。原因、联系方式及正文仅允许持有 CONTACT 的当前负责人查看。
- 仅本人负责且同一条分工具有 APPLICATION_ADVANCE 时可将初筛推进到面试。targetStage 必须为 INTERVIEW。requestId 长度 1–64，可选原因 1–200 字。先核权再查回执，原请求重试不重复推进。版本过期或同号改内容返回业务错误，两列重新查询。禁止改写经办人、阶段时间、录用和入职状态。
- 一次事务内按版本更新应聘、关闭初筛访问、以同一时间开启面试访问、写回执。淘汰、撤回及恢复保留到 v0.2，不提供删除或虚构拒绝的替代操作。

## T06 线下面试 R1

菜单 350 下分别授权查询 351、排期 352、结果 353。R04 须为本岗当前负责人，同时具备 OPENING_READ、APPLICATION_READ、INTERVIEW_SCHEDULE。R02 只能向公司成员中列入面试官名单的人独立授予 R09，必含 INTERVIEW_RESULT，可附 INTERVIEW_ATTENDANCE，不附档案字段。兼任仍需分开授权。

| POST 路径 | 输入与约束 | 返回 |
| --- | --- | --- |
| /interview/schedule | applicationId、expectedVersion（应聘版本）、interviewerEmployeeId、startLocal、endLocal、zoneId、location（1–120 字）、requestId。当地时间精确到秒，使用 IANA 时区，重叠时刻须传对应 startOffset 或 endOffset，缺失时刻拒绝 | interviewId、participationId、version |
| /interview/queryPage | companyId、pageNum、pageSize，按开始时刻筛选的可选 UTC 边界 from 含、to 不含 | PageResult，按 startsAt 和 ID 升序。返回参面、应聘、职位及面试官编号，起止时刻、时区、当地日期、地点、出席状态、实际时刻、版本及 evaluated、canAttend、canEvaluate。仅获派本人可见 conclusion 和 evaluatedAt |
| /interview/result | participationId、expectedVersion（参面版本）、requestId、operation。ATTENDANCE 传 attendance，PRESENT 需 actualAt，ABSENT 不传时间。EVALUATION 仅传 conclusion（1–1000 字）。互斥字段即使为 null 也拒绝 | 与排期相同 |

每条 INTERVIEW 应聘限一场、一名面试官，允许补录。具备出席授权的安排人或参面人可登记一次，不允许提前登记。仅已出席的获派本人可评价一次。缺席不淘汰，未评价不计零分。按公司、操作者、操作和请求号幂等，撤权后重试仍校验权限。

## T07 录用草稿 R1

菜单 360，列表 361、详情 362、创建 363。首版只开放当前职位负责人的有效 R04 分工，读取要求 OFFER_READ。创建还要求同一分工具备 OPENING_READ、APPLICATION_READ、OFFER_CREATE、SALARY_WRITE。字段 SALARY 独立控制金额读取。R03 仅凭管理权限不能拟稿。

| 接口 | 入参 | 结果 |
| --- | --- | --- |
| POST /offer/create | applicationId、expectedVersion（应聘版本）、seatId、amount（正数文本，最多十位整数两位小数）、currency（三位 ISO 代码）、period（MONTH 或 YEAR）、可选 agreedDate（YYYY-MM-DD）、requestId | 仅 offerId、version、contentVersion。按公司、经办人和请求号去重，重试重新核权，内容不符拒绝 |
| POST /offer/queryPage | companyId、可选 openingId、pageNum、pageSize | 本人当前负责范围的 PageResult，按录用单号降序 |
| GET /offer/detail/{id} | 录用单号 | 与列表行采用同一权限投影 |

返回 offerId、openingId、applicationId、seatId、seatNo、title、departmentName、location、currency、period、可选 agreedDate、version、contentVersion、status（DRAFT）、termsChanged、ruleMatched 和可选 ruleVersion。仅有薪资读权时返回 amount 字符串。约定日不回填名额目标日。

仅允许在 INTERVIEW 阶段手工拟稿，未把出席或评价设为自动录用条件。限同岗空闲名额，可保存多份独立草稿，不改变应聘或名额。每份初始记录和内容版本均为 1。免审预览由隔离环境配置维护人通过 openats.offer.rules 设置公司、部门和版本，缺失或多条匹配均不命中。部门名称、职位或工作地点变化时保留原值，提示复核，预览失效。未开放改稿、确认变更和发放。T08 需重新核对条款、规则、有效发放唯一性与名额占用，不能采用客户端提交的免审结论。

## T08 录用发放 R1

系统确认发放即占用名额，状态进入待回应。该动作不代表线下交付、本人接受或入职。不注册 recordDelivery，不发送通知。T08 在 T07 预览基础上增加发放授权，现有预览规则默认不允许发放。

| 项目 | 约定 |
| --- | --- |
| POST /offer/issue | 仅接受 offerId、expectedVersion（记录版本）、contentVersion（报价版本）、ruleVersion（所见规则版本）、requestId。拒绝夹带任何额外字段，包括空值 |
| 成功回执 | offerId、version、contentVersion、occupationId、issuedAt。按公司、发放人、请求号幂等，同号异参拒绝，重试仍需原有效分工和当前权限 |
| 查询与详情 | 新增 canIssue、occupationId、issuedAt。已发时返回 ISSUED 和原始 ruleVersion、职位及条款，金额仍按当前 SALARY 字段裁剪。另一份草稿若已失去名额或同应聘已发放，不能继续发放 |
| 授权 | 菜单 364、offer:issue，当前职位负责人同一条 R04 分工需 OFFER_READ、OFFER_ISSUE。无需薪资读写权。唯一匹配公司、部门的配置规则须有版本并显式开启 issue-enabled |
| 状态变化 | DRAFT → ISSUED，OPEN → OCCUPIED，INTERVIEW → WAIT_RESPONSE。面试阶段退出时间、待回应进入时间、发放和占用时间一致。看板可查待回应，普通推进接口无权进入该阶段 |

写事务依次核验公司和人员授权、职位、应聘、录用内容、名额和部门条款。仅可用名额允许条件更新。有效占用按席位唯一，同一应聘最多发放一份，候选人跨岗互不阻断。事务失败不留占用和成功回执。超时按原请求核实，冲突刷新详情，不自动改用新版本发放。变更规则须更换版本。T09 核实释放时须引用原占用轮次。

## T09 本人线下答复与到岗 R1

四个 POST 共用 offerId、expectedVersion、contentVersion、occupationId、requestId 和 evidence（1–200 字核验依据）。只接受本动作定义的字段。每次成功记录版本加一，回执仅返回 offerId、version、occupationId。按公司、操作人、动作和请求号去重。核权后同号同内容重放原回执，不以新占用替代旧轮次。

| 路径与菜单 | 专有字段 | 经办要求与结果 |
| --- | --- | --- |
| /offer/respondOffline · 365 | decision 为 ACCEPT 或 REJECT，respondedAt 为 UTC 时刻，不早于发放且不晚于登记 | 当前职位 R04 另有 OFFER_RESPOND。接受与拒绝互斥，保留核验凭据、答复时刻、登记人及登记时刻 |
| /offer/reassign · 366 | responseId、previousAssignmentId、newEmployeeId | R03 有 OFFER_REASSIGN，仅可交接授权范围内仍待释放的一项。新经办人需唯一有效的 R04 读取及释放授权。保留原答复、旧分工和占用 |
| /offer/confirmRelease · 367 | responseId、revoked 必须为 true | 当前事项经办 R04 有 OFFER_RELEASE。核验撤销完成才释放对应占用并恢复 OPEN，保留首次开放日期 |
| /offer/confirmArrival · 368 | onboardingId、actualDate 为 YYYY-MM-DD | 当前职位 R04 另有 OFFER_ARRIVAL。按北京时间核对实际日期在本人接受当日至今天之间。核实后填补原席，保留接受事实 |

R04 各操作需同一分工的 OFFER_READ。菜单权限与业务权限分别验证。R03 的专门入口只见待释放范围，改派后旧经办人失去事项权限，接手人不因交接获得职位或薪资访问权。queryPage 增加可选 workStatus，支持 PENDING_RELEASE、RELEASED、PENDING_ARRIVAL、ARRIVED。列表、详情提供版本、办理状态、responseId、respondedAt、释放责任人和分工编号、onboardingId、plannedDate、actualDate、verifiedAt 及四项操作标志。核验依据不回显。

接受后录用单为 ACCEPTED，应聘进入 PENDING_ARRIVAL，原占用保留。计划日只取约定日，可为空。核实到岗后应聘以 ARRIVED 办结，名额为 FILLED。拒绝后录用单与应聘为 REJECTED，办结应聘但继续占用名额，独立处置释放。无答复、接受后未到岗均不自动释放，由当前经办人线下核实。延期、放弃、撤销和答复纠错留后续版本。

## T10 集成验收补充

沿用 T02 至 T09 R1。五个业务入口加载招聘范围失败后可重新加载。临时读取失败保留详情重试，明确拒绝时清除旧对象并刷新分工。会话、公司或查询代次变更后丢弃旧结果和迟到拒绝。

招聘控制器为每次业务处理生成 X-Audit-Id 响应头，操作日志按 traceId 关联。重试使用原业务 requestId，每次审计标识独立。日志只采集受限数字编号和版本，参数正文为空。正常响应只记结果码，方法权限拒绝、请求绑定失败或异常只记类型。安全过滤器拦截的未认证请求不适用本约定。事务结果仍以各域业务历史为准。
