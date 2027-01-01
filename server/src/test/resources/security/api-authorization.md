# OpenATS 管理端接口授权矩阵

这是 Spring Security 回归测试的独立预期。维护者逐行评审，禁止从控制器注解、路由扫描结果或菜单种子回填预期。以 HTTP 方法和完整 Spring MVC 路径模板共同定位接口。每行同时固定处理方法、入口要求、基线菜单动作编号，并说明业务对象。

- PUBLIC 允许匿名进入。业务校验仍适用。
- STAFF 要求有效员工会话，不要求额外动作码。本人操作、文件归属等条件在进入方法后继续执行。
- ADMIN 要求员工的管理员标志。普通角色、同名角色和全动作授权均不能代替。
- 其余入口值是具体动作码。有效员工需持有该动作或匹配的授权模式，管理端管理员也能通过动作检查。角色名不作为动作授权。菜单 ID 对应 PostgreSQL 基线中的按钮，权限类型为 1，API 和 Web 编码均与该行一致。
- 对象说明记录当前处理范围，供服务层用例和后续业务评审使用。通过入口不代表对任意对象都能成功操作。此表不授予招聘数据权限。

## 如何读取回归证据

所有行都由 `ManagementAccessTest#enforceEndpointContract` 按方法和路径逐条执行。此处在实际方法授权后截断，未进入业务方法体。后两列说明这一共同检查以外的证据。

- **身份** 检查控制器传给服务的当前员工或操作人。**流程** 检查登录、验证码、策略开关、接口与范围选项或通过授权后的写入参数。
- **对象** 检查允许和拒绝路径中的操作范围或目标选择，包含下游服务，可使用存储替身。**数据库** 通过隔离 PostgreSQL 验证查询结果或写入范围。写入类用例还会独立读回提交后的记录。
- 管理目录按读取动作授权。员工分页仍要求 STAFF，角色字段独立检查按钮 275。验证码还要检查 Redis 写入与过期时间。
- 每行只列代表性用例。类名和方法名以 `#` 分隔，多项以英文逗号分隔。Java 检查引用能唯一定位到非禁用的 JUnit 测试方法。运行入口专项只会检查引用，完整验证还需运行被引用的测试并检查跳过项。测试与资源说明是否语义一致仍需评审。

## 登录、会话与安全策略

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /login | PUBLIC | - | LoginController.login | 按登录策略校验账号、验证码、凭据及二次验证，成功后签发会话 | 流程 | LoginFlowTest#onlyVerifiedLoginsCreateASessionAndLogoutInvalidatesIt |
| GET | /login/getCaptcha | PUBLIC | - | LoginController.getCaptcha | 登录验证码 | 流程 | AuthenticationAccessPostgresTest#publicAndStaffCaptchasHaveSeparateExpiringKeys |
| GET | /login/getTwoFactorLoginFlag | PUBLIC | - | LoginController.getTwoFactorLoginFlag | 只读取登录二次验证开关 | 流程 | AuthenticationAccessPostgresTest#policyFlagsUseIndependentSettings |
| GET | /login/sendEmailCode/{loginName} | PUBLIC | - | LoginController.sendEmailCode | 按二次验证开关、账号状态、邮箱及发送窗口处理 | 流程 | LoginVerificationTest#unavailableAccountsDoNotRevealStateOrSend, LoginVerificationTest#simultaneousSendsOnlyDeliverOnce |
| GET | /login/getLoginInfo | STAFF | - | LoginController.getLoginInfo | 当前员工资料、菜单和当前会话 | 对象 | LoginServiceTest#refreshUsesCurrentProfileDepartmentAndGrantsWithoutMutatingTheSource, LoginServiceTest#unavailableAccountsCannotRefreshOrReadDetails |
| GET | /login/logout | STAFF | - | LoginController.logout | 注销当前会话 | 对象 | LoginServiceTest#logoutRevokesOnlyCurrentTokenAndAuditsThePrincipal, LoginServiceTest#missingUserOrCredentialCannotRefreshOrLogout |
| GET | /support/captcha | STAFF | - | CaptchaController.generateCaptcha | 会话内验证码 | 流程 | AuthenticationAccessPostgresTest#publicAndStaffCaptchasHaveSeparateExpiringKeys |
| POST | /support/protect/loginFail/queryPage | ADMIN | - | SecurityPolicyController.queryPage | 登录失败记录分页 | 数据库 | AuthenticationAccessPostgresTest#administratorFiltersLoginFailures |
| POST | /support/protect/loginFail/batchDelete | ADMIN | - | SecurityPolicyController.batchDelete | 按所选记录批量清理 | 对象 | ManagementWritesTest#onlyAdminClearsSelectedFailures |
| GET | /support/protect/level3protect/getConfig | ADMIN | - | SecurityPolicyController.getConfig | 读取系统安全策略 | 数据库 | AuthenticationAccessPostgresTest#onlyAdministratorReadsFullPolicy |
| POST | /support/protect/level3protect/updateConfig | ADMIN | - | SecurityPolicyController.updateConfig | 修改系统安全策略 | 流程 | SecurityPolicyServiceTest#onlyApplyPolicyAfterSuccessfulPersistence |

## 登录与操作日志

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /support/loginLog/page/query | support:loginLog:query | 203 | LoginLogController.queryByPage | 管理查询登录记录 | 数据库 | AuthenticationAccessPostgresTest#loginQueryUsesActionAndKeepsPersonalScopeSeparate |
| POST | /support/loginLog/page/query/login | STAFF | - | LoginLogController.queryByPageLogin | 仅本人，会话覆盖用户 ID 和类型 | 身份 | PersonalAccessTest#personalHistoryOverridesBothUserFields |
| POST | /support/operateLog/page/query | support:operateLog:query | 204 | AuditLogController.queryByPage | 管理查询操作记录 | 数据库 | AuthenticationAccessPostgresTest#operationQueryDoesNotGrantDetailOrChangePersonalScope |
| GET | /support/operateLog/detail/{operateLogId} | support:operateLog:detail | 205 | AuditLogController.detail | 指定操作记录详情，独立于列表权限 | 数据库 | AuthenticationAccessPostgresTest#detailIsIndependentAndUsesRequestedId |
| POST | /support/operateLog/page/query/login | STAFF | - | AuditLogController.queryByPageLogin | 仅本人，会话覆盖操作人 ID 和类型 | 身份 | PersonalAccessTest#personalHistoryOverridesBothUserFields |

