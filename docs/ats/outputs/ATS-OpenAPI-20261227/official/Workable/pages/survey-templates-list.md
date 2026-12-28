---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /surveys/templates

Returns the account's survey master templates. Required scope: `r_surveys`.

> 🚧 This endpoint uses the `r_surveys` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to view survey cycles, or an **account token** together with the `member_id` query parameter of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The account must have the Surveys feature enabled.

Only the latest, non-deleted master templates in the `survey` category are returned. Performance review templates are not included.

## Pagination

`limit` and `offset` are optional. When both are omitted, every matching template is returned in a single response.

## Results

```json
{
  "total_count": 1,
  "templates": [
    {
      "id": "b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4",
      "title": "Quarterly Engagement Pulse",
      "updated_at": "2025-01-10T09:30:00.000Z",
      "version": 2,
      "questionnaire": {
        "sections": [
          {
            "id": "2501ee00-0002-51cc-8e1c-6b29548a3d01",
            "body": "<p>Your experience</p>",
            "questions": [
              {
                "id": "2501ee00-0003-51cc-8e1c-6b29548a3d01",
                "body": "<p>What part of your role gives you the most energy right now?</p>",
                "type": "paragraph"
              },
              {
                "id": "2501ee00-0005-51cc-8e1c-6b29548a3d01",
                "body": "<p>How would you rate your work-life balance?</p>",
                "type": "star_rated",
                "metadata": {
                  "mandatory": true,
                  "rating_options": {
                    "1": "Poor",
                    "2": "Fair",
                    "3": "Good",
                    "4": "Very good",
                    "5": "Excellent"
                  }
                }
              }
            ]
          }
        ]
      },
      "default": false,
      "sample": false,
      "disabled": false
    }
  ]
}
```

| key          | type      | description                                                                                                     |
| :----------- | :-------- | :-------------------------------------------------------------------------------------------------------------- |
| total\_count | `integer` | Number of survey templates in the account                                                                       |
| templates    | `array`   | Array of template objects (see [GET /surveys/templates/:id](https://workable.readme.io/reference/survey-templates-get) for the template payload) |

## Error responses

| Status  | Condition                                                                                                                                                            |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | Invalid query parameters (`limit` < 1 or `offset` < 0)                                                                                                               |
| **401** | Missing or invalid token                                                                                                                                             |
| **403** | Missing `r_surveys` scope, account token without `member_id`, the Surveys feature is not enabled for the account, or the user lacks permission to view survey cycles |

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
    "/surveys/templates": {
      "get": {
        "summary": "/surveys/templates",
        "description": "Returns the account's survey master templates. Required scope: `r_surveys`. Requires a user token whose member has permission to view survey cycles, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`. The account must have the Surveys feature enabled.\n\nOnly the latest, non-deleted master templates in the `survey` category are returned. Pagination is optional via `limit` and `offset`; when omitted every template is returned.",
        "operationId": "survey-templates-list",
        "parameters": [
          {
            "name": "limit",
            "in": "query",
            "description": "Maximum number of templates to return. When omitted, all matching templates are returned.",
            "schema": {
              "type": "integer",
              "minimum": 1
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Number of templates to skip (for pagination).",
            "schema": {
              "type": "integer",
              "minimum": 0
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
                    "value": "{\n    \"total_count\": 1,\n    \"templates\": [\n        {\n            \"id\": \"b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4\",\n            \"title\": \"Quarterly Engagement Pulse\",\n            \"updated_at\": \"2025-01-10T09:30:00.000Z\",\n            \"version\": 2,\n            \"questionnaire\": {\n                \"sections\": [\n                    {\n                        \"id\": \"2501ee00-0002-51cc-8e1c-6b29548a3d01\",\n                        \"body\": \"<p>Your experience</p>\",\n                        \"questions\": [\n                            {\n                                \"id\": \"2501ee00-0003-51cc-8e1c-6b29548a3d01\",\n                                \"body\": \"<p>What part of your role gives you the most energy right now?</p>\",\n                                \"type\": \"paragraph\"\n                            },\n                            {\n                                \"id\": \"2501ee00-0005-51cc-8e1c-6b29548a3d01\",\n                                \"body\": \"<p>How would you rate your work-life balance?</p>\",\n                                \"type\": \"star_rated\",\n                                \"metadata\": {\n                                    \"mandatory\": true,\n                                    \"rating_options\": {\n                                        \"1\": \"Poor\",\n                                        \"2\": \"Fair\",\n                                        \"3\": \"Good\",\n                                        \"4\": \"Very good\",\n                                        \"5\": \"Excellent\"\n                                    }\n                                }\n                            }\n                        ]\n                    }\n                ]\n            },\n            \"default\": false,\n            \"sample\": false,\n            \"disabled\": false\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "total_count": {
                      "type": "integer",
                      "example": 1
                    },
                    "templates": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string"
                          },
                          "title": {
                            "type": "string"
                          },
                          "updated_at": {
                            "type": "string",
                            "format": "date-time",
                            "description": "Omitted when unknown"
                          },
                          "version": {
                            "type": "integer"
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
                                          "metadata": {
                                            "type": "object",
                                            "properties": {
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
                                              },
                                              "has_conditional_navigation": {
                                                "type": "boolean"
                                              },
                                              "navigation_config": {
                                                "type": "object",
                                                "properties": {
                                                  "rules": {
                                                    "type": "object",
                                                    "additionalProperties": {
                                                      "type": "object",
                                                      "properties": {
                                                        "type": {
                                                          "type": "string",
                                                          "enum": [
                                                            "next_question",
                                                            "go_to_question",
                                                            "go_to_section",
                                                            "submit"
                                                          ]
                                                        },
                                                        "id": {
                                                          "type": "string",
                                                          "description": "Target question / section id (go_to_question, go_to_section)"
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
                          "default": {
                            "type": "boolean"
                          },
                          "sample": {
                            "type": "boolean"
                          },
                          "disabled": {
                            "type": "boolean"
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
                    "value": "{\n    \"limit\": {\n        \"code\": \"number.min\",\n        \"message\": \"\\\"limit\\\" must be greater than or equal to 1\"\n    }\n}"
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