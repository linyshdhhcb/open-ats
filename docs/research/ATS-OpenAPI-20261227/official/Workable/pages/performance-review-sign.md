---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/tasks/:id/sign

Signs a shared performance review as the reviewee or the manager. Required scope: `w_reviews`.

> 🚧 This endpoint uses the `w_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter, whose employee is either the **reviewee** or the aggregate's **manager**. An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`, and no other role can sign, including admins.

Records the caller's signature on the review aggregate. If the caller is the reviewee, the employee signature is recorded. If the caller is the manager, the manager signature is recorded. The aggregate moves to `signed` once both have signed. There is no request body.

Preconditions:

* The cycle has signing enabled (it has a sign deadline) and is not `archived`.
* The aggregate has been [shared](https://workable.readme.io/reference/performance-review-share).
* The aggregate is not fully signed, and the caller has not already signed it.
* The sign deadline has not passed.
* If the cycle requires an employee meeting, a meeting has been scheduled.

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

See [PUT /review-cycles/:reviewCycleId/tasks/:id/share](https://workable.readme.io/reference/performance-review-share) for the field reference.

## Error responses

All business-rule errors return `{"message": "...", "code": "..."}`.

| Status  | Condition                                                                                                                                                           |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **400** | `review_aggregate.cannot_be_signed`: the cycle does not have signing enabled, the aggregate is not shared, or an employee meeting is required but none is scheduled |
| **400** | `review_aggregate.already_signed`: the aggregate is fully signed, or the caller (as manager or as reviewee) has already signed                                      |
| **400** | `review_aggregate.sign_in_archived_review_cycle`: the cycle is archived                                                                                             |
| **400** | `review_aggregate.sign_in_inactive_review_cycle`: the cycle is not active and the sign deadline has passed                                                          |
| **400** | `review_aggregate.sign_after_sign_deadline`: the sign deadline has passed                                                                                           |
| **401** | Missing or invalid token                                                                                                                                            |
| **403** | Missing `w_reviews` scope, account token without `member_id`, or the caller is neither the reviewee nor the manager                                                 |
| **404** | `{"message": "Review aggregate not found"}`: the task does not exist, is deleted, or belongs to a different review cycle                                            |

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
    "/review-cycles/{reviewCycleId}/tasks/{id}/sign": {
      "put": {
        "summary": "/review-cycles/:reviewCycleId/tasks/:id/sign",
        "description": "Signs a shared review aggregate on behalf of the caller, as the reviewee or as the manager. Required scope: `w_reviews`. Requires a user token, or an account token with `member_id`, whose employee is the reviewee or the aggregate's manager (an account token without `member_id` gets `403`). No request body.\n\nThe cycle must have signing enabled (a sign deadline) and must not be archived; the aggregate must already be shared and not yet signed by the caller; signing is rejected after the sign deadline and, when the cycle requires an employee meeting, until a meeting is scheduled. The aggregate becomes `signed` once both the reviewee and the manager have signed.",
        "operationId": "performance-review-sign",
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
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) whose employee is the reviewee or the aggregate's manager. Without it the request gets `403`. Ignored for user tokens.",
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
                    "value": "{\n    \"message\": \"Cannot sign a review aggregate that is not shared\",\n    \"code\": \"review_aggregate.cannot_be_signed\"\n}"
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