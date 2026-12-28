---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/tasks/:id

Marks an employee's review preparation task as ready. Required scope: `w_reviews`.

> 🚧 This endpoint uses the `w_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter. An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The caller must be one of the following:

* the reviewee's manager, directly or higher up the reporting line
* the manager assigned to the review aggregate
* a member with permission to manage review cycles

A preparation task is one employee's review aggregate in a cycle. Marking it as ready flags the review form of every customizable review type (the types where the cycle allows manager customization) as ready. A review type with no customized form keeps the cycle's master template. Use the [tasks endpoint](https://workable.readme.io/reference/performance-review-tasks-list) to find the task `id`.

In an `active` cycle, you cannot mark a task as ready again once it is ready. In other cycle states, the call can be repeated.

## Request body

```json
{
  "mark_as_ready": true
}
```

| key             | type      | description               |
| :-------------- | :-------- | :------------------------ |
| mark\_as\_ready | `boolean` | Must be `true` (required) |

## Results

Returns `200` with an empty object.

```json
{}
```

Use [GET /review-cycles/:reviewCycleId/employees/:employeeId](https://workable.readme.io/reference/performance-review-employee-aggregate) or the [tasks endpoint](https://workable.readme.io/reference/performance-review-tasks-list) to read the updated `status`.

## Error responses

| Status  | Condition                                                                                                                                                                                                          |
| :------ | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | Validation failed: `mark_as_ready` is missing or not `true`, or a path id is malformed. The body is keyed by field, e.g. `{"mark_as_ready": {"code": "any.required", "message": "\"mark_as_ready\" is required"}}` |
| **400** | `{"message": "Review aggregate is already marked as ready"}`: the cycle is `active` and the task is already ready                                                                                                  |
| **401** | Missing or invalid token                                                                                                                                                                                           |
| **403** | Missing `w_reviews` scope, account token without `member_id`, or the caller is not the reviewee's manager, the aggregate's manager or a review cycle manager                                                       |
| **404** | `{"message": "Review aggregate not found"}`: the task does not exist, is deleted, or belongs to a different review cycle                                                                                           |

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
    "/review-cycles/{reviewCycleId}/tasks/{id}": {
      "put": {
        "summary": "/review-cycles/:reviewCycleId/tasks/:id",
        "description": "Marks a preparation task (an employee's review aggregate) as ready, locking in the review forms for every customizable review type of that employee. Required scope: `w_reviews`. Requires a user token, or an account token with `member_id` (an account token without `member_id` gets `403`). The caller (the user, or the member given by `member_id`) must be the reviewee's manager (direct or higher up the reporting line), the aggregate's assigned manager, or has the permission to manage review cycles.\n\nThe only supported body is `{\"mark_as_ready\": true}`. All reviews whose type allows manager customization are flagged as ready; reviews without a customized form keep using the cycle's master template. In an active cycle, an aggregate that is already ready cannot be marked again.",
        "operationId": "performance-review-task-update",
        "parameters": [
          {
            "name": "reviewCycleId",
            "in": "path",
            "required": true,
            "description": "Review cycle id",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "id",
            "in": "path",
            "required": true,
            "description": "Task (review aggregate) id, as returned in `preparation_tasks[].id` / `active_tasks[].id` of `GET /review-cycles/:reviewCycleId/tasks`",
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
        "requestBody": {
          "required": true,
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "mark_as_ready"
                ],
                "properties": {
                  "mark_as_ready": {
                    "type": "boolean",
                    "enum": [
                      true
                    ],
                    "description": "Must be `true`"
                  }
                }
              },
              "example": {
                "mark_as_ready": true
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
          "400": {
            "description": "400",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"message\": \"Review aggregate is already marked as ready\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "description": "Either a `{message, code}` object for business-rule errors, or (for request validation errors) an object keyed by the offending field, each value holding `code` and `message`.",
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
                    "value": "spi token not found"
                  }
                },
                "schema": {
                  "type": "string"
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
                    "value": "Required scopes missing: [\"w_reviews\"]"
                  }
                },
                "schema": {
                  "type": "string"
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
                    "value": "{\n    \"message\": \"Review aggregate not found\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "message": {
                      "type": "string",
                      "description": "Human readable error message"
                    },
                    "code": {
                      "type": "string",
                      "description": "Machine readable error code (present on some business-rule errors)"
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