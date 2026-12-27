# Spring Security 使用说明

OpenATS 管理端只注册一条 Spring Security 过滤链。IDEA 和 JAR 使用相同的配置。四阶段优化沿用原有令牌格式、会话键和菜单权限编号，无需变更数据库、清空 Redis 或修改启动参数。

## 请求处理

1. [认证配置](../server/src/main/java/org/openats/modules/auth/config/StaffAuthenticationConfiguration.java) 定义公开路由。业务请求仅 `POST /login` 和 `GET /login/getCaptcha`、`GET /login/getTwoFactorLoginFlag`、`GET /login/sendEmailCode/{loginName}` 允许匿名访问。开发或测试环境显式启用接口文档时，另行放行文档读取。
2. [登录服务](../server/src/main/java/org/openats/modules/auth/login/service/LoginService.java) 校验设备、验证码、员工状态、必要的二次认证、登录限制和密码，读取最新资料与菜单后签发会话。[登录响应](../server/src/main/java/org/openats/modules/auth/login/vo/LoginResultVO.java) 保留 `employeeId`、`userId`、`actualName`、`userName` 和部门信息。头像只返回受保护的访问路径。
3. 后续请求使用唯一的 `Authorization: Bearer <token>` 请求头。[认证过滤器](../server/src/main/java/org/openats/infrastructure/security/authentication/StaffBearerFilter.java) 与[员工身份服务](../server/src/main/java/org/openats/modules/auth/login/service/StaffIdentityService.java) 校验会话、账号状态及当前授权。请求主体只存本次请求需要的字段，权限不写入会话。
4. [方法鉴权](../server/src/main/java/org/openats/infrastructure/security/config/StaffSecurityConfiguration.java) 使用 `@PreAuthorize("@permission.has('system:employee:update')")` 等动作规则，管理员专用方法或类使用 `@AdministratorOnly`。服务层仍校验资源归属、操作范围和状态。菜单编号 `1` 代表 Spring Security 权限码。
5. [会话存储](../server/src/main/java/org/openats/infrastructure/security/session/RedisStaffSessions.java) 使用单机 Redis，前缀为 `<项目>:<环境>:staff-session:v1:`，持有令牌摘要。`openats.security.session-lifetime-seconds` 默认 2592000 秒。空闲期限读取当前安全策略。同类设备重登替换原会话，退出只撤销当前会话。改密、停用等事件通过[事务监听器](../server/src/main/java/org/openats/modules/auth/login/service/StaffSessionRevocation.java) 在提交后撤销相关员工全部设备的会话。

[Bearer 请求头解析](../server/src/main/java/org/openats/infrastructure/security/authentication/BearerTokenHeader.java) 由认证、刷新和退出共用。只接受单个 Authorization 头，Bearer 前缀不区分大小写，重复头、空令牌或逗号拼接的凭据按原规则拒绝。登录控制器无需依赖过滤器。原始令牌不放入员工主体或日志。

[登录资料组装](../server/src/main/java/org/openats/modules/auth/login/service/LoginResultAssembler.java) 负责部门、头像、菜单、上次登录信息和改密提示。首次登录通过凭据验证后，按 ID 独立读取当前授权依据。资料组装失败时不清除失败记录、不替换原会话。刷新时复用同次请求的资料和菜单，校验主体后回传原令牌。登录服务继续决定何时签发、撤销会话和记录登录结果。

## 异常响应与前端处理

过滤链通过 [StaffSecurityErrors](../server/src/main/java/org/openats/infrastructure/security/handler/StaffSecurityErrors.java) 处理认证失败和权限拒绝。进入 MVC 后由 [GlobalExceptionHandler](../server/src/main/java/org/openats/infrastructure/handler/GlobalExceptionHandler.java) 统一接收方法或服务抛出的认证与权限异常，并调用相同的业务码映射和响应写入方法。已有的参数校验及服务直接返回的业务错误仍保留自己的处理规则。

| 情况 | 业务码 | [前端客户端](../web/src/api/http-client.ts)的处理 |
| --- | ---: | --- |
| 缺少动作、管理员资格或文件权限 | 30005 | 提示无权访问，保留当前登录 |
| 缺少有效会话、原会话已注销或被同设备新登录替换 | 30007 | 提示后退出当前登录 |
| 账号已不可用 | 30008 | 提示后退出当前登录 |
| 会话空闲超时 | 30012 | 显示提醒，确认或 3 秒后退出 |
| 认证服务异常、其他未专门处理的异常 | 10001 | 返回通用错误提示，保留当前登录 |

