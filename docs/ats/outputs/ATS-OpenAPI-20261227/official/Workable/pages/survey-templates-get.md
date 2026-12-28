---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /surveys/templates/:id

Returns a single survey master template by id. Required scope: `r_surveys`.

> 🚧 This endpoint uses the `r_surveys` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to view survey cycles, or an **account token** together with the `member_id` query parameter of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. The account must have the Surveys feature enabled.

Only the latest, non-deleted master template in the `survey` category is returned. Templates belonging to a different category (for example performance reviews) return `404`.

## Results

```json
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
            "id": "2501ee00-0004-51cc-8e1c-6b29548a3d01",
            "body": "<p>Do you feel supported by your manager?</p>",
            "type": "single_choice",
            "metadata": {
              "mandatory": true,
              "answer_options": {
                "choices": {
                  "yes": "Yes",
                  "no": "No"
                }
              },
              "has_conditional_navigation": true,
              "navigation_config": {
                "rules": {
                  "yes": {
                    "type": "next_question"
                  },
                  "no": {
                    "type": "go_to_question",
                    "id": "2501ee00-0006-51cc-8e1c-6b29548a3d01"
                  }
                }
              }
            }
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
          },
          {
            "id": "2501ee00-0006-51cc-8e1c-6b29548a3d01",
            "body": "<p>What could your manager do differently?</p>",
            "type": "paragraph"
          }
        ]
      }
    ]
  },
  "default": false,
  "sample": false,
  "disabled": false
}
```

