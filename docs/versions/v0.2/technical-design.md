# OpenATS v0.2 技术详细设计 · 职位与流程

[产品定义 V2.4](../../product/definition.md) · [开发计划](../../product/roadmap.md) · [T13 两轮评审](../../architecture/lifecycle/README.md) · [单人任务](tasks.md) · [验收](acceptance.md)

**状态**　文档终审完成。Q03、Q04 已批准。本稿是技术方案，接口、数据结构和迁移尚未实施。以 1988d4b、[现有 DDL](../../../database/baseline.sql) 和 v0.1 已有 PDF、正文及原件分权为起点。Q01、Q02 等其余未决问题不在此次决定内。仅 P01 内部管理端和虚构数据。

**终审入口**　[九表取舍与跨岗事务](final-review.md) · [面试和 Offer 调用链](compatibility.md) · [逐字段控件与权限](field-components.md)

终审后采用九张增量表方案，按单人任务逐批审查迁移。字段类型和输入规则见字段字典，旧调用点和版本兼容见兼容清单，跨域判断见终审决定。以下说明与分域页组成同一份实施设计。

## 1　设计组成和范围

- [职位、名额、关岗、转荐与更正](opening-transfer.md)规定字段、约束、命令和授权。
- [流程版本、访问、面试重入和暂停](flow.md)规定流程定义、动作、状态与迁移。
- 本页规定跨域契约、读写边界、交互及升级。产品规则以第 10.1～10.3 节为准。v0.1 的“一次应聘一场面试”和“固定初筛到面试”只适用于原基线。

完成一条业务闭环。配置 JD 和保密范围，发布流程，按职位受理，筛选、暂停、回退及再次约面，继续既有录用至到岗。另一条路径完成跨岗受理或误投更正，最后关岗、续办、重开。暂不开放公网发布、同版跨岗共享、通用工作流、任意脚本、在途批量换版、外部催办、Offer 重发及报表中心。单入口暂停只对实际存在的发布生效，v0.2 提供职位整体停收，后续官网和渠道再接各自入口。

## 2　模块和事务

遵循[项目约定](../../../AGENTS.md)、[模块规范](../../architecture/foundation-normalization.md)、[后端](../../ai-rules/backend.md)、[前端](../../ai-rules/web.md)、[访问控制](../../ai-rules/access.md)和[招聘规则](../../ai-rules/recruiting.md)。单个 server/pom.xml、Java 17、Spring Boot、MyBatis、PostgreSQL 16。保留现有包名、全局异常和审计链。跨域只公开 api 里的契约和不可变结果，禁止跨域 Mapper、实体、内部服务或扩大架构例外。

| 所有者 | 负责写入与对外提供的能力 | 依赖限制 |
|---|---|---|
| recruiting | 解析有效分工，核验任职、部门、动作、字段、撤权与移交 | 平台按钮与业务权限分别检查，不凭角色名推断 |
| opening | 职位、JD、接收、冻结和开放轮次。提供受理、在途、可承诺三种判断 | 调用 recruiting；不向 application 查询版本定义 |
| application | 流程定义、应聘、访问、暂停、转荐和纠错关系。提供核实、办理及受限影响清单 | 沿用 opening 与 candidate 的 api，不依赖面试或录用实现 |
| candidate | 新材料写入和读取，按 B 的主体、职位、上传人与用途核实 | 不复制 A 原件号或借原岗授权生成 B 材料 |
| interview、offer | 分别返回本轮预约及评价、草稿与承诺的影响摘要，办理本域写入 | 既有发放和答复仍通过 application 的专用事务契约，不开放看板直接写结果 |
| hiring（拟增无表协调模块） | 绑定流程、新建职位时选版、关岗、跨域核对、更正、涉及下游的暂停及回退 | 只依赖各域 api。单入口单处理器，原路径可保留，禁止原域注入 hiring 造成循环 |

