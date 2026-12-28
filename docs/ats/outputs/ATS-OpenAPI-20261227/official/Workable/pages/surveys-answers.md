---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /surveys/:id/answers

Returns the individual submitted answers of a survey cycle. Required scope: `r_surveys`.

> 🚧 This endpoint uses the `r_surveys` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to view survey cycles, or an **account token** together with the `member_id` query parameter of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The account must have the Surveys feature enabled.

Only answers of **submitted** responses are returned, and empty answers are skipped. Members with a scoped role only receive answers of employees within their scope. Deleted survey cycles, and survey cycles outside a scoped member's scope, return `404`.

Answers are ordered by participant last name, then first name, then answer id, so paging with `limit` / `offset` is stable.

## Anonymity

The response shape depends on the survey's `is_anonymous` setting (see [GET /surveys/:id](https://workable.readme.io/reference/surveys-get)):

* **Non-anonymous surveys** return each answer together with the participant's identity (`employee`), the response it belongs to (`employee_survey_id`) and its submission time (`submitted_at`).
* **Anonymous surveys** return the answer content only (`id`, `question_id`, `question_type`, `answer`, `choices`). Participant identity, `employee_survey_id` and `submitted_at` are never included, so answers cannot be linked to a respondent or to each other.

In addition, when an anonymous survey has `min_responses_required` greater than `0`:

* No answers are returned until at least `min_responses_required` responses have been submitted.
* Once the threshold is met, answers are returned only for questions that have themselves received at least `min_responses_required` answers.

Withheld answers are still counted in `total_count`.

## Pagination

`limit` defaults to `50` (maximum `200`) and `offset` defaults to `0`. `total_count` is the total number of answers matching the filters, regardless of `limit` / `offset`.

Use `question_ids[]` to restrict the answers to specific questions, e.g. `?question_ids[]=2501ee00-0004-51cc-8e1c-6b29548a3d01`. Ids that do not belong to the survey's questionnaire are ignored; if none match, an empty result is returned.

## Results

Non-anonymous survey:

```json
{
  "total_count": 3,
  "answers": [
    {
      "id": "1b3f",
      "employee_survey_id": "9c2",
      "question_id": "2501ee00-0003-51cc-8e1c-6b29548a3d01",
      "question_type": "paragraph",
      "answer": "<p>Solving customer problems with the team.</p>",
      "choices": null,
      "submitted_at": "2025-03-02T10:05:00.000Z",
      "employee": {
        "id": "5e7",
        "name": "Doe, Jane"
      }
    },
    {
      "id": "1b40",
      "employee_survey_id": "9c2",
      "question_id": "2501ee00-0004-51cc-8e1c-6b29548a3d01",
      "question_type": "multiple_choice",
      "answer": null,
      "choices": [
        "1"
      ],
      "submitted_at": "2025-03-02T10:05:00.000Z",
      "employee": {
        "id": "5e7",
        "name": "Doe, Jane"
      }
    },
    {
      "id": "1b3a",
      "employee_survey_id": "9c5",
      "question_id": "2501ee00-0004-51cc-8e1c-6b29548a3d01",
      "question_type": "multiple_choice",
      "answer": null,
      "choices": [
        "2"
      ],
      "submitted_at": "2025-03-05T12:00:00.000Z",
      "employee": {
        "id": "5f1",
        "name": "Smith, Alex"
      }
    }
  ]
}
```

Anonymous survey:

```json
{
  "total_count": 2,
  "answers": [
    {
      "id": "1b3f",
      "question_id": "2501ee00-0003-51cc-8e1c-6b29548a3d01",
      "question_type": "paragraph",
      "answer": "<p>Solving customer problems with the team.</p>",
      "choices": null
    },
    {
      "id": "1b40",
      "question_id": "2501ee00-0004-51cc-8e1c-6b29548a3d01",
      "question_type": "multiple_choice",
      "answer": null,
      "choices": [
        "1"
      ]
    }
  ]
}
```

