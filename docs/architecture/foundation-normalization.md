# OpenATS 基础工程规范化

**范围**　管理后台，单个 Maven 工程、一个启动类、一个可执行 JAR。后端按业务域组织代码，保留 HTTP 路径、请求与响应字段、权限标识和业务表字段。原项目只读。当前数据库为 PostgreSQL，基线只用于新库。

下表记录首次基础工程迁移的历史快照。当前后端包名见第 1 节，前端目录对应关系见第 3 节。

| 核对项 | 规范化前 | 规范化后 |
|---|---:|---:|
| 业务模块直接导入其他模块内部类 | 39 | 0 |
| 其中跨域 DAO 导入 | 4 | 0 |
| 公共层、基础设施反向导入业务域 | 11 | 0 |
| 按公开 api 跨域导入 | 0 | 25 |
| Java 主源码 / Vue 单文件组件 | 328 / 109 | 341 / 96 |
| 方法级映射 / 权限注解 | 95 / 42 | 95 / 42 |

导入按源码 import 行统计。架构测试另查编译后的实际类型依赖。95 个方法级映射、42 条权限注解与快照逐项相同，继承的 `/support` 前缀不变。单纯文件数没有作为裁剪目标。

## 1. 目录和文件名

```text
server/
  pom.xml
  src/main/java/org/openats/
    OpenAtsApplication.java
    common/                 注解、常量、枚举、异常、模型、响应、工具和校验
    infrastructure/         数据库、缓存、Redis、日志、安全、序列化和 Web 等技术适配
    modules/<域>/
      api/                  跨模块契约、数据快照、事件
      <功能>/               域内有多个功能时再分
        controller/         HTTP 入口
        service/            用例、校验和业务编排
        mapper/             本域数据访问
        entity/             持久化实体
        dto/                请求参数
        vo/                 业务响应
        enums/  constant/   枚举和常量
        converter/          按需提供对象转换
  src/main/resources/mapper/<域>/<功能>/  与接口同名的 Mapper XML
  src/test/java/org/openats/       架构、凭据、权限、会话测试
web/src/
  views/<域>/               页面及其私有 components
  api/<域>/                 HTTP 调用
  components/{common,<域>}/ 复用组件
  store/  constants/        按所属域归档，界面状态放 ui
  router/  layout/          导航、布局与菜单
  types/  styles/           类型与主题
```

- Java 包名用小写英文，业务名用单数。类型用 PascalCase，与文件名一致。按需建包，单一功能直接分层，如 `file/service/FileService.java`。多功能域按 `业务域/功能/职责` 分层，如 `organization/employee/service/EmployeeService.java`。
- 请求按主体、操作对象、操作和类型命名，如 `EmployeeCreateDTO`、`EmployeeRoleUpdateDTO`、`EmployeeQueryDTO`。响应使用 `EmployeeVO` 等业务类型，统一外层为 `common.response.ApiResponse`。实体、枚举、常量、工具分别用 `Entity`、`Enum`、`Constants`、`Utils` 后缀。取消业务包中的 `domain`、`form`、`manager` 层。
- 事务和批量写入仍由独立的 `repository` 类承担，如 `EmployeeRepository`。登录、部门和字典缓存归各自的 `cache` 包，心跳调度归 `system.health.scheduler`。普通业务直接使用具体 Service 类，多实现或跨域契约再引入接口。
- XML 目录跟随域和功能，省略末尾的 Java `mapper` 包。如 `organization/employee/mapper/EmployeeMapper.java` 对应 `mapper/organization/employee/EmployeeMapper.xml`。单一功能直接放在 `mapper/file`。22 个 Mapper 接口中 21 个有 XML，邮件模板直接用 BaseMapper。热加载 XML 放 `mapper/reload`，接口归 infrastructure。
- 跨域只访问 `api` 中的公开类型或订阅其中声明的事件。跨域 DTO 也放在 `api`，如 `system.api.SecurityPolicyDTO`。组织实体、密码哈希和持久层不进入登录资料快照。公共层和基础设施不依赖业务域。
- Vue 和 TS 文件用小写连字符。列表用 `employee-list.vue`，表单用 `employee-form.vue`，请求用 `employee-api.ts`。目录入口可用 `index.vue`，根组件保留 `App.vue`。菜单标题、URL、权限串和磁盘路径分别维护。
- 例子从 `web/src/views/organization/employee/employee-list.vue` 经 `web/src/api/organization/employee-api.ts` 到 `POST /employee/query`，再由组织域查员工并经 EmployeeRoles 批量补充角色。

## 2. 原 39 处内部引用如何替换

