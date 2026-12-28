# T02 公司与招聘分工 · R1 实施契约

基于 f256ecc，用户已确认两项方案，仅限开发分支与隔离测试库。A 集成 b92b556，B 页面 2083427，C 断言 84da8f2。旧库回退、名单示例和菜单分配见集成分支 database/README.md。

## 1. 启动前的确认

- 公司、公司与部门的关联、成员、招聘分工、命令回执为五类记录。复用既有员工与部门，不改现有职务语义。表结构及升级脚本已确认，验证仅用临时库。
- 首次预览建议使用独立虚构名单。R01 依据核准对象任命另一名 R02，R02 只能在获准范围内为其他员工配置招聘分工。服务端核实核准来源，不能由前端自行声称已经核准。生产名单来源不在本轮接入。
- T02 仅开公司、部门范围。职位、应聘、任务的资源权限在对应模块加入，禁止把未知范围当成全公司。

## 2. 五个操作的联调样本

| 操作 | 请求要点 | 成功结果 | 关键拒绝 |
| --- | --- | --- | --- |
| initialize | requestId、核准引用、公司名称、部门编号集合、首位招聘管理员员工号。部署标识由服务端取 | 公司号、首任分工号、版本。原请求重放同一摘要 | 非核准对象、重复覆盖、管理员自授、停用人员、部门不匹配 |
| context | 仅现有员工会话 | 本人有效公司及当前可操作范围。有效登录但无招聘分工时返回空集合 | 无会话按原登录机制处理。不得泄露他人分工和档案 |
| assignments | companyId、可选目标范围、pageNum、pageSize | PageResult，显示分工号、对象、动作、字段、有效期、状态、版本 | 非获权配置者、无权公司、越范围过滤均不能取得授权明细 |
| grant | requestId、companyId、目标员工号、范围、动作、可委派字段、期限及核准引用 | 新分工号及版本。重新授权不修改旧记录 | 自授、目标停用、非公司成员、超出允许范围、过期委派 |
| revoke | requestId、companyId、分工号、expectedVersion、处置依据 | 当前撤销结果与新版本，保留历史署名 | 已失去委派权、跨公司、版本冲突。旧会话不再取得已撤范围 |

写入时间与核实人均取自服务端。公司成员、授权对象、有效期及委派范围在提交前复核。首次初始化按核准对象验证唯一生效，普通命令按公司、经办人、动作与请求编号识别重试。相同编号换目标必须报冲突。不能通过回执回放已经撤销的敏感范围。

## 3. 各会话本轮分工

| 会话 | 第一项工作 | 交接要求 |
| --- | --- | --- |
| A | 对照企业核准方案和数据库确认结果，提交首个业务切片的存储约束、API 字段类型、错误码、菜单编号及升级回退差异 | 明确初次绑定失败时不残留公司、成员、分工或成功回执。与既有角色和菜单动作分离 |
| B | 以已有配置路径设计初始化、公司上下文、分工列表和撤销确认四个状态 | 空授权时不查询目录。切换公司或账号后旧响应不能恢复页面。新分工入口先按冻结字段实现 |
| C | 以 A01、A13、A14、A15 拆分身份和数据初态 | 先记录独立预期，再核 MVC 映射、菜单与数据库前后差异。职位和发放部分保留到 T03、T08 |

## 4. 用例初态

| 用例 | 虚构样本 | 验收断言 |
| --- | --- | --- |
| A01 | 组织管理员、受任 R02、在岗 R04、另一公司同名部门、停用人员 | R04 获权后能看到本人公司，撤销后原会话不再可见，重新授权有新编号 |
| A13 | 同一核准对象，两条独立事务。分别测试相同请求号、不同请求号和不同名单 | 至多一套有效绑定。重复不新增行，冲突不覆盖。第三连接核对实际持久化结果 |
| A14 | 仅管理权、通配动作、获权 R04、获权 R02 | 通用菜单权限不能直接取得招聘范围，列表和总数一致 |
| A15 | 一名 R02 正在配置业务分工，另一名具备合法撤销权的人员撤销其委派 | 两种提交顺序分别验证。撤销先完成则写入拒绝，写入先完成则保留历史并复核后续权限 |

## 5. 三方实施字段（R1）

- T02-R1，基线 f256ecc，共同文档 ../open-ats/docs/versions。用户确认开发分支仅隔离测试库，R01 按企业核准名单指定 R02，R02 授予 R04，不自授。单公司范围或部门范围。所有 ID/版本 JSON 数字，requestId 字符串 1-64，approvalRef 1-64，companyName 1-100，reason 1-200。ApiResponse 成功 code=0，无权限30005，参数或冲突普通业务错误 msg。RecruitingController 五个方法均 /recruiting/ 前缀：
- GET context STAFF -> {companies:[{companyId,companyName,departmentIds:number[],assignments:Assignment[]}]} 仅本人有效，R02 额外具备本公司管理能力；空数组无权。
- POST initialize ADMIN -> {requestId,approvalRef,companyName,departmentIds:number[],adminEmployeeId} 服务端名单提供成员，不接受客户端指定成员。 
- POST assignments recruiting:assignment:query 菜单311 {companyId,pageNum,pageSize,departmentId?} -> PageResult<Assignment>
- POST grant recruiting:assignment:grant 菜单312 {companyId,employeeId,departmentId?:number|null(空为公司),actions:string[],fields:string[],validUntil?:ISO UTC string|null,approvalRef,requestId} 固定授予R04。允许动作 OPENING_CREATE、OPENING_READ、APPLICATION_READ，字段 CONTACT、SALARY，受服务端名单限制，不预授未来业务入口。
- POST revoke recruiting:assignment:revoke 菜单313 {companyId,assignmentId,expectedVersion,reason,requestId} R02撤本公司R04，R01可撤按名单任命的R02，不能自撤。
- 3个写操作返回 {companyId,assignmentId,version}。Assignment={companyId,assignmentId,employeeId,employeeName,roleCode:'R02'|'R04',departmentId:number|null,actions:string[],fields:string[],validUntil:string|null,status:'ACTIVE'|'REVOKED'|'EXPIRED'|'INACTIVE',version:number}。R02 公司级 actions=[MANAGE_ASSIGNMENTS]。页面310 /recruiting/assignments /recruiting/assignment-list.vue 父级50。选人手输编号或现有员工选择组件，初始管理员名单由外部核准引用填写，不自动访问目录。
