---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /surveys/templates

Creates a survey master template. Required scope: `w_surveys`.

> 🚧 This endpoint uses the `w_surveys` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token** whose member has permission to manage survey templates, or an **account token** together with the `member_id` of such a member (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. Pass `member_id` as a query parameter (`?member_id=...`), not in the request body: the body rejects unknown fields with `400`. The account must have the Surveys feature enabled. The template is saved in the `survey` category; use the [list endpoint](https://workable.readme.io/reference/survey-templates-list) to retrieve it afterwards.

The request body is validated before authorization, so an invalid body returns `400` even when the token lacks the required scope or permission.

> 📘 Unknown keys are rejected with `400`.

## Request body

```json
{
  "title": "Quarterly Engagement Pulse",
  "questionnaire": {
    "sections": [
      {
        "body": "Your experience",
        "questions": [
          {
            "body": "What part of your role gives you the most energy right now?",
            "type": "paragraph"
          },
          {
            "body": "Do you feel supported by your manager?",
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
                  "yes": { "type": "submit" },
                  "no": { "type": "go_to_question", "id": "7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f" }
                }
              }
            }
          },
          {
            "id": "7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f",
            "body": "What could your manager do differently?",
            "type": "paragraph"
          }
        ]
      }
    ]
  }
}
```

| key                                                                              | type             | description                                                                                                                                                                                                                                                                        |
| :------------------------------------------------------------------------------- | :--------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| title                                                                            | `string`         | Title of the template (required, trimmed)                                                                                                                                                                                                                                          |
| questionnaire.sections                                                           | `array`          | Ordered list of sections (required)                                                                                                                                                                                                                                                |
| questionnaire.sections\[].id                                                     | `string`         | Optional client-assigned id (UUID)                                                                                                                                                                                                                                                 |
| questionnaire.sections\[].body                                                   | `string`         | Section title / header text (required, may contain HTML)                                                                                                                                                                                                                           |
| questionnaire.sections\[].position                                               | `integer`        | Order of the section (≥ 0). Defaults to the section's index when omitted                                                                                                                                                                                                           |
| questionnaire.sections\[].questions                                              | `array`          | Ordered list of questions (required, may be empty)                                                                                                                                                                                                                                 |
| questionnaire.sections\[].questions\[].id                                        | `string`         | Optional client-assigned id (UUID). Required if another question's navigation rule needs to target it                                                                                                                                                                              |
| questionnaire.sections\[].questions\[].body                                      | `string`         | Question text (required, may contain HTML)                                                                                                                                                                                                                                         |
| questionnaire.sections\[].questions\[].position                                  | `integer`        | Order of the question within the section (≥ 0). Defaults to the question's index when omitted                                                                                                                                                                                      |
| questionnaire.sections\[].questions\[].type                                      | `string`         | Question type. Accepts snake\_case (e.g. `single_choice`) or PascalCase (e.g. `SingleChoice`). One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated` |
| questionnaire.sections\[].questions\[].metadata                                  | `object \| null` | Optional question metadata                                                                                                                                                                                                                                                         |
| questionnaire.sections\[].questions\[].metadata.mandatory                        | `boolean`        | Whether an answer is required                                                                                                                                                                                                                                                      |
| questionnaire.sections\[].questions\[].metadata.semantic\_type                   | `string`         | Semantic role of the question. Accepts snake\_case or PascalCase. One of: `section_rating`, `overall_rating`                                                                                                                                                                       |
| questionnaire.sections\[].questions\[].metadata.rating\_options                  | `object`         | Map of rating value to label (string values)                                                                                                                                                                                                                                       |
| questionnaire.sections\[].questions\[].metadata.answer\_options.choices          | `object`         | Map of choice key to label (string values)                                                                                                                                                                                                                                         |
| questionnaire.sections\[].questions\[].metadata.has\_conditional\_navigation     | `boolean`        | Enables conditional navigation (skip logic). When `true`, `navigation_config` is required                                                                                                                                                                                          |
| questionnaire.sections\[].questions\[].metadata.navigation\_config.rules         | `object`         | Map of choice key to navigation rule (required when `navigation_config` is present)                                                                                                                                                                                                |
| questionnaire.sections\[].questions\[].metadata.navigation\_config.rules.\*.type | `string`         | Rule type. Accepts snake\_case or camelCase. One of: `next_question`, `go_to_question`, `go_to_section`, `submit`                                                                                                                                                                  |
| questionnaire.sections\[].questions\[].metadata.navigation\_config.rules.\*.id   | `string`         | Target question / section id (UUID). Required for `go_to_question` and `go_to_section`; not allowed for other types                                                                                                                                                                |

## Response

The created template is returned with status `201`, in snake\_case, with the ids and version assigned by the template registry.

```json
{
  "id": "b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4",
  "title": "Quarterly Engagement Pulse",
  "updated_at": "2025-01-10T09:30:00Z",
  "version": 1,
  "questionnaire": {
    "sections": [
      {
        "id": "2501ee00-0002-51cc-8e1c-6b29548a3d01",
        "body": "Your experience",
        "questions": [
          {
            "id": "2501ee00-0003-51cc-8e1c-6b29548a3d01",
            "body": "What part of your role gives you the most energy right now?",
            "type": "paragraph"
          },
          {
            "id": "2501ee00-0004-51cc-8e1c-6b29548a3d01",
            "body": "Do you feel supported by your manager?",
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
                    "type": "submit"
                  },
                  "no": {
                    "type": "go_to_question",
                    "id": "7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f"
                  }
                }
              }
            }
          },
          {
            "id": "7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f",
            "body": "What could your manager do differently?",
            "type": "paragraph"
          }
        ]
      }
    ]
  }
}
```

See [GET /surveys/templates/:id](https://workable.readme.io/reference/survey-templates-get) for the full field reference. `default`, `sample` and `disabled` are included only when returned by the template registry.

## Error responses

| Status  | Condition                                                                                                                                                                                                                                        |
| :------ | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** | Validation failed (missing `title` or `questionnaire`, missing section / question `body`, invalid `type`, `semantic_type` or navigation rule type, non-UUID ids, `has_conditional_navigation: true` without `navigation_config`, unknown fields) |
| **401** | Missing or invalid token                                                                                                                                                                                                                         |
| **403** | Missing `w_surveys` scope, account token without `member_id`, the Surveys feature is not enabled for the account, or the user lacks permission to manage survey templates                                                                        |
| **409** | `{"message": "Template title already exists", "errorCode": "template_title_already_exists"}`: a template with the same title already exists                                                                                                      |

Error bodies: `401` / `403` responses are plain text holding the reason (e.g. `Required scopes missing: ["w_surveys"]`). `400` validation errors are JSON keyed by the offending field, e.g. `{"title": {"code": "any.required", "message": "\"title\" is required"}}`.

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
      "post": {
        "summary": "/surveys/templates",
        "description": "Creates a survey master template for the account. Required scope: `w_surveys`. Requires a user token whose member has permission to manage survey templates, or an account token with the `member_id` of such a member; an account token without `member_id` gets `403`. Send `member_id` as a query parameter, not in the body. The account must have the Surveys feature enabled. The body is validated before authorization.\n\n`position` is auto-assigned when omitted. `type`, `semantic_type` and navigation rule `type` accept snake_case or PascalCase/camelCase. Unknown keys are rejected. The response is returned in snake_case.",
        "operationId": "survey-templates-create",
        "requestBody": {
          "required": true,
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "title",
                  "questionnaire"
                ],
                "additionalProperties": false,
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
                              "description": "Optional client-assigned id"
                            },
                            "body": {
                              "type": "string",
                              "description": "Section title / header text"
                            },
                            "position": {
                              "type": "integer",
                              "minimum": 0,
                              "description": "Defaults to the section's index when omitted."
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
                                    "description": "Optional client-assigned id"
                                  },
                                  "body": {
                                    "type": "string",
                                    "description": "Question text"
                                  },
                                  "position": {
                                    "type": "integer",
                                    "minimum": 0,
                                    "description": "Defaults to the question's index when omitted."
                                  },
                                  "type": {
                                    "type": "string",
                                    "description": "One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated`. PascalCase equivalents are also accepted."
                                  },
                                  "metadata": {
                                    "type": [
                                      "object",
                                      "null"
                                    ],
                                    "additionalProperties": false,
                                    "properties": {
                                      "mandatory": {
                                        "type": "boolean"
                                      },
                                      "semantic_type": {
                                        "type": "string",
                                        "description": "One of: `section_rating`, `overall_rating` (PascalCase also accepted)."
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
                                      },
                                      "has_conditional_navigation": {
                                        "type": "boolean",
                                        "description": "When `true`, `navigation_config` is required."
                                      },
                                      "navigation_config": {
                                        "type": "object",
                                        "required": [
                                          "rules"
                                        ],
                                        "properties": {
                                          "rules": {
                                            "type": "object",
                                            "description": "Map of choice key to navigation rule",
                                            "additionalProperties": {
                                              "type": "object",
                                              "required": [
                                                "type"
                                              ],
                                              "properties": {
                                                "type": {
                                                  "type": "string",
                                                  "description": "One of: `next_question`, `go_to_question`, `go_to_section`, `submit` (camelCase also accepted)."
                                                },
                                                "id": {
                                                  "type": "string",
                                                  "format": "uuid",
                                                  "description": "Target id. Required for `go_to_question` / `go_to_section`, forbidden otherwise."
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
                }
              },
              "examples": {
                "Request": {
                  "value": "{\n    \"title\": \"Quarterly Engagement Pulse\",\n    \"questionnaire\": {\n        \"sections\": [\n            {\n                \"body\": \"Your experience\",\n                \"questions\": [\n                    {\n                        \"body\": \"What part of your role gives you the most energy right now?\",\n                        \"type\": \"paragraph\"\n                    },\n                    {\n                        \"body\": \"Do you feel supported by your manager?\",\n                        \"type\": \"single_choice\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"answer_options\": {\n                                \"choices\": {\n                                    \"yes\": \"Yes\",\n                                    \"no\": \"No\"\n                                }\n                            },\n                            \"has_conditional_navigation\": true,\n                            \"navigation_config\": {\n                                \"rules\": {\n                                    \"yes\": {\n                                        \"type\": \"submit\"\n                                    },\n                                    \"no\": {\n                                        \"type\": \"go_to_question\",\n                                        \"id\": \"7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f\"\n                                    }\n                                }\n                            }\n                        }\n                    },\n                    {\n                        \"id\": \"7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f\",\n                        \"body\": \"What could your manager do differently?\",\n                        \"type\": \"paragraph\"\n                    }\n                ]\n            }\n        ]\n    }\n}"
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
                    "value": "{\n    \"id\": \"b2f0c1de-5a7e-4c1b-9d2a-0f6c3e8a91d4\",\n    \"title\": \"Quarterly Engagement Pulse\",\n    \"updated_at\": \"2025-01-10T09:30:00Z\",\n    \"version\": 1,\n    \"questionnaire\": {\n        \"sections\": [\n            {\n                \"id\": \"2501ee00-0002-51cc-8e1c-6b29548a3d01\",\n                \"body\": \"Your experience\",\n                \"questions\": [\n                    {\n                        \"id\": \"2501ee00-0003-51cc-8e1c-6b29548a3d01\",\n                        \"body\": \"What part of your role gives you the most energy right now?\",\n                        \"type\": \"paragraph\"\n                    },\n                    {\n                        \"id\": \"2501ee00-0004-51cc-8e1c-6b29548a3d01\",\n                        \"body\": \"Do you feel supported by your manager?\",\n                        \"type\": \"single_choice\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"answer_options\": {\n                                \"choices\": {\n                                    \"yes\": \"Yes\",\n                                    \"no\": \"No\"\n                                }\n                            },\n                            \"has_conditional_navigation\": true,\n                            \"navigation_config\": {\n                                \"rules\": {\n                                    \"yes\": {\n                                        \"type\": \"submit\"\n                                    },\n                                    \"no\": {\n                                        \"type\": \"go_to_question\",\n                                        \"id\": \"7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f\"\n                                    }\n                                }\n                            }\n                        }\n                    },\n                    {\n                        \"id\": \"7d1e2f30-4a5b-4c6d-8e9f-0a1b2c3d4e5f\",\n                        \"body\": \"What could your manager do differently?\",\n                        \"type\": \"paragraph\"\n                    }\n                ]\n            }\n        ]\n    }\n}"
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
          "400": {
            "description": "400",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"questionnaire\": {\n        \"sections\": {\n            \"0\": {\n                \"body\": {\n                    \"code\": \"any.required\",\n                    \"message\": \"\\\"questionnaire.sections[0].body\\\" is required\"\n                }\n            }\n        }\n    }\n}"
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
                    "value": "Required scopes missing: [\"w_surveys\"]"
                  }
                },
                "schema": {
                  "type": "string",
                  "description": "Plain-text reason. `Required scopes missing: [...]` for a missing scope, or `Forbidden` when the Surveys feature is disabled or the member lacks permission."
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
            "description": "Required when using an account token: the member (SPI key, from `GET /members`) to act as. The request is evaluated with that member's permissions; without it the request gets `403`. Ignored for user tokens. Must be sent as a query parameter, not in the body.",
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