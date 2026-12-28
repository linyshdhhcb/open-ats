---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/reviews/:id

Saves or submits the caller's answers to a performance review. Required scope: `w_reviews`.

> 🚧 This endpoint uses the `w_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter, whose employee is the **reviewer** of the review. For a self review, that is the reviewee. For a manager review, it is the manager. For peer and upward reviews, it is the assigned reviewer. An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`.

Use [GET /review-cycles/:reviewCycleId/reviews/:id](https://workable.readme.io/reference/performance-review-answers-get) to read the questionnaire and its question ids. The `write_url` returned there and by the [tasks endpoint](https://workable.readme.io/reference/performance-review-tasks-list) points to this endpoint.

Preconditions:

* The review cycle must be `active`.
* The review must not be `submitted` yet.

Only the questions listed in `answers` are changed, and existing answers to other questions are kept. With `action: "save"` the review is stored as `draft`. With `action: "submit"` it moves to `submitted` and can no longer be edited. Submitting is rejected when any of these is true:

* a mandatory question is unanswered
* rating is enabled for the review type and no overall rating is provided, either through `rating` or the overall-rating question

## Request body

```json
{
  "action": "submit",
  "rating": 4,
  "answers": [
    {
      "question_id": "2501297d-e22b-5f57-bbeb-21490ee0c212",
      "answer": "Delivered three major projects on time."
    },
    {
      "question_id": "2501297b-1920-5e4c-b21b-fc3caf56b195",
      "choices": ["4"]
    },
    {
      "question_id": "2501297b-1920-5e4c-b21b-fc3caf56b335",
      "choices": ["4"]
    }
  ]
}
```

| key                     | type                | description                                                                                                                                              |
| :---------------------- | :------------------ | :------------------------------------------------------------------------------------------------------------------------------------------------------- |
| action                  | `string`            | `save` (store as draft) or `submit` (store and submit) (required)                                                                                        |
| rating                  | `integer`           | Overall rating of the review. Optional, may be `null`. When omitted, the choice of the overall-rating question is used                                   |
| answers                 | `array`             | Answers to apply (required, may be empty)                                                                                                                |
| answers\[].question\_id | `string`            | UUID of a question of this review's questionnaire (required)                                                                                             |
| answers\[].answer       | `string`            | Free-text answer. HTML tags are stripped. `null` or `""` clears the answer                                                                               |
| answers\[].choices      | `array` of `string` | Selected choice keys or rating values (e.g. `["4"]`) for rated and choice questions. For a `section_rating` question this also sets the section's rating |

## Results

Returns `200` with the review and its questionnaire, including the persisted answers. The shape is the same as [GET /review-cycles/:reviewCycleId/reviews/:id](https://workable.readme.io/reference/performance-review-answers-get). Choice values are returned as labels when the question defines choice labels. After submission, `write_url` is `null`.

```json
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
          },
          {
            "id": "2501297b-1920-5e4c-b21b-fc3caf56b195",
            "body": "<p>Section Rating</p>",
            "position": 1,
            "section_id": "2501299e-4332-59e9-8979-93bdc5aceaa9",
            "answer": null,
            "type": "numeric_rated",
            "metadata": {
              "mandatory": true,
              "semantic_type": "section_rating",
              "rating_options": {}
            },
            "choices": ["4"]
          }
        ]
      },
      {
        "id": "25012984-7b5b-57df-86ce-43d640f23610",
        "name": "<p>Overall rating</p>",
        "rating": null,
        "questions": [
          {
            "id": "2501297b-1920-5e4c-b21b-fc3caf56b335",
            "body": "<p>Overall rating</p>",
            "position": 0,
            "section_id": "25012984-7b5b-57df-86ce-43d640f23610",
            "answer": null,
            "type": "numeric_rated",
            "metadata": {
              "mandatory": true,
              "semantic_type": "overall_rating",
              "rating_options": {}
            },
            "choices": ["4"]
          }
        ]
      }
    ]
  }
}
```

| key                                            | type     | description                                                           |
| :--------------------------------------------- | :------- | :-------------------------------------------------------------------- |
| review\.state                                  | `string` | `not_started`, `draft` or `submitted`                                 |
| review\.submit\_deadline                       | `string` | Deadline for submitting the review                                    |
| review\.share\_deadline                        | `string` | Deadline for sharing the review aggregate                             |
| review\.write\_url                             | `string` | Relative URL of this endpoint, or `null` once the review is submitted |
| questionnaire.overall\_rating                  | `number` | Overall rating of the review                                          |
| questionnaire.sections\[].rating               | `number` | Section rating                                                        |
| questionnaire.sections\[].questions\[].answer  | `string` | Free-text answer                                                      |
| questionnaire.sections\[].questions\[].choices | `array`  | Selected choices                                                      |

## Error responses

| Status  | Condition                                                                                                                                                                                                                                   |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **400** | Validation failed: missing or invalid `action`, missing `answers`, non-UUID `question_id`, non-integer `rating`. The body is keyed by field, e.g. `{"action": {"code": "any.only", "message": "\"action\" must be one of [save, submit]"}}` |
| **400** | `{"message": "Question <question_id> does not belong to this review"}`                                                                                                                                                                      |
| **400** | `{"message": "Notes cannot be empty for submitted or shared reviews", "code": "review.notes_empty_when_submitted_or_shared"}`: submitting with unanswered mandatory questions                                                               |
| **400** | `{"message": "Rating is required for submitted or shared reviews", "code": "review.rating_value_required"}`: submitting without an overall rating when rating is enabled                                                                    |
| **401** | Missing or invalid token                                                                                                                                                                                                                    |
| **403** | Missing `w_reviews` scope, account token without `member_id`, or the caller is not the reviewer (plain-text `Forbidden`)                                                                                                                    |
| **404** | `{"message": "Review not found"}`: the review does not exist, is deleted, belongs to another cycle, or the cycle is `archived` / `deleted`                                                                                                  |
| **409** | `{"message": "Review cycle is not open for writing"}`: the cycle is not `active`                                                                                                                                                            |
| **409** | `{"message": "Review has already been submitted"}`                                                                                                                                                                                          |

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
    "/review-cycles/{reviewCycleId}/reviews/{id}": {
      "put": {
        "summary": "/review-cycles/:reviewCycleId/reviews/:id",
        "description": "Saves (as draft) or submits the caller's answers to a review. Required scope: `w_reviews`. Requires a user token, or an account token with `member_id`, whose employee is the reviewer of the review (an account token without `member_id` gets `403`).\n\nThe review cycle must be `active` and the review must not already be submitted. Only the questions listed in `answers` are changed; other answers are kept. With `action: submit` all mandatory questions must be answered and, when rating is enabled for the review type, an overall rating must be present.",
        "operationId": "performance-review-answers-submit",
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
            "description": "Review id, as returned in `reviews[].review.id`",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "member_id",
            "in": "query",
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) whose employee is the reviewer of the review. Without it the request gets `403`. Ignored for user tokens.",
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
                  "action",
                  "answers"
                ],
                "properties": {
                  "action": {
                    "type": "string",
                    "enum": [
                      "save",
                      "submit"
                    ],
                    "description": "`save` stores the answers as a draft; `submit` stores them and submits the review"
                  },
                  "rating": {
                    "type": [
                      "integer",
                      "null"
                    ],
                    "description": "Overall rating of the review. When omitted, the choice of the overall rating question is used."
                  },
                  "answers": {
                    "type": "array",
                    "description": "Answers to apply. May be empty.",
                    "items": {
                      "type": "object",
                      "required": [
                        "question_id"
                      ],
                      "properties": {
                        "question_id": {
                          "type": "string",
                          "format": "uuid",
                          "description": "Id of a question of the review's questionnaire"
                        },
                        "answer": {
                          "type": [
                            "string",
                            "null"
                          ],
                          "description": "Free text answer. HTML tags are stripped. `null` or `\"\"` clears it."
                        },
                        "choices": {
                          "type": "array",
                          "items": {
                            "type": "string"
                          },
                          "description": "Selected choice keys / rating values (e.g. `[\"4\"]`) for rated and choice questions"
                        }
                      }
                    }
                  }
                }
              },
              "example": {
                "action": "submit",
                "rating": 4,
                "answers": [
                  {
                    "question_id": "2501297d-e22b-5f57-bbeb-21490ee0c212",
                    "answer": "Delivered three major projects on time."
                  },
                  {
                    "question_id": "2501297b-1920-5e4c-b21b-fc3caf56b195",
                    "choices": [
                      "4"
                    ]
                  },
                  {
                    "question_id": "2501297b-1920-5e4c-b21b-fc3caf56b335",
                    "choices": [
                      "4"
                    ]
                  }
                ]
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
                    "value": "{\n    \"review\": {\n        \"id\": \"4d4\",\n        \"type\": \"manager\",\n        \"status\": \"ready\",\n        \"master_template_id\": \"1001\",\n        \"follower_template_id\": null,\n        \"update_form_url\": \"/spi/v3/review-cycles/4d3/tasks/4d3/forms/manager\",\n        \"state\": \"submitted\",\n        \"submit_deadline\": \"2024-11-20T00:00:00.000Z\",\n        \"share_deadline\": \"2024-11-25T00:00:00.000Z\",\n        \"write_url\": null\n    },\n    \"questionnaire\": {\n        \"template_id\": \"2\",\n        \"overall_rating\": 4,\n        \"sections\": [\n            {\n                \"id\": \"2501299e-4332-59e9-8979-93bdc5aceaa9\",\n                \"name\": \"<p>Goals</p>\",\n                \"rating\": 4,\n                \"questions\": [\n                    {\n                        \"id\": \"2501297d-e22b-5f57-bbeb-21490ee0c212\",\n                        \"body\": \"<p>What progress has the employee made toward their goals?</p>\",\n                        \"position\": 0,\n                        \"section_id\": \"2501299e-4332-59e9-8979-93bdc5aceaa9\",\n                        \"answer\": \"Delivered three major projects on time.\",\n                        \"type\": \"paragraph\"\n                    },\n                    {\n                        \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b195\",\n                        \"body\": \"<p>Section Rating</p>\",\n                        \"position\": 1,\n                        \"section_id\": \"2501299e-4332-59e9-8979-93bdc5aceaa9\",\n                        \"answer\": null,\n                        \"type\": \"numeric_rated\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"semantic_type\": \"section_rating\",\n                            \"rating_options\": {}\n                        },\n                        \"choices\": [\n                            \"4\"\n                        ]\n                    }\n                ]\n            },\n            {\n                \"id\": \"25012984-7b5b-57df-86ce-43d640f23610\",\n                \"name\": \"<p>Overall rating</p>\",\n                \"rating\": null,\n                \"questions\": [\n                    {\n                        \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b335\",\n                        \"body\": \"<p>Overall rating</p>\",\n                        \"position\": 0,\n                        \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23610\",\n                        \"answer\": null,\n                        \"type\": \"numeric_rated\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"semantic_type\": \"overall_rating\",\n                            \"rating_options\": {}\n                        },\n                        \"choices\": [\n                            \"4\"\n                        ]\n                    }\n                ]\n            }\n        ]\n    }\n}"
                  }
                },
                "schema": {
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
          },
          "400": {
            "description": "400",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"message\": \"Notes cannot be empty for submitted or shared reviews\",\n    \"code\": \"review.notes_empty_when_submitted_or_shared\"\n}"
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
                    "value": "{\n    \"message\": \"Review not found\"\n}"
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
            "description": "409",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"message\": \"Review has already been submitted\"\n}"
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