普通单域请求留原模块。跨域写命令由最上层用例开启同库事务，参与写的公开方法要求加入当前事务。拒绝后不得提交半条业务事实。所有参与入口按授权及任职、职位 ID、席位 ID、应聘 ID、后续单据顺序锁定，同类升序。对旧面试、发放、答复、移交入口也要检查顺序。预览不持长锁。网络调用不进入事务。

**绑定与停用竞争**。按公司串行处理流程发布、停用和职位选版。锁定公司配置后按序锁职位，重读绑定和流程状态。旧版已有投递可继续办理，已停用版不能新绑定或恢复收件。新投递先读锁定后的职位引用，再把公司内版号固定到应聘和首访。禁止全局取最大版号作为当前流程。

## 3　数据模型与约束

终审保留的九个新增表按各自生命周期分组。建表数量不作为目标，实施前逐批复核。选择在 t_opening 直接存 flow_revision_id，t_application 与 t_stage_visit 保留公司内 flow_version。定义按整版验证，不拆节点表、连线表或字段配置表。

| 批次 | 候选对象 | 独立保留的理由 |
|---|---|---|
| 职位内容 | t_opening_jd_template、t_opening_jd_revision | 部门复用模板和具体职位已生效内容可分别更新 |
| 开放和名额 | t_opening_period、t_opening_seat_freeze、t_opening_disposition | 同一职位可多次重开，同席多次冻结，关岗后仍有需要跟踪的责任事项 |
| 流程 | t_flow_revision、t_stage_pause | 已发布版本需历史解释，暂停可多次且不改变访问身份 |
| 跨岗 | t_application_case、t_application_case_event | 目标应聘尚未创建时也有事项，决定可多次核实，保留替代与撤销的证据 |

```mermaid
erDiagram
    FLOW_REVISION ||--o{ OPENING : assigned
    FLOW_REVISION ||--o{ APPLICATION : governs
    JD_TEMPLATE o|--o{ JD_REVISION : copied
    OPENING ||--o{ JD_REVISION : publishes
    OPENING ||--|{ OPENING_PERIOD : opens
    OPENING_PERIOD ||--o{ DISPOSITION : tracks
    OPENING ||--|{ SEAT : owns
    SEAT ||--o{ SEAT_FREEZE : limits
    SEAT ||--o{ OCCUPATION : reserves
    OPENING ||--o{ APPLICATION : accepts
    APPLICATION ||--|{ STAGE_VISIT : enters
    STAGE_VISIT ||--o{ STAGE_PAUSE : suspends
    STAGE_VISIT ||--o| INTERVIEW : schedules
    STAGE_VISIT ||--o{ OFFER : originates
    OFFER ||--o| OFFER_ISSUE : issues
    OCCUPATION ||--|| OFFER_ISSUE : supports
    APPLICATION ||--o{ APPLICATION_CASE : originates
    OPENING ||--o{ APPLICATION_CASE : targets
    APPLICATION o|--o{ APPLICATION_CASE : resolves
    APPLICATION_CASE ||--|{ CASE_EVENT : records
```

**不另建表的事实**。停收和恢复由职位根保存当前值，轮次内变更在既有职位回执扩展前后状态、时刻、分工、原因和轮次，作为不可随短期回执清理的业务轨迹。流程版本保存创建、发布、停用的请求定位和决定证据，草稿每次保存需独立回执，建议扩展同域 t_advance_receipt 的对象类型并按命令校验目标列，不能虚构应聘 ID。沿用公司、执行人、请求号唯一键，旧行归入应聘类。应聘类必须有 application_id 和 stage，流程类必须有同公司 flow_revision_id 且应聘和阶段为空，两类互斥，version 表示相应对象办理后的并发版。不能只放宽非空而丢掉条件检查。处置改派沿用职位回执，保留前后责任分工。末席在开放轮次记录首次满足该次满额条件的事实标识、时间与提示状态，条件逆转时保留审计并失效，不依赖消息系统。

