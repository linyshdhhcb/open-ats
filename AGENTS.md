# OpenATS 编码入口

单人维护，按本次改动选择需要的材料。环境、分支、提交和发布方式见 [CONTRIBUTING.md](CONTRIBUTING.md)；要确认某项能力实现到哪一步，查[项目现状](docs/STATUS.md)及其验收证据。

- 改实现时从[技术专题](docs/ai-rules/README.md)选相关页。涉及身份、权限、数据、接口、文件或集成时，加读[访问控制](docs/ai-rules/access.md)。
- 改招聘行为前，对照[产品定义](docs/product-definition.md)与既有用例。变更表结构、业务规则或生产环境前确认授权；已有授权覆盖同一事项时直接执行。
- 使用隔离虚构数据验证；真实简历、数据库导出、可用口令和令牌不得提交。已有库按版本迁移，baseline.sql 仅用于新库。
- 完成后按[验证指南](docs/ai-rules/verification.md)检查受影响路径，说明结果及未测范围。小修复直接随提交记录；功能完成度或限制发生变化时更新项目现状。
