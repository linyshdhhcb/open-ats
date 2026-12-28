# OpenATS 开发约定

编码前先读 [开发清单](docs/ai-rules/coding-checklist.md)，按任务查阅 [专题索引](docs/ai-rules/README.md) 中的后端、前端、访问控制或招聘规则。涉及接口、数据、文件或身份时同时阅读 [访问控制](docs/ai-rules/access.md)，交付前按 [验证清单](docs/ai-rules/verification.md) 选取受影响的检查。

当前版本与证据见 [项目现状](docs/STATUS.md)，分支、环境及文档归属见 [开发与贡献约定](CONTRIBUTING.md)。涉及产品规则查 docs/product-definition.md；仅在处理历史迁移或上游裁剪时查 docs/migration.md、docs/smart-admin-review.md。R、P、F 分别标识角色、入口与功能，P0/P1/P2 表示阶段。开发招聘领域之前核对相应产品规则和验收场景。

- 只维护 server/pom.xml。新增 Java 包放 org.openats.modules.<业务域>，跨域只使用公开 api 或其中声明的事件。禁止跨域引用 Mapper、实体、内部服务及新增例外清单。目录与命名见 docs/foundation-normalization.md。
- 领域示例为 opening、candidate、application、interview、offer。一个候选人可有多条应聘。内部职务 position 不得充当招聘职位。配置与业务规则分离。
- Vue 3、Ant Design Vue、@ant-design/icons-vue 与 Less 沿用现有约定。菜单组件路径与磁盘大小写一致，更新后测试深链和刷新。
- 使用隔离虚构数据做允许与拒绝用例。禁止把演示账号、凭据、真实简历或导出数据写入仓库。数据库结构、业务规则和生产变更另行确认。勿对已有数据库执行 baseline.sql。
- 后端在 server 执行 mvn clean package，前端在 web 执行 npm ci --ignore-scripts 和 npm run build。招聘功能的测试覆盖与未验收项写入对应版本验收文档，并同步 docs/STATUS.md；基础工程迁移记录保留在 docs/migration-result.md。