## 部门、员工与内部职务

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET | /department/treeList | STAFF | - | DepartmentController.departmentTree | 部门树 | 数据库 | OrganizationAccessPostgresTest#departmentDirectoryPreservesHierarchy |
| GET | /department/listAll | STAFF | - | DepartmentController.listAll | 部门目录 | 数据库 | OrganizationAccessPostgresTest#departmentDirectoryPreservesHierarchy |
| POST | /department/add | system:department:add | 86 | DepartmentController.addDepartment | 在指定层级新增部门 | 流程 | OrganizationWriteTest#departmentCreationUsesRequestedParent |
| POST | /department/update | system:department:update | 87 | DepartmentController.updateDepartment | 修改指定部门 | 对象 | OrganizationWriteTest#departmentUpdateRequiresParentAndExistingTarget |
| GET | /department/delete/{departmentId} | system:department:delete | 88 | DepartmentController.deleteDepartment | 有员工或子部门时不可删除 | 对象 | OrganizationWriteTest#departmentDeletionRequiresEmptyTarget |
| POST | /employee/query | STAFF | - | EmployeeController.query | 未删除员工分页，角色名称和 ID 仅对持有 system:employee:role:query（按钮 275）的员工或管理员返回 | 数据库 | OrganizationAccessPostgresTest#employeePageIncludesChildrenAndExcludesDeleted, OrganizationAccessPostgresTest#employeeRoleFieldsFollowTheCurrentGrant |
| GET | /employee/queryAll | STAFF | - | EmployeeController.queryAllEmployee | 员工目录，支持状态筛选 | 数据库 | OrganizationAccessPostgresTest#employeeDirectoryFiltersStatus |
| GET | /employee/getAllEmployeeByDepartmentId/{departmentId} | STAFF | - | EmployeeController.getAllEmployeeByDepartmentId | 按部门查询员工 | 数据库 | OrganizationAccessPostgresTest#employeeDepartmentListsOnlyDirectMembers |
| POST | /employee/add | system:employee:add | 91 | EmployeeController.addEmployee | 新增员工，分配角色还需目标启用、成员新增权限及委派上限 | 数据库 | OrganizationAccessPostgresTest#creationRollsBackRejectedAssignments, OrganizationAccessPostgresTest#creationHonorsIdentityAndRoleBoundaries, RoleGrantTest#employeeMaintenanceAloneCannotAssignRolesOnCreateOrEdit |
| POST | /employee/update | system:employee:update | 92 | EmployeeController.updateEmployee | 替换已有角色需查看员工角色并分开复核增减动作，省略列表保持原值 | 对象 | RoleGrantTest#editingOwnMembershipCannotAddEvenForAdministrator, RoleGrantTest#grantedEditorMayAssignWithinAuthority, RoleGrantTest#editingWithoutRoleVisibilityCanOnlyPreserveAssignments |
| GET | /employee/update/disabled/{employeeId} | system:employee:disabled | 93 | EmployeeController.updateDisableFlag | 变更指定账号状态并触发会话撤销 | 数据库 | OrganizationAccessPostgresTest#statusChangeRevokesOnlyTargetDevices, EmployeePasswordChangeTest#statusChangeNotifiesOnlyTheUpdatedEmployee, PasswordSessionRevocationTest#changesOutsideTransactionsRevokeOnlyTheAffectedEmployeesImmediately |
| POST | /employee/update/batch/department | system:employee:department:update | 94 | EmployeeController.batchUpdateDepartment | 指定员工批量调部门，核对员工集合 | 对象 | OrganizationWriteTest#employeeTransferRequiresCompleteBatch |
| POST | /employee/update/batch/delete | system:employee:delete | 96 | EmployeeController.batchUpdateDeleteFlag | 批量逻辑删除并触发会话撤销 | 数据库 | OrganizationAccessPostgresTest#batchDeletionRevokesOnlySelectedEmployees, EmployeePasswordChangeTest#batchDeletionStillNotifiesEveryEmployeeWhenRevocationFails, PasswordSessionRevocationTest#changesOutsideTransactionsRevokeOnlyTheAffectedEmployeesImmediately |
| GET | /employee/update/password/reset/{employeeId} | system:employee:password:reset | 95 | EmployeeController.resetPassword | 非管理员不得重置管理员密码，成功后撤销目标会话 | 对象 | EmployeePasswordChangeTest#delegatedResetRejectsPrivilegedAndUnclassifiedTargetsBeforeGeneratingACredential, EmployeePasswordChangeTest#delegatedResetOfEmployeeAndAdministratorResetOfAdministratorRevokeOnlyTheTarget |
| POST | /employee/update/center | STAFF | - | EmployeeController.updateCenter | 个人资料绑定当前员工 | 身份 | PersonalAccessTest#personalChangesOverrideTheSubmittedEmployeeId |
| POST | /employee/update/avatar | STAFF | - | EmployeeController.updateAvatar | 当前员工及本人所有的合规头像 | 对象 | PersonalAccessTest#personalChangesOverrideTheSubmittedEmployeeId, EmployeeAvatarTest#onlyCurrentEmployeeCanBindTheirOwnImage |
| POST | /employee/update/password | STAFF | - | EmployeeController.updatePassword | 当前员工，核对原密码，成功后撤销会话 | 对象 | PersonalAccessTest#personalChangesOverrideTheSubmittedEmployeeId, EmployeePasswordChangeTest#selfChangeRejectsAnotherTargetAndWrongOldPasswordWithoutWrites, EmployeePasswordChangeTest#successfulSelfChangeSavesHistoryAndRevokesOwnSessions |
| GET | /employee/getPasswordComplexityEnabled | STAFF | - | EmployeeController.getPasswordComplexityEnabled | 只读取密码复杂度开关 | 流程 | OrganizationAccessPostgresTest#passwordComplexityReturnsOnlyTheFlag, AuthenticationAccessPostgresTest#policyFlagsUseIndependentSettings |
| GET | /position/queryList | STAFF | - | PositionController.queryList | 员工选用的内部职务列表 | 数据库 | OrganizationAccessPostgresTest#positionOptionsExcludeDeleted |
| POST | /position/queryPage | ADMIN | - | PositionController.queryPage | 内部职务管理分页 | 数据库 | OrganizationAccessPostgresTest#positionPageRequiresAdministrator |
| POST | /position/add | ADMIN | - | PositionController.add | 新增内部职务 | 流程 | OrganizationWriteTest#positionCreationUsesSubmittedFields |
| POST | /position/update | ADMIN | - | PositionController.update | 修改指定内部职务 | 流程 | OrganizationWriteTest#positionUpdateUsesRequestedId |
| POST | /position/batchDelete | ADMIN | - | PositionController.batchDelete(ValidateList) | 批量删除内部职务 | 流程 | OrganizationWriteTest#positionBatchDeletionUsesSelectedIds |
| GET | /position/delete/{positionId} | ADMIN | - | PositionController.batchDelete(Long) | 删除单个内部职务 | 流程 | OrganizationWriteTest#singlePositionDeletionUsesOnlyRequestedId |

## 菜单、角色、成员与数据范围

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET | /menu/query | system:menu:query | 270 | MenuController.queryMenuList | 菜单目录 | 数据库 | PermissionAccessPostgresTest#menuListRequiresConnectedNonDeletedRows |
| GET | /menu/detail/{menuId} | system:menu:query | 270 | MenuController.getMenuDetail | 指定菜单详情 | 数据库 | PermissionAccessPostgresTest#menuDetailUsesRequestedId |
| GET | /menu/tree | system:menu:query | 270 | MenuController.queryMenuTree | 菜单树 | 数据库 | PermissionAccessPostgresTest#menuTreeHonorsOnlyMenu |
| GET | /menu/auth/url | ADMIN | - | MenuController.getAuthUrl | 读取系统接口地址清单 | 流程 | PermissionAccessPostgresTest#urlCatalogExcludesPublicEndpoints |
| POST | /menu/add | system:menu:add | 105 | MenuController.addMenu | 新增菜单定义 | 身份 | StaffIdentityConsumersTest#menuWritesUseTheCurrentActorInsteadOfSubmittedIds |
| POST | /menu/update | system:menu:update | 106 | MenuController.updateMenu | 锁内复核，已分配菜单新增或恢复动作须校验本人持有关系、委派权限及新增动作 | 对象 | PermissionDefinitionTest#cannotDelegateAnUnownedActionToAnotherAssignedMenu, PermissionDefinitionTest#mayDelegateAnOwnedActionToAnotherAssignedMenu |
| GET | /menu/batchDelete | system:menu:batchDelete | 40 | MenuController.batchDeleteMenu | 逻辑删除选中菜单及其下级菜单 | 身份 | StaffIdentityConsumersTest#menuWritesUseTheCurrentActorInsteadOfSubmittedIds |
| GET | /role/get/{roleId} | system:role:query | 271 | RoleController.getRole | 指定角色详情 | 数据库 | PermissionAccessPostgresTest#roleDetailUsesRequestedId |
| GET | /role/getAll | system:role:query | 271 | RoleController.getAllRole | 角色目录 | 数据库 | PermissionAccessPostgresTest#roleCatalogIsShared |
| GET | /role/assignable | system:role:employee:add | 103 | RoleController.assignable | 按操作者可委派的菜单和数据范围提供角色 ID 与名称 | 数据库 | PermissionAccessPostgresTest#assignableRolesRespectBothDelegationLimits |
| POST | /role/add | system:role:add | 97 | RoleController.addRole | 新增角色定义 | 对象 | ManagementWritesTest#createRoleChecksUniqueness |
| POST | /role/update | system:role:update | 99 | RoleController.updateRole | 锁内复核，不可改变本人持有角色的编码 | 对象 | PermissionDefinitionTest#cannotRenameOwnGrantedRoleCode, PermissionDefinitionTest#mayEditOwnRoleLabelWithUnchangedCode |
| GET | /role/delete/{roleId} | system:role:delete | 98 | RoleController.deleteRole | 锁内复核，存在成员时不可删除 | 数据库 | ManagementWritesTest#deleteRoleRequiresFreshGrantsAndNoMembers, PermissionAccessPostgresTest#residualAssignmentsStillBlockRoleDeletion |
| GET | /role/menu/getRoleSelectedMenu/{roleId} | system:role:menu:query | 272 | RoleMenuController.getRoleSelectedMenu | 指定角色的菜单勾选情况 | 数据库 | PermissionAccessPostgresTest#selectedMenusBelongToRequestedRole |
| POST | /role/menu/updateRoleMenu | system:role:menu:update | 104 | RoleMenuController.updateRoleMenu | 锁内复核新增菜单，禁止给本人角色增权，非管理员受可委派菜单限制 | 对象 | RoleGrantTest#mixedMenuEditsCheckSelfAndDelegationBeforeReplacement |
| GET | /dataScope/list | system:role:dataScope:query | 273 | DataScopeController.dataScopeList | 数据范围选项 | 流程 | PermissionAccessPostgresTest#scopeOptionsAreOrdered |
| GET | /role/dataScope/getRoleDataScopeList/{roleId} | system:role:dataScope:query | 273 | RoleDataScopeController.dataScopeListByRole | 指定角色的数据范围 | 数据库 | PermissionAccessPostgresTest#scopesBelongToRequestedRole |
| POST | /role/dataScope/updateRoleDataScopeList | system:role:dataScope:update | 100 | RoleDataScopeController.updateRoleDataScopeList | 锁内复核范围提升，禁止扩大本人角色范围，非管理员受可委派范围限制 | 对象 | RoleGrantTest#dataScopeChangesCheckSelfAndDelegationBeforeWrite |
| POST | /role/employee/queryEmployee | system:role:employee:query | 274 | RoleEmployeeController.queryEmployee | 指定角色的日常成员含停用账号，残留分页只返回待清理员工 ID | 数据库 | PermissionAccessPostgresTest#memberPageCombinesRoleAndKeyword, PermissionAccessPostgresTest#memberPageIsRoleSpecific, PermissionAccessPostgresTest#membershipSeparatesDisabledAndResidualAccounts |
| GET | /role/employee/selectedIds/{roleId} | system:role:employee:add | 103 | RoleEmployeeController.selectedIds | 仅返回目标角色中未删除员工的 ID，用于新增成员时排除原有关联 | 数据库 | PermissionAccessPostgresTest#selectedIdsExcludeDeletedAndCarryNoProfiles |
| GET | /role/employee/getRoles/{employeeId} | ADMIN | - | RoleEmployeeController.getRoleByEmployeeId | 指定员工的角色勾选情况 | 数据库 | PermissionAccessPostgresTest#selectedRolesBelongToRequestedEmployee |
| POST | /role/employee/batchAddRoleEmployee | system:role:employee:add | 103 | RoleEmployeeController.addEmployeeList | 锁内复核动作，新增成员不得包含本人，非管理员受菜单和范围上限约束，仅可新分配给有效员工 | 数据库 | PermissionAccessPostgresTest#addMembersChecksDelegationAndRejectsSelf, RoleGrantTest#administratorCannotAddSelfInMixedBatch, RoleGrantTest#delegatedRoleCannotExceedActorMenuOrScope, PermissionAccessPostgresTest#newAssignmentsRequireActiveTargets |
| GET | /role/employee/removeEmployee | system:role:employee:delete | 102 | RoleEmployeeController.removeEmployee | 锁内复核单个成员移除动作 | 数据库 | PermissionAccessPostgresTest#singleRemovalNeedsItsOwnAction, RoleGrantTest#removalNeedsCorrespondingPermissionBeforeAnyMembershipWrite |
| POST | /role/employee/batchRemoveRoleEmployee | system:role:employee:batch:delete | 101 | RoleEmployeeController.batchRemoveEmployee | 锁内复核批量移除动作，与单个移除分开授权 | 数据库 | PermissionAccessPostgresTest#batchRemovalNeedsItsOwnAction, RoleGrantTest#removalNeedsCorrespondingPermissionBeforeAnyMembershipWrite |

