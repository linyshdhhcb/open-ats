# T12 · 字段与前端组件映射矩阵

T12 首批实施版（原评审基线 eb98055），依据 [PostgreSQL 基线](../../../database/baseline.sql) 静态核对。51 张表共 473 列，其中招聘 29 表 275 列，平台 22 表 198 列。先列招聘，再列平台。按表名检索即可定位。类型、可空性和默认值来自现有 DDL，最右列是建议的交互与数据来源，不代表当前页面已实现。平台部分只界定字段用途，不新增管理入口。

数据库非空不等于表单必填。系统生成、关系带入、服务端默认和历史快照均不得直接绑定整行提交。每个命令只提交允许字段。无权字段从响应和表单模型移除，撤权清除缓存。系统时间按约定时区显示，平台无时区时间戳不擅自当成 UTC。关系选择器提交 ID，展示人可辨认的名称和必要的消歧信息。

[业务模型评审](data-model-review.md) · [页面组件规范](ui-component-spec.md) · [任务与验收](optimization-tasks.md)

## 扩展需求与原评审建议（实施情况见任务清单）

| 用途 | 建议承载位置 | 交互与边界 |
| --- | --- | --- |
| 简历原件 | 简历版本与私有文件的关联记录 | 单文件上传、替换前确认、预览与下载。URL 由获权请求产生，不作为候选人长期字段 |
| 补充材料 | 同版文件关联，区分用途和顺序 | 多附件列表，独立移除草稿，不改已提交版本 |
| 在线简历 | 正文配合格式标识 | 纯文本兼容、Markdown 编辑与安全预览。仅附件模式依赖非空约束调整 |
| 联系方式 | 现有档案与简历快照 | 电话或邮箱至少一项。附件不能绕过联系方式权限 |
| 结构化经历 | 待定的版本子记录 | 工作与教育分段增删，日期范围校验，不强制 HR 重录附件全文 |
| 职位说明 | 职位描述及必要的历史快照 | 职责、任职要求分区编辑，切勿挤入职位名称 |
| 核验凭据 | 继续使用业务引用 | 如增加文件另行确认访问、保留与删除规则，不与简历共享授权 |

## 招聘业务字段

### t_recruiting_company（5）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | 自增 | 初始化生成，后续在授权公司列表选择 |
| `approval_ref` | varchar(64) | 否 | — | 核准记录选择或受控引用输入，校验公司与获权人 |
| `company_name` | varchar(100) | 否 | — | 初始化核准名称，后续只读 |
| `created_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `created_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |

### t_recruiting_department（2）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `department_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |

### t_recruiting_member（3）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `employee_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `department_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |

### t_recruiting_assignment（14）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `assignment_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `employee_id` | bigint | 否 | — | 限定资格的人员单选，显示姓名与部门，提交时复核 |
| `role_code` | varchar(3) | 否 | — | 角色单选，联动动作与字段权限 |
| `department_id` | bigint | 是 | — | 全公司／限定部门单选，后者选部门树 |
| `actions` | varchar(320) | 否 | — | 按角色分组多选，仅显示可授范围，撤权重算 |
| `fields` | varchar(100) | 否 | — | 按角色分组多选，仅显示可授范围，撤权重算 |
| `valid_until` | timestamptz | 是 | — | 可空日期时间选择，标明时区和失效边界 |
| `version` | bigint | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |
| `granted_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `granted_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `revoked_at` | timestamptz | 是 | — | 系统时间只读，明确时区，空值不补当前时间 |
| `revoked_by` | bigint | 是 | — | 操作人由服务记录，按权限显示姓名 |
| `reason` | varchar(200) | 是 | — | 操作弹窗多行理由，保留历史，不采集无关隐私 |

### t_recruiting_receipt（8）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `actor_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `command` | varchar(32) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `request_id` | varchar(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `content_digest` | char(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `assignment_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `version` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `completed_at` | timestamptz | 否 | statement_timestamp() | 操作回执，内部关联，重放重新鉴权，不设编辑项 |

