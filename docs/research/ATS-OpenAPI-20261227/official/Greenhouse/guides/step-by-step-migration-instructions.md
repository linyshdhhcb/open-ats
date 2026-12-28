---
updatedAt: 2026-04-06T18:35:22.000Z
agentTools:
  projectIndex: https://harvestdocs.greenhouse.io/llms.txt
---

# READ Endpoint Migration Guide

This guide includes updated read endpoints, pagination changes, recommendations for custom integrations, and a clear mapping of v1/v2 resources to their v3 equivalents. It’s designed to help you transition endpoints smoothly and efficiently.

Each table in this article is organized alphabetically and maps specific resources to their v1/v2 routes, the corresponding v3 equivalent, and any additional comments or considerations for those endpoints.

## Pagination

In previous versions, pagination was implemented by passing `page` and `per_page` parameters. The backend would then use `limit` and `offset` to fetch the appropriate records. Additionally, links for next, prev, and last pages were included in the response headers. However, calculating the last page required a count of all matching records, which negatively impacted performance, especially with large datasets.

To address these performance issues, V3 introduces a **cursor-based pagination** system, eliminating the need for offset. This approach enhances efficiency and scalability.

## Key changes in v3 pagination

**No `page` Parameter:** The `page` parameter is no longer supported. You may specify a `per_page` parameter in the **first request only** to define the number of records per page.\
**Cursor-Based Links:** To navigate between pages, the response headers include cursor-based links:

* `next`: URL for the next page (if available).
* `prev`: URL for the previous page (if available).
* Note: A `last` link is no longer provided.

## Recommendations for custom integrations

We encourage users of custom integrations to adopt the **Client Credentials Flow** to familiarize themselves with the new authentication process in Harvest V3.

**Note:** The Client Credentials Flow is not available for Greenhouse partners. Partners must use the Authorization Code Grant Type.

