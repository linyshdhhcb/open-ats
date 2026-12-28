# v0.2 字段、表单和操作对照

[总体设计](technical-design.md) · [职位与跨岗](opening-transfer.md) · [流程](flow.md) · [既有字段](../v0.1/field-component-matrix.md) · [前端规范](../../ai-rules/web.md)

范围为九张候选新表、旧表增量、受控 JSON 子项和仅供交互的参数。本页列名作为 v0.2 字段命名基准，类型与长度为待实施约束，未执行迁移。旧表已存在且语义未变化的列沿用原矩阵。每个字段按**业务操作者实际能做的动作**确定控件。相同控制策略的列在同一行列举，未注明可填的一律不接受客户端直接赋值。

## 1　读写约定

| 标记 | 谁能操作 | 页面处理 |
|---|---|---|
| 配置 | R02 获对应模板、流程编辑或发布权，并在公司与部门授权内 | 草稿可编辑，已发布内容只读；复制另起新版本，停用另核权 |
| 职位 | 本岗有完整分工及对应职位操作权的人员 | 保密另核本人负责或明确获派及保密权限。管理端按钮不能替代后端对象授权 |
| 办理 | 获派且具有本次动作权和字段权的人员 | 按当前访问、暂停、承诺与关岗处置决定可办动作。分工移交后重新核验 |
| 两侧 | 转荐由各端在本端分步办理，更正由具备两端完整权限和改计权者确认 | 仅开放获准的交接内容。另一侧应聘存在性、原件、评价及处置细节均单独核权 |
| 只读 | 同一行所属页面的获权读取者 | 服务端提供标签或摘要；敏感字段不下发给无权人。技术标识仅在有权操作或定位时随响应返回 |
| 内部 | 服务端生成、推导或从已验证上下文取得 | 无输入控件，不在通用表格、筛选、导出和调试提示中透出；隐藏域也不能用来证明权限 |

贯穿各表的约定如下。类型后的 **?** 表示条件可空，其余新记录必填。历史缺失不臆造，保留未知标识或隔离。ID 采用 bigint 并核对现有序列化精度，界面显示授权标签，禁止自由填写内部编号。版号为正整数。时点采用 timestamptz，显示当地日期、时间和时区；业务日 date 不做 UTC 日界转换。限定文字先去外围空白再校验，服务端重复执行。实际非空、外键和条件检查须随迁移方案一起复核。

| 共用列（下文指明适用表） | 类型与来源 | 组件与权限 |
|---|---|---|
| company_id | bigint，以下九表均有，同公司复合归属 | 内部。公司选择器仅切换上下文，不直接改已有对象归属 |
| created_by、created_assignment_id、created_at | bigint、bigint、timestamptz，新建时从会话和实际分工取值 | 只读。授权详情显示创建人和时间，分工号内部保留；事件表用执行人和登记时间替代 |
| version | bigint，修改命令乐观版 | 内部。响应保留预期版，冲突刷新，由经办人重新确认，不显示数值输入框 |
| request_id、content_digest | varchar(64)、char(64)，一次逻辑命令与其标准化输入摘要 | 内部。相同操作重试沿用请求号，修改输入后重新提交，摘要由服务端计算 |

## 2　职位内容与开闭

### t_opening_jd_template

使用公司和创建三列及请求号、摘要。每次保存新修订，停用也留新修订并保留原内容。公司、模板号、修订号唯一，只有当前可用版本能新套用。并发修改核对原修订号。模板内将正文细分为职责、要求，与职位快照同构，避免把富文本拆分结果当结构化数据。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| template_id | bigint，同一模板各次修订共用 | 配置。新建自动分配，套用时按名称远程单选，附部门与版号 |
| revision_no | integer，公司内每模板递增 | 只读。历史版列表单选对比，历史内容不能原地保存 |
| department_id | bigint?，空表示显式选择公司范围 | 配置。部门树单选，获公司级权限才出现“全公司”，清空不自动扩权 |
| name | varchar(100)，必填 | 配置。单行文本，显示剩余长度和同名范围 |
| body_format | varchar(8)，PLAIN 或 MARKDOWN | 配置。单选，切换保留源文并提示预览差异 |
| responsibilities | text，非空 | 配置。职责多行正文，Markdown 模式提供工具栏、源文和预览 |
| requirements | text，非空 | 配置。任职要求独立编辑与预览，不与职责混写 |
| status | varchar(16)，启用或停用 | 配置。状态标签和独立停用确认，显示影响范围；不追改旧职位 |

