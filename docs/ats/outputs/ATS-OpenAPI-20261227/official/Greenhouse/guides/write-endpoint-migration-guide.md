---
updatedAt: 2026-04-06T18:35:36.000Z
agentTools:
  projectIndex: https://harvestdocs.greenhouse.io/llms.txt
---

# WRITE Endpoint Migration Guide

This guide includes updated write endpoints, recommendations for custom integrations, and a clear mapping of v1/v2 resources to their v3 equivalents. It’s designed to help you transition endpoints smoothly and efficiently.

Each table in this article is organized alphabetically and maps specific resources to their v1/v2 routes, the corresponding v3 equivalent, and any additional comments or considerations for those endpoints.

It is recommended to read through the READ Endpoint Migration to gather all the aliasing changes which may impact some of the attributes in the Harvest v3 WRITE endpoints.

## Recommendations for custom integrations

We encourage users of custom integrations to adopt the **Client Credentials Flow** to familiarize themselves with the new authentication process in Harvest V3.

**Note:** The Client Credentials Flow is not available for Greenhouse partners. Partners must use the Authorization Code Grant Type.

### Applications

| Applications    | V1 - DELETE: Delete Applications                                                                                     |
| :-------------- | :------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/applications/\{id}>](https://harvest.greenhouse.io/v1/applications/\{id}>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/applications/\{id}>](https://harvest.greenhouse.io/v3/applications/\{id}>) |
| **Comments**    |                                                                                                                      |

<br />

| Applications    | V1 - POST: Add Application to Candidate / Prospect                                                                                       |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/candidates/\{id}/applications>](https://harvest.greenhouse.io/v1/candidates/\{id}/applications>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applications>](https://harvest.greenhouse.io/v3/applications>)                                   |
| **Comments**    |                                                                                                                                          |

<br />

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Applications</th>
  <th style="border: 1px solid #ddd; padding: 8px;">V1 - PATCH: Update Application</th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>PATCH <a href="https://harvest.greenhouse.io/v1/applications/%7Bid%7D">https://harvest.greenhouse.io/v1/applications/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>PATCH <a href="https://harvest.greenhouse.io/v3/applications/%7Bid%7D">https://harvest.greenhouse.io/v3/applications/{id}</a><br>PATCH <a href="https://harvest.greenhouse.io/v3/rejection_details/%7Bid%7D">https://harvest.greenhouse.io/v3/rejection_details/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Notes: Rejection details in Harvest v3 are updated in their own resource.</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<br />

| Applications    | V1 - POST: Advance Application                                                                                                     |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/applications/\{id}/advance>](https://harvest.greenhouse.io/v1/applications/\{id}/advance>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applications/\{id}/move>](https://harvest.greenhouse.io/v3/applications/\{id}/move>)       |
| **Comments**    | Leave `to_stage_id`and `to_job_id` blank if wanting to advance the application.                                                    |

<br />

| Applications    | V1 - POST: Move Application (Different Job)                                                                                                          |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/applications/\{id}/transfer\_to\_job>](https://harvest.greenhouse.io/v1/applications/\{id}/transfer_to_job>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applications/\{id}/move>](https://harvest.greenhouse.io/v3/applications/\{id}/move>)                         |
| **Comments**    | Add `to_stage_id` and `to_job_id` if wanting to move the application to a different job.                                                             |

<br />

| Applications    | V1 - POST: Move Application (Same Job)                                                                                       |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/applications/\{id}/move>](https://harvest.greenhouse.io/v1/applications/\{id}/move>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applications/\{id}/move>](https://harvest.greenhouse.io/v3/applications/\{id}/move>) |
| **Comments**    | Add `to_stage_id` if wanting to move the application to a different stage within the same job.                               |

<br />

| Applications    | V1 - PATCH: Convert Prospect To Candidate                                                                                                                      |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/applications/\{id}/convert\_prospect>](https://harvest.greenhouse.io/v1/applications/\{id}/convert_prospect>)         |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applications/\{id}/convert\_to\_candidate>](https://harvest.greenhouse.io/v3/applications/\{id}/convert_to_candidate>) |
| **Comments**    | If the `to_job_interview_stage_id` is omitted, we will defer to the initial stage.                                                                             |

<br />

| Applications    | V1 - POST: Add Attachment to Application                                                                                                   |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/applications/\{id}/attachments>](https://harvest.greenhouse.io/v1/applications/\{id}/attachments>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/attachments>](https://harvest.greenhouse.io/v3/attachments>)                                       |
| **Comments**    |                                                                                                                                            |

<br />

| Applications    | V1 - POST: Hire Application                                                                                                  |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/applications/\{id}/hire>](https://harvest.greenhouse.io/v1/applications/\{id}/hire>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applications/\{id}/hire>](https://harvest.greenhouse.io/v3/applications/\{id}/hire>) |
| **Comments**    |                                                                                                                              |

<br />

| Applications    | V1 - POST: Reject Application                                                                                                               |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/applications/\{id}/reject>](https://harvest.greenhouse.io/v1/applications/\{id}/reject>)            |
| **V3 route**    | POST <[https://harvestdocs.greenhouse.io/reference/get\_v3-applications>](https://harvestdocs.greenhouse.io/reference/get_v3-applications>) |
| **Comments**    |                                                                                                                                             |

<br />

| Applications    | V1 - PATCH: Update Rejection Reason                                                                                               |
| :-------------- | :-------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/applications/\{id}/reject>](https://harvest.greenhouse.io/v1/applications/\{id}/reject>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/rejection\_details/\{id}>](https://harvest.greenhouse.io/v3/rejection_details/\{id}>)    |
| **Comments**    |                                                                                                                                   |

<br />

| Applications    | V1 - POST: Unreject Application                                                                                                      |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/applications/\{id}/unreject>](https://harvest.greenhouse.io/v1/applications/\{id}/unreject>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applications/\{id}/unreject>](https://harvest.greenhouse.io/v3/applications/\{id}/unreject>) |
| **Comments**    |                                                                                                                                      |

### Approvals

| Approvals       | V1 - POST: Request Approvals                                                                                                                                 |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/approval\_flows/\{id}/request\_approvals>](https://harvest.greenhouse.io/v1/approval_flows/\{id}/request_approvals>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/approval\_flows/\{id}/request\_approvals>](https://harvest.greenhouse.io/v3/approval_flows/\{id}/request_approvals>) |
| **Comments**    |                                                                                                                                                              |

<br />

| Approvals       | V1 - PUT: Replace an approver in an approver group                                                                                                                                            |
| :-------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PUT <[https://harvest.greenhouse.io/v1/approver\_groups/\{approver\_group\_id}/replace\_approvers>](https://harvest.greenhouse.io/v1/approver_groups/\{approver_group_id}/replace_approvers>) |
| **V3 route**    | PUT <[https://harvest.greenhouse.io/v3/approver\_groups/\{id}/replace\_approver>](https://harvest.greenhouse.io/v3/approver_groups/\{id}/replace_approver>)                                   |
| **Comments**    |                                                                                                                                                                                               |

<br />

| Approvals       | V1 - PUT: Create or replace an approval flow                                                                                              |
| :-------------- | :---------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PUT <[https://harvest.greenhouse.io/v1/jobs/\{job\_id}/approval\_flows>](https://harvest.greenhouse.io/v1/jobs/\{job_id}/approval_flows>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/approval\_flows>](https://harvest.greenhouse.io/v3/approval_flows>)                               |
| **Comments**    |                                                                                                                                           |

<br />

### Candidates

| Candidates      | V1 - DELETE: Delete Candidate                                                                                    |
| :-------------- | :--------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/candidates/\{id}>](https://harvest.greenhouse.io/v1/candidates/\{id}>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/candidates/\{id}>](https://harvest.greenhouse.io/v3/candidates/\{id}>) |
| **Comments**    |                                                                                                                  |

<br />

| Candidates      | V1 - PATCH: Edit Candidate                                                                                             |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/candidates/\{id}>](https://harvest.greenhouse.io/v1/candidates/\{id}>)        |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/candidates/\{id}>](https://harvest.greenhouse.io/v3/candidates/\{id}>)        |
| **Comments**    | Recruiter and Coordinator information has been removed from the Candidate object and is now on the Application object. |

<br />

| Candidates      | V1 - POST: Add Attachment                                                                                                              |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/candidates/\{id}/attachments>](https://harvest.greenhouse.io/v1/candidates/\{id}/attachments>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/attachments>](https://harvest.greenhouse.io/v3/attachments>)                                   |
| **Comments**    | Attachments should be attached to applications, instead of candidates, which can be done through the new endpoint.                     |

<br />

| Candidates      | V1 - POST: Add Candidate                                                                           |
| :-------------- | :------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/candidates>](https://harvest.greenhouse.io/v1/candidates>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/candidates>](https://harvest.greenhouse.io/v3/candidates>) |
| **Comments**    | The v3 endpoint is also used to create Prospects which is done in the nested application object.   |

<br />

| Candidates      | V1 - POST: Add Note                                                                                                                                     |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/candidates/\{id}/activity\_feed/notes>](https://harvest.greenhouse.io/v1/candidates/\{id}/activity_feed/notes>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/notes>](https://harvest.greenhouse.io/v3/notes>)                                                                |
| **Comments**    | The v3 endpoint has merged both Add Note and Add E-mail Note into the same endpoint and differentiates the two with the `note_type` attribute.          |

<br />

| Candidates      | V1 - POST: Add E-mail Note                                                                                                                                |
| :-------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/candidates/\{id}/activity\_feed/emails>](https://harvest.greenhouse.io/v1/candidates/\{id}/activity_feed/emails>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/notes>](https://harvest.greenhouse.io/v3/notes>)                                                                  |
| **Comments**    | The v3 endpoint has merged both Add Note and Add E-mail Note into the same endpoint and differentiates the two with the `note_type` attribute.            |

<br />

| Candidates      | V1 - POST: Add Education                                                                                                                                                                     |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/candidates/\{id}/educations>](https://harvest.greenhouse.io/v1/candidates/\{id}/educations>)                                                         |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/candidate\_educations>](https://harvest.greenhouse.io/v3/candidate_educations>)                                                                      |
| **Comments**    | Candidate education is created and deleted in its own endpoint in Harvest v3. The `custom_field_option_id` is now retrieved from candidate custom fields, as opposed to their own endpoints. |

<br />

| Candidates      | V1 - DELETE: Remove Education From Candidate                                                                                                                                                 |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/candidates/\{candidate\_id}/educations/\{education\_id}>](https://harvest.greenhouse.io/v1/candidates/\{candidate_id}/educations/\{education_id}>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/candidate\_educations/\{id}>](https://harvest.greenhouse.io/v3/candidate_educations/\{id}>)                                                        |
| **Comments**    |                                                                                                                                                                                              |

<br />

| Candidates      | V1 - POST: Add Employment                                                                                                              |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/candidates/\{id}/employments>](https://harvest.greenhouse.io/v1/candidates/\{id}/employments>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/candidate\_employments>](https://harvest.greenhouse.io/v3/candidate_employments>)              |
| **Comments**    |                                                                                                                                        |

<br />

| Candidates      | V1 - DELETE: Remove Employment From Candidate                                                                                                                                                    |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/candidates/\{candidate\_id}/employments/\{employment\_id}>](https://harvest.greenhouse.io/v1/candidates/\{candidate_id}/employments/\{employment_id}>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/candidate\_employments/\{id}>](https://harvest.greenhouse.io/v3/candidate_employments/\{id}>)                                                          |
| **Comments**    |                                                                                                                                                                                                  |

<br />

| Candidates      | V1 - POST: Add Prospect                                                                            |
| :-------------- | :------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/prospect>](https://harvest.greenhouse.io/v1/prospect>)     |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/candidates>](https://harvest.greenhouse.io/v3/candidates>) |
| **Comments**    | The v3 endpoint is also used to create Candidates which is done in the nested application object.  |

<br />

| Candidates      | V1 - PUT: Anonymize Candidate                                                                                                                                                  |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PUT <[https://harvest.greenhouse.io/v1/candidates/\{id}/anonymize?fields=\{field\_names}>](https://harvest.greenhouse.io/v1/candidates/\{id}/anonymize?fields=\{field_names}>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/candidates/\{id}/anonymize>](https://harvest.greenhouse.io/v3/candidates/\{id}/anonymize>)                                            |
| **Comments**    |                                                                                                                                                                                |

<br />

| Candidates      | V1 - PUT: Merge Candidates                                                                                                 |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PUT <[https://harvest.greenhouse.io/v1/candidates/merge>](https://harvest.greenhouse.io/v1/candidates/merge>)              |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/candidates/\{id}/merge>](https://harvest.greenhouse.io/v3/candidates/\{id}/merge>) |
| **Comments**    |                                                                                                                            |

### Custom Fields

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Custom Fields</th>
  <th style="border: 1px solid #ddd; padding: 8px;">V1 - POST: Create Custom Field</th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>POST <a href="https://harvest.greenhouse.io/v1/custom_fields">https://harvest.greenhouse.io/v1/custom_fields</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>POST <a href="https://harvest.greenhouse.io/v3/custom_fields">https://harvest.greenhouse.io/v3/custom_fields</a><br>POST <a href="https://harvest.greenhouse.io/v3/custom_field_departments">https://harvest.greenhouse.io/v3/custom_field_departments</a><br>POST <a href="https://harvest.greenhouse.io/v3/custom_field_offices">https://harvest.greenhouse.io/v3/custom_field_offices</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Harvest v3 has separated departments and offices from custom fields.</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<br />

| Custom Fields   | V1 - PATCH: Update Custom Field                                                                                          |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/custom\_fields/\{id}>](https://harvest.greenhouse.io/v1/custom_fields/\{id}>)   |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/custom\_fields/\{id}>](https://harvest.greenhouse.io/v3/custom_fields/\{id}>)   |
| **Comments**    | The v1 endpoint for Update Custom Field had limited body parameters accessible. In v3, you can modify additional fields. |

<br />

| Custom Fields   | V1 - DELETE: Delete Custom Field                                                                                        |
| :-------------- | :---------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/custom\_fields/\{id}>](https://harvest.greenhouse.io/v1/custom_fields/\{id}>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/custom\_fields/\{id}>](https://harvest.greenhouse.io/v3/custom_fields/\{id}>) |
| **Comments**    |                                                                                                                         |

<br />

| Custom Fields   | V1 - POST: Create Custom Field Options                                                                                                                          |
| :-------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/custom\_field/\{id}/custom\_field\_options>](https://harvest.greenhouse.io/v1/custom_field/\{id}/custom_field_options>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/custom\_field\_options>](https://harvest.greenhouse.io/v3/custom_field_options>)                                        |
| **Comments**    | This endpoint creates custom field options individually. There is a separate bulk endpoint to handle asynchronous bulk creation.                                |

<br />

| Custom Fields   | V1 - PATCH: Update Custom Field Options                                                                                                                          |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/custom\_field/\{id}/custom\_field\_options>](https://harvest.greenhouse.io/v1/custom_field/\{id}/custom_field_options>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/custom\_field\_options/\{id}>](https://harvest.greenhouse.io/v3/custom_field_options/\{id}>)                            |
| **Comments**    | This endpoint updates custom field options individually. There is a separate bulk endpoint to handle asynchronous bulk updates.                                  |

<br />

| Custom Fields   | V1 - DELETE: Remove Custom Field Options                                                                                                                          |
| :-------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/custom\_field/\{id}/custom\_field\_options>](https://harvest.greenhouse.io/v1/custom_field/\{id}/custom_field_options>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/custom\_field\_options/\{id}>](https://harvest.greenhouse.io/v3/custom_field_options/\{id}>)                            |
| **Comments**    | This endpoint permanently deletes custom field options individually. There is a separate bulk endpoint to handle asynchronous bulk deletes.                       |

### Departments

| Departments     | V1 - PATCH: Edit Department                                                                                       |
| :-------------- | :---------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/departments/\{id}>](https://harvest.greenhouse.io/v1/departments/\{id}>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/departments/\{id}>](https://harvest.greenhouse.io/v3/departments/\{id}>) |
| **Comments**    |                                                                                                                   |

<br />

| Departments     | V1 - POST: Add Department                                                                            |
| :-------------- | :--------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/departments>](https://harvest.greenhouse.io/v1/departments>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/departments>](https://harvest.greenhouse.io/v3/departments>) |
| **Comments**    |                                                                                                      |

### Job Openings

| Job Openings    | V2 - DELETE: Destroy Openings                                                                                                   |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v2/jobs/\{job\_id}/openings>](https://harvest.greenhouse.io/v2/jobs/\{job_id}/openings>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/openings/\{id}>](https://harvest.greenhouse.io/v3/openings/\{id}>)                    |
| **Comments**    | This endpoint permanently deletes openings individually. There is a separate bulk endpoint to handle asynchronous bulk deletes. |

<br />

| Job Openings    | V1 - PATCH: Edit Openings                                                                                                                  |
| :-------------- | :----------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/jobs/\{job\_id}/openings/\{id}>](https://harvest.greenhouse.io/v1/jobs/\{job_id}/openings/\{id}>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/openings/\{id}>](https://harvest.greenhouse.io/v3/openings/\{id}>)                                |
| **Comments**    |                                                                                                                                            |

<br />

| Job Openings    | V1 - POST: Create New Openings                                                                                                |
| :-------------- | :---------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/jobs/\{job\_id}/openings>](https://harvest.greenhouse.io/v1/jobs/\{job_id}/openings>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/openings>](https://harvest.greenhouse.io/v3/openings>)                                |
| **Comments**    | This endpoint creates openings individually. There is a separate bulk endpoint to handle asynchronous bulk creates.           |

### Job Posts

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Job Posts</th>
  <th style="border: 1px solid #ddd; padding: 8px;">V1 - PATCH: Update Job Post</th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>PATCH <a href="https://harvest.greenhouse.io/v2/job_posts/%7Bid%7D">https://harvest.greenhouse.io/v2/job_posts/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>PATCH <a href="https://harvest.greenhouse.io/v3/job_posts/%7Bid%7D">https://harvest.greenhouse.io/v3/job_posts/{id}</a><br>POST <a href="https://harvest.greenhouse.io/v3/job_post_locations">https://harvest.greenhouse.io/v3/job_post_locations</a><br>DELETE <a href="https://harvest.greenhouse.io/v3/job_post_locations/%7Bid%7D">https://harvest.greenhouse.io/v3/job_post_locations/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Job post locations are modified via their own Harvest v3 endpoint.</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<br />

| Job Posts       | V1 - PATCH: Update Job Post Status                                                                                                                              |
| :-------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v2/job\_posts/\{id}/status>](https://harvest.greenhouse.io/v2/job_posts/\{id}/status>)                                    |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/job\_posts/\{id}>](https://harvest.greenhouse.io/v3/job_posts/\{id}>)                                                  |
| **Comments**    | The v2 endpoints for job post have been combined back to a singular endpoint and the service will accept/reject the action based off of the user’s permissions. |

### Jobs

| Jobs            | V1 - PATCH: Update Job                                                                              |
| :-------------- | :-------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/jobs/\{id}>](https://harvest.greenhouse.io/v1/jobs/\{id}>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/jobs/\{id}>](https://harvest.greenhouse.io/v3/jobs/\{id}>) |
| **Comments**    |                                                                                                     |

<br />

| Jobs            | V1 - POST: Create Job                                                                  |
| :-------------- | :------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/jobs>](https://harvest.greenhouse.io/v1/jobs>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/jobs>](https://harvest.greenhouse.io/v3/jobs>) |
| **Comments**    |                                                                                        |

<br />

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Jobs</th>
  <th style="border: 1px solid #ddd; padding: 8px;">V1 - PUT: Replace Hiring Team</th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>PUT <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/hiring_team">https://harvest.greenhouse.io/v1/jobs/{id}/hiring_team</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>POST <a href="https://harvest.greenhouse.io/v3/job_hiring_managers">https://harvest.greenhouse.io/v3/job_hiring_managers</a><br>DELETE <a href="https://harvest.greenhouse.io/v3/job_hiring_managers/%7Bid%7D">https://harvest.greenhouse.io/v3/job_hiring_managers/{id}</a><br>POST <a href="https://harvest.greenhouse.io/v3/job_owners">https://harvest.greenhouse.io/v3/job_owners</a><br>DELETE <a href="https://harvest.greenhouse.io/v3/job_owners/%7Bid%7D">https://harvest.greenhouse.io/v3/job_owners/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>We modified the combined functionality to pursue individual creates and deletes instead of overwriting.</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<br />

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Jobs</th>
  <th style="border: 1px solid #ddd; padding: 8px;">V1 - POST: Add Hiring Team Members</th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>POST <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/hiring_team">https://harvest.greenhouse.io/v1/jobs/{id}/hiring_team</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>POST <a href="https://harvest.greenhouse.io/v3/job_hiring_managers">https://harvest.greenhouse.io/v3/job_hiring_managers</a><br>POST <a href="https://harvest.greenhouse.io/v3/job_owners">https://harvest.greenhouse.io/v3/job_owners</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"></td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

<br />

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">Jobs</th>
  <th style="border: 1px solid #ddd; padding: 8px;">V1 - DELETE: Remove Hiring Team Member</th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V1/V2 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>DELETE <a href="https://harvest.greenhouse.io/v1/jobs/%7Bid%7D/hiring_team">https://harvest.greenhouse.io/v1/jobs/{id}/hiring_team</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>V3 route</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>DELETE <a href="https://harvest.greenhouse.io/v3/job_hiring_managers/%7Bid%7D">https://harvest.greenhouse.io/v3/job_hiring_managers/{id}</a><br>DELETE <a href="https://harvest.greenhouse.io/v3/job_owners/%7Bid%7D">https://harvest.greenhouse.io/v3/job_owners/{id}</a></p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><strong>Comments</strong></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"></td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

### Offers

| Offers          | V1 - PATCH: Update Current Offer                                                                                                                               |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/applications/\{id}/offers/current\_offer>](https://harvest.greenhouse.io/v1/applications/\{id}/offers/current_offer>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/offers/\{id}>](https://harvest.greenhouse.io/v3/offers/\{id}>)                                                        |
| **Comments**    |                                                                                                                                                                |

### Offices

| Offices         | V1 - PATCH: Edit Office                                                                                   |
| :-------------- | :-------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/offices/\{id}>](https://harvest.greenhouse.io/v1/offices/\{id}>) |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/offices/\{id}>](https://harvest.greenhouse.io/v3/offices/\{id}>) |
| **Comments**    |                                                                                                           |

<br />

| Offices         | V1 - POST: Add Office                                                                        |
| :-------------- | :------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/offices>](https://harvest.greenhouse.io/v1/offices>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/offices>](https://harvest.greenhouse.io/v3/offices>) |
| **Comments**    |                                                                                              |

### Scheduled Interviews

| Scheduled Interviews | V2 POST: Create Scheduled Interview                                                                                     |
| :------------------- | :---------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**      | POST <[https://harvest.greenhouse.io/v2/scheduled\_interviews>](https://harvest.greenhouse.io/v2/scheduled_interviews>) |
| **V3 route**         | POST <[https://harvest.greenhouse.io/v3/interviews>](https://harvest.greenhouse.io/v3/interviews>)                      |
| **Comments**         |                                                                                                                         |

<br />

| Scheduled Interviews | V2 PATCH: Update Scheduled Interview                                                                                                 |
| :------------------- | :----------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**      | PATCH <[https://harvest.greenhouse.io/v2/scheduled\_interviews/\{id}>](https://harvest.greenhouse.io/v2/scheduled_interviews/\{id}>) |
| **V3 route**         | PATCH <[https://harvest.greenhouse.io/v3/interviews/\{id}>](https://harvest.greenhouse.io/v3/interviews/\{id}>)                      |
| **Comments**         |                                                                                                                                      |

<br />

| Scheduled Interviews | V1 - Delete: Remove Scheduled Interview                                                                                               |
| :------------------- | :------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route**      | DELETE <[https://harvest.greenhouse.io/v1/scheduled\_interviews/\{id}>](https://harvest.greenhouse.io/v1/scheduled_interviews/\{id}>) |
| **V3 route**         | DELETE <[https://harvest.greenhouse.io/v3/interviews/\{id}>](https://harvest.greenhouse.io/v3/interviews/\{id}>)                      |
| **Comments**         |                                                                                                                                       |

### Tags

| Tags            | V1 - POST: Add New Candidate Tag                                                                            |
| :-------------- | :---------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/tags/candidate>](https://harvest.greenhouse.io/v1/tags/candidate>)  |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/candidate\_tags>](https://harvest.greenhouse.io/v3/candidate_tags>) |
| **Comments**    |                                                                                                             |

<br />

| Tags            | V1 - DELETE: Destroy a candidate tag                                                                                              |
| :-------------- | :-------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/tags/candidate/\{tag\_id}>](https://harvest.greenhouse.io/v1/tags/candidate/\{tag_id}>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/candidate\_tags/\{id}>](https://harvest.greenhouse.io/v3/candidate_tags/\{id}>)         |
| **Comments**    |                                                                                                                                   |

<br />

| Tags            | V1 - DELETE: Remove tag from candidate                                                                                                                               |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | DELETE <[https://harvest.greenhouse.io/v1/candidates/\{candidate\_id}/tags/\{tag\_id}>](https://harvest.greenhouse.io/v1/candidates/\{candidate_id}/tags/\{tag_id}>) |
| **V3 route**    | DELETE <[https://harvest.greenhouse.io/v3/applied\_candidate\_tags/\{id}>](https://harvest.greenhouse.io/v3/applied_candidate_tags/\{id}>)                           |
| **Comments**    |                                                                                                                                                                      |

<br />

| Tags            | V1 - PUT: Add a candidate tag                                                                                                                                     |
| :-------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PUT <[https://harvest.greenhouse.io/v1/candidates/\{candidate\_id}/tags/\{tag\_id}>](https://harvest.greenhouse.io/v1/candidates/\{candidate_id}/tags/\{tag_id}>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/applied\_candidate\_tags>](https://harvest.greenhouse.io/v3/applied_candidate_tags>)                                      |
| **Comments**    |                                                                                                                                                                   |

### Users

| Users           | V2 - PATCH: Edit User                                                                                 |
| :-------------- | :---------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v2/users/>](https://harvest.greenhouse.io/v2/users/>)           |
| **V3 route**    | PATCH <[https://harvest.greenhouse.io/v3/users/\{id}>](https://harvest.greenhouse.io/v3/users/\{id}>) |
| **Comments**    |                                                                                                       |

<br />

| Users           | V2 - PATCH: Disable User                                                                                                   |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v2/users/disable>](https://harvest.greenhouse.io/v2/users/disable>)                  |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/users/\{id}/deactivate>](https://harvest.greenhouse.io/v3/users/\{id}/deactivate>) |
| **Comments**    |                                                                                                                            |

<br />

| Users           | V2 - PATCH: Enable User                                                                                                |
| :-------------- | :--------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v2/users/enable>](https://harvest.greenhouse.io/v2/users/enable>)                |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/users/\{id}/activate>](https://harvest.greenhouse.io/v3/users/\{id}/activate>) |
| **Comments**    |                                                                                                                        |

<br />

| Users           | V1 - PATCH: Change user permission level                                                                                                    |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route** | PATCH <[https://harvest.greenhouse.io/v1/users/permission\_level>](https://harvest.greenhouse.io/v1/users/permission_level>)                |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/users/\{id}/revoke\_permissions>](https://harvest.greenhouse.io/v3/users/\{id}/revoke_permissions>) |
| **Comments**    |                                                                                                                                             |

<br />

| Users           | V1 - POST: Add User                                                                      |
| :-------------- | :--------------------------------------------------------------------------------------- |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/users>](https://harvest.greenhouse.io/v1/users>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/users>](https://harvest.greenhouse.io/v3/users>) |
| **Comments**    |                                                                                          |

<br />

| Users           | V1 - POST: Add E-mail Address To User                                                                                                 |
| :-------------- | :------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route** | POST <[https://harvest.greenhouse.io/v1/users/\{id}/email\_addresses>](https://harvest.greenhouse.io/v1/users/\{id}/email_addresses>) |
| **V3 route**    | POST <[https://harvest.greenhouse.io/v3/user\_emails>](https://harvest.greenhouse.io/v3/user_emails>)                                 |
| **Comments**    |                                                                                                                                       |

### User Permissions

| User Permissions | V1 - DELETE: Remove a Job Permission                                                                                                     |
| :--------------- | :--------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**  | DELETE <[https://harvest.greenhouse.io/v1/users/\{id}/permissions/jobs>](https://harvest.greenhouse.io/v1/users/\{id}/permissions/jobs>) |
| **V3 route**     | DELETE <[https://harvest.greenhouse.io/v3/user\_job\_permissions/\{id}>](https://harvest.greenhouse.io/v3/user_job_permissions/\{id}>)   |
| **Comments**     |                                                                                                                                          |

<br />

| User Permissions | V1 - PUT: Add a Job Permission                                                                                                        |
| :--------------- | :------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route**  | PUT <[https://harvest.greenhouse.io/v1/users/\{id}/permissions/jobs>](https://harvest.greenhouse.io/v1/users/\{id}/permissions/jobs>) |
| **V3 route**     | POST <[https://harvest.greenhouse.io/v3/user\_job\_permissions>](https://harvest.greenhouse.io/v3/user_job_permissions>)              |
| **Comments**     |                                                                                                                                       |

<br />

| User Permissions | V1 - DELETE: Remove a Future Job Permission                                                                                                             |
| :--------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **V1/V2 route**  | DELETE <[https://harvest.greenhouse.io/v1/users/\{id}/permissions/future\_jobs>](https://harvest.greenhouse.io/v1/users/\{id}/permissions/future_jobs>) |
| **V3 route**     | DELETE <[https://harvest.greenhouse.io/v3/future\_job\_permissions/\{id}>](https://harvest.greenhouse.io/v3/future_job_permissions/\{id}>)              |
| **Comments**     |                                                                                                                                                         |

<br />

| User Permissions | V1 - PUT: Add a Future Job Permission                                                                                                                |
| :--------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------- |
| **V1/V2 route**  | PUT <[https://harvest.greenhouse.io/v1/users/\{id}/permissions/future\_jobs>](https://harvest.greenhouse.io/v1/users/\{id}/permissions/future_jobs>) |
| **V3 route**     | POST <[https://harvest.greenhouse.io/v3/future\_job\_permissions>](https://harvest.greenhouse.io/v3/future_job_permissions>)                         |
| **Comments**     |                                                                                                                                                      |