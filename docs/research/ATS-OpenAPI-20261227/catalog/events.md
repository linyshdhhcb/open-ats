# 事件检索

[总目录](../README.md)　这些事件采用不同的描述方式，不合并计数。接收端需要再次核定订阅范围、记录版本和发送人授权。

## Ashby（32）

[原始规范](../official/Ashby/ashby-api.json) 中的 顶层 webhooks。以下为事件名，不计入 HTTP 操作数。

- `applicationSubmit`
- `applicationUpdate`
- `candidateDelete`
- `candidateHire`
- `candidateMerge`
- `candidateRecentEmailMessagesUpdated`
- `candidateResumeUpdate`
- `candidateStageChange`
- `interviewPlanTransition`
- `interviewScheduleCreate`
- `interviewScheduleUpdate`
- `jobCreate`
- `jobPostingDelete`
- `jobPostingPublish`
- `jobPostingUnpublish`
- `jobPostingUpdate`
- `jobUpdate`
- `offerCreate`
- `offerDelete`
- `offerUpdate`
- `openingCreate`
- `openingDelete`
- `openingUpdate`
- `ping`
- `pushToHRIS`
- `referralCreate`
- `signatureRequestUpdate`
- `surveySubmit`
- `takeHomeAssignmentAssigned`
- `takeHomeAssignmentCancelled`
- `takeHomeAssignmentCompleted`
- `takeHomeAssignmentSubmitted`

## SmartRecruiters（54）

[原始规范](../official/SmartRecruiters/webhooks.json) 中的 components.schemas.EventName.enum。以下为事件名，不计入 HTTP 操作数。

- `application.attachment.created`
- `application.created`
- `application.fields.updated`
- `application.onboarding-status.updated`
- `application.screening-answers.created`
- `application.screening-answers.updated`
- `application.source.updated`
- `application.status.updated`
- `candidate.created`
- `candidate.deleted`
- `candidate.updated`
- `interview.canceled`
- `interview.created`
- `interview.updated`
- `job.ad.created`
- `job.ad.postings.updated`
- `job.ad.updated`
- `job.approval.abandoned`
- `job.approval.approved`
- `job.approval.comment.created`
- `job.approval.created`
- `job.approval.rejected`
- `job.approval.step.approved`
- `job.approval.step.rejected`
- `job.approver.delegated`
- `job.approver.skipped`
- `job.created`
- `job.hiring-team.updated`
- `job.status.updated`
- `job.updated`
- `offer.approval.abandoned`
- `offer.approval.approved`
- `offer.approval.comment.created`
- `offer.approval.created`
- `offer.approval.rejected`
- `offer.approval.step.approved`
- `offer.approval.step.rejected`
- `offer.approver.delegated`
- `offer.approver.skipped`
- `offer.created`
- `offer.updated`
- `onboarding.assignment.integration-relevant.completed`
- `onboarding.assignments.completed`
- `onboarding.assignments.high-priority.completed`
- `onboarding.assignments.integration-relevant.completed`
- `onboarding.process.started`
- `position.created`
- `position.deleted`
- `position.updated`
- `review.created`
- `review.deleted`
- `review.updated`
- `self-schedule.created`
- `winston.chat.visibility.changed`

其他资料还可读 [Workable 候选人事件](../official/Workable/pages/candidate-events.md)、[Recruitee Webhook](../official/Recruitee/pages/webhooks.md)、[Moka 推送](../official/Moka/index.html#webhooks) 和 [Ashby 增量同步](../official/Ashby/guides/pagination-and-incremental-sync.md)。