## 文件与消息

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /support/file/queryPage | support:file:query | 200 | FileAdminController.queryPage | 文件管理分页，可跨所有者查询 | 数据库 | SupportAccessPostgresTest#fileSearchCrossesOwnersWithoutIssuingUrls |
| POST | /support/file/upload | STAFF | - | FileController.upload | 当前员工为所有者，校验目录，按安全策略检查类型与大小 | 身份 | FileControllerTest#uploadPassesOnlyTheAuthenticatedActorToTheService |
| GET | /support/file/getFileUrl | STAFF | - | FileController.getUrl | 所有者 ID 和类型匹配或具备文件查询权限，整批检查后签发 | 对象 | FileAccessTest#mixedBatchDeniesEverythingBeforeIssuingAnyUrl, FileAccessTest#ownerUrlsPreserveOrderAndDuplicates |
| GET | /support/file/downLoad | STAFF | - | FileController.downLoad | 所有者 ID 和类型匹配或具备文件查询权限 | 对象 | FileControllerTest#downloadsUseSessionAndReturnUncachedAttachments, FileAccessTest#downloadAccess |
| GET | /support/file/avatar | STAFF | - | FileController.avatar | 仅当前员工本人拥有的合规头像，管理员也受此限制 | 对象 | FileAccessTest#evenAdministratorsCanOnlyBindAndLoadOwnAvatar |
| POST | /message/query | system:message:query | 301 | MessageAdminController.query | 消息管理查询，排除招聘提醒 | 数据库 | SupportAccessPostgresTest#messageSearchFiltersRecipientsWithoutMarkingRead, WorkbenchPostgresTest#dailyAndManualMessagesFollowTheActiveOwner |
| POST | /message/sendMessages | system:message:send | 302 | MessageAdminController.sendMessages | 向指定员工发送消息 | 对象 | ManagementWritesTest#sendOnlyToSelectedRecipients |
| GET | /message/delete/{messageId} | system:message:delete | 303 | MessageAdminController.delete | 仅删除普通消息，不删除招聘提醒 | 数据库 | ManagementWritesTest#deleteOnlySelectedMessage, WorkbenchPostgresTest#dailyAndManualMessagesFollowTheActiveOwner |
| POST | /support/message/queryMyMessage | STAFF | - | MessageController.query | 接收人 ID 和类型来自当前身份 | 数据库 | PersonalAccessTest#inboxAlwaysUsesTheCurrentRecipient, PersonalDataPostgresTest#inboxIsScopedToRecipientAndType, WorkbenchPostgresTest#dailyAndManualMessagesFollowTheActiveOwner |
| GET | /support/message/getUnreadCount | STAFF | - | MessageController.getUnreadCount | 当前接收人未读数 | 数据库 | PersonalAccessTest#inboxAlwaysUsesTheCurrentRecipient, PersonalDataPostgresTest#inboxIsScopedToRecipientAndType, WorkbenchPostgresTest#dailyAndManualMessagesFollowTheActiveOwner |
| GET | /support/message/read/{messageId} | STAFF | - | MessageController.updateReadFlag | 仅本人未读消息，更新条件包含消息 ID、接收人 ID 和类型 | 数据库 | PersonalAccessTest#inboxAlwaysUsesTheCurrentRecipient, PersonalDataPostgresTest#inboxIsScopedToRecipientAndType, WorkbenchPostgresTest#dailyAndManualMessagesFollowTheActiveOwner |

## 系统设置、字典、心跳与个人偏好

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| GET | /support/config/queryByKey | support:config:query | 199 | ConfigController.queryByKey | 按键查询，非管理员不得读取安全策略键 | 对象 | ConfigAccessTest#policyVisibilityAlsoAppliesToGenericConfigQueries |
| POST | /support/config/query | support:config:query | 199 | SettingsAdminController.queryConfigPage | 配置分页，非管理员排除安全策略键 | 对象 | ConfigAccessTest#policyVisibilityAlsoAppliesToGenericConfigQueries, ConfigAccessTest#mapperBindsExclusionBeforePaginationAndOmitsItForAdministrator |
| POST | /support/config/add | support:config:add | 163 | SettingsAdminController.addConfig | 新增配置，安全策略键另受管理员限制 | 数据库 | SupportAccessPostgresTest#configCreationProtectsReservedKeysAndRefreshesCache, SupportAccessPostgresTest#onlyAdministratorCanCreateMissingPolicy, ConfigAccessTest#reservedKeyCannotBeCreatedOverwrittenOrRenamedByNonAdministrator |
| POST | /support/config/update | support:config:update | 164 | SettingsAdminController.updateConfig | 修改配置，新旧键均受安全策略键限制 | 对象 | ConfigAccessTest#reservedKeyCannotBeCreatedOverwrittenOrRenamedByNonAdministrator, ConfigAccessTest#ordinaryConfigUpdateRemainsAvailableAndChecksWriteCount |
| GET | /support/dict/getAllDict | STAFF | - | DictionaryController.getAllDict | 共享字典目录 | 数据库 | SupportAccessPostgresTest#sharedDictionaryCatalogDistinguishesDisabledEntries |
| GET | /support/dict/getAllDictData | STAFF | - | DictionaryController.getAll | 共享字典值 | 数据库 | SupportAccessPostgresTest#sharedDictionaryCatalogDistinguishesDisabledEntries |
| POST | /support/dict/queryPage | support:dict:query | 159 | DictionaryController.queryPage | 字典管理分页 | 数据库 | SupportAccessPostgresTest#dictionaryQueriesRequireSeparateActions |
| POST | /support/dict/add | support:dict:add | 160 | DictionaryController.add | 新增字典 | 数据库 | DictionaryWritePostgresTest#dictionaryWritesAffectOnlySelectedRows |
| POST | /support/dict/update | support:dict:update | 161 | DictionaryController.update | 修改指定字典 | 数据库 | DictionaryWritePostgresTest#dictionaryWritesAffectOnlySelectedRows |
| GET | /support/dict/updateDisabled/{dictId} | support:dict:updateDisabled | 252 | DictionaryController.updateDisabled | 切换指定字典状态 | 数据库 | DictionaryWritePostgresTest#dictionaryWritesAffectOnlySelectedRows |
| GET | /support/dict/delete/{dictId} | support:dict:delete | 162 | DictionaryController.delete | 删除指定字典 | 数据库 | DictionaryWritePostgresTest#dictionaryWritesAffectOnlySelectedRows |
| POST | /support/dict/batchDelete | support:dict:delete | 162 | DictionaryController.batchDelete | 批量删除字典，与单条共用动作 | 数据库 | DictionaryWritePostgresTest#dictionaryWritesAffectOnlySelectedRows |
| GET | /support/dict/dictData/queryDictData/{dictId} | support:dictData:query | 253 | DictionaryController.queryDictData | 查询指定字典的字典项 | 数据库 | SupportAccessPostgresTest#dictionaryQueriesRequireSeparateActions |
| POST | /support/dict/dictData/add | support:dictData:add | 254 | DictionaryController.addDictData | 新增字典项 | 数据库 | DictionaryWritePostgresTest#itemWritesAffectOnlySelectedRows |
| POST | /support/dict/dictData/update | support:dictData:update | 255 | DictionaryController.updateDictData | 修改指定字典项 | 数据库 | DictionaryWritePostgresTest#itemWritesAffectOnlySelectedRows |
| GET | /support/dict/dictData/updateDisabled/{dictDataId} | support:dictData:updateDisabled | 257 | DictionaryController.updateDictDataDisabled | 切换指定字典项状态 | 数据库 | DictionaryWritePostgresTest#itemWritesAffectOnlySelectedRows |
| GET | /support/dict/dictData/delete/{dictDataId} | support:dictData:delete | 256 | DictionaryController.deleteDictData | 删除指定字典项 | 数据库 | DictionaryWritePostgresTest#itemWritesAffectOnlySelectedRows |
| POST | /support/dict/dictData/batchDelete | support:dictData:delete | 256 | DictionaryController.batchDeleteDictData | 批量删除字典项，与单条共用动作 | 数据库 | DictionaryWritePostgresTest#itemWritesAffectOnlySelectedRows |
| POST | /support/heartBeat/query | ADMIN | - | HeartbeatController.query | 系统心跳记录 | 数据库 | SupportAccessPostgresTest#heartbeatSearchRequiresAdministrator |
| GET | /support/tableColumn/getColumns/{tableId} | STAFF | - | TableColumnController.getColumns | 当前员工 ID 与表 ID 对应的列偏好 | 数据库 | PersonalAccessTest#columnPreferencesAreBoundToActorAndTable, PersonalDataPostgresTest#columnPreferencesAreScopedToEmployeeAndTable |
| POST | /support/tableColumn/update | STAFF | - | TableColumnController.updateTableColumn | 保存当前员工所选表的列偏好 | 数据库 | PersonalAccessTest#columnPreferencesAreBoundToActorAndTable, PersonalDataPostgresTest#columnPreferencesAreScopedToEmployeeAndTable |
| GET | /support/tableColumn/delete/{tableId} | STAFF | - | TableColumnController.deleteTableColumn | 恢复当前员工所选表的默认列 | 数据库 | PersonalAccessTest#columnPreferencesAreBoundToActorAndTable, PersonalDataPostgresTest#columnPreferencesAreScopedToEmployeeAndTable |