| 原调用方 | 条数 | 现有边界 |
|---|---:|---|
| DataScopeViewService | 3 | EmployeeDirectory 查询员工、部门树与部门成员 |
| RoleEmployeeController、RoleEmployeeDao、RoleEmployeeService | 5 | 本域 RoleMemberVO 承接查询，EmployeeDirectory 批量补部门名 |
| FileService | 1 | 文件校验归 file，策略参数由 system.api.SecurityPolicy 提供 |
| LoginResultVO、LoginManager、LoginService | 18 | EmployeeDirectory、EmployeeCredentials、EmployeeAccess、MenuItem、AvatarUrls、LoginCodeSender |
| AdminProtectController、Level3ProtectConfigService | 4 | 策略读取与持久化收归 system，认证模块通过 SecurityPolicy 访问 |
| EmployeeController | 1 | 只读安全策略契约 |
| EmployeeManager、EmployeeService | 7 | EmployeeRoles、EmployeePasswords、EmployeeChanged，组织域不依赖权限和身份实现 |
| **合计** | **39** | **删除 legacy-imports.txt，不再允许内部类例外** |

之前未进入清单的 11 条反向引用来自 FileConfig、HeartBeatConfig、OperateLogAspectConfig、TokenConfig、AdminInterceptor 和 AdminRequestUtil。各配置和会话适配现在跟随所属模块。

**编译依赖**　箭头指向提供 api 的模块。这里仅统计域间依赖。

```text
auth         → permission, organization, file, notification, system
permission   → organization
organization → system
file         → system
audit, notification, system → 无其他业务域依赖
```

**运行时协作**　organization 定义 EmployeeRoles 与 EmployeePasswords，permission 和 auth 分别实现。员工与角色修改共用事务。资料变动通过 EmployeeChanged 清缓存，停用与删除还会注销会话。监听器在有事务时提交后执行，非事务发布时立即执行。该事件仅在进程内传递。

**启动依赖**　配置缓存初始化会查询数据库并触发数据范围拦截器。员工目录只负责读取，凭据校验放到 EmployeeCredentialService，避免目录初始化反向触发密码策略。保持 Spring 默认循环依赖检查。

**SQL 边界**　RoleEmployeeMapper.xml 的 selectRoleEmployeeByName、selectEmployeeByRoleId 保留两条只读员工联查，用于保持关键词、分页和原有成员查询语义。映射使用权限域自己的响应类型，去掉密码、备注和更新时间列。未改变表结构或将员工写权限交给权限域。ArchUnit 无法替代 SQL 和 Spring 启动验证。

## 3. 前端迁移与兼容

前端 `views` 和 `api` 使用与后端一致的业务域名称。浏览器 URL、权限键和 HTTP 接口保持原值。具体约定见[前端开发规范](../ai-rules/web.md)。

| 前端目录 | 后端 modules 下的对应位置 | 管理内容 |
|---|---|---|
| auth | auth | 登录、个人中心、登录日志、失败记录 |
| organization | organization | 员工、部门、内部职务 |
| permission | permission | 角色、菜单、数据范围 |
| system | system | 参数、字典、安全策略、列配置 |
| file、notification | file、notification | 文件、消息 |
| audit | audit | 操作记录、脱敏 |
| system/health | system/health | 服务心跳 |
| workspace、error | 无独立业务域 | 工作台和错误页 |

`router/legacy-views.json` 将最初的 13 个 component 和此后移动的 9 个基线路径直接映射到最终文件。其余 4 个基线路径直接匹配现有文件。无需修改数据库或重导基线。外链仍跳过。未验证自定义菜单与非基线页面。

清理旧 system、support、framework 目录，Smart 前缀、历史品牌样式、推广信息、演示待办、失效声明、未使用模型和编辑器等组件。复查实际导入和动态路由后，移除未接入的旧菜单树、字典控件、枚举控件、文件预览副本、表头、字符串工具和部门子列表。员工页面与调部门弹窗继续复用部门树，去掉不再挂载的子列表及其事件监听。移除 wangEditor 的两个包、decimal.js、v-viewer。继续使用 Ant Design Vue 图标与 Less。保留 MIT 与第三方许可说明、旧 HTTP 路径、权限串、数字枚举、加密协议常量及员工职务兼容逻辑。

### 前端类型约定

- `web/src/types/api-types.ts` 定义通用响应、分页和表单草稿。按功能归类接口模型，例如 `organization/employee-types.ts`、`permission/menu-types.ts`、`auth/login-types.ts`。同名资源的列表、授权树和编辑表单按各自字段建模。
- `web/src/api` 对照后端请求和返回值声明参数与泛型。页面在接口边界转换日期、布尔值和数字枚举，文件下载单独保留 Blob 和响应头。
- 标明可空值、数组元素、组件实例和事件参数。组件挂载前先判空，外部数据与异常先判断类型再读取。新增第三方库优先使用随包或配套的类型声明。

## 4. 验证入口

从根目录运行 `python scripts/check_migration.py`，有相邻上游目录时同时验证 1,019 个文件的哈希。在 server 执行 `mvn clean package`，在 web 执行 `npm ci --ignore-scripts`、`npm run typecheck`、`npm run build`。生产构建和严格类型检查分别记录。

动态验收使用虚构账号和独立 PostgreSQL、Redis。先检查错误登录、无会话访问、正确登录和菜单刷新，再测试角色替换成功、冲突回滚、普通账号拒绝以及会话注销。结果及尚未覆盖的风险见[迁移记录](../archive/foundation/migration-result.md)。
