---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /surveys/:id/outcomes

Returns aggregated results of a survey cycle: response overview and per-question statistics. Required scope: `r_surveys`.

> 🚧 This endpoint uses the `r_surveys` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to view survey cycles, or an **account token** together with the `member_id` query parameter of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The account must have the Surveys feature enabled.

Statistics are calculated only over participants the member is allowed to view (members with a scoped role only see aggregates of employees within their scope), and only **submitted** responses count towards answers and choice distributions. Deleted survey cycles return `404`.

## Anonymity threshold

For anonymous surveys with `min_responses_required` greater than `0`:

* If fewer submitted responses than `min_responses_required` exist, `overview.minimum_responses_requirement_met` is `false`, every `ratings[].count` / `percentage` is `0` and every `average_score` is `null`. Overview counts and `total_answers` are still returned.
* Once the threshold is met, the choice breakdown is returned only for questions that have themselves received at least `min_responses_required` answers.

For non-anonymous surveys the threshold is ignored and `minimum_responses_requirement_met` is always `true`.

## Pagination

Pagination applies to **questions**. `limit` and `offset` are optional; when omitted, outcomes for every question are returned. `total` is the number of questions matching `question_ids[]` (or all questions of the survey), regardless of `limit` / `offset`.

Use `question_ids[]` to restrict the outcomes to specific questions, e.g. `?question_ids[]=2501ee00-0004-51cc-8e1c-6b29548a3d01`. Ids that do not belong to the survey's questionnaire are ignored.

## Results

```json
{
  "overview": {
    "total_surveys": 3,
    "responses_count": 2,
    "average_response_time": 200,
    "minimum_responses_requirement_met": true
  },
  "outcomes": [
    {
      "question_id": "2501ee00-0003-51cc-8e1c-6b29548a3d01",
      "question_type": "paragraph",
      "question_title": "<p>What part of your role gives you the most energy right now?</p>",
      "section_id": "2501ee00-0002-51cc-8e1c-6b29548a3d01",
      "section_title": "<p>Your experience</p>",
      "mandatory": false,
      "total_answers": 2,
      "average_score": null,
      "ratings": []
    },
    {
      "question_id": "2501ee00-0004-51cc-8e1c-6b29548a3d01",
      "question_type": "multiple_choice",
      "question_title": "<p>Which best describes your usual work arrangement?</p>",
      "section_id": "2501ee00-0002-51cc-8e1c-6b29548a3d01",
      "section_title": "<p>Your experience</p>",
      "mandatory": true,
      "total_answers": 2,
      "average_score": null,
      "ratings": [
        {
          "value": "1",
          "label": "Mostly remote",
          "count": 1,
          "percentage": 50
        },
        {
          "value": "2",
          "label": "Hybrid",
          "count": 1,
          "percentage": 50
        },
        {
          "value": "3",
          "label": "Mostly in-office",
          "count": 0,
          "percentage": 0
        }
      ],
      "options": {
        "choices": {
          "1": "Mostly remote",
          "2": "Hybrid",
          "3": "Mostly in-office"
        }
      }
    },
    {
      "question_id": "2501ee00-0008-51cc-8e1c-6b29548a3d01",
      "question_type": "star_rated",
      "question_title": "<p>How would you rate your work-life balance?</p>",
      "section_id": "2501ee00-0005-51cc-8e1c-6b29548a3d01",
      "section_title": "<p>Wellbeing</p>",
      "mandatory": true,
      "total_answers": 2,
      "average_score": 2.5,
      "ratings": [
        {
          "value": "1",
          "label": "Poor",
          "count": 0,
          "percentage": 0
        },
        {
          "value": "2",
          "label": "Good",
          "count": 1,
          "percentage": 50
        },
        {
          "value": "3",
          "label": "Excellent",
          "count": 1,
          "percentage": 50
        }
      ],
      "options": {
        "1": "Poor",
        "2": "Good",
        "3": "Excellent"
      }
    }
  ],
  "total": 3
}
```

