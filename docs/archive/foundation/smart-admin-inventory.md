# SmartAdmin 静态核对附表

[返回裁剪方案](smart-admin-review.md) · 仅核对本地快照。路径相对于 smart-admin。

计入 1019 个文件，Java 562，Vue 194，TS 118，基线表 44，菜单种子 139 行。未合并历史增量。

## 前端菜单与磁盘比对

逐行取 t_menu 类型 2，按钮按直接父 ID 计数，含隐藏项。仅判断文件存在，未运行路由。

ID | 页面 | 组件或入口 | 直接按钮 | 处置
---|---|---|---|---
26 | 菜单管理 | /system/menu/menu-list.vue | 3 | 改
46 | 员工管理 | /system/employee/index.vue | 9 | 改
47 | 商品管理 | /business/erp/goods/goods-list.vue | 7 | 撤入口
76 | 角色管理 | /system/role/index.vue | 8 | 改
78 | 商品分类 | /business/erp/catalog/goods-catalog.vue | 4 | 撤入口
79 | 自定义分组 | /business/erp/catalog/custom-catalog.vue | 4 | 撤入口
81 | 用户操作记录 | /support/operate-log/operate-log-list.vue | 2 | 改
85 | 组件演示 | 缺文件 /support/demonstration/index.vue | 0 | 撤入口
109 | 参数配置 | /support/config/config-list.vue | 3 | 改
110 | 数据字典 | /support/dict/index.vue | 10 | 改
117 | Reload | /support/reload/reload-list.vue | 2 | 撤入口
122 | 数据库监控 | 内嵌页 | 0 | 撤入口
130 | 单号管理 | /support/serial-number/serial-number-list.vue | 2 | 撤入口
132 | 公告管理 | /business/oa/notice/notice-list.vue | 4 | 撤入口
133 | 缓存管理 | /support/cache/cache-list.vue | 2 | 撤入口
142 | 公告详情 | /business/oa/notice/notice-detail.vue | 0 | 撤入口
143 | 登录登出记录 | /support/login-log/login-log-list.vue | 1 | 改
144 | 企业管理 | /business/oa/enterprise/enterprise-list.vue | 4 | 撤入口
145 | 企业详情 | /business/oa/enterprise/enterprise-detail.vue | 12 | 撤入口
147 | 帮助文档 | /support/help-doc/management/help-doc-manage-list.vue | 6 | 撤入口
148 | 意见反馈 | /support/feedback/feedback-list.vue | 0 | 撤入口
149 | 我的通知 | /business/oa/notice/notice-employee-list.vue | 0 | 撤入口
150 | 我的通知公告详情 | /business/oa/notice/notice-employee-detail.vue | 0 | 撤入口
151 | 代码生成 | /support/code-generator/code-generator-list.vue | 0 | 撤入口
152 | 更新日志 | /support/change-log/change-log-list.vue | 5 | 撤入口
193 | 文件管理 | /support/file/file-list.vue | 1 | 改
206 | 心跳监控 | /support/heart-beat/heart-beat-list.vue | 0 | 改
214 | 登录失败锁定 | /support/login-fail/login-fail-list.vue | 0 | 改
215 | 接口加解密 | /support/api-encrypt/api-encrypt-index.vue | 0 | 撤入口
219 | 部门管理 | /system/department/department-list.vue | 0 | 改
221 | 定时任务 | /support/job/job-list.vue | 4 | 撤入口
228 | 职务管理 | /system/position/position-list.vue | 0 | 撤入口
233 | knife4j文档 | 内嵌页 | 0 | 撤入口
234 | swagger文档 | 内嵌页 | 0 | 撤入口
250 | 三级等保设置 | /support/level3protect/level3-protect-config-index.vue | 0 | 改
251 | 敏感数据脱敏 | /support/level3protect/data-masking-list.vue | 0 | 撤入口
300 | 消息管理 | /support/message/message-list.vue | 0 | 改

## 表与映射

按 Mapper XML 内出现完整表名匹配，含联表。空缺仍需查实体注解、默认 CRUD 及直接 SQL。行数按基线 INSERT 语句计，不能视作实际记录数。

