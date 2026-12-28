# OpenATS 第一步 · SmartAdmin 裁剪决策

[快速迁移](migration.md) · [落地结果](migration-result.md) · 原始盘点与目标工程请分开阅读。

依据 [产品定义 V2.2](../../product/definition.md) 第 1–9 节，重点按 §4.1、§5、§6、§7.2、§9 验收。对应本地 OpenATS/smart-admin 的 Java 17、Spring Boot 3.5.4、Vue TypeScript 版本。[核对附表](smart-admin-inventory.md)列出页面、表、方法行号及 Java 引用者。

**建议沿用管理端技术框架，先做一个可登录、可授权、可配置、可离线运行的空后台，再按招聘领域开发。** 不移植原业务数据。第一批排除整个 ERP/OA、生成器、旧帮助与反馈、更新日志，共 160 个模块内 Java 文件（81+41+22+7+9，不含外围控制器），涉及 17 张基线表。这个数字是裁剪范围，不能按目录直接批删。权限、文件、任务、日志必须在真实候选人数据进入前完成改造。

## 1. 边界和决策口径

- 本地静态统计 1,019 个文件。对 Java import、控制器映射、Mapper、建表与菜单种子做批量比对，对启动、登录、权限、文件、任务和前端隐式依赖做重点阅读。没有逐行人工审核所有文件。基线 smart_admin_v3.sql 与 7 份增量分开看，未执行、未认定可以顺序叠加。
- 下文 Java 路径简写为 sa-admin 的 admin/module 和 sa-base 的 base/module，前端相对 smart-admin-web-typescript/src。保留指可作为起点，改造指通过验收才启用，撤入口要求同时处理菜单、按钮、服务端路由，退役指替代完成后从新发行包排除。附表的表处置面向全新安装，绝不代表对存量库执行 DROP。
- 按新项目、暂无旧数据兼容需求规划。现状以迁移结果为准，附表中的 44 张表来自未裁剪的上游。保留原始快照、LICENSE 和 1024-lab 版权及许可文本。品牌替换与版权声明分开处理。第三方依赖、图标、字体、图片和 ip2region.xdb 的分发条件仍需逐项核实。未核实来源的演示素材不要带入发行版。

## 2. 第一批排除项与拆除条件

| 范围 | 决策依据 | 必须一起处理 |
|---|---|---|
| business/goods、category | 商品、分类、自定义分组与 F04 职位、名额无对应关系 | views/business/erp、API、常量、category-tree-select、表头 category-tree、Mapper 与菜单按钮。提取表格交互示例后删除 |
| business/oa/enterprise、bank、invoice | 企业是往来单位，含银行、发票、联系人关系，无法承载公司隔离与雇佣成员关系 | enterprise-select 注册、components/business/oa、企业详情、关联员工及四张 t_oa_* 表。保留 system/employee |
| business/oa/notice | 公告发布和已读范围与 F18 单次沟通、待办、回执不同 | 首页 home-notice、account/components/notice 及父页、详情、我的通知、四张 t_notice*。保留 support/message 和 system/message |
| support/codegenerator | 产品要求可扩展，不需要在运行实例查表、预览和下载工程代码 | CodeGeneratorController 六个映射、Mapper、模板 .vm、前端预览、highlight-line-number、配置表。若开发者需要，留在上游快照 |
| support/helpdoc、feedback | 原帮助跟菜单绑定。P0 安装文档和 F31 资料另建，P1 F38 需要来源与授权 | HelpDocController 与 AdminHelpDocController 两端、FeedbackController、router/routers.ts、router/support、help-doc-layout、side-help-doc 及反馈弹窗、各布局引用、四张帮助表与反馈表 |
| support/changelog | 原项目版本内容无复用价值，§9 仍需自己的升级说明 | 两端控制器、首页 changelog-card、常量和种子，改用发行说明 |
| 首页与示例 | F01 需要本人可处理的招聘待办 | 保留 home 路由，先换空状态。清广告、公众号、图表及旧素材。移除组件演示菜单 85，当前找不到对应文件。保留 403/404、账号与密码入口 |
| 调试及内嵌 | 数据库监控、Knife4j、Swagger、加解密测试、脱敏样例均不需要出现在业务后台 | 移除三个内嵌菜单，检查服务注册及环境开关。删除 AdminApiEncryptController、AdminDataMaskingDemoController 和演示页，保留底层服务。P1 可在开发环境生成契约 |

