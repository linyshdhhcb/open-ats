# 防复发记录

出现重复风险时先复现、修复根因，搜索同类实现并清理错误示例。已有测试先扩充，仅可机械判定的模式才增加静态检查。在此登记稳定测试入口。若重命名用例须复核原断言后同步。Quick 检查方法存在，Backend 负责执行。

| 历史问题 | 可观察的反例 | Java 回归 |
|---|---|---|
| 忽略流程和访问身份 | 缺访问号时不得推进 | ApplicationAccessPostgresTest#advanceRequiresExplicitVisitAndFlow |
| 约面推断当前访问 | 缺访问及不一致回执均应拒绝 | InterviewAccessPostgresTest#scheduleRequiresVisitAndCurrentReceipt |
| 删除接口仍返回成功 | 有权限的员工访问旧路径应得 404 | PermissionAccessPostgresTest#retiredMemberListDoesNotDispatchEvenForAuthorizedReader |
| 文件存在第二条下载路径 | 旧路径不得调用存储 | FileControllerTest#retiredPathNeverDispatchesToStorage |
| 分工资格不一致 | 迁移资格来自同一负责人分工 | FlowMigrationPostgresTest#migrationEligibilityFollowsTheSingleOwnerGrant |
| 空动作仍展示可授权字段 | 不提供无效字段选项 | RecruitingRolePolicyTest#fieldPickerHidesUnusableFieldsWithoutChangingCompanyApproval |