表 | INSERT 数 | Mapper | 建议
---|---|---|---
t_category | 12 | CategoryMapper | 排除
t_change_log | 11 | ChangeLogMapper | 排除
t_code_generator_config | 0 | CodeGeneratorMapper | 排除
t_config | 2 | ConfigMapper | 保留概念，重建种子
t_data_tracer | 10 | DataTracerMapper | 替换后退役
t_department | 7 | NoticeMapper, DepartmentMapper, EmployeeMapper | 保留概念，重建种子
t_dict | 1 | DictDataMapper, DictMapper | 保留概念，重建种子
t_dict_data | 4 | DictDataMapper | 保留概念，重建种子
t_employee | 11 | EnterpriseEmployeeMapper, NoticeMapper, DepartmentMapper, EmployeeMapper, RoleEmployeeMapper | 保留概念，重建种子
t_feedback | 0 | FeedbackMapper | 排除
t_file | 0 | FileMapper | 保留概念，重建种子
t_goods | 6 | GoodsMapper | 排除
t_heart_beat_record | 0 | HeartBeatRecordMapper | 保留概念，重建种子
t_help_doc | 2 | — | 排除
t_help_doc_catalog | 4 | — | 排除
t_help_doc_relation | 2 | — | 排除
t_help_doc_view_record | 0 | — | 排除
t_login_fail | 0 | LoginFailMapper | 保留概念，重建种子
t_login_log | 0 | LoginLogMapper | 保留概念，重建种子
t_mail_template | 1 | — | 保留概念，重建种子
t_menu | 139 | MenuMapper, RoleMenuMapper | 保留概念，重建种子
t_message | 4 | MessageMapper | 保留概念，重建种子
t_notice | 12 | NoticeMapper | 排除
t_notice_type | 2 | NoticeMapper | 排除
t_notice_view_record | 0 | NoticeMapper | 排除
t_notice_visible_range | 1 | NoticeMapper | 排除
t_oa_bank | 2 | BankMapper | 排除
t_oa_enterprise | 2 | BankMapper, EnterpriseEmployeeMapper, EnterpriseMapper, InvoiceMapper | 排除
t_oa_enterprise_employee | 2 | EnterpriseEmployeeMapper | 排除
t_oa_invoice | 1 | InvoiceMapper | 排除
t_operate_log | 0 | OperateLogMapper | 保留概念，重建种子
t_password_log | 0 | PasswordLogMapper | 保留概念，重建种子
t_position | 4 | PositionMapper | 替换后退役
t_reload_item | 1 | ReloadItemMapper | 替换后退役
t_reload_result | 0 | ReloadResultMapper | 替换后退役
t_role | 5 | RoleEmployeeMapper, RoleMapper | 保留概念，重建种子
t_role_data_scope | 1 | RoleDataScopeMapper | 替换后退役
t_role_employee | 6 | MenuMapper, RoleEmployeeMapper | 保留概念，重建种子
t_role_menu | 96 | MenuMapper, RoleMenuMapper | 保留概念，重建种子
t_serial_number | 2 | SerialNumberMapper | 替换后退役
t_serial_number_record | 0 | SerialNumberRecordMapper | 替换后退役
t_smart_job | 2 | SmartJobMapper | 替换后退役
t_smart_job_log | 0 | SmartJobLogMapper | 替换后退役
t_table_column | 0 | TableColumnMapper | 保留概念，重建种子

## 接口核对单

192 条方法级映射，来自 42 个控制器。按源码单行注解提取，未拼接父类前缀、类路径和部署上下文，不能直接作为请求地址。system/support 下按控制器名称回查方案中的同名能力。

