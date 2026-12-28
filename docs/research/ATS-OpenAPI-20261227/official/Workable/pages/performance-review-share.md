---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/tasks/:id/share

Shares an employee's performance review with them. Required scope: `w_reviews`.

> 🚧 This endpoint uses the `w_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter (the share is recorded against that member). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The caller must be one of the following:

* the aggregate's manager
* someone above the reviewee or the manager in the reporting line
* a member with permission to manage review cycles. If the reviewee also has that permission, the caller must additionally be in the reviewee's or the manager's reporting line

Shares the review aggregate with the reviewee. The aggregate is the whole set of the employee's reviews in the cycle. After sharing, the reviewee is asked to sign (when signing is enabled) and a performance meeting can be scheduled. There is no request body.

Preconditions:

* The aggregate is not already shared, and the cycle is not `archived`.
* If the cycle has a share start date, it must have passed.
* If the cycle has no share start date, the **manager review** must be submitted. In cycles without a manager review, at least one **peer or upward review** must be submitted instead.
* Callers without the review cycle management permission can share only while the cycle is `active` or within the share deadline. Members with that permission are exempt from the cycle-state and deadline checks.

## Results

Returns `200` with the updated employee aggregate. The shape is the same as [GET /review-cycles/:reviewCycleId/employees/:employeeId](https://workable.readme.io/reference/performance-review-employee-aggregate), and `reviews` contains only the reviews visible to the caller.

```json
{
  "id": "4d3",
  "status": "ready",
  "state": "shared",
  "review_cycle": {
    "id": "4d3",
    "name": "Annual Review 2024",
    "state": "active",
    "customization_start_date": "2024-10-01T00:00:00.000Z",
    "customization_end_date": "2024-10-15T00:00:00.000Z"
  },
  "reviewee": {
    "id": "4d4",
    "name": "Jane Doe"
  },
  "manager": {
    "id": "4d3",
    "name": "John Smith"
  },
  "reviews": [
    {
      "review": {
        "id": "4d4",
        "type": "manager",
        "status": "ready",
        "master_template_id": "1001",
        "follower_template_id": null,
        "update_form_url": "/spi/v3/review-cycles/4d3/tasks/4d3/forms/manager",
        "state": "submitted",
        "submit_deadline": "2024-11-20T00:00:00.000Z",
        "share_deadline": "2024-11-25T00:00:00.000Z",
        "write_url": null
      },
      "questionnaire": {
        "template_id": "2",
        "overall_rating": 4,
        "sections": [
          {
            "id": "2501299e-4332-59e9-8979-93bdc5aceaa9",
            "name": "<p>Goals</p>",
            "rating": 4,
            "questions": [
              {
                "id": "2501297d-e22b-5f57-bbeb-21490ee0c212",
                "body": "<p>What progress has the employee made toward their goals?</p>",
                "position": 0,
                "section_id": "2501299e-4332-59e9-8979-93bdc5aceaa9",
                "answer": "Delivered three major projects on time.",
                "type": "paragraph"
              }
            ]
          }
        ]
      }
    }
  ]
}
```

| key           | type     | description                                                                 |
| :------------ | :------- | :-------------------------------------------------------------------------- |
| id            | `string` | Review aggregate (task) id                                                  |
| status        | `string` | Preparation status: `not_ready`, `draft` or `ready`                         |
| state         | `string` | `not_started`, `in_progress`, `shared` or `signed`                          |
| review\_cycle | `object` | `id`, `name`, `state`, `customization_start_date`, `customization_end_date` |
| reviewee      | `object` | `id`, `name`                                                                |
| manager       | `object` | `id`, `name`, or `null`                                                     |
| reviews       | `array`  | Reviews with their questionnaires and answers                               |

## Error responses

All business-rule errors return `{"message": "...", "code": "..."}`.

| Status  | Condition                                                                                                                               |
| :------ | :-------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | `review_aggregate.already_shared`: the aggregate is already shared                                                                      |
| **400** | `review_aggregate.share_in_archived_review_cycle`: the cycle is archived                                                                |
| **400** | `review_aggregate.share_before_share_start_date`: the share start date has not been reached                                             |
| **400** | `review_aggregate.cannot_be_shared`: the manager review (or a peer/upward review, for cycles without a manager review) is not submitted |
| **400** | `review_aggregate.share_in_inactive_review_cycle`: the cycle is not active and the share deadline has passed (non-admins)               |
| **400** | `review_aggregate.share_after_share_deadline`: the share deadline has passed (non-admins)                                               |
| **401** | Missing or invalid token                                                                                                                |
| **403** | Missing `w_reviews` scope, account token without `member_id`, or the caller cannot share this aggregate                                 |
| **404** | `{"message": "Review aggregate not found"}`: the task does not exist, is deleted, or belongs to a different review cycle                |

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
    "/review-cycles/{reviewCycleId}/tasks/{id}/share": {
      "put": {
        "summary": "/review-cycles/:reviewCycleId/tasks/:id/share",
        "description": "Shares an employee's review aggregate (all of their reviews in the cycle) with the reviewee. Required scope: `w_reviews`. Requires a user token, or an account token with `member_id` (the share is recorded against that member; an account token without `member_id` gets `403`). The caller must be the aggregate's manager, someone above the reviewee or the manager in the reporting line, or has the permission to manage review cycles. No request body.\n\nThe aggregate must not already be shared and the cycle must not be archived. If the cycle has a share start date it must have passed; otherwise the manager review (or, in cycles without a manager review, at least one peer or upward review) must be submitted. Non-admins can only share while the cycle is active or before the share deadline.",
        "operationId": "performance-review-share",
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
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) on whose behalf the aggregate is shared. Without it the request gets `403`. Ignored for user tokens.",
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
                    "value": "{\n    \"id\": \"4d3\",\n    \"status\": \"ready\",\n    \"state\": \"shared\",\n    \"review_cycle\": {\n        \"id\": \"4d3\",\n        \"name\": \"Annual Review 2024\",\n        \"state\": \"active\",\n        \"customization_start_date\": \"2024-10-01T00:00:00.000Z\",\n        \"customization_end_date\": \"2024-10-15T00:00:00.000Z\"\n    },\n    \"reviewee\": {\n        \"id\": \"4d4\",\n        \"name\": \"Jane Doe\"\n    },\n    \"manager\": {\n        \"id\": \"4d3\",\n        \"name\": \"John Smith\"\n    },\n    \"reviews\": [\n        {\n            \"review\": {\n                \"id\": \"4d4\",\n                \"type\": \"manager\",\n                \"status\": \"ready\",\n                \"master_template_id\": \"1001\",\n                \"follower_template_id\": null,\n                \"update_form_url\": \"/spi/v3/review-cycles/4d3/tasks/4d3/forms/manager\",\n                \"state\": \"submitted\",\n                \"submit_deadline\": \"2024-11-20T00:00:00.000Z\",\n                \"share_deadline\": \"2024-11-25T00:00:00.000Z\",\n                \"write_url\": null\n            },\n            \"questionnaire\": {\n                \"template_id\": \"2\",\n                \"overall_rating\": 4,\n                \"sections\": [\n                    {\n                        \"id\": \"2501299e-4332-59e9-8979-93bdc5aceaa9\",\n                        \"name\": \"<p>Goals</p>\",\n                        \"rating\": 4,\n                        \"questions\": [\n                            {\n                                \"id\": \"2501297d-e22b-5f57-bbeb-21490ee0c212\",\n                                \"body\": \"<p>What progress has the employee made toward their goals?</p>\",\n                                \"position\": 0,\n                                \"section_id\": \"2501299e-4332-59e9-8979-93bdc5aceaa9\",\n                                \"answer\": \"Delivered three major projects on time.\",\n                                \"type\": \"paragraph\"\n                            }\n                        ]\n                    }\n                ]\n            }\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "description": "Review aggregate (task) id"
                    },
                    "status": {
                      "type": "string",
                      "enum": [
                        "not_ready",
                        "draft",
                        "ready"
                      ],
                      "description": "Preparation (form customization) status"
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
                          "type": "string"
                        },
                        "name": {
                          "type": "string"
                        },
                        "state": {
                          "type": "string"
                        },
                        "customization_start_date": {
                          "type": [
                            "string",
                            "null"
                          ],
                          "format": "date-time"
                        },
                        "customization_end_date": {
                          "type": [
                            "string",
                            "null"
                          ],
                          "format": "date-time"
                        }
                      }
                    },
                    "reviewee": {
                      "type": "object",
                      "properties": {
                        "id": {
                          "type": "string"
                        },
                        "name": {
                          "type": "string"
                        }
                      }
                    },
                    "manager": {
                      "type": [
                        "object",
                        "null"
                      ],
                      "properties": {
                        "id": {
                          "type": "string"
                        },
                        "name": {
                          "type": "string"
                        }
                      }
                    },
                    "reviews": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "review": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "description": "Review id"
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
                              "status": {
                                "type": "string",
                                "enum": [
                                  "draft",
                                  "ready"
                                ],
                                "description": "Preparation status of the review form"
                              },
                              "master_template_id": {
                                "type": [
                                  "string",
                                  "null"
                                ],
                                "description": "Master template configured on the cycle for this review type"
                              },
                              "follower_template_id": {
                                "type": [
                                  "string",
                                  "null"
                                ],
                                "description": "Per-employee customized (follower) template id, `null` when the master template is used"
                              },
                              "update_form_url": {
                                "type": "string",
                                "description": "Relative URL of the form endpoint for this review"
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
                                "type": [
                                  "string",
                                  "null"
                                ],
                                "format": "date-time"
                              },
                              "share_deadline": {
                                "type": [
                                  "string",
                                  "null"
                                ],
                                "format": "date-time"
                              },
                              "write_url": {
                                "type": [
                                  "string",
                                  "null"
                                ],
                                "description": "Relative URL to submit answers; only set when the caller is the reviewer and the review is not yet submitted"
                              }
                            }
                          },
                          "questionnaire": {
                            "type": "object",
                            "properties": {
                              "template_id": {
                                "type": [
                                  "string",
                                  "null"
                                ]
                              },
                              "overall_rating": {
                                "type": [
                                  "number",
                                  "null"
                                ]
                              },
                              "sections": {
                                "type": "array",
                                "items": {
                                  "type": "object",
                                  "properties": {
                                    "id": {
                                      "type": "string"
                                    },
                                    "name": {
                                      "type": "string"
                                    },
                                    "rating": {
                                      "type": [
                                        "number",
                                        "null"
                                      ]
                                    },
                                    "questions": {
                                      "type": "array",
                                      "items": {
                                        "type": "object",
                                        "properties": {
                                          "id": {
                                            "type": "string"
                                          },
                                          "body": {
                                            "type": "string"
                                          },
                                          "position": {
                                            "type": "integer"
                                          },
                                          "section_id": {
                                            "type": "string"
                                          },
                                          "answer": {
                                            "type": [
                                              "string",
                                              "null"
                                            ]
                                          },
                                          "type": {
                                            "type": "string"
                                          },
                                          "metadata": {
                                            "type": "object"
                                          },
                                          "choices": {
                                            "type": "array",
                                            "items": {
                                              "type": "string"
                                            },
                                            "description": "Selected choices (labels when the question defines choice labels)"
                                          }
                                        }
                                      }
                                    }
                                  }
                                }
                              }
                            }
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
                    "value": "{\n    \"message\": \"Cannot share review aggregate before manager review is submitted\",\n    \"code\": \"review_aggregate.cannot_be_shared\"\n}"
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