# OpenATS 前端开发规范

适用于员工后台、招聘官网与候选人自助页面。沿用 Vue 3、TypeScript 严格模式、Vite、Pinia、Vue Router、Ant Design Vue 和 Less。只修改后端内部算法时可跳过本页。变更接口时至少核对一个真实的前端调用点。

除特别说明外，路径相对于 `web/src`。新代码沿用当前目录，不为同一业务并建新旧两套目录。改名时按第九节处理历史菜单和检查脚本。

## 一、整体目录结构

按技术职责划分顶层目录，业务代码在各层使用统一的业务域名称。

```text
web/
├── src/
│   ├── api/              HTTP 客户端与业务接口
│   ├── assets/           图片、字体等静态资源
│   ├── components/       可复用组件
│   ├── composables/      可复用组合式函数
│   ├── config/           应用配置
│   ├── constants/        常量与枚举
│   ├── directives/       自定义指令
│   ├── i18n/             国际化与语言资源
│   ├── layout/           应用布局与导航
│   ├── plugins/          Vue 插件与注册逻辑
│   ├── router/           静态路由、动态菜单与历史路径映射
│   ├── store/            Pinia 跨页面状态
│   ├── styles/           全局样式、主题变量和基础样式
│   ├── types/            共享类型、接口契约与环境声明
│   ├── utils/            不依赖 Vue 生命周期的通用工具
│   ├── views/            路由页面及私有代码
│   ├── App.vue           根组件
│   └── main.ts           应用入口
├── tests/                Node 回归测试
├── .env.example          环境变量示例，不含密钥
├── index.html
├── package.json
├── package-lock.json
├── tsconfig.json
└── vite.config.ts
```

主题统一放在 `styles`。原 `lib` 已按职责拆分，HTTP 客户端位于 `api/http-client.ts`，纯函数放入 `utils`，依赖响应式状态或组件生命周期的逻辑放入 `composables`。页面私有代码优先就近保留。

## 二、业务域与目录命名

`views`、`api`、`components`、`store`、`constants` 和 `types` 中的业务域与[后端规范](backend.md)一致。下表中的功能路径以页面目录为例，API 文件按第六节组织。

| 迁移前路径 | 当前路径 | 业务职责 |
| --- | --- | --- |
| `identity` | `auth` | 认证、登录、个人账号 |
| `identity/login-log` | `auth/history` | 登录记录 |
| `authorization` | `permission` | 角色、菜单、数据范围 |
| `organization` | `organization` | 员工、部门、内部职务 |
| `settings` | `system` | 系统配置、安全策略、表格偏好 |
| `settings/dict` | `system/dictionary` | 数据字典 |
| `operations/heartbeat` | `system/health` | 运行健康 |
| `audit/operate-log` | `audit/operation` | 操作日志 |
| `file` | `file` | 文件管理 |
| `notification` | `notification` | 消息通知 |
| `workspace`、`errors` | `workspace`、`error` | 工作台、异常页面，仅前端使用 |

招聘域按实际用例创建，分别使用 `candidate`（候选人）、`opening`（招聘职位）、`application`（应聘）、`interview`（面试）、`offer`（录用）。内部职务 `organization/position` 与招聘职位 `opening` 分开。业务规则见[招聘用例](recruiting.md)。

- 目录和普通源码文件用英文小写，多词以短横线连接（kebab-case）。禁止拼音、中文、下划线和不明确的缩写。
- 业务名用单数，技术目录沿用上方名称。保留 `App.vue`、`zh-CN`、`en-US`、`403.vue`、`404.vue` 等约定名称。
- 业务页面原则上不超过 `views/<业务域>/<子业务>/<职责>`。单一功能可省略子业务。目录按需创建，不建空目录。

## 三、页面与组件归属

以[员工管理目录](../../web/src/views/organization/employee)为例，列表页面负责组织页面布局和数据流，表格、弹窗等独立交互由私有组件承载。下方列出实际文件，后续命名表中的示例仅用于说明写法。

```text
views/organization/employee/
├── employee-list.vue
└── components/
    ├── department-tree.vue
    ├── employee-table.vue
    ├── employee-form-modal.vue
    ├── employee-role-selection.ts
    ├── employee-password-modal.vue
    └── employee-department-modal.vue
```

| 使用范围 | 归属 | 示例 |
| --- | --- | --- |
| 路由页面 | 业务目录根部 | `views/organization/employee/employee-list.vue` |
| 页面私有组件 | 当前功能的 `components/` | `components/employee-table.vue` |
| 页面私有组合式函数 | 当前功能的 `composables/` | [角色选择](../../web/src/views/permission/role/composables/use-selected-role-id.ts) |
| 组件私有纯函数 | 与使用它的组件就近放置 | `components/employee-role-selection.ts` |
| 有明确业务归属的复用组件 | `components/<业务域>/` | `components/organization/employee-select.vue` |
| 无业务依赖的通用组件 | `components/common/` | `components/common/boolean-select.vue` |
| 布局专属组件 | `layout/components/` | `layout/components/app-footer.vue` |

