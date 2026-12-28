# SmartRecruiters 本地文档

[总目录](../README.md)　[核验范围](checks.md)　[逐文件来源](../official/SmartRecruiters/sources.json)

## 规范文件

按文件内路径和 HTTP 方法计数。别名、合作方接口和重复路径未跨文件去重。分组仅为阅读建议。

| 本地定义 | 分组 | OAS | 路径 | 操作 | 官方入口 | 备注 |
|---|---|---|---|---|---|---|
| [apply-api.json](../official/SmartRecruiters/apply-api.json) | 招聘及平台 | 3.0.1 | 3 | 3 | [来源](https://developers.smartrecruiters.com/reference/apply-api) | 招聘站投递、投递表单配置和进度查询。 |
| [approvals-api.json](../official/SmartRecruiters/approvals-api.json) | 招聘及平台 | 3.0.2 | 5 | 7 | [来源](https://developers.smartrecruiters.com/reference/approvals-api) | 审批请求、评论、待审批列表及通过与驳回。 |
| [apps-integrations-api.json](../official/SmartRecruiters/apps-integrations-api.json) | 招聘及平台 | 3.0.1 | 1 | 1 | [来源](https://developers.smartrecruiters.com/reference/apps-integrations-api) | 合作伙伴为客户启用集成。 |
| [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 招聘及平台 | 3.0.1 | 7 | 7 | [来源](https://developers.smartrecruiters.com/reference/assessment-partner-app-overview) | 测评合作伙伴需实现的回调、测评套餐、授权与下单接口。 |
| [assessment-partner-api.yaml](../official/SmartRecruiters/assessment-partner-api.yaml) | 招聘及平台 | 3.0.1 | 4 | 5 | [来源](https://developers.smartrecruiters.com/reference/assessment-partner-overview) | 测评平台配置、企业启用、结果和附件回传。 |
| [assessments-api.json](../official/SmartRecruiters/assessments-api.json) | 招聘及平台 | 3.0.3 | 1 | 1 | [来源](https://developers.smartrecruiters.com/reference/assessments-api) | 按职位申请查询测评订单。 |
| [audit-api.json](../official/SmartRecruiters/audit-api.json) | 招聘及平台 | 3.0.1 | 1 | 1 | [来源](https://developers.smartrecruiters.com/reference/audit-api) | 管理员审计事件。区分档案删除和因合并而删除，支持时间窗筛选。 |
| [candidates-api.json](../official/SmartRecruiters/candidates-api.json) | 招聘及平台 | 3.0.1 | 27 | 40 | [来源](https://developers.smartrecruiters.com/reference/candidate-api) | 候选人档案、标签、简历、同意记录及职位关联。搜索只返回至少有一份申请的人。 |
| [candidate-status-api.json](../official/SmartRecruiters/candidate-status-api.json) | 招聘及平台 | 3.0.1 | 1 | 1 | [来源](https://developers.smartrecruiters.com/reference/overview-1) | 按申请 UUID 返回候选人可见的状态和子状态。 |
| [configuration-api.json](../official/SmartRecruiters/configuration-api.json) | 招聘及平台 | 3.0.1 | 41 | 63 | [来源](https://developers.smartrecruiters.com/reference/configuration-api) | 访问组、公司信息、职位和候选人字段等组织配置。 |
| [event-management-api.json](../official/SmartRecruiters/event-management-api.json) | 招聘及平台 | 3.0.1 | 9 | 16 | [来源](https://developers.smartrecruiters.com/reference/event-management-api) | 招聘活动、场次、面试官和申请人安排。 |
| [feed.json](../official/SmartRecruiters/feed.json) | 招聘及平台 | 3.0.1 | 2 | 3 | [来源](https://developers.smartrecruiters.com/reference/feed-api) | 发布数据列表、查询与更新。 |
| [interviews.json](../official/SmartRecruiters/interviews.json) | 招聘及平台 | 3.0.2 | 10 | 16 | [来源](https://developers.smartrecruiters.com/reference/interview-api) | 面试类型及面试安排的查询与管理。 |
| [job-applications-api.json](../official/SmartRecruiters/job-applications-api.json) | 招聘及平台 | 3.0.2 | 3 | 4 | [来源](https://developers.smartrecruiters.com/reference/job-applications-api) | 按申请 ID 查询、删除申请，发起同意请求和查询决定。 |
| [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) | 招聘及平台 | 3.0.1 | 14 | 24 | [来源](https://developers.smartrecruiters.com/reference/overview) | 面试模板、岗位面试流程及面试官池。 缺 ObjectId 引用。 |
| [jobs-api.json](../official/SmartRecruiters/jobs-api.json) | 招聘及平台 | 3.0.2 | 16 | 32 | [来源](https://developers.smartrecruiters.com/reference/job-api) | 职位、名额、职位广告、发布和招聘团队。 |
| [messages-api.json](../official/SmartRecruiters/messages-api.json) | 招聘及平台 | 3.0.1 | 3 | 3 | [来源](https://developers.smartrecruiters.com/reference/messages-api) | 消息分享、删除与查询。分享动作可触发邮件。 |
| [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) | 招聘及平台 | 3.0.1 | 4 | 10 | [来源](https://developers.smartrecruiters.com/reference/message-templates-api) | 消息模板管理，含多个接口版本。 |
| [offers-api.json](../official/SmartRecruiters/offers-api.json) | 招聘及平台 | 3.0.1 | 6 | 6 | [来源](https://developers.smartrecruiters.com/reference/offers-api) | 录用通知、最新审批记录和已发文件查询。 |
| [partners-public-api-deprecated.json](../official/SmartRecruiters/partners-public-api-deprecated.json) | 已弃用分册 | 3.0.1 | 3 | 5 | [来源](https://developers.smartrecruiters.com/reference/partners-public-api) | 官方已标记废弃。仅供历史兼容研究。 |
| [posting-api.yaml](../official/SmartRecruiters/posting-api.yaml) | 招聘及平台 | 3.1.0 | 3 | 3 | [来源](https://developers.smartrecruiters.com/reference/posting-api-1) | 公开招聘站的在招职位、职位详情和部门列表。 |
| [reviews.json](../official/SmartRecruiters/reviews.json) | 招聘及平台 | 3.0.2 | 3 | 6 | [来源](https://developers.smartrecruiters.com/reference/reviews-api) | 职位评价标准和候选人评价的增删改查。 |
| [reporting-api.json](../official/SmartRecruiters/reporting-api.json) | 招聘及平台 | 3.0.1 | 7 | 8 | [来源](https://developers.smartrecruiters.com/reference/reporting-api) | 报表生成、文件列表、最新文件及下载。 |
| [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) | 招聘及平台 | 3.0.1 | 9 | 12 | [来源](https://developers.smartrecruiters.com/reference/copy-of-overview) | 候选人自助预约、可用时间段与重新安排面试。 |
| [smartonboard.json](../official/SmartRecruiters/smartonboard.json) | 招聘及平台 | 3.0.2 | 9 | 9 | [来源](https://developers.smartrecruiters.com/reference/smartonboard-api) | 新员工、入职流程、任务和表单。 |
| [users-api.json](../official/SmartRecruiters/users-api.json) | 招聘及平台 | 3.0.1 | 11 | 14 | [来源](https://developers.smartrecruiters.com/reference/users-api) | 企业用户、账户激活和用户信息维护。 |
| [url-shortener-api.json](../official/SmartRecruiters/url-shortener-api.json) | 招聘及平台 | 3.0.1 | 1 | 1 | [来源](https://developers.smartrecruiters.com/reference/copy-of-overview-1) | 短链接生成。 |
| [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) | 已弃用分册 | 3.0.2 | 6 | 10 | [来源](https://developers.smartrecruiters.com/reference/users-api-deprecated) | 官方已标记废弃。当前用户接口见 users-api.json。 |
| [webhooks.json](../official/SmartRecruiters/webhooks.json) | 招聘及平台 | 3.0.2 | 5 | 8 | [来源](https://developers.smartrecruiters.com/reference/webhooks-subscriptions-api) | 订阅与回调契约。EventName 枚举含 54 个事件，含 candidate.deleted，未列出 application.deleted。 |
| [notifications-api.json](../official/SmartRecruiters/notifications-api.json) | 招聘及平台 | 3.0.1 | 5 | 8 | [来源](https://developers.smartrecruiters.com/reference/copy-of-overview-2) | 员工及全局通知偏好、招聘角色和通知渠道。 |

## 逐项查找

可在当前文件搜索相对路径。请求所需的服务器地址和权限见对应规范。合作方操作需结合双方的调用方向阅读。

### 招聘及平台

| 方法 | 相对路径 | 本地文件 | 标注 |
|---|---|---|---|
| POST | `/postings/{uuid}/candidates` | [apply-api.json](../official/SmartRecruiters/apply-api.json) |  |
| GET | `/postings/{uuid}/configuration` | [apply-api.json](../official/SmartRecruiters/apply-api.json) |  |
| GET | `/postings/{uuid}/candidates/{candidateId}/status` | [apply-api.json](../official/SmartRecruiters/apply-api.json) |  |
| GET | `/approvals/{approvalRequestId}` | [approvals-api.json](../official/SmartRecruiters/approvals-api.json) |  |
| GET | `/approvals/{approvalRequestId}/comments` | [approvals-api.json](../official/SmartRecruiters/approvals-api.json) |  |
| POST | `/approvals/{approvalRequestId}/comments` | [approvals-api.json](../official/SmartRecruiters/approvals-api.json) |  |
| GET | `/approvals` | [approvals-api.json](../official/SmartRecruiters/approvals-api.json) |  |
| POST | `/approvals` | [approvals-api.json](../official/SmartRecruiters/approvals-api.json) |  |
| POST | `/approvals/{approvalRequestId}/approve-decisions` | [approvals-api.json](../official/SmartRecruiters/approvals-api.json) |  |
| POST | `/approvals/{approvalRequestId}/reject-decisions` | [approvals-api.json](../official/SmartRecruiters/approvals-api.json) |  |
| POST | `/partner-api/integrations` | [apps-integrations-api.json](../official/SmartRecruiters/apps-integrations-api.json) |  |
| GET | `/integration` | [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 测评合作方实现 |
| DELETE | `/integrations/companies/{companyId}` | [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 测评合作方实现 |
| GET | `/packages` | [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 测评合作方实现 |
| GET | `/packages/{assessmentPackageId}` | [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 测评合作方实现 |
| POST | `/packages/orders` | [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 测评合作方实现 |
| POST | `/packages/inline/orders` | [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 测评合作方实现 |
| POST | `/oauth/token` | [assessment-partner-application.yaml](../official/SmartRecruiters/assessment-partner-application.yaml) | 测评合作方实现 |
| GET | `/partner/configuration` | [assessment-partner-api.yaml](../official/SmartRecruiters/assessment-partner-api.yaml) |  |
| PUT | `/partner/configuration` | [assessment-partner-api.yaml](../official/SmartRecruiters/assessment-partner-api.yaml) |  |
| POST | `/integration/company/{companyId}` | [assessment-partner-api.yaml](../official/SmartRecruiters/assessment-partner-api.yaml) |  |
| PATCH | `/orders/{orderId}/results` | [assessment-partner-api.yaml](../official/SmartRecruiters/assessment-partner-api.yaml) |  |
| POST | `/orders/{orderId}/results/attachment` | [assessment-partner-api.yaml](../official/SmartRecruiters/assessment-partner-api.yaml) |  |
| GET | `/assessment-orders` | [assessments-api.json](../official/SmartRecruiters/assessments-api.json) |  |
| GET | `/audit-events` | [audit-api.json](../official/SmartRecruiters/audit-api.json) |  |
| POST | `/candidates/{id}/tags` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}/tags` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PUT | `/candidates/{id}/tags` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| DELETE | `/candidates/{id}/tags` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}/onboardingStatus` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| PUT | `/candidates/{id}/onboardingStatus` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/jobs/{jobId}/onboardingStatus` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PUT | `/candidates/{id}/jobs/{jobId}/onboardingStatus` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/candidates` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/candidates/cv` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/candidates/cv/parse` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/candidates/consent-requests` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}/consent` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}/consents` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| DELETE | `/candidates/{id}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PATCH | `/candidates/{id}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}/attachments` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/candidates/{id}/attachments` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/attachments/{attachmentId}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/jobs/{jobId}/attachments` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/candidates/{id}/jobs/{jobId}/attachments` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/attachments/{attachmentId}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| DELETE | `/candidates/attachments/{attachmentId}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PUT | `/candidates/{id}/jobs/{jobId}/status` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PUT | `/candidates/{id}/status` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/status/history` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/jobs/{jobId}/status/history` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PUT | `/candidates/{id}/jobs/{jobId}/source` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}/properties` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/jobs/{jobId}/properties` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PUT | `/candidates/{id}/jobs/{jobId}/properties` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| PUT | `/candidates/{id}/properties/{propertyId}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| PUT | `/candidates/{id}/jobs/{jobId}/properties/{propertyId}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/jobs/{jobId}/screening-answers` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/jobs/{jobId}/candidates` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| POST | `/jobs/{jobId}/candidates/cv` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/candidates/{id}/jobs/{jobId}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| DELETE | `/candidates/{id}/jobs/{jobId}` | [candidates-api.json](../official/SmartRecruiters/candidates-api.json) |  |
| GET | `/status/{applicationUuid}` | [candidate-status-api.json](../official/SmartRecruiters/candidate-status-api.json) |  |
| POST | `/configuration/access-groups` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/access-groups` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/access-groups/{accessGroupId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/access-groups/{accessGroupId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/access-groups/{accessGroupId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/company` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/job-properties` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| POST | `/configuration/job-properties` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/job-properties/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PATCH | `/configuration/job-properties/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PATCH | `/configuration/job-properties/{id}/translations` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/job-properties/{id}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| POST | `/configuration/job-properties/{id}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/job-properties/{id}/values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  标记弃用 |
| PUT | `/configuration/job-properties/{id}/values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  标记弃用 |
| PATCH | `/configuration/job-properties/{id}/values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PATCH | `/configuration/job-properties/{id}/values/{valueId}/translations` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/job-properties/{id}/archive-values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/job-properties/{id}/archive-values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/job-properties/{id}/activation` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/job-properties/{id}/activation` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/job-properties/{id}/dependents` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| POST | `/configuration/job-properties/{id}/dependents` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/job-properties/{id}/dependents/{dependentId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/job-properties/{id}/dependents/{dependentId}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/job-properties/{id}/values/{valueId}/dependents/{dependentId}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| POST | `/configuration/job-properties/{id}/values/{valueId}/dependents/{dependentId}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/job-properties/{id}/values/{valueId}/dependents/{dependentId}/values/{dependentValueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| POST | `/configuration/departments` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/departments` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/departments/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/hiring-processes` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/hiring-processes/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/offer-properties` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/candidate-properties` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/candidate-properties/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/candidate-properties/{id}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  标记弃用 |
| POST | `/configuration/candidate-properties/{id}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/v2/candidate-properties/{id}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/candidate-properties/{id}/values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/candidate-properties/{id}/values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/candidate-properties/{id}/values/{valueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/sources` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/sources/{sourceType}/values` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/sources/{sourceType}/values/{sourceValueId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/sources/{sourceIdentifier}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/sources/recruiters/resolve` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/rejection-reasons` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/withdrawal-reasons` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/career-sites` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/career-sites/{careerSiteId}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/predefined-locations` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| POST | `/configuration/predefined-locations` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/predefined-locations` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/predefined-locations/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/predefined-locations/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/predefined-locations/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/countries/{countryCode}/custom-scopes` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| POST | `/configuration/countries/custom-scopes` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/countries/custom-scopes/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| DELETE | `/configuration/countries/custom-scopes/{id}` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/configuration/job-ad-fields` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| PUT | `/configuration/job-ad-fields` | [configuration-api.json](../official/SmartRecruiters/configuration-api.json) |  |
| GET | `/events/{eventId}` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| PUT | `/events/{eventId}` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| DELETE | `/events/{eventId}` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| PUT | `/events/{eventId}/sessions/{sessionId}/interviewers` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| DELETE | `/events/{eventId}/sessions/{sessionId}/interviewers` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| PUT | `/events/{eventId}/sessions/{sessionId}/applicants` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| POST | `/events/{eventId}/sessions/{sessionId}/applicants` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| GET | `/events` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| POST | `/events` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| GET | `/events/{eventId}/applicants` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| POST | `/events/{eventId}/applicants` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| GET | `/events/{eventId}/sessions/{sessionId}` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| DELETE | `/events/{eventId}/sessions/{sessionId}` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| GET | `/events/{eventId}/pool-applicants` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| GET | `/events/candidates/{profileId}` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| GET | `/events/applications/{applicationId}` | [event-management-api.json](../official/SmartRecruiters/event-management-api.json) |  |
| GET | `/publications/{postingId}` | [feed.json](../official/SmartRecruiters/feed.json) |  |
| PUT | `/publications/{postingId}` | [feed.json](../official/SmartRecruiters/feed.json) |  |
| GET | `/publications` | [feed.json](../official/SmartRecruiters/feed.json) |  |
| GET | `/interview-types` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| PATCH | `/interview-types` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| DELETE | `/interview-types/{interviewType}` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| GET | `/interviews` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| POST | `/interviews` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| GET | `/interviews/{interviewId}` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| PATCH | `/interviews/{interviewId}` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| DELETE | `/interviews/{interviewId}` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| POST | `/interviews/{interviewId}/timeslots` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| GET | `/interviews/{interviewId}/timeslots/{timeslotId}` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| PATCH | `/interviews/{interviewId}/timeslots/{timeslotId}` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| DELETE | `/interviews/{interviewId}/timeslots/{timeslotId}` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| PUT | `/interviews/{interviewId}/candidate/status` | [interviews.json](../official/SmartRecruiters/interviews.json) |  标记弃用 |
| PUT | `/interviews/{interviewId}/timeslots/{timeslotId}/interviewers/{userId}/status` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| PATCH | `/interviews/{interviewId}/timeslots/{timeslotId}/noshow` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| PUT | `/interviews/{interviewId}/timeslots/{timeslotId}/candidateStatus` | [interviews.json](../official/SmartRecruiters/interviews.json) |  |
| GET | `/job-applications/{jobApplicationId}` | [job-applications-api.json](../official/SmartRecruiters/job-applications-api.json) |  |
| DELETE | `/job-applications/{jobApplicationId}` | [job-applications-api.json](../official/SmartRecruiters/job-applications-api.json) |  |
| POST | `/job-applications/{jobApplicationId}/consent-request` | [job-applications-api.json](../official/SmartRecruiters/job-applications-api.json) |  |
| GET | `/job-applications/{jobApplicationId}/consents` | [job-applications-api.json](../official/SmartRecruiters/job-applications-api.json) |  |
| GET | `/templates/{id}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| PUT | `/templates/{id}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| DELETE | `/templates/{id}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| GET | `/managed-steps/jobs/{jobId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| PUT | `/managed-steps/jobs/{jobId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| PUT | `/job-templates/{jobInterviewTemplateId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| PATCH | `/job-templates/{jobInterviewTemplateId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| GET | `/job-templates/jobs/{jobId}/hiringStages/{hiringStage}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| PUT | `/job-templates/jobs/{jobId}/hiringStages/{hiringStage}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| GET | `/interview/templates/{id}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| PUT | `/interview/templates/{id}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| DELETE | `/interview/templates/{id}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| PUT | `/interview/templates/job/{jobInterviewTemplateId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| PATCH | `/interview/templates/job/{jobInterviewTemplateId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| GET | `/templates` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| POST | `/templates` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| POST | `/job-templates/jobs/{jobId}/search` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| GET | `/interview/templates` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| POST | `/interview/templates` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| GET | `/schedule/preferences/users/{userId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| GET | `/job-templates/jobs/{jobId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| GET | `/job-templates/job-applications/{applicationId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  |
| GET | `/interview/templates/jobs/{jobId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| GET | `/interview/templates/job-applications/{applicationId}` | [interview-templates-api.json](../official/SmartRecruiters/interview-templates-api.json) |  标记弃用 |
| GET | `/jobs/{jobId}/positions` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/jobs/{jobId}/positions` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/positions/{positionId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| PUT | `/jobs/{jobId}/positions/{positionId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| DELETE | `/jobs/{jobId}/positions/{positionId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/jobads` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/jobs/{jobId}/jobads` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/jobads/{jobAdId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| PUT | `/jobs/{jobId}/jobads/{jobAdId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/jobs/{jobId}/jobads/{jobAdId}/postings` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/jobads/{jobAdId}/postings` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| DELETE | `/jobs/{jobId}/jobads/{jobAdId}/postings` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/jobs/{jobId}/publication` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| DELETE | `/jobs/{jobId}/publication` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/publication` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/unpublishOn` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/jobs/{jobId}/unpublishOn` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| DELETE | `/jobs/{jobId}/unpublishOn` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/hiring-team` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/jobs/{jobId}/hiring-team` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| DELETE | `/jobs/{jobId}/hiring-team/{userId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/note` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| PUT | `/jobs/{jobId}/note` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| PATCH | `/jobs/{jobId}/headcount` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/jobs` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| PATCH | `/jobs/{jobId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| PUT | `/jobs/{jobId}` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| PUT | `/jobs/{jobId}/status` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/status/history` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| GET | `/jobs/{jobId}/approvals/latest` | [jobs-api.json](../official/SmartRecruiters/jobs-api.json) |  |
| POST | `/messages/shares` | [messages-api.json](../official/SmartRecruiters/messages-api.json) |  |
| DELETE | `/messages/shares/{id}` | [messages-api.json](../official/SmartRecruiters/messages-api.json) |  |
| GET | `/messages` | [messages-api.json](../official/SmartRecruiters/messages-api.json) |  |
| GET | `/v2/message-templates/{messageTemplateId}` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  |
| PUT | `/v2/message-templates/{messageTemplateId}` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  |
| DELETE | `/v2/message-templates/{messageTemplateId}` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  |
| GET | `/message-templates/{messageTemplateId}` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  标记弃用 |
| PUT | `/message-templates/{messageTemplateId}` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  标记弃用 |
| DELETE | `/message-templates/{messageTemplateId}` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  标记弃用 |
| GET | `/v2/message-templates` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  |
| POST | `/v2/message-templates` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  |
| GET | `/message-templates` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  标记弃用 |
| POST | `/message-templates` | [message-templates-api.json](../official/SmartRecruiters/message-templates-api.json) |  标记弃用 |
| GET | `/candidates/{id}/jobs/{jobId}/offers` | [offers-api.json](../official/SmartRecruiters/offers-api.json) |  |
| GET | `/candidates/{id}/jobs/{jobId}/offers/{offerId}` | [offers-api.json](../official/SmartRecruiters/offers-api.json) |  |
| GET | `/candidates/{id}/jobs/{jobId}/offers/{offerId}/approvals/latest` | [offers-api.json](../official/SmartRecruiters/offers-api.json) |  |
| GET | `/offers` | [offers-api.json](../official/SmartRecruiters/offers-api.json) |  |
| GET | `/offers/{offerId}/documents` | [offers-api.json](../official/SmartRecruiters/offers-api.json) |  |
| GET | `/offers/{offerId}/documents/{documentId}` | [offers-api.json](../official/SmartRecruiters/offers-api.json) |  |
| GET | `/v1/companies/{companyIdentifier}/postings` | [posting-api.yaml](../official/SmartRecruiters/posting-api.yaml) |  |
| GET | `/v1/companies/{companyIdentifier}/postings/{postingId}` | [posting-api.yaml](../official/SmartRecruiters/posting-api.yaml) |  |
| GET | `/v1/companies/{companyIdentifier}/departments` | [posting-api.yaml](../official/SmartRecruiters/posting-api.yaml) |  |
| GET | `/jobs/{jobId}/criteria` | [reviews.json](../official/SmartRecruiters/reviews.json) |  |
| GET | `/reviews` | [reviews.json](../official/SmartRecruiters/reviews.json) |  |
| POST | `/reviews` | [reviews.json](../official/SmartRecruiters/reviews.json) |  |
| GET | `/reviews/{reviewId}` | [reviews.json](../official/SmartRecruiters/reviews.json) |  |
| PATCH | `/reviews/{reviewId}` | [reviews.json](../official/SmartRecruiters/reviews.json) |  |
| DELETE | `/reviews/{reviewId}` | [reviews.json](../official/SmartRecruiters/reviews.json) |  |
| GET | `/reports/{reportId}/files` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| POST | `/reports/{reportId}/files` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| GET | `/reports` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| GET | `/reports/{reportId}` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| GET | `/reports/{reportId}/files/recent` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| GET | `/reports/{reportId}/files/recent/data` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| GET | `/files/{reportFileId}` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| GET | `/files/{reportFileId}/data` | [reporting-api.json](../official/SmartRecruiters/reporting-api.json) |  |
| GET | `/self-schedules/{id}/application/{applicationUuid}/interview` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| PUT | `/self-schedules/{id}/application/{applicationUuid}/interview` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| POST | `/self-schedules/{id}/application/{applicationUuid}/interview` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| POST | `/automated-self-schedules` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| POST | `/automated-self-schedules/{scheduleType}/application/{applicationUuid}/slots/count/by-role` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| POST | `/automated-self-schedules/update-invite` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| POST | `/automated-self-schedules/reschedule` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| GET | `/self-schedules` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| GET | `/self-schedules/{id}` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| DELETE | `/self-schedules/{id}` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| GET | `/self-schedules/{id}/application/{applicationUuid}` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| GET | `/self-schedules/{id}/application/{applicationUuid}/slots` | [self-scheduling-api.json](../official/SmartRecruiters/self-scheduling-api.json) |  |
| GET | `/new-hires/{newHireId}` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/onboarding-processes/{onboardingProcessId}` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/web-form-assignments/{webFormAssignmentId}/form-answers` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/web-form-assignments/{webFormAssignmentId}/fields-metadata` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/fillable-pdf-form-assignments/{fillablePdfFormAssignmentId}/form-answers` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/onboarding-processes/{onboardingProcessId}/assignments` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/onboarding-processes/{onboardingProcessId}/assignments/{assignmentId}` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/activity-assignments/{activityAssignmentId}/attachments` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/activity-assignments/{activityAssignmentId}/attachments/{attachmentId}` | [smartonboard.json](../official/SmartRecruiters/smartonboard.json) |  |
| GET | `/users` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| POST | `/users` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| GET | `/users/me` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| GET | `/users/{id}` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| PATCH | `/users/{id}` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| POST | `/users/{id}/reset-password` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| POST | `/users/{id}/activation-email` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| PUT | `/users/{id}/activation` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| DELETE | `/users/{id}/activation` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| PUT | `/users/{id}/avatar` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| GET | `/system-roles` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| GET | `/access-groups` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| DELETE | `/access-groups/{accessGroupId}/users/{id}` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| POST | `/access-groups/{accessGroupId}/users` | [users-api.json](../official/SmartRecruiters/users-api.json) |  |
| POST | `/shorten` | [url-shortener-api.json](../official/SmartRecruiters/url-shortener-api.json) |  |
| POST | `/subscriptions` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| GET | `/subscriptions` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| GET | `/subscriptions/{id}` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| DELETE | `/subscriptions/{id}` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| PUT | `/subscriptions/{id}/activation` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| POST | `/subscriptions/{id}/secret-key` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| GET | `/subscriptions/{id}/secret-key` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| GET | `/subscriptions/{id}/callbacks-log` | [webhooks.json](../official/SmartRecruiters/webhooks.json) |  |
| GET | `/employee-preferences` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |
| POST | `/employee-preferences` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |
| PATCH | `/employee-preferences` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |
| GET | `/global-preferences` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |
| PATCH | `/global-preferences` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |
| PATCH | `/employee-preferences/preferences/{preferenceId}` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |
| GET | `/notification-types` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |
| GET | `/employee-preferences/all` | [notifications-api.json](../official/SmartRecruiters/notifications-api.json) |  |

### 已弃用分册

| 方法 | 相对路径 | 本地文件 | 标注 |
|---|---|---|---|
| GET | `/configs` | [partners-public-api-deprecated.json](../official/SmartRecruiters/partners-public-api-deprecated.json) |  标记弃用 |
| POST | `/configs` | [partners-public-api-deprecated.json](../official/SmartRecruiters/partners-public-api-deprecated.json) |  标记弃用 |
| GET | `/configs/{configId}` | [partners-public-api-deprecated.json](../official/SmartRecruiters/partners-public-api-deprecated.json) |  标记弃用 |
| POST | `/configs/{configId}` | [partners-public-api-deprecated.json](../official/SmartRecruiters/partners-public-api-deprecated.json) |  标记弃用 |
| GET | `/offers` | [partners-public-api-deprecated.json](../official/SmartRecruiters/partners-public-api-deprecated.json) |  标记弃用 |
| GET | `/users` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| POST | `/users` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| GET | `/users/me` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| GET | `/users/{id}` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| DELETE | `/users/{id}` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| PATCH | `/users/{id}` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| POST | `/users/{id}/activation-email` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| PUT | `/users/{id}/activation` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| DELETE | `/users/{id}/activation` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |
| PUT | `/users/{id}/avatar` | [users-api-deprecated.json](../official/SmartRecruiters/users-api-deprecated.json) |  标记弃用 |

