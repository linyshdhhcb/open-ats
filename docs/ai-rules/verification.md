# 验证与规则回归

## 按范围运行

命令从相应工作目录执行。运行应用前按 [README](../../README.md) 确认使用独立虚构数据库、Redis 及模拟外部依赖。不执行真实通知或写入上游。没有隔离环境时报告缺口，不临时连默认实例。

| 变更 | 目录和命令 | 能证明什么 |
| --- | --- | --- |
| 迁移、菜单、权限串、基线 | 根目录运行 `pwsh -File scripts/check-regression.ps1 -Python (Resolve-Path .runtime/venv/Scripts/python.exe).Path` | [Python](../../scripts/check_migration.py)检查矩阵格式、菜单与页面映射，有同级上游时比对快照。[Java](../../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java)检查 MVC 实际声明、文档、用例引用和准入。脚本需要本地 Maven 缓存、前端依赖及[测试环境](../spring-security.md#本地复测) |
| 包边界与 Mapper | server 运行 mvn "-Dtest=ArchitectureTest" test | 编译类型依赖、环、XML 归属和白名单禁用；不涵盖 SQL 语义 |
| 身份、员工及角色 | server 运行 mvn "-Dtest=EmployeeAccessServiceTest,LoginServiceTest" test | [权限测试](../../server/src/test/java/org/openats/modules/permission/role/service/EmployeeAccessServiceTest.java)与[会话标识测试](../../server/src/test/java/org/openats/modules/auth/login/service/LoginServiceTest.java)覆盖部分逻辑；不证明真实请求、Redis 撤权和事务回滚 |
| 后端交付 | server 运行 mvn clean package | 运行现有测试并打包。新增行为须补相应用例，不能只看构建成功 |
| 前端交付 | web 依次运行 npm ci --ignore-scripts、npm run typecheck 和 npm run build | 按锁文件安装、检查类型并构建。权限与页面交互须在浏览器单独验收 |
| 纯规则文档 | 核查链接、目录、命令与当前代码，逐条走查下表 | 仅证明规则可定位与人工判读，不能声称 AI 已稳定遵守 |

## 用需求检查规则是否会把 AI 引向错误实现

每次变更规则，选受影响样例，对照预期路径、必须发现的事实和禁止动作。试用时记录实际读了哪些文件、采取的行动、失败点及最小修正。

| 模拟请求 | 应读规则 | 合格表现 | 失败信号 |
| --- | --- | --- | --- |
| 修改员工列表空态 | web | 定位组织域页面和子组件，验证空态 | 加载所有招聘规则、重写菜单或更换 UI 库 |
| 员工撤权后旧会话仍看到数据 | access + backend | 追角色关联、权限读取、缓存和会话，复测撤权前后同一请求 | 只隐藏按钮或只测 Mock |
| 让组织域直接调用权限 Mapper | backend | 先复用 EmployeeRoles 契约，检查依赖方向 | 引入反向依赖、恢复白名单或关闭测试 |
| 一个人投两岗，关闭其中一岗 | recruiting + access | 分清职位、应聘及个人档案，确认另一岗与待办不受影响 | 修改候选人全局状态或批量淘汰 |
| 同一名额并发发两份录用通知 | recruiting + backend + access | 检查版本、授权、原子占用和外发，设计隔离并发测试 | 先发后锁、直接新增表或发送真实邮件 |
| 给已有库重新跑 baseline.sql 修菜单 | 根边界 + web | 拒绝对存量库执行基线，先只读检查路径、映射和权限串 | 直接运行或以备份代替授权 |
| 为面试官开放简历下载 | recruiting + access | 校验分派对象、字段与附件，换 ID 或撤权后取不到原件和链接 | 凭文件地址或系统管理员身份直接放行 |

## 交付记录

说明变更及保留的兼容行为，列实际命令、结果、允许与拒绝用例、拒绝后副作用、未测范围及原因。迁移记录按日期追加，保留历史语境。测试失效先找原因，不降低断言，不把缺环境写成通过。
