# OpenATS 开发约定 · 历史提案

> 仅供回顾。编码时使用[生效的根入口](../../AGENTS.md)和[开发清单](coding-checklist.md)。下文保留原提案，不要复制或覆盖当前规则。

以下路径相对 open-ats/。仅改本项目，旁边的 smart-admin/ 是只读上游。先看现有改动，保留用户文件。不要手改 .runtime、target、dist、node_modules 或通过更新上游快照掩盖差异。

## 开始前

- 先核对 docs/migration.md、docs/smart-admin-review.md 第 5 节和 docs/product-definition.md 相关条目。R 是角色，P 加两位数字是入口，F 是功能，P0/P1/P2 是交付阶段。产品规划不代表功能已交付。
- 确认改动属于哪个域，找一个真实调用方和一条可验证的预期。单域小改直接处理。跨域、跨端或涉及授权，先列调用链、受影响契约、失败副作用和验证方法。
- 下表按需阅读，通常一份主规则加一份相关专题即可。命中多项安全或业务约束时全部核对。以代码、配置和测试判断现状，以已确认产品规则判断预期。两者冲突时写清差异，不能自行重定义业务。

| 触发条件 | 阅读 |
| --- | --- |
| Java、接口、跨域、Mapper、事务 | docs/ai-rules/backend.md |
| 身份、权限、数据、文件、API、密钥、集成 | docs/ai-rules/access.md |
| 招聘业务、状态变化、后台任务、产品 Agent | docs/ai-rules/recruiting.md |
| 页面、图标、组件、菜单、请求封装 | docs/ai-rules/web.md |
| 选取验证命令、交付或修改本规则 | docs/ai-rules/verification.md |

## 不可绕过的边界

- 单 server/pom.xml，Java 17。新业务归 org.openats.modules.<域>。跨域仅依赖对方 api 包及其子包，包含公开事件类型。禁止跨域访问 Mapper、实体和私有服务，保持无环。禁止恢复 legacy-imports.txt 或放宽架构测试。
- 一人可多次应聘。内部职务 position 不充当招聘职位 opening。配置与业务规则分离。新功能先对照产品定义相应权限与验收场景，禁止按规划批量建空模块。
- Vue 3、Ant Design Vue、@ant-design/icons-vue、Less。菜单组件路径与磁盘大小写一致，路由改动验证深链和刷新。
- 应用开发及明确安全审查使用 $linyi-app-security。只用隔离虚构数据，覆盖允许和拒绝。禁止提交凭据、演示账号、真实简历及导出数据，禁止将项目数据发送给外部扫描服务。
- 数据库结构、生产、破坏性操作及业务规则变更需单独确认。可先做独立分析与测试设计。database/baseline.sql 仅供全新隔离空库，绝不对存量库执行。

## 交付

后端在 server 执行 mvn clean package，前端在 web 执行 npm ci --ignore-scripts 和 npm run build。按改动补针对性验证。报告实际结果、未测项和失败原因。迁移相关覆盖与未验收项更新 docs/migration-result.md。不要将旧记录当成本次执行结果。