### t_opening_jd_revision

使用公司和创建三列。公司、职位、修订号唯一，新生效内容追加，历史不可覆盖。请求幂等走职位回执。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| opening_id | bigint，当前职位 | 只读。详情标题，套用模板不改变岗位 |
| revision_no | integer，按职位递增 | 只读。时间线和两版差异对照 |
| template_id、template_revision_no | bigint?、integer?，同时有值或同时为空 | 职位。模板单选连带精确版，手写无需伪造模板。替换已编辑正文前先预览差异 |
| body_format | varchar(8)，同模板 | 职位。单选及切换预览，发布锁定 |
| responsibilities | text，非空 | 职位。职责编辑和只读预览；保密内容禁止反向另存公共模板 |
| requirements | text，非空 | 职位。要求编辑和预览。无权限时连历史版差异也不返回 |
| effective_at | timestamptz，本次生效时刻 | 只读。发布成功后按版本展示，不提前引入预约发布 |

### t_opening_period

公司和创建三列。开放和重新开放分别新增，停收不会另开轮次。同岗同时最多一个未结束轮次。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| period_id | bigint，主键 | 内部。用于轮次绑定及预览校验 |
| opening_id | bigint，同公司 | 只读。职位标题 |
| period_no | integer，同岗递增 | 只读。开放历史按第几轮展示，可筛选 |
| opened_at、closed_at | timestamptz、timestamptz?，结束不早于开始 | 只读。首轮保留旧开放日，关闭后显示完整时间段 |
| open_reason | varchar(200)?，重开必填 | 职位。重开原因多行输入，提交前复核可用席和有效配置 |
| close_reason | varchar(200)?，关闭必填 | 职位。关岗确认页多行输入，不能仅切开关 |
| owner_assignment_id | bigint，开放时负责人分工 | 职位。授权责任人单选，留当时快照；交接后原轮次仍显示当时归属 |
| closed_by、closed_assignment_id | bigint?，关闭时成对写入 | 只读。经办人标签，分工号内部使用 |
| full_fact_id | bigint?，当前触发满额的到岗事实号 | 内部。按公司、职位、轮次及事实去重；数据对账导致状态变化须保留变化依据 |
| full_notified_at | timestamptz?，生成提示时写入 | 只读。显示核实后产生提示的时间，与实际到岗日期分列 |
| full_notice_status | varchar(16)，无、待处理、已处理、失效 | 只读。满额提示条，有关闭权时显示“关岗预览”。条件失效撤下，不自动关岗或重开 |

### t_opening_seat_freeze

公司和创建三列。每席最多一条开放冻结。冻结与解冻都带目标席位版本。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| freeze_id | bigint，主键 | 内部。只允许对本次冻结确认解冻 |
| opening_id、seat_id | bigint，同公司同岗席位 | 职位。席位表行操作，确认框只读席号、承诺状态及冻结影响 |
| started_at、ended_at | timestamptz、timestamptz?，冻结与解除时取值 | 只读。冻结状态标签和区间历史，不能输入未来时间倒改容量 |
| freeze_reason | varchar(200)，非空 | 职位。多行输入，显示“既有承诺继续办理” |
| unfreeze_reason | varchar(200)?，解冻时必填 | 职位。独立确认与多行说明，不能覆盖原冻结原因 |
| ended_by、ended_assignment_id | bigint?，解除同时记录 | 只读。解除人标签，分工内部保留 |

### t_opening_disposition

