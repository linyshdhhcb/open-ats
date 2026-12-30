# Spring Security 使用说明

OpenATS 管理端只注册一条 Spring Security 过滤链。IDEA 和 JAR 使用相同的配置。四阶段优化沿用原有令牌格式、会话键和菜单权限编号，无需变更数据库、清空 Redis 或修改启动参数。

## 请求处理

1. [认证配置](../../server/src/main/java/org/openats/modules/auth/config/StaffAuthenticationConfiguration.java) 定义公开路由。业务请求仅 `POST /login` 和 `GET /login/getCaptcha`、`GET /login/getTwoFactorLoginFlag`、`GET /login/sendEmailCode/{loginName}` 允许匿名访问。开发或测试环境显式启用接口文档时，另行放行文档读取。
2. [登录服务](../../server/src/main/java/org/openats/modules/auth/login/service/LoginService.java) 校验设备、验证码、员工状态、必要的二次认证、登录限制和密码，读取最新资料与菜单后签发会话。[登录响应](../../server/src/main/java/org/openats/modules/auth/login/vo/LoginResultVO.java) 保留 `employeeId`、`userId`、`actualName`、`userName` 和部门信息。头像只返回受保护的访问路径。
3. 后续请求使用唯一的 `Authorization: Bearer <token>` 请求头。[认证过滤器](../../server/src/main/java/org/openats/infrastructure/security/authentication/StaffBearerFilter.java) 与[员工身份服务](../../server/src/main/java/org/openats/modules/auth/login/service/StaffIdentityService.java) 校验会话、账号状态及当前授权。请求主体只存本次请求需要的字段，权限不写入会话。
4. [方法鉴权](../../server/src/main/java/org/openats/infrastructure/security/config/StaffSecurityConfiguration.java) 使用 `@PreAuthorize("@permission.has('system:employee:update')")` 等动作规则，管理员专用方法或类使用 `@AdministratorOnly`。服务层仍校验资源归属、操作范围和状态。菜单编号 `1` 代表 Spring Security 权限码。
5. [会话存储](../../server/src/main/java/org/openats/infrastructure/security/session/RedisStaffSessions.java) 使用单机 Redis，前缀为 `<项目>:<环境>:staff-session:v1:`，持有令牌摘要。`openats.security.session-lifetime-seconds` 默认 2592000 秒。空闲期限读取当前安全策略。同类设备重登替换原会话，退出只撤销当前会话。改密、停用等事件通过[事务监听器](../../server/src/main/java/org/openats/modules/auth/login/service/StaffSessionRevocation.java) 在提交后撤销相关员工全部设备的会话。

[Bearer 请求头解析](../../server/src/main/java/org/openats/infrastructure/security/authentication/BearerTokenHeader.java) 由认证、刷新和退出共用。只接受单个 Authorization 头，Bearer 前缀不区分大小写，重复头、空令牌或逗号拼接的凭据按原规则拒绝。登录控制器无需依赖过滤器。原始令牌不放入员工主体或日志。

[登录资料组装](../../server/src/main/java/org/openats/modules/auth/login/service/LoginResultAssembler.java) 负责部门、头像、菜单、上次登录信息和改密提示。首次登录通过凭据验证后，按 ID 独立读取当前授权依据。资料组装失败时不清除失败记录、不替换原会话。刷新时复用同次请求的资料和菜单，校验主体后回传原令牌。登录服务继续决定何时签发、撤销会话和记录登录结果。

首次登录复读时必须仍为同一员工，停用和删除标志均须明确为假。账号缺失、ID 不符、失效或状态未知时返回原通用错误 30001，不签发会话。有效无角色员工仍可登录。资料、部门、管理员标志、菜单和成功日志均使用复核后的账号。复核之后的并发变更仍依赖后续请求的账号核验及会话撤销。

### 会话撤销失败时