| Activity Feed   |                                                                                                                                                                                |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/candidates/\{id}/activity\_feed>](https://harvest.greenhouse.io/v1/candidates/\{id}/activity_feed>)                                     |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/notes>](https://harvest.greenhouse.io/v3/notes>)                                                                                        |
| **Comments**    | Change in presentation of the objects where `type` is used as opposed to separating into various objects, for a more consistent object schema experience across all note types |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Applications</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/applications">https://harvest.greenhouse.io/v1/applications</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/applications">https://harvest.greenhouse.io/v3/applications</a>  </p>
    <p>GET <a href="https://harvest.greenhouse.io/v3/application_stages">https://harvest.greenhouse.io/v3/application_stages</a>  </p>
    <p>GET <a href="https://harvest.greenhouse.io/job_interview_stages">https://harvest.greenhouse.io/job_interview_stages</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/prospect_details">https://harvest.greenhouse.io/v3/prospect_details</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/prospect_pool_stages">https://harvest.greenhouse.io/v3/prospect_pool_stages</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/prospect_pools">https://harvest.greenhouse.io/v3/prospect_pools</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/attachments">https://harvest.greenhouse.io/v3/attachments</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/sources">https://harvest.greenhouse.io/v3/sources</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/rejection_details">https://harvest.greenhouse.io/v3/rejection_details</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/rejection_reasons">https://harvest.greenhouse.io/v3/rejection_reasons</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/jobs">https://harvest.greenhouse.io/v3/jobs</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>credited_to</code> → <code>referrer_id</code>  </p>
<p><code>applied_at</code> → <code>created_at</code>  </p>
<p><code>current_stage</code> will need to be retrieved from the Application Stages endpoint leveraging the <code>stage_id</code> in the application object, or by filtering the Application Stages endpoint. From there, you will need to call the Job Interview Stages endpoint to retrieve the name of the actual interview stage.</p>
<p><code>source</code> → <code>source_id</code>  </p>
<p><code>location</code> → <code>location_address</code>  </p>
<p><code>rejection_reason</code> → <code>rejection_reason_id</code>  </p>
<p><code>rejection_details</code> → <code>question_custom_fields</code>  </p>
<p><code>jobs</code> → <code>job_id</code>  </p>
<p><code>prospective_office</code> → <code>prospect_details.office_id</code>  </p>
<p><code>prospective_department</code> → <code>prospect_details.department_id</code>  </p>
<p><code>prospect_pool</code> → <code>prospect_details.pool_id</code>  </p>
<p><code>prospect_stage</code> → <code>prospect_details.pool_stage_id</code>  </p>
<p><code>prospect_owner</code> → <code>prospect_details.prospect_owner_id</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/applications/%7Bid%7D">https://harvest.greenhouse.io/v1/applications/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/applications">https://harvest.greenhouse.io/v3/applications</a>  </p>
    <p>GET <a href="https://harvest.greenhouse.io/v3/application_stages">https://harvest.greenhouse.io/v3/application_stages</a>  </p>
    <p>GET <a href="https://harvest.greenhouse.io/job_interview_stages">https://harvest.greenhouse.io/job_interview_stages</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/prospect_details">https://harvest.greenhouse.io/v3/prospect_details</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/prospect_pool_stages">https://harvest.greenhouse.io/v3/prospect_pool_stages</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/prospect_pools">https://harvest.greenhouse.io/v3/prospect_pools</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/attachments">https://harvest.greenhouse.io/v3/attachments</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/sources">https://harvest.greenhouse.io/v3/sources</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/rejection_details">https://harvest.greenhouse.io/v3/rejection_details</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/rejection_reasons">https://harvest.greenhouse.io/v3/rejection_reasons</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/jobs">https://harvest.greenhouse.io/v3/jobs</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>credited_to</code> → <code>referrer_id</code>  </p>
<p><code>applied_at</code> → <code>created_at</code>  </p>
<p><code>current_stage</code> will need to be retrieved from the Application Stages endpoint leveraging the <code>stage_id</code> in the application object, or by filtering the Application Stages endpoint. From there, you will need to call the Job Interview Stages endpoint to retrieve the name of the actual interview stage.</p>
<p><code>source</code> → <code>source_id</code>  </p>
<p><code>location</code> → <code>location_address</code>  </p>
<p><code>rejection_reason</code> → <code>rejection_reason_id</code>  </p>
<p><code>rejection_details</code> → <code>question_custom_fields</code>  </p>
<p><code>jobs</code> → <code>job_id</code>  </p>
<p><code>prospective_office</code> → <code>prospect_details.office_id</code>  </p>
<p><code>prospective_department</code> → <code>prospect_details.department_id</code>  </p>
<p><code>prospect_pool</code> → <code>prospect_details.pool_id</code>  </p>
<p><code>prospect_stage</code> → <code>prospect_details.pool_stage_id</code>  </p>
<p><code>prospect_owner</code> → <code>prospect_details.prospect_owner_id</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Approval Flows                </th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/approval_flows">https://harvest.greenhouse.io/v1/jobs/{id}/approval_flows</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/approval_flows">https://harvest.greenhouse.io/v3/approval_flows</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/approver_groups">https://harvest.greenhouse.io/v3/approver_groups</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/approvers">https://harvest.greenhouse.io/v3/approvers</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>requested_by_user_id</code> → <code>request_by_id</code>  </p>
<p><code>priority</code> → <code>sort_order</code>  </p>
<p>Deprecated <code>approver_groups.job_id</code>, you will have to retrieve this in the parent, approval flows object  </p>
<p>Deprecated <code>approver_groups.offer_id</code>, you will have to retrieve this in the parent, approval flows object  </p>
<p><code>name</code> → <code>user_id</code>, all approver user related information will need to be retrieved from the users endpoint</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/approval_flows/%7Bid%7D">https://harvest.greenhouse.io/v1/approval_flows/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/approval_flows">https://harvest.greenhouse.io/v3/approval_flows</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/approver_groups">https://harvest.greenhouse.io/v3/approver_groups</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/approvers">https://harvest.greenhouse.io/v3/approvers</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>requested_by_user_id</code> → <code>request_by_id</code>  </p>
<p><code>priority</code> → <code>sort_order</code>  </p>
<p>Deprecated <code>approver_groups.job_id</code>, you will have to retrieve this in the parent, approval flows object  </p>
<p>Deprecated <code>approver_groups.offer_id</code>, you will have to retrieve this in the parent, approval flows object  </p>
<p><code>name</code> → <code>user_id</code>, all approver user related information will need to be retrieved from the users endpoint</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/users/%7Buser_id%7D/pending_approvals">https://harvest.greenhouse.io/v1/users/{user_id}/pending_approvals</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/approval_flows">https://harvest.greenhouse.io/v3/approval_flows</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/approver_groups">https://harvest.greenhouse.io/v3/approver_groups</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/approvers">https://harvest.greenhouse.io/v3/approvers</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Please use the <code>status</code> attribute in the query filters in the approvers object to view all users with pending approvals.  </p>
<p><code>requested_by_user_id</code> → <code>request_by_id</code>  </p>
<p><code>priority</code> → <code>sort_order</code>  </p>
<p>Deprecated <code>approver_groups.job_id</code>, you will have to retrieve this in the parent, approval flows object  </p>
<p>Deprecated <code>approver_groups.offer_id</code>, you will have to retrieve this in the parent, approval flows object  </p>
<p><code>name</code> → <code>user_id</code>, all approver user related information will need to be retrieved from the users endpoint</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Candidates</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/candidates">https://harvest.greenhouse.io/v1/candidates</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/candidates">https://harvest.greenhouse.io/v3/candidates</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/applications">https://harvest.greenhouse.io/v3/applications</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/attachments">https://harvest.greenhouse.io/v3/attachments</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/candidate_educations">https://harvest.greenhouse.io/v3/candidate_educations</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/candidate_employments">https://harvest.greenhouse.io/v3/candidate_employments</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/referrers">https://harvest.greenhouse.io/v3/referrers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Deprecated <code>photo_url</code>  </p>
<p>Deprecated <code>attachments</code>, retrieve from the Attachments endpoint, by application  </p>
<p>Deprecated <code>application_ids</code> and <code>applications []</code>, you can filter the Application endpoint by <code>candidate_id</code>  </p>
<p>Recruiter and Coordinator objects have been moved to the Applications object  </p>
<p><code>is_private</code> → <code>private</code>  </p>
<p>For brevity, the changes in v1 Application endpoints are not reflected in this entry. Please visit the Application endpoint detail if you were retrieving application-level data from the v1 Candidate endpoint  </p>
<p>Candidate educations are retrieved via the custom field options endpoint</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/candidates/%7Bid%7D">https://harvest.greenhouse.io/v1/candidates/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/candidates">https://harvest.greenhouse.io/v3/candidates</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/applications">https://harvest.greenhouse.io/v3/applications</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/attachments">https://harvest.greenhouse.io/v3/attachments</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/candidate_educations">https://harvest.greenhouse.io/v3/candidate_educations</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/candidate_employments">https://harvest.greenhouse.io/v3/candidate_employments</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/referrers">https://harvest.greenhouse.io/v3/referrers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Deprecated <code>photo_url</code>  </p>
<p>Deprecated <code>attachments</code>, retrieve from the Attachments endpoint, by application  </p>
<p>Deprecated <code>application_ids</code> and <code>applications []</code>, you can filter the Application endpoint by <code>candidate_id</code>  </p>
<p>Recruiter and Coordinator objects have been moved to the Applications object  </p>
<p><code>is_private</code> → <code>private</code>  </p>
<p>For brevity, the changes in v1 Application endpoints are not reflected in this entry. Please visit the Application endpoint detail if you were retrieving application-level data from the v1 Candidate endpoint  </p>
<p>Candidate educations are retrieved via the custom field options endpoint</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| Candidate Tags  |                                                                                                                         |
| :-------------- | :---------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/candidates/\{id}/tags>](https://harvest.greenhouse.io/v1/candidates/\{id}/tags>) |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/candidates>](https://harvest.greenhouse.io/v3/candidates>)                       |
| **Comments**    | Available in the `tags` array                                                                                           |
| \*\*\*          | \*\*\*                                                                                                                  |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/tags/candidate>](https://harvest.greenhouse.io/v1/tags/candidate>)               |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/candidate\_tags>](https://harvest.greenhouse.io/v3/candidate_tags>)              |
| **Comments**    | No notable changes                                                                                                      |

| Close Reasons   |                                                                                                          |
| :-------------- | :------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/close\_reasons>](https://harvest.greenhouse.io/v1/close_reasons>) |
| **V3 route**    | <[https://harvest.greenhouse.io/v3/close\_reasons>](https://harvest.greenhouse.io/v3/close_reasons>)     |
| **Comments**    | No notable changes                                                                                       |

| Custom Field Options |                                                                                                                                                                |
| :------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**      | <[https://harvest.greenhouse.io/v3/custom\_field\_options>](https://harvest.greenhouse.io/v3/custom_field_options>)                                            |
| **V3 route**         | GET <[https://harvest.greenhouse.io/v1/custom\_field/\{id}/custom\_field\_options>](https://harvest.greenhouse.io/v1/custom_field/\{id}/custom_field_options>) |
| **Comments**         | `priority` → `sort_order`                                                                                                                                      |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Custom Fields</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/custom_fields">https://harvest.greenhouse.io/v1/custom_fields</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/custom_fields">https://harvest.greenhouse.io/v3/custom_fields</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_options">https://harvest.greenhouse.io/v3/custom_field_options</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_offices">https://harvest.greenhouse.io/v3/custom_field_offices</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_departments">https://harvest.greenhouse.io/v3/custom_field_departments</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>priority</code> → <code>sort_order</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/custom_fields/%7Bfield_type%7D">https://harvest.greenhouse.io/v1/custom_fields/{field_type}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/custom_fields">https://harvest.greenhouse.io/v3/custom_fields</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_options">https://harvest.greenhouse.io/v3/custom_field_options</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_offices">https://harvest.greenhouse.io/v3/custom_field_offices</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_departments">https://harvest.greenhouse.io/v3/custom_field_departments</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>priority</code> → <code>sort_order</code>  </p>
<p>Filter by <code>field_type</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/custom_field/%7Bid%7D">https://harvest.greenhouse.io/v1/custom_field/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/custom_fields">https://harvest.greenhouse.io/v3/custom_fields</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_options">https://harvest.greenhouse.io/v3/custom_field_options</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_offices">https://harvest.greenhouse.io/v3/custom_field_offices</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/custom_field_departments">https://harvest.greenhouse.io/v3/custom_field_departments</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>priority</code> → <code>sort_order</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| Demographic Answer Options |                                                                                                                                                                      |
| :------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**            | GET <[https://harvest.greenhouse.io/v1/demographics/answer\_options>](https://harvest.greenhouse.io/v1/demographics/answer_options>)                                 |
| **V3 route**               | GET <[https://harvest.greenhouse.io/v3/demographic\_answer\_options>](https://harvest.greenhouse.io/v3/demographic_answer_options>)                                  |
| **Comments**               | Deprecated `translations: []`                                                                                                                                        |
| \*\*\*                     | \*\*\*                                                                                                                                                               |
| **V1/V2 route**            | GET <[https://harvest.greenhouse.io/v1/demographics/questions/\{id}/answer\_options>](https://harvest.greenhouse.io/v1/demographics/questions/\{id}/answer_options>) |
| **V3 route**               | GET <[https://harvest.greenhouse.io/v3/demographic\_answer\_options>](https://harvest.greenhouse.io/v3/demographic_answer_options>)                                  |
| **Comments**               | Deprecated `translations: []`                                                                                                                                        |
| \*\*\*                     | \*\*\*                                                                                                                                                               |
| **V1/V2 route**            | GET <[https://harvest.greenhouse.io/v1/demographics/answer\_options/\{id}>](https://harvest.greenhouse.io/v1/demographics/answer_options/\{id}>)                     |
| **V3 route**               | GET <[https://harvest.greenhouse.io/v3/demographic\_answer\_options>](https://harvest.greenhouse.io/v3/demographic_answer_options>)                                  |
| **Comments**               | Deprecated `translations: []`                                                                                                                                        |

| Demographic Answers |                                                                                                                                                             |
| :------------------ | :---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**     | GET <[https://harvest.greenhouse.io/v1/demographics/answers>](https://harvest.greenhouse.io/v1/demographics/answers>)                                       |
| **V3 route**        | GET <[https://harvest.greenhouse.io/v3/demographic\_answers>](https://harvest.greenhouse.io/v3/demographic_answers>)                                        |
| **Comments**        | No notable changes                                                                                                                                          |
| \*\*\*              | \*\*\*                                                                                                                                                      |
| **V1/V2 route**     | GET <[https://harvest.greenhouse.io/v1/applications/\{id}/demographics/answers>](https://harvest.greenhouse.io/v1/applications/\{id}/demographics/answers>) |
| **V3 route**        | GET <[https://harvest.greenhouse.io/v3/demographic\_answers>](https://harvest.greenhouse.io/v3/demographic_answers>)                                        |
| **Comments**        | No notable changes                                                                                                                                          |
| \*\*\*              | \*\*\*                                                                                                                                                      |
| **V1/V2 route**     | GET <[https://harvest.greenhouse.io/v1/demographics/answers/\{id}>](https://harvest.greenhouse.io/v1/demographics/answers/\{id}>)                           |
| **V3 route**        | GET <[https://harvest.greenhouse.io/v3/demographic\_answers>](https://harvest.greenhouse.io/v3/demographic_answers>)                                        |
| **Comments**        | No notable changes                                                                                                                                          |

| Demographic Question Sets |                                                                                                                                                |
| :------------------------ | :--------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**           | GET <[https://harvest.greenhouse.io/v1/demographics/question\_sets>](https://harvest.greenhouse.io/v1/demographics/question_sets>)             |
| **V3 route**              | <[https://harvest.greenhouse.io/v3/demographic\_question\_sets>](https://harvest.greenhouse.io/v3/demographic_question_sets>)                  |
| **Comments**              | No notable changes                                                                                                                             |
| \*\*\*                    | \*\*\*                                                                                                                                         |
| **V1/V2 route**           | GET <[https://harvest.greenhouse.io/v1/demographics/question\_sets/\{id}>](https://harvest.greenhouse.io/v1/demographics/question_sets/\{id}>) |
| **V3 route**              | [https://harvest.greenhouse.io/v3/demographic\_question\_sets](https://harvest.greenhouse.io/v3/demographic_questions)                         |
| **Comments**              | Deprecated `translations: []`                                                                                                                  |

| Demographic Questions |                                                                                                                                                                    |
| :-------------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**       | GET <[https://harvest.greenhouse.io/v1/demographics/questions>](https://harvest.greenhouse.io/v1/demographics/questions>)                                          |
| **V3 route**          | <[https://harvest.greenhouse.io/v3/demographic\_questions>](https://harvest.greenhouse.io/v3/demographic_questions>)                                               |
| **Comments**          | Deprecated `translations: []`                                                                                                                                      |
| \*\*\*                | \*\*\*                                                                                                                                                             |
| **V1/V2 route**       | GET <[https://harvest.greenhouse.io/v1/demographics/question\_sets/\{id}/questions>](https://harvest.greenhouse.io/v1/demographics/question_sets/\{id}/questions>) |
| **V3 route**          | <[https://harvest.greenhouse.io/v3/demographic\_questions>](https://harvest.greenhouse.io/v3/demographic_questions>)                                               |
| **Comments**          | Deprecated `translations: []`                                                                                                                                      |
| \*\*\*                |                                                                                                                                                                    |
| **V1/V2 route**       | GET <[https://harvest.greenhouse.io/v1/demographics/questions/\{id}>](https://harvest.greenhouse.io/v1/demographics/questions/\{id}>)                              |
| **V3 route**          | <[https://harvest.greenhouse.io/v3/demographic\_questions>](https://harvest.greenhouse.io/v3/demographic_questions>)                                               |
| **Comments**          | Deprecated `translations: []`                                                                                                                                      |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Departments</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong>   </p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/departments">https://harvest.greenhouse.io/v1/departments</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/departments">https://harvest.greenhouse.io/v3/departments</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Deprecated <code>child_ids</code>, <code>child_department_external_ids</code>, <code>parent_departmental_external_id</code>  </p>
<p>Removed <code>render_as=tree</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/departments/%7Bid%7D">https://harvest.greenhouse.io/v1/departments/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/departments">https://harvest.greenhouse.io/v3/departments</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Deprecated <code>child_ids</code>, <code>child_department_external_ids</code>, <code>parent_departmental_external_id</code>  </p>
<p>Removed <code>render_as=tree</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| Educations (Degrees) |                                                                                                                                                            |
| :------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**      | GET <[https://harvest.greenhouse.io/v1/degrees>](https://harvest.greenhouse.io/v1/degrees>)                                                                |
| **V3 route**         | GET <[https://harvest.greenhouse.io/v3/custom\_field\_options?field\_key=degree>](https://harvest.greenhouse.io/v3/custom_field_options?field_key=degree>) |
| **Comments**         | Deprecated old endpoint to reflect `candidate` degrees as a custom field with multiple options                                                             |

| Educations (Disciplines) |                                                                                                                                                                    |
| :----------------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**          | GET <[https://harvest.greenhouse.io/v1/disciplines>](https://harvest.greenhouse.io/v1/disciplines>)                                                                |
| **V3 route**             | GET <[https://harvest.greenhouse.io/v3/custom\_field\_options?field\_key=discipline>](https://harvest.greenhouse.io/v3/custom_field_options?field_key=discipline>) |
| **Comments**             | Deprecated old endpoint to reflect `candidate` disciplines as a custom field with multiple options                                                                 |

| Educations (Schools) |                                                                                                                                                                       |
| :------------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**      | GET <[https://harvest.greenhouse.io/v1/schools>](https://harvest.greenhouse.io/v1/schools>)                                                                           |
| **V3 route**         | GET <[https://harvest.greenhouse.io/v3/custom\_field\_options?field\_key=school\_name>](https://harvest.greenhouse.io/v3/custom_field_options?field_key=school_name>) |
| **Comments**         | Deprecated old endpoint to reflect `candidate` schools as a custom field with multiple options                                                                        |

| Email Templates |                                                                                                                          |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/email\_templates>](https://harvest.greenhouse.io/v1/email_templates>)             |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/email\_templates>](https://harvest.greenhouse.io/v3/email_templates>)             |
| **Comments**    | `cc` → `recipients`                                                                                                      |
| \*\*\*          | \*\*\*                                                                                                                   |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/email\_templates/\{id}>](https://harvest.greenhouse.io/v1/email_templates/\{id}>) |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/email\_templates>](https://harvest.greenhouse.io/v3/email_templates>)             |
| **Comments**    | `cc` → `recipients`                                                                                                      |

| EEOC            |                                                                                                                             |
| :-------------- | :-------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/eeoc>](https://harvest.greenhouse.io/v1/eeoc>)                                       |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/eeoc>](https://harvest.greenhouse.io/v3/eeoc>)                                       |
| **Comments**    | No notable changes                                                                                                          |
| \*\*\*          | \*\*\*                                                                                                                      |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/applications/\{id}/eeoc>](https://harvest.greenhouse.io/v1/applications/\{id}/eeoc>) |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/eeoc>](https://harvest.greenhouse.io/v3/eeoc>)                                       |
| **Comments**    | No notable changes                                                                                                          |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Future User Job Permissions</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/users/%7Bid%7D/permissions/future_jobs">https://harvest.greenhouse.io/v1/users/{id}/permissions/future_jobs</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/future_job_permissions">https://harvest.greenhouse.io/v3/future_job_permissions</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/departments">https://harvest.greenhouse.io/v3/departments</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/offices">https://harvest.greenhouse.io/v3/offices</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><ul>
<li></li>
</ul>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Hiring Team</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/hiring_team">https://harvest.greenhouse.io/v1/jobs/{id}/hiring_team</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/job_hiring_managers">https://harvest.greenhouse.io/v3/job_hiring_managers</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_owners">https://harvest.greenhouse.io/v3/job_owners</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>The v3 Job Owners endpoint contains recruiters, coordinators, and sourcers.</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| Job Post Custom Locations |                                                                                                                                                 |
| :------------------------ | :---------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**           | GET <[https://harvest.greenhouse.io/v1/job\_posts/\{id}/custom\_locations>](https://harvest.greenhouse.io/v1/job_posts/\{id}/custom_locations>) |
| **V3 route**              | <[https://harvest.greenhouse.io/v3/job\_board\_custom\_locations>](https://harvest.greenhouse.io/v3/job_board_custom_locations>)                |
| **Comments**              | Job post custom location id is now in the job board custom locations                                                                            |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Job Posts</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/job_posts">https://harvest.greenhouse.io/v1/job_posts</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/job_posts">https://harvest.greenhouse.io/v3/job_posts</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_board_custom_locations">https://harvest.greenhouse.io/v3/job_board_custom_locations</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_post_locations">https://harvest.greenhouse.io/v3/job_post_locations</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Job post custom location id is now in the job board custom locations  </p>
<p>Job posts can now have multiple locations</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/job_posts/%7Bid%7D">https://harvest.greenhouse.io/v1/job_posts/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/job_posts">https://harvest.greenhouse.io/v3/job_posts</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_board_custom_locations">https://harvest.greenhouse.io/v3/job_board_custom_locations</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_post_locations">https://harvest.greenhouse.io/v3/job_post_locations</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Job post custom location id is now in the job board custom locations  </p>
<p>Job posts can now have multiple locations</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/job_posts">https://harvest.greenhouse.io/v1/jobs/{id}/job_posts</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/job_posts">https://harvest.greenhouse.io/v3/job_posts</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_board_custom_locations">https://harvest.greenhouse.io/v3/job_board_custom_locations</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_post_locations">https://harvest.greenhouse.io/v3/job_post_locations</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Job post custom location id is now in the job board custom locations  </p>
<p>Job posts can now have multiple locations</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/job_post">https://harvest.greenhouse.io/v1/jobs/{id}/job_post</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/job_posts">https://harvest.greenhouse.io/v3/job_posts</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_board_custom_locations">https://harvest.greenhouse.io/v3/job_board_custom_locations</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_post_locations">https://harvest.greenhouse.io/v3/job_post_locations</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Job post custom location id is now in the job board custom locations  </p>
<p>Job posts can now have multiple locations</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Jobs</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs">https://harvest.greenhouse.io/v1/jobs</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/jobs">https://harvest.greenhouse.io/v3/jobs</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_hiring_managers">https://harvest.greenhouse.io/v3/job_hiring_managers</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_owners">https://harvest.greenhouse.io/v3/job_owners</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/close_reasons">https://harvest.greenhouse.io/v3/close_reasons</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>departments []</code> → <code>department_id</code>  </p>
<p><code>offices []</code> → <code>office_ids []</code>  </p>
<p><code>openings.status</code> → <code>openings.open</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D">https://harvest.greenhouse.io/v1/jobs/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/jobs">https://harvest.greenhouse.io/v3/jobs</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_hiring_managers">https://harvest.greenhouse.io/v3/job_hiring_managers</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_owners">https://harvest.greenhouse.io/v3/job_owners</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/close_reasons">https://harvest.greenhouse.io/v3/close_reasons</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>departments []</code> → <code>department_id</code>  </p>
<p><code>offices []</code> → <code>office_ids []</code>  </p>
<p><code>openings.status</code> → <code>openings.open</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Job Stages          </th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/job_stages">https://harvest.greenhouse.io/v1/job_stages</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/job_interview_stages">https://harvest.greenhouse.io/v3/job_interview_stages</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_interviews">https://harvest.greenhouse.io/v3/job_interviews</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/interview_kits">https://harvest.greenhouse.io/v3/interview_kits</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/scorecard_questions">https://harvest.greenhouse.io/v3/scorecard_questions</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/default_interviewers">https://harvest.greenhouse.io/v3/default_interviewers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>priority</code> → <code>sort_order</code>  </p>
<p><code>schedulable = true</code> → <code>job_interviews.scheduling_type = &quot;NEEDS_SCHEDULING&quot;</code>  </p>
<p><code>interview_kit.content</code> → <code>interviewer_kit.exercises</code>  </p>
<p><code>interview_kit.questions []</code> → <code>scorecard_questions</code>, with <code>interview_kit_id</code> as parent</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/stages">https://harvest.greenhouse.io/v1/jobs/{id}/stages</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/job_interview_stages">https://harvest.greenhouse.io/v3/job_interview_stages</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_interviews">https://harvest.greenhouse.io/v3/job_interviews</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/interview_kits">https://harvest.greenhouse.io/v3/interview_kits</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/scorecard_questions">https://harvest.greenhouse.io/v3/scorecard_questions</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/default_interviewers">https://harvest.greenhouse.io/v3/default_interviewers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>priority</code> → <code>sort_order</code>  </p>
<p><code>schedulable = true</code> → <code>job_interviews.scheduling_type = &quot;NEEDS_SCHEDULING&quot;</code>  </p>
<p><code>interview_kit.content</code> → <code>interviewer_kit.exercises</code>  </p>
<p><code>interview_kit.questions []</code> → <code>scorecard_questions</code>, with <code>interview_kit_id</code> as parent</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/job_stages/%7Bid%7D">https://harvest.greenhouse.io/v1/job_stages/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/job_interview_stages">https://harvest.greenhouse.io/v3/job_interview_stages</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/job_interviews">https://harvest.greenhouse.io/v3/job_interviews</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/interview_kits">https://harvest.greenhouse.io/v3/interview_kits</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/scorecard_questions">https://harvest.greenhouse.io/v3/scorecard_questions</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/default_interviewers">https://harvest.greenhouse.io/v3/default_interviewers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>priority</code> → <code>sort_order</code>  </p>
<p><code>schedulable = true</code> → <code>job_interviews.scheduling_type = &quot;NEEDS_SCHEDULING&quot;</code>  </p>
<p><code>interview_kit.content</code> → <code>interviewer_kit.exercises</code>  </p>
<p><code>interview_kit.questions []</code> → <code>scorecard_questions</code>, with <code>interview_kit_id</code> as parent</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Offers</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/offers">https://harvest.greenhouse.io/v1/offers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/offers">https://harvest.greenhouse.io/v3/offers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>sent_at</code> → <code>sent_on</code>  </p>
<p><code>starts_at</code> → <code>starts_on</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/applications/%7Bapplication_id%7D/offers">https://harvest.greenhouse.io/v1/applications/{application_id}/offers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/offers">https://harvest.greenhouse.io/v3/offers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>sent_at</code> → <code>sent_on</code>  </p>
<p><code>starts_at</code> → <code>starts_on</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/applications/%7Bapplication_id%7D/offers/current_offer">https://harvest.greenhouse.io/v1/applications/{application_id}/offers/current_offer</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/offers">https://harvest.greenhouse.io/v3/offers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Please use the <code>current_only</code> boolean in our query filters.  </p>
<p><code>sent_at</code> → <code>sent_on</code>  </p>
<p><code>starts_at</code> → <code>starts_on</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/offers/%7Bid%7D">https://harvest.greenhouse.io/v1/offers/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/offers">https://harvest.greenhouse.io/v3/offers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>sent_at</code> → <code>sent_on</code>  </p>
<p><code>starts_at</code> → <code>starts_on</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Offices</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/offices">https://harvest.greenhouse.io/v1/offices</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/offices">https://harvest.greenhouse.io/v3/offices</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>We no longer permit rendering as a tree  </p>
<p>Deprecated <code>child_ids</code>  </p>
<p><code>primary_contact_user_id</code> → <code>primary_in_house_contact_id</code>  </p>
<p><code>location</code> is now flat, as opposed to the pattern in v1 offices endpoint</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/offices/%7Bid%7D">https://harvest.greenhouse.io/v1/offices/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/offices">https://harvest.greenhouse.io/v3/offices</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>We no longer permit rendering as a tree  </p>
<p>Deprecated <code>child_ids</code>  </p>
<p><code>primary_contact_user_id</code> → <code>primary_in_house_contact_id</code>  </p>
<p><code>location</code> is now flat, as opposed to the pattern in v1 offices endpoint</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Openings</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bjob_id%7D/openings">https://harvest.greenhouse.io/v1/jobs/{job_id}/openings</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/close_reasons">https://harvest.greenhouse.io/v3/close_reasons</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>status</code> → <code>open</code> (enum → boolean)  </p>
<p><code>priority</code> → <code>sort_order</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/jobs/%7Bjob_id%7D/openings/%7Bid%7D">https://harvest.greenhouse.io/v1/jobs/{job_id}/openings/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/openings">https://harvest.greenhouse.io/v3/openings</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/close_reasons">https://harvest.greenhouse.io/v3/close_reasons</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>status</code> → <code>open</code> (enum → boolean)  </p>
<p><code>priority</code> → <code>sort_order</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Prospect Pools</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/prospect_pools">https://harvest.greenhouse.io/v1/prospect_pools</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/prospect_pools">https://harvest.greenhouse.io/v3/prospect_pools</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/prospect_pool_stages">https://harvest.greenhouse.io/v3/prospect_pool_stages</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><ul>
<li></li>
</ul>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/prospect_pools/%7Bid%7D">https://harvest.greenhouse.io/v1/prospect_pools/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/prospect_pools">https://harvest.greenhouse.io/v3/prospect_pools</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/prospect_pool_stages">https://harvest.greenhouse.io/v3/prospect_pool_stages</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><ul>
<li></li>
</ul>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| Rejection Reasons |                                                                                                                  |
| :---------------- | :--------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**   | GET <[https://harvest.greenhouse.io/v1/rejection\_reasons>](https://harvest.greenhouse.io/v1/rejection_reasons>) |
| **V3 route**      | <[https://harvest.greenhouse.io/v3/rejection\_reasons>](https://harvest.greenhouse.io/v3/rejection_reasons>)     |
| **Comments**      | No notable changes                                                                                               |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Scheduled Interviews</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/scheduled_interviews">https://harvest.greenhouse.io/v1/scheduled_interviews</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/interviews">https://harvest.greenhouse.io/v3/interviews</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/interviewers">https://harvest.greenhouse.io/v3/interviewers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>organizer</code> → <code>organizer_id</code>  </p>
<p><code>start.date_time</code> → <code>starts_at</code> or <code>all_day_start_on</code>  </p>
<p><code>end.date_time</code> → <code>ends_at</code> or <code>all_day_end_on</code>  </p>
<p>We have also introduced <code>all_day_start_on</code> and <code>all_day_end_on</code> for interviews that are scheduled without specified times of the day.</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/applications/%7Bid%7D/scheduled_interviews">https://harvest.greenhouse.io/v1/applications/{id}/scheduled_interviews</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/interviews">https://harvest.greenhouse.io/v3/interviews</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/interviewers">https://harvest.greenhouse.io/v3/interviewers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>organizer</code> → <code>organizer_id</code>  </p>
<p><code>start.date_time</code> → <code>starts_at</code> or <code>all_day_start_on</code>  </p>
<p><code>end.date_time</code> → <code>ends_at</code> or <code>all_day_end_on</code>  </p>
<p>We have also introduced <code>all_day_start_on</code> and <code>all_day_end_on</code> for interviews that are scheduled without specified times of the day.</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/scheduled_interviews/%7Bid%7D">https://harvest.greenhouse.io/v1/scheduled_interviews/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/interviews">https://harvest.greenhouse.io/v3/interviews</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/interviewers">https://harvest.greenhouse.io/v3/interviewers</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>organizer</code> → <code>organizer_id</code>  </p>
<p><code>start.date_time</code> → <code>starts_at</code> or <code>all_day_start_on</code>  </p>
<p><code>end.date_time</code> → <code>ends_at</code> or <code>all_day_end_on</code>  </p>
<p>We have also introduced <code>all_day_start_on</code> and <code>all_day_end_on</code> for interviews that are scheduled without specified times of the day.</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Scorecards</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/scorecards">https://harvest.greenhouse.io/v1/scorecards</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/scorecards">https://harvest.greenhouse.io/v3/scorecards</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_interviews">https://harvest.greenhouse.io/v3/job_interviews</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_interview_stages">https://harvest.greenhouse.io/v3/job_interview_stages</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/interviewers">https://harvest.greenhouse.io/v3/interviewers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_candidate_attributes">https://harvest.greenhouse.io/v3/scorecard_candidate_attributes</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_questions">https://harvest.greenhouse.io/v3/scorecard_questions</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_answers">https://harvest.greenhouse.io/v3/scorecard_question_answers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_options">https://harvest.greenhouse.io/v3/scorecard_question_options</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_answer_options">https://harvest.greenhouse.io/v3/scorecard_question_answer_options</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>candidate_id</code> removed, will need to retrieve via <code>application</code>  </p>
<p><code>submitted_by</code> → <code>submtter_id</code>  </p>
<p><code>overall_recommendation</code> → <code>candidate_rating</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/applications/%7Bid%7D/scorecards">https://harvest.greenhouse.io/v1/applications/{id}/scorecards</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/scorecards">https://harvest.greenhouse.io/v3/scorecards</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_stages">https://harvest.greenhouse.io/v3/job_stages</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_interview_steps">https://harvest.greenhouse.io/v3/job_interview_steps</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/interviewers">https://harvest.greenhouse.io/v3/interviewers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_candidate_attributes">https://harvest.greenhouse.io/v3/scorecard_candidate_attributes</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_questions">https://harvest.greenhouse.io/v3/scorecard_questions</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_answers">https://harvest.greenhouse.io/v3/scorecard_question_answers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_options">https://harvest.greenhouse.io/v3/scorecard_question_options</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_answer_options">https://harvest.greenhouse.io/v3/scorecard_question_answer_options</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>candidate_id</code> removed, will need to retrieve via <code>application</code>  </p>
<p><code>submitted_by</code> → <code>submtter_id</code>  </p>
<p><code>overall_recommendation</code> → <code>candidate_rating</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/scorecards/%7Bid%7D">https://harvest.greenhouse.io/v1/scorecards/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/scorecards">https://harvest.greenhouse.io/v3/scorecards</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_stages">https://harvest.greenhouse.io/v3/job_stages</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/job_interview_steps">https://harvest.greenhouse.io/v3/job_interview_steps</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/interviewers">https://harvest.greenhouse.io/v3/interviewers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_candidate_attributes">https://harvest.greenhouse.io/v3/scorecard_candidate_attributes</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_questions">https://harvest.greenhouse.io/v3/scorecard_questions</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_answers">https://harvest.greenhouse.io/v3/scorecard_question_answers</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_options">https://harvest.greenhouse.io/v3/scorecard_question_options</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/scorecard_question_answer_options">https://harvest.greenhouse.io/v3/scorecard_question_answer_options</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>candidate_id</code> removed, will need to retrieve via <code>application</code>  </p>
<p><code>submitted_by</code> → <code>submtter_id</code>  </p>
<p><code>overall_recommendation</code> → <code>candidate_rating</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| Sources         |                                                                                             |
| :-------------- | :------------------------------------------------------------------------------------------ |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/sources>](https://harvest.greenhouse.io/v1/sources>) |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/sources>](https://harvest.greenhouse.io/v3/sources>) |
| **Comments**    | No notable changes                                                                          |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Tracking Links</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/tracking_links/%7Btoken%7D">https://harvest.greenhouse.io/v1/tracking_links/{token}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v3/tracking_links">https://harvest.greenhouse.io/v3/tracking_links</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/sources">https://harvest.greenhouse.io/v3/sources</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p>GET <a href="https://harvest.greenhouse.io/v3/referrers">https://harvest.greenhouse.io/v3/referrers</a>  </p>
<p>GET <a href="https://boards-api.greenhouse.io/v1/boards/%7Bboard_token%7D">https://boards-api.greenhouse.io/v1/boards/{board_token}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>job_board</code> → <code>job_board_id</code>  </p>
<p><code>source</code> → <code>source_id</code>  </p>
<p><code>credited_to</code> → <code>referrer_id</code>  </p>
<p>Job board data is publicly available, there is no authentication required for job board endpoints.</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| User Job Permissions |                                                                                                                                       |
| :------------------- | :------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route**      | GET <[https://harvest.greenhouse.io/v1/users/\{id}/permissions/jobs>](https://harvest.greenhouse.io/v1/users/\{id}/permissions/jobs>) |
| **V3 route**         | <[https://harvest.greenhouse.io/v3/user\_job\_permissions>](https://harvest.greenhouse.io/v3/user_job_permissions>)                   |
| **Comments**         | `user_role_id` → `role_id`                                                                                                            |

| User Roles      |                                                                                                    |
| :-------------- | :------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | GET <[https://harvest.greenhouse.io/v1/user\_roles>](https://harvest.greenhouse.io/v1/user_roles>) |
| **V3 route**    | GET <[https://harvest.greenhouse.io/v3/user\_roles>](https://harvest.greenhouse.io/v3/user_roles>) |
| **Comments**    | `type` → `role_type`                                                                               |

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Users</th>
  <th style="border: 1px solid #ddd; padding: 8px;"></th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/users">https://harvest.greenhouse.io/v1/users</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/user_emails">https://harvest.greenhouse.io/v3/user_emails</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/departments">https://harvest.greenhouse.io/v3/departments</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/offices">https://harvest.greenhouse.io/v3/offices</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>disabled</code> → <code>deactivated</code><br><code>primary_email_address</code> → <code>primary_email</code></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><hr>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>GET <a href="https://harvest.greenhouse.io/v1/users/%7Bid%7D">https://harvest.greenhouse.io/v1/users/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><a href="https://harvest.greenhouse.io/v3/users">https://harvest.greenhouse.io/v3/users</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/user_emails">https://harvest.greenhouse.io/v3/user_emails</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/departments">https://harvest.greenhouse.io/v3/departments</a>  </p>
<p><a href="https://harvest.greenhouse.io/v3/offices">https://harvest.greenhouse.io/v3/offices</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>disabled</code> → <code>deactivated</code></p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

| \[Resource]     |    |
| :-------------- | :- |
| **V1/V2 route** |    |
| **V3 route**    |    |
| **Comments**    |    |