## 招聘主体与分工

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /recruiting/initialize | ADMIN | - | RecruitingController.initialize | 依据核准名单初始化主体和首任招聘管理员，禁止自授与重复初始化 | 数据库 | RecruitingAccessPostgresTest#initializeOnce |
| GET | /recruiting/choices | STAFF | - | RecruitingController.choices | 按角色、公司与操作复核有效分工，初始化仅管理员 | 数据库 | RecruitingAccessPostgresTest#purposeBoundChoices |
| GET | /recruiting/context | STAFF | - | RecruitingController.context | 仅本人有效分工，管理员和通配授权不能自动取得招聘权限 | 数据库 | RecruitingAccessPostgresTest#contextAndScopedQueries, RecruitingAccessPostgresTest#revokeAndRegrant, RecruitingAccessPostgresTest#expirationRemovesAccessOnCurrentSession, RecruitingAccessPostgresTest#transferDoesNotCarryOldDepartmentGrant |
| POST | /recruiting/assignments | recruiting:assignment:query | 311 | RecruitingController.assignments | 仅本公司有效招聘管理员可查看分工，分页和计数保持同一范围 | 数据库 | RecruitingAccessPostgresTest#contextAndScopedQueries, RecruitingAccessPostgresTest#departmentFilterAppliesBeforePaginationAndCount |
| POST | /recruiting/grant | recruiting:assignment:grant | 312 | RecruitingController.grant | 限本主体已核准成员、有效部门、动作和字段，排除本人 | 数据库 | RecruitingAccessPostgresTest#grantChecksApproval, RecruitingAccessPostgresTest#revokeAndRegrant, RecruitingAccessPostgresTest#grantReplayCannotChangeTarget, RecruitingAccessPostgresTest#managerRevokedBeforeGrantCannotIssueNewCommand |
| POST | /recruiting/revoke | recruiting:assignment:revoke | 313 | RecruitingController.revoke | 按实际主体、原分工版本和角色核对撤销资格，不能自撤 | 数据库 | RecruitingAccessPostgresTest#revokeAndRegrant, RecruitingAccessPostgresTest#revokeChecksBothCompanyAndTargetRole, RecruitingAccessPostgresTest#competingManagerRevocationAndGrantLeaveOnlyCommittedResults |

