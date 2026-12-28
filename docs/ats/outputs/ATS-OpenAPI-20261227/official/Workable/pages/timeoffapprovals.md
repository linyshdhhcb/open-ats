---
updatedAt: 2026-05-19T14:34:08.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /timeoff/approvals/:key

Approves or rejects a pending time off approval. Required scope: `w_timeoff`.

The `:key` is the `id` of a pending approval returned in the `pending_approvals` array of [POST /timeoff/requests](https://workable.readme.io/reference/timeoffrequests) or [GET /timeoff/requests](https://workable.readme.io/reference/timeoffrequests-1).

## Token behaviour

**User token** — identifies a specific user. `member_id` is not required (the user represented by the token is the actor). `approver_id` is optional; when omitted it defaults to the member represented by the token. Users may only act on their own approval step (i.e. `approver_id`, if supplied, must correspond to the user represented by the token), unless they have the **time off approval override** permission. In that case, they may provide any `approver_id` corresponding to a valid approver for the approval.

**Account token** — both `member_id` and `approver_id` are required. `member_id` identifies the member performing the action (retrieved from [GET /members](https://workable.readme.io/reference/members)) and must belong to the account. `approver_id` identifies the approver whose pending step is being acted upon. When the actor and the approver are the same member, include both fields in the request body with that member's id.

## Response

Returns the updated time off request, including the remaining `pending_approvals` after this action was processed.

```json
{
  "id": "4d3",
  "employee_id": "4d3",
  "from_date": "2026-03-03T00:00:00.000",
  "to_date": "2026-03-03T00:00:00.000",
  "formatted_period": "03 March 2026",
  "state": "pending",
  "requesting_total": 1,
  "timeoff_tracking_unit": "full_days",
  "half_days": [],
  "updated_by": "Foo Bar",
  "category_name": "Sick Leave",
  "pending_approvals": [
    {
      "id": "4d4",
      "approver_id": "1839d70f-7caa-4f02-9e3f-c46cced76f5b"
    }
  ]
}
```

`employee_id` is the SPI key of the employee the request belongs to.

`pending_approvals` will be empty when no further approvals are required (e.g. after the final approval or after a rejection).

## Error responses

| Status  | Condition                                                                                                                         |
| :------ | :-------------------------------------------------------------------------------------------------------------------------------- |
| **400** | `approver_id` does not match the user token and the user lacks approval override permission, or request body is invalid           |
| **402** | Account does not have the time off feature enabled                                                                                |
| **403** | Missing `w_timeoff` scope                                                                                                         |
| **404** | Approval not found, or (account token) `approver_id` is not a member of the account, or approval does not belong to that approver |
| **409** | Approval is already in a final state (`approved` or `rejected`)                                                                   |
| **422** | Token account does not match the request's account                                                                                |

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
    "/timeoff/approvals/{key}": {
      "patch": {
        "summary": "/timeoff/approvals/:key",
        "description": "Approves or rejects a pending time off approval. Required scope: `w_timeoff`.",
        "operationId": "timeoffapprovals",
        "parameters": [
          {
            "name": "key",
            "in": "path",
            "required": true,
            "description": "SPI key of the approval (`id` from the `pending_approvals` array)",
            "schema": {
              "type": "string"
            }
          }
        ],
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "state"
                ],
                "properties": {
                  "approver_id": {
                    "type": "string",
                    "description": "Identifier of the approver whose pending step is being acted upon. Optional for user tokens — when omitted, defaults to the member represented by the token. Required for account tokens."
                  },
                  "member_id": {
                    "type": "string",
                    "description": "Identifier of the member performing the action, retrieved from `GET /members`. Required for account tokens; must belong to the account. Not needed for user tokens (the token's member is used as the actor). When the actor and the approver are the same member, supply both `member_id` and `approver_id` with that member's id."
                  },
                  "state": {
                    "type": "string",
                    "description": "New approval state. One of: `approved`, `rejected`"
                  }
                }
              }
            }
          }
        },
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"id\": \"4d3\",\n  \"employee_id\": \"4d3\",\n  \"from_date\": \"2026-03-03T00:00:00.000\",\n  \"to_date\": \"2026-03-03T00:00:00.000\",\n  \"formatted_period\": \"03 March 2026\",\n  \"state\": \"pending\",\n  \"requesting_total\": 1,\n  \"timeoff_tracking_unit\": \"full_days\",\n  \"half_days\": [],\n  \"updated_by\": \"Foo Bar\",\n  \"category_name\": \"Sick Leave\",\n  \"pending_approvals\": [\n    {\n      \"id\": \"4d4\",\n      \"approver_id\": \"1839d70f-7caa-4f02-9e3f-c46cced76f5b\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "4d3"
                    },
                    "employee_id": {
                      "type": "string",
                      "description": "SPI key of the employee the request belongs to",
                      "example": "4d3"
                    },
                    "from_date": {
                      "type": "string",
                      "example": "2026-03-03T00:00:00.000"
                    },
                    "to_date": {
                      "type": "string",
                      "example": "2026-03-03T00:00:00.000"
                    },
                    "formatted_period": {
                      "type": "string",
                      "example": "03 March 2026"
                    },
                    "state": {
                      "type": "string",
                      "example": "pending"
                    },
                    "requesting_total": {
                      "type": "integer",
                      "example": 1,
                      "default": 0
                    },
                    "timeoff_tracking_unit": {
                      "type": "string",
                      "enum": [
                        "full_days",
                        "half_days",
                        "hours"
                      ],
                      "example": "full_days"
                    },
                    "half_days": {
                      "type": "array"
                    },
                    "updated_by": {
                      "type": "string",
                      "example": "Foo Bar"
                    },
                    "category_name": {
                      "type": "string",
                      "example": "Sick Leave"
                    },
                    "pending_approvals": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "4d4"
                          },
                          "approver_id": {
                            "type": "string",
                            "example": "1839d70f-7caa-4f02-9e3f-c46cced76f5b"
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
            "description": "400",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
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
                    "value": "{\"message\": \"approval not found\", \"code\": \"approval.notExists\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
                }
              }
            }
          },
          "409": {
            "description": "409",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\"message\": \"Timeoff request is already approved\", \"code\": \"approval.alreadyProcessed\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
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