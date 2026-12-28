---
updatedAt: 2026-02-25T14:15:38.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /collaboration_permissions

Returns the effective collaboration permissions configuration. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the `/collaboration_permissions` endpoint will return a collection of collaboration permissions. Each permission includes the list of roles that are granted access.

Included permissions:

| key                                             | type            | description                                   |
| :---------------------------------------------- | :-------------- | :-------------------------------------------- |
| ats:collab:candidates:access\_ai\_recruiter     | `array(string)` | Use Search with AI                            |
| ats:collab:candidates:approve\_reject\_offer    | `array(string)` | Approve or reject offer                       |
| ats:collab:candidates:block                     | `array(string)` | Block candidate                               |
| ats:collab:candidates:bookmark                  | `array(string)` | Save candidate                                |
| ats:collab:candidates:cancel\_automation        | `array(string)` | Cancel automated actions                      |
| ats:collab:candidates:comment                   | `array(string)` | Add comments to candidate profile             |
| ats:collab:candidates:copy                      | `array(string)` | Copy or move candidate to another job         |
| ats:collab:candidates:create                    | `array(string)` | Create candidate                              |
| ats:collab:candidates:create\_tag               | `array(string)` | Create new profile tags                       |
| ats:collab:candidates:delete                    | `array(string)` | Delete candidate                              |
| ats:collab:candidates:disqualify                | `array(string)` | Disqualify candidate                          |
| ats:collab:candidates:download                  | `array(string)` | Download or print candidate resume            |
| ats:collab:candidates:edit\_any\_event          | `array(string)` | Edit or destroy event                         |
| ats:collab:candidates:edit\_any\_message        | `array(string)` | Edit or destroy message                       |
| ats:collab:candidates:edit\_any\_visibility     | `array(string)` | Edit visibility of team messages and comments |
| ats:collab:candidates:evaluate                  | `array(string)` | Add candidate evaluation                      |
| ats:collab:candidates:export\_to\_hris          | `array(string)` | Export to HRIS                                |
| ats:collab:candidates:manage\_offer             | `array(string)` | Send or cancel offer                          |
| ats:collab:candidates:manage\_whitelist         | `array(string)` | Manage whitelist                              |
| ats:collab:candidates:message                   | `array(string)` | Send and reply to candidate messages          |
| ats:collab:candidates:move                      | `array(string)` | Move candidate to pipeline stage              |
| ats:collab:candidates:print                     | `array(string)` | Print candidate profile                       |
| ats:collab:candidates:read                      | `array(string)` | View candidate profile                        |
| ats:collab:candidates:revert                    | `array(string)` | Revert or unblock candidate                   |
| ats:collab:candidates:save\_template            | `array(string)` | Save event or message templates               |
| ats:collab:candidates:schedule\_event           | `array(string)` | Send event invitations                        |
| ats:collab:candidates:send\_assessment          | `array(string)` | Send video interviews or assessments          |
| ats:collab:candidates:send\_bg\_check           | `array(string)` | Request background or reference checks        |
| ats:collab:candidates:send\_e\_signature        | `array(string)` | Send e-signature                              |
| ats:collab:candidates:send\_survey              | `array(string)` | Send candidate surveys                        |
| ats:collab:candidates:share                     | `array(string)` | Share candidate externally                    |
| ats:collab:candidates:snooze                    | `array(string)` | Snooze candidate                              |
| ats:collab:candidates:tag                       | `array(string)` | Apply existing profile tags                   |
| ats:collab:candidates:update                    | `array(string)` | Edit candidate profile                        |
| ats:collab:candidates:view\_assessment\_results | `array(string)` | View video interview and assessment results   |
| ats:collab:candidates:view\_bg\_check\_results  | `array(string)` | View background check results                 |
| ats:collab:candidates:view\_e\_signature        | `array(string)` | View e-signature details                      |
| ats:collab:candidates:view\_offer               | `array(string)` | View offer details                            |
| ats:collab:candidates:view\_other\_evaluations  | `array(string)` | View candidate evaluations                    |
| ats:collab:candidates:view\_ref\_check\_results | `array(string)` | View reference check results                  |
| ats:collab:candidates:view\_siblings            | `array(string)` | View other jobs a candidate has applied to    |
| ats:collab:collaboration:update                 | `array(string)` | Update collaboration                          |
| ats:collab:custom\_fields:toggle                | `array(string)` | Enable or disable custom fields               |
| ats:collab:jobs:archive                         | `array(string)` | Archive job                                   |
| ats:collab:jobs:delete                          | `array(string)` | Delete job                                    |
| ats:collab:jobs:duplicate                       | `array(string)` | Duplicate job                                 |
| ats:collab:jobs:edit                            | `array(string)` | Edit job                                      |
| ats:collab:jobs:leave\_hiring\_team             | `array(string)` | Edit hiring team role                         |
| ats:collab:jobs:publish                         | `array(string)` | Publish or mark job as confidential           |
| ats:collab:jobs:show                            | `array(string)` | View job listings                             |
| ats:collab:jobs:unarchive                       | `array(string)` | Unarchive job                                 |
| ats:collab:jobs:unpublish                       | `array(string)` | Unpublish or use job internally               |
| ats:collab:members:invite                       | `array(string)` | Invite team members to job                    |
| ats:collab:premium\_postings:manage             | `array(string)` | Manage premium job postings                   |
| ats:collab:premium\_postings:purchase           | `array(string)` | Purchase premium job ads                      |
| ats:collab:referrals:request                    | `array(string)` | Request job referrals from coworkers          |
| ats:collab:requisitions:create                  | `array(string)` | Create a requisition                          |
| ats:collab:requisitions:edit\_status            | `array(string)` | Open, put on hold or resume a requisition     |
| ats:collab:requisitions:manage                  | `array(string)` | View and manage a requisition                 |