## 招聘职位与名额

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /opening/queryPage | opening:query | 321 | OpeningController.queryPage | R03 限获权部门，R04 仅本人负责职位，分页和计数使用相同范围 | 数据库 | OpeningAccessPostgresTest#visibleRowsAndTotals |
| GET | /opening/detail/{id} | opening:query | 321 | OpeningController.detail | 仅返回有权读取的职位与名额，改派后原负责人失权 | 数据库 | OpeningAccessPostgresTest#handoffChangesBothOpeningAndSeats, OpeningAccessPostgresTest#visibleRowsAndTotals |
| POST | /opening/create | opening:create | 322 | OpeningController.create | 校验公司、部门、创建权和负责人 R04 读取分工，按席原子创建 | 数据库 | OpeningAccessPostgresTest#ownerUsesRecruiterEvenWhenManagerGrantIsNewer, OpeningAccessPostgresTest#creationChecksScope, OpeningAccessPostgresTest#secondSeatFailureRollsBack, OpeningAccessPostgresTest#repeatedCreationIsAtomic |
| POST | /opening/team/overview | STAFF | - | TeamController.overview | 只返回本人部门汇总或有效团队入口 | 数据库 | ApplicationAccessPostgresTest#teamBoundaries, ApplicationAccessPostgresTest#dedicatedSummaryAndScreenRoles |
| POST | /opening/team/thread | application:board | 341 | TeamController.thread | 仅当前负责人和时效内参与方可读 | 数据库 | ApplicationAccessPostgresTest#teamBoundaries |
| POST | /opening/team/write | application:board | 341 | TeamController.write | 限定当前任期及已核准接收人 | 数据库 | ApplicationAccessPostgresTest#teamBoundaries |
| POST | /opening/team/close | application:board | 341 | TeamController.close | 按本人任务和当前版本关闭 | 数据库 | ApplicationAccessPostgresTest#teamBoundaries, ApplicationAccessPostgresTest#delegationAndHandoffRequireLiveAuthority |
| POST | /opening/team/handoff | opening:reassign | 323 | TeamController.handoff | R03 逐项锁内复核职位原任期和新负责人 | 数据库 | ApplicationAccessPostgresTest#delegationAndHandoffRequireLiveAuthority |
| POST | /opening/reassign | opening:reassign | 323 | OpeningController.reassign | 仅同范围有读取和改派权的 R03，校验原分工和职位版本，禁止改派给自己 | 数据库 | OpeningAccessPostgresTest#handoffChangesBothOpeningAndSeats |
| POST | /opening/freezeSeat | opening:freezeSeat | 387 | OpeningController.freezeSeat | 校验获派公司、职位、轮次与席位版本，冻结不撤销在途承诺 | 数据库 | OfferIssueAccessPostgresTest#freezeAndIssueRace |
| POST | /opening/unfreezeSeat | opening:unfreezeSeat | 388 | OpeningController.unfreezeSeat | 仅本次冻结可解除，历史请求不得解冻新一轮 | 数据库 | OfferIssueAccessPostgresTest#freezeAndIssueRace |
| POST | /opening/ackFullNotice | opening:close | 389 | OpeningController.ackFullNotice | 当前轮次及满额事实一致时处理提示，不改变职位状态 | 数据库 | OfferIssueAccessPostgresTest#capacityGroupsAndNotice |
| POST | /opening/closePreview | opening:close | 389 | ClosureController.closePreview | 限定获权范围，核对全部未结对象及其版本 | 数据库 | OpeningClosurePostgresTest#fullSnapshotAndDenial |
| POST | /opening/close | opening:close | 389 | ClosureController.close | 锁内复核摘要和逐项决定，未授权、缺项、数据变化均拒绝 | 数据库 | OpeningClosurePostgresTest#closeAndReopen |
| POST | /opening/reopen | opening:reopen | 395 | ClosureController.reopen | 按原轮次、负责人、可用名额及流程版本重开，不恢复旧事项 | 数据库 | OpeningClosurePostgresTest#closeAndReopen |
| POST | /opening/dispositionPage | opening:query | 321 | ClosureController.dispositionPage | 限关岗或获派的续办及改派分工，按授权分页 | 数据库 | OpeningClosurePostgresTest#continueAndResolve |
| POST | /opening/resolveDisposition | opening:resolveDisposition | 396 | ClosureController.resolveDisposition | 核对发现事项的原始业务结果和当前获派人 | 数据库 | OpeningClosurePostgresTest#continueAndResolve |
| POST | /opening/reassignDisposition | opening:reassignDisposition | 397 | ClosureController.reassignDisposition | 原业务域合法接手后才能交接处置责任，拒绝前任 | 数据库 | OpeningClosurePostgresTest#handoffAndRetry |
| POST | /opening/changePreview | opening:changePreview | 369 | OpeningController.changePreview | 按职位与分工预览保密变更范围 | 数据库 | OpeningAccessPostgresTest#confidentialScopeAndIntakeControl |
| POST | /opening/setConfidentiality | opening:setConfidentiality | 370 | OpeningController.setConfidentiality | 重核负责人资格和未结事项后变更保密范围 | 数据库 | OpeningAccessPostgresTest#confidentialScopeAndIntakeControl |
| POST | /opening/stopIntake | opening:stopIntake | 371 | OpeningController.stopIntake | 按范围和版本停收，不影响在途应聘 | 数据库 | OpeningAccessPostgresTest#confidentialScopeAndIntakeControl |
| POST | /opening/resumeIntake | opening:resumeIntake | 372 | OpeningController.resumeIntake | 按范围和版本恢复收件，不增加名额 | 数据库 | OpeningAccessPostgresTest#confidentialScopeAndIntakeControl |
| POST | /opening/templatePage | opening:templateQuery | 373 | OpeningController.templatePage | R02 查询核准范围模板，业务人员仅按授权职位查询适用版本 | 数据库 | OpeningAccessPostgresTest#templateScopeAndSnapshots |
| POST | /opening/saveTemplate | opening:templateSave | 374 | OpeningController.saveTemplate | 独立配置授权，按范围和版本追加修订或停用 | 数据库 | OpeningAccessPostgresTest#templateScopeAndSnapshots |
| POST | /application/portal/{id} | application:register | 332 | ApplicationController.issuePortal | 须具备查询权、有效经办分工和联系方式权限 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/intake | PUBLIC | - | PortalController.intake | 读取已核验申请，限定本人核验范围 | 数据库 | ApplicationAccessPostgresTest#portalIntake |
| POST | /portal/save | PUBLIC | - | PortalController.save | 保存本人草稿，限定本人核验范围 | 数据库 | ApplicationAccessPostgresTest#portalIntake |
| POST | /portal/submit | PUBLIC | - | PortalController.submit | 正式提交本人申请，限定本人核验范围 | 数据库 | ApplicationAccessPostgresTest#portalIntake |
| POST | /portal/supplement | PUBLIC | - | PortalController.supplement | 核验本人单份在办应聘 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/withdraw/{version} | PUBLIC | - | PortalController.withdraw | 本人当前应聘 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/respond | PUBLIC | - | PortalController.respond | 本人有效录用版 | 数据库 | OfferResponseAccessPostgresTest#onlineResponse |
| POST | /portal/book | PUBLIC | - | PortalController.book | 本人当前面试访问 | 数据库 | InterviewAccessPostgresTest#booking |
| POST | /portal/upload | PUBLIC | - | PortalController.upload | 上传本人草稿原件，限定本人核验范围 | 数据库 | ApplicationAccessPostgresTest#portalIntake |
| POST | /application/intakeQueue/{id} | application:register | 332 | ApplicationController.intakeQueue | 查询待核实投递，须有应聘查询与联系方式权限 | 数据库 | ApplicationAccessPostgresTest#portalIntake |
| POST | /application/resolveIntake | application:register | 332 | ApplicationController.resolveIntake | 处理待核实投递，须有应聘查询与联系方式权限 | 数据库 | ApplicationAccessPostgresTest#portalIntake |
| POST | /portal/account/site | PUBLIC | - | AccountController.site | 官网公开品牌，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/account/send | PUBLIC | - | AccountController.send | 发送账号登录邮件，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/account/login | PUBLIC | - | AccountController.login | 核验账号邮箱，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/account/mine | PUBLIC | - | AccountController.mine | 本人申请列表，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/account/draft | PUBLIC | - | AccountController.draft | 本人账号创建草稿，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/account/open | PUBLIC | - | AccountController.open | 打开所属申请，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/account/bind | PUBLIC | - | AccountController.bind | 单份核验绑定，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/account/logout | PUBLIC | - | AccountController.logout | 退出本人账号，独立核验与申请归属限制 | 数据库 | ApplicationAccessPostgresTest#accountIsolation |
| POST | /portal/draft | PUBLIC | - | PortalController.draft | 创建独立草稿核验范围，本人凭据独立核验 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/review | PUBLIC | - | PortalController.review | 按访问码登记人工核实请求，不授予访问权 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/request | PUBLIC | - | PortalController.request | 发送本人核验邮件，本人凭据独立核验 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/verify | PUBLIC | - | PortalController.verify | 一次兑换核验凭据，本人凭据独立核验 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/profile | PUBLIC | - | PortalController.profile | 查看单份本人记录，本人凭据独立核验 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/change | PUBLIC | - | PortalController.change | 请求变更联系邮箱，本人凭据独立核验 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/confirm | PUBLIC | - | PortalController.confirm | 确认新旧邮箱，本人凭据独立核验 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/recover | PUBLIC | - | ContactReviewController.claim | 复核凭据和新邮箱独立验证 | 数据库 | PrivacyAccessPostgresTest#contactReview |
| POST | /application/contact/start | application:register | 332 | ContactReviewController.start | 本人负责且有联系权限的应聘 | 数据库 | PrivacyAccessPostgresTest#contactReview |
| POST | /privacy/contact/queue | privacy:review | 413 | ContactReviewController.queue | 仅本公司获准的独立复核范围 | 数据库 | PrivacyAccessPostgresTest#contactReview |
| POST | /privacy/contact/decide | privacy:review | 413 | ContactReviewController.decide | 有效分工，禁止自审或旧版审核 | 数据库 | PrivacyAccessPostgresTest#contactReview |
| POST | /portal/consent | PUBLIC | - | PortalController.consent | 储备和面试联系分用途独立授权、撤销、版本校验，换邮箱终止旧联系授权 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| POST | /portal/logout | PUBLIC | - | PortalController.logout | 退出本人访问，本人凭据独立核验 | 数据库 | ApplicationAccessPostgresTest#portalIsolation |
| GET | /careers/embed | PUBLIC | - | PublicationController.embed | 仅启用后返回核准站点可嵌入的公开列表 | 数据库 | OpeningAccessPostgresTest#publicationRequiresGrantsAndTracksIntakeWithoutLeakingInternalFields |
| POST | /portal/guest/start | PUBLIC | - | PortalController.start | 按有效发布独立建稿 | 数据库 | ApplicationAccessPostgresTest#guestDraftIsolation |
| POST | /portal/guest/resume | PUBLIC | - | PortalController.resume | 限本稿轮换编辑会话 | 数据库 | ApplicationAccessPostgresTest#guestDraftIsolation |
| POST | /portal/guest/receipt | PUBLIC | - | PortalController.receipt | 只读本人本次最小回执 | 数据库 | ApplicationAccessPostgresTest#guestDraftIsolation |
| POST | /portal/guest/exit | PUBLIC | - | PortalController.exit | 结束当前访客会话 | 数据库 | ApplicationAccessPostgresTest#guestDraftIsolation |
| POST | /portal/guest/discard | PUBLIC | - | PortalController.discard | 未提交草稿撤销凭据 | 数据库 | ApplicationAccessPostgresTest#guestDraftIsolation |
| GET | /careers/jobs | PUBLIC | - | PublicationController.jobs | 仅有效公开快照 | 数据库 | OpeningAccessPostgresTest#publicationRequiresGrantsAndTracksIntakeWithoutLeakingInternalFields |
| GET | /opening/publication/{id} | opening:reviseJD | 375 | PublicationController.current | 额外核对停收权限与职位分工 | 数据库 | OpeningAccessPostgresTest#publicationRequiresGrantsAndTracksIntakeWithoutLeakingInternalFields |
| POST | /opening/publish | opening:reviseJD | 375 | PublicationController.publish | 额外核对停收权限、职位范围和版本 | 数据库 | OpeningAccessPostgresTest#publicationRequiresGrantsAndTracksIntakeWithoutLeakingInternalFields |
| POST | /opening/withdrawPublication/{id}/{version} | opening:reviseJD | 375 | PublicationController.withdraw | 核对停收权限与版本后撤下 | 数据库 | OpeningAccessPostgresTest#publicationRequiresGrantsAndTracksIntakeWithoutLeakingInternalFields |
| POST | /opening/reviseJD | opening:reviseJD | 375 | OpeningController.reviseJD | 按职位及来源模板版本核权后追加独立快照 | 数据库 | OpeningAccessPostgresTest#templateScopeAndSnapshots |
| POST | /application/flow/queryPage | application:flowRead | 376 | FlowController.queryPage | 按公司核准范围列出流程，业务岗只可选适用版本 | 数据库 | FlowAccessPostgresTest#flowLifecycleAndBinding |
| POST | /application/flow/detail | application:flowRead | 376 | FlowController.detail | 按公司和用途限制流程版本详情 | 数据库 | FlowAccessPostgresTest#flowLifecycleAndBinding |
| POST | /application/flow/save | application:flowEdit | 377 | FlowController.save | 核准配置人新增或按并发版本保存草稿 | 数据库 | FlowAccessPostgresTest#flowLifecycleAndBinding |
| POST | /application/flow/publish | application:flowPublish | 378 | FlowController.publish | 发布前核对配置权限、节点和分支 | 数据库 | FlowAccessPostgresTest#flowLifecycleAndBinding |
| POST | /application/flow/retire | application:flowRetire | 379 | FlowController.retire | 校验公司权限并拒绝停用接收中的绑定版本 | 数据库 | FlowAccessPostgresTest#flowLifecycleAndBinding |
| POST | /application/migration/preview | application:migrate | 404 | FlowMigrationController.preview | 本岗当前 R04 同一分工有读取、推进和迁移权，预览等价映射与阻断项 | 数据库 | FlowMigrationPostgresTest#migrationRejectsChangedGate, FlowMigrationPostgresTest#migrateAndCompensate, FlowMigrationPostgresTest#migrationEligibilityFollowsTheSingleOwnerGrant |
| POST | /application/migration/execute | application:migrateExecute | 405 | FlowMigrationController.execute | 复核预览权、执行权、职位绑定和逐项访问，整批锁内确认 | 数据库 | FlowMigrationPostgresTest#migrateAndCompensate, FlowMigrationPostgresTest#migrationRechecksWholeBatchAndPreventsLaterUndo |
| POST | /application/migration/revertPreview | application:migrateRevert | 406 | FlowMigrationController.revertPreview | 本岗当前 R04 有独立回退、读取、推进权，核对原项与后续办理 | 数据库 | FlowMigrationPostgresTest#migrateAndCompensate |
| POST | /application/migration/revert | application:migrateRevert | 406 | FlowMigrationController.revert | 仅无后续写入的当前迁移结果可另开访问补偿，旧授权失效即拒绝 | 数据库 | FlowMigrationPostgresTest#migrateAndCompensate, FlowMigrationPostgresTest#migrationRechecksWholeBatchAndPreventsLaterUndo |
| POST | /opening/bindFlow | opening:bindFlow | 380 | OpeningController.bindFlow | 同公司版本和职位权限双重校验，旧应聘不迁移 | 数据库 | FlowAccessPostgresTest#flowLifecycleAndBinding |

