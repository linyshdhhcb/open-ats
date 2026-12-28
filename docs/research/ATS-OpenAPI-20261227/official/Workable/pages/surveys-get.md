---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /surveys/:id

Returns a single survey cycle by id. Required scope: `r_surveys`.

> 🚧 This endpoint uses the `r_surveys` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to view survey cycles, or an **account token** together with the `member_id` query parameter of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The account must have the Surveys feature enabled.

The `id` is the survey cycle key returned by the [list endpoint](https://workable.readme.io/reference/surveys-list). Deleted survey cycles return `404`. Members whose survey view permission is granted through a scoped role receive `404` for survey cycles outside their scope (unless they participate in the survey).

## Results

```json
{
  "id": "4d4",
  "name": "Q1 Engagement Pulse",
  "welcome_message": "<p>Tell us how things are going this quarter.</p>",
  "state": "active",
  "type": "cycle",
  "template_id": "b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4",
  "start_date": "2025-03-01T08:00:00.000Z",
  "end_date": "2025-03-15T20:00:00.000Z",
  "timezone": "Europe/Athens",
  "is_anonymous": true,
  "min_responses_required": 3,
  "participant_count": 42,
  "employee_sharing_type": "all",
  "created_at": "2025-02-15T10:00:00.000Z",
  "updated_at": "2025-03-01T08:00:00.000Z"
}
```

| key                      | type             | description                                                                                                                                                  |
| :----------------------- | :--------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                       | `string`         | Survey cycle key                                                                                                                                             |
| name                     | `string`         | Name of the survey                                                                                                                                           |
| welcome\_message         | `string \| null` | Welcome message shown to participants (HTML)                                                                                                                 |
| state                    | `string`         | Survey state. One of: `draft`, `scheduled`, `active`, `closed`, `archived`                                                                                   |
| type                     | `string \| null` | How the survey is distributed. `cycle` for a survey sent to participants on a date-based schedule, `workflow_task` for a survey sent as a task of a workflow |
| template\_id             | `string \| null` | Id of the survey master template the questionnaire is based on (see [GET /surveys/templates/:id](https://workable.readme.io/reference/survey-templates-get))                                  |
| start\_date              | `string \| null` | ISO 8601 timestamp the survey starts (or started)                                                                                                            |
| end\_date                | `string \| null` | ISO 8601 timestamp the survey ends (or ended)                                                                                                                |
| timezone                 | `string \| null` | IANA timezone the survey dates are scheduled in                                                                                                              |
| is\_anonymous            | `boolean`        | Whether responses are anonymous. For anonymous surveys the [answers endpoint](https://workable.readme.io/reference/surveys-answers) never exposes participant identity                        |
| min\_responses\_required | `integer`        | Minimum number of submitted responses required before results of an anonymous survey are revealed. `0` means no threshold                                    |
| participant\_count       | `integer`        | Number of participants assigned to the survey                                                                                                                |
| employee\_sharing\_type  | `string \| null` | Who the survey is shared with. One of: `all`, `selected`, `custom`                                                                                           |
| created\_at              | `string`         | ISO 8601 timestamp of creation                                                                                                                               |
| updated\_at              | `string`         | ISO 8601 timestamp of the last update                                                                                                                        |

## Error responses

| Status  | Condition                                                                                                                                                            |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | `id` is not a valid survey cycle key                                                                                                                                 |
| **401** | Missing or invalid token                                                                                                                                             |
| **403** | Missing `r_surveys` scope, account token without `member_id`, the Surveys feature is not enabled for the account, or the user lacks permission to view survey cycles |
| **404** | No survey cycle with the supplied id exists in the account, it is deleted, or it is outside the member's scope                                                       |

Error bodies: `401` / `403` responses are plain text holding the reason (e.g. `Required scopes missing: ["r_surveys"]`). `404` responses are JSON of the form `{"message": "..."}`. `400` validation errors are JSON keyed by the offending field, e.g. `{"limit": {"code": "number.min", "message": "\"limit\" must be greater than or equal to 1"}}`.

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
    "/surveys/{id}": {
      "get": {
        "summary": "/surveys/:id",
        "description": "Returns a single survey cycle by its key. Required scope: `r_surveys`. Requires a user token whose member has permission to view survey cycles, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`. The account must have the Surveys feature enabled.\n\nDeleted survey cycles, and survey cycles outside a scoped member's scope, return `404`.",
        "operationId": "surveys-get",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "required": true,
            "description": "Survey cycle key (as returned by `GET /surveys`)",
            "schema": {
              "type": "string"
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
                    "value": "{\n    \"id\": \"4d4\",\n    \"name\": \"Q1 Engagement Pulse\",\n    \"welcome_message\": \"<p>Tell us how things are going this quarter.</p>\",\n    \"state\": \"active\",\n    \"type\": \"cycle\",\n    \"template_id\": \"b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4\",\n    \"start_date\": \"2025-03-01T08:00:00.000Z\",\n    \"end_date\": \"2025-03-15T20:00:00.000Z\",\n    \"timezone\": \"Europe/Athens\",\n    \"is_anonymous\": true,\n    \"min_responses_required\": 3,\n    \"participant_count\": 42,\n    \"employee_sharing_type\": \"all\",\n    \"created_at\": \"2025-02-15T10:00:00.000Z\",\n    \"updated_at\": \"2025-03-01T08:00:00.000Z\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "description": "Survey cycle key"
                    },
                    "name": {
                      "type": "string"
                    },
                    "welcome_message": {
                      "type": [
                        "string",
                        "null"
                      ],
                      "description": "Welcome message shown to participants (HTML)"
                    },
                    "state": {
                      "type": "string",
                      "enum": [
                        "draft",
                        "scheduled",
                        "active",
                        "closed",
                        "archived"
                      ]
                    },
                    "type": {
                      "type": [
                        "string",
                        "null"
                      ],
                      "enum": [
                        "cycle",
                        "workflow_task",
                        null
                      ],
                      "description": "`cycle` = date-based survey, `workflow_task` = survey sent as a workflow task"
                    },
                    "template_id": {
                      "type": [
                        "string",
                        "null"
                      ],
                      "description": "Survey master template id"
                    },
                    "start_date": {
                      "type": [
                        "string",
                        "null"
                      ],
                      "format": "date-time"
                    },
                    "end_date": {
                      "type": [
                        "string",
                        "null"
                      ],
                      "format": "date-time"
                    },
                    "timezone": {
                      "type": [
                        "string",
                        "null"
                      ],
                      "description": "IANA timezone"
                    },
                    "is_anonymous": {
                      "type": "boolean"
                    },
                    "min_responses_required": {
                      "type": "integer",
                      "description": "Anonymity threshold; 0 = none"
                    },
                    "participant_count": {
                      "type": "integer"
                    },
                    "employee_sharing_type": {
                      "type": [
                        "string",
                        "null"
                      ],
                      "enum": [
                        "all",
                        "selected",
                        "custom",
                        null
                      ]
                    },
                    "created_at": {
                      "type": "string",
                      "format": "date-time"
                    },
                    "updated_at": {
                      "type": "string",
                      "format": "date-time"
                    }
                  }
                }
              }
            }
          },
          "400": {
            "description": "400",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"id\": {\n        \"code\": \"spiKey.format\",\n        \"message\": \"\\\"id\\\" must be a valid spi key\"\n    }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "description": "Validation errors keyed by the offending field. Each entry has a `code` and a `message`.",
                  "additionalProperties": true
                }
              }
            }
          },
          "401": {
            "description": "401",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": "No token found"
                  }
                },
                "schema": {
                  "type": "string",
                  "description": "Plain-text reason."
                }
              }
            }
          },
          "403": {
            "description": "403",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": "Required scopes missing: [\"r_surveys\"]"
                  }
                },
                "schema": {
                  "type": "string",
                  "description": "Plain-text reason. `Required scopes missing: [...]` for a missing scope, or `Forbidden` when the Surveys feature is disabled or the member lacks permission."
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
                    "value": "{\n    \"message\": \"Survey cycle with id 4d4 not found\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "message": {
                      "type": "string"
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