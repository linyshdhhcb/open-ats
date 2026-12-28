---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType

Replaces the review form of one review type for an employee's preparation task. Required scope: `w_reviews`.

> 🚧 This endpoint uses the `w_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter (the edit is recorded against that member). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. `member_id` is ignored for user tokens. The caller must be one of the following:

* the reviewee's manager, directly or higher up the reporting line
* the manager assigned to the review aggregate
* a member with permission to manage review cycles

Sets the questionnaire that reviewers of one review type answer for this employee. The first update creates a per-employee **follower template** of the cycle's master template for that review type, and later updates change it. The master template's own sections are always kept: the sections you send are added to them, and each call replaces the sections added by the previous call. Use [GET /review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType](https://workable.readme.io/reference/performance-review-form-get) to read the current form.

Preconditions:

* The cycle must allow customization of `reviewType`, and the task must contain at least one review of that type.
* In an `active` cycle, you cannot edit a form that has already been marked as ready.

After the update, the task is **marked as ready automatically** once every customizable review type of the task has a customized form. Otherwise it stays in `draft`, and you can mark it ready with [PUT /review-cycles/:reviewCycleId/tasks/:id](https://workable.readme.io/reference/performance-review-task-update).

## Path parameters

| key           | description                                 |
| :------------ | :------------------------------------------ |
| reviewCycleId | Review cycle id                             |
| id            | Task (review aggregate) id                  |
| reviewType    | One of `self`, `manager`, `peer`, `upwards` |

## Request body

```json
{
  "questionnaire": {
    "sections": [
      {
        "body": "Goals",
        "position": 0,
        "questions": [
          {
            "body": "What progress has the employee made toward their goals?",
            "position": 0,
            "type": "paragraph"
          },
          {
            "body": "Overall rating",
            "position": 1,
            "type": "star_rated",
            "metadata": {
              "mandatory": true,
              "semantic_type": "overall_rating"
            }
          }
        ]
      }
    ]
  }
}
```

The request rejects unknown keys.

| key                                                                     | type      | description                                                                                                                                                                                                                                                                  |
| :---------------------------------------------------------------------- | :-------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| questionnaire.sections                                                  | `array`   | Ordered list of sections (required, may be empty)                                                                                                                                                                                                                            |
| questionnaire.sections\[].id                                            | `string`  | Optional section id (UUID)                                                                                                                                                                                                                                                   |
| questionnaire.sections\[].body                                          | `string`  | Section title / header text (required)                                                                                                                                                                                                                                       |
| questionnaire.sections\[].position                                      | `integer` | Order of the section (≥ 0). Defaults to the section's index when omitted                                                                                                                                                                                                     |
| questionnaire.sections\[].questions                                     | `array`   | Ordered list of questions (required)                                                                                                                                                                                                                                         |
| questionnaire.sections\[].questions\[].id                               | `string`  | Optional question id (UUID)                                                                                                                                                                                                                                                  |
| questionnaire.sections\[].questions\[].body                             | `string`  | Question text (required)                                                                                                                                                                                                                                                     |
| questionnaire.sections\[].questions\[].position                         | `integer` | Order of the question within the section (≥ 0). Defaults to the question's index when omitted                                                                                                                                                                                |
| questionnaire.sections\[].questions\[].type                             | `string`  | Question type. Accepts snake\_case (e.g. `star_rated`) or PascalCase (e.g. `StarRated`). One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated` |
| questionnaire.sections\[].questions\[].metadata.mandatory               | `boolean` | Whether an answer is required on submission                                                                                                                                                                                                                                  |
| questionnaire.sections\[].questions\[].metadata.semantic\_type          | `string`  | Semantic role of the question. Accepts snake\_case or PascalCase. One of: `section_rating`, `overall_rating`                                                                                                                                                                 |
| questionnaire.sections\[].questions\[].metadata.rating\_options         | `object`  | Map of rating value to label                                                                                                                                                                                                                                                 |
| questionnaire.sections\[].questions\[].metadata.answer\_options.choices | `object`  | Map of choice key to label                                                                                                                                                                                                                                                   |