| key                             | type             | description                                                                                                                                                                                                       |
| :------------------------------ | :--------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| total\_count                    | `integer`        | Number of answers matching the filters, including answers withheld by the anonymity threshold                                                                                                                     |
| answers                         | `array`          | Array of answer objects                                                                                                                                                                                           |
| answers\[].id                   | `string`         | Answer key                                                                                                                                                                                                        |
| answers\[].employee\_survey\_id | `string`         | Key of the participant's response the answer belongs to. **Non-anonymous surveys only**                                                                                                                           |
| answers\[].question\_id         | `string`         | Question id (see the survey's template questionnaire)                                                                                                                                                             |
| answers\[].question\_type       | `string`         | Question type in snake\_case. One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated` |
| answers\[].answer               | `string \| null` | Free-text answer (HTML), if any                                                                                                                                                                                   |
| answers\[].choices              | `array \| null`  | Selected option / choice keys (strings), if any                                                                                                                                                                   |
| answers\[].submitted\_at        | `string \| null` | ISO 8601 timestamp the response was submitted. **Non-anonymous surveys only**                                                                                                                                     |
| answers\[].employee             | `object \| null` | Participant who gave the answer. **Non-anonymous surveys only**                                                                                                                                                   |
| answers\[].employee.id          | `string`         | Employee key                                                                                                                                                                                                      |
| answers\[].employee.name        | `string`         | Employee name, formatted as `Last name, First name` (preferred name is used when set)                                                                                                                             |

## Error responses

| Status  | Condition                                                                                                                                                            |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | `id` is not a valid survey cycle key, or invalid query parameters (`limit` outside 1–200, `offset` < 0, a `question_ids[]` value that is not a UUID)                 |
| **401** | Missing or invalid token                                                                                                                                             |
| **403** | Missing `r_surveys` scope, account token without `member_id`, the Surveys feature is not enabled for the account, or the user lacks permission to view survey cycles |
| **404** | No survey cycle with the supplied id exists in the account, it is deleted, it is outside the member's scope, or its questionnaire template cannot be found           |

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
    "/surveys/{id}/answers": {
      "get": {
        "summary": "/surveys/:id/answers",
        "description": "Returns the individual submitted answers of a survey cycle. Required scope: `r_surveys`. Requires a user token whose member has permission to view survey cycles, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`. The account must have the Surveys feature enabled.\n\nNon-anonymous surveys include the participant identity (`employee`), `employee_survey_id` and `submitted_at`. Anonymous surveys return only `id`, `question_id`, `question_type`, `answer` and `choices`, and when `min_responses_required` > 0 answers are withheld until the threshold is met overall and per question (withheld answers still count towards `total_count`). Members with a scoped role only receive answers of employees within their scope. Ordered by participant last name, first name, then answer id.",
        "operationId": "surveys-answers",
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
            "name": "limit",
            "in": "query",
            "description": "Maximum number of answers to return.",
            "schema": {
              "type": "integer",
              "minimum": 1,
              "maximum": 200,
              "default": 50
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Number of answers to skip (for pagination).",
            "schema": {
              "type": "integer",
              "minimum": 0,
              "default": 0
            }
          },
          {
            "name": "question_ids[]",
            "in": "query",
            "description": "Restrict the answers to these question ids. Ids not in the survey's questionnaire are ignored.",
            "style": "form",
            "explode": true,
            "schema": {
              "type": "array",
              "minItems": 1,
              "items": {
                "type": "string",
                "format": "uuid"
              }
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
                    "value": "{\n    \"total_count\": 3,\n    \"answers\": [\n        {\n            \"id\": \"1b3f\",\n            \"employee_survey_id\": \"9c2\",\n            \"question_id\": \"2501ee00-0003-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"paragraph\",\n            \"answer\": \"<p>Solving customer problems with the team.</p>\",\n            \"choices\": null,\n            \"submitted_at\": \"2025-03-02T10:05:00.000Z\",\n            \"employee\": {\n                \"id\": \"5e7\",\n                \"name\": \"Doe, Jane\"\n            }\n        },\n        {\n            \"id\": \"1b40\",\n            \"employee_survey_id\": \"9c2\",\n            \"question_id\": \"2501ee00-0004-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"multiple_choice\",\n            \"answer\": null,\n            \"choices\": [\n                \"1\"\n            ],\n            \"submitted_at\": \"2025-03-02T10:05:00.000Z\",\n            \"employee\": {\n                \"id\": \"5e7\",\n                \"name\": \"Doe, Jane\"\n            }\n        },\n        {\n            \"id\": \"1b3a\",\n            \"employee_survey_id\": \"9c5\",\n            \"question_id\": \"2501ee00-0004-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"multiple_choice\",\n            \"answer\": null,\n            \"choices\": [\n                \"2\"\n            ],\n            \"submitted_at\": \"2025-03-05T12:00:00.000Z\",\n            \"employee\": {\n                \"id\": \"5f1\",\n                \"name\": \"Smith, Alex\"\n            }\n        }\n    ]\n}"
                  },
                  "Anonymous survey": {
                    "value": "{\n    \"total_count\": 2,\n    \"answers\": [\n        {\n            \"id\": \"1b3f\",\n            \"question_id\": \"2501ee00-0003-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"paragraph\",\n            \"answer\": \"<p>Solving customer problems with the team.</p>\",\n            \"choices\": null\n        },\n        {\n            \"id\": \"1b40\",\n            \"question_id\": \"2501ee00-0004-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"multiple_choice\",\n            \"answer\": null,\n            \"choices\": [\n                \"1\"\n            ]\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "total_count": {
                      "type": "integer"
                    },
                    "answers": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string"
                          },
                          "employee_survey_id": {
                            "type": "string",
                            "description": "Non-anonymous surveys only"
                          },
                          "question_id": {
                            "type": "string"
                          },
                          "question_type": {
                            "type": "string",
                            "enum": [
                              "paragraph",
                              "paragraph_star_rated",
                              "paragraph_numeric_rated",
                              "paragraph_custom_rated",
                              "single_choice",
                              "multiple_choice",
                              "star_rated",
                              "numeric_rated",
                              "custom_rated"
                            ]
                          },
                          "answer": {
                            "type": [
                              "string",
                              "null"
                            ]
                          },
                          "choices": {
                            "type": [
                              "array",
                              "null"
                            ],
                            "items": {
                              "type": "string"
                            }
                          },
                          "submitted_at": {
                            "type": [
                              "string",
                              "null"
                            ],
                            "format": "date-time",
                            "description": "Non-anonymous surveys only"
                          },
                          "employee": {
                            "type": [
                              "object",
                              "null"
                            ],
                            "description": "Non-anonymous surveys only",
                            "properties": {
                              "id": {
                                "type": "string"
                              },
                              "name": {
                                "type": "string"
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
                    "value": "{\n    \"limit\": {\n        \"code\": \"number.max\",\n        \"message\": \"\\\"limit\\\" must be less than or equal to 200\"\n    }\n}"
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