公司、创建三列和 version。轮次、对象类型、对象号组合唯一，结案依赖下游真实结果。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| disposition_id | bigint，主键 | 内部。续办及结案时回传 |
| period_id | bigint，所属开放轮次 | 只读。对应职位及开放轮次 |
| object_type | varchar(32)，受控事项类别 | 只读。按面试、应聘、录用等分类并可筛选 |
| object_id | bigint，来源域核验 | 只读。授权时提供业务标题与深链，不能按编号任意跳转 |
| object_version | bigint?，来源对象并发版 | 内部。缺版本时使用状态摘要，不允许两个校验依据都缺失 |
| object_digest | char(64)?，无并发版时必填 | 内部。清单数量相同但对象变化也要求重做预览 |
| decision | varchar(24)，办结、已转荐或授权续办 | 职位。逐行单选，禁用不可办理选项，不预选全部完成 |
| handler_assignment_id | bigint?，未结必填 | 职位。按事项权限过滤的责任人单选，提交时核验有效分工 |
| status | varchar(16)，待续办或已结 | 只读。标签和筛选，点击“办理”进入获权动作 |
| case_id | bigint?，以转荐处置时必填 | 职位。选择已核实成功事项，只显示可见目标信息。原岗其他未结义务另行处置 |
| resolution_ref | varchar(120)?，办结必填 | 办理。获准的处置依据选择或凭据短号录入，回查来源结果；不上传通用附件 |
| resolved_at、resolved_by、resolved_assignment_id | timestamptz?、bigint?、bigint?，办结同时写入 | 只读。结案时间和经办人，分工内部核对 |

## 3　流程与暂停

### t_flow_revision

公司、创建三列和 version。管理端配置动作限当前获准的 R02，部署授权 configActions 初始为空，不能从普通岗位分工勾选获得。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| flow_revision_id | bigint，主键 | 内部。选版依据，职位端选择特定已发布版本 |
| flow_key | varchar(64)，公司内模板谱系稳定键 | 配置。新建分配，复制修订保留，用户从模板名称单选 |
| flow_version | integer，公司内唯一，初始兼容版为 1 | 只读。版本选择器以标题、版号、状态区分，不用“最新”代替实际版 |
| name | varchar(100)，非空 | 配置。名称输入，列表支持筛选 |
| status | varchar(16)，草稿、已发布、停用 | 只读。标签和独立发布、停用确认。正在接收的职位须先换版 |
| definition | jsonb，受控结构，详见下表 | 配置。结构化编辑、发布校验、冻结快照，禁止直接提交任意表达式 |
| published_by、published_assignment_id、published_at | bigint?、bigint?、timestamptz?，发布写入 | 只读。显示发布人和时刻；停用后仍可回查 |
| retired_by、retired_assignment_id、retired_at | bigint?、bigint?、timestamptz?，停用写入 | 只读。停用记录可追踪，配置改版不影响旧应聘 |

**definition 内层契约**。以下均属配置范围，业务经办只看获准流程标签和可走路径。nodes、edges、reasons 为数组，缺少必需项、存在未知属性或跨版引用时定位到行和字段。