包 | 控制器与行号 | 方法映射
---|---|---
business/category | CategoryController L37 | `POST /category/add`
business/category | CategoryController L44 | `POST /category/update`
business/category | CategoryController L51 | `GET /category/{categoryId}`
business/category | CategoryController L57 | `POST /category/tree`
business/category | CategoryController L64 | `GET /category/delete/{categoryId}`
business/goods | GoodsController L43 | `POST /goods/query`
business/goods | GoodsController L50 | `POST /goods/add`
business/goods | GoodsController L57 | `POST /goods/update`
business/goods | GoodsController L64 | `GET /goods/delete/{goodsId}`
business/goods | GoodsController L71 | `POST /goods/batchDelete`
business/goods | GoodsController L80 | `POST /goods/importGoods`
business/goods | GoodsController L87 | `GET /goods/exportGoods`
business/oa/bank | BankController L39 | `POST /oa/bank/page/query`
business/oa/bank | BankController L46 | `GET /oa/bank/query/list/{enterpriseId}`
business/oa/bank | BankController L53 | `GET /oa/bank/get/{bankId}`
business/oa/bank | BankController L60 | `POST /oa/bank/create`
business/oa/bank | BankController L70 | `POST /oa/bank/update`
business/oa/bank | BankController L77 | `GET /oa/bank/delete/{bankId}`
business/oa/enterprise | EnterpriseController L49 | `POST /oa/enterprise/page/query`
business/oa/enterprise | EnterpriseController L56 | `POST /oa/enterprise/exportExcel`
business/oa/enterprise | EnterpriseController L72 | `GET /oa/enterprise/get/{enterpriseId}`
business/oa/enterprise | EnterpriseController L79 | `POST /oa/enterprise/create`
business/oa/enterprise | EnterpriseController L89 | `POST /oa/enterprise/update`
business/oa/enterprise | EnterpriseController L96 | `GET /oa/enterprise/delete/{enterpriseId}`
business/oa/enterprise | EnterpriseController L103 | `GET /oa/enterprise/query/list`
business/oa/enterprise | EnterpriseController L111 | `POST /oa/enterprise/employee/add`
business/oa/enterprise | EnterpriseController L118 | `POST /oa/enterprise/employee/list`
business/oa/enterprise | EnterpriseController L125 | `POST /oa/enterprise/employee/queryPage`
business/oa/enterprise | EnterpriseController L133 | `POST /oa/enterprise/employee/delete`
business/oa/invoice | InvoiceController L42 | `POST /oa/invoice/page/query`
business/oa/invoice | InvoiceController L49 | `GET /oa/invoice/get/{invoiceId}`
business/oa/invoice | InvoiceController L56 | `POST /oa/invoice/create`
business/oa/invoice | InvoiceController L67 | `POST /oa/invoice/update`
business/oa/invoice | InvoiceController L74 | `GET /invoice/delete/{invoiceId}`
business/oa/invoice | InvoiceController L81 | `GET /oa/invoice/query/list/{enterpriseId}`
business/oa/notice | NoticeController L51 | `GET /oa/noticeType/getAll`
business/oa/notice | NoticeController L57 | `GET /oa/noticeType/add/{name}`
business/oa/notice | NoticeController L63 | `GET /oa/noticeType/update/{noticeTypeId}/{name}`
business/oa/notice | NoticeController L69 | `GET /oa/noticeType/delete/{noticeTypeId}`
business/oa/notice | NoticeController L78 | `POST /oa/notice/query`
business/oa/notice | NoticeController L85 | `POST /oa/notice/add`
business/oa/notice | NoticeController L94 | `POST /oa/notice/update`
business/oa/notice | NoticeController L102 | `GET /oa/notice/getUpdateVO/{noticeId}`
business/oa/notice | NoticeController L109 | `GET /oa/notice/delete/{noticeId}`
business/oa/notice | NoticeController L119 | `GET /oa/notice/employee/view/{noticeId}`
business/oa/notice | NoticeController L130 | `POST /oa/notice/employee/query`
business/oa/notice | NoticeController L136 | `POST /oa/notice/employee/queryViewRecord`
support/captcha | CaptchaController L31 | `GET /captcha`
support/changelog | ChangeLogController L32 | `POST /changeLog/queryPage`
support/changelog | ChangeLogController L39 | `GET /changeLog/getDetail/{changeLogId}`
support/codegenerator | CodeGeneratorController L45 | `GET /codeGenerator/table/getTableColumns/{table}`
support/codegenerator | CodeGeneratorController L52 | `POST /codeGenerator/table/queryTableList`
support/codegenerator | CodeGeneratorController L61 | `GET /codeGenerator/table/getConfig/{table}`
support/codegenerator | CodeGeneratorController L68 | `POST /codeGenerator/table/updateConfig`
support/codegenerator | CodeGeneratorController L77 | `POST /codeGenerator/code/preview`
support/codegenerator | CodeGeneratorController L84 | `GET value = /codeGenerator/code/download/{tableName}, produces = application/octet-stream`
support/config | ConfigController L31 | `GET /config/queryByKey`
support/datatracer | DataTracerController L35 | `POST /dataTracer/query`
support/feedback | FeedbackController L40 | `POST /feedback/query`
support/feedback | FeedbackController L46 | `POST /feedback/add`
support/file | FileController L45 | `POST /file/upload`
support/file | FileController L52 | `GET /file/getFileUrl`
support/file | FileController L58 | `GET /file/downLoad`
support/helpdoc | HelpDocController L47 | `GET /helpDoc/helpDocCatalog/getAll`
support/helpdoc | HelpDocController L55 | `GET /helpDoc/user/view/{helpDocId}`
support/helpdoc | HelpDocController L64 | `GET /helpDoc/user/queryAllHelpDocList`
support/helpdoc | HelpDocController L72 | `POST /helpDoc/user/queryViewRecord`
support/message | MessageController L32 | `POST /message/queryMyMessage`
support/message | MessageController L46 | `GET /message/getUnreadCount`
support/message | MessageController L56 | `GET /message/read/{messageId}`
support/table | TableColumnController L32 | `POST /tableColumn/update`
support/table | TableColumnController L39 | `GET /tableColumn/delete/{tableId}`
support/table | TableColumnController L46 | `GET /tableColumn/getColumns/{tableId}`
system/datascope | DataScopeController L32 | `GET /dataScope/list`
system/department | DepartmentController L36 | `GET /department/treeList`
system/department | DepartmentController L42 | `POST /department/add`
system/department | DepartmentController L49 | `POST /department/update`
system/department | DepartmentController L56 | `GET /department/delete/{departmentId}`
system/department | DepartmentController L63 | `GET /department/listAll`
system/employee | EmployeeController L40 | `POST /employee/query`
system/employee | EmployeeController L47 | `POST /employee/add`
system/employee | EmployeeController L54 | `POST /employee/update`
system/employee | EmployeeController L61 | `POST /employee/update/center`
system/employee | EmployeeController L68 | `POST /employee/update/avatar`
system/employee | EmployeeController L75 | `GET /employee/update/disabled/{employeeId}`
system/employee | EmployeeController L82 | `POST /employee/update/batch/delete`
system/employee | EmployeeController L89 | `POST /employee/update/batch/department`
system/employee | EmployeeController L96 | `POST /employee/update/password`
system/employee | EmployeeController L104 | `GET /employee/getPasswordComplexityEnabled`
system/employee | EmployeeController L111 | `GET /employee/update/password/reset/{employeeId}`
system/employee | EmployeeController L118 | `GET /employee/getAllEmployeeByDepartmentId/{departmentId}`
system/employee | EmployeeController L124 | `GET /employee/queryAll`
system/login | LoginController L43 | `POST /login`
system/login | LoginController L51 | `GET /login/getLoginInfo`
system/login | LoginController L61 | `GET /login/logout`
system/login | LoginController L67 | `GET /login/getCaptcha`
system/login | LoginController L74 | `GET /login/sendEmailCode/{loginName}`
system/login | LoginController L82 | `GET /login/getTwoFactorLoginFlag`
system/menu | MenuController L38 | `POST /menu/add`
system/menu | MenuController L46 | `POST /menu/update`
system/menu | MenuController L54 | `GET /menu/batchDelete`
system/menu | MenuController L61 | `GET /menu/query`
system/menu | MenuController L67 | `GET /menu/detail/{menuId}`
system/menu | MenuController L73 | `GET /menu/tree`
system/menu | MenuController L79 | `GET /menu/auth/url`
system/message | AdminMessageController L33 | `POST /message/sendMessages`
system/message | AdminMessageController L41 | `POST /message/query`
system/message | AdminMessageController L48 | `GET /message/delete/{messageId}`
system/position | PositionController L36 | `POST /position/queryPage`
system/position | PositionController L42 | `POST /position/add`
system/position | PositionController L48 | `POST /position/update`
system/position | PositionController L54 | `POST /position/batchDelete`
system/position | PositionController L60 | `GET /position/delete/{positionId}`
system/position | PositionController L67 | `GET /position/queryList`
system/role | RoleController L35 | `POST /role/add`
system/role | RoleController L42 | `GET /role/delete/{roleId}`
system/role | RoleController L49 | `POST /role/update`
system/role | RoleController L56 | `GET /role/get/{roleId}`
system/role | RoleController L62 | `GET /role/getAll`
system/role | RoleDataScopeController L34 | `GET /role/dataScope/getRoleDataScopeList/{roleId}`
system/role | RoleDataScopeController L40 | `POST /role/dataScope/updateRoleDataScopeList`
system/role | RoleEmployeeController L37 | `POST /role/employee/queryEmployee`
system/role | RoleEmployeeController L43 | `GET /role/employee/getAllEmployeeByRoleId/{roleId}`
system/role | RoleEmployeeController L49 | `GET /role/employee/removeEmployee`
system/role | RoleEmployeeController L56 | `POST /role/employee/batchRemoveRoleEmployee`
system/role | RoleEmployeeController L63 | `POST /role/employee/batchAddRoleEmployee`
system/role | RoleEmployeeController L70 | `GET /role/employee/getRoles/{employeeId}`
system/role | RoleMenuController L32 | `POST /role/menu/updateRoleMenu`
system/role | RoleMenuController L39 | `GET /role/menu/getRoleSelectedMenu/{roleId}`
system/support | AdminApiEncryptController L39 | `POST /apiEncrypt/testRequestEncrypt`
system/support | AdminApiEncryptController L46 | `POST /apiEncrypt/testResponseEncrypt`
system/support | AdminApiEncryptController L54 | `POST /apiEncrypt/testDecryptAndEncrypt`
system/support | AdminApiEncryptController L62 | `POST /apiEncrypt/testArray`
system/support | AdminCacheController L34 | `GET /cache/names`
system/support | AdminCacheController L41 | `GET /cache/remove/{cacheName}`
system/support | AdminCacheController L49 | `GET /cache/keys/{cacheName}`
system/support | AdminChangeLogController L33 | `POST /changeLog/add`
system/support | AdminChangeLogController L40 | `POST /changeLog/update`
system/support | AdminChangeLogController L47 | `POST /changeLog/batchDelete`
system/support | AdminChangeLogController L54 | `GET /changeLog/delete/{changeLogId}`
system/support | AdminConfigController L38 | `POST /config/query`
system/support | AdminConfigController L45 | `POST /config/add`
system/support | AdminConfigController L52 | `POST /config/update`
system/support | AdminDataMaskingDemoController L34 | `GET /dataMasking/demo/query`
system/support | AdminDictController L40 | `GET /dict/getAllDictData`
system/support | AdminDictController L46 | `GET /dict/getAllDict`
system/support | AdminDictController L54 | `POST /dict/queryPage`
system/support | AdminDictController L61 | `POST /dict/add`
system/support | AdminDictController L68 | `POST /dict/update`
system/support | AdminDictController L75 | `GET /dict/updateDisabled/{dictId}`
system/support | AdminDictController L82 | `POST /dict/batchDelete`
system/support | AdminDictController L89 | `GET /dict/delete/{dictId}`
system/support | AdminDictController L98 | `GET /dict/dictData/queryDictData/{dictId}`
system/support | AdminDictController L105 | `GET /dict/dictData/updateDisabled/{dictDataId}`
system/support | AdminDictController L112 | `POST /dict/dictData/add`
system/support | AdminDictController L119 | `POST /dict/dictData/update`
system/support | AdminDictController L126 | `POST /dict/dictData/batchDelete`
system/support | AdminDictController L133 | `GET /dict/dictData/delete/{dictDataId}`
system/support | AdminFileController L36 | `POST /file/queryPage`
system/support | AdminHeartBeatController L34 | `POST /heartBeat/query`
system/support | AdminHelpDocController L45 | `POST /helpDoc/helpDocCatalog/add`
system/support | AdminHelpDocController L51 | `POST /helpDoc/helpDocCatalog/update`
system/support | AdminHelpDocController L57 | `GET /helpDoc/helpDocCatalog/delete/{helpDocCatalogId}`
system/support | AdminHelpDocController L65 | `POST /helpDoc/query`
system/support | AdminHelpDocController L72 | `GET /helpDoc/getDetail/{helpDocId}`
system/support | AdminHelpDocController L79 | `POST /helpDoc/add`
system/support | AdminHelpDocController L86 | `POST /helpDoc/update`
system/support | AdminHelpDocController L93 | `GET /helpDoc/delete/{helpDocId}`
system/support | AdminHelpDocController L99 | `GET /helpDoc/queryHelpDocByRelationId/{relationId}`
system/support | AdminLoginLogController L37 | `POST /loginLog/page/query`
system/support | AdminLoginLogController L44 | `POST /loginLog/page/query/login`
system/support | AdminOperateLogController L35 | `POST /operateLog/page/query`
system/support | AdminOperateLogController L42 | `GET /operateLog/detail/{operateLogId}`
system/support | AdminOperateLogController L49 | `POST /operateLog/page/query/login`
system/support | AdminProtectController L49 | `POST /protect/loginFail/queryPage`
system/support | AdminProtectController L56 | `POST /protect/loginFail/batchDelete`
system/support | AdminProtectController L62 | `POST /protect/level3protect/updateConfig`
system/support | AdminProtectController L68 | `GET /protect/level3protect/getConfig`
system/support | AdminReloadController L36 | `GET /reload/query`
system/support | AdminReloadController L42 | `GET /reload/result/{tag}`
system/support | AdminReloadController L49 | `POST /reload/update`
system/support | AdminSerialNumberController L51 | `POST /serialNumber/generate`
system/support | AdminSerialNumberController L62 | `GET /serialNumber/all`
system/support | AdminSerialNumberController L68 | `POST /serialNumber/queryRecord`
system/support | AdminSmartJobController L35 | `POST /job/execute`
system/support | AdminSmartJobController L44 | `GET /job/{jobId}`
system/support | AdminSmartJobController L50 | `POST /job/query`
system/support | AdminSmartJobController L56 | `POST /job/add`
system/support | AdminSmartJobController L65 | `POST /job/update`
system/support | AdminSmartJobController L74 | `POST /job/update/enabled`
system/support | AdminSmartJobController L83 | `GET /job/delete`
system/support | AdminSmartJobController L90 | `POST /job/log/query`