### t_opening（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `opening_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `department_id` | bigint | 否 | — | 授权部门树单选，展示完整路径 |
| `title` | varchar(100) | 否 | — | 单行标题，去首尾空白 |
| `location` | varchar(100) | 否 | — | 地点输入＋常用地点建议，保留会议室及门店原文 |
| `owner_employee_id` | bigint | 否 | — | 限定资格的人员单选，显示姓名与部门，提交时复核 |
| `owner_assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `seat_count` | integer | 否 | — | 正整数步进器，1–100，生成对应名额 |
| `target_date` | date | 是 | — | 业务日期选择，按日传输，不做 UTC 换日 |
| `opened_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `version` | bigint | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |
| `created_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |

### t_opening_seat（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `seat_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `opening_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `department_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `seat_no` | integer | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `location` | varchar(100) | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `owner_employee_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `owner_assignment_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `seat_type` | varchar(20) | 否 | 'STANDARD' | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `status` | varchar(20) | 否 | 'OPEN' | 只读状态标签，变更仅走业务动作 |
| `opened_at` | timestamptz | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `target_date` | date | 是 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |

### t_opening_handoff（11）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `handoff_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `opening_id` | bigint | 否 | — | 授权职位搜索单选，展示部门和职位 |
| `previous_employee_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `previous_assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `new_employee_id` | bigint | 否 | — | 限定资格的人员单选，显示姓名与部门，提交时复核 |
| `new_assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `reason` | varchar(200) | 否 | — | 操作弹窗多行理由，保留历史，不采集无关隐私 |
| `changed_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `changed_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `version` | bigint | 否 | — | 只读版本，随操作带回适用版本，冲突刷新 |

### t_opening_receipt（9）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `receipt_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `actor_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `command` | varchar(16) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `request_id` | varchar(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `content_digest` | char(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `opening_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `version` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `completed_at` | timestamptz | 否 | statement_timestamp() | 操作回执，内部关联，重放重新鉴权，不设编辑项 |

### t_candidate（7）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `candidate_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `name` | varchar(80) | 否 | — | 姓名输入框／纯文本，去空白，重名不合并 |
| `phone` | varchar(32) | 是 | — | 电话输入框，保留国家码，按联系方式权限投影 |
| `email` | varchar(120) | 是 | — | 邮箱输入框，校验格式，按联系方式权限投影 |
| `created_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `created_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |

### t_resume_asset（9）

| 字段 | SQL 类型 | 可空 | 默认 | 控件与授权 |
| --- | --- | --- | --- | --- |
| `asset_id` | varchar(36) | 否 | — | 暂存返回随机引用，不提供手填 |
| `company_id` | bigint | 否 | — | 当前职位所属公司 |
| `opening_id` | bigint | 否 | — | 本次录入职位，绑定时复核 |
| `assignment_id` | bigint | 否 | — | 上传时有效分工，绑定时复核 |
| `uploader_id` | bigint | 否 | — | 当前上传者，禁止代绑 |
| `original_name` | varchar(180) | 否 | — | 仅上传期间显示，下载用生成名称 |
| `pdf` | bytea | 否 | — | 单份 PDF，10 MiB，下载独立授权 |
| `extracted_text` | text | 否 | — | 文本预览，需预览权，人工采纳 |
| `expires_at` | timestamptz | 否 | 当前时刻后 24 小时 | 未绑定有效期，绑定后随简历 |