| 路径 | 类型与约束 | 编辑与反馈 |
|---|---|---|
| schemaVersion | 正整数，受支持格式版 | 内部生成。暂不支持的版本不允许保存 |
| nodes[].key | 字符串，至多 24，版内唯一 | 新节点自动给键，显示只读短码。改名沿用，改变业务含义须另建 |
| nodes[].label | 非空短文本 | 单行输入，同名时展示稳定键帮助区分 |
| nodes[].order | 整数，版内唯一 | 上移、下移与排序序号，键盘可操作 |
| nodes[].capabilities | 枚举数组，去重 | 复选组。普通办理、可约面、可拟稿和发放按合法组合选择，系统录用节点能力锁定 |
| nodes[].metricKey | 统计映射代码 | 标准映射单选，显示漏斗归组预览 |
| nodes[].start | 布尔，仅一个起点 | 整表共用一组起点单选 |
| nodes[].terminal | 布尔，终态不得具有普通出边 | 成对选项，系统终态只读，激活走专门办理 |
| edges[].from、edges[].to | 字符串，仅本版节点键 | 来源与目标两列单选，禁止悬空。删节点先列受影响连线 |
| edges[].action | 受控动作码，同源同动作同目标唯一 | 单选，拒绝以普通推进替代发放或答复 |
| edges[].permission | 受控授权码 | 根据动作自动带出许可范围，限定白名单单选，不授予实际分工 |
| edges[].roles | 可用角色代码数组 | 复选组，收窄可用角色，不允许放宽既有动作范围 |
| edges[].conditions | 受控条件代码数组 | 多选条件，说明前置事实，无可执行脚本输入 |
| edges[].reasonRequired | 布尔 | 必填与可选单选，强制原因的动作只读 |
| edges[].reasonCodes | 原因代码数组，必填场景不得为空 | 多选本版原因，删除已引用原因时提示具体边 |
| reasons[].code | 稳定短码，版内唯一 | 新建自动生成，既有值锁定 |
| reasons[].label | 非空短文本 | 单行输入，办理页面显示单选标签 |
| reasons[].needsNote | 布尔 | 复选“另填说明”，选择对应原因后显示必填多行说明 |

### t_stage_pause

使用公司和创建三列，创建人即发起人，created_at 为登记时刻。每条应聘最多一条未解除人工暂停。旧数据重叠区间只在统计计算时取并集。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| pause_id | bigint，主键 | 内部。仅本次暂停可解，旧重试不影响新暂停 |
| application_id、visit_id | bigint，所属当前访问 | 只读。显示职位、应聘和访问轮次，暂停不产生新阶段 |
| started_at、ended_at | timestamptz、timestamptz?，左闭右开 | 只读。时间线显示起止、净耗时和进行中状态 |
| reason_code | varchar(32)，当前版允许原因 | 办理。单选，若要求说明则展开下一项 |
| reason_note | varchar(200)?，按原因要求 | 办理。多行输入，不收集联系方式、薪资和简历内容 |
| resume_condition | varchar(200)，非空 | 办理。恢复条件多行输入，恢复时回显原条件供核对 |
| review_date | date，复核日 | 办理。日期选择。到期只进入待复核，不自动恢复 |
| handler_assignment_id | bigint，当前获权跟进分工 | 办理。授权人员单选，失效时转待改派，移交不覆盖原发起人 |
| dispositions | jsonb 数组，可空集合 | 办理。仅列已核准事项，来源失败不得当成空清单 |
| dispositions[].type、dispositions[].id | 分类枚举、业务 ID | 只读。逐行类别和受限业务摘要，无权时只显示阻断信息 |
| dispositions[].version、dispositions[].digest | 版本或摘要，至少其一 | 内部。提交前重新核对来源结果 |
| dispositions[].decision | 受控处置码 | 办理。逐行单选，无实际取消能力时不能选择“已取消” |
| dispositions[].handlerAssignmentId | 分工 ID，未结必填 | 办理。按任务过滤，责任人单选 |
| end_kind | varchar(24)?，恢复或终结截断 | 只读。按动作生成，终态自动结束时区分处理 |
| end_evidence_ref | varchar(120)?，办理恢复时必填 | 办理。选择获准证据或填写依据编号，截断关联终结事实 |
| ended_by、ended_assignment_id、end_recorded_at | bigint?、bigint?、timestamptz?，结束时同时写入 | 只读。结束人及登记时间，对外不返分工号 |

## 4　转荐与更正

### t_application_case