- 提交后或无事务事件触发撤销，回滚不执行。批量删除的事件逐一发布，个别撤销异常时继续通知其余员工，最后抛出第一个异常。数据库已经提交的变更不会因事件失败自动回滚。
- [会话存储](../../server/src/main/java/org/openats/infrastructure/security/session/RedisStaffSessions.java) 在进程内只保留需撤销的员工 ID。Redis 写入失败时保留标记。下一次能识别该员工的会话校验或重新签发前，同一员工串行重试。失败时不能授权或签发，成功后拒绝旧会话，允许重新登录。没有定时重放，避免过期补偿再次清掉新会话。
- 运维应关注“员工会话撤销待重试”和“员工会话补偿撤销成功”日志。故障期间保留受影响的员工 ID，确认 Redis 已恢复，核对每名员工的撤销结果。若实例已重启或有多实例，需按运维授权单独核对并撤销受影响员工的全部旧会话，禁止清空共享 Redis。进程内标记无法覆盖重启、多实例或无人再次请求的情形。持久化补偿、告警接收人和恢复时限需另行确定。

## 异常响应与前端处理

过滤链通过 [StaffSecurityErrors](../../server/src/main/java/org/openats/infrastructure/security/handler/StaffSecurityErrors.java) 处理认证失败和权限拒绝。进入 MVC 后由 [GlobalExceptionHandler](../../server/src/main/java/org/openats/infrastructure/handler/GlobalExceptionHandler.java) 统一接收方法或服务抛出的认证与权限异常，并调用相同的业务码映射和响应写入方法。已有的参数校验及服务直接返回的业务错误仍保留自己的处理规则。

| 情况 | 业务码 | [前端客户端](../../web/src/api/http-client.ts)的处理 |
| --- | ---: | --- |
| 缺少动作、管理员资格或文件权限 | 30005 | 提示无权访问，保留当前登录 |
| 缺少有效会话、原会话已注销或被同设备新登录替换 | 30007 | 提示后退出当前登录 |
| 账号已不可用 | 30008 | 提示后退出当前登录 |
| 会话空闲超时 | 30012 | 显示提醒，确认或 3 秒后退出 |
| 认证服务异常、其他未专门处理的异常 | 10001 | 返回通用错误提示，保留当前登录 |

可写响应沿用 HTTP 200 和 `ApiResponse` JSON。权限拒绝不返回业务数据或原异常详情，不跳转登录页。下载成功返回文件流，下载失败时按 JSON 解析 Blob，不生成文件。响应已提交后不再追加错误 JSON。文件归属和权限检查必须在写出字节前完成。旧请求的延迟响应、确认框和定时器只能结束发起该请求时的登录。

同源窗口沿用共享登录。每个窗口将当前资料与启动时或本窗口登录取得的令牌绑定。请求发出前核对共享存储，登录切换期间取消旧窗口请求，迟到的成功响应不能写回新资料。主动退出只清理由本次操作发起的登录。其他窗口检测到登录切换后重新加载首页及路由。下载返回可等待的 Promise，业务错误在客户端提示一次。带匹配附件名的 JSON 文件按文件下载。

部门查询和重置仅筛选已加载的部门树，不发起请求。新建、编辑、删除仍需对应动作。字典、字典项分别检查查询和启停按钮编码，无启停权限时显示文字。开关在后端确认后更新，拒绝后保持原状态。服务端继续执行原有动作授权。

## 当前员工与异步请求

员工身份只存于 Spring Security 的 `SecurityContextHolder`。业务代码注入 [CurrentStaff](../../server/src/main/java/org/openats/common/model/CurrentStaff.java)，通过 `currentStaff()` 取操作人或 `currentStaffId()` 取员工 ID。两者都由现有的 [PermissionChecker](../../server/src/main/java/org/openats/infrastructure/security/authorization/PermissionChecker.java) 实现，与角色、动作和管理员判断共用同一个认证主体。匿名、未认证、主体类型不匹配时均取不到员工，受保护入口仍由过滤链拒绝。

| 执行阶段 | 身份处理与清理 |
| --- | --- |
| 同步请求 | [StaffBearerFilter](../../server/src/main/java/org/openats/infrastructure/security/authentication/StaffBearerFilter.java) 验证通过后设置新的上下文。`SecurityContextHolderFilter` 负责请求正常结束、认证失败或异常退出时的清理。公开登录入口忽略附带的旧凭据。 |
| MVC `Callable` | Spring Security 的 `WebAsyncManagerIntegrationFilter` 注册内置拦截器。任务在工作线程使用提交时的身份，返回或抛出异常后清理。不要手工复制身份或原地修改共享的认证对象。 |
| 异步结果重新派发 | `ASYNC` 派发再次经过认证过滤器，复验会话、员工状态与授权。若员工已经退出，返回 30007，不下发已完成的业务结果。已执行的业务操作不会因此回滚。 |
| 审计和后台任务 | [审计切面](../../server/src/main/java/org/openats/modules/audit/operation/aspect/OperateLogAspect.java) 在请求线程生成含操作人的日志记录，后台只接收该记录。应用关闭时一并关闭审计线程池。通用线程池、心跳和重载任务不自动继承员工权限。 |

