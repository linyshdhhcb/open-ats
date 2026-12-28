# Ashby 本地文档

[总目录](../README.md)　[核验范围](checks.md)　[逐文件来源](../official/Ashby/sources.json)

## 规范文件

按文件内路径和 HTTP 方法计数。别名、合作方接口和重复路径未跨文件去重。分组仅为阅读建议。

| 本地定义 | 分组 | OAS | 路径 | 操作 | 官方入口 | 备注 |
|---|---|---|---|---|---|---|
| [ashby-api.json](../official/Ashby/ashby-api.json) | 招聘及平台 | 3.1.0 | 246 | 246 | [来源](https://developers.ashbyhq.com/openapi) | 官方独立规范 |
| [ashby-api-assessments-partner-implemented-endpoints.json](../official/Ashby/ashby-api-assessments-partner-implemented-endpoints.json) | 空分册 | 3.1.0 | 0 | 0 | [来源](https://developers.ashbyhq.com/openapi) | 官方目录中的空分册，paths 为空。合作方实现的 4 项见 ashby-api.json。 |

## 参考文档和导航

| 本地文件 | 内容 | 官方入口 |
|---|---|---|
| [llms.txt](../official/Ashby/llms.txt) | 官方文档目录 | [原页面](https://developers.ashbyhq.com/llms.txt) |
| [getting-started.md](../official/Ashby/guides/getting-started.md) | Getting Started with Ashby | [原页面](https://developers.ashbyhq.com/docs/getting-started) |
| [creating-a-custom-careers-page.md](../official/Ashby/guides/creating-a-custom-careers-page.md) | Creating a Custom Careers Page | [原页面](https://developers.ashbyhq.com/docs/creating-a-custom-careers-page) |
| [dedicated-partner-job-feeds.md](../official/Ashby/guides/dedicated-partner-job-feeds.md) | Dedicated Partner Job Feeds | [原页面](https://developers.ashbyhq.com/docs/dedicated-partner-job-feeds) |
| [public-job-posting-api.md](../official/Ashby/guides/public-job-posting-api.md) | Ashby Job Postings API | [原页面](https://developers.ashbyhq.com/docs/public-job-posting-api) |
| [creating-an-assessments-integration.md](../official/Ashby/guides/creating-an-assessments-integration.md) | Creating an Assessments Integration | [原页面](https://developers.ashbyhq.com/docs/creating-an-assessments-integration) |
| [pagination-and-incremental-sync.md](../official/Ashby/guides/pagination-and-incremental-sync.md) | Pagination and Incremental Synchronization | [原页面](https://developers.ashbyhq.com/docs/pagination-and-incremental-sync) |
| [api-versions.md](../official/Ashby/guides/api-versions.md) | API Versions | [原页面](https://developers.ashbyhq.com/docs/api-versions) |
| [integration-partners.md](../official/Ashby/guides/integration-partners.md) | Integration Partners | [原页面](https://developers.ashbyhq.com/docs/integration-partners) |
| [setting-up-webhooks.md](../official/Ashby/guides/setting-up-webhooks.md) | Setting up Webhooks | [原页面](https://developers.ashbyhq.com/docs/setting-up-webhooks) |
| [common-payload-data.md](../official/Ashby/guides/common-payload-data.md) | Common Payload Data | [原页面](https://developers.ashbyhq.com/docs/common-payload-data) |
| [authenticating-webhooks.md](../official/Ashby/guides/authenticating-webhooks.md) | Authenticating Webhooks | [原页面](https://developers.ashbyhq.com/docs/authenticating-webhooks) |
| [retries.md](../official/Ashby/guides/retries.md) | Retries | [原页面](https://developers.ashbyhq.com/docs/retries) |
| [related-webhooks.md](../official/Ashby/guides/related-webhooks.md) | Related Webhooks | [原页面](https://developers.ashbyhq.com/docs/related-webhooks) |

## 逐项查找

可在当前文件搜索相对路径。请求所需的服务器地址和权限见对应规范。合作方操作需结合双方的调用方向阅读。

### 招聘及平台

| 方法 | 相对路径 | 本地文件 | 标注 |
|---|---|---|---|
| POST | `/apiKey.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/auditLog.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.delete` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.addHiringTeamMember` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.removeHiringTeamMember` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/applicationHiringTeamRole.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.change_stage` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.changeStage` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.change_source` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.changeSource` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.transfer` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.updateHistory` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.listHistory` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/application.listCriteriaEvaluations` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/applicationFeedback.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/applicationFeedback.submit` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/applicationFeedbackRequest.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/applicationFeedbackRequest.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/applicationForm.submit` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/approvalDefinition.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/calendar.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.getRecentEmailMessages` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.search` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.searchSuggestions` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.uploadResume` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.uploadFile` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.createNote` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.listClientInfo` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.listFraudChecks` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.setFraudStatus` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.listNotes` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.anonymize` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.removeProject` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.addProject` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.addEmailMessage` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.addTag` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.removeTag` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.listProjects` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidate.pushToHris` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidateTag.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidateTag.archive` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/emailSyncBlockedAddress.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/emailSyncBlockedAddress.delete` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/emailSyncBlockedAddress.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/candidateTag.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.addAttachment` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.archive` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.removeAttachment` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.restore` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/communicationTemplate.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.archive` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.promoteToShared` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.restore` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.updateForm` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/feedbackFormDefinition.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.updateCompensation` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.updateCompensationSettings` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.setStatus` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.setCustomFieldValue` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobPosting.setCustomFieldValues` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.updateCompensation` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.updateCompensationSettings` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.search` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.setConfidentiality` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.setStatus` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/job.startApprovalProcess` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobBoard.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.addInterviewScheduleEvent` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.updateScheduleInterview` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.updateEmail` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.updateESignature` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.updateTakeHome` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.remove` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.updateReviewerSlots` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.updateInterviewerSlots` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.updateInterviewScheduleEvent` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.removeInterviewScheduleEvent` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.reorderInterviewScheduleEvents` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlanActivity.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlan.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobInterviewPlan.updateStages` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/jobTemplate.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/department.archive` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/department.restore` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/department.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/department.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/department.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/department.move` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/department.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.archive` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.restore` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.move` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.updateAddress` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.updateName` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.updateWorkplaceType` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/location.updateExternalName` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewPlan.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewStage.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewStageGroup.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/notetakerTranscript.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.approve` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.reject` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.start` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.startApprovalProcess` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.setStatus` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offer.setDecidedAt` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/offerProcess.start` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.setArchived` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.setOpeningState` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.addJob` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.removeJob` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.addLocation` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.removeLocation` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/opening.search` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.setCustomFieldValue` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.setCustomFieldValues` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.archive` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.restore` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/project.search` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/source.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sourceTrackingLink.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/archiveReason.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/brand.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/customField.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/customField.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/customField.setReferenceIdentifier` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/customField.setValue` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/customField.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/customField.setValues` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/customField.updateSelectableValues` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/assessment.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/assessment.addCompletedToCandidate` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/hiringTeam.addMember` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/hiringTeam.removeMember` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/hiringTeamRole.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.search` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.interviewerSettings` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.updateInterviewerSettings` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.createInterviewerPause` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.listInterviewerPauses` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.deleteInterviewerPause` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.setCustomFieldValue` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/user.setCustomFieldValues` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/referral.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/referral.delete` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/referral.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/referralForm.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/emailSender.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/esignatureDocumentTemplate.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/esignatureProvider.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequence.add` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequence.cancel` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequence.discard` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequence.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequence.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequence.updateStage` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequence.start` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequenceTemplate.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/sequenceTemplate.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/esignatureRequestTemplate.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewSchedule.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewSchedule.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewSchedule.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewSchedule.cancel` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewSchedule.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/takeHomeAssignment.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/takeHomeAssignment.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/templateToken.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewEvent.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewBriefing.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interview.createFeedbackForm` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interview.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interview.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interview.promoteToShared` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interview.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewStage.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/file.createFileUploadHandle` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/file.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/surveyFormDefinition.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/surveyFormDefinition.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/surveyRequest.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/surveyRequest.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/surveySubmission.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/surveySubmission.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/version.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/webhook.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/webhook.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/webhook.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/webhook.delete` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.info` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.archive` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.restore` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.create` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.update` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.addUser` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/interviewerPool.removeUser` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/closeReason.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/report.generate` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/report.synchronous` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/approval.list` | [ashby-api.json](../official/Ashby/ashby-api.json) |  |
| POST | `/assessment.list` | [ashby-api.json](../official/Ashby/ashby-api.json) | 测评合作方实现 |
| POST | `/assessment.start` | [ashby-api.json](../official/Ashby/ashby-api.json) | 测评合作方实现 |
| POST | `/assessment.cancel` | [ashby-api.json](../official/Ashby/ashby-api.json) | 测评合作方实现 |
| POST | `/customFields.fetch` | [ashby-api.json](../official/Ashby/ashby-api.json) | 测评合作方实现 |