## Results

Returns `200` with the updated reviews of the requested type and the resulting task status.

```json
{
  "reviews": [
    {
      "id": "4d6",
      "type": "manager",
      "status": "ready",
      "master_template_id": "3001",
      "follower_template_id": "spi-manager-follower-template",
      "update_form_url": "/spi/v3/review-cycles/4d6/tasks/4d4/forms/manager"
    }
  ],
  "status": "ready"
}
```

| key                               | type     | description                                                                                                    |
| :-------------------------------- | :------- | :------------------------------------------------------------------------------------------------------------- |
| reviews\[].id                     | `string` | Review id                                                                                                      |
| reviews\[].type                   | `string` | Review type                                                                                                    |
| reviews\[].status                 | `string` | `draft` or `ready`                                                                                             |
| reviews\[].master\_template\_id   | `string` | Master template the follower template derives from                                                             |
| reviews\[].follower\_template\_id | `string` | The employee's customized template                                                                             |
| reviews\[].update\_form\_url      | `string` | Relative URL of this endpoint for the review                                                                   |
| status                            | `string` | `ready` when all customizable reviews of the task have a form and the task was marked ready, otherwise `draft` |

## Error responses

| Status  | Condition                                                                                                                                                                                                    |
| :------ | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | Validation failed (missing `questionnaire` or `sections`, missing `body`, invalid `type` / `semantic_type`, non-UUID `id`, unknown fields, invalid `reviewType`). The body is keyed by field                 |
| **400** | `{"message": "Review form cannot be customized"}`: the cycle does not allow customization of this review type                                                                                                |
| **400** | `{"message": "Review form cannot be edited once marked ready in an active cycle"}`                                                                                                                           |
| **401** | Missing or invalid token                                                                                                                                                                                     |
| **403** | Missing `w_reviews` scope, account token without `member_id`, or the caller is not allowed to edit this employee's review forms                                                                              |
| **404** | `Review aggregate not found` (unknown task or task of another cycle), `Review not found` (the task has no review of `reviewType`), or `Review cycle type not found`                                          |
| **409** | `{"message": "Sorry, a version mismatch error occurred. Please refresh the page and try again.", "errorCode": "aggregate_request_version_mismatch"}`: the form was changed elsewhere since it was last saved |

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
    "/review-cycles/{reviewCycleId}/tasks/{id}/forms/{reviewType}": {
      "put": {
        "summary": "/review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType",
        "description": "Sets the employee-specific sections of the review form of the given review type for one employee's preparation task, creating or updating a per-employee follower template of the cycle's master template. The master template's own sections are kept; each call replaces the sections added by the previous one. Required scope: `w_reviews`. Requires a user token, or an account token with `member_id` (the edit is recorded against that member; an account token without `member_id` gets `403`). The caller must be the reviewee's manager (direct or higher up the reporting line), the aggregate's assigned manager, or have the permission to manage review cycles.\n\nThe cycle must allow customization of this review type. In an active cycle, a form that has already been marked ready cannot be edited. When every customizable review of the task has a customized form after the update, the task is automatically marked as ready (`status: ready`).",
        "operationId": "performance-review-form-update",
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
            "name": "reviewType",
            "in": "path",
            "required": true,
            "description": "Type of review whose form is replaced",
            "schema": {
              "type": "string",
              "enum": [
                "self",
                "manager",
                "peer",
                "upwards"
              ]
            }
          },
          {
            "name": "member_id",
            "in": "query",
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) making the edit. Without it the request gets `403`. Ignored for user tokens.",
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
                  "questionnaire"
                ],
                "properties": {
                  "questionnaire": {
                    "type": "object",
                    "required": [
                      "sections"
                    ],
                    "additionalProperties": false,
                    "properties": {
                      "sections": {
                        "type": "array",
                        "items": {
                          "type": "object",
                          "required": [
                            "body",
                            "questions"
                          ],
                          "additionalProperties": false,
                          "properties": {
                            "id": {
                              "type": "string",
                              "format": "uuid",
                              "description": "Optional section id (UUID)"
                            },
                            "body": {
                              "type": "string",
                              "description": "Section title / header text (HTML allowed)"
                            },
                            "position": {
                              "type": "integer",
                              "minimum": 0,
                              "description": "Order of the section. Defaults to the section's index when omitted."
                            },
                            "questions": {
                              "type": "array",
                              "items": {
                                "type": "object",
                                "required": [
                                  "body"
                                ],
                                "additionalProperties": false,
                                "properties": {
                                  "id": {
                                    "type": "string",
                                    "format": "uuid",
                                    "description": "Optional question id (UUID)"
                                  },
                                  "body": {
                                    "type": "string",
                                    "description": "Question text (HTML allowed)"
                                  },
                                  "position": {
                                    "type": "integer",
                                    "minimum": 0,
                                    "description": "Order of the question within the section. Defaults to the question's index when omitted."
                                  },
                                  "type": {
                                    "type": "string",
                                    "description": "Question type. One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated`. PascalCase equivalents (e.g. `StarRated`) are also accepted."
                                  },
                                  "metadata": {
                                    "type": [
                                      "object",
                                      "null"
                                    ],
                                    "additionalProperties": false,
                                    "description": "Question metadata",
                                    "properties": {
                                      "mandatory": {
                                        "type": "boolean",
                                        "description": "Whether an answer is required on submission"
                                      },
                                      "semantic_type": {
                                        "type": "string",
                                        "description": "One of: `section_rating`, `overall_rating` (PascalCase `SectionRating`, `OverallRating` also accepted)"
                                      },
                                      "rating_options": {
                                        "type": "object",
                                        "additionalProperties": {
                                          "type": "string"
                                        },
                                        "description": "Map of rating value to label"
                                      },
                                      "answer_options": {
                                        "type": "object",
                                        "properties": {
                                          "choices": {
                                            "type": "object",
                                            "additionalProperties": {
                                              "type": "string"
                                            },
                                            "description": "Map of choice key to label"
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
              "example": {
                "questionnaire": {
                  "sections": [
                    {
                      "body": "Goals",
                      "position": 0,
                      "questions": [
                        {
                          "body": "What progress has the employee made toward their goals?",
                          "position": 0,
                          "type": "paragraph"
                        },
                        {
                          "body": "Overall rating",
                          "position": 1,
                          "type": "star_rated",
                          "metadata": {
                            "mandatory": true,
                            "semantic_type": "overall_rating"
                          }
                        }
                      ]
                    }
                  ]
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
                    "value": "{\n    \"reviews\": [\n        {\n            \"id\": \"4d6\",\n            \"type\": \"manager\",\n            \"status\": \"ready\",\n            \"master_template_id\": \"3001\",\n            \"follower_template_id\": \"spi-manager-follower-template\",\n            \"update_form_url\": \"/spi/v3/review-cycles/4d6/tasks/4d4/forms/manager\"\n        }\n    ],\n    \"status\": \"ready\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "reviews": {
                      "type": "array",
                      "description": "The updated reviews of the requested type",
                      "items": {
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
                          }
                        }
                      }
                    },
                    "status": {
                      "type": "string",
                      "enum": [
                        "draft",
                        "ready"
                      ],
                      "description": "`ready` when all customizable reviews of the task now have a form and the task was marked ready, otherwise `draft`"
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
                    "value": "{\n    \"message\": \"Review form cannot be customized\"\n}"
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
          },
          "409": {
            "description": "The follower template changed in the template registry since it was last saved (concurrent edit)",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"statusCode\": 409,\n    \"error\": \"Conflict\",\n    \"message\": \"Sorry, a version mismatch error occurred. Please refresh the page and try again.\",\n    \"errorCode\": \"aggregate_request_version_mismatch\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "statusCode": {
                      "type": "integer"
                    },
                    "error": {
                      "type": "string"
                    },
                    "message": {
                      "type": "string"
                    },
                    "errorCode": {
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