## 线下面试

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /interview/schedule | interview:schedule | 352 | InterviewController.schedule | 当前职位获权负责人仅为面试中应聘安排同范围有效面试官，新轮次复核各参与人，重复提交不新增参面 | 数据库 | InterviewAccessPostgresTest#multipleRoundsPreserveParticipationScopeAndCounts, InterviewAccessPostgresTest#scheduleAcrossOffsetChange, InterviewAccessPostgresTest#scheduleReplayAndConflicts, EvaluationAccessPostgresTest#receiptFailureRollsBack |
| POST | /interview/reviewSummary | interview:query | 351 | InterviewController.reviewSummary | 当前职位获权负责人或同场已提交评分人读取共享评价，私注限作者本人。旁听者和候选人无读取权 | 数据库 | EvaluationAccessPostgresTest#independentReviewVisibilityAndPrivacy, EvaluationAccessPostgresTest#observerAndUnscoredReviewBoundaries, EvaluationAccessPostgresTest#observerOwnerCannotReadOtherScores, EvaluationAccessPostgresTest#applicantAndUnsubmittedOwnerCannotReadColleagueReview |
| POST | /interview/queryPage | interview:query | 351 | InterviewController.queryPage | 当前排期权限或本人获派范围内按开始时间筛选，仅获派本人可查自己的评价正文 | 数据库 | EvaluationAccessPostgresTest#independentRolesAndPrivateEvaluation, EvaluationAccessPostgresTest#dualRoleNeedsSeparateAssignment |
| POST | /interview/arrangement | interview:schedule | 352 | InterviewController.arrangement | 当前获权职位负责人按场次版本改期或取消；候选人只通过本人预约入口选择有效时段 | 数据库 | InterviewAccessPostgresTest#crossZoneAndCancellationKeepOtherRoundAndApplication, InterviewAccessPostgresTest#concurrentMovesLeaveLosingBookingIntact |
| POST | /interview/result | interview:result | 353 | InterviewController.result | 出席与评价分别授权，禁止混写，发放后仅按原场授权补录，候选人已出席后仅获派评分人可提交本人的一次评价，旁听者无评分权 | 数据库 | FlowAccessPostgresTest#customVisitOfferLifecycle, EvaluationAccessPostgresTest#pendingAndAbsentAreNotEvaluations, EvaluationAccessPostgresTest#mixedCommandsAreAtomic, EvaluationAccessPostgresTest#independentRolesAndPrivateEvaluation |

## 应聘管理

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /application/screen/panel/{id} | application:advance | 342 | ScreenController.panel | 筛选轮次，校验当前分工和访问 | 数据库 | ApplicationAccessPostgresTest#screening |
| POST | /application/screen/dispatch | application:advance | 342 | ScreenController.dispatch | 派发或改派评估，校验当前分工和访问 | 数据库 | ApplicationAccessPostgresTest#screening |
| POST | /application/report/filters | report:query | 315 | ReportController.filters | 仅返回有效分工内的筛选项 | 数据库 | ApplicationAccessPostgresTest#report |
| POST | /application/report/query | report:query | 315 | ReportController.query | 授权汇总与历史对照 | 数据库 | ApplicationAccessPostgresTest#report |
| POST | /application/report/publish | report:publish | 317 | ReportController.publish | 保存本人口径快照 | 数据库 | ApplicationAccessPostgresTest#report |
| POST | /application/report/detail | report:detail | 316 | ReportController.detail | 按职位重核明细权限 | 数据库 | ApplicationAccessPostgresTest#report |
| POST | /application/referral/home | referral:submit | 305 | ReferralController.home | 可推荐职位及本人进度 | 数据库 | ApplicationAccessPostgresTest#referral |
| POST | /application/referral/submit | referral:submit | 305 | ReferralController.submit | 登录员工提交推荐 | 数据库 | ApplicationAccessPostgresTest#referral |
| POST | /application/referral/queue | referral:submit | 305 | ReferralController.queue | 按分工与专属权限过滤办理队列 | 数据库 | ApplicationAccessPostgresTest#referral |
| POST | /application/referral/verify | referral:verify | 306 | ReferralController.verify | 负责人核实意向 | 数据库 | ApplicationAccessPostgresTest#referral |
| POST | /application/referral/decide | referral:decide | 307 | ReferralController.decide | 非经办人裁定撞单 | 数据库 | ApplicationAccessPostgresTest#referral |
| POST | /application/referral/reward | referral:finance | 308 | ReferralController.reward | 核实到岗与奖励凭据 | 数据库 | OnboardingAccessPostgresTest#referralReward |
| POST | /application/talent/list | application:query | 331 | TalentController.list | 本人及获分享的储备摘要 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/detail | application:query | 331 | TalentController.detail | 按当前授权读取单份材料 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/add | application:register | 332 | TalentController.add | 核对本人授权并入私库 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/classify | application:register | 332 | TalentController.classify | 维护本人私库标签 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/favorite | application:query | 331 | TalentController.favorite | 本人收藏获权材料 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/share | application:register | 332 | TalentController.share | 限期只读共享 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/unshare | application:register | 332 | TalentController.unshare | 撤销单人共享 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/download | application:download | 334 | TalentController.download | 联合校验共享和原件下载权限 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/invite | application:register | 332 | TalentController.invite | 建立限期联系计划 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/verify | application:register | 332 | TalentController.verify | 核实当次岗位意向 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/talent/convert | application:register | 332 | TalentController.convert | 已核实的储备转应聘 | 数据库 | ApplicationAccessPostgresTest#talent |
| POST | /application/screen/mine | application:board | 341 | ScreenController.mine | 本人评估待办，校验当前分工和访问 | 数据库 | ApplicationAccessPostgresTest#screening |
| POST | /application/screen/rate | application:board | 341 | ScreenController.rate | 暂存或提交评分，校验当前分工和访问 | 数据库 | ApplicationAccessPostgresTest#screening |
| POST | /application/screen/review | application:advance | 342 | ScreenController.review | 复核筛选结论，校验当前分工和访问 | 数据库 | ApplicationAccessPostgresTest#screening |
| POST | /application/queryPage | application:board | 341 | ApplicationController.queryPage | 按当前负责人或单条协助授权筛选后分列计数、排序和分页，看板不含简历正文和联系方式 | 数据库 | ApplicationAccessPostgresTest#boardFiltersAndOrdersBeforePaging, ApplicationAccessPostgresTest#readerSeesOnlyOneSubmission, ApplicationAccessPostgresTest#readerWithoutResumeAccessLosesBoardAfterOwnerRevocation |
| POST | /application/boardFlows | application:board | 341 | ApplicationController.boardFlows | 只返回获权岗位当前及在用版本的节点摘要，不暴露配置正文 | 数据库 | FlowAccessPostgresTest#dynamicBoardAndFirstVisit |
| POST | /application/advance | application:advance | 342 | ApplicationController.advance | 仅有推进权的现任负责人可逐项说明并豁免缺评。核对版本、实际到场及同场已评事实，豁免与推进同一事务 | 数据库 | FlowAccessPostgresTest#waiverRequiresEligibleRoundCurrentOwnerAndActualTransition, FlowAccessPostgresTest#lateReviewRacingWaiverHasOneOutcome, FlowAccessPostgresTest#oneReviewedRoundCannotWaiveAnotherRoundWithNoReviews, ApplicationAccessPostgresTest#simultaneousAdvances, ApplicationAccessPostgresTest#retryRequiresCurrentAssignment, ApplicationAccessPostgresTest#invalidAdvanceAndVisitFailure, ApplicationAccessPostgresTest#historyUsesVisitTimes, ApplicationAccessPostgresTest#advanceRequiresExplicitVisitAndFlow, ApplicationAccessPostgresTest#currentAdvanceDigestPreservesTheOriginalVisitAndRejectsOccupiedKeys |
| POST | /application/actionPreview | application:board | 341 | ApplicationController.actionPreview | 复核业务权、访问号、当前版本与未结事项，不写入事实 | 数据库 | FlowAccessPostgresTest#returnAndScheduleRace |
| POST | /application/returnStage | application:returnStage | 381 | ApplicationController.returnStage | 当前获权经办仅沿显式退回边办理，未结预约阻断，同号重放不重复创建访问 | 数据库 | FlowAccessPostgresTest#returnAndScheduleRace |
| POST | /application/eliminate | application:eliminate | 382 | ApplicationController.eliminate | 按当前版本和访问校验原因及未结面试，终结后不保留当前访问 | 数据库 | FlowAccessPostgresTest#eliminateAndReactivate |
| POST | /application/reactivate | application:reactivate | 383 | ApplicationController.reactivate | 仅按本人意向依据对淘汰访问重新激活，禁止并发重复激活 | 数据库 | FlowAccessPostgresTest#eliminateAndReactivate |
| POST | /application/withdraw | application:withdraw | 384 | ApplicationController.withdraw | 限获派经办人核实本人意愿，承诺中保留占席并阻断接受和到岗 | 数据库 | FlowAccessPostgresTest#withdrawAndVerify, FlowAccessPostgresTest#customVisitOfferLifecycle |
| POST | /application/pause | application:pause | 385 | ApplicationController.pause | 限当前获派经办分工，保留访问，未结承诺阻断暂停 | 数据库 | FlowAccessPostgresTest#pauseAndResume, FlowAccessPostgresTest#pauseRaceAndHandoff |
| POST | /application/resume | application:resume | 386 | ApplicationController.resume | 核对实际分工、本次暂停及恢复依据，旧回执不得解除后续暂停 | 数据库 | FlowAccessPostgresTest#pauseAndResume, FlowAccessPostgresTest#pauseRaceAndHandoff |
| POST | /application/caseTargets | application:caseCreate | 391 | ApplicationCaseController.caseTargets | 仅授权同公司异岗，隐藏目标经办人与人员匹配信息 | 数据库 | ApplicationCasePostgresTest#transferAcrossOwners |
| POST | /application/caseCreate | application:caseCreate | 391 | ApplicationCaseController.caseCreate | 核对原应聘及目标岗版本，登记待核实，不转移原资料 | 数据库 | ApplicationCasePostgresTest#transferAcrossOwners |
| POST | /application/casePage | application:caseRead | 390 | ApplicationCaseController.casePage | 按授权办理侧分页，不泄露另一侧应聘或附件 | 数据库 | ApplicationCasePostgresTest#transferAcrossOwners |
| POST | /application/caseDetail | application:caseRead | 390 | ApplicationCaseController.caseDetail | 当前分工复核，目标侧仅获准材料及受限摘要 | 数据库 | ApplicationCasePostgresTest#transferAcrossOwners |
| POST | /application/caseDecision | application:caseDecision | 392 | ApplicationCaseController.caseDecision | 按侧核实、受理、拒绝及撤销，独立材料并防止并发重复受理 | 数据库 | ApplicationCasePostgresTest#transferAcrossOwners |
| POST | /application/correctionPreview | application:correct | 393 | ApplicationCaseController.correctionPreview | 核对双岗办理及改计权限，发起员工不可自批 | 数据库 | ApplicationCasePostgresTest#correctionPreviewAndMetrics, ApplicationCasePostgresTest#correctionRaceAndDenial |
| POST | /application/correct | application:correct | 393 | ApplicationCaseController.correct | 锁内复核处置和摘要，禁止循环和重复更正 | 数据库 | ApplicationCasePostgresTest#correctionChainAndReplay, ApplicationCasePostgresTest#correctionRaceAndDenial |
| POST | /application/correctionMetrics | application:metricAdjust | 394 | ApplicationCaseController.correctionMetrics | 获双岗及改计权限后按登记时点核对历史 | 数据库 | ApplicationCasePostgresTest#correctionPreviewAndMetrics |
| POST | /application/upload | application:register | 332 | ApplicationController.upload | 本岗代录及联系方式权限，仅暂存合法 PDF | 数据库 | ApplicationAccessPostgresTest#privateOriginal |
| GET | /application/preview/{id} | application:preview | 333 | ApplicationController.preview | 逐应聘校验联系方式及预览权限，返回文本 | 数据库 | ApplicationAccessPostgresTest#privateOriginal |
| GET | /application/download/{id} | application:download | 334 | ApplicationController.download | 核对材料读取和下载权限 | 数据库 | ApplicationAccessPostgresTest#privateOriginal |
| POST | /application/register | application:register | 332 | ApplicationController.register | 当前职位负责人核实意向后代录，复用须有同岗材料授权，禁止指定初始阶段 | 数据库 | ApplicationAccessPostgresTest#concurrentRegistration, ApplicationAccessPostgresTest#invalidInputLeavesNothing, ApplicationAccessPostgresTest#reuseAndIndependentSubmissions, ApplicationAccessPostgresTest#stageFailureRollsBack |
| POST | /application/resumes | application:query | 331 | ApplicationController.resumes | 仅本岗获权应聘摘要，列表与计数保持相同范围，摘要不含联系方式和正文 | 数据库 | ApplicationAccessPostgresTest#oneCandidateTwoOpenings, ApplicationAccessPostgresTest#handoffRechecksReadAndReplay |
| GET | /application/detail/{id} | application:query | 331 | ApplicationController.detail | 按应聘号核验当前分工与材料读取权，只有获准 CONTACT 才返回当次联系方式和正文 | 数据库 | ApplicationAccessPostgresTest#handoffRechecksReadAndReplay, ApplicationAccessPostgresTest#sourceAndDatePrecision, ApplicationAccessPostgresTest#oneCandidateTwoOpenings |