| key                                            | type             | description                                                                                                                                                                                                       |
| :--------------------------------------------- | :--------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| overview                                       | `object`         | Response overview of the survey                                                                                                                                                                                   |
| overview\.total\_surveys                       | `integer`        | Number of participants (employee surveys) visible to the member                                                                                                                                                   |
| overview\.responses\_count                     | `integer`        | Number of submitted responses                                                                                                                                                                                     |
| overview\.average\_response\_time              | `number \| null` | Average time, in seconds, participants took to complete the survey. `null` when there are no submitted responses                                                                                                  |
| overview\.minimum\_responses\_requirement\_met | `boolean`        | Whether the anonymity threshold (`min_responses_required`) is met. Always `true` for non-anonymous surveys                                                                                                        |
| outcomes                                       | `array`          | Per-question statistics, in questionnaire order                                                                                                                                                                   |
| outcomes\[].question\_id                       | `string`         | Question id                                                                                                                                                                                                       |
| outcomes\[].question\_type                     | `string`         | Question type in snake\_case. One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated` |
| outcomes\[].question\_title                    | `string`         | Question text (HTML)                                                                                                                                                                                              |
| outcomes\[].section\_id                        | `string`         | Id of the section the question belongs to                                                                                                                                                                         |
| outcomes\[].section\_title                     | `string`         | Section title (HTML)                                                                                                                                                                                              |
| outcomes\[].mandatory                          | `boolean`        | Whether an answer is required                                                                                                                                                                                     |
| outcomes\[].semantic\_type                     | `string`         | Semantic role of the question, when set. One of: `section_rating`, `overall_rating`                                                                                                                               |
| outcomes\[].total\_answers                     | `integer`        | Number of submitted responses that answered the question                                                                                                                                                          |
| outcomes\[].average\_score                     | `number \| null` | Average of the selected numeric values, rounded to 2 decimals. Only for rated question types; `null` otherwise or when results are withheld                                                                       |
| outcomes\[].ratings                            | `array`          | Distribution of answers per option. Empty for questions without options or choices                                                                                                                                |
| outcomes\[].ratings\[].value                   | `string`         | Option / choice key                                                                                                                                                                                               |
| outcomes\[].ratings\[].label                   | `string`         | Option / choice label (omitted when the question defines no labels)                                                                                                                                               |
| outcomes\[].ratings\[].count                   | `integer`        | Number of responses that selected the option                                                                                                                                                                      |
| outcomes\[].ratings\[].percentage              | `number`         | `count` as a percentage of `total_answers`, rounded to 2 decimals                                                                                                                                                 |
| outcomes\[].options                            | `object`         | Options defined on the question (omitted when there are none). For rated questions a map of rating value to label; for choice questions an object with a `choices` map of choice key to label                     |
| total                                          | `integer`        | Number of questions matching the filters (before `limit` / `offset`)                                                                                                                                              |

## Error responses

| Status  | Condition                                                                                                                                                            |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | `id` is not a valid survey cycle key, or invalid query parameters (`limit` < 1, `offset` < 0, a `question_ids[]` value that is not a UUID)                           |
| **401** | Missing or invalid token                                                                                                                                             |
| **403** | Missing `r_surveys` scope, account token without `member_id`, the Surveys feature is not enabled for the account, or the user lacks permission to view survey cycles |
| **404** | No survey cycle with the supplied id exists in the account, it is deleted, or its questionnaire template cannot be found                                             |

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
    "/surveys/{id}/outcomes": {
      "get": {
        "summary": "/surveys/:id/outcomes",
        "description": "Returns aggregated results of a survey cycle: a response overview and per-question statistics. Required scope: `r_surveys`. Requires a user token whose member has permission to view survey cycles, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`. The account must have the Surveys feature enabled.\n\nOnly submitted responses of employees the member may view are aggregated. For anonymous surveys with `min_responses_required` > 0, the choice breakdown (`ratings[].count`, `percentage`, `average_score`) is withheld until the threshold is met overall and per question. `limit` / `offset` paginate questions; `total` is the number of matching questions.",
        "operationId": "surveys-outcomes",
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
            "description": "Maximum number of questions to return. When omitted, all questions are returned.",
            "schema": {
              "type": "integer",
              "minimum": 1
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Number of questions to skip (for pagination).",
            "schema": {
              "type": "integer",
              "minimum": 0
            }
          },
          {
            "name": "question_ids[]",
            "in": "query",
            "description": "Restrict the outcomes to these question ids. Ids not in the survey's questionnaire are ignored.",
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
                    "value": "{\n    \"overview\": {\n        \"total_surveys\": 3,\n        \"responses_count\": 2,\n        \"average_response_time\": 200,\n        \"minimum_responses_requirement_met\": true\n    },\n    \"outcomes\": [\n        {\n            \"question_id\": \"2501ee00-0003-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"paragraph\",\n            \"question_title\": \"<p>What part of your role gives you the most energy right now?</p>\",\n            \"section_id\": \"2501ee00-0002-51cc-8e1c-6b29548a3d01\",\n            \"section_title\": \"<p>Your experience</p>\",\n            \"mandatory\": false,\n            \"total_answers\": 2,\n            \"average_score\": null,\n            \"ratings\": []\n        },\n        {\n            \"question_id\": \"2501ee00-0004-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"multiple_choice\",\n            \"question_title\": \"<p>Which best describes your usual work arrangement?</p>\",\n            \"section_id\": \"2501ee00-0002-51cc-8e1c-6b29548a3d01\",\n            \"section_title\": \"<p>Your experience</p>\",\n            \"mandatory\": true,\n            \"total_answers\": 2,\n            \"average_score\": null,\n            \"ratings\": [\n                {\n                    \"value\": \"1\",\n                    \"label\": \"Mostly remote\",\n                    \"count\": 1,\n                    \"percentage\": 50\n                },\n                {\n                    \"value\": \"2\",\n                    \"label\": \"Hybrid\",\n                    \"count\": 1,\n                    \"percentage\": 50\n                },\n                {\n                    \"value\": \"3\",\n                    \"label\": \"Mostly in-office\",\n                    \"count\": 0,\n                    \"percentage\": 0\n                }\n            ],\n            \"options\": {\n                \"choices\": {\n                    \"1\": \"Mostly remote\",\n                    \"2\": \"Hybrid\",\n                    \"3\": \"Mostly in-office\"\n                }\n            }\n        },\n        {\n            \"question_id\": \"2501ee00-0008-51cc-8e1c-6b29548a3d01\",\n            \"question_type\": \"star_rated\",\n            \"question_title\": \"<p>How would you rate your work-life balance?</p>\",\n            \"section_id\": \"2501ee00-0005-51cc-8e1c-6b29548a3d01\",\n            \"section_title\": \"<p>Wellbeing</p>\",\n            \"mandatory\": true,\n            \"total_answers\": 2,\n            \"average_score\": 2.5,\n            \"ratings\": [\n                {\n                    \"value\": \"1\",\n                    \"label\": \"Poor\",\n                    \"count\": 0,\n                    \"percentage\": 0\n                },\n                {\n                    \"value\": \"2\",\n                    \"label\": \"Good\",\n                    \"count\": 1,\n                    \"percentage\": 50\n                },\n                {\n                    \"value\": \"3\",\n                    \"label\": \"Excellent\",\n                    \"count\": 1,\n                    \"percentage\": 50\n                }\n            ],\n            \"options\": {\n                \"1\": \"Poor\",\n                \"2\": \"Good\",\n                \"3\": \"Excellent\"\n            }\n        }\n    ],\n    \"total\": 3\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "overview": {
                      "type": "object",
                      "properties": {
                        "total_surveys": {
                          "type": "integer"
                        },
                        "responses_count": {
                          "type": "integer"
                        },
                        "average_response_time": {
                          "type": [
                            "number",
                            "null"
                          ],
                          "description": "Average completion time in seconds"
                        },
                        "minimum_responses_requirement_met": {
                          "type": "boolean"
                        }
                      }
                    },
                    "outcomes": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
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
                          "question_title": {
                            "type": "string"
                          },
                          "section_id": {
                            "type": "string"
                          },
                          "section_title": {
                            "type": "string"
                          },
                          "mandatory": {
                            "type": "boolean"
                          },
                          "semantic_type": {
                            "type": "string",
                            "enum": [
                              "section_rating",
                              "overall_rating"
                            ]
                          },
                          "total_answers": {
                            "type": "integer"
                          },
                          "average_score": {
                            "type": [
                              "number",
                              "null"
                            ]
                          },
                          "ratings": {
                            "type": "array",
                            "items": {
                              "type": "object",
                              "properties": {
                                "value": {
                                  "type": "string"
                                },
                                "label": {
                                  "type": "string"
                                },
                                "count": {
                                  "type": "integer"
                                },
                                "percentage": {
                                  "type": "number"
                                }
                              }
                            }
                          },
                          "options": {
                            "type": "object",
                            "description": "Rating options map, or `{ choices: {...} }` for choice questions. Omitted when none."
                          }
                        }
                      }
                    },
                    "total": {
                      "type": "integer"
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
                    "value": "{\n    \"question_ids\": {\n        \"0\": {\n            \"code\": \"string.guid\",\n            \"message\": \"\\\"question_ids[0]\\\" must be a valid GUID\"\n        }\n    }\n}"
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