普通组件直接使用具名 `.vue` 文件。只有包含多个配套文件的复杂组件才建独立目录，例如 `components/system/table-operator/` 下的 `table-operator.vue`、`table-column-modal.vue` 和 `table-column-merge.ts`。禁止跨页面引用其他页面的私有组件，出现复用需求时按上表提取。

## 四、Vue 文件命名

按**业务主体 + 功能描述 + 组件类型**命名。省略无意义的重复词。业务页面与普通组件使用具名文件，避免以 `index.vue` 隐藏用途。

| 用途 | 命名规则 | 示例 |
| --- | --- | --- |
| 列表、详情 | `xxx-list.vue`、`xxx-detail.vue` | `employee-list.vue`、`employee-detail.vue` |
| 独立新增、编辑页 | `xxx-create.vue`、`xxx-edit.vue` | `employee-create.vue`、`employee-edit.vue` |
| 表单、表格 | `xxx-form.vue`、`xxx-table.vue` | `employee-form.vue`、`employee-table.vue` |
| 搜索、筛选 | `xxx-search.vue`、`xxx-filter.vue` | `employee-search.vue`、`employee-filter.vue` |
| 弹窗、抽屉 | `xxx-modal.vue`、`xxx-drawer.vue` | `employee-form-modal.vue`、`employee-detail-drawer.vue` |
| 选择、树形 | `xxx-select.vue`、`xxx-tree.vue` | `employee-select.vue`、`department-tree.vue` |
| 上传、预览 | `xxx-upload.vue`、`xxx-preview.vue` | `resume-upload.vue`、`resume-preview.vue` |
| 卡片、面板、工具栏 | `xxx-card.vue`、`xxx-panel.vue`、`xxx-toolbar.vue` | `candidate-card.vue`、`permission-panel.vue`、`table-toolbar.vue` |

普通弹窗统一用 `modal`，不混用 `dialog`、`popup`。例如员工页下的 `components/employee-list/index.vue` 改为 `components/employee-table.vue`，与路由页 `employee-list.vue` 区分。将 `employee-password-dialog/index.vue` 规范为 `employee-password-modal.vue`。

## 五、TypeScript 文件命名

| 用途 | 命名规则 | 示例 |
| --- | --- | --- |
| 业务接口 | `xxx-api.ts` | `employee-api.ts` |
| Pinia 状态 | `xxx-store.ts` | `user-store.ts` |
| 类型定义、环境声明 | `xxx-types.ts`、`xxx.d.ts` | `employee-types.ts`、`env.d.ts` |
| 常量、枚举 | `xxx-constants.ts`、`xxx-enums.ts` | `menu-constants.ts`、`employee-enums.ts` |
| 工具、组合式函数 | `xxx-utils.ts`、`use-xxx.ts` | `date-utils.ts`、`use-employee-list.ts` |
| 配置、路由 | `xxx-config.ts`、`xxx-routes.ts` | `app-config.ts`、`auth-routes.ts` |
| 指令、插件 | `xxx-directive.ts`、`xxx-plugin.ts` | `permission-directive.ts`、`permission-plugin.ts` |
| 表格列、校验规则 | `xxx-columns.ts`、`xxx-rules.ts` | `employee-columns.ts`、`employee-rules.ts` |
| Node 回归测试 | `web/tests/xxx.test.mjs` | [employee-role-selection.test.mjs](../../web/tests/employee-role-selection.test.mjs) |

`index.ts` 仅用于模块入口、统一导出和插件注册。工具文件统一使用 `-utils.ts`，不混用 `-util.ts` 或 `-helper.ts`。例如 `store/identity/user.ts` 迁至 `store/auth/user-store.ts`，`constants/authorization/menu-const.ts` 迁至 `constants/permission/menu-constants.ts`。

## 六、从页面追到业务码

当前调用链为[员工列表](../../web/src/views/organization/employee/employee-list.vue) → [私有表格组件](../../web/src/views/organization/employee/components/employee-table.vue) → [employee-api.ts](../../web/src/api/organization/employee-api.ts) → [http-client.ts](../../web/src/api/http-client.ts) → `POST /employee/query`。变更接口时双向核对参数、[响应和分页类型](../../web/src/types/api-types.ts)、空结果与错误态。

业务接口文件按 `api/<业务域>/<业务主体>-api.ts` 组织，如 `api/organization/employee-api.ts`、`api/permission/role-menu-api.ts`、`api/system/dictionary-api.ts`。页面和组件统一调用 API 层，禁止直接调用 Axios 或重复实现请求拦截器。