公司、创建三列和 version。目标岗意向必须有独立证据。登记待核实时可缺目标材料；受理时重新验证。不能用永久的人岗唯一索引覆盖真实再投。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| case_id | bigint，主键 | 内部。按事项查询或重试 |
| case_type | varchar(16)，TRANSFER 或 CORRECTION | 两侧。分别从转荐或错岗更正入口进入，创建后锁定，说明计数差异 |
| source_application_id | bigint，原应聘 | 只读。来源页面带入，目标侧仅看获准交接摘要 |
| target_opening_id | bigint，同公司不同职位 | 两侧。授权搜索单选，校验有效接收。清空或换岗即作废旧预览与材料选择 |
| target_application_id | bigint?，受理时绑定同人同岗 | 两侧。核实同次提交后单选已有或独立受理，未有权限不提示重复命中 |
| status | varchar(24)，待核实、拒绝、撤销、过期、已受理或已更正 | 只读。标签和相应动作按钮。过期须有依据 |
| source_system | varchar(32)?，受信来源编码 | 内部。区分系统连接与人工代录，不能直接作为获客归因 |
| submission_key | varchar(128)?，可靠来源编号，和来源系统配对 | 只读。受限摘要。无可靠键则人工核对，不能按姓名去重 |
| intent_scope | varchar(32)?，目标岗办理用途 | 两侧。受限用途单选，确认时必填，不包含长期储备与原件共享 |
| intent_date | date?，确认时必填 | 两侧。日期选择。错录须有真实原意向日期证据 |
| precision | varchar(12)?，DATE 或 INSTANT | 两侧。单选“仅日期”或“准确时间”，不可将未知时间改成零点 |
| intent_at | timestamptz?，准确时间时必填 | 两侧。日期时间选择和时区确认，切回仅日期清除具体时刻 |
| intent_evidence_ref | varchar(120)?，核实必填 | 两侧。授权依据选择或短号输入，本字段不承载简历原件和公开 URL |
| expires_at | timestamptz?，有明确期限时可用 | 两侧。仅凭获准意向期限填写，用日期时间选择，未填写不擅设过期 |
| verified_by、verified_assignment_id、verified_at | bigint?、bigint?、timestamptz?，核验时同写 | 只读。核验人和登记时刻，不能代选核验人 |
| correction_reason | varchar(200)?，更正必填 | 两侧。受限多行说明，展示预计改计期间和原始申请证据 |
| decided_by、decided_assignment_id、effective_at | bigint?、bigint?、timestamptz?，生效时同写 | 只读。展示决定人和生效时刻，实际登记时间另留事件 |

### t_application_case_event

公司、请求号和摘要，按事项和决定版本唯一。创建、核验、决定都追加事件，覆盖后无法说明原始时点。回执唯一范围为公司、执行人、命令和请求号。

| 字段 | 类型与约束 | 组件与权限 |
|---|---|---|
| event_id、case_id | bigint，事件主键及事项引用 | 内部。详情时间线按决定版本呈现 |
| decision_version | bigint，事项内递增 | 只读。显示更正次序，重试不重复决定 |
| command、decision | varchar(32)，受控入口及决定结果 | 两侧。通过办理按钮触发，弹窗确认后执行业务命令，不能任意改终态 |
| actor_id、assignment_id | bigint，实际执行主体和分工 | 只读。获权时显示办理人 |
| source_version、target_opening_version、target_version | bigint、bigint、bigint?，来源应聘、目标职位及既有目标应聘版本 | 内部。任一项变化先重新预览 |
| evidence_ref | varchar(120)?，涉及核验或更正时必填 | 两侧。受控凭据选择，历史引用不可被新决定覆盖 |
| disposition_result | jsonb 数组 | 只读。逐项展示获权的已核实处置，沿用暂停清单的 type、id、version、digest、decision、handlerAssignmentId；另带 evidenceRef 短号，按项核权 |
| occurred_at、recorded_at | timestamptz，真实决定和登记时刻 | 只读。与原申请日分列，回算依据不混用 |
| result_application_id | bigint?，决定对应目标应聘 | 内部。只对获权人提供结果入口；关联已有应聘不产生新计数 |

## 5　旧表的新增及变化字段

以下行用“表名.字段”定位。旧值不得因组件默认值无意扩大权限或覆盖空值。