Spring MVC 的 `RequestContextHolder` 仍用于读取审计和防重复提交所需的 HTTP 请求。登录资料快照 `LoginProfile` 供当前请求组装响应，取出后移除，使用前核对认证主体。两者均不提供独立登录身份。以后新增 `@Async`、`DeferredResult` 或自建线程池任务时，应单独明确所需数据和执行时的授权检查，不能假设它们具有 MVC `Callable` 的传递行为。

## 每次请求的查询边界

员工目录只返回 [EmployeeProfile](../../server/src/main/java/org/openats/modules/organization/api/EmployeeProfile.java) 所需列，不读取密码散列和凭据 UID。普通员工与管理员均从服务器端的当前目录记录确定状态，调用 [EmployeeAccess](../../server/src/main/java/org/openats/modules/permission/api/EmployeeAccess.java) 时传递这条已核验的记录，禁止使用前端提交的账号资料。

| 场景 | 查询方式 | 保留的校验 |
| --- | --- | --- |
| 普通受保护请求 | `authorities` 读取已分配角色 ID、角色码和去重的动作字段，不加载排序导航 | 每个请求重新验证会话、账号、管理员标志和当前授权 |
| 刷新登录资料 | `withMenus` 读取当前角色与完整菜单，从这份菜单解析动作。[LoginProfile](../../server/src/main/java/org/openats/modules/auth/login/service/LoginProfile.java) 只在该次请求内传递资料，控制器取出后移除 | 绑定同一个认证主体，核对员工 ID 和状态。响应单独填入令牌、请求信息和受保护头像地址 |
| 登录 | 按登录名定位账号、独立验证密码、验证完成后再按 ID 读取授权依据，完整菜单只查一次 | 各次读取跨越凭据验证步骤。授权加载发生在签发会话前 |
| 分配角色、菜单及数据范围 | [RoleGrantGuard](../../server/src/main/java/org/openats/modules/permission/role/service/RoleGrantGuard.java) 在业务事务内另行读取 | 写入前的委派上限、本人回避、角色成员及撤权复核不使用请求内结果替代 |

轻量与完整查询共享[角色菜单范围条件](../../server/src/main/resources/mapper/permission/role/RoleMenuMapper.xml)。无角色的普通员工直接返回空授权，无角色的管理员仍读取全部未删除菜单。角色码为空的角色仍按 ID 获取已分配菜单。动作解析沿用 `MenuItem.declaredActions`，保留逗号分隔和授权模式。没有跨请求的身份、菜单或权限缓存。

## 接口授权基线

[管理端接口授权矩阵](../../server/src/test/resources/security/api-authorization.md) 是入口回归测试读取的唯一预期清单。它随测试源码一起交付，不进入应用 JAR。HTTP 方法与完整路径模板构成唯一键，保留大小写、路径变量、继承的 `/support` 前缀和旧文件路径。前端暂时没有调用的业务接口也列入矩阵。

| 入口要求 | 数量 | 允许条件 | 需要区分的情况 |
| --- | ---: | --- | --- |
| PUBLIC | 30 | 可在没有员工会话的情况下进入 | 官网和候选人接口在业务层另验本人身份、申请和办理资格。登录验证码公开，`/support/captcha` 要求员工会话 |
| STAFF | 31 | 已登录且账号有效 | 个人查询和维护使用当前身份。下载与头像还有文件归属检查 |
| ADMIN | 13 | 当前员工有管理员标志 | 包含安全策略、内部职务、系统心跳及管理员专属查询 |
| 具体动作 | 160 | 有效员工持有匹配动作，或为管理员 | 业务层继续核对资源和分工。面试日程和面评汇总复用 `interview:query`，汇总额外核对本人提交状态、场次身份和字段范围 |

v0.5 T08 的 248 条路由中，173 条动作入口共用 107 个按钮，另有 1 个员工角色字段权限。迁移检查按矩阵和字段约定核对 108 个按钮的 ID、类型、API 编码、Web 编码和启用状态。写入继续执行禁止自授、委派上限和对象规则。[迁移检查](../../scripts/check_migration.py)