**容易漏掉的引用**。components/support/table-header-cell/index.vue 第 84、86 行会异步加载企业和分类组件。constants/index.ts 集中引入 ERP、OA，同时还从 business/message 导入消息枚举，先移动消息枚举再裁剪 business。main.ts 登录恢复后初始化字典，不能清空所有 support。router/system/login.ts 第 16 行指向 login3，先保留它，确认无其他入口后去掉 login、login2，再单独改名。router/index.ts 第 106 行通过 glob 收集页面，数据库 component 字符串必须与路径匹配，编译成功也可能点不开。移除 iframe 还要处理 keepAlive、各布局、菜单表单和 URL 字段。

## 3. 其余模块逐项决策

| 原模块 | 处理 | 产品与实施约束 |
|---|---|---|
| system/login、captcha、securityprotect、loginlog | 改造 F30/F33 | 留本地登录、失败锁定、密码历史、退出、会话与登录审计。清默认身份，初始化一次性创建管理员。外部面试官和候选人独立验证、限制场次与期限。安全配置逐项保留，不沿用合规称谓 |
| system/employee、department | 改造 F30 | 复用部门树、成员搜索、停用。分离账号、公司成员关系、部门/门店和招聘团队。停用即时撤权并处理未结任务。候选人不得建成内部员工 |
| system/position | 撤入口后退役 | 这里是员工职务。EmployeeService、员工表单、account/components/center、position-select、DTO 和 positionId 先解耦。可选职称用资料字段，F04 用 opening |
| system/menu、role、RoleEmployee、RoleMenu | 留编辑交互，重建授权 | 登录结果依赖菜单树。菜单只管导航，独立定义动作权限、组织范围、岗位分工、字段、有效期及入口。四种模式只切配置，11 个 P0 角色按产品模板建立，不能沿用旧授权 |
| system/datascope、RoleDataScope | 替换后退役 | MyBatisPlugin.java 90–95 行缺配置或条件为空时返回原 SQL。不能假设所有查询已有隔离。AdminInterceptor.java 87–96 行含忽略与管理员分支，平台管理权不得自动读取简历和薪资。新策略无匹配默认拒绝 |
| config、dict、table | 留并改 F31 | 复用字典、列偏好和参数表单。增加组织范围、翻译、版本、预览、发布和回滚。密钥不进普通配置。列偏好不可恢复无权字段。表单、品牌、四模式向导另建 |
| file | 改 F13/F33/F34 | 留本地存储、可选云适配、格式检查、上传预览交互。FileService.getDownloadFile 按 fileKey 查找并下载，需先验证附件归属、用途、主体、应聘与访问期限。同步检查 URL、批量取址、FileKey 序列化与头像链路。撤掉通用全库浏览，改受控文件运维 |
| message、mail | 改 F18/P05 | 留个人消息、邮件传输和模板渲染。旧群发管理换成按授权的通知记录。新增业务关联、语言、同意与退订、幂等、退信、重试、人工登记。MailService 读取 spring.mail.username，禁用邮件时也要能启动。登录验证码与招聘邮件分开配置 |
| operatelog、datamasking | 改 F33 | OperateLogAspect 第 186、204、233 行涉及参数和响应记录，改用事件字段白名单。保留操作者、组织、对象编号、动作、结果与版本。薪资、简历、令牌、验证码不进普通日志。字段先授权再脱敏 |
| datatracer | 退役 | 显式业务调用集中于商品与 OA。可参考差异展示，删除实体级通用追踪和前端 diff 展示。F19/F25 需要业务版本、原因、恢复事件和受控留存 |
| job | 撤管理入口，替换执行方式 | 保留后台调度需求。原任务管理未迁入，基础 @Scheduled 保留。原实现有 Class.forName，清 SmartJobSample1/2 和任务种子。用注册任务类型、执行人范围、状态复核、幂等、失败重试与暂停。保留本地到期提醒和清理，F29、F36 另建 |
| heartbeat | 留最小运行检查 F31 | 复用采集与 HeartBeatConfig，限制运维身份、保留期限和展示字段，补存储、任务积压和备份状态。单机可用健康检查替换明细表 |
| redis、cache、reload | 暂留底层，撤通用管理页 | LoginService、验证码、文件服务等引用 Redis。CaffeineCacheServiceImpl、RedisCacheServiceImpl、ConfigService 引用 reload。先保留内网 Redis 部署选项，完成配置变更通知和缓存失效替代后再退 reload。断公网不等于删除本地服务 |
| repeatsubmit、serialnumber | 留防重组件，退通用单号后台 | 表格偏好等仍用防重。业务写入另需唯一约束、事务与幂等结果。稳定迁出编号独立定义，已确认无保留业务引用，暂不迁入 Redis 编号实现与两表 |
| apiencrypt | 只撤演示，协议后迁移 | LoginService 第 159 行解密密码，EmployeeController、SmartOperationCustomizer 亦有引用。前端 lib/encrypt.ts、axios、密码修改与重置需同批迁移。传输、密码存储和会话策略分别验证 |