Note: The **View job listings** and **View candidate profile** permissions are set by default to all roles and can't be changed.

<br />

## Roles

Possible values in roles array include `admin`, `hiring_manager`,`recruiter`,`recruiting_admin`,`reviewer`,`simple`. Each role represents a different level of access and responsibility within the system. For more details about each role, refer to the [Collaboration Rules](https://workable.readme.io/v3.19.2/reference/collaboration-rules).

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
    "/collaboration_permissions": {
      "get": {
        "summary": "Copy of /stages",
        "description": "Returns a collection of your recruitment pipeline stages. Required scope: r_jobs. Accessible with all token types.",
        "operationId": "stages-1",
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": {
                      "ats:collab:candidates:access_ai_recruiter": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:approve_reject_offer": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:block": [
                        "admin"
                      ],
                      "ats:collab:candidates:bookmark": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:cancel_automation": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:comment": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:copy": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:create": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:create_tag": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:delete": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:disqualify": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:download": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:edit_any_event": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:edit_any_message": [
                        "admin"
                      ],
                      "ats:collab:candidates:edit_any_visibility": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:evaluate": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:export_to_hris": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:manage_offer": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:manage_whitelist": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:message": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:move": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:print": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:read": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:revert": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:save_template": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:schedule_event": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:send_assessment": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:send_bg_check": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:send_e_signature": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:send_survey": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:share": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:snooze": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:tag": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:update": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:view_assessment_results": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:view_bg_check_results": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:view_e_signature": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:view_offer": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:candidates:view_other_evaluations": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:candidates:view_ref_check_results": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:candidates:view_siblings": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:collaboration:update": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:custom_fields:toggle": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:jobs:archive": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:jobs:delete": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:jobs:duplicate": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:jobs:edit": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:jobs:leave_hiring_team": [
                        "admin"
                      ],
                      "ats:collab:jobs:publish": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:jobs:show": [
                        "admin",
                        "hiring_manager",
                        "recruiter",
                        "recruiting_admin",
                        "reviewer",
                        "simple"
                      ],
                      "ats:collab:jobs:unarchive": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:jobs:unpublish": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:members:invite": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:premium_postings:manage": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:premium_postings:purchase": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:referrals:request": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin",
                        "simple"
                      ],
                      "ats:collab:requisitions:create": [
                        "admin",
                        "hiring_manager",
                        "recruiting_admin"
                      ],
                      "ats:collab:requisitions:edit_status": [
                        "admin",
                        "recruiting_admin"
                      ],
                      "ats:collab:requisitions:manage": [
                        "admin",
                        "recruiting_admin"
                      ]
                    }
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "all permissions": {
                      "type": "object",
                      "description": "All the above permissions",
                      "properties": {
                        "each permission": {
                          "type": "array",
                          "items": {
                            "type": "string"
                          },
                          "description": "Each permission includes the granted collaboration roles"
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