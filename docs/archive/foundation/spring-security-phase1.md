# Spring Security 第一阶段

> 本文记录第一阶段的历史状态。当前运行方式见[Spring Security 使用说明](../../architecture/spring-security.md)，各阶段验证结果见[迁移记录](migration-result.md)。

**第一阶段的运行方式**　从 IDEA 或 JAR 正常启动时，登录、退出、权限注解与会话管理仍由 Sa-Token 处理。未增加对外接口、配置开关、数据库表或前端改动。现有令牌无需转换。

## 装配边界

- [server/pom.xml](../../../server/pom.xml) 引入 Spring Security Starter。由 Spring Boot 3.5.16 统一管理 Security 6.5.11，含原来单独指定 6.5.1 的 crypto。保留 Sa-Token 1.44.0 与原日志实现。
- [OpenAtsApplication](../../../server/src/main/java/org/openats/OpenAtsApplication.java) 排除默认用户、默认安全链和 Servlet 过滤器自动注册。[StaffAuthenticationConfiguration](../../../server/src/main/java/org/openats/modules/auth/config/StaffAuthenticationConfiguration.java) 和 [StaffSecurityConfiguration](../../../server/src/main/java/org/openats/infrastructure/security/config/StaffSecurityConfiguration.java) 均不参与组件扫描。只有独立测试显式导入装配入口，并向 MockMvc 添加 `springSecurityFilterChain`。
- [infrastructure/security](../../../server/src/main/java/org/openats/infrastructure/security) 负责会话、认证、授权与错误响应。[auth 模块](../../../server/src/main/java/org/openats/modules/auth/login/service) 通过 `EmployeeDirectory`、`EmployeeAccess`、`SecurityPolicy` 和 `EmployeeChanged` 连接员工、权限和策略。基础设施不访问业务数据库或业务模块内部实现。

## 新链已验证的行为

| 环节 | 规则 |
| --- | --- |
| 签发 | `StaffSessions.issue` 只接收已核验的员工 ID 和设备类型。接入时应放在原有密码、验证码、锁定与必要的二次认证通过之后。没有新增可凭员工 ID 登录的 HTTP 接口。 |
| 会话 | 使用随机 32 字节令牌，Redis 仅存令牌摘要和会话元数据。键前缀为 `<项目>:<环境>:staff-session:v1:`。同一员工同类设备仅保留最近签发的会话，其他类型设备独立。Lua 脚本按单机 Redis 设计。 |
| 失效 | `openats.security.session-lifetime-seconds` 默认 2592000 秒，活动不会延长绝对期限。每次校验读取现有空闲超时策略。支持退出当前会话、撤销全部设备。收到要求撤销的员工变更事件时，事务提交后才处理，回滚不处理，无事务则直接处理。 |
| 请求 | 仅接受一个 `Authorization: Bearer <token>` 请求头。无表单登录、Basic 登录或 Cookie 身份。跨域预检使用现有 CORS 配置。 |
| 公开路由 | 仅放行 `POST /login`，以及 `GET /login/getCaptcha`、`GET /login/getTwoFactorLoginFlag` 和 `GET /login/sendEmailCode/{loginName}`。公开请求携带旧令牌时也不建立员工身份。 |
| 身份 | 每个受保护请求先核验会话，再读取员工状态、角色和权限。停用、删除、身份不一致或依赖异常均拒绝访问。同步请求和 MVC Callable 执行结束后清理上下文。 |
| 授权 | `@PreAuthorize("@permission.has('system:employee:update')")` 判断动作权限。`@permission.hasRole(...)` 按角色编码匹配。管理员可通过动作权限检查，管理员专用接口支持类和方法上的 `@AdministratorOnly`。 |
| 响应 | 沿用 HTTP 200 和 `ApiResponse`。无权限 30005，登录状态无效 30007，账号不可用 30008，空闲超时 30012，认证依赖异常 10001。 |

## 独立复测（按当前测试名称）

在 `server` 目录运行。完整构建也会执行这些测试。

```powershell
mvn "-Dtest=StaffSecurityRegistrationTest,StaffSecurityWebTest,StaffSecurityRedisIntegrationTest,StaffIdentityServiceTest,PermissionCheckerTest,RedisStaffSessionsTest,SessionInputTest" test
mvn clean package
```

- [默认链测试](../../../server/src/test/java/org/openats/infrastructure/security/StaffSecurityRegistrationTest.java) 现验证单条 Spring Security 过滤链、方法鉴权和未认证请求拒绝。
- [Web 测试](../../../server/src/test/java/org/openats/infrastructure/security/StaffSecurityWebTest.java) 使用测试控制器验证允许、拒绝、跨域、异常和异步行为。[Redis 联调](../../../server/src/test/java/org/openats/infrastructure/security/StaffSecurityRedisIntegrationTest.java) 连接临时 Redis，用虚构员工、模拟权限和 JDBC 连接验证真实过滤链、会话及 Spring 事务事件。测试路由只存在于 `src/test`。
- 真实 Redis 用例需要 `redis-server` 在 PATH 中。测试以随机端口和临时密码启动仅绑定回环地址的实例，核对进程后使用，结束时关闭。缺少可执行文件会跳过相关用例，验收时核对跳过数。无需本机开发库凭据。
- 本轮实际结果与打包后旧链浏览器验证见[迁移记录](migration-result.md)。

## 第二阶段接入前

1. 将原登录、退出和员工会话撤销接到新接口，保留原有登录前置校验。处理 `StaffRequestContext` 对 `SessionEmployee` 的强制转换，新身份 `StaffPrincipal` 实现通用 `RequestUser`。
2. 核对现有 43 处 Sa-Token 权限注解、公开路径、管理员限制、系统安全策略和接口文档。新链不解析 Sa-Token 注解。全部接入并验证前保持现有隔离。
3. 协调注册新链和停用原 MVC 鉴权拦截器，确保每个请求只经过一套鉴权。新旧令牌格式及 Redis 键相互独立，切换时需明确重新登录或过渡方案。旧依赖清理留到第三阶段。
