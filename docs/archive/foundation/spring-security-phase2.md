# Spring Security 第二阶段

> 本文记录第二阶段的历史状态。当前架构及复测命令见[Spring Security 使用说明](../../architecture/spring-security.md)。

**当时的启动行为**　从 IDEA 或 JAR 启动后，员工端统一走 Spring Security。已有 Sa-Token 登录需要重新登录一次。前端继续使用 `Authorization: Bearer <token>` 和原有业务码，不需要改启动参数、执行 SQL 或清空 Redis。两个版本的令牌不能互认，部署切换时应保持各节点版本一致。

## 第二阶段的鉴权流程

| 环节 | 入口与约束 |
| --- | --- |
| 启动 | [员工认证配置](../../../server/src/main/java/org/openats/modules/auth/config/StaffAuthenticationConfiguration.java) 导入[过滤链和方法鉴权](../../../server/src/main/java/org/openats/infrastructure/security/config/StaffSecurityConfiguration.java)。Boot 将过滤链注册到 Servlet。禁用默认用户、表单登录、Basic 登录和 Cookie 身份。 |
| 登录 | [LoginService](../../../server/src/main/java/org/openats/modules/auth/login/service/LoginService.java) 完成设备、验证码、账号、二次认证、限次与密码校验后签发会话。公开入口仍是 `POST /login`，以及 `GET /login/getCaptcha`、`GET /login/getTwoFactorLoginFlag`、`GET /login/sendEmailCode/{loginName}`。文档保持默认关闭，只有显式启用的开发或测试环境才放行文档查询。 |
| 会话 | [RedisStaffSessions](../../../server/src/main/java/org/openats/infrastructure/security/session/RedisStaffSessions.java) 使用单机 Redis 和独立的 `<项目>:<环境>:staff-session:v1:` 键。每类设备一份会话，令牌随机生成，服务端只保留摘要。默认最长 30 天，空闲期限按当前安全策略执行。退出只注销当前会话，员工变更要求撤销时提交后清除该员工所有设备会话，回滚不清除。 |
| 身份 | [StaffBearerFilter](../../../server/src/main/java/org/openats/infrastructure/security/authentication/StaffBearerFilter.java) 校验请求头并建立身份。[StaffIdentityService](../../../server/src/main/java/org/openats/modules/auth/login/service/StaffIdentityService.java) 从组织和权限模块的公开接口读取账号状态与当前授权。业务通过 `RequestUser` 和 `PermissionChecker` 获取当前员工，原始令牌不进入主体或资料缓存。 |
| 授权 | 14 个控制器、43 处 `@PreAuthorize` 复用 40 个原权限码。`@AdministratorOnly` 覆盖 10 个管理员专用方法。文件归属、敏感配置、密码重置和角色委派仍在服务层检查，写入角色授权前在事务锁内重新核对。菜单权限模式仍为数字 `1`。 |
| 前端 | [HTTP 客户端](../../../web/src/api/http-client.ts) 对普通 JSON 和下载、预览中的 JSON Blob 统一处理。30005 提示权限不足，保留登录。30007、30008、30012 处理失效和超时，退出前复核请求所属会话，迟到的响应、定时器和弹窗不会注销新会话。 |

## 过渡期处理

第二阶段保留了 Sa-Token 1.44.0 的依赖、配置、拦截器及其测试，禁用了自动装配。第三阶段已删除这些过渡组件，相关改动见[迁移记录](migration-result.md)。

## 可重复验证

在项目根目录运行，后端测试使用 PATH 中的 `redis-server` 启动临时实例。缺少可执行文件时核对跳过项。前端测试使用 Node.js 24。

```powershell
python -X utf8 -B scripts/check_migration.py
Push-Location server
mvn clean package
Pop-Location
Push-Location web
npm ci --ignore-scripts
npm run typecheck
node --test tests/*.test.mjs
npm run build
Pop-Location
```

[登录流程测试](../../../server/src/test/java/org/openats/modules/auth/login/controller/LoginFlowTest.java) 使用真实控制器、服务代理、过滤链与独立 Redis，模拟账号与外部依赖。[管理权限测试](../../../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java) 在真实方法鉴权之后截断业务执行，验证允许与拒绝。独立数据库、浏览器及未验证范围见[迁移记录](migration-result.md)。
