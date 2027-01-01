# OpenATS 编码入口

单人维护，按本次改动选择需要的材料。环境、分支、提交和发布方式见 [CONTRIBUTING.md](CONTRIBUTING.md)；要确认某项能力实现到哪一步，查[项目现状](docs/STATUS.md)及其验收证据。

- 多步骤开发、审查或交付先读 [OpenATS 工作流](.agents/skills/openats-workflow/SKILL.md)，按[使用说明](docs/versions/v0.6.2/usage.md)选择需要的专项技能。用户只要求解释、评估或设计时保持只读。小改动可直接按专题处理。
- 跨会话任务按[检查点手册](docs/versions/v0.6.3/usage.md)保存与恢复进度。修改业务行为先查[功能地图](docs/feature-map/README.md)，同步受影响的行为和验收证据。
- 开发或调整功能时，先按[工程设计与扩展](docs/ai-rules/README.md#工程设计与扩展)检查现有实现与调用方，优先在原业务路径上修改；重复判断或职责混杂已妨碍本次变更时，先做局部重构。
- 改实现时从[技术专题](docs/ai-rules/README.md)选相关页。涉及身份、权限、数据、接口、文件或集成时，加读[访问控制](docs/ai-rules/access.md)。
- 改招聘行为前，对照[产品定义](docs/product/definition.md)与既有用例。变更表结构、业务规则或生产环境前确认授权；已有授权覆盖同一事项时直接执行。
- 使用隔离虚构数据验证；真实简历、数据库导出、可用口令和令牌不得提交。只支持当前契约，保留业务版本、操作记录和撤权事实。baseline.sql 仅用于空库。已有 056 升级与 057 维护参照[结构说明](docs/versions/v0.7/database.md)，后续结构变更另行审批。
- [版本计划](release.json)和[招聘分工目录](contracts/recruiting.json)为构建输入。改动前核对实际调用者与拒绝行为，禁止直接改生成物。执行[分层回归](docs/ai-rules/verification.md#聚合回归如何判读)，对照独立授权矩阵与测试证据。
- 完成后按[验证指南](docs/ai-rules/verification.md)检查受影响路径，说明结果及未测范围。小修复直接随提交记录；功能完成度或限制发生变化时更新项目现状。
