---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles

Returns the performance review cycles visible to the caller. Required scope: `r_reviews`.

> 🚧 This endpoint uses the `r_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. `member_id` is ignored for user tokens.

The member must be able to view review cycles: either through the **View review cycles** permission (global or scoped role), or through **View employee directory** in an account with performance reviews enabled.

Archived and deleted cycles are never returned. Members without the global **View review cycles** permission only see cycles they participate in (as reviewee, manager, reviewer or within their reporting line) or that fall within their scoped role, and never see cycles in the `draft` state.

## Query parameters

| Parameter | Type      | Description                                                                                                                                                      |
| :-------- | :-------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| states    | `array`   | Filter by cycle state, e.g. `states[]=active&states[]=ended`. Allowed values: `draft`, `scheduled`, `in_preparation`, `active`, `ended`. Defaults to all of them |
| limit     | `integer` | Maximum number of cycles to return (minimum 1)                                                                                                                   |
| offset    | `integer` | Number of cycles to skip (minimum 0)                                                                                                                             |

## Pagination

`limit` and `offset` are optional. When both are omitted, every matching cycle is returned in a single response. Cycles are ordered by id; `total_count` always reflects the full number of matches.

## Results

```json
{
  "total_count": 1,
  "review_cycles": [
    {
      "id": "4d3",
      "name": "Annual Review 2024",
      "description": "Company-wide annual performance review",
      "state": "active",
      "start_date": "2024-11-01T00:00:00.000Z",
      "end_date": "2024-11-30T00:00:00.000Z",
      "review_period_start": "2024-01-01T00:00:00.000Z",
      "review_period_end": "2024-11-01T00:00:00.000Z",
      "timezone": null,
      "employee_count": 4,
      "draft_count": 2,
      "completed_count": 1,
      "not_started_count": 1,
      "share_start_date": null,
      "share_deadline": null,
      "sign_deadline": null,
      "employee_meeting_deadline": null,
      "customization_start_date": "2024-10-01T00:00:00.000Z",
      "customization_end_date": "2024-10-15T00:00:00.000Z",
      "has_manager_review": true,
      "has_self_review": true,
      "has_peer_reviews": false,
      "has_upwards_reviews": false
    }
  ]
}
```

| key            | type      | description                                                                                                           |
| :------------- | :-------- | :-------------------------------------------------------------------------------------------------------------------- |
| total\_count   | `integer` | Number of review cycles matching the filters                                                                          |
| review\_cycles | `array`   | Array of review cycle objects (see [GET /review-cycles/:id](https://workable.readme.io/reference/performance-review-cycles-get) for the cycle payload) |

## Error responses

Error bodies come in three shapes. **400** validation errors are a JSON object keyed by the invalid parameter, e.g. `{"limit": {"code": "number.max", "message": "\"limit\" must be less than or equal to 200"}}`. **401** and **403** are plain-text bodies, e.g. `Required scopes missing: ["r_reviews"]`, or `Forbidden` when the member lacks permission. **404** is JSON, e.g. `{"message": "Review cycle not found"}`.

| Status  | Condition                                                                                             |
| :------ | :---------------------------------------------------------------------------------------------------- |
| **400** | Invalid query parameter (for example an unsupported value in `states`, such as `archived`)            |
| **401** | Missing or invalid token                                                                              |
| **403** | Missing `r_reviews` scope, account token without `member_id`, or the member cannot view review cycles |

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
    "/review-cycles": {
      "get": {
        "summary": "/review-cycles",
        "description": "Returns the performance review cycles visible to the caller. Required scope: `r_reviews`. Requires a user token, or an account token with `member_id` (the request is then evaluated with that member's permissions); an account token without `member_id` gets `403`. The caller must be able to view review cycles: either the `View review cycles` permission (global or scoped), or `View employee directory` in an account with performance reviews enabled.\n\nArchived and deleted cycles are never returned. Members without the `View review cycles` permission only see non-draft cycles they participate in (or that fall within their scoped role).",
        "operationId": "performance-review-cycles-list",
        "parameters": [
          {
            "name": "states",
            "in": "query",
            "description": "Filter by one or more cycle states (send as `states[]=active&states[]=ended`). Allowed: `draft`, `scheduled`, `in_preparation`, `active`, `ended`. Defaults to all of them.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string",
                "enum": [
                  "draft",
                  "scheduled",
                  "in_preparation",
                  "active",
                  "ended"
                ]
              }
            }
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Maximum number of cycles to return. When omitted, all matching cycles are returned.",
            "schema": {
              "type": "integer",
              "minimum": 1
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Number of cycles to skip (for pagination).",
            "schema": {
              "type": "integer",
              "minimum": 0
            }
          },
          {
            "name": "member_id",
            "in": "query",
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) to act as. The request is evaluated with that member's permissions; without it the request gets `403`. Ignored for user tokens.",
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
                    "value": "{\n    \"total_count\": 1,\n    \"review_cycles\": [\n        {\n            \"id\": \"4d3\",\n            \"name\": \"Annual Review 2024\",\n            \"description\": \"Company-wide annual performance review\",\n            \"state\": \"active\",\n            \"start_date\": \"2024-11-01T00:00:00.000Z\",\n            \"end_date\": \"2024-11-30T00:00:00.000Z\",\n            \"review_period_start\": \"2024-01-01T00:00:00.000Z\",\n            \"review_period_end\": \"2024-11-01T00:00:00.000Z\",\n            \"timezone\": null,\n            \"employee_count\": 4,\n            \"draft_count\": 2,\n            \"completed_count\": 1,\n            \"not_started_count\": 1,\n            \"share_start_date\": null,\n            \"share_deadline\": null,\n            \"sign_deadline\": null,\n            \"employee_meeting_deadline\": null,\n            \"customization_start_date\": \"2024-10-01T00:00:00.000Z\",\n            \"customization_end_date\": \"2024-10-15T00:00:00.000Z\",\n            \"has_manager_review\": true,\n            \"has_self_review\": true,\n            \"has_peer_reviews\": false,\n            \"has_upwards_reviews\": false\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "total_count": {
                      "type": "integer",
                      "description": "Number of review cycles matching the filters"
                    },
                    "review_cycles": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "description": "Review cycle SPI key"
                          },
                          "name": {
                            "type": "string",
                            "description": "Name of the review cycle"
                          },
                          "description": {
                            "type": "string",
                            "nullable": true,
                            "description": "Description of the review cycle"
                          },
                          "state": {
                            "type": "string",
                            "enum": [
                              "draft",
                              "scheduled",
                              "in_preparation",
                              "active",
                              "ended"
                            ],
                            "description": "Review cycle state"
                          },
                          "start_date": {
                            "type": "string",
                            "format": "date-time",
                            "description": "Date the cycle starts (ISO 8601)"
                          },
                          "end_date": {
                            "type": "string",
                            "format": "date-time",
                            "description": "Date the cycle ends (ISO 8601)"
                          },
                          "review_period_start": {
                            "type": "string",
                            "format": "date-time",
                            "description": "Start of the period under review (ISO 8601)"
                          },
                          "review_period_end": {
                            "type": "string",
                            "format": "date-time",
                            "description": "End of the period under review (ISO 8601)"
                          },
                          "timezone": {
                            "type": "string",
                            "nullable": true,
                            "description": "Timezone of the cycle"
                          },
                          "employee_count": {
                            "type": "integer",
                            "description": "Number of employees in the cycle"
                          },
                          "draft_count": {
                            "type": "integer",
                            "description": "Number of reviews in draft"
                          },
                          "completed_count": {
                            "type": "integer",
                            "description": "Number of completed reviews"
                          },
                          "not_started_count": {
                            "type": "integer",
                            "description": "Number of reviews not yet started"
                          },
                          "share_start_date": {
                            "type": "string",
                            "nullable": true,
                            "format": "date-time",
                            "description": "Date from which reviews can be shared"
                          },
                          "share_deadline": {
                            "type": "string",
                            "nullable": true,
                            "format": "date-time",
                            "description": "Deadline for sharing reviews"
                          },
                          "sign_deadline": {
                            "type": "string",
                            "nullable": true,
                            "format": "date-time",
                            "description": "Deadline for signing reviews"
                          },
                          "employee_meeting_deadline": {
                            "type": "string",
                            "nullable": true,
                            "format": "date-time",
                            "description": "Deadline for the review meeting"
                          },
                          "customization_start_date": {
                            "type": "string",
                            "nullable": true,
                            "format": "date-time",
                            "description": "Start of the form customization (preparation) window"
                          },
                          "customization_end_date": {
                            "type": "string",
                            "nullable": true,
                            "format": "date-time",
                            "description": "End of the form customization (preparation) window"
                          },
                          "has_manager_review": {
                            "type": "boolean",
                            "description": "Whether the cycle includes manager reviews"
                          },
                          "has_self_review": {
                            "type": "boolean",
                            "description": "Whether the cycle includes self reviews"
                          },
                          "has_peer_reviews": {
                            "type": "boolean",
                            "description": "Whether the cycle includes peer reviews"
                          },
                          "has_upwards_reviews": {
                            "type": "boolean",
                            "description": "Whether the cycle includes upward reviews"
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          },
          "400": {
            "description": "Validation error: an object keyed by the invalid parameter, each entry holding the Joi error `code` and `message`",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"states\": {\n        \"0\": {\n            \"code\": \"any.only\",\n            \"message\": \"\\\"states[0]\\\" must be one of [draft, scheduled, in_preparation, active, ended]\"\n        }\n    }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "additionalProperties": {
                    "type": "object"
                  }
                }
              }
            }
          },
          "401": {
            "description": "Missing token (plain-text body)",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": "No token found"
                  }
                },
                "schema": {
                  "type": "string"
                }
              }
            }
          },
          "403": {
            "description": "Plain-text body: `Required scopes missing: [\"r_reviews\"]`, `Account tokens need a member_id for this operation` for an account token without `member_id`, or `Forbidden` when the member is not allowed to access the resource",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": "Forbidden"
                  }
                },
                "schema": {
                  "type": "string"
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