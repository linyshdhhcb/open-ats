# 权限、隐私与外部边界

涉及身份、数据、文件、接口或集成时，先写出一行可测试的授权条件。

> 谁通过哪个入口，对哪个范围内的资源，在什么状态下，能执行什么动作、看到哪些字段？拒绝时哪些数据和外部操作必须保持不变？

## 现有管理端的检查顺序

1. 从 [员工认证配置](../../server/src/main/java/org/openats/modules/auth/config/StaffAuthenticationConfiguration.java) 和 [Spring Security 过滤链](../../server/src/main/java/org/openats/infrastructure/security/config/StaffSecurityConfiguration.java) 追踪公开路由、登录主体和方法鉴权。对照 [EmployeeController](../../server/src/main/java/org/openats/modules/organization/employee/controller/EmployeeController.java) 及对应 Service。逐个核实入口，不能从一处注解推断整类接口都受保护。
2. 管理动作核对 `@PreAuthorize` 中的 `@permission.has(...)`、`@AdministratorOnly`、菜单动作权限串和前端调用。服务端还需验证对象归属、可操作范围、字段和状态。本人维护与管理他人分开测试。不能用前端传入的员工、部门或公司 ID 证明权限。
3. 对修改角色、禁用员工、撤销权限等场景，检查事务提交后缓存和旧会话的实际行为。区分刷新授权与强制下线，依当前用例约定验收。校验操作者和目标员工不同的情形。
4. 单企业部署内，查询按公司、部门、职位和有效分工收窄；范围缺失时拒绝访问。候选人门户等版本边界见[项目现状](../STATUS.md)。

## 身份、查询与撤权

- 管理端保留一条 Spring Security 过滤链。业务层注入 [CurrentStaff](../../server/src/main/java/org/openats/common/model/CurrentStaff.java)，从同一个 `SecurityContextHolder` 主体取得操作人。禁止恢复 Sa-Token、自建登录身份的 `RequestContext` 或第二份线程变量。HTTP 请求和登录资料快照都不能充当身份。
- 登录通过凭据验证后，按 ID 复核同一员工仍存在、未停用、未删除，再加载授权并签发会话。普通请求重查当前状态和动作，刷新资料时在同一请求内复用完整菜单。优化重复查询时保留登录复核与事务写锁内的复核。对比管理员、无角色员工、普通有角色员工的查询次数和结果。
- 角色或菜单撤权后，用原会话再次请求验证权限已更新。改密、停用、删除则核对目标员工所有设备失效、无关员工不受影响。退出只撤销当前会话。Redis 故障时的重试标记限当前进程，重启和多实例场景见[撤销失败处理](../architecture/spring-security.md#会话撤销失败时)。
- MVC `Callable` 使用框架传递身份，异步重新派发时重新认证。覆盖正常返回、异常、执行期间退出和线程复用。审计在请求内采集必要字段。新增 `@Async`、`DeferredResult` 或线程池任务要明确执行时的授权与清理，不能假设任务自动继承登录身份。

## 管理端权限不能互相替代

独立预期见[接口矩阵](../../server/src/test/resources/security/api-authorization.md)。`STAFF` 要求有效员工会话。`@AdministratorOnly` 只认管理员标志，角色名和全动作授权均不够。管理端的 `@permission.has(...)` 传入单个具体动作，可由管理员、精确授权或匹配的授权模式通过。对象、字段和状态另行校验。

| 场景 | 现有约定与回归要求 |
| --- | --- |
| 导航和目录 | 登录导航独立加载。菜单目录、角色目录、功能权限、数据范围、成员各有[读取动作 270–274](../architecture/spring-security.md#菜单角色与成员读取)。分别验证只读、只写和只给部分页签。接口地址清单与员工全量角色勾选表仅限管理员 |
| 员工分页 | `POST /employee/query` 保持 `STAFF`。无 `system:employee:role:query`（275）且非管理员时跳过角色查询，响应省略 `roleIdList`、`roleNameList`。测试 JSON **键不存在**，并验证选人与消息接收人功能 |
| 员工资料编辑 | [EmployeeRoleAdapter](../../server/src/main/java/org/openats/modules/permission/role/adapter/EmployeeRoleAdapter.java) 在锁内比较前后关系。省略角色保留原值，空数组请求清空。实际有差异时复核 275，按差集分别检查新增、单移权限。验证资料更新和关系变更共同回滚 |
| 角色成员 | 正常分页包含停用员工，排除已删除员工。`residual=true` 仅给出已删除或缺失员工的 ID。停用或软删不自动解绑，残留关系仍阻止删除角色。测试停用、重新启用、清理及删除前后总数 |
| 写入与委派 | 新绑定仅允许启用且未删除的员工。批量新增按员工 ID 排序锁定目标，在授权写锁内按新增差集检查本人回避及[委派上限](../../server/src/main/java/org/openats/modules/permission/role/service/RoleGrantGuard.java)。单移和批移独立授权。混入一项非法记录时验证整批关系不变 |

对照[组织回归](../../server/src/test/java/org/openats/infrastructure/security/OrganizationAccessPostgresTest.java)与[角色回归](../../server/src/test/java/org/openats/infrastructure/security/PermissionAccessPostgresTest.java)核对实际数据。新增权限时同步维护[矩阵和执行证据](verification.md#接口变更要同步哪些内容)。

## 按风险选用例

| 改动 | 允许路径 | 拒绝或异常路径及断言 |
| --- | --- | --- |
| 权限替换 | 授权管理者变更指定员工，刷新后生效 | 越权、无效目标或撤权后重试，原关联与其他员工保持不变 |
| 查询、报表、批量 | 范围内结果、总数、字段和附件一致 | 换对象 ID、夹带范围外记录，不能泄露数量或越权写入；整批或逐条语义按已批准契约 |
| 简历和文件 | 已授权人对指定业务对象预览或下载 | 换文件 ID、旧链接、撤权、超限或格式不符时不返回原件、可用链接或残留可访问文件 |
| 外部系统和后台任务 | 校验来源与授权，重试按业务键去重 | 伪造、超时、重放、过期授权，不重复发信或改变状态；异步结束清理上下文 |
| 日志与审计 | 可追踪主体、动作、对象标识、结果和关联 ID | 拒绝也可审计，但不记录令牌、联系方式、薪资、附件正文或完整请求包 |

[文件控制器](../../server/src/main/java/org/openats/modules/file/controller/FileController.java)具有上传、取 URL 和下载入口。新增简历功能时分别核对业务对象授权和存储访问，不能只检查上传。文件限制大小、类型与实际内容，使用受控存储键，拒绝越界路径。外部请求限定目标、超时和重试次数，验证响应。接入凭据从受控配置注入，测试用模拟服务。

安全检查遵循根约定与 linyi-app-security。仅用隔离虚构夹具，禁止真实投递、真实发信、生产数据或将源码送外部工具。区分单元测试、请求级授权测试与真实隔离存储验证，缺哪一层就明确标注。


登录验证码在 Redis 原子消费；回归覆盖有效期内错码重试、过期拒绝及并发正确提交仅成功一次。