### t_resume（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `resume_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `candidate_id` | bigint | 否 | — | 从本岗允许复用的档案带入，禁止手填或按邮箱自动关联 |
| `resume_version` | integer | 否 | — | 只读版本，随操作带回适用版本，冲突刷新 |
| `name` | varchar(80) | 否 | — | 姓名输入框／纯文本，去空白，重名不合并，按次快照 |
| `phone` | varchar(32) | 是 | — | 电话输入框，保留国家码，按联系方式权限投影，按次快照 |
| `email` | varchar(120) | 是 | — | 邮箱输入框，校验格式，按联系方式权限投影，按次快照 |
| `resume_text` | varchar(10000) | 是 | — | 至少有正文或原件，受联系方式权限约束 |
| `body_format` | varchar(8) | 否 | PLAIN | Markdown 与纯文本单选，历史按保存格式 |
| `asset_id` | varchar(36) | 是 | — | 关联本次上传的唯一原件，按版本读取 |
| `created_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `created_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |

### t_application_source（2）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `source_code` | varchar(24) | 否 | — | 来源字典种子，只读供选择 |
| `source_name` | varchar(80) | 否 | — | 来源字典种子，只读供选择 |

### t_application（21）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `application_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `opening_id` | bigint | 否 | — | 授权职位搜索单选，展示部门和职位 |
| `candidate_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `resume_id` | bigint | 否 | — | 绑定本次简历版本，历史详情按此版本读取 |
| `entry_mode` | varchar(24) | 否 | 'HR_MANUAL' | 由入口生成，HR 手录与渠道分开 |
| `source_code` | varchar(24) | 否 | — | 有效来源字典单选，允许明确选择未知 |
| `source_name` | varchar(80) | 否 | — | 来源历史名称只读，不跟随字典改名 |
| `applied_date` | date | 否 | — | 业务日期选择，按日传输，不做 UTC 换日 |
| `precision` | varchar(12) | 否 | — | 日期／准确时间单选，按日录入不伪造零点 |
| `applied_at` | timestamptz | 是 | — | 准确时间模式选择投递时刻，仅日期模式留空 |
| `evidence_ref` | varchar(120) | 否 | — | 核验引用短文本，按操作校验，不粘贴原件，禁止日志回显 |
| `verified_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `accepted_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `created_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `created_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `notify_flag` | boolean | 否 | FALSE | 禁止客户端指定，手录默认不外发 |
| `flow_version` | integer | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |
| `stage` | varchar(24) | 否 | 'SCREENING' | 只读状态标签，变更仅走业务动作 |
| `version` | bigint | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |

### t_stage_visit（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `visit_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `application_id` | bigint | 否 | — | 按职位与阶段筛选应聘单选，同名显示应聘编号 |
| `stage` | varchar(24) | 否 | — | 只读状态标签，变更仅走业务动作 |
| `entered_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `exited_at` | timestamptz | 是 | — | 系统时间只读，明确时区，空值不补当前时间 |
| `entered_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `flow_version` | integer | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |
| `previous_stage` | varchar(24) | 是 | — | 阶段轨迹，只读，按授权范围展示 |
| `next_stage` | varchar(24) | 是 | — | 阶段轨迹，只读，按授权范围展示 |
| `reason` | varchar(200) | 是 | — | 操作弹窗多行理由，保留历史，不采集无关隐私 |
| `recorded_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |

### t_application_receipt（9）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `actor_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `request_id` | varchar(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `content_digest` | char(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `application_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `assignment_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `version` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `stage` | varchar(24) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `completed_at` | timestamptz | 否 | statement_timestamp() | 操作回执，内部关联，重放重新鉴权，不设编辑项 |

### t_application_reader（5）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `application_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `assignment_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `owner_assignment_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `created_at` | timestamptz | 否 | statement_timestamp() | 由授权关系或业务动作生成，仅在关联上下文读取 |

### t_advance_receipt（9）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `actor_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `request_id` | varchar(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `content_digest` | char(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `application_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `assignment_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `version` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `stage` | varchar(24) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `completed_at` | timestamptz | 否 | statement_timestamp() | 操作回执，内部关联，重放重新鉴权，不设编辑项 |

### t_interview（13）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `interview_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `opening_id` | bigint | 否 | — | 授权职位搜索单选，展示部门和职位 |
| `department_id` | bigint | 否 | — | 按职位带入只读 |
| `application_id` | bigint | 否 | — | 按职位与阶段筛选应聘单选，同名显示应聘编号 |
| `starts_at` | timestamptz | 否 | — | 同一时间范围选择器，结束晚于开始，显示时区 |
| `ends_at` | timestamptz | 否 | — | 同一时间范围选择器，结束晚于开始，显示时区 |
| `zone_id` | varchar(80) | 否 | — | 排期时区与业务日联动展示，禁止独立篡改 |
| `local_date` | date | 否 | — | 排期时区与业务日联动展示，禁止独立篡改 |
| `location` | varchar(120) | 否 | — | 地点输入＋常用地点建议，保留会议室及门店原文 |
| `scheduled_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `scheduler_assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `scheduled_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |

### t_interview_participation（10）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `participation_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `interview_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `interviewer_employee_id` | bigint | 否 | — | 限定资格的人员单选，显示姓名与部门，提交时复核 |
| `interviewer_assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `attendance` | varchar(12) | 否 | 'PENDING' | 单选出席结果，未知不默认到场，联动实际时间 |
| `actual_at` | timestamptz | 是 | — | 实际发生时间选择，校验先后关系，区别系统记录时间 |
| `recorded_by` | bigint | 是 | — | 操作人由服务记录，按权限显示姓名 |
| `recorded_at` | timestamptz | 是 | — | 系统时间只读，明确时区，空值不补当前时间 |
| `version` | bigint | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |

### t_interview_evaluation（5）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `participation_id` | bigint | 否 | — | 绑定本人获派场次，每条参与记录一份评价 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `conclusion` | varchar(1000) | 否 | — | 本人评价多行输入，非空，限制访问，提交后只读 |
| `submitted_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `submitted_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |

### t_interview_receipt（10）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `actor_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `command` | varchar(16) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `request_id` | varchar(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `content_digest` | char(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `assignment_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `interview_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `participation_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `version` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `created_at` | timestamptz | 否 | statement_timestamp() | 操作回执，内部关联，重放重新鉴权，不设编辑项 |

### t_offer（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `offer_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `application_id` | bigint | 否 | — | 按职位与阶段筛选应聘单选，同名显示应聘编号 |
| `opening_id` | bigint | 否 | — | 拟稿按获权职位筛选，与应聘及名额一致 |
| `seat_id` | bigint | 否 | — | 本岗空闲名额单选，发放时重验 |
| `assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `created_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `request_id` | varchar(64) | 否 | — | 客户端按逻辑提交生成，重试复用，不提供文本框 |
| `application_version` | bigint | 否 | — | 只读版本，随操作带回适用版本，冲突刷新 |
| `created_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `status` | varchar(16) | 否 | 'DRAFT' | 只读状态标签，变更仅走业务动作 |
| `version` | bigint | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |

### t_offer_content（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `offer_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `content_version` | bigint | 否 | 1 | 只读版本，随操作带回适用版本，冲突刷新 |
| `title` | varchar(100) | 否 | — | 岗位或名额快照，拟稿带入，历史不可联动改写 |
| `department_id` | bigint | 否 | — | 岗位或名额快照，拟稿带入，历史不可联动改写 |
| `department_name` | text | 否 | — | 岗位或名额快照，拟稿带入，历史不可联动改写 |
| `location` | varchar(100) | 否 | — | 岗位或名额快照，拟稿带入，历史不可联动改写 |
| `seat_location` | varchar(100) | 否 | — | 岗位或名额快照，拟稿带入，历史不可联动改写 |
| `seat_no` | integer | 否 | — | 岗位或名额快照，拟稿带入，历史不可联动改写 |
| `amount` | numeric(12,2) | 否 | — | 精确十进制金额输入，正数最多两位小数，薪资授权控制读写 |
| `currency` | varchar(3) | 否 | — | 可搜索币种单选，提交三位大写代码，受薪资权限约束 |
| `period` | varchar(8) | 否 | — | 月薪／年薪单选，受薪资权限约束 |
| `agreed_date` | date | 是 | — | 业务日期选择，按日传输，不做 UTC 换日 |

### t_seat_occupation（9）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `occupation_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `company_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `opening_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `seat_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `offer_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `content_version` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `occupied_at` | timestamptz | 否 | statement_timestamp() | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `occupied_by` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `released_at` | timestamptz | 是 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |

### t_offer_issue（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `offer_id` | bigint | 否 | — | 系统主键或关联键，不手填 |
| `occupation_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `company_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `application_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `content_version` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `expected_version` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `assignment_id` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `issued_by` | bigint | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `issued_at` | timestamptz | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |
| `rule_version` | varchar(64) | 否 | — | 系统选择的规则快照，只读 |
| `rule_department_id` | bigint | 否 | — | 系统选择的规则快照，只读 |
| `request_id` | varchar(64) | 否 | — | 由授权关系或业务动作生成，仅在关联上下文读取 |

### t_offer_response（11）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `response_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `offer_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `company_id` | bigint | 否 | — | 当前获权公司上下文，切换清空下级选择 |
| `decision` | varchar(6) | 否 | — | 接受／拒绝单选，无默认，确认后写入 |
| `responded_at` | timestamptz | 否 | — | 实际发生时间选择，校验先后关系，区别系统记录时间 |
| `recorded_at` | timestamptz | 否 | statement_timestamp() | 系统时间只读，明确时区，空值不补当前时间 |
| `recorded_by` | bigint | 否 | — | 操作人由服务记录，按权限显示姓名 |
| `evidence` | varchar(200) | 否 | — | 核验引用短文本，按操作校验，不粘贴原件，禁止日志回显 |
| `handler_assignment_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `handler_employee_id` | bigint | 否 | — | 从释放事项经办分工带出，改派另选接手人 |
| `released_at` | timestamptz | 是 | — | 系统时间只读，明确时区，空值不补当前时间 |

### t_onboarding（6）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `onboarding_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `offer_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `planned_date` | date | 是 | — | 取自约定日，可空，只读，不用目标日补齐 |
| `actual_date` | date | 是 | — | 业务日期选择，按日传输，不做 UTC 换日 |
| `verified_at` | timestamptz | 是 | — | 系统时间只读，明确时区，空值不补当前时间 |
| `verified_by` | bigint | 是 | — | 操作人由服务记录，按权限显示姓名 |

### t_offer_action（13）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `company_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `actor_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `assignment_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `operation` | varchar(24) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `request_id` | varchar(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `offer_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `version` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `occupation_id` | bigint | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `content_digest` | char(64) | 否 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `evidence` | varchar(200) | 否 | — | 核验引用短文本，按操作校验，不粘贴原件，禁止日志回显 |
| `previous_assignment_id` | bigint | 是 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `next_assignment_id` | bigint | 是 | — | 操作回执，内部关联，重放重新鉴权，不设编辑项 |
| `recorded_at` | timestamptz | 否 | statement_timestamp() | 操作回执，内部关联，重放重新鉴权，不设编辑项 |

## 平台与基础设施字段

### t_config（7）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `config_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `config_name` | varchar(255) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `config_key` | varchar(255) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `config_value` | text | 否 | — | 按配置类型选控件，敏感项不可回显 |
| `remark` | varchar(255) | 是 | — | 多行文本，按权限维护，预览不执行脚本 |
| `update_time` | timestamp(0) without time zone | 是 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_department（7）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `department_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `department_name` | varchar(50) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `manager_id` | bigint | 是 | — | 限定资格的人员单选，显示姓名与部门，提交时复核 |
| `parent_id` | bigint | 否 | 0 | 同域树单选，拒绝循环引用 |
| `sort` | integer | 否 | — | 整数输入，按业务范围校验 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_dict（7）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `dict_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `dict_name` | varchar(500) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `dict_code` | varchar(500) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `remark` | varchar(1000) | 是 | — | 多行文本，按权限维护，预览不执行脚本 |
| `disabled_flag` | boolean | 否 | FALSE | 管理开关，影响访问时二次确认 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_dict_data（10）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `dict_data_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `dict_id` | bigint | 否 | — | 上级字典上下文，关联选择 |
| `data_value` | varchar(500) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `data_label` | varchar(500) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `data_style` | varchar(500) | 是 | — | 字典单选，显示标签并校验枚举 |
| `remark` | varchar(1000) | 是 | — | 多行文本，按权限维护，预览不执行脚本 |
| `sort_order` | integer | 否 | — | 整数输入，按业务范围校验 |
| `disabled_flag` | boolean | 否 | FALSE | 管理开关，影响访问时二次确认 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_employee（17）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `employee_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `employee_uid` | varchar(100) | 是 | — | 内部敏感值，禁止回显与导出，不绑定编辑表单 |
| `login_name` | varchar(30) | 否 | — | 账号输入，按平台规则校验 |
| `login_pwd` | varchar(100) | 否 | — | 内部敏感值，禁止回显与导出，不绑定编辑表单 |
| `actual_name` | varchar(30) | 否 | — | 姓名输入框／纯文本，去空白，重名不合并 |
| `avatar` | varchar(200) | 是 | — | 头像上传与裁剪，仅引用已授权图片 |
| `gender` | smallint | 否 | 0 | 字典单选，显示标签并校验枚举 |
| `phone` | varchar(15) | 是 | — | 电话输入框，保留国家码，按联系方式权限投影 |
| `department_id` | bigint | 否 | — | 授权部门树单选，展示完整路径 |
| `position_id` | bigint | 是 | — | 岗位搜索单选，区别招聘职位 |
| `email` | varchar(100) | 是 | — | 邮箱输入框，校验格式，按联系方式权限投影 |
| `disabled_flag` | boolean | 否 | — | 管理开关，影响访问时二次确认 |
| `deleted_flag` | boolean | 否 | — | 由删除流程维护，禁止普通表单覆盖 |
| `administrator_flag` | boolean | 否 | FALSE | 受保护身份标记，普通编辑页不可提升权限 |
| `remark` | varchar(200) | 是 | — | 多行文本，按权限维护，预览不执行脚本 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_file（11）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `file_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `folder_type` | smallint | 否 | — | 上传服务确认的文件元数据，只读 |
| `file_name` | varchar(100) | 是 | — | 上传原名，安全文本展示，不作为存储路径 |
| `file_size` | integer | 是 | — | 上传服务确认的文件元数据，只读 |
| `file_key` | varchar(200) | 否 | — | 内部敏感值，禁止回显与导出，不绑定编辑表单 |
| `file_type` | varchar(50) | 否 | — | 上传服务确认的文件元数据，只读 |
| `creator_id` | bigint | 是 | — | 操作人由服务记录，按权限显示姓名 |
| `creator_user_type` | integer | 是 | — | 操作人由服务记录，按权限显示姓名 |
| `creator_name` | varchar(100) | 是 | — | 操作人由服务记录，按权限显示姓名 |
| `update_time` | timestamp(0) without time zone | 是 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_heart_beat_record（6）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `heart_beat_record_id` | integer | 否 | 自增 | 系统主键或关联键，不手填 |
| `project_path` | varchar(100) | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `server_ip` | varchar(200) | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `process_no` | integer | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `process_start_time` | timestamp(0) without time zone | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `heart_beat_time` | timestamp(0) without time zone | 否 | — | 系统记录，限权只读，个人标识脱敏 |

### t_login_fail（9）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `login_fail_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `user_id` | bigint | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `user_type` | integer | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `login_name` | varchar(1000) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `login_fail_count` | integer | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `lock_flag` | boolean | 是 | FALSE | 系统记录，限权只读，个人标识脱敏 |
| `login_lock_begin_time` | timestamp(0) without time zone | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `create_time` | timestamp(0) without time zone | 是 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |
| `update_time` | timestamp(0) without time zone | 是 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |

### t_login_log（12）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `login_log_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `user_id` | integer | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `user_type` | integer | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `user_name` | varchar(1000) | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `login_ip` | varchar(1000) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `login_ip_region` | varchar(1000) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `user_agent` | text | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `login_device` | varchar(1000) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `login_result` | integer | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `remark` | varchar(2000) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |

### t_mail_template（7）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `template_code` | varchar(200) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `template_subject` | varchar(100) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `template_content` | text | 否 | — | 多行文本，按权限维护，预览不执行脚本 |
| `template_type` | varchar(50) | 否 | — | 字典单选，显示标签并校验枚举 |
| `disable_flag` | boolean | 否 | FALSE | 管理开关，影响访问时二次确认 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_menu（22）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `menu_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `menu_name` | varchar(200) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `menu_type` | integer | 否 | — | 字典单选，显示标签并校验枚举 |
| `parent_id` | bigint | 否 | — | 同域树单选，拒绝循环引用 |
| `sort` | integer | 是 | — | 整数输入，按业务范围校验 |
| `path` | varchar(255) | 是 | — | 受控路由或地址选择，限定允许目标 |
| `component` | varchar(255) | 是 | — | 受控路由或地址选择，限定允许目标 |
| `perms_type` | integer | 是 | — | 字典单选，显示标签并校验枚举 |
| `api_perms` | varchar(5000) | 是 | — | 权限标识选择，按后端登记清单校验 |
| `web_perms` | varchar(5000) | 是 | — | 权限标识选择，按后端登记清单校验 |
| `icon` | varchar(100) | 是 | — | 现有图标库选择与预览 |
| `context_menu_id` | bigint | 是 | — | 同域树单选，拒绝循环引用 |
| `frame_flag` | boolean | 否 | FALSE | 管理开关，影响访问时二次确认 |
| `frame_url` | text | 是 | — | 受控路由或地址选择，限定允许目标 |
| `cache_flag` | boolean | 否 | FALSE | 管理开关，影响访问时二次确认 |
| `visible_flag` | boolean | 否 | TRUE | 管理开关，影响访问时二次确认 |
| `disabled_flag` | boolean | 否 | FALSE | 管理开关，影响访问时二次确认 |
| `deleted_flag` | boolean | 否 | FALSE | 由删除流程维护，禁止普通表单覆盖 |
| `create_user_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `update_user_id` | bigint | 是 | — | 内部关系键，由选中对象带入，不手填 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_message（11）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `message_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `message_type` | smallint | 否 | — | 系统维护，按权限只读，不设通用编辑项 |
| `receiver_user_type` | integer | 否 | — | 系统维护，按权限只读，不设通用编辑项 |
| `receiver_user_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `data_id` | varchar(500) | 是 | '' | 内部关系键，由选中对象带入，不手填 |
| `title` | varchar(1000) | 否 | — | 消息标题，只读 |
| `content` | text | 否 | — | 纯文本展示，日志按权限脱敏，禁止解释为 HTML |
| `read_flag` | boolean | 否 | FALSE | 已读状态由阅读动作写入 |
| `read_time` | timestamp(0) without time zone | 是 | — | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_operate_log（17）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `operate_log_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `operate_user_id` | bigint | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `operate_user_type` | integer | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `operate_user_name` | varchar(500) | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `module` | varchar(500) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `content` | text | 是 | — | 纯文本展示，日志按权限脱敏，禁止解释为 HTML |
| `url` | text | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `method` | text | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `param` | text | 是 | — | 默认不展示原文，仅授权诊断摘要，去除敏感信息 |
| `response` | text | 是 | — | 默认不展示原文，仅授权诊断摘要，去除敏感信息 |
| `ip` | varchar(1000) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `ip_region` | varchar(1000) | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `user_agent` | text | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `success_flag` | boolean | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `fail_reason` | text | 是 | — | 系统记录，限权只读，个人标识脱敏 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |

### t_password_log（7）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `user_id` | bigint | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `user_type` | smallint | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `old_password` | varchar(255) | 否 | — | 内部敏感值，禁止回显与导出，不绑定编辑表单 |
| `new_password` | varchar(255) | 是 | — | 内部敏感值，禁止回显与导出，不绑定编辑表单 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |

### t_position（8）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `position_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `position_name` | varchar(200) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `position_level` | varchar(200) | 是 | — | 整数输入，按业务范围校验 |
| `sort` | integer | 是 | 0 | 整数输入，按业务范围校验 |
| `remark` | varchar(200) | 是 | — | 多行文本，按权限维护，预览不执行脚本 |
| `deleted_flag` | boolean | 是 | FALSE | 由删除流程维护，禁止普通表单覆盖 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_reload_item（5）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `tag` | varchar(255) | 否 | — | 系统维护，按权限只读，不设通用编辑项 |
| `args` | varchar(255) | 是 | — | 默认不展示原文，仅授权诊断摘要，去除敏感信息 |
| `identification` | varchar(255) | 否 | — | 系统维护，按权限只读，不设通用编辑项 |
| `update_time` | timestamp(0) without time zone | 是 | — | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_reload_result（6）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `tag` | varchar(255) | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `identification` | varchar(255) | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `args` | varchar(255) | 是 | — | 默认不展示原文，仅授权诊断摘要，去除敏感信息 |
| `result` | boolean | 否 | — | 系统记录，限权只读，个人标识脱敏 |
| `exception` | text | 是 | — | 默认不展示原文，仅授权诊断摘要，去除敏感信息 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统记录，限权只读，个人标识脱敏 |

### t_role（6）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `role_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `role_name` | varchar(20) | 否 | — | 单行输入，按管理权限维护，编码校验引用 |
| `role_code` | varchar(500) | 是 | — | 角色编码输入，校验唯一性 |
| `remark` | varchar(255) | 是 | — | 多行文本，按权限维护，预览不执行脚本 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_role_data_scope（6）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `data_scope_type` | integer | 否 | — | 字典单选，显示标签并校验枚举 |
| `view_type` | integer | 否 | — | 字典单选，显示标签并校验枚举 |
| `role_id` | bigint | 否 | — | 角色关系选择，按管理权限限制 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_role_employee（5）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `role_id` | bigint | 否 | — | 角色关系选择，按管理权限限制 |
| `employee_id` | bigint | 否 | — | 限定资格的人员单选，显示姓名与部门，提交时复核 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_role_menu（5）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `role_menu_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `role_id` | bigint | 否 | — | 角色关系选择，按管理权限限制 |
| `menu_id` | bigint | 否 | — | 菜单树勾选，父子授权分别核对 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |

### t_table_column（7）

| 字段 | SQL 类型 | 可空 | 默认 | 建议控件、来源及限制 |
| --- | --- | --- | --- | --- |
| `table_column_id` | bigint | 否 | 自增 | 系统主键或关联键，不手填 |
| `user_id` | bigint | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `user_type` | integer | 否 | — | 系统维护，按权限只读，不设通用编辑项 |
| `table_id` | integer | 否 | — | 内部关系键，由选中对象带入，不手填 |
| `columns` | text | 是 | — | 列勾选与排序，仅限当前用户可见字段 |
| `create_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
| `update_time` | timestamp(0) without time zone | 否 | date_trunc('second', statement_timestamp()) | 系统时间只读，明确时区，空值不补当前时间 |