## Java 跨模块依赖

按显式 import 取外部调用类，不含反射、配置、同包引用及 SQL。数量仅统计 module 目录内 Java。

被引用模块 | 文件数 | 模块外引用者
---|---|---
business/category | 14 | GoodsService
business/goods | 11 | —
business/oa/bank | 8 | —
business/oa/enterprise | 17 | BankService, InvoiceService
business/oa/invoice | 8 | —
business/oa/notice | 23 | —
support/apiencrypt | 8 | EmployeeController, LoginService, AdminApiEncryptController, SmartOperationCustomizer
support/cache | 3 | AdminCacheController, CacheConfig
support/captcha | 4 | LoginController, LoginForm, LoginService
support/changelog | 9 | AdminChangeLogController
support/codegenerator | 41 | —
support/config | 9 | LoginService, AdminConfigController, AdminProtectController, SmartJobSample2, Level3ProtectConfigService
support/datamasking | 3 | AdminDataMaskingDemoController, DataMaskingSerializer
support/datatracer | 17 | GoodsService, BankEntity, BankService, EnterpriseEntity, EnterpriseService, InvoiceEntity, InvoiceService, NoticeManager, NoticeService
support/dict | 14 | GoodsService, AdminDictController, DataTracerChangeContentService
support/feedback | 7 | —
support/file | 14 | LoginManager, AdminFileController, FileKeyVoDeserializer, FileKeySerializer, FileKeyVoSerializer, FileConfig
support/heartbeat | 10 | AdminHeartBeatController, HeartBeatConfig
support/helpdoc | 22 | AdminHelpDocController
support/job | 28 | AdminSmartJobController
support/loginlog | 6 | LoginService, AdminLoginLogController
support/mail | 5 | LoginService
support/message | 11 | AdminMessageController
support/operatelog | 8 | OperateLogAspectConfig, EnterpriseController, InvoiceController, NoticeController, AdminOperateLogController
support/redis | 4 | LoginService, CacheConfig, CaptchaService, FileService, FileStorageCloudServiceImpl, SerialNumberRedisService
support/reload | 16 | AdminReloadController, CaffeineCacheServiceImpl, RedisCacheServiceImpl, ConfigService
support/repeatsubmit | 5 | NoticeController, AdminHelpDocController, AdminSmartJobController, RepeatSubmitConfig, HelpDocController, TableColumnController
support/securityprotect | 11 | EmployeeController, EmployeeService, LoginController, LoginService, AdminProtectController, TokenConfig, FileService
support/serialnumber | 17 | AdminSerialNumberController
support/table | 6 | —
system/datascope | 14 | RoleDataScopeEntity
system/department | 10 | EnterpriseService, NoticeEmployeeService, NoticeService, DataScopeViewService, EmployeeService, LoginManager, RoleEmployeeService
system/employee | 14 | NoticeEmployeeService, NoticeService, DataScopeViewService, DepartmentEmployeeTreeVO, DepartmentService, LoginManager, LoginService, RoleEmployeeController, RoleEmployeeDao, RoleEmployeeService
system/login | 6 | AdminInterceptor, EmployeeService, AdminRequestUtil
system/menu | 13 | LoginResultVO, LoginManager, LoginService, RoleMenuDao, RoleMenuTreeVO, RoleMenuService
system/message | 1 | —
system/position | 9 | EmployeeService
system/role | 31 | DataScopeViewService, EmployeeManager, EmployeeService, LoginManager, LoginService
system/support | 15 | —
