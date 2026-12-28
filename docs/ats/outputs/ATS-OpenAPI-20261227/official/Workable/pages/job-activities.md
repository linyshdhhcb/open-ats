---
updatedAt: 2026-11-06T15:25:46.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/activities

Returns the activity stream of the given job. Requires scope `r_candidates`. Accessible with all token types.

## Results

Calling the `/jobs/:shortcode/activities` endpoint returns a JSON array of the job's activities.

| key        | description         |
| :--------- | :------------------ |
| activities | array of activities |

Each activity has the following keys:

| key         | type     | description                                                                                       |
| :---------- | :------- | :------------------------------------------------------------------------------------------------ |
| action      | `string` | The action/type of the activity. See [Action values](#action-values)                              |
| stage\_name | `string` | The stage the candidate was in when the activity was created (if applicable)                      |
| created\_at | `string` | The creation timestamp of the activity                                                            |
| candidate   | `object` | The candidate (if applicable), contains id and name                                               |
| member      | `object` | The member that created the activity (if applicable), contains id and name of the member          |
| body        | `string` | The body of the activity, available if action is `comment`, `rating`, `message` or `disqualified` |
| rating      | `object` | Contains the score of the activity, if action is `rating`                                         |

## Action values

The `action` key of each activity takes one of the values below. The job activity stream includes both candidate actions and job actions.

### Candidate actions

| Action                         | Description                                                                                                      |
| :----------------------------- | :--------------------------------------------------------------------------------------------------------------- |
| `applied`                      | The candidate applied to the job.                                                                                |
| `sourced`                      | The candidate was moved to a stage of type Sourced.                                                              |
| `shortlisted`                  | The candidate was moved to a stage of type Shortlisted.                                                          |
| `phone-screen`                 | The candidate was moved to a stage of type Phone screen.                                                         |
| `assessment`                   | The candidate was moved to a stage of type Assessment.                                                           |
| `interview`                    | The candidate was moved to a stage of type Interview.                                                            |
| `offer`                        | The candidate was moved to a stage of type Offer.                                                                |
| `hired`                        | The candidate was moved to a stage of type Hired.                                                                |
| `uploaded`                     | A member added the candidate to the job (including candidates added through AI Recruiter).                       |
| `copied`                       | A member copied the candidate from another job (including candidates added through AI Recruiter).                |
| `moved`                        | A member moved the candidate from another job.                                                                   |
| `referral`                     | A member gave a referral for the candidate.                                                                      |
| `recommended`                  | The candidate was referred by an employee.                                                                       |
| `disqualified`                 | A member disqualified the candidate.                                                                             |
| `auto-disqualified`            | The candidate was disqualified automatically.                                                                    |
| `reverted`                     | A member reverted the disqualification. The candidate is qualified again.                                        |
| `snoozed`                      | A member snoozed the candidate until a date.                                                                     |
| `unsnoozed`                    | A member removed the snooze.                                                                                     |
| `awakened`                     | The snooze period ended and the candidate is active again.                                                       |
| `blocked`                      | A member blocked the candidate from all current and future jobs.                                                 |
| `unblocked`                    | A member unblocked the candidate.                                                                                |
| `bookmarked`                   | A member saved the candidate for future reference.                                                               |
| `unbookmarked`                 | A member removed the candidate from saved.                                                                       |
| `comment`                      | A member added a comment.                                                                                        |
| `rating`                       | A member added an evaluation.                                                                                    |
| `feedback`                     | An external user provided feedback.                                                                              |
| `message`                      | An email or text message was sent to the candidate.                                                              |
| `bulk-message`                 | The candidate was included in a bulk email.                                                                      |
| `bulk-message-scheduled`       | A bulk email or text message was scheduled for a later date.                                                     |
| `automation-scheduled`         | An automated action (e.g. automated email) for the candidate was scheduled, sent, canceled or failed.            |
| `ai_agent_stopped`             | A member performed manual actions, so Workable Agent stopped contacting, evaluating and advancing the candidate. |
| `sms-consent-forced`           | A member enabled text messaging for the candidate.                                                               |
| `sms-consent-declined`         | Text messaging was disabled for the candidate.                                                                   |
| `gdpr-policy-notification`     | The candidate was notified about a new privacy notice.                                                           |
| `event`                        | A member scheduled an event (e.g. interview) with the candidate.                                                 |
| `event-request`                | The candidate was asked to schedule an event.                                                                    |
| `event-cancelled`              | A member canceled a scheduled event.                                                                             |
| `assessment-requested`         | An assessment invitation was sent to the candidate.                                                              |
| `assessment-completed`         | The assessment result is available, or the candidate missed the assessment deadline.                             |
| `assessment-check-requested`   | A member requested a check (e.g. education reference check) through a background check provider.                 |
| `assessment-check-completed`   | The requested check is complete and the results are available.                                                   |
| `video-interview-requested`    | A video interview invitation was sent to the candidate.                                                          |
| `video-interview-completed`    | The candidate completed the video interview.                                                                     |
| `background-check-requested`   | A member requested a background check.                                                                           |
| `background-check-consented`   | The candidate consented to the background check.                                                                 |
| `background-check-completed`   | The background check is complete.                                                                                |
| `background-check-pre-adverse` | A member initiated adverse action based on the background check.                                                 |
| `reference-check-requested`    | A member requested a reference check.                                                                            |
| `offer-pending-approval`       | A member sent the offer for approval.                                                                            |
| `offer-approved`               | The offer was approved.                                                                                          |
| `offer-rejected`               | The approver did not approve the offer.                                                                          |
| `offer-scheduled`              | The offer is scheduled to be sent at a later date.                                                               |
| `offer-sent`                   | A member sent the offer to the candidate.                                                                        |
| `offer-accepted`               | The candidate accepted and signed the offer.                                                                     |
| `offer-declined`               | The candidate declined the offer.                                                                                |
| `offer-canceled`               | A member canceled the offer.                                                                                     |
| `offer-expired`                | The offer expired.                                                                                               |
| `e-signature-request-sent`     | A member sent a document for signature.                                                                          |
| `e-signature-request-accepted` | The candidate signed the requested document.                                                                     |
| `e-signature-request-declined` | The candidate declined to sign the requested document.                                                           |

### Job actions

| Action                                | Description                                                                                                                                            |
| :------------------------------------ | :----------------------------------------------------------------------------------------------------------------------------------------------------- |
| `published`                           | A member published the job.                                                                                                                            |
| `unpublished`                         | A member unpublished the job.                                                                                                                          |
| `opened`                              | A member opened the job for internal use.                                                                                                              |
| `opened-confidentially`               | A member opened the job confidentially.                                                                                                                |
| `archived`                            | A member archived the job.                                                                                                                             |
| `unarchived`                          | A member unarchived the job.                                                                                                                           |
| `bulk`                                | A member sent a bulk email to candidates of the job.                                                                                                   |
| `bulk-sms`                            | A member sent or scheduled a bulk text message to candidates of the job.                                                                               |
| `join-hiring-team`                    | A member requested to join the hiring team of the job.                                                                                                 |
| `request-action`                      | A member asked an admin to act on the job (e.g. review and publish, archive, create a requisition).                                                    |
| `referral-campaign`                   | A member asked for referrals for the job.                                                                                                              |
| `pending-evaluation`                  | A member's evaluation is pending.                                                                                                                      |
| `requisition-pending-approval`        | A member sent a requisition for approval.                                                                                                              |
| `requisition-approved`                | The requisition was approved.                                                                                                                          |
| `requisition-rejected`                | The requisition was rejected.                                                                                                                          |
| `requisition-open`                    | The requisition was opened.                                                                                                                            |
| `requisition-on-hold`                 | The requisition was put on hold.                                                                                                                       |
| `requisition-resumed`                 | The requisition was resumed after being on hold.                                                                                                       |
| `requisition-cancelled`               | The requisition was canceled.                                                                                                                          |
| `requisition-edited-opened-on`        | The open date of the requisition was edited.                                                                                                           |
| `requisition-batch-pending-approval`  | A member sent a requisition batch for approval.                                                                                                        |
| `requisition-batch-approved`          | The requisition batch was approved.                                                                                                                    |
| `requisition-batch-rejected`          | The requisition batch was rejected.                                                                                                                    |
| `requisition-batch-open`              | The requisition batch was opened.                                                                                                                      |
| `requisition-batch-cancelled`         | The requisition batch was canceled.                                                                                                                    |
| `suggested-candidates-requested`      | **Legacy.** A member asked AI Recruiter to source candidates for the job.                                                                              |
| `suggested-candidates-enabled`        | **Legacy.** AI Recruiter started sourcing candidates for the job.                                                                                      |
| `suggested-candidates-manual-trigger` | **Legacy.** A member asked AI Recruiter to search for new sourced candidates again.                                                                    |
| `suggested-candidates-rejected`       | **Legacy.** A request to AI Recruiter could not run because the account did not have enough sourcing credits or its plan did not include AI Recruiter. |
| `past-candidates-requested`           | **Legacy.** A member asked AI Recruiter to resurface past candidates for the job.                                                                      |
| `past-candidates-enabled`             | **Legacy.** AI Recruiter started resurfacing past candidates for the job.                                                                              |
| `past-candidates-manual-trigger`      | **Legacy.** A member asked AI Recruiter to search past candidates again.                                                                               |

Actions marked **Legacy** come from the original version of AI Recruiter and are no longer generated. They may appear on jobs with activity from before mid-2023. `suggested-candidates-*` actions refer to new candidates sourced from outside the account; `past-candidates-*` actions refer to past candidates resurfaced from the account's own database. Candidates added through AI Recruiter today get an `uploaded` or `copied` candidate activity.

# OpenAPI definition

```json
{
  "openapi": "3.1.0",
  "info": {
    "title": "account-root",
    "version": "3.16.2"
  },
  "servers": [
    {
      "url": "https://{subdomain}.workable.com/spi/v3",
      "variables": {
        "subdomain": {
          "default": "subdomain"
        }
      }
    }
  ],
  "components": {
    "securitySchemes": {
      "sec0": {
        "type": "apiKey",
        "in": "header",
        "name": "Authorization",
        "x-bearer-format": "",
        "x-default": "Bearer"
      }
    }
  },
  "security": [
    {
      "sec0": []
    }
  ],
  "paths": {
    "/jobs/{shortcode}/activities": {
      "get": {
        "summary": "/jobs/:shortcode/activities",
        "description": "Returns the activity stream of the given job. Requires scope `r_candidates`. Accessible with all token types.",
        "operationId": "job-activities",
        "parameters": [
          {
            "name": "shortcode",
            "in": "path",
            "description": "The job's shortcode",
            "required": true,
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Specifies the number of members to try and retrieve per page (optional)",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 50
            }
          },
          {
            "name": "since_id",
            "in": "query",
            "description": "Returns results with an ID greater than or equal to the specified ID. (optional)",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "max_id",
            "in": "query",
            "description": "Returns results with an ID less than or equal to the specified ID. (optional)",
            "schema": {
              "type": "string"
            }
          }
        ],
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"activities\": [\n\t\t{\n      \"action\": \"event\",\n      \"stage_name\": null,\n      \"created_at\": \"2017-01-18T10:31:06.947Z\",\n      \"candidate\": {\n        \"id\": \"30290210\",\n        \"name\": \"Osvaldo Keel\"\n      },\n      \"member\": {\n        \"id\": \"3247e8c7\",\n        \"name\": \"Alexia Middleton\"\n      },\n      \"body\": null\n    },\n    {\n      \"action\": \"uploaded\",\n      \"stage_name\": \"Sourced\",\n      \"created_at\": \"2016-09-25T00:00:00.000Z\",\n      \"candidate\": {\n        \"id\": \"1289a448\",\n        \"name\": \"Harmon Carter\"\n      },\n      \"member\": {\n        \"id\": \"19782abc\",\n        \"name\": \"Nadia Sawahla\"\n      },\n      \"body\": null\n    },\n    {\n      \"action\": \"message\",\n      \"stage_name\": null,\n      \"created_at\": \"2016-11-01T00:00:00.000Z\",\n      \"candidate\": {\n        \"id\": \"1cccc872\",\n        \"name\": \"Manuel Stradford\"\n      },\n      \"body\": \"<p>Hi, Natalie</p>\\n<p>I'm thrilled to receive the offer for the position and really excited to accept. Please find attached the signed offer letter. I can't wait to get started.<p>\\n<p>Best,</p>\\nManuel Stradford\\n\"\n    },\n    {\n      \"action\": \"comment\",\n      \"stage_name\": null,\n      \"created_at\": \"2016-11-13T06:05:00.000Z\",\n      \"candidate\": {\n        \"id\": \"23c8811a\",\n        \"name\": \"Raphael Henley\"\n      },\n      \"member\": {\n        \"id\": \"3f8918be\",\n        \"name\": \"Natalie Sung\"\n      },\n      \"body\": \"Looks like a good candidate. @eduardo_vallente should we arrange a call?\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "activities": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "action": {
                            "type": "string",
                            "example": "event"
                          },
                          "stage_name": {},
                          "created_at": {
                            "type": "string",
                            "example": "2017-01-18T10:31:06.947Z"
                          },
                          "candidate": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "30290210"
                              },
                              "name": {
                                "type": "string",
                                "example": "Osvaldo Keel"
                              }
                            }
                          },
                          "member": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "3247e8c7"
                              },
                              "name": {
                                "type": "string",
                                "example": "Alexia Middleton"
                              }
                            }
                          },
                          "body": {}
                        }
                      }
                    }
                  }
                }
              }
            }
          },
          "401": {
            "description": "401",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\":\"Not authorized\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Not authorized"
                    }
                  }
                }
              }
            }
          },
          "404": {
            "description": "404",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\":\"Not found\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Not found"
                    }
                  }
                }
              }
            }
          }
        },
        "deprecated": false
      }
    }
  },
  "x-readme": {
    "headers": [],
    "explorer-enabled": true,
    "proxy-enabled": true
  },
  "x-readme-fauxas": true
}
```