工作台登录后按有效分工取数。团队管理权限与个人办理权限分别核对。菜单 318 `workbench:remind` 不授予代办权限，消息管理页不展示或删除招聘提醒。菜单 319 `interview:invite` 还需查询及排期动作、本人当前职位分工、联系方式范围和候选人的申请级面试联系授权。后台分发按已记录的发起人重新核验。

### 菜单、角色与成员读取

登录及资料刷新只加载当前员工自己的导航和动作，不依赖管理目录读取权。管理员按既有标志进入管理接口，普通员工按下表授权。存量部署先执行[增量迁移](../../database/README.md#升级已有的-openats-库)，根据实际分工给角色配置读取按钮。页面授权和写按钮均不会自动授予读权。

| 按钮 | 读取动作 | 适用范围 |
| --- | --- | --- |
| 270 | `system:menu:query` | 菜单管理目录、详情和菜单树。菜单页 26 及其维护人员使用 |
| 271 | `system:role:query` | 角色管理页 76 的角色目录和详情。与所需页签权组合授予 |
| 272 | `system:role:menu:query` | 角色功能权限页签。保存仍需 104 |
| 273 | `system:role:dataScope:query` | 角色数据范围页签和枚举选项。保存仍需 100 |
| 274 | `system:role:employee:query` | 角色成员页签、日常和残留分页及兼容列表。新增、单移、批移分别需要 103、102、101 |
| 275 | `system:employee:role:query` | 员工页 46 的角色 ID 和名称字段。资料编辑省略角色列表时保持原关系，实际替换需在锁内复核 275 和相应的新增或单移权限 |

员工分页、消息接收人和选人组件仍可按原有入口查询。无 275 时服务器跳过关联查询并省略两个角色字段。创建员工时可不分配角色。已有 103 的人员使用 `/role/assignable` 获取委派范围内的角色 ID 和名称，使用 `/role/employee/selectedIds/{roleId}` 获取已关联未删除员工的 ID。两者都不返回完整目录或成员资料。旧接口 `/menu/auth/url`、`/role/employee/getRoles/{employeeId}` 仅限管理员。

成员分页必须指定有效格式的正整数角色 ID，数字和十进制字符串均可。默认排除已删除员工，保留并标记停用员工。切换到残留关联时传 `residual=true`，只返回已删除或缺失员工的 ID，可按 ID 搜索。所有关联解除后才可删除角色。停用、软删不会自动清理关联。重新启用后按保留的授权重新登录。

角色新增绑定仅接受启用且未删除的员工。批量分配按员工 ID 排序锁定目标，再在原有授权写锁内核对新增差集、本人回避、菜单及范围上限。停用人员的原绑定可保留或移除。

### 如何修改接口

1. 先确认入口身份、动作、对象范围及拒绝结果，再更新矩阵。禁止通过读取待测注解生成预期。新增动作需同时评审菜单和前端权限。若接口数或动作数变化，同步复核总数断言及本页统计。
2. [入口测试](../../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java) 自动发现应用控制器，将 Spring MVC 实际注册的映射与矩阵双向比对，核对处理方法及公开、管理员、动作声明。新控制器如依赖新的服务，在测试中补充相应替身。
3. [MVC 测试配置](../../server/src/test/java/org/openats/infrastructure/security/AuthorizationMvc.java) 使用实际过滤链、员工身份加载和方法授权，用虚构接口参数隔离 DTO 校验，在授权完成后、控制器方法体执行前停止。允许时必须到达指定处理方法且无拒绝响应。拒绝时必须未到达该方法且无业务数据，分别断言 30007（无效会话）、30005（无权限）、30008（账号不可用）。
4. [个人身份测试](../../server/src/test/java/org/openats/infrastructure/security/PersonalAccessTest.java) 实际调用 11 个个人接口的控制器，检查传给服务的操作人、接收人、员工或表格标识。资源规则变更应另补服务测试，可参照[角色委派](../../server/src/test/java/org/openats/modules/permission/role/service/RoleGrantTest.java)、[文件归属](../../server/src/test/java/org/openats/modules/file/service/FileAccessTest.java)和[配置访问](../../server/src/test/java/org/openats/modules/system/config/service/ConfigAccessTest.java)。

矩阵最后两列标记验证层次和代表用例。每行都要有可执行的用例引用。Java 校验引用及所有接口生成的权限说明，Python 比对矩阵与种子菜单，聚合脚本再用本次 Surefire 报告核对入口执行数和每个引用方法的通过记录。测试使用替身时只证明调用范围和参数，其他验证以用例中的实际断言为准。

### 共享查询与管理操作的回归范围

下表保留前一轮 35 个读取与验证码入口的分组，实际权限以当前[授权矩阵](../../server/src/test/resources/security/api-authorization.md)为准。

| 原只测入口的功能 | 数量 | 进入控制器之后还需核对的行为 |
| --- | ---: | --- |
| 登录验证码、员工验证码 | 2 | 公开和员工入口分别发码。只返回图片、标识、有效期，Redis 中两个不同的键都有正的剩余有效期。匿名访问员工入口不产生新记录 |
| 登录二次验证、密码复杂度、接口清单、数据范围选项 | 4 | 两个开关的四种组合分别返回对应布尔值，完整策略仍限管理员。接口清单排除公开路由，范围选项核对类型和顺序 |
| 部门树及列表、员工分页及两种列表、职务选项 | 6 | 部门层级和负责人、子部门与直属成员、停用筛选、逻辑删除、响应字段 |
| 菜单列表、详情及树，角色详情及列表，角色勾选菜单、范围、成员分页、成员列表、员工勾选角色 | 10 | 无相应授权时拒绝读取管理配置。按目标 ID 核对结果、选中项和层级，区分停用菜单与可选菜单 |
| 共享字典目录及字典项 | 2 | 目录只返回启用字典。字典项保留字典和条目各自的停用标志 |
| 登录失败记录、完整安全策略、职务分页、心跳 | 4 | 普通员工拒绝，管理员读取。分别核对锁定及日期、策略内容、职务过滤、心跳日期与关键字 |
| 登录日志、操作日志分页及详情 | 3 | 管理查询可按指定用户筛选，个人查询仍绑定本人和用户类型。列表与详情动作分开，缺失详情按原约定返回 |
| 文件、消息管理分页 | 2 | 文件可跨所有者搜索，列表不签发下载地址。消息按接收人、类型及已读状态筛选，查询不改变已读状态 |
| 字典分页、指定字典的字典项 | 2 | 两个动作分别授权，状态、关键字和字典 ID 决定查询结果 |

[管理权限回归](../../server/src/test/java/org/openats/infrastructure/security/PermissionAccessPostgresTest.java)在相同会话中验证授权前后变化，核对停用与残留成员的分页范围、角色删除约束及新增分配的状态检查。

原先只验证局部分支的 7 项写入均使用[隔离测试环境](../../server/src/test/java/org/openats/infrastructure/security/ManagementPostgresFixture.java)。测试通过 Spring 方法授权代理调用控制器，使用实际服务、事务和 MyBatis 映射，再通过独立 JDBC 连接核对提交结果及受影响的行。入口测试另行验证 HTTP 授权。

| 写入 | 允许、拒绝与副作用 |
| --- | --- |
| [新增员工、启停、批量逻辑删除](../../server/src/test/java/org/openats/infrastructure/security/OrganizationAccessPostgresTest.java) | 新增可不分配角色，分配时核对成员新增动作及委派上限，混合非法分配整体回滚。启停、批删后验证目标账号的 Redis 会话撤销及其他员工会话保留 |
| [批量新增、单条移除、批量移除角色成员](../../server/src/test/java/org/openats/infrastructure/security/PermissionAccessPostgresTest.java) | 锁内复核当前授权，禁止新增本人，校验委派菜单与范围，区分单移和批移，重复操作不改写保留关系 |
| [新增配置](../../server/src/test/java/org/openats/infrastructure/security/SupportAccessPostgresTest.java) | 普通键新增及缓存刷新、大小写重复键、保留键缺失与已存在两种情况，非管理员拒绝后数据不变 |

## 招聘数据授权边界

按[产品定义](../product/definition.md)第 1 节和第 5 节，以下是后续招聘接口的设计与验收约束。本轮没有创建招聘模块、表、菜单或角色。

| 场景 | 允许 | 拒绝 |
| --- | --- | --- |
| R01 系统管理员、R02 招聘管理员 | 按各自授权维护系统或业务配置 | 单凭管理员标志读取候选人、查看薪资、导出明细或给自己追加业务权限 |
| 同一员工兼任两个职位的协作者 | 同一有效授权同时覆盖目标、动作、组织和任务时执行 | 将职位甲的编辑动作与职位乙的只读范围拼接 |
| 查询、文件和批量处理 | 列表与详情沿用相同对象范围，逐项核对允许字段及动作 | 用页面可见性替代附件下载或导出授权，批量操作跳过单条校验 |

管理端 `PermissionChecker.has` 的管理员规则维持原状。今后的招聘服务需独立核对对象和字段，拒绝不应产生写入或导出副作用。

## 本地复测

从项目根目录运行。完整测试需要 PATH 中有 `redis-server`、PostgreSQL 16 的 `initdb` 和 `pg_ctl`。测试使用回环地址、随机端口、独立密码和临时目录。只在临时实例中导入同级 `database/baseline.sql`，不使用现有开发库。前端测试使用 Node.js 24。

具备 Maven 离线缓存、已安装 web 依赖及[数据库测试虚拟环境](../../database/README.md)时，可以在 PowerShell 7 运行 `pwsh -File scripts/check-regression.ps1 -Python (Resolve-Path .runtime/venv/Scripts/python.exe).Path`。脚本聚合临时后端构建、全部 Node 测试、迁移检查和 Python 初始化测试。返回码 1 表示失败，2 表示存在跳过或缺少预期套件。前端类型检查和生产构建单独执行。

```powershell
python -X utf8 -B scripts/check_migration.py
Push-Location server
mvn clean package
mvn dependency:tree
Pop-Location
Push-Location web
npm ci --ignore-scripts
npm run typecheck
node --test tests/*.test.mjs
npm run build
Pop-Location
```

- [启动注册测试](../../server/src/test/java/org/openats/infrastructure/security/StaffSecurityRegistrationTest.java) 验证过滤链、Servlet 注册和方法鉴权。
- [请求生命周期测试](../../server/src/test/java/org/openats/infrastructure/security/StaffSecurityWebTest.java) 在同一个工作线程验证身份隔离、异常清理及重派发时会话失效。
- [业务身份测试](../../server/src/test/java/org/openats/infrastructure/security/StaffIdentityConsumersTest.java) 验证菜单操作人、防重复提交、本人数据范围和延迟审计。
- [登录流程测试](../../server/src/test/java/org/openats/modules/auth/login/controller/LoginFlowTest.java) 贯通登录、获取资料、注销与失效。
- [异常响应测试](../../server/src/test/java/org/openats/infrastructure/security/StaffSecurityErrorsTest.java) 对照过滤链、MVC、服务拒绝与已提交的文件流。[前端回归](../../web/tests/private-images.test.mjs) 覆盖 JSON、Blob、延迟响应和重登。
- 在 server 目录单独运行 `mvn "-Dtest=ManagementAccessTest,PersonalAccessTest" test` 可复测全部入口与个人身份绑定。
- 在 server 目录运行 `mvn "-Dtest=ManagementAccessTest,*AccessPostgresTest" test` 可复测入口及本轮 42 个接口的新增用例。需要隔离 PostgreSQL 和 Redis，完整引用核对仍使用聚合脚本。
- [迁移记录](../archive/foundation/migration-result.md) 记录实际构建、隔离浏览器联调和未覆盖范围。

### 招聘操作审计与异常处理

带 AuditedAction 的控制器在方法授权外层观察结果。每次处理生成独立的 X-Audit-Id 响应头，供授权人员在操作日志 content 中按 traceId 查询。编号用于诊断，不能代替业务 requestId 或身份验证。登录前的安全过滤器拒绝不属于此范围。

- 操作记录保留主体、模块、动作、时间、匹配的路由和结果。从已绑定命令及成功回执只读取允许的 Long 型资源编号及版本，不递归读取列表。记录中的输入编号是请求所指的对象，不证明该对象存在或授权成功。
- 正常返回只保存结果码。方法授权拒绝、请求绑定失败和未处理异常只保存异常类型。绑定失败使用匹配路由模板，避免保存未经校验的路径。参数、请求正文、核验依据、客户端原始 User-Agent、响应数据和异常消息不写入招聘操作日志。
- 日志异步落库。审计关联标识不代表写入已持久化，权威办理事实以业务事务内的回执、版本和历史为准。客户端遇到网络错误可以重试，明确拒绝后应清除旧对象并重新加载权限范围。
