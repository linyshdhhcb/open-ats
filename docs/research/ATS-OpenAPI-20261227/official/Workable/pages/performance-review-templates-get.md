---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/templates/:id

Returns a single performance review master template by id. Required scope: `r_reviews`.

> 🚧 This endpoint uses the `r_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to view performance templates, or an **account token** together with the `member_id` query parameter of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`.

Only the latest, non-deleted master template in the `performance_review` category is returned. Templates belonging to a different category (for example surveys) return `404`.

## Results

```json
{
  "id": "get-test-template-1",
  "title": "Get Test Template",
  "updated_at": "2021-01-01T00:00:00.000Z",
  "version": 1,
  "questionnaire": {
    "sections": [
      {
        "id": "section1",
        "body": "Section 1: General Questions",
        "questions": [
          {
            "id": "question1",
            "body": "A question about performance",
            "type": "star_rated"
          },
          {
            "id": "question2",
            "body": "Overall rating",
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

| key                                                             | type             | description                                                                                                                                                                                                       |
| :-------------------------------------------------------------- | :--------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                                                              | `string`         | Master template id                                                                                                                                                                                                |
| title                                                           | `string`         | Title of the template                                                                                                                                                                                             |
| updated\_at                                                     | `string \| null` | ISO 8601 timestamp of the last update in the template registry                                                                                                                                                    |
| version                                                         | `integer`        | Template version                                                                                                                                                                                                  |
| questionnaire                                                   | `object`         | Template questionnaire                                                                                                                                                                                            |
| questionnaire.sections                                          | `array`          | Ordered list of sections                                                                                                                                                                                          |
| questionnaire.sections\[].id                                    | `string`         | Section id                                                                                                                                                                                                        |
| questionnaire.sections\[].body                                  | `string`         | Section title / header text                                                                                                                                                                                       |
| questionnaire.sections\[].questions                             | `array`          | Ordered list of questions in the section                                                                                                                                                                          |
| questionnaire.sections\[].questions\[].id                       | `string`         | Question id                                                                                                                                                                                                       |
| questionnaire.sections\[].questions\[].body                     | `string`         | Question text                                                                                                                                                                                                     |
| questionnaire.sections\[].questions\[].type                     | `string`         | Question type in snake\_case. One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated` |
| questionnaire.sections\[].questions\[].metadata                 | `object`         | Optional metadata for the question                                                                                                                                                                                |
| questionnaire.sections\[].questions\[].metadata.mandatory       | `boolean`        | Whether an answer is required                                                                                                                                                                                     |
| questionnaire.sections\[].questions\[].metadata.semantic\_type  | `string`         | Semantic role of the question. One of: `section_rating`, `overall_rating`                                                                                                                                         |
| questionnaire.sections\[].questions\[].metadata.rating\_options | `object`         | Map of rating value to label                                                                                                                                                                                      |
| questionnaire.sections\[].questions\[].metadata.answer\_options | `object`         | Map of choice key to label, wrapped under `choices`                                                                                                                                                               |
| default                                                         | `boolean`        | Whether this is one of Workable's default templates                                                                                                                                                               |
| sample                                                          | `boolean`        | Whether this is a sample template                                                                                                                                                                                 |
| disabled                                                        | `boolean`        | Whether the template is disabled                                                                                                                                                                                  |

## Error responses

| Status  | Condition                                                                                                                |
| :------ | :----------------------------------------------------------------------------------------------------------------------- |
| **403** | Missing `r_reviews` scope, account token without `member_id`, or the user lacks permission to view performance templates |
| **404** | No performance review template exists with the supplied id                                                               |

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
    },
    "schemas": {
      "PerformanceReviewTemplate": {
        "type": "object",
        "properties": {
          "id": {
            "type": "string",
            "description": "Master template id",
            "example": "template-spi-review-1"
          },
          "title": {
            "type": "string",
            "example": "SPI Review Q1"
          },
          "updated_at": {
            "type": "string",
            "nullable": true,
            "description": "ISO 8601 timestamp of the last update in the template registry"
          },
          "version": {
            "type": "integer",
            "example": 1
          },
          "questionnaire": {
            "type": "object",
            "properties": {
              "sections": {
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
                          "type": {
                            "type": "string",
                            "description": "Question type in snake_case (e.g. `star_rated`, `paragraph`, `multiple_choice`)"
                          },
                          "metadata": {
                            "type": "object",
                            "properties": {
                              "mandatory": {
                                "type": "boolean"
                              },
                              "semantic_type": {
                                "type": "string",
                                "description": "One of: `section_rating`, `overall_rating`"
                              },
                              "rating_options": {
                                "type": "object",
                                "additionalProperties": {
                                  "type": "string"
                                }
                              },
                              "answer_options": {
                                "type": "object",
                                "properties": {
                                  "choices": {
                                    "type": "object",
                                    "additionalProperties": {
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
                }
              }
            }
          },
          "default": {
            "type": "boolean",
            "description": "Whether this is one of Workable's default templates"
          },
          "sample": {
            "type": "boolean",
            "description": "Whether this is a sample template. Not returned by the create endpoint"
          },
          "disabled": {
            "type": "boolean",
            "description": "Whether the template is disabled"
          }
        }
      }
    }
  },
  "security": [
    {
      "sec0": []
    }
  ],
  "paths": {
    "/review-cycles/templates/{id}": {
      "get": {
        "summary": "/review-cycles/templates/:id",
        "description": "Returns a single performance review master template by its id. Required scope: `r_reviews`. Requires a user token with permission to view performance templates, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`.\n\nOnly the latest, non-deleted master template in the `performance_review` category is returned. Templates belonging to a different category (e.g. surveys) return `404`.",
        "operationId": "performance-review-templates-get",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "required": true,
            "description": "Master template id",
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
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"id\": \"get-test-template-1\",\n  \"title\": \"Get Test Template\",\n  \"updated_at\": \"2021-01-01T00:00:00.000Z\",\n  \"version\": 1,\n  \"questionnaire\": {\n    \"sections\": [\n      {\n        \"id\": \"section1\",\n        \"body\": \"Section 1: General Questions\",\n        \"questions\": [\n          {\n            \"id\": \"question1\",\n            \"body\": \"A question about performance\",\n            \"type\": \"star_rated\"\n          },\n          {\n            \"id\": \"question2\",\n            \"body\": \"Overall rating\",\n            \"type\": \"star_rated\",\n            \"metadata\": {\n              \"mandatory\": true,\n              \"semantic_type\": \"overall_rating\"\n            }\n          }\n        ]\n      }\n    ]\n  }\n}"
                  }
                },
                "schema": {
                  "$ref": "#/components/schemas/PerformanceReviewTemplate"
                }
              }
            }
          },
          "403": {
            "description": "403",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\"error\": \"Missing required scope r_reviews\"}"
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
                    "value": "{\"error\": \"Template with id abc not found\"}"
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