| 字段 | 类型与约束 | 组件、权限与交互 |
|---|---|---|
| t_recruiting_assignment.actions | text，沿用白名单和去重，扩展新动作 | 获授权管理者。按业务分组复选，新增项默认不选，前后端同步调整条数限制。部署配置 configActions 属于核准配置，缺省空，无管理端编辑器 |
| t_opening.confidential | boolean | 职位。普通与保密单选，提交前预览失权和需交接的未结项，不能列表即时切换 |
| t_opening.jd_revision_no | integer?，同岗当前修订 | 只读。打开当前版，旧岗空显示“未维护”，新修订生效后更新 |
| t_opening.flow_revision_id | bigint，同公司已发布版 | 职位。版本单选，显示仅影响新应聘，原在途不变 |
| t_opening.intake_status | varchar(16)，ACCEPTING、STOPPED、CLOSED | 只读。标签及独立停收、恢复、关闭、重开动作；零可承诺不直接改状态 |
| t_opening_seat.version | bigint，席位并发版 | 内部。冻结、解冻、占用、释放和到岗重新核验 |
| t_opening_receipt.command | varchar(48)，扩大白名单 | 内部。由服务端动作映射，不受前端自由传值 |
| t_opening_receipt.period_id、assignment_id | bigint?，新轮次操作需轮次号，新写入留分工 | 内部。旧记录无证据不补造 |
| t_opening_receipt.before_status、after_status | varchar(16)?，停收、恢复、关闭、重开记录 | 只读。状态时间线按既有 completed_at 展示，不随短期回执清理 |
| t_opening_receipt.reason | varchar(200)?，要求理由时必填 | 职位。状态变更弹窗内多行文本，不能写入材料正文 |
| t_opening_receipt.previous_handler_assignment_id、next_handler_assignment_id | bigint?，未结处置改派时成对保存，同公司受权分工 | 职位。原经办人只读，接任人使用原域资格过滤后的单选。提交后仅在有权历史中显示，客户端不得改写前任 |
| t_opening_receipt.result_type、result_id、result_version | varchar(32)?、bigint?、bigint?，定位本次结果 | 内部。重新核权后最小回放；历史结果不覆盖当前页面状态 |
| t_application.stage、flow_version | varchar(24)、integer，动态阶段及本人受理版 | 只读。按版号分组和节点标签展现，允许动作由能力决定，旧看板不得暗转初筛 |
| t_application.terminal_at、terminal_recorded_at | timestamptz?，当前终结业务时刻及登记时刻 | 只读。淘汰、撤回和录用事实分别呈现。激活后保留原访问上的事实 |
| t_application.terminal_reason_code | varchar(32)?，终结类别相符 | 办理。淘汰原因单选，录用结果由对应事实生成，不给手填入口 |
| t_stage_visit.exit_assignment_id、exit_action | bigint?、varchar(32)?，退出时同记 | 只读。访问时间线显示授权动作，不显示内部授权号 |
| t_stage_visit.reason_code、reason | varchar(32)?、既有 varchar(200)? | 办理。本版原因单选，联动说明多行文本，受限历史按权展现 |
| t_stage_visit.exit_recorded_at | timestamptz?，退出登记时间 | 只读。与已存在的 entered_at、exited_at、recorded_at 分列 |
| t_stage_visit.exit_reason | varchar(200)? | 原访问退出说明。受限多行文本，保留承诺时不退出，不采集该项 |
| t_advance_receipt.evidence_ref | varchar(120)? | 激活、本人撤回必填本人意向依据编号，单行文本。历史无凭证不推断 |
| t_advance_receipt.verified_at | timestamptz? | 激活、本人撤回必填北京时间，精确到秒，不晚于登记时刻 |
| t_stage_visit.reactivated_from_visit_id | bigint?，同一应聘上次终结访问 | 内部。激活预览显示原淘汰事实，恢复暂停不填 |
| t_interview.visit_id | bigint，同应聘面试访问，一访问至多一场 | 只读。约面弹窗带入当前访问，历史面评归原轮次 |
| t_offer.visit_id | bigint，绑定原可拟稿访问 | 只读。拟稿带入原访问及应聘版本，退回重入后旧稿显示失效，不允许改绑 |
| t_interview_receipt.digest_version | integer，旧摘要和新版请求分开 | 内部。旧重试不得触发当前轮预约 |
| t_advance_receipt.command、digest_version | varchar(48)、integer，命令与摘要版 | 内部。保留旧请求定位，不跨命令复用同号 |
| t_advance_receipt.object_type、flow_revision_id | varchar(16)、bigint?，流程配置类绑定流程 | 内部。与应聘类互斥，配置不得虚构应聘号 |
| t_advance_receipt.application_id、stage、version | bigint?、varchar(24)?、bigint，应聘类前两项必填，流程类前两项为空 | 内部。version 指对应对象写后版本，避免混同流程业务版 |
| t_advance_receipt.source_visit_id、result_visit_id、pause_id | bigint?，依据命令存原访问、结果访问及本次暂停 | 内部。旧回执重放不重开访问、不解除新暂停 |
| t_advance_receipt.target_stage、reason_code | varchar(24)?、varchar(32)?，有目标或原因时存 | 办理。合法边单选，原因按当前动作单选；回执本身不可编辑 |

