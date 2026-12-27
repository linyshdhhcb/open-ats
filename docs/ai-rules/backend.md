# Java 与 Spring Boot 后端

改动前从一个调用点向下追到实际存储或事件消费方。只改文案无需阅读本页。

## 先确定归属

[构建定义](../../server/pom.xml)使用 Java 17、Spring Boot 3.5.16、MyBatis-Plus 和 Spring Security。即使用 JDK 21 构建，源码仍须满足 release 17。单入口 [OpenAtsApplication](../../server/src/main/java/org/openats/OpenAtsApplication.java)，不增加子 POM、独立启动器或分布式依赖来解决包边界。

采用模块化单体，先按业务域归类，再按功能和职责分层。目录与[基础工程规范](../foundation-normalization.md#1-目录和文件名)一致。

```text
server/src/main/java/org/openats/
├── OpenAtsApplication.java
├── common/                  公共类型、校验和工具
├── infrastructure/          技术组件与框架适配
└── modules/                 业务模块
    ├── auth/                登录、会话、验证码、登录记录
    ├── permission/          角色、菜单、数据范围
    ├── organization/        员工、部门、内部职务
    ├── system/              配置、字典、安全策略、表格偏好、运行健康
    ├── audit/               操作审计、数据脱敏
    ├── file/                文件管理与存储
    └── notification/        站内消息、邮件
```

- `common` 包含 `annotation`、`constant`、`enums`、`exception`、`model`、`response`、`util`、`validation`。不引用 `infrastructure` 或业务模块。
- `infrastructure` 包含 `cache`、`config`、`database`、`handler`、`logging`、`redis`、`reload`、`security`、`serialization`、`web`。不依赖业务模块，业务编排留在所属域。
- 新增业务放在 `org.openats.modules.<业务域>`。规划中的招聘域为 `candidate`、`opening`、`application`、`interview`、`offer`，按实际用例创建。内部职务 `organization.position` 与招聘职位 `opening` 分开。
- 登录、组织、权限通过公开契约协作。环境密钥不进业务字典，文件访问必须校验权限，审计日志不记录完整请求、响应、简历或凭据。

## 业务目录与包名

包名用小写英文，业务名用单数，只用通用缩写。禁止拼音、驼峰、下划线和连字符。业务包原则上不超过 `modules.<业务域>.<子业务>.<职责>`。单一功能可省略子业务，如 `modules.file.service`。按需创建目录，禁止空目录占位。

以组织域为例，`api` 放在域根，员工相关代码集中在 `employee` 下。

```text
modules/organization/
├── api/                     跨域接口、数据快照和事件
├── department/              部门
├── position/                内部职务
└── employee/                员工
    ├── controller/          HTTP 入口
    ├── service/             授权、校验与业务编排
    ├── mapper/              数据访问
    ├── repository/          独立事务写入或批量持久化
    ├── entity/              数据库实体
    ├── dto/                 请求参数
    └── vo/                  业务响应
```

- 需要时增加 `converter`、`enums`、`constant`、`cache` 等职责包。禁止恢复 `domain` 中间层、`form` 或通用 `manager` 层。新增职责包或后缀前先确认现有分类无法表达其用途。
- 普通业务直接使用具体 Service 类，优先构造器注入。多实现或跨域契约再抽取接口。不要机械创建接口、实现、仓储、转换器全套类。
- 保留需要 Spring 代理的独立调用边界。例如员工事务写入放在 `employee.repository.EmployeeRepository`，会话撤销由 `auth.login.service.StaffSessionRevocation` 在事务提交后处理，心跳调度放在 `system.health.scheduler.HeartbeatScheduler`。

## Java 文件命名

公开类型用大驼峰（PascalCase），文件名与类型名完全一致，包括大小写。请求类型按**业务主体 + 操作对象 + 操作 + DTO** 命名，没有独立操作对象时省略该段。避免含义模糊的 `Base`、`Common`、`Helper`、`Manager`。下表为命名示例，按实际用途选用。

| 职责 | 命名规则 | 示例 |
| --- | --- | --- |
| 控制器、业务服务 | `XxxController`、`XxxService` | `EmployeeController`、`EmployeeService` |
| 数据访问、仓储、实体 | `XxxMapper`、`XxxRepository`、`XxxEntity` | `EmployeeMapper`、`EmployeeRepository`、`EmployeeEntity` |
| 新增、修改、查询 | `XxxCreateDTO`、`XxxUpdateDTO`、`XxxQueryDTO` | `EmployeeCreateDTO`、`EmployeeUpdateDTO`、`EmployeeQueryDTO` |
| 专项操作 | `<主体><对象><操作>DTO` | `EmployeeRoleUpdateDTO`、`EmployeeAvatarUpdateDTO`、`EmployeePasswordUpdateDTO`、`EmployeeProfileUpdateDTO`、`EmployeeDepartmentBatchUpdateDTO` |
| 通用、详情、列表响应 | `XxxVO`、`XxxDetailVO`、`XxxListVO` | `EmployeeVO`、`EmployeeDetailVO`、`EmployeeListVO` |
| 转换器、枚举、常量 | `XxxConverter`、`XxxEnum`、`XxxConstants` | `EmployeeConverter`、`LoginDeviceEnum`、`StaffCacheConstants` |
| 配置、配置属性 | `XxxConfig`、`XxxProperties` | `RedisConfig`、`FileProperties` |
| 工具、异常 | `XxxUtils`、`XxxException` | `TextUtils`、`BusinessException` |
| 过滤器、监听器、定时调度 | `XxxFilter`、`XxxListener`、`XxxScheduler` | `StaffBearerFilter`、`WebServerListener`、`HeartbeatScheduler` |
| 测试 | `XxxTest` | `EmployeeCredentialServiceTest` |

同类请求统一使用 `DTO`，不混用 `Form`、`Request`。跨域公开 DTO 放在域级 `api`，如 `system.api.SecurityPolicyDTO`。业务响应使用 `VO`，不直接返回实体。测试在 `server/src/test/java` 下镜像被测类的包路径。

## 新业务垂直切片

以规划中的 `opening` 为例，按[单工程架构与命名](../smart-admin-review.md#5-单工程架构与命名)组织代码。

1. `controller/OpeningController` 接收 `dto/OpeningCreateDTO`，使用 Jakarta 校验，识别受信主体并委托用例。拒绝客户端代填操作者、审核结果等服务端决定的字段。新增写操作不用 GET。
2. `service/OpeningService` 负责目标资源授权、状态校验、事务和业务结果。`entity/OpeningEntity` 留在域内。
3. `mapper/OpeningMapper` 使用 `@Mapper`，确保启动类的 `@MapperScan` 能识别。值用绑定参数，动态排序限定列与方向。
4. `vo/OpeningDetailVO` 只含授权字段。管理端统一使用 [ApiResponse](../../server/src/main/java/org/openats/common/response/ApiResponse.java) 和 [PageResult](../../server/src/main/java/org/openats/common/response/PageResult.java)。核对[异常处理](../../server/src/main/java/org/openats/infrastructure/handler/GlobalExceptionHandler.java)与[客户端](../../web/src/api/http-client.ts)，不要返回内部堆栈。

## Mapper XML 与兼容性

- XML 放在 `server/src/main/resources/mapper/<业务域>/<子业务>/`，省略 Java 路径末尾的 `mapper`。单一功能省略子业务。例如 [EmployeeMapper.java](../../server/src/main/java/org/openats/modules/organization/employee/mapper/EmployeeMapper.java) 对应 [mapper/organization/employee/EmployeeMapper.xml](../../server/src/main/resources/mapper/organization/employee/EmployeeMapper.xml)，`OpeningMapper.java` 对应 `mapper/opening/OpeningMapper.xml`。
- XML 与接口同名，`namespace` 等于接口全限定名，语句 ID 对应方法名。仅使用 `BaseMapper` 时无需创建空 XML。
- 目录调整或改名时同步核对导入、XML 类型引用、Bean 名、切面表达式、反射、缓存序列化和测试。保持业务逻辑、表结构、接口路径、HTTP 方法、JSON 键、错误码、权限串及 SQL ID 不变。既有 GET 写接口等问题单独设计兼容迁移。

## 跨域依赖要看编译方向

[架构测试](../../server/src/test/java/org/openats/ArchitectureTest.java)检查实际类型依赖、模块环和 XML。调用方向与编译依赖可能不同。禁止循环依赖、跨域引用 Mapper、实体或内部服务。跨域只使用公开 API 或其中声明的事件。

- 同步协作示例：[organization.api.EmployeeRoles](../../server/src/main/java/org/openats/modules/organization/api/EmployeeRoles.java) 定义所需能力，[permission 的 EmployeeRoleAdapter](../../server/src/main/java/org/openats/modules/permission/role/adapter/EmployeeRoleAdapter.java) 实现并维护角色关联。组织域无需反向引用权限域的内部类。
- [EmployeeService](../../server/src/main/java/org/openats/modules/organization/employee/service/EmployeeService.java) 发布 [organization.api.EmployeeChanged](../../server/src/main/java/org/openats/modules/organization/api/EmployeeChanged.java)，[StaffSessionRevocation](../../server/src/main/java/org/openats/modules/auth/login/service/StaffSessionRevocation.java) 仅在 `revokeSessions=true` 时撤销会话。跨域事件放在域级 `api` 或其子包。公开签名不泄露实体或内部枚举。
- 不用 @Lazy、字符串反射、复制 SQL 或新白名单隐藏依赖。ArchUnit 不证明 SQL 中每张表都归本域，人工检查表名、联表、批量写和缓存键。

## PostgreSQL、分页和查询次数

- [基线](../../database/baseline.sql)只导入新建空库。已有库按[升级说明](../../database/README.md#升级已有的-openats-库)使用增量脚本。例如 [001](../../database/migrations/001_management_read_permissions.sql) 仅增加读取按钮 270–275，不自动给角色授权或清除成员。核对既有通配授权、冲突回滚、重复执行、旧库升级与新库结果一致性。脚本提交与目标库执行分开记录。
- 用项目的 PostgreSQL 16 验证真实 SQL。核对布尔参数、显式插入 ID 后的序列起点、大小写查询与 `lower` 唯一索引、业务时区和日期结束日全天。保留值绑定，不能直接拼接客户端列名、方向或条件。
- 分页复用 [PageQueryDTO](../../server/src/main/java/org/openats/common/model/PageQueryDTO.java) 和 [PageQueryUtils](../../server/src/main/java/org/openats/common/util/PageQueryUtils.java)。用 `sortableColumns()` 限定当前查询可排序的列。测空值、页数与偏移上限、非法排序、重复关联、跨页稳定性。记录与总数应用同一组授权和过滤条件。
- 例如[角色成员查询](../../server/src/main/java/org/openats/modules/permission/role/dto/RoleEmployeeQueryDTO.java)必须给出正整数角色 ID。缺失或格式错误应拒绝，不能退化为全量查询。残留模式仅按员工 ID 排序，不能沿用普通成员的资料列。
- 列表按页批量加载必要关联，无字段权限或空页时避免额外查询。优化前后使用同一夹具、权限、分页和缓存条件，分别记录 SQL 次数、耗时、返回键及行数。区分逐行重复查询和[必须保留的授权复核](access.md#身份查询与撤权)。

## 事务失败时验证什么

将需要原子成功的写入放在同一可被代理调用的用例边界。确认异常是否触发回滚，避免写入后捕获异常只返回失败响应。外发、通知和缓存失效明确提交时机及重试行为。现有员工事件监听启用 `fallbackExecution`，事务提交后处理，回滚不执行，无事务时直接处理。监听失败无法回滚已提交的业务数据，验证部分失败及重试行为。

最低验证包含一次成功、一次不允许的操作、一次中途失败。涉及重复提交时增加并发或重放。断言最终状态、记录数和外部调用次数。检查[验证清单](verification.md)。在 `server` 执行 `mvn clean package`，将测试覆盖和未验收项记入[迁移记录](../migration-result.md)。