## 录用草稿

| 方法 | 路径模板 | 入口要求 | 菜单 ID | 处理方法 | 资源边界与操作 | 回归层次 | 关联用例或说明 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| POST | /offer/queryPage | offer:query | 361 | OfferController.queryPage | 本岗录用单、获派单据及管理范围内待释放事项，按状态和权限计数，薪资单独授权 | 数据库 | OfferAccessPostgresTest#scopeAndWriteRights, OfferAccessPostgresTest#fieldRemovalRechecksReadsAndReplay, OfferIssueAccessPostgresTest#issueRetriesAndHistory, OnboardingAccessPostgresTest#refusalReassignmentIsScoped, OnboardingAccessPostgresTest#plannedAndActualDatesRemainIndependent |
| GET | /offer/config/{company} | opening:templateQuery | 373 | OfferController.config | 本主体 R02 查配置，不含报价 | 数据库 | OfferReviewAccessPostgresTest#versionedTemplate |
| POST | /offer/config | opening:templateSave | 374 | OfferController.publish | 本主体 R02 按前版号发布或停用 | 数据库 | OfferReviewAccessPostgresTest#versionedTemplate |
| GET | /offer/catalog/{company} | offer:create | 363 | OfferController.catalog | 有拟稿与薪资写权的经办人查启用项，不返回金额 | 数据库 | OfferReviewAccessPostgresTest#versionedTemplate |
| GET | /offer/history/{id} | offer:detail | 362 | OfferController.history | 按当前单据范围和薪资授权读取各版 | 数据库 | OfferReviewAccessPostgresTest#versionedTemplate |
| GET | /offer/detail/{id} | offer:detail | 362 | OfferController.detail | 核验职位与单据分工及薪资字段，已发单保留快照，处置和待入职摘要按范围返回 | 数据库 | OfferAccessPostgresTest#scopeAndWriteRights, OfferAccessPostgresTest#previewUsesCurrentRulesAndOriginalTerms, OfferAccessPostgresTest#fieldRemovalRechecksReadsAndReplay, OfferIssueAccessPostgresTest#issueRetriesAndHistory, OnboardingAccessPostgresTest#refusalReassignmentIsScoped, OnboardingAccessPostgresTest#plannedAndActualDatesRemainIndependent |
| POST | /offer/create | offer:create | 363 | OfferController.create | 当前负责人有创建及报价写权，面试阶段同岗应聘和名额，原币及约定日期独立保存，草稿不占席，改稿另核对薪资读权及单据和内容版本 | 数据库 | OfferReviewAccessPostgresTest#concurrentRevisionAndCandidateProjection, OfferAccessPostgresTest#originalQuoteAndIndependentDates, OfferAccessPostgresTest#scopeAndWriteRights, OfferAccessPostgresTest#invalidInputsLeaveNoDraft, OfferAccessPostgresTest#concurrentRetriesKeepOneVersion, OfferAccessPostgresTest#contentFailureRollsBack, OfferAccessPostgresTest#fieldRemovalRechecksReadsAndReplay |
| GET | /offer/reviewOptions/{id} | offer:issue | 364 | OfferController.reviewOptions | 当前经办人查看适用规则和有效审批人 | 数据库 | OfferReviewAccessPostgresTest#submitAndTransferReview |
| POST | /offer/submitReview | offer:issue | 364 | OfferController.submitReview | 有效单级规则、当前草稿及任务版本、拟稿送审双回避 | 数据库 | OfferReviewAccessPostgresTest#submitAndTransferReview |
| GET | /offer/review/{id}/{round}/{version} | offer:review | 359 | OfferController.reviewDetail | 当前获派且轮次和任务版本一致方可查条款 | 数据库 | OfferReviewAccessPostgresTest#submitAndTransferReview |
| GET | /offer/myReviews/{company} | offer:review | 359 | OfferController.myReviews | R11 仅查当前本人获派任务，不含金额 | 数据库 | OfferReviewAccessPostgresTest#submitAndTransferReview |
| POST | /offer/decide | offer:review | 359 | OfferController.decide | 当前获派人复核权限及版本，通过或退回 | 数据库 | OfferReviewAccessPostgresTest#approvalDecision |
| POST | /offer/followup | offer:issue | 364 | OfferController.followup | 发放轮次与当前经办权限 | 数据库 | OfferResponseAccessPostgresTest#dispatchLifecycle |
| POST | /offer/settle | offer:confirmRelease | 367 | OfferController.settle | 核实释放 | 数据库 | OfferResponseAccessPostgresTest#dispatchLifecycle |
| POST | /portal/joining | PUBLIC | - | PortalController.joining | 本人待入职单 | 数据库 | OnboardingAccessPostgresTest#joiningPlan, OnboardingAccessPostgresTest#joiningJourney |
| POST | /offer/joining | offer:confirmArrival | 368 | OfferController.joining | 当前经办人核验 | 数据库 | OnboardingAccessPostgresTest#joiningPlan, OnboardingAccessPostgresTest#joiningJourney |
| POST | /offer/handoff | offer:confirmArrival | 368 | OfferController.handoff | 核权交接和逐行确认 | 数据库 | OnboardingAccessPostgresTest#handoff |
| POST | /offer/issue | offer:issue | 364 | OfferController.issue | 当前负责人有发放和读取权，复核条款、版本、已启用的唯一免审规则，按应聘和名额互斥占用，事务回滚与撤权后重放 | 数据库 | OfferIssueAccessPostgresTest#issueCompetingApplications, OfferIssueAccessPostgresTest#issueCompetingSeats, OfferIssueAccessPostgresTest#issueIndependentOpenings, OfferIssueAccessPostgresTest#issueRetriesAndHistory, OfferIssueAccessPostgresTest#issueRequiresCurrentAuthority, OfferIssueAccessPostgresTest#issueRechecksRulesAndTerms, OfferIssueAccessPostgresTest#issueRejectsControlledFields, OfferIssueAccessPostgresTest#issueFailureRollsBack |
| POST | /offer/respondOffline | offer:respondOffline | 365 | OfferController.respondOffline | 当前经办人另有答复权，核对发放版本、本人时间与凭据，接受与拒绝互斥，重试只生成一次待入职 | 数据库 | OfferResponseAccessPostgresTest#offlineAuthorityAndVersion, OfferResponseAccessPostgresTest#oppositeDecisionsRace, OnboardingAccessPostgresTest#refusalReassignmentIsScoped |
| POST | /offer/reassign | offer:reassign | 366 | OfferController.reassign | 仅管辖范围内的 R03 有改派权，核对旧分工与接手人，原答复不变，旧经办人失去处置权 | 数据库 | OnboardingAccessPostgresTest#refusalReassignmentIsScoped |
| POST | /offer/confirmRelease | offer:confirmRelease | 367 | OfferController.confirmRelease | 仅当前处置人可核实拒绝后释放，绑定原答复和占用轮次，旧轮重放不影响新占用 | 数据库 | OnboardingAccessPostgresTest#refusalReassignmentIsScoped, OnboardingAccessPostgresTest#oldReleaseProtectsLaterOccupation |
| POST | /offer/confirmArrival | offer:confirmArrival | 368 | OfferController.confirmArrival | 获授权 HR 核实已接受的待入职与实际日期，独立保存计划日，失败不得部分填补 | 数据库 | OnboardingAccessPostgresTest#arrivalRequiresAcceptedVersionAndAuthority, OnboardingAccessPostgresTest#plannedAndActualDatesRemainIndependent, OnboardingAccessPostgresTest#arrivalRollbackAndMissingPlan |