## 4. 依产品交付，不按原菜单交付

| 范围 | 可以借用 | 必须新增或留到相应阶段 |
|---|---|---|
| F01、F04、F05 | 管理壳、人员与部门选择器 | 按人聚合待办、职位、名额冻结与占用、岗位团队、分工及移交。D01 直接建岗与前置核验条件分开 |
| F13、F14、F15 | 文件、表格、字典 | 简历版本、候选人去重与合并、应聘记录。一个人应聘多个职位时，按每次应聘隔离阶段、权限和历史 |
| F18、F19、F21 | 站内信、邮件、调度 | 沟通记录、流程版本、阶段转换、批量失败明细、撤销恢复、基本约面及跨时区展示。P1 再做联合排期 |
| F25、F26 | 模板与审计基础 | Offer 版本、免审留痕或单级审批、改稿复审、名额复核、接受撤回与到岗交接。P0 支持人工或文件交接，不能依赖 P1 工作流 |
| F30–F34 | 上节组件、vue-i18n、Excel 相关依赖 | 组织与字段授权、模式向导、翻译回退与地区格式、用途与留存、删除追踪、完整迁出回导、备份恢复演练。i18n/index.ts 注册 zh_CN、en_US 并回退中文，仍需抽离硬编码文案与服务端错误 |
| P0 按需 F06、F16、F17、F20 | 仅共享受限契约和基础控件 | 官网免注册投递、独立人才库同意、候选人本人核验、评估独立提交。单独开关，关闭后核心流程可走完 |
| P1 F02、F03、F07–F10、F22、F27–F29 | 组织引用、业务事件、版本与稳定编号 | 计划需求、渠道、寻访、内推、内部应聘、测评、报表、AI 和自动化各自开发。无需为将来报表保留商品图表 |
| P1 F35–F40 | 权限、审计和任务基础接口 | 开放平台、Agent 执行、模型、知识、工具与安全评估延后。P0 手动和任务共用动作校验，预留事件；不装模型、MCP 或工作流引擎 |
| P2 F11、F12、F23、F24 | 只留领域扩展点 | 猎头、校招、现场面试、背调按阶段接入，不保留旧企业 OA |

