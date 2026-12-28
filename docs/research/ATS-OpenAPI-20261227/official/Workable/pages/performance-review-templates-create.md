---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/templates

Creates a performance review master template. Required scope: `w_reviews`.

> 🚧 This endpoint uses the `w_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to manage performance templates, or an **account token** together with the `member_id` query parameter of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The template is saved in the `performance_review` category; use the [list endpoint](https://workable.readme.io/reference/performance-review-templates-list) to retrieve it afterwards.

## Request body

```json
{
  "title": "SPI Review Q1",
  "questionnaire": {
    "sections": [
      {
        "body": "Section 1: General Questions",
        "questions": [
          {
            "body": "A question about performance",
            "type": "star_rated"
          },
          {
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

The request rejects unknown keys.

| key                                                                     | type      | description                                                                                                                                                                                                                                                                  |
| :---------------------------------------------------------------------- | :-------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| title                                                                   | `string`  | Title of the template (required)                                                                                                                                                                                                                                             |
| questionnaire.sections                                                  | `array`   | Ordered list of sections (required, non-empty)                                                                                                                                                                                                                               |
| questionnaire.sections\[].id                                            | `string`  | Optional client-assigned id                                                                                                                                                                                                                                                  |
| questionnaire.sections\[].body                                          | `string`  | Section title / header text (required)                                                                                                                                                                                                                                       |
| questionnaire.sections\[].position                                      | `integer` | Order of the section. Defaults to the section's index when omitted                                                                                                                                                                                                           |
| questionnaire.sections\[].questions                                     | `array`   | Ordered list of questions (required)                                                                                                                                                                                                                                         |
| questionnaire.sections\[].questions\[].id                               | `string`  | Optional client-assigned id                                                                                                                                                                                                                                                  |
| questionnaire.sections\[].questions\[].body                             | `string`  | Question text (required)                                                                                                                                                                                                                                                     |
| questionnaire.sections\[].questions\[].position                         | `integer` | Order of the question within the section. Defaults to the question's index when omitted                                                                                                                                                                                      |
| questionnaire.sections\[].questions\[].type                             | `string`  | Question type. Accepts snake\_case (e.g. `star_rated`) or PascalCase (e.g. `StarRated`). One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated` |
| questionnaire.sections\[].questions\[].metadata.mandatory               | `boolean` | Whether an answer is required                                                                                                                                                                                                                                                |
| questionnaire.sections\[].questions\[].metadata.semantic\_type          | `string`  | Semantic role of the question. Accepts snake\_case or PascalCase. One of: `section_rating`, `overall_rating`                                                                                                                                                                 |
| questionnaire.sections\[].questions\[].metadata.rating\_options         | `object`  | Map of rating value to label                                                                                                                                                                                                                                                 |
| questionnaire.sections\[].questions\[].metadata.answer\_options.choices | `object`  | Map of choice key to label                                                                                                                                                                                                                                                   |

## Response

The created template is returned in snake\_case with the ids and version assigned by the template registry.

```json
{
  "id": "template-spi-review-1",
  "title": "SPI Review Q1",
  "updated_at": "2021-01-01T00:00:00Z",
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
  },
  "default": false,
  "disabled": false
}
```

See [GET /review-cycles/templates/:id](https://workable.readme.io/reference/performance-review-templates-get) for the full field reference.

## Error responses

| Status  | Condition                                                                                                                                   |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------ |
| **400** | Validation failed (missing `title`, empty `sections`, invalid `type` or `semantic_type`, unknown fields)                                    |
| **403** | Missing `w_reviews` scope, account token without `member_id`, or the user lacks permission to create performance templates                  |
| **409** | `{"message": "Template title already exists", "errorCode": "template_title_already_exists"}`: a template with the same title already exists |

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
    "/review-cycles/templates": {
      "post": {
        "summary": "/review-cycles/templates",
        "description": "Creates a performance review master template for the account. Required scope: `w_reviews`. Requires a user token with permission to manage performance templates, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`.\n\nThe `questionnaire` is normalised before being persisted — `position` is auto-assigned when omitted, and `type` and `metadata.semantic_type` accept either snake_case (e.g. `star_rated`) or PascalCase (e.g. `StarRated`). Unknown keys are rejected. The response is returned in snake_case.",
        "operationId": "performance-review-templates-create",
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "title",
                  "questionnaire"
                ],
                "properties": {
                  "title": {
                    "type": "string",
                    "description": "Title of the template"
                  },
                  "questionnaire": {
                    "type": "object",
                    "required": [
                      "sections"
                    ],
                    "properties": {
                      "sections": {
                        "type": "array",
                        "items": {
                          "type": "object",
                          "required": [
                            "body",
                            "questions"
                          ],
                          "properties": {
                            "id": {
                              "type": "string",
                              "description": "Optional client-assigned id"
                            },
                            "body": {
                              "type": "string",
                              "description": "Section title / header text"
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
                                "properties": {
                                  "id": {
                                    "type": "string",
                                    "description": "Optional client-assigned id"
                                  },
                                  "body": {
                                    "type": "string",
                                    "description": "Question text"
                                  },
                                  "position": {
                                    "type": "integer",
                                    "minimum": 0,
                                    "description": "Order of the question within the section. Defaults to the question's index when omitted."
                                  },
                                  "type": {
                                    "type": "string",
                                    "description": "Question type. One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated`. PascalCase equivalents are also accepted."
                                  },
                                  "metadata": {
                                    "type": "object",
                                    "properties": {
                                      "mandatory": {
                                        "type": "boolean"
                                      },
                                      "semantic_type": {
                                        "type": "string",
                                        "description": "One of: `section_rating`, `overall_rating`. PascalCase (`SectionRating`, `OverallRating`) is also accepted."
                                      },
                                      "rating_options": {
                                        "type": "object",
                                        "description": "Map of rating value to label",
                                        "additionalProperties": {
                                          "type": "string"
                                        }
                                      },
                                      "answer_options": {
                                        "type": "object",
                                        "properties": {
                                          "choices": {
                                            "type": "object",
                                            "description": "Map of choice key to label",
                                            "additionalProperties": {
                                              "type": "string"
                                            }
                                          }
                                        }
                                      }
                                    },
                                    "additionalProperties": false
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
        "responses": {
          "201": {
            "description": "201",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"id\": \"template-spi-review-1\",\n  \"title\": \"SPI Review Q1\",\n  \"updated_at\": \"2021-01-01T00:00:00Z\",\n  \"version\": 1,\n  \"questionnaire\": {\n    \"sections\": [\n      {\n        \"id\": \"section1\",\n        \"body\": \"Section 1: General Questions\",\n        \"questions\": [\n          {\n            \"id\": \"question1\",\n            \"body\": \"A question about performance\",\n            \"type\": \"star_rated\"\n          },\n          {\n            \"id\": \"question2\",\n            \"body\": \"Overall rating\",\n            \"type\": \"star_rated\",\n            \"metadata\": {\n              \"mandatory\": true,\n              \"semantic_type\": \"overall_rating\"\n            }\n          }\n        ]\n      }\n    ]\n  }\n}"
                  }
                },
                "schema": {
                  "$ref": "#/components/schemas/PerformanceReviewTemplate"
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
                    "value": "{\"error\": \"Validation failed\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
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
                    "value": "{\"error\": \"Missing required scope w_reviews\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
                }
              }
            }
          },
          "409": {
            "description": "Template title already exists",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"statusCode\": 409,\n    \"error\": \"Conflict\",\n    \"message\": \"Template title already exists\",\n    \"errorCode\": \"template_title_already_exists\"\n}"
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
        "deprecated": false,
        "parameters": [
          {
            "name": "member_id",
            "in": "query",
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) to act as. The request is evaluated with that member's permissions; without it the request gets `403`. Ignored for user tokens.",
            "schema": {
              "type": "string"
            }
          }
        ]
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