| 操作 | API 对象方法 |
| --- | --- |
| 全量列表、分页、详情 | `getList()`、`getPage()`、`getDetail()` |
| 新增、修改、删除、批量删除 | `create()`、`update()`、`remove()`、`batchRemove()` |
| 启用、禁用 | `enable()`、`disable()` |
| 导入、导出、上传、下载 | `importData()`、`exportData()`、`upload()`、`download()` |

- 按实际业务语义选用方法，只为已有能力提供封装。例如 `employeeApi.getPage(params)` 对应员工分页查询，保留 `POST /employee/query`、请求参数和响应结构。
- 保留 [ApiResponse](../../server/src/main/java/org/openats/common/response/ApiResponse.java) 的业务码语义。成功码为 `0`，客户端另有 `1` 的兼容处理。`30007`、`30008` 等按现有分支处理。不能仅凭 HTTP 200 判断成功，也不能直接套用其他系统的 302/401 规则。
- 分别验证普通 JSON、加密请求与响应、文件 Blob。涉及身份、权限、文件或外部系统时同步查阅[访问控制](access.md)。

## 七、代码标识符与前后端类型

| 对象 | 命名方式 | 示例 |
| --- | --- | --- |
| Vue 组件、类型、接口、枚举 | PascalCase | `EmployeeList`、`EmployeeQuery`、`EmployeeStatus` |
| 变量、函数、API 对象 | camelCase | `employeeList`、`getEmployeeList`、`employeeApi` |
| 布尔变量 | `is`、`has`、`can`、`should` 开头 | `isLoading`、`canEdit` |
| 常量 | UPPER_SNAKE_CASE | `MAX_UPLOAD_SIZE` |
| 组合式函数、Pinia Store | `useXxx`、`useXxxStore` | `useEmployeeList`、`useUserStore` |
| 事件处理函数 | `handleXxx` | `handleSubmit` |
| CSS 类名 | kebab-case | `employee-container` |

以员工管理为例，按字段契约对齐类型。后端 `EmployeeQueryDTO` 对应前端 `EmployeeQuery`，`EmployeeVO` 对应 `Employee`。新增与编辑字段相同时可复用 `EmployeeForm`，不同时分别用 `EmployeeCreateForm` 和 `EmployeeUpdateForm`。保留原 JSON 键名，不能为统一变量风格修改接口字段。

## 八、Vue、样式与图标

- 新组件使用 `<script setup lang="ts">`，保持 [TypeScript 严格模式](../../web/tsconfig.json)。跨目录引用沿用 `/@/`，同一功能内可用相对路径。
- 局部交互状态留在组件内，跨页面共享状态再放入 Pinia。复用已有组件和主题变量，局部样式优先使用 `<style scoped lang="less">`。
- 修改 UI 前检查 [package.json](../../web/package.json)、图标组件和样式。沿用 `@ant-design/icons-vue`，标准概念优先用现有图标。确无合适业务图标时使用 `icon-design` 绘制可编辑 SVG。
- 自定义图标匹配现有尺寸、描边、圆角、留白和视觉重量，优先使用 `currentColor`。使用稳定文件名或组件名，在亮暗背景按实际尺寸检查与按钮及标签的对齐。

### Ant Design Vue 组件复用

- 开发界面前先查同类页面及已有业务组件。下拉选择、日期、表单校验、表格、弹窗等标准交互优先复用项目现有的 Ant Design Vue 组件，沿用其键盘操作、焦点管理和主题样式。仅在现有组件无法满足具体交互时自定义相应部分。
- 多个入口共用同一行为时抽成业务组件。例如员工登录页、后台设置和招聘官网统一使用[语言选择器](../../web/src/i18n/language-select.vue)，由它封装 Ant Design Vue Select。各入口只处理切换后的页面行为。

### 三语界面

- 新增或修改的界面文案随功能同步交付简体中文（默认，`zh_CN`）、繁體中文（`zh_TW`）和 English（`en_US`）。覆盖标签、选项、占位符、校验提示、确认框、空状态和无障碍名称。
- 复用[现有国际化入口](../../web/src/i18n/index.ts)。固定业务文案沿用 `ui` / `$ui` 和两份对应译文词典，带数量或变量的完整句子用 vue-i18n 参数插值。状态和选项按当前语言生成显示文本，提交值始终使用稳定的业务编码。姓名、履历正文及企业自填内容保留原文，有对应语言版本时展示该版本。
- 验收时在受影响的页面切换三种语言，展开下拉框、触发校验并检查当前选中项，确认文案即时更新、刷新后保留语言选择。运行[词典覆盖测试](../../web/tests/ui-language.test.mjs)，并按实际业务含义核对繁体和英文译文。