**入口分开验收**。P01 使用现有管理壳。P02 复用接口，重做适合手机的待办、评价与审批，外部面试官限受邀场次。P03 只返回公开职位，P04 只返回本人可见进度，均不下发后台菜单。P05 支持可失效的验证链接，邮件停用时保留内部办理。P06–P10、P14–P16 延至 P1，P11、P12 延至 P2，P13 暂缓。

## 5. 单工程架构与命名

**执行入口见 [快速迁移](migration.md)。** 采用一个 server、一个 pom.xml、一个 OpenAtsApplication、一个 JAR。原 sa-base 和 sa-admin 的能力按职责合并。避免按原工程照搬两个大包。

| 目标位置 | 原始来源与边界 |
|---|---|
| common | 原 common 中的基础 DTO、异常、校验、响应和常量。逐步把引用技术实现的工具移出。禁止新增业务依赖 |
| infrastructure | 原 config、listener、handler、interceptor 与 Redis、缓存、热加载、防重、传输加密、调度等技术设施。配置集中在 application.yaml，用环境变量注入连接信息 |
| modules/auth | 登录、验证码、密码及锁定策略、登录日志。通过组织目录和凭据校验接口获取账号信息 |
| modules/organization | 员工、部门和兼容期职务。内部职务不能复用为招聘职位 |
| modules/permission | 角色、菜单、数据范围。新动作通过模块 API 授权，撤权要覆盖缓存 |
| modules/system | 字典、系统配置、安全策略、表格列偏好及服务心跳（health）。配置内容与环境凭据分离 |
| modules/file、notification | 文件元数据和访问、消息与邮件。原 Admin*Controller 回到所属领域，保留原映射前缀 |
| modules/audit | 操作日志（operation）和脱敏（masking） |
| modules/opening、candidate、resume、application、pipeline、interview、offer、onboarding | 按 P0 用例新增。采用业务契约交互，模块拥有写入权。没有实际需求时不建空包 |

### 文件、契约与目录约定

- Java 包小写，类 PascalCase，方法和参数 lowerCamelCase，枚举常量 UPPER_SNAKE_CASE。业务域内按需划分功能，再按 controller、service、mapper、entity、dto、vo、converter、enums、constant 分包。请求用 OpeningCreateDTO，响应用 OpeningDetailVO。独立事务仓储、缓存分别放在 repository、cache，保留原事务和缓存边界。
- Mapper XML 按业务域和功能归档，与接口同名，namespace 等于接口全名。如 organization/employee/mapper/EmployeeMapper.java 配 resources/mapper/organization/employee/EmployeeMapper.xml。保留 SQL ID、接口地址、权限标识和对外字段契约。
- 前端和后端统一使用 auth、permission、organization、system、audit、file、notification。心跳监控页面位于 system/health，旧菜单组件路径通过 router/legacy-views.json 兼容。
- 新模块互相只访问 api 或订阅事件。禁止跨域 Mapper、实体写入和循环依赖。旧白名单已删除，ArchUnit 检查所有模块。参见[基础工程规范化](../../architecture/foundation-normalization.md)。手工、任务、未来 Agent 执行相同授权与状态校验。
- Vue 页面 opening-list.vue、opening-form.vue，组件 opening-select/index.vue，接口 opening-api.ts，常量 opening-const.ts，保持原 Less、Ant Design Vue、@ant-design/icons-vue。菜单 component 与 views 相对路径大小写一致。标识示例 recruiting:opening:publish。新表和字段用 snake_case，表结构另行确认。
- Java 根包采用 org.openats，Maven 坐标 org.openats:openats-server。未来确认域名后再决定是否改变。保留 MIT 声明。业务命名用 opening（招聘职位）、position（内部职务）、application（应聘）、scheduledTask（定时任务），避免全局搜索替换。

### 构建依赖的裁剪条件