**旧表兼容**。t_interview 和 t_offer 均按访问回填；面试每次访问至多一场，Offer 同一访问可有多个草稿。t_interview_receipt.digest_version 区分新旧摘要。v0.2 延续一次应聘至多一次历史发放的约束，不能把 v0.5 重发目标提前用于本版。t_offer.application_version 仍独立校验，暂停恢复不复活旧草稿。t_application_receipt 已有 stage，首次响应与回放均取当时节点。

**约束补全**。公司与版本号、公司与版本主键两组唯一键分别支持应聘和职位引用。访问父键包含公司、应聘、访问号，面试、暂停均需匹配。跨岗事项从来源和目标分别核对候选人及职位，锁定替代链后复查末端。被替代的活动记录关闭当前访问并标记更正终结，已有终态保留历史并排除出有效集合。无当前访问不得重新推进。当前活动访问和未释放占用继续由部分唯一索引保护。列表与总数共用授权过滤，分页按稳定 ID 兜底。冻结、开放、暂停的当前状态按未结束区间查，首版不引入缓存或物化报表。

## 4　接口与权限补充

沿用 [v0.1 接口约定](../v0.1/api-contract.md) 的 ApiResponse、PageResult、CurrentStaff 和统一错误语义。两份分域文档给出具体路由。下列接口补齐编辑、处理与查找入口，均为拟议相对路径。沿用 GET 详情，新增含筛选条件的读操作和命令使用 POST。

| 路径 | 权限与输入 | 输出和约束 |
|---|---|---|
| /opening/create、/opening/bindFlow | 原创建权或 opening:bindFlow，职位、预期版、目标流程引用，创建旧请求默认兼容版 1 | 返回职位版本与实际流程版，已停用或跨公司拒绝 |
| /opening/changePreview | 对应保密、移交或换版动作权，目标值和职位版本 | 失权事项、可继续责任人和不可办原因，敏感明细另核权 |
| /opening/ackFullNotice | opening:close，当前轮次、预期版及满额事实号，明确选择暂不关岗 | 核实仍为本次满额后标为已处理，不改变收件和职位状态。关闭成功也结束提示。旧事实号不能消除新提示 |
| /opening/dispositionPage、/opening/resolveDisposition | 列表入口用 opening:query 并复核关岗、获派续办或改派权限及分工。结案另需 opening:resolveDisposition、轮次、事项、预期版及证据 | 仅列有权记录。结束处置须重查下游已结事实，不能替代实际办理 |
| /application/casePage、/application/caseDetail | application:caseRead，来源或目标范围、事项号、状态和分页 | 按办理侧返回可见摘要，不返另一岗私评或重复命中详情 |
| /application/actionPreview | 与目标动作同权，应聘版、访问、动作及目标 | 需要处置的面试、评价、拟稿与承诺，提交重新读取，避免旧页越过限制 |

**授权链**。菜单动作、招聘分工动作和资源条件分别列入矩阵。新增能力默认不授予。R02 配置动作通过独立核准集合检查，旧 grants 不能直接用于此权限。一次办理必须有一条完整有效分工。同一人跨岗更正需分别满足两端全部要求。检查现有 [RecruitingGrantDTO](../../../server/src/main/java/org/openats/modules/recruiting/dto/RecruitingGrantDTO.java) 的 18 项上限、配置白名单、角色限制、actions 长度与授权弹窗。候选方案仍用受控动作码集合，扩展存储容量，去重、拒未知值，禁止从旧推进权推导恢复、关岗或纠错权。分工失效时旧请求重放也先拒绝。

