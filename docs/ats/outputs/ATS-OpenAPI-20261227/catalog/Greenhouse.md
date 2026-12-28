# Greenhouse 本地文档

[总目录](../README.md)　[核验范围](checks.md)　[逐文件来源](../official/Greenhouse/sources.json)

## 规范文件

按文件内路径和 HTTP 方法计数。别名、合作方接口和重复路径未跨文件去重。分组仅为阅读建议。

| 本地定义 | 分组 | OAS | 路径 | 操作 | 官方入口 | 备注 |
|---|---|---|---|---|---|---|
| [auth-api.json](../official/Greenhouse/auth-api.json) | 招聘及平台 | 3.1.0 | 2 | 2 | [来源](https://harvestdocs.greenhouse.io/openapi) | 官方独立规范 |
| [harvest-api.json](../official/Greenhouse/harvest-api.json) | 招聘及平台 | 3.1.0 | 142 | 200 | [来源](https://harvestdocs.greenhouse.io/openapi) | 官方独立规范 |

## 参考文档和导航

| 本地文件 | 内容 | 官方入口 |
|---|---|---|
| [llms.txt](../official/Greenhouse/llms.txt) | 官方文档目录 | [原页面](https://harvestdocs.greenhouse.io/llms.txt) |
| [overview-and-philosophy.md](../official/Greenhouse/guides/overview-and-philosophy.md) | Overview and philosophy | [原页面](https://harvestdocs.greenhouse.io/docs/overview-and-philosophy) |
| [standardizations.md](../official/Greenhouse/guides/standardizations.md) | Standardizations | [原页面](https://harvestdocs.greenhouse.io/docs/standardizations) |
| [authentication.md](../official/Greenhouse/guides/authentication.md) | Authentication | [原页面](https://harvestdocs.greenhouse.io/docs/authentication) |
| [api-rate-limiting.md](../official/Greenhouse/guides/api-rate-limiting.md) | Rate Limiting | [原页面](https://harvestdocs.greenhouse.io/docs/api-rate-limiting) |
| [pagination.md](../official/Greenhouse/guides/pagination.md) | Pagination | [原页面](https://harvestdocs.greenhouse.io/docs/pagination) |
| [list-endpoints.md](../official/Greenhouse/guides/list-endpoints.md) | List endpoints | [原页面](https://harvestdocs.greenhouse.io/docs/list-endpoints) |
| [harvest-partner-oauth.md](../official/Greenhouse/guides/harvest-partner-oauth.md) | Integrating as a Greenhouse Harvest Partner (OAuth 2.0 Auth Code Grant Guide) | [原页面](https://harvestdocs.greenhouse.io/docs/harvest-partner-oauth) |
| [handling-scope-changes.md](../official/Greenhouse/guides/handling-scope-changes.md) | Handling scope changes | [原页面](https://harvestdocs.greenhouse.io/docs/handling-scope-changes) |
| [step-by-step-migration-instructions.md](../official/Greenhouse/guides/step-by-step-migration-instructions.md) | READ Endpoint Migration Guide | [原页面](https://harvestdocs.greenhouse.io/docs/step-by-step-migration-instructions) |
| [write-endpoint-migration-guide.md](../official/Greenhouse/guides/write-endpoint-migration-guide.md) | WRITE Endpoint Migration Guide | [原页面](https://harvestdocs.greenhouse.io/docs/write-endpoint-migration-guide) |
| [job-board.html](../official/Greenhouse/job-board.html) | Job Board API &#124; Greenhouse | [原页面](https://docs.greenhouse.io/job-board) |

## 逐项查找

可在当前文件搜索相对路径。请求所需的服务器地址和权限见对应规范。合作方操作需结合双方的调用方向阅读。

### 招聘及平台

| 方法 | 相对路径 | 本地文件 | 标注 |
|---|---|---|---|
| POST | `/introspect` | [auth-api.json](../official/Greenhouse/auth-api.json) |  |
| POST | `/token` | [auth-api.json](../official/Greenhouse/auth-api.json) |  |
| GET | `/v3/ai_opt_out_statuses` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/application_stages` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applications/move/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applications/{id}/convert_to_candidate` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applications` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/applications` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/applications/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/applications/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applications/{id}/hire` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applications/{id}/move` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applications/{id}/reject` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/applications/search` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applications/{id}/unreject` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/applied_candidate_tags` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/applied_candidate_tags` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/applied_candidate_tags/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/approval_flows` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/approval_flows` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PUT | `/v3/approval_flows/{id}/replace_approver_groups` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/approval_flows/{id}/request_approvals` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/approval_flows/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/approver_groups` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PUT | `/v3/approver_groups/{id}/replace_approver` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/approvers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/attachments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/attachments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/attachments/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/blocked_spam_sources/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/blocked_spam_sources/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/blocked_spam_sources/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/blocked_spam_sources` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/blocked_spam_sources` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/blocked_spam_sources/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/blocked_spam_sources/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/bulk_requests` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/bulk_requests/{bulk_action_uuid}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/candidate_attribute_types` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/candidate_educations` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/candidate_educations` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/candidate_educations/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/candidate_employments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/candidate_employments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/candidate_employments/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/candidate_tags` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/candidate_tags` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/candidate_tags/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/candidates/{id}/anonymize` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/candidates/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/candidates` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/candidates` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/candidates/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/candidates/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/candidates/{id}/merge` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/candidates/search` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/close_reasons` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/custom_field_departments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/custom_field_departments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/custom_field_departments/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/custom_field_dependencies` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/custom_field_offices` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/custom_field_offices` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/custom_field_offices/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/custom_field_options` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/custom_field_options` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/custom_field_options/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/custom_field_options/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/custom_field_options/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/custom_field_options/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/custom_field_options/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/custom_fields` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/custom_fields` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/custom_fields/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/custom_fields/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/default_interviewers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/demographic_answer_options` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/demographic_answers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/demographic_question_sets` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/demographic_questions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/departments/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/departments/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/departments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/departments` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/departments/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/departments/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/eeoc` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/email_templates` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/focus_candidate_attributes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/future_job_permissions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/future_job_permissions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/future_job_permissions/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/interview_kits` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/interview_kits/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/interview_media` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/interviewer_tags` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/interviewers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/interviews` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/interviews` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/interviews/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/interviews/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_board_custom_locations` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_boards` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_candidate_attributes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/job_hiring_managers/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/job_hiring_managers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_hiring_managers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/job_hiring_managers/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_interview_stages` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_interviews` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/job_notes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_notes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/job_notes/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/job_notes/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/job_owners` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_owners` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/job_owners/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/job_post_locations` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_post_locations` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/job_post_locations/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_post_searchable_locations` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/job_posts` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/job_posts` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/job_posts/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/jobs/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/jobs` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/jobs` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/jobs/search` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/jobs/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/notes/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/notes/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/notes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/notes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/notes/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/notes/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/offers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/offers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/offers/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/offices/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/offices/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/offices` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/offices` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/offices/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/offices/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/openings/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/openings/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/openings/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/openings` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/openings` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/openings/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/openings/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/pay_input_ranges` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/pay_inputs` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/prospect_details` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/prospect_pool_stages` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/prospect_pools` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/referrers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/referrers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/rejection_details` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/rejection_details/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/rejection_reasons` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/rejection_reasons/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/scorecard_candidate_attributes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/scorecard_candidate_attributes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  标记弃用 |
| PATCH | `/v3/scorecard_candidate_attributes/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  标记弃用 |
| GET | `/v3/scorecard_question_answer_options` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/scorecard_question_answer_options` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  标记弃用 |
| GET | `/v3/scorecard_question_answers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/scorecard_question_answers` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  标记弃用 |
| PATCH | `/v3/scorecard_question_answers/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  标记弃用 |
| POST | `/v3/scorecard_question_candidate_attributes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/scorecard_question_candidate_attributes` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/scorecard_question_candidate_attributes/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/scorecard_question_options` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/scorecard_question_options` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/scorecard_question_options/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/scorecard_questions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/scorecard_questions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/scorecard_questions/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/scorecards` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/scorecards` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/scorecards/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/sources` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/tracking_links` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/user_emails` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/user_emails` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/user_job_permissions/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/user_job_permissions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/user_job_permissions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| DELETE | `/v3/user_job_permissions/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/user_roles` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users/{id}/activate` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users/activate/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/users/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users/deactivate/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users/revoke_permissions/bulk` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users/{id}/deactivate` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| GET | `/v3/users` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| POST | `/v3/users/{id}/revoke_permissions` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |
| PATCH | `/v3/users/{id}` | [harvest-api.json](../official/Greenhouse/harvest-api.json) |  |