## 6　不落新业务列的交互和回归

- **跨岗目标**。caseTargets 远程单选仅显示有权选择的职位，不能自由输入职位号。换目标立即清空此前的核验结果、已选目标申请、预览及材料。B 端先选办理方式，再展示对应字段。没有原始证据时仅保留待核实，不能自动推定误投。
- **证据引用**。v0.2 无统一证据库时采用受限短号输入或从已授权业务单据中选择引用，不要求不存在的上传服务。只展示脱敏短号，不接受任意外部链接、文件路径或原文替代证明。
- **满额与处置**。按轮次显示触发时间和当前提示，确认关岗或继续办理时由服务端核对事实号和状态，不允许直接编辑布尔值。原事项处置先显示可操作范围，改派、结案分开确认。

- **请求身份**。requestId 每次新命令生成，断线重试沿用。expectedVersion、flowVersion、visitId、pauseId、periodId、seatVersion、预览凭据和范围摘要由当前获权响应提供，非可编辑字段。预约和拟稿也带流程版、本次访问和应聘并发版。旧页收到冲突后保留允许保留的普通表单输入，重新预览，禁止自动重交。撤权、切换公司、切换事项须清空原正文、材料、授权选项和预览，迟到响应不再写回。
- **原件和正文**。B 独立代录沿用受限 PDF 上传，单份 10 MiB，未绑定 24 小时，绑定随简历保留。B 按来源候选人受控引用提交，身份不匹配则整体失败，不额外建人。原件和正文至少一项，支持并存。正文 PLAIN 和 MARKDOWN 单选。预览和下载分权，禁止通用 URL 输入。目标通过关联同次已有应聘时隐藏并清空新材料选择，未绑定上传继续按原策略处理。
- **组件复用**。沿用 [部门树选择](../../../web/src/components/organization/department-tree-select.vue)、[人员选择](../../../web/src/views/recruiting/components/staff-picker.vue)、[Markdown 受限预览](../../../web/src/views/candidate/components/resume-markdown.vue)交互。人员编号不能直接充当分工号，多任职时显式选择授权分工。预览仅渲染允许的文本子集，不执行 HTML 或远程加载。沿用 Vue 3、Ant Design Vue、@ant-design/icons-vue 和 Less。
- **表格和计数**。在[职位页](../../../web/src/views/opening/components/opening-workspace.vue)按有效席互斥显示空闲、待答复、待入职、待释放或异常、已到岗，另标冻结和可承诺。满额提示需有效数大于零且无矛盾。看板区分访问次数和应聘人数。影响预览显示已授权期间的原数、修订数及差值，无权时只返回待核实提示。日期精度不足不推算时长。
- **验收**。在 [A01～A44](acceptance.md) 对应动作逐项检查必填、条件空、只读伪造、未授权搜索及字段、旧回执、撤权与历史版。A29、A44 增测宽度 1280、768、375 像素和 125% 缩放。筛选区换行后表格不覆盖输入，弹窗确认按钮可滚达，Tab 焦点顺序一致，错误定位第一处无效字段。纯图标按钮有文字替代，权限差异和状态不能只靠颜色。本页为设计，未执行测试。