可写响应沿用 HTTP 200 和 `ApiResponse` JSON。权限拒绝不返回业务数据或原异常详情，不跳转登录页。下载成功返回文件流，下载失败时按 JSON 解析 Blob，不生成文件。响应已提交后不再追加错误 JSON。文件归属和权限检查必须在写出字节前完成。旧请求的延迟响应、确认框和定时器只能结束发起该请求时的登录。

## 当前员工与异步请求

员工身份只存于 Spring Security 的 `SecurityContextHolder`。业务代码注入 [CurrentStaff](../server/src/main/java/org/openats/common/model/CurrentStaff.java)，通过 `currentStaff()` 取操作人或 `currentStaffId()` 取员工 ID。两者都由现有的 [PermissionChecker](../server/src/main/java/org/openats/infrastructure/security/authorization/PermissionChecker.java) 实现，与角色、动作和管理员判断共用同一个认证主体。匿名、未认证、主体类型不匹配时均取不到员工，受保护入口仍由过滤链拒绝。

| 执行阶段 | 身份处理与清理 |
| --- | --- |
| 同步请求 | [StaffBearerFilter](../server/src/main/java/org/openats/infrastructure/security/authentication/StaffBearerFilter.java) 验证通过后设置新的上下文。`SecurityContextHolderFilter` 负责请求正常结束、认证失败或异常退出时的清理。公开登录入口忽略附带的旧凭据。 |
| MVC `Callable` | Spring Security 的 `WebAsyncManagerIntegrationFilter` 注册内置拦截器。任务在工作线程使用提交时的身份，返回或抛出异常后清理。不要手工复制身份或原地修改共享的认证对象。 |
| 异步结果重新派发 | `ASYNC` 派发再次经过认证过滤器，复验会话、员工状态与授权。若员工已经退出，返回 30007，不下发已完成的业务结果。已执行的业务操作不会因此回滚。 |
| 审计和后台任务 | [审计切面](../server/src/main/java/org/openats/modules/audit/operation/aspect/OperateLogAspect.java) 在请求线程生成含操作人的日志记录，后台只接收该记录。应用关闭时一并关闭审计线程池。通用线程池、心跳和重载任务不自动继承员工权限。 |

Spring MVC 的 `RequestContextHolder` 仍用于读取审计和防重复提交所需的 HTTP 请求。登录资料快照 `LoginProfile` 供当前请求组装响应，取出后移除，使用前核对认证主体。两者均不提供独立登录身份。以后新增 `@Async`、`DeferredResult` 或自建线程池任务时，应单独明确所需数据和执行时的授权检查，不能假设它们具有 MVC `Callable` 的传递行为。

## 每次请求的查询边界

员工目录只返回 [EmployeeProfile](../server/src/main/java/org/openats/modules/organization/api/EmployeeProfile.java) 所需列，不读取密码散列和凭据 UID。普通员工与管理员均从服务器端的当前目录记录确定状态，调用 [EmployeeAccess](../server/src/main/java/org/openats/modules/permission/api/EmployeeAccess.java) 时传递这条已核验的记录，禁止使用前端提交的账号资料。

| 场景 | 查询方式 | 保留的校验 |
| --- | --- | --- |
| 普通受保护请求 | `authorities` 读取已分配角色 ID、角色码和去重的动作字段，不加载排序导航 | 每个请求重新验证会话、账号、管理员标志和当前授权 |
| 刷新登录资料 | `withMenus` 读取当前角色与完整菜单，从这份菜单解析动作。[LoginProfile](../server/src/main/java/org/openats/modules/auth/login/service/LoginProfile.java) 只在该次请求内传递资料，控制器取出后移除 | 绑定同一个认证主体，核对员工 ID 和状态。响应单独填入令牌、请求信息和受保护头像地址 |
| 登录 | 按登录名定位账号、独立验证密码、验证完成后再按 ID 读取授权依据，完整菜单只查一次 | 各次读取跨越凭据验证步骤。授权加载发生在签发会话前 |
| 分配角色、菜单及数据范围 | [RoleGrantGuard](../server/src/main/java/org/openats/modules/permission/role/service/RoleGrantGuard.java) 在业务事务内另行读取 | 写入前的委派上限、本人回避、角色成员及撤权复核不使用请求内结果替代 |

轻量与完整查询共享[角色菜单范围条件](../server/src/main/resources/mapper/permission/role/RoleMenuMapper.xml)。无角色的普通员工直接返回空授权，无角色的管理员仍读取全部未删除菜单。角色码为空的角色仍按 ID 获取已分配菜单。动作解析沿用 `MenuItem.declaredActions`，保留逗号分隔和授权模式。没有跨请求的身份、菜单或权限缓存。