## 维护与验收

在项目根目录运行 `pwsh -File scripts/check-regression.ps1`，同时检查菜单基线与编译后的实际 MVC 声明。单独运行 `python -I -B -X utf8 scripts/check_migration.py` 可检查矩阵结构和菜单基线。单独在 server 下运行 `mvn "-Dtest=ManagementAccessTest,PersonalAccessTest" test` 可检查入口、测试引用与个人身份绑定。完整复测见 [Spring Security 使用说明](../../../../../docs/architecture/spring-security.md)。

变更接口时先确认角色、动作、对象及拒绝结果。按上面的八列更新预期和证据，同一路径的不同 HTTP 方法各占一行。重载的处理方法标明参数类型。共享动作必须使用同一菜单 ID。变更资源范围时同步更新相应服务层测试。此表只覆盖业务控制器，接口文档、静态资源和框架端点另行验收。
| POST | /workbench/queryPage | STAFF | - | WorkbenchController.queryPage | 按当前员工、菜单和分工限制事项，先授权再筛选、计数、分页和投影日历，改派后重新核验 | 数据库 | WorkbenchPostgresTest#perspectiveAndHandoff, WorkbenchPostgresTest#sixSourcesAndIsolation, InterviewAccessPostgresTest#workbenchCalendarFollowsConfirmedRoundsAndRevocation |
| POST | /workbench/deadline | workbench:remind | 318 | WorkbenchController.deadline | 当前管理范围内未暂停的内部事项，核验经办人与原期限 | 数据库 | WorkbenchPostgresTest#deadlineRequiresManagerAndFreezesAcrossPause |
| POST | /workbench/remind | workbench:remind | 318 | ReminderController.remind | 管理范围和实际可办人双重校验，同一手动催办请求不重复 | 数据库 | WorkbenchPostgresTest#dailyAndManualMessagesFollowTheActiveOwner |
| POST | /interview/invitation/preview | interview:invite | 319 | InvitationController.preview | 按场次校验当前分工、预约版本及本人联系授权 | 数据库 | InvitationAccessPostgresTest#invitationBatchesAndRecovery, InvitationAccessPostgresTest#invitationChangesBeforeDelivery, InvitationAccessPostgresTest#invitationUnknownNeverAutoRetries |
| POST | /interview/invitation/submit | interview:invite | 319 | InvitationController.submit | 同请求与跨批去重，提交时重新校验授权 | 数据库 | InvitationAccessPostgresTest#invitationBatchesAndRecovery, InvitationAccessPostgresTest#invitationChangesBeforeDelivery, InvitationAccessPostgresTest#invitationUnknownNeverAutoRetries, InvitationAccessPostgresTest#invitationHandoffRequiresFreshArrangement, InvitationAccessPostgresTest#invitationWithdrawalAndMenuRevocation, InvitationAccessPostgresTest#invitationConsentRevokedBetweenClaimAndDelivery |
| POST | /interview/invitation/detail | interview:invite | 319 | InvitationController.detail | 仅本人批次，明细按当前可见范围返回 | 数据库 | InvitationAccessPostgresTest#invitationBatchesAndRecovery, InvitationAccessPostgresTest#invitationChangesBeforeDelivery, InvitationAccessPostgresTest#invitationUnknownNeverAutoRetries |
| POST | /interview/invitation/queryPage | interview:invite | 319 | InvitationController.queryPage | 仅本人批次，无权对象不暴露详情 | 数据库 | InvitationAccessPostgresTest#invitationBatchesAndRecovery, InvitationAccessPostgresTest#invitationChangesBeforeDelivery, InvitationAccessPostgresTest#invitationUnknownNeverAutoRetries |
| POST | /interview/invitation/retry | interview:invite | 319 | InvitationController.retry | 仅明确失败且仍可发项，按尝试号防并发重试 | 数据库 | InvitationAccessPostgresTest#invitationBatchesAndRecovery, InvitationAccessPostgresTest#invitationChangesBeforeDelivery, InvitationAccessPostgresTest#invitationUnknownNeverAutoRetries |
| POST | /interview/invitation/bounce | interview:invite | 319 | InvitationController.bounce | 本人批次当前有效投递尝试，退信不自动重发 | 数据库 | InvitationAccessPostgresTest#invitationUnknownNeverAutoRetries |
| POST | /application/forms/history | application:formRead | 401 | FormController.history | R02 查看本公司同类表单历史，不读取申请内容 | 数据库 | ApplicationAccessPostgresTest#versionedForms |
| POST | /application/forms/save | application:formEdit | 402 | FormController.save | R02 按上次修订号保存新草稿 | 数据库 | ApplicationAccessPostgresTest#versionedForms |
| POST | /application/forms/publish | application:formPublish | 403 | FormController.publish | R02 核对草稿及版本后发布，只更新同类别当前发布 | 数据库 | ApplicationAccessPostgresTest#versionedForms |
| POST | /application/brand/read | application:brand | 400 | BrandController.read | 站点所属公司核准的 R02 读取展示字段和内容摘要 | 数据库 | BrandAccessPostgresTest#brandPublication |
| POST | /application/brand/publish | application:brand | 400 | BrandController.publish | 锁内重验站点所属公司 R02 及摘要，拒绝通用参数覆盖 | 数据库 | BrandAccessPostgresTest#brandPublication |
| POST | /privacy/query | privacy:query | 410 | PrivacyController.query | 按本人和完整授权过滤工单与脱敏轨迹 | 数据库 | PrivacyAccessPostgresTest#authorityAndHandoff |
| POST | /privacy/targets | privacy:register | 411 | PrivacyController.targets | 只返回本部门核验可用的目标编号 | 数据库 | PrivacyAccessPostgresTest#authorityAndHandoff |
| POST | /privacy/register | privacy:register | 411 | PrivacyController.register | 按单个核实范围登记，未核验只记录请求 | 数据库 | PrivacyAccessPostgresTest#authorityAndHandoff |
| POST | /privacy/verify | privacy:register | 411 | PrivacyController.verify | 本案登记人按范围补证及核验 | 数据库 | PrivacyAccessPostgresTest#authorityAndHandoff |
| POST | /privacy/assign | privacy:assign | 412 | PrivacyController.assign | 专项主管分配给仍有核准范围的经办人 | 数据库 | PrivacyAccessPostgresTest#authorityAndHandoff |
| POST | /privacy/review | privacy:review | 413 | PrivacyController.review | 仅本案专项受派人审核并记录处理依据 | 数据库 | PrivacyAccessPostgresTest#authorityAndHandoff |
| POST | /privacy/execute | privacy:execute | 414 | PrivacyController.execute | 受派人执行已批准的单个对象命令 | 数据库 | PrivacyAccessPostgresTest#authorityAndHandoff |
| POST | /privacy/download | privacy:download | 415 | PrivacyController.download | 专人核对接收人、授权、期限和材料版本再交付 | 数据库 | PrivacyAccessPostgresTest#copyDelivery |
| POST | /privacy/policy | privacy:policy | 416 | PrivacyController.policy | 全公司专项分工按用途与结果维护留存规则 | 数据库 | PrivacyAccessPostgresTest#retentionAndRestore |
| POST | /recruiting/transfer/list | recruiting:transfer | 430 | TransferController.list | 核准的限时全公司分工仅查看自己的迁出批次 | 数据库 | TransferAccessPostgresTest#limitedTransfer |
| POST | /recruiting/transfer/request | recruiting:transfer | 430 | TransferController.request | 核准接收人与全量附件范围，不得拼接分工 | 数据库 | TransferAccessPostgresTest#limitedTransfer |
| POST | /recruiting/transfer/download | recruiting:transfer | 430 | TransferController.download | 领取前重查经办、接收人、期限与限制水位 | 数据库 | TransferAccessPostgresTest#limitedTransfer |
| POST | /recruiting/transfer/acknowledge | recruiting:transfer | 430 | TransferController.acknowledge | 原经办人按核准接收方和密文摘要确认签收，未核实不能办结 | 数据库 | TransferAccessPostgresTest#limitedTransfer |