- 生成器移除后查 Velocity、smartdb、highlight.js 的剩余引用及传递依赖。邮件仍用 FreeMarker。datatracer 退出后查 diff、diff2html，首页替换后查 echarts、lunar-javascript。原 main.ts 和操作日志引用 vue3-json-viewer，迁移时已改为仅展示响应状态并移除该依赖。crypto-js、sm-crypto 等登录迁移后复核。
- 本地文件为默认候选。S3、邮件、IP 地域库按需装配，先处理 FileConfig、Ip2RegionListener 和各环境配置。保留 Tika 等文件校验依赖直到替代通过。审查 .env.*、application.yaml、sa-base.yaml、日志配置、banner、favicon、public 与 assets，示例只提供占位值。禁用邮件时不允许绕过已配置的强验证。
- 前端目录未见依赖锁文件。先固定可复现依赖，再逐组删包并比较依赖树和产物。后端核对合并后依赖及自动配置，检查 P6Spy、文档、监控实际启用条件。P0 提供内网依赖清单和离线安装包验证。

## 6. 分批验收与回退（实际迁移顺序见快速迁移）

1. **冻结基线**。记录上游快照与依赖，在合成数据和隔离环境复现登录、字典、菜单、文件、消息。先补冒烟测试。源码中检索未见 Java @Test 方法，AdminApplicationTest 的启动注解不能代替回归。
2. **先断外围引用**。替换首页和账号公告，迁消息常量，清表头注册、帮助侧栏与演示路由。同步从新安装菜单白名单排除对应按钮与角色关系。验证普通账号刷新、深链、退出再登录、403/404 和各布局。
3. **按业务批次删除**。先 ERP/OA，再生成器，再帮助反馈与更新日志。每批同步删除 API、控制器、服务、Mapper、模板、静态资源与测试夹具。逐条用附表确认退役接口未注册，检查残留 SQL 与动态加载。保留共用基础类。
4. **重建权限和数据边界**。先落身份、组织、权限、文件与审计，再替代职务、原数据范围、追踪、任务、热加载和单号。新旧逻辑切换前做允许与拒绝对照。涉及表结构或业务规则变更另行确认。
5. **单独改名**。先目录与 Maven 坐标，再 Java 包和配置，再前端组件及菜单。每步验证启动、Mapper 查询、审计切面、动态路由和生产构建。每批独立提交，失败回退该批，数据库只在隔离副本演练。
6. **验证产品闭环**。新装空库、禁公网、禁外部邮件与云存储，单人 HR 从建岗走到到岗，再开第二人复核，按需逐一开启四个 P0 模块。只有这一步完成才说明产品核心可用。

| 合成场景 | 应允许 | 应拒绝或避免 |
|---|---|---|
| 同一账号跨公司、多职位 | 在 A 公司获分配职位查看应聘 | 切到 B 或未分配职位时列表、详情、导出、缓存和附件均不泄露；管理员无业务授权也拒绝 |
| 面试与本人入口 | 有效邀请仅看本场并提交本人评价，候选人查本人进度 | 过期、撤销、换场次、换候选人编号、提前看同事评价均拒绝 |
| 文件与隐私 | 获权 HR 预览所属简历并记录事件 | 直接传其他 fileKey、过期链接、越权批量取址拒绝；日志无原文，恢复备份不复活已删除资料 |
| 审批与并发 | 合规版本免审留痕或复核通过后发放 | 改稿沿用旧审批、冻结名额发放、重复占用均失败，无额外外发 |
| 任务与迁移 | 授权任务执行一次，回导核对附件校验值、授权、历史 | 撤权后重试、重复回调、恢复后重复发信、未匹配授权自动放行均阻止 |
| 裁剪完整性 | 保留页面逐个加载，登录和密码修改可用 | 已删菜单、按钮、API、任务、演示数据不得重新出现；隐藏菜单后直接访问也须验证 |

原始盘点仅做静态规划。迁移后的构建、启动和隔离实例验证记录单独维护在 [落地结果](migration-result.md)。安全技能路由检查显示 Semgrep、Gitleaks、Trivy 在当前工具探测中不可用，未做漏洞、密钥或依赖扫描。没有向外部服务上传项目内容。

