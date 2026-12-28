---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/answers

Returns the question answers of the reviews in a performance review cycle. Required scope: `r_reviews`.

> 🚧 This endpoint uses the `r_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. `member_id` is ignored for user tokens.

The member must be able to view review cycles: either through the **View review cycles** permission (global or scoped role), or through **View employee directory** in an account with performance reviews enabled. The cycle itself must be visible to the member (see [GET /review-cycles](https://workable.readme.io/reference/performance-review-cycles-list)); otherwise `404`.

Each item is a single answer to a single question. Results are scoped to what the member can see:

* Members with the global **View review cycles** permission see answers from every review in the cycle.
* Members with a scoped **View review cycles** role see answers of employees within their scope, plus the answers they can access as an employee.
* All other members see only **submitted** reviews they can access as an employee: their own reviews and those of their reports. Manager, peer and upward reviews about themselves become visible only once the review has been shared.

Reviewers of anonymous reviews are redacted to `{"id": null, "name": "Anonymous"}`.

## Query parameters

| Parameter       | Type      | Description                                                                                                                                          |
| :-------------- | :-------- | :--------------------------------------------------------------------------------------------------------------------------------------------------- |
| limit           | `integer` | Maximum number of answers to return. Default `50`, maximum `200`                                                                                     |
| offset          | `integer` | Number of answers to skip. Default `0`                                                                                                               |
| question\_ids   | `array`   | Filter by question id (UUID), e.g. `question_ids[]=<uuid>`                                                                                           |
| review\_types   | `array`   | Filter by review type, e.g. `review_types[]=manager`. Allowed: `self`, `manager`, `peer`, `upwards`                                                  |
| employee\_ids   | `array`   | Filter by reviewee employee SPI key, e.g. `employee_ids[]=4d4`                                                                                       |
| include\_drafts | `boolean` | Also include answers of reviews that are not yet submitted. Default `false`. Has no effect for members without the **View review cycles** permission |

## Results

```json
{
  "total_count": 2,
  "answers": [
    {
      "id": "5a1",
      "review_id": "4d3",
      "review_type": "self",
      "question_id": "25012946-72fb-5069-8797-6b5ccc2912dd",
      "question_type": "Paragraph",
      "answer": "I delivered three major projects on time and improved our release process.",
      "choices": [],
      "created_at": "2024-11-05T09:30:00.000Z",
      "updated_at": "2024-11-06T14:12:00.000Z",
      "employee": {
        "id": "4d4",
        "name": "Doe, Jane"
      },
      "reviewer": {
        "id": "4d4",
        "name": "Doe, Jane"
      }
    },
    {
      "id": "5a2",
      "review_id": "4d3",
      "review_type": "self",
      "question_id": "2501297b-1920-5e4c-b21b-fc3caf56b335",
      "question_type": "NumericRated",
      "answer": null,
      "choices": [
        "4"
      ],
      "created_at": "2024-11-05T09:30:00.000Z",
      "updated_at": "2024-11-06T14:12:00.000Z",
      "employee": {
        "id": "4d4",
        "name": "Doe, Jane"
      },
      "reviewer": {
        "id": "4d4",
        "name": "Doe, Jane"
      }
    }
  ]
}
```

| key                       | type             | description                                                                                                                                                                                           |
| :------------------------ | :--------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| total\_count              | `integer`        | Total number of answers matching the filters                                                                                                                                                          |
| answers                   | `array`          | Page of answers, ordered by id                                                                                                                                                                        |
| answers\[].id             | `string`         | Answer SPI key                                                                                                                                                                                        |
| answers\[].review\_id     | `string`         | SPI key of the review the answer belongs to                                                                                                                                                           |
| answers\[].review\_type   | `string`         | One of: `self`, `manager`, `peer`, `upwards`                                                                                                                                                          |
| answers\[].question\_id   | `string`         | Question id (UUID), matching the ids in the review questionnaire                                                                                                                                      |
| answers\[].question\_type | `string`         | Question type in PascalCase. One of: `Paragraph`, `ParagraphStarRated`, `ParagraphNumericRated`, `ParagraphCustomRated`, `SingleChoice`, `MultipleChoice`, `StarRated`, `NumericRated`, `CustomRated` |
| answers\[].answer         | `string \| null` | Free-text answer                                                                                                                                                                                      |
| answers\[].choices        | `array \| null`  | Selected choice keys, or the selected rating value for rating questions                                                                                                                               |
| answers\[].created\_at    | `string`         | ISO 8601 creation timestamp                                                                                                                                                                           |
| answers\[].updated\_at    | `string`         | ISO 8601 last update timestamp                                                                                                                                                                        |
| answers\[].employee       | `object \| null` | The reviewee: `id` (SPI key) and `name` (`Lastname, Firstname`)                                                                                                                                       |
| answers\[].reviewer       | `object \| null` | The reviewer: `id` (SPI key, `null` for anonymous reviews) and `name` (`Anonymous` for anonymous reviews)                                                                                             |

## Error responses

Error bodies come in three shapes. **400** validation errors are a JSON object keyed by the invalid parameter, e.g. `{"limit": {"code": "number.max", "message": "\"limit\" must be less than or equal to 200"}}`. **401** and **403** are plain-text bodies, e.g. `Required scopes missing: ["r_reviews"]`, or `Forbidden` when the member lacks permission. **404** is JSON, e.g. `{"message": "Review cycle not found"}`.

| Status  | Condition                                                                                                                   |
| :------ | :-------------------------------------------------------------------------------------------------------------------------- |
| **400** | Invalid path or query parameter (for example `limit` above 200, a non-UUID `question_ids` entry, or an unknown review type) |
| **401** | Missing or invalid token                                                                                                    |
| **403** | Missing `r_reviews` scope, account token without `member_id`, or the member cannot view review cycles                       |
| **404** | The review cycle does not exist, is archived or deleted, or is not visible to the member                                    |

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
    "/review-cycles/{reviewCycleId}/answers": {
      "get": {
        "summary": "/review-cycles/:reviewCycleId/answers",
        "description": "Returns the individual question answers of the reviews in a cycle, paginated. Required scope: `r_reviews`. Requires a user token, or an account token with `member_id` (the request is then evaluated with that member's permissions); an account token without `member_id` gets `403`. The caller must be able to view review cycles: either the `View review cycles` permission (global or scoped), or `View employee directory` in an account with performance reviews enabled.\n\nAnswers are scoped to what the caller can see: members with the global `View review cycles` permission see all answers; scoped admins see answers of employees in their scope plus their own and their reports'; everyone else sees only submitted reviews they can access as an employee (manager reviews of their own become visible once shared). Reviewers of anonymous reviews are redacted.",
        "operationId": "performance-review-cycles-answers",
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
            "name": "limit",
            "in": "query",
            "description": "Maximum number of answers to return (1-200).",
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
            "description": "Number of answers to skip.",
            "schema": {
              "type": "integer",
              "minimum": 0,
              "default": 0
            }
          },
          {
            "name": "question_ids",
            "in": "query",
            "description": "Filter by one or more question ids (UUIDs), e.g. `question_ids[]=<uuid>`.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string",
                "format": "uuid"
              }
            }
          },
          {
            "name": "review_types",
            "in": "query",
            "description": "Filter by one or more review types, e.g. `review_types[]=manager`.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string",
                "enum": [
                  "self",
                  "manager",
                  "peer",
                  "upwards"
                ]
              }
            }
          },
          {
            "name": "employee_ids",
            "in": "query",
            "description": "Filter by one or more reviewee employee SPI keys, e.g. `employee_ids[]=4d4`.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "include_drafts",
            "in": "query",
            "description": "Also include answers of reviews that are not yet submitted. Only effective for callers with the `View review cycles` permission (for scoped admins, only for employees within their scope).",
            "schema": {
              "type": "boolean",
              "default": false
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
                    "value": "{\n    \"total_count\": 2,\n    \"answers\": [\n        {\n            \"id\": \"5a1\",\n            \"review_id\": \"4d3\",\n            \"review_type\": \"self\",\n            \"question_id\": \"25012946-72fb-5069-8797-6b5ccc2912dd\",\n            \"question_type\": \"Paragraph\",\n            \"answer\": \"I delivered three major projects on time and improved our release process.\",\n            \"choices\": [],\n            \"created_at\": \"2024-11-05T09:30:00.000Z\",\n            \"updated_at\": \"2024-11-06T14:12:00.000Z\",\n            \"employee\": {\n                \"id\": \"4d4\",\n                \"name\": \"Doe, Jane\"\n            },\n            \"reviewer\": {\n                \"id\": \"4d4\",\n                \"name\": \"Doe, Jane\"\n            }\n        },\n        {\n            \"id\": \"5a2\",\n            \"review_id\": \"4d3\",\n            \"review_type\": \"self\",\n            \"question_id\": \"2501297b-1920-5e4c-b21b-fc3caf56b335\",\n            \"question_type\": \"NumericRated\",\n            \"answer\": null,\n            \"choices\": [\n                \"4\"\n            ],\n            \"created_at\": \"2024-11-05T09:30:00.000Z\",\n            \"updated_at\": \"2024-11-06T14:12:00.000Z\",\n            \"employee\": {\n                \"id\": \"4d4\",\n                \"name\": \"Doe, Jane\"\n            },\n            \"reviewer\": {\n                \"id\": \"4d4\",\n                \"name\": \"Doe, Jane\"\n            }\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "total_count": {
                      "type": "integer",
                      "description": "Total number of answers matching the filters"
                    },
                    "answers": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "description": "Answer SPI key"
                          },
                          "review_id": {
                            "type": "string",
                            "description": "Review SPI key"
                          },
                          "review_type": {
                            "type": "string",
                            "enum": [
                              "self",
                              "manager",
                              "peer",
                              "upwards"
                            ]
                          },
                          "question_id": {
                            "type": "string",
                            "description": "Question id (UUID)"
                          },
                          "question_type": {
                            "type": "string",
                            "enum": [
                              "Paragraph",
                              "ParagraphStarRated",
                              "ParagraphNumericRated",
                              "ParagraphCustomRated",
                              "SingleChoice",
                              "MultipleChoice",
                              "StarRated",
                              "NumericRated",
                              "CustomRated"
                            ],
                            "description": "Question type (PascalCase)"
                          },
                          "answer": {
                            "type": "string",
                            "nullable": true,
                            "description": "Free-text answer"
                          },
                          "choices": {
                            "type": "array",
                            "nullable": true,
                            "items": {
                              "type": "string"
                            },
                            "description": "Selected choice keys or rating values"
                          },
                          "created_at": {
                            "type": "string",
                            "format": "date-time"
                          },
                          "updated_at": {
                            "type": "string",
                            "format": "date-time"
                          },
                          "employee": {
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
                            },
                            "nullable": true,
                            "description": "The reviewee"
                          },
                          "reviewer": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "nullable": true,
                                "description": "Reviewer SPI key; `null` for anonymous reviews"
                              },
                              "name": {
                                "type": "string",
                                "description": "Reviewer name, or `Anonymous`"
                              }
                            },
                            "nullable": true,
                            "description": "The reviewer"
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
                    "value": "{\n    \"limit\": {\n        \"code\": \"number.max\",\n        \"message\": \"\\\"limit\\\" must be less than or equal to 200\"\n    }\n}"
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