# OpenATS 快速迁移

[基础工程现状](../../architecture/foundation-normalization.md) · [落地结果](migration-result.md) · [完整裁剪与命名表](smart-admin-review.md)

**本次交付**　从只读 smart-admin 复制可复用能力到同级 open-ats。单 Maven 工程，保留管理端，完成第一批裁剪。先用隔离样例验证，禁止连接原库或执行生产变更。

```text
open-ats/
├─ server/
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/org/openats/
│     │  ├─ OpenAtsApplication.java
│     │  ├─ common/                 通用类型、异常、校验
│     │  ├─ infrastructure/         配置、缓存、调度、技术适配
│     │  └─ modules/                按领域归并控制器和服务
│     ├─ main/resources/            application.yaml、mapper/<领域>/
│     └─ test/java/org/openats/     架构和回归测试
├─ web/src/                         按领域划分页面与 API，兼容旧菜单
├─ database/                        新建隔离库基线与首次初始化工具
├─ docs/                            产品、裁剪、清单、验证记录
└─ LICENSE
```

| 顺序 | 执行内容 | 通过条件 |
|---|---|---|
| 1 | 记录原始快照，核对空目录、许可、依赖和图标 | 源码零写入，不覆盖用户文件 |
| 2 | 复制时排除 ERP/OA、生成器、帮助、反馈、更新、追踪及演示代码，清静态注册 | 原应用仍完整，目标无对应接口和导入 |
| 3 | 合并三份 POM、启动类、配置与资源。重写 import、Mapper、扫描、切面和反射包名 | 单 POM、单入口、能打包，XML 指向有效接口 |
| 4 | 按 [模块与命名表](smart-admin-review.md#5-单工程架构与命名) 归位。保留登录、密码、文件、字典及权限契约 | 映射不丢失，构建后无原包路径 |
| 5 | 迁移 web，解开表头、通知、首页、帮助侧栏、常量引用。保留 login3 实现，统一到 login | 生产构建通过，菜单无缺失组件 |
| 6 | 在全新 PostgreSQL 16 开发库导入基线，创建本地管理员。用独立 Redis 验证 | 22 张表、63 条菜单记录，无默认账号。已有库仅按[增量说明](../../../database/README.md#升级已有的-openats-库)升级 |
| 7 | 静态检查、后端测试和打包、前端构建、隔离启动与允许/拒绝验证 | 逐项记录结果及阻塞，未验证项不得视作通过 |

**结构规范化**　旧的 39 处跨模块内部导入都已清除。当前约束由 ArchitectureTest 和 scripts/check_migration.py 检查。旧菜单路径继续兼容。当前服务使用 PostgreSQL，首次建库和授权步骤见 OpenATS 工程内的 `database/README.md`。

**命名速查**　org.openats.modules.opening → OpeningController、OpeningService、OpeningMapper、CreateOpeningRequest、OpeningDetailResponse；前端 opening-list.vue、opening-api.ts。旧接口不跟随包名变化。

**回退**　停止隔离实例，切回原 smart-admin 快照。没有存量库写入。迁移失败只修目标，禁止清空已有工作目录。

**后续独立交付**　职务、热加载、数据范围先解耦再退役。旧任务管理和单号无保留业务调用，本次已排除，后续按 ATS 规则另建。公司隔离、字段与附件授权、初始化向导及 F01–F40 业务按 [产品规划](../../product/definition.md) 分期实施。上线前执行 [完整验收](smart-admin-review.md)。