| key                                                                              | type      | description                                                                                                                                                                                                       |
| :------------------------------------------------------------------------------- | :-------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                                                                               | `string`  | Master template id                                                                                                                                                                                                |
| title                                                                            | `string`  | Title of the template                                                                                                                                                                                             |
| updated\_at                                                                      | `string`  | ISO 8601 timestamp of the last update in the template registry (omitted when unknown)                                                                                                                             |
| version                                                                          | `integer` | Template version                                                                                                                                                                                                  |
| questionnaire                                                                    | `object`  | Template questionnaire                                                                                                                                                                                            |
| questionnaire.sections                                                           | `array`   | Ordered list of sections                                                                                                                                                                                          |
| questionnaire.sections\[].id                                                     | `string`  | Section id                                                                                                                                                                                                        |
| questionnaire.sections\[].body                                                   | `string`  | Section title / header text (may contain HTML)                                                                                                                                                                    |
| questionnaire.sections\[].questions                                              | `array`   | Ordered list of questions in the section                                                                                                                                                                          |
| questionnaire.sections\[].questions\[].id                                        | `string`  | Question id                                                                                                                                                                                                       |
| questionnaire.sections\[].questions\[].body                                      | `string`  | Question text (may contain HTML)                                                                                                                                                                                  |
| questionnaire.sections\[].questions\[].type                                      | `string`  | Question type in snake\_case. One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated` |
| questionnaire.sections\[].questions\[].metadata                                  | `object`  | Optional metadata for the question                                                                                                                                                                                |
| questionnaire.sections\[].questions\[].metadata.mandatory                        | `boolean` | Whether an answer is required                                                                                                                                                                                     |
| questionnaire.sections\[].questions\[].metadata.semantic\_type                   | `string`  | Semantic role of the question. One of: `section_rating`, `overall_rating`                                                                                                                                         |
| questionnaire.sections\[].questions\[].metadata.rating\_options                  | `object`  | Map of rating value to label                                                                                                                                                                                      |
| questionnaire.sections\[].questions\[].metadata.answer\_options                  | `object`  | Map of choice key to label, wrapped under `choices`                                                                                                                                                               |
| questionnaire.sections\[].questions\[].metadata.has\_conditional\_navigation     | `boolean` | Whether the question uses conditional navigation (skip logic)                                                                                                                                                     |
| questionnaire.sections\[].questions\[].metadata.navigation\_config.rules         | `object`  | Map of choice key to navigation rule                                                                                                                                                                              |
| questionnaire.sections\[].questions\[].metadata.navigation\_config.rules.\*.type | `string`  | Where to go when the choice is selected. One of: `next_question`, `go_to_question`, `go_to_section`, `submit`                                                                                                     |
| questionnaire.sections\[].questions\[].metadata.navigation\_config.rules.\*.id   | `string`  | Target question / section id. Present for `go_to_question` and `go_to_section`                                                                                                                                    |
| default                                                                          | `boolean` | Whether this is a default template                                                                                                                                                                                |
| sample                                                                           | `boolean` | Whether this is a sample template                                                                                                                                                                                 |
| disabled                                                                         | `boolean` | Whether the template is disabled                                                                                                                                                                                  |

## Error responses

| Status  | Condition                                                                                                                                                            |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **401** | Missing or invalid token                                                                                                                                             |
| **403** | Missing `r_surveys` scope, account token without `member_id`, the Surveys feature is not enabled for the account, or the user lacks permission to view survey cycles |
| **404** | No survey template exists with the supplied id                                                                                                                       |

Error bodies: `401` / `403` responses are plain text holding the reason (e.g. `Required scopes missing: ["r_surveys"]`). `404` responses are JSON of the form `{"message": "..."}`.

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
    "/surveys/templates/{id}": {
      "get": {
        "summary": "/surveys/templates/:id",
        "description": "Returns a single survey master template by its id. Required scope: `r_surveys`. Requires a user token whose member has permission to view survey cycles, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`. The account must have the Surveys feature enabled.\n\nOnly the latest, non-deleted master template in the `survey` category is returned. Templates belonging to a different category (e.g. performance reviews) return `404`.",
        "operationId": "survey-templates-get",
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
                    "value": "{\n    \"id\": \"b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4\",\n    \"title\": \"Quarterly Engagement Pulse\",\n    \"updated_at\": \"2025-01-10T09:30:00.000Z\",\n    \"version\": 2,\n    \"questionnaire\": {\n        \"sections\": [\n            {\n                \"id\": \"2501ee00-0002-51cc-8e1c-6b29548a3d01\",\n                \"body\": \"<p>Your experience</p>\",\n                \"questions\": [\n                    {\n                        \"id\": \"2501ee00-0003-51cc-8e1c-6b29548a3d01\",\n                        \"body\": \"<p>What part of your role gives you the most energy right now?</p>\",\n                        \"type\": \"paragraph\"\n                    },\n                    {\n                        \"id\": \"2501ee00-0004-51cc-8e1c-6b29548a3d01\",\n                        \"body\": \"<p>Do you feel supported by your manager?</p>\",\n                        \"type\": \"single_choice\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"answer_options\": {\n                                \"choices\": {\n                                    \"yes\": \"Yes\",\n                                    \"no\": \"No\"\n                                }\n                            },\n                            \"has_conditional_navigation\": true,\n                            \"navigation_config\": {\n                                \"rules\": {\n                                    \"yes\": {\n                                        \"type\": \"next_question\"\n                                    },\n                                    \"no\": {\n                                        \"type\": \"go_to_question\",\n                                        \"id\": \"2501ee00-0006-51cc-8e1c-6b29548a3d01\"\n                                    }\n                                }\n                            }\n                        }\n                    },\n                    {\n                        \"id\": \"2501ee00-0005-51cc-8e1c-6b29548a3d01\",\n                        \"body\": \"<p>How would you rate your work-life balance?</p>\",\n                        \"type\": \"star_rated\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"rating_options\": {\n                                \"1\": \"Poor\",\n                                \"2\": \"Fair\",\n                                \"3\": \"Good\",\n                                \"4\": \"Very good\",\n                                \"5\": \"Excellent\"\n                            }\n                        }\n                    },\n                    {\n                        \"id\": \"2501ee00-0006-51cc-8e1c-6b29548a3d01\",\n                        \"body\": \"<p>What could your manager do differently?</p>\",\n                        \"type\": \"paragraph\"\n                    }\n                ]\n            }\n        ]\n    },\n    \"default\": false,\n    \"sample\": false,\n    \"disabled\": false\n}"
                  }
                },
                "schema": {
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
                    "value": "{\n    \"message\": \"Template with id b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4 not found\"\n}"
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