## 接口授权基线

[管理端接口授权矩阵](../server/src/test/resources/security/api-authorization.md) 是入口回归测试读取的唯一预期清单。它随测试源码一起交付，不进入应用 JAR。HTTP 方法与完整路径模板构成唯一键，保留大小写、路径变量、继承的 `/support` 前缀和旧文件路径。前端暂时没有调用的业务接口也列入矩阵。

| 入口要求 | 数量 | 允许条件 | 需要区分的情况 |
| --- | ---: | --- | --- |
| PUBLIC | 4 | 匿名可进入登录流程 | 登录验证码公开，`/support/captcha` 仍要求员工会话 |
| STAFF | 40 | 已登录且账号有效 | 个人查询和维护使用当前身份。下载与头像还有文件归属检查 |
| ADMIN | 10 | 当前员工有管理员标志 | 安全策略及失败记录 4 条、内部职务管理 5 条、心跳 1 条。职务选项列表属于 STAFF |
| 具体动作 | 43 | 有效员工持有匹配动作，或为管理员 | 配置按键与分页、字典单删与批删、字典项单删与批删共用各自的动作。角色成员单移除和批移除需要不同动作 |

动作入口对应 40 个菜单按钮。[迁移检查](../scripts/check_migration.py) 按矩阵核对基线按钮 ID、类型、API 与 Web 编码和启用状态。管理员通过入口后，角色自授、文件归属等服务规则继续生效。员工目录、角色成员和菜单配置的读取维持现有管理端范围，未来招聘数据的组织、职位、任务和字段权限另行定义。

### 如何修改接口

1. 先确认入口身份、动作、对象范围及拒绝结果，再更新矩阵。禁止通过读取待测注解生成预期。新增动作需同时评审菜单和前端权限。若接口数或动作数变化，同步复核总数断言及本页统计。
2. [入口测试](../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java) 自动发现应用控制器，将 Spring MVC 实际注册的映射与矩阵双向比对，核对处理方法及公开、管理员、动作声明。新控制器如依赖新的服务，在测试中补充相应替身。
3. [MVC 测试配置](../server/src/test/java/org/openats/infrastructure/security/AuthorizationMvc.java) 使用实际过滤链、员工身份加载和方法授权，用虚构接口参数隔离 DTO 校验，在授权完成后、控制器方法体执行前停止。允许时必须到达指定处理方法且无拒绝响应。拒绝时必须未到达该方法且无业务数据，分别断言 30007（无效会话）、30005（无权限）、30008（账号不可用）。
4. [个人身份测试](../server/src/test/java/org/openats/infrastructure/security/PersonalAccessTest.java) 实际调用 11 个个人接口的控制器，检查传给服务的操作人、接收人、员工或表格标识。资源规则变更应另补服务测试，可参照[角色委派](../server/src/test/java/org/openats/modules/permission/role/service/RoleGrantTest.java)、[文件归属](../server/src/test/java/org/openats/modules/file/service/FileAccessTest.java)和[配置访问](../server/src/test/java/org/openats/modules/system/config/service/ConfigAccessTest.java)。

## 本地复测

从项目根目录运行。完整会话测试需要 PATH 中有 `redis-server`。测试会使用回环地址、随机端口、独立密码和临时目录，不需要现有开发库的凭据。前端测试使用 Node.js 24。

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

- [启动注册测试](../server/src/test/java/org/openats/infrastructure/security/StaffSecurityRegistrationTest.java) 验证过滤链、Servlet 注册和方法鉴权。
- [请求生命周期测试](../server/src/test/java/org/openats/infrastructure/security/StaffSecurityWebTest.java) 在同一个工作线程验证身份隔离、异常清理及重派发时会话失效。
- [业务身份测试](../server/src/test/java/org/openats/infrastructure/security/StaffIdentityConsumersTest.java) 验证菜单操作人、防重复提交、本人数据范围和延迟审计。
- [登录流程测试](../server/src/test/java/org/openats/modules/auth/login/controller/LoginFlowTest.java) 贯通登录、获取资料、注销与失效。
- [异常响应测试](../server/src/test/java/org/openats/infrastructure/security/StaffSecurityErrorsTest.java) 对照过滤链、MVC、服务拒绝与已提交的文件流。[前端回归](../web/tests/private-images.test.mjs) 覆盖 JSON、Blob、延迟响应和重登。
- 在 server 目录单独运行 `mvn "-Dtest=ManagementAccessTest,PersonalAccessTest" test` 可复测全部入口与个人身份绑定。
- [迁移记录](migration-result.md) 记录实际构建、隔离浏览器联调和未覆盖范围。