## 九、动态路由与权限

1. 目录整理保持业务逻辑、页面布局、交互、浏览器 URL、权限标识和接口契约不变。核对静态路由、动态菜单、组件引用、Pinia 标识、缓存和标签页。
2. [路由入口](../../web/src/router/index.ts) 通过 `import.meta.glob('../views/**/*.vue')` 收集页面。菜单 `path` 决定浏览器地址，`component` 对应 `views` 下的真实文件，大小写和扩展名必须一致。文件缺失时路由可能被跳过。
3. [历史路径映射](../../web/src/router/legacy-views.json) 保留 13 条原始路径和 9 条本轮迁移前路径，共 22 条直达别名。例如 `/system/employee/index.vue` 指向 `/organization/employee/employee-list.vue`。当前加载器只查一次别名。再次移动页面时，将历史路径和迁移前路径都直接映射到最终文件，避免链式跳转。禁止通过重灌基线修复存量菜单。
4. [迁移检查脚本](../../scripts/check_migration.py) 按后端业务域、新目录格式和旧菜单逐项校验。`api/http-client.ts` 是公共客户端，`workspace` 和 `error` 仅供前端使用。以后移动菜单页面时同步更新脚本中的 `page_history` 及别名表，检查路径存在性、大小写、导入和历史菜单。
5. 核对菜单动作、[权限指令](../../web/src/directives/permission-directive.ts)与服务端授权。有权用户验证菜单进入、深链、刷新和数据加载。无权用户验证操作不可见，并用隔离请求确认服务端拒绝。撤权后单独验证旧会话。

## 十、表单、会话与异步请求

### 查询和保存分开控制

- `v-privilege` 会移除无权元素，不能阻止组件初始化、查询和回调。通过响应式 `hasWebPermission` 控制页签、加载条件和提交入口。参照[角色页签](../../web/src/views/permission/role/components/role-setting.vue)，只加载获准的目录和页签，不用写权限推导读权限。
- [useAuthorizedQuery](../../web/src/composables/use-authorized-query.ts) 的查询键包含当前目标，无权限或未选中时返回 `null`。数据完整且 `ready` 后才允许全量保存。发请求或打开确认框前用 `capture()` 取得校验函数，回调时复核请求代次、目标和会话。写操作还要复核写权限。
- 验证 A 切到 B、A → B → A、关闭重开弹窗、撤权后刷新、加载失败再重试。旧结果不能覆盖新数据、结束新请求的加载状态或提交给错误对象。菜单树和数据范围不能把未加载的选项当空集合保存。

### 共享字段与员工选择

- 接口字段缺失、`null`、空数组按各自契约处理。先从响应类型、可空性、组件事件参数和模板引用排查类型错误。使用类型收窄或校验，不关严格模式，不用批量 `any`、`@ts-ignore` 或无依据的断言消除报错。
- 参照[员工角色选择逻辑](../../web/src/views/organization/employee/components/employee-role-selection.ts)和[员工表单](../../web/src/views/organization/employee/components/employee-form-modal.vue)。编辑时角色 ID 或名称缺失、两列不匹配、未改角色时省略 `roleIdList`。显式清空才提交空数组。保留不能移除的已有角色，不按可新增列表重建全部关联。
- 新增成员动作允许用 `GET /role/assignable` 获取可委派角色，用 `GET /role/employee/selectedIds/{roleId}` 排除已关联成员。不要为选人加载整个管理目录。[选人组件](../../web/src/components/organization/employee-table-select-modal.vue)搜索、重置、翻页均限定 `disabledFlag=false`，已有停用成员在管理列表仍可见。同步验证消息收件人。

### 业务码和跨窗口登录

- 复用 [HTTP 客户端](../../web/src/api/http-client.ts)。`30005` 提示无权并保留会话，`10001` 通用错误也不退出。`30007`、`30008`、`30012` 按现有失效分支处理。旧请求、确认框、定时器只能结束原登录。多窗口换号时检查资料、路由、缓存和未完成的读写。
- 文件下载要等待请求，识别 Blob 中的 JSON 业务错误，拒绝时不生成下载。区分带附件名的合法 JSON 文件。私有图片和本地预览在替换、卸载或退出时释放对象 URL。切换账号后旧响应不能触发下载或恢复旧预览。参考[会话测试](../../web/tests/login-session.test.mjs)和[私有图片测试](../../web/tests/private-images.test.mjs)。


登录页复用本次导航的验证码请求，离开时释放定时器；迟到的旧请求不能覆盖新验证码。见[登录挑战回归](../../web/tests/login-challenges.test.mjs)。

相关命令见[验证指南](verification.md)。
