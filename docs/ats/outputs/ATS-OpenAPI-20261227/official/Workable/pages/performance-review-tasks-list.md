---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/tasks

Returns the caller's own review tasks in a performance review cycle. Required scope: `r_reviews`.

> 🚧 This endpoint uses the `r_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter (the request is then evaluated as that member). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`.

The member must be able to view review cycles: either through the **View review cycles** permission (global or scoped role), or through **View employee directory** in an account with performance reviews enabled.

Tasks are always returned from the perspective of the member's own employee record: only tasks where the member is the reviewee, the reviewing manager, or an assigned reviewer are included, regardless of admin permissions. If the member has no linked employee record, both arrays are empty. Archived and deleted cycles return `404`.

Tasks are split in two groups:

* **`preparation_tasks`**: tasks where the member is the reviewing manager and the review forms still need to be prepared (the cycle is `scheduled` / `in_preparation`, or the forms are not yet marked ready). Each review links to its form via `update_form_url`; read it with [GET /review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType](https://workable.readme.io/reference/performance-review-form-get), customize it with [PUT](https://workable.readme.io/reference/performance-review-form-update), and finish preparation with [PUT /review-cycles/:reviewCycleId/tasks/:id](https://workable.readme.io/reference/performance-review-task-update). Only review types the cycle allows the manager to customize are listed.
* **`active_tasks`**: every other task in which the member has something to do or see. `reviews` lists the reviews assigned to the member as reviewer that are still writable or already submitted, with a `view` action ([GET /review-cycles/:reviewCycleId/reviews/:id](https://workable.readme.io/reference/performance-review-answers-get)) and, while editable, a `write` action ([PUT](https://workable.readme.io/reference/performance-review-answers-submit)). Task-level `actions` may include `view` ([employee review](https://workable.readme.io/reference/performance-review-employee-aggregate)), `share` ([share](https://workable.readme.io/reference/performance-review-share)) and `sign` ([sign](https://workable.readme.io/reference/performance-review-sign)); the key is omitted when no action is available. Tasks with neither reviews nor actions are left out.

Within each group tasks are ordered by reviewee name, then manager name.

## Results

```json
{
  "preparation_tasks": [
    {
      "id": "4d4",
      "status": "not_ready",
      "review_cycle": {
        "id": "4d6",
        "name": "Mid-year Review 2025",
        "state": "in_preparation",
        "customization_start_date": "2025-05-01T00:00:00.000Z",
        "customization_end_date": "2025-05-15T00:00:00.000Z"
      },
      "reviewee": {
        "id": "4d5",
        "name": "Doe, Jane"
      },
      "reviews": [
        {
          "id": "4d5",
          "type": "self",
          "status": "draft",
          "master_template_id": "2000",
          "follower_template_id": null,
          "update_form_url": "/spi/v3/review-cycles/4d6/tasks/4d4/forms/self"
        },
        {
          "id": "4d6",
          "type": "manager",
          "status": "draft",
          "master_template_id": "3001",
          "follower_template_id": null,
          "update_form_url": "/spi/v3/review-cycles/4d6/tasks/4d4/forms/manager"
        }
      ]
    }
  ],
  "active_tasks": [
    {
      "id": "4d3",
      "state": "in_progress",
      "review_cycle": {
        "id": "4d6",
        "name": "Mid-year Review 2025",
        "state": "in_preparation"
      },
      "reviewee": {
        "id": "4d4",
        "name": "Brown, Alex"
      },
      "reviews": [
        {
          "id": "4e5",
          "type": "manager",
          "state": "submitted",
          "submit_deadline": "2025-06-20T00:00:00.000Z",
          "share_deadline": "2025-06-25T00:00:00.000Z",
          "actions": {
            "view": {
              "url": "/spi/v3/review-cycles/4d6/reviews/4e5"
            }
          }
        }
      ],
      "actions": {
        "view": {
          "url": "/spi/v3/review-cycles/4d6/employees/4d4"
        },
        "share": {
          "url": "/spi/v3/review-cycles/4d6/tasks/4d3/share"
        }
      }
    }
  ]
}
```

| key                                                     | type             | description                                                                   |
| :------------------------------------------------------ | :--------------- | :---------------------------------------------------------------------------- |
| preparation\_tasks                                      | `array`          | Tasks whose forms the member must prepare as reviewing manager                |
| preparation\_tasks\[].id                                | `string`         | Review task (aggregate) SPI key, used as `:id` in the form and task endpoints |
| preparation\_tasks\[].status                            | `string`         | Form preparation status. One of: `ready`, `draft`, `not_ready`                |
| preparation\_tasks\[].review\_cycle                     | `object`         | `id`, `name`, `state`, `customization_start_date`, `customization_end_date`   |
| preparation\_tasks\[].reviewee                          | `object`         | `id` (SPI key) and `name` of the employee being reviewed                      |
| preparation\_tasks\[].reviews                           | `array`          | Customizable reviews of the task                                              |
| preparation\_tasks\[].reviews\[].id                     | `string`         | Review SPI key                                                                |
| preparation\_tasks\[].reviews\[].type                   | `string`         | One of: `self`, `manager`, `peer`, `upwards`                                  |
| preparation\_tasks\[].reviews\[].status                 | `string`         | `ready` or `draft`                                                            |
| preparation\_tasks\[].reviews\[].master\_template\_id   | `string \| null` | Master template configured for this review type                               |
| preparation\_tasks\[].reviews\[].follower\_template\_id | `string \| null` | Customized template id, `null` until customized                               |
| preparation\_tasks\[].reviews\[].update\_form\_url      | `string`         | Relative URL of the review's form endpoint                                    |
| active\_tasks                                           | `array`          | Tasks with reviews to write or view, or task-level actions                    |
| active\_tasks\[].id                                     | `string`         | Review task (aggregate) SPI key                                               |
| active\_tasks\[].state                                  | `string`         | One of: `not_started`, `in_progress`, `shared`, `signed`                      |
| active\_tasks\[].review\_cycle                          | `object`         | `id`, `name` and `state` of the cycle                                         |
| active\_tasks\[].reviewee                               | `object`         | `id` (SPI key) and `name` of the employee being reviewed                      |
| active\_tasks\[].reviews                                | `array`          | Reviews assigned to the member as reviewer                                    |
| active\_tasks\[].reviews\[].id                          | `string`         | Review SPI key                                                                |
| active\_tasks\[].reviews\[].type                        | `string`         | One of: `self`, `manager`, `peer`, `upwards`                                  |
| active\_tasks\[].reviews\[].state                       | `string`         | One of: `not_started`, `draft`, `submitted`                                   |
| active\_tasks\[].reviews\[].submit\_deadline            | `string \| null` | ISO 8601 submission deadline                                                  |
| active\_tasks\[].reviews\[].share\_deadline             | `string \| null` | ISO 8601 share deadline                                                       |
| active\_tasks\[].reviews\[].actions                     | `object`         | `view.url` always; `write.url` while the review can still be edited           |
| active\_tasks\[].actions                                | `object`         | Optional. Any of `view.url`, `share.url`, `sign.url`                          |

## Error responses

Error bodies come in three shapes. **400** validation errors are a JSON object keyed by the invalid parameter, e.g. `{"limit": {"code": "number.max", "message": "\"limit\" must be less than or equal to 200"}}`. **401** and **403** are plain-text bodies, e.g. `Required scopes missing: ["r_reviews"]`, or `Forbidden` when the member lacks permission. **404** is JSON, e.g. `{"message": "Review cycle not found"}`.

| Status  | Condition                                                                                             |
| :------ | :---------------------------------------------------------------------------------------------------- |
| **400** | `reviewCycleId` is not a valid SPI key                                                                |
| **401** | Missing or invalid token                                                                              |
| **403** | Missing `r_reviews` scope, account token without `member_id`, or the member cannot view review cycles |
| **404** | The review cycle does not exist in the account or is archived or deleted                              |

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
    "/review-cycles/{reviewCycleId}/tasks": {
      "get": {
        "summary": "/review-cycles/:reviewCycleId/tasks",
        "description": "Returns the caller's own review tasks in a cycle, split into preparation tasks (forms the caller must prepare as reviewing manager) and active tasks (reviews to write or view, and share/sign actions). Required scope: `r_reviews`. Requires a user token, or an account token with `member_id`; an account token without `member_id` gets `403`. The caller must be able to view review cycles: either the `View review cycles` permission (global or scoped), or `View employee directory` in an account with performance reviews enabled.\n\nIf the member has no linked employee record both arrays are empty.",
        "operationId": "performance-review-tasks-list",
        "parameters": [
          {
            "name": "reviewCycleId",
            "in": "path",
            "required": true,
            "description": "Review cycle SPI key (hexadecimal)",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "member_id",
            "in": "query",
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) whose tasks are returned. Without it the request gets `403`. Ignored for user tokens.",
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
                    "value": "{\n    \"preparation_tasks\": [\n        {\n            \"id\": \"4d4\",\n            \"status\": \"not_ready\",\n            \"review_cycle\": {\n                \"id\": \"4d6\",\n                \"name\": \"Mid-year Review 2025\",\n                \"state\": \"in_preparation\",\n                \"customization_start_date\": \"2025-05-01T00:00:00.000Z\",\n                \"customization_end_date\": \"2025-05-15T00:00:00.000Z\"\n            },\n            \"reviewee\": {\n                \"id\": \"4d5\",\n                \"name\": \"Doe, Jane\"\n            },\n            \"reviews\": [\n                {\n                    \"id\": \"4d5\",\n                    \"type\": \"self\",\n                    \"status\": \"draft\",\n                    \"master_template_id\": \"2000\",\n                    \"follower_template_id\": null,\n                    \"update_form_url\": \"/spi/v3/review-cycles/4d6/tasks/4d4/forms/self\"\n                },\n                {\n                    \"id\": \"4d6\",\n                    \"type\": \"manager\",\n                    \"status\": \"draft\",\n                    \"master_template_id\": \"3001\",\n                    \"follower_template_id\": null,\n                    \"update_form_url\": \"/spi/v3/review-cycles/4d6/tasks/4d4/forms/manager\"\n                }\n            ]\n        }\n    ],\n    \"active_tasks\": [\n        {\n            \"id\": \"4d3\",\n            \"state\": \"in_progress\",\n            \"review_cycle\": {\n                \"id\": \"4d6\",\n                \"name\": \"Mid-year Review 2025\",\n                \"state\": \"in_preparation\"\n            },\n            \"reviewee\": {\n                \"id\": \"4d4\",\n                \"name\": \"Brown, Alex\"\n            },\n            \"reviews\": [\n                {\n                    \"id\": \"4e5\",\n                    \"type\": \"manager\",\n                    \"state\": \"submitted\",\n                    \"submit_deadline\": \"2025-06-20T00:00:00.000Z\",\n                    \"share_deadline\": \"2025-06-25T00:00:00.000Z\",\n                    \"actions\": {\n                        \"view\": {\n                            \"url\": \"/spi/v3/review-cycles/4d6/reviews/4e5\"\n                        }\n                    }\n                }\n            ],\n            \"actions\": {\n                \"view\": {\n                    \"url\": \"/spi/v3/review-cycles/4d6/employees/4d4\"\n                },\n                \"share\": {\n                    \"url\": \"/spi/v3/review-cycles/4d6/tasks/4d3/share\"\n                }\n            }\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "preparation_tasks": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "description": "Review task (aggregate) SPI key"
                          },
                          "status": {
                            "type": "string",
                            "enum": [
                              "ready",
                              "draft",
                              "not_ready"
                            ],
                            "description": "Form preparation status"
                          },
                          "review_cycle": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "description": "Review cycle SPI key"
                              },
                              "name": {
                                "type": "string"
                              },
                              "state": {
                                "type": "string",
                                "enum": [
                                  "draft",
                                  "scheduled",
                                  "in_preparation",
                                  "active",
                                  "ended"
                                ]
                              },
                              "customization_start_date": {
                                "type": "string",
                                "nullable": true,
                                "format": "date-time"
                              },
                              "customization_end_date": {
                                "type": "string",
                                "nullable": true,
                                "format": "date-time"
                              }
                            }
                          },
                          "reviewee": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "description": "Employee SPI key"
                              },
                              "name": {
                                "type": "string",
                                "description": "Employee name, formatted as `Lastname, Firstname`"
                              }
                            }
                          },
                          "reviews": {
                            "type": "array",
                            "items": {
                              "type": "object",
                              "properties": {
                                "id": {
                                  "type": "string",
                                  "description": "Review SPI key"
                                },
                                "type": {
                                  "type": "string",
                                  "enum": [
                                    "self",
                                    "manager",
                                    "peer",
                                    "upwards"
                                  ],
                                  "description": "Review type"
                                },
                                "status": {
                                  "type": "string",
                                  "enum": [
                                    "ready",
                                    "draft"
                                  ],
                                  "description": "Form status: `ready` once the review's form has been finalized, otherwise `draft`"
                                },
                                "master_template_id": {
                                  "type": "string",
                                  "nullable": true,
                                  "description": "Id of the master template configured for this review type in the cycle"
                                },
                                "follower_template_id": {
                                  "type": "string",
                                  "nullable": true,
                                  "description": "Id of the follower (customized) template for this review, or `null` if the form has not been customized"
                                },
                                "update_form_url": {
                                  "type": "string",
                                  "description": "Relative URL of the form endpoint for this review (GET to read, PUT to customize)"
                                }
                              }
                            },
                            "description": "Reviews whose forms the manager may customize"
                          }
                        }
                      },
                      "description": "Tasks where the caller, as the reviewing manager, must prepare the review forms"
                    },
                    "active_tasks": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "description": "Review task (aggregate) SPI key"
                          },
                          "state": {
                            "type": "string",
                            "enum": [
                              "not_started",
                              "in_progress",
                              "shared",
                              "signed"
                            ]
                          },
                          "review_cycle": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "description": "Review cycle SPI key"
                              },
                              "name": {
                                "type": "string"
                              },
                              "state": {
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
                          "reviewee": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "description": "Employee SPI key"
                              },
                              "name": {
                                "type": "string",
                                "description": "Employee name, formatted as `Lastname, Firstname`"
                              }
                            }
                          },
                          "reviews": {
                            "type": "array",
                            "items": {
                              "type": "object",
                              "properties": {
                                "id": {
                                  "type": "string",
                                  "description": "Review SPI key"
                                },
                                "type": {
                                  "type": "string",
                                  "enum": [
                                    "self",
                                    "manager",
                                    "peer",
                                    "upwards"
                                  ]
                                },
                                "state": {
                                  "type": "string",
                                  "enum": [
                                    "not_started",
                                    "draft",
                                    "submitted"
                                  ]
                                },
                                "submit_deadline": {
                                  "type": "string",
                                  "nullable": true,
                                  "format": "date-time"
                                },
                                "share_deadline": {
                                  "type": "string",
                                  "nullable": true,
                                  "format": "date-time"
                                },
                                "actions": {
                                  "type": "object",
                                  "properties": {
                                    "view": {
                                      "type": "object",
                                      "properties": {
                                        "url": {
                                          "type": "string",
                                          "description": "Relative URL"
                                        }
                                      }
                                    },
                                    "write": {
                                      "type": "object",
                                      "properties": {
                                        "url": {
                                          "type": "string",
                                          "description": "Relative URL"
                                        }
                                      }
                                    }
                                  }
                                }
                              }
                            },
                            "description": "Reviews assigned to the caller as reviewer"
                          },
                          "actions": {
                            "type": "object",
                            "properties": {
                              "view": {
                                "type": "object",
                                "properties": {
                                  "url": {
                                    "type": "string",
                                    "description": "Relative URL"
                                  }
                                }
                              },
                              "share": {
                                "type": "object",
                                "properties": {
                                  "url": {
                                    "type": "string",
                                    "description": "Relative URL"
                                  }
                                }
                              },
                              "sign": {
                                "type": "object",
                                "properties": {
                                  "url": {
                                    "type": "string",
                                    "description": "Relative URL"
                                  }
                                }
                              }
                            },
                            "description": "Task-level actions available to the caller; omitted when none"
                          }
                        }
                      },
                      "description": "Tasks where the caller has a review to write or view, or a task-level action"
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
                    "value": "{\n    \"reviewCycleId\": {\n        \"code\": \"spiKey.format\",\n        \"message\": \"\\\"reviewCycleId\\\" must be a valid spi key\"\n    }\n}"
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
          },
          "404": {
            "description": "404",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"message\": \"Review cycle not found\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "message": {
                      "type": "string"
                    },
                    "code": {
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