**命令顺序**。服务端确定主体和公司，按授权范围查请求键，核对规范化业务输入摘要。相同请求同参数返回原次最小可见结果，异参冲突。新请求再核对 expectedVersion、visitId、pauseId、开放轮次及预览。预览凭据按办理人和操作绑定，过期或内容改变重新预览。短期凭据失效不改变已经成功提交的业务请求身份。提交同时写业务、回执和必要审计，失败后不新增成功事实。旧版调用仍按原请求键和摘要重放。权限拒绝统一 NO_PERMISSION，业务冲突沿用 PARAM_ERROR 并提示刷新，技术异常使用原统一处理。日志不得含正文、证据内容、薪资或可直接读取文件的链接。

**避免无入口的决定**。既有看板提供暂停中、复核日已到、待改派的受限筛选。待核实转荐和纠错由事项列表办理，按待核实、已受理、已拒绝、已撤销、已过期区分，错录另有已更正结果。仅待核实可作首次决定。过期必须有明确期限依据，不以等待时间推定拒绝。满额提示在职位列表和详情展示，关闭或条件失效后退出待处理。v0.2 不建消息队列、不假造已有催办，先保留区间和复核日，v0.4 接入实际提醒。

## 5　管理端与字段组件

沿用 [职位 API](../../../web/src/api/opening/opening-api.ts)、[应聘 API](../../../web/src/api/application/application-api.ts)、[看板类型](../../../web/src/types/application/application-types.ts) 和现有 Vue 3、严格 TypeScript、Ant Design Vue、Less。保留既有 ID 类型，超过前端安全整数范围前必须采用明确的字符串契约并联验证，禁止隐式截断。阶段从固定联合类型扩展为稳定键、显示名、能力和允许动作。数据来自当前职位及版本，禁止从中文标签判断能否办理。

| 页面 | 组件及数据来源 | 交互约束 |
|---|---|---|
| 职位列表与详情 | 部门树选、负责人远程单选、收件状态单选、保密标记、逐席表格和开放时间线 | 可承诺数与已到岗数分列。冻结和停收分别操作，零可用显示原因。筛选区自然换行，表头不得遮挡控件 |
| JD 和流程 | 模板与版号单选，职责和要求用受限 Markdown 编辑与预览，阶段排序列表、边表格和原因选项 | 已发布只读，改版先复制。发布错误定位节点，绑定前显示影响范围。无需拖拽画布 |
| 看板及办理 | 不同版本分组，访问历史时间线，原因单选加说明，复核日期选择，授权责任人单选 | 只有允许的动作出现，暂停保留列位。撤权或切换公司清空缓存和旧弹窗，冲突刷新不自动重交 |
| 转荐与更正 | 类型单选、授权目标搜索、意向时间和精度、证据引用、既有目标关联或新材料录入 | B 单独取得合规材料，原件 PDF 或正文至少一项。预览受影响期间和未决对象，禁止展示无权岗资料 |
| 关闭和重开 | 按事项逐行选处置及续办人，冲突显式列出，确认后展示开放轮次 | 不批量默认办结，旧预览失效后重新核对。变更权限或页面刷新后服务端复查 |

## 6　升级、运行和交付边界

[数据库规范](../../../database/README.md)规定已有库不用 baseline.sql。后续结构方案另行确认后仅在开发分支和隔离虚构测试库执行。先记录逐公司基线、权限集合与孤儿，再扩展兼容字段、回填和比较，最后收紧约束并切换读写。旧职位首轮取 opened_at，初始保密按旧可见行为，缺 JD 留空；旧投递固定公司流程 1，旧访问和面试按可验证事实绑定。无法唯一映射时停止该批。旧库零可用曾挡住代录，升级前列出这些职位由负责人明确接收状态，未裁定的保留原限制，不能自动放开收件。

无新语义前可退兼容读写。首次出现新阶段、暂停、保密限制、跨岗替代、同一应聘多场或新开放轮次后，旧版不能保证数据与权限，禁止直接降级。停止新办理、保留受限读取，按映射和审计向前修复。备份恢复仅用于隔离演练。最终按[验证规范](../../ai-rules/verification.md)记录证据。当前没有代码、DDL、环境或部署变更。
