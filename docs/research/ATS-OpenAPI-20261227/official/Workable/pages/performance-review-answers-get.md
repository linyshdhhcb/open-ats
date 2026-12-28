---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/reviews/:id

Returns a review with its questionnaire and saved answers, for the review's reviewer. Required scope: `r_reviews`.

> 🚧 This endpoint uses the `r_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter of the reviewer (the request is then evaluated as that member). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`.

Only the **reviewer** of the review (the member's employee record must be the assigned reviewer) can call this endpoint; anyone else receives `403`, regardless of admin permissions. Review ids are discovered via the `actions.view.url` of the reviews in [GET /review-cycles/:reviewCycleId/tasks](https://workable.readme.io/reference/performance-review-tasks-list).

The response has the same shape as [GET /review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType](https://workable.readme.io/reference/performance-review-form-get). While the review is not yet submitted, `review.write_url` points to [PUT /review-cycles/:reviewCycleId/reviews/:id](https://workable.readme.io/reference/performance-review-answers-submit), which saves or submits the answers.

## Results

```json
{
  "review": {
    "id": "4d3",
    "type": "self",
    "status": "ready",
    "master_template_id": "1000",
    "follower_template_id": null,
    "update_form_url": "/spi/v3/review-cycles/4d3/tasks/4d3/forms/self",
    "state": "draft",
    "submit_deadline": "2024-11-30T00:00:00.000Z",
    "share_deadline": "2024-11-15T00:00:00.000Z",
    "write_url": "/spi/v3/review-cycles/4d3/reviews/4d3"
  },
  "questionnaire": {
    "template_id": "1",
    "overall_rating": 4,
    "sections": [
      {
        "id": "25012984-7b5b-57df-86ce-43d640f23648",
        "name": "<p>Job Performance</p>",
        "rating": 4,
        "questions": [
          {
            "id": "25012946-72fb-5069-8797-6b5ccc2912dd",
            "body": "<p>How do you feel you have performed in fulfilling the core responsibilities of your role?</p>",
            "position": 0,
            "section_id": "25012984-7b5b-57df-86ce-43d640f23648",
            "answer": "I delivered three major projects on time and improved our release process.",
            "type": "paragraph"
          },
          {
            "id": "2501297b-1920-5e4c-b21b-fc3caf56a162",
            "body": "<p>What are your main pillars of improvement?</p>",
            "position": 1,
            "section_id": "25012984-7b5b-57df-86ce-43d640f23648",
            "answer": null,
            "type": "multiple_choice",
            "metadata": {
              "mandatory": true,
              "answer_options": {
                "choices": {
                  "1": "Team building",
                  "2": "Technical skills",
                  "3": "Interpersonal skills"
                }
              }
            },
            "choices": [
              "Technical skills",
              "Interpersonal skills"
            ]
          },
          {
            "id": "2501297b-1920-5e4c-b21b-fc3caf56b295",
            "body": "<p>Section Rating</p>",
            "position": 2,
            "section_id": "25012984-7b5b-57df-86ce-43d640f23648",
            "answer": null,
            "type": "numeric_rated",
            "metadata": {
              "mandatory": true,
              "semantic_type": "section_rating",
              "rating_options": {}
            },
            "choices": [
              "4"
            ]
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
            "choices": [
              "4"
            ]
          }
        ]
      }
    ]
  }
}
```

| key                                                | type             | description                                                                                                                                                                                                         |
| :------------------------------------------------- | :--------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| review                                             | `object`         | The review                                                                                                                                                                                                          |
| review\.id                                         | `string`         | Review SPI key                                                                                                                                                                                                      |
| review\.type                                       | `string`         | One of: `self`, `manager`, `peer`, `upwards`                                                                                                                                                                        |
| review\.status                                     | `string`         | Form status: `ready` once the review's form has been finalized, otherwise `draft`                                                                                                                                   |
| review\.master\_template\_id                       | `string \| null` | Id of the master template configured for this review type in the cycle                                                                                                                                              |
| review\.follower\_template\_id                     | `string \| null` | Id of the customized (follower) template for this review; `null` if the form has not been customized                                                                                                                |
| review\.update\_form\_url                          | `string`         | Relative URL of this review's form endpoint (`GET` to read, `PUT` to customize)                                                                                                                                     |
| review\.state                                      | `string`         | Answering state. One of: `not_started`, `draft`, `submitted`                                                                                                                                                        |
| review\.submit\_deadline                           | `string \| null` | ISO 8601 deadline for submitting the review                                                                                                                                                                         |
| review\.share\_deadline                            | `string \| null` | ISO 8601 deadline for sharing the review                                                                                                                                                                            |
| review\.write\_url                                 | `string \| null` | Relative URL to submit answers. Set only when the caller is the reviewer and the review is not yet submitted                                                                                                        |
| questionnaire                                      | `object`         | The review's questionnaire, merged with any answers saved so far                                                                                                                                                    |
| questionnaire.template\_id                         | `string \| null` | Id of the template the questionnaire was built from                                                                                                                                                                 |
| questionnaire.overall\_rating                      | `number \| null` | Overall rating, when saved                                                                                                                                                                                          |
| questionnaire.sections                             | `array`          | Ordered list of sections                                                                                                                                                                                            |
| questionnaire.sections\[].id                       | `string`         | Section id                                                                                                                                                                                                          |
| questionnaire.sections\[].name                     | `string`         | Section title (may contain HTML)                                                                                                                                                                                    |
| questionnaire.sections\[].rating                   | `number \| null` | Section rating, when saved                                                                                                                                                                                          |
| questionnaire.sections\[].questions                | `array`          | Ordered list of questions                                                                                                                                                                                           |
| questionnaire.sections\[].questions\[].id          | `string`         | Question id (UUID)                                                                                                                                                                                                  |
| questionnaire.sections\[].questions\[].body        | `string`         | Question text (may contain HTML)                                                                                                                                                                                    |
| questionnaire.sections\[].questions\[].position    | `integer`        | Position within the section                                                                                                                                                                                         |
| questionnaire.sections\[].questions\[].section\_id | `string`         | Id of the parent section                                                                                                                                                                                            |
| questionnaire.sections\[].questions\[].type        | `string`         | Question type in snake\_case. One of: `paragraph`, `paragraph_star_rated`, `paragraph_numeric_rated`, `paragraph_custom_rated`, `single_choice`, `multiple_choice`, `star_rated`, `numeric_rated`, `custom_rated`   |
| questionnaire.sections\[].questions\[].answer      | `string \| null` | Free-text answer. Omitted when nothing has been saved for the question                                                                                                                                              |
| questionnaire.sections\[].questions\[].choices     | `array`          | Selected choices. Choice keys are replaced by their labels when the question has `answer_options`; for rating questions this holds the selected rating value. Omitted when empty                                    |
| questionnaire.sections\[].questions\[].metadata    | `object`         | Optional question metadata: `mandatory` (`boolean`), `semantic_type` (`section_rating` or `overall_rating`), `rating_options` (map of rating value to label), `answer_options.choices` (map of choice key to label) |

## Error responses

Error bodies come in three shapes. **400** validation errors are a JSON object keyed by the invalid parameter, e.g. `{"limit": {"code": "number.max", "message": "\"limit\" must be less than or equal to 200"}}`. **401** and **403** are plain-text bodies, e.g. `Required scopes missing: ["r_reviews"]`, or `Forbidden` when the member lacks permission. **404** is JSON, e.g. `{"message": "Review cycle not found"}`.

| Status  | Condition                                                                                                      |
| :------ | :------------------------------------------------------------------------------------------------------------- |
| **400** | `reviewCycleId` or `id` is not a valid SPI key                                                                 |
| **401** | Missing or invalid token                                                                                       |
| **403** | Missing `r_reviews` scope, account token without `member_id`, or the member is not the reviewer of this review |
| **404** | The review does not exist in the cycle, or the cycle is archived or deleted                                    |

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
      "get": {
        "summary": "/review-cycles/:reviewCycleId/reviews/:id",
        "description": "Returns a single review with its questionnaire and the answers saved so far. Required scope: `r_reviews`. Requires a user token, or an account token with the reviewer's `member_id` (an account token without `member_id` gets `403`).\n\nOnly the review's reviewer may call this endpoint. Reviews in archived or deleted cycles return `404`.",
        "operationId": "performance-review-answers-get",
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
            "name": "id",
            "in": "path",
            "required": true,
            "description": "Review SPI key",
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
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"review\": {\n        \"id\": \"4d3\",\n        \"type\": \"self\",\n        \"status\": \"ready\",\n        \"master_template_id\": \"1000\",\n        \"follower_template_id\": null,\n        \"update_form_url\": \"/spi/v3/review-cycles/4d3/tasks/4d3/forms/self\",\n        \"state\": \"draft\",\n        \"submit_deadline\": \"2024-11-30T00:00:00.000Z\",\n        \"share_deadline\": \"2024-11-15T00:00:00.000Z\",\n        \"write_url\": \"/spi/v3/review-cycles/4d3/reviews/4d3\"\n    },\n    \"questionnaire\": {\n        \"template_id\": \"1\",\n        \"overall_rating\": 4,\n        \"sections\": [\n            {\n                \"id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                \"name\": \"<p>Job Performance</p>\",\n                \"rating\": 4,\n                \"questions\": [\n                    {\n                        \"id\": \"25012946-72fb-5069-8797-6b5ccc2912dd\",\n                        \"body\": \"<p>How do you feel you have performed in fulfilling the core responsibilities of your role?</p>\",\n                        \"position\": 0,\n                        \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                        \"answer\": \"I delivered three major projects on time and improved our release process.\",\n                        \"type\": \"paragraph\"\n                    },\n                    {\n                        \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56a162\",\n                        \"body\": \"<p>What are your main pillars of improvement?</p>\",\n                        \"position\": 1,\n                        \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                        \"answer\": null,\n                        \"type\": \"multiple_choice\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"answer_options\": {\n                                \"choices\": {\n                                    \"1\": \"Team building\",\n                                    \"2\": \"Technical skills\",\n                                    \"3\": \"Interpersonal skills\"\n                                }\n                            }\n                        },\n                        \"choices\": [\n                            \"Technical skills\",\n                            \"Interpersonal skills\"\n                        ]\n                    },\n                    {\n                        \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b295\",\n                        \"body\": \"<p>Section Rating</p>\",\n                        \"position\": 2,\n                        \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                        \"answer\": null,\n                        \"type\": \"numeric_rated\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"semantic_type\": \"section_rating\",\n                            \"rating_options\": {}\n                        },\n                        \"choices\": [\n                            \"4\"\n                        ]\n                    }\n                ]\n            },\n            {\n                \"id\": \"25012984-7b5b-57df-86ce-43d640f23610\",\n                \"name\": \"<p>Overall rating</p>\",\n                \"rating\": null,\n                \"questions\": [\n                    {\n                        \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b335\",\n                        \"body\": \"<p>Overall rating</p>\",\n                        \"position\": 0,\n                        \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23610\",\n                        \"answer\": null,\n                        \"type\": \"numeric_rated\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"semantic_type\": \"overall_rating\",\n                            \"rating_options\": {}\n                        },\n                        \"choices\": [\n                            \"4\"\n                        ]\n                    }\n                ]\n            }\n        ]\n    }\n}"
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
                          "description": "Review SPI key"
                        },
                        "type": {
                          "type": "string",
                          "enum": [
                            "self",
                            "manager",
                            "peer",
                            "upwards"
                          ],
                          "description": "Review type"
                        },
                        "status": {
                          "type": "string",
                          "enum": [
                            "ready",
                            "draft"
                          ],
                          "description": "Form status: `ready` once the review's form has been finalized, otherwise `draft`"
                        },
                        "master_template_id": {
                          "type": "string",
                          "nullable": true,
                          "description": "Id of the master template configured for this review type in the cycle"
                        },
                        "follower_template_id": {
                          "type": "string",
                          "nullable": true,
                          "description": "Id of the follower (customized) template for this review, or `null` if the form has not been customized"
                        },
                        "update_form_url": {
                          "type": "string",
                          "description": "Relative URL of the form endpoint for this review (GET to read, PUT to customize)"
                        },
                        "state": {
                          "type": "string",
                          "enum": [
                            "not_started",
                            "draft",
                            "submitted"
                          ],
                          "description": "Answering state of the review"
                        },
                        "submit_deadline": {
                          "type": "string",
                          "nullable": true,
                          "format": "date-time",
                          "description": "Deadline for submitting the review"
                        },
                        "share_deadline": {
                          "type": "string",
                          "nullable": true,
                          "format": "date-time",
                          "description": "Deadline for sharing the review"
                        },
                        "write_url": {
                          "type": "string",
                          "nullable": true,
                          "description": "Relative URL to submit answers. Present only when the caller is the reviewer and the review is not yet submitted; otherwise `null`"
                        }
                      }
                    },
                    "questionnaire": {
                      "type": "object",
                      "properties": {
                        "template_id": {
                          "type": "string",
                          "nullable": true,
                          "description": "Id of the template the questionnaire was built from"
                        },
                        "overall_rating": {
                          "type": "number",
                          "nullable": true,
                          "description": "Overall rating, when one has been saved"
                        },
                        "sections": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "description": "Section id"
                              },
                              "name": {
                                "type": "string",
                                "description": "Section title (may contain HTML)"
                              },
                              "rating": {
                                "type": "number",
                                "nullable": true,
                                "description": "Section rating, when one has been saved"
                              },
                              "position": {
                                "type": "integer",
                                "description": "Section position"
                              },
                              "questions": {
                                "type": "array",
                                "items": {
                                  "type": "object",
                                  "properties": {
                                    "id": {
                                      "type": "string",
                                      "description": "Question id (UUID)"
                                    },
                                    "body": {
                                      "type": "string",
                                      "description": "Question text (may contain HTML)"
                                    },
                                    "position": {
                                      "type": "integer",
                                      "description": "Position of the question within its section"
                                    },
                                    "section_id": {
                                      "type": "string",
                                      "description": "Id of the section the question belongs to"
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
                                      ],
                                      "description": "Question type in snake_case"
                                    },
                                    "answer": {
                                      "type": "string",
                                      "nullable": true,
                                      "description": "Free-text answer, when one has been saved"
                                    },
                                    "rating": {
                                      "type": "number",
                                      "nullable": true,
                                      "description": "Rating, when one has been saved"
                                    },
                                    "choices": {
                                      "type": "array",
                                      "items": {
                                        "type": "string"
                                      },
                                      "description": "Selected choices. For choice questions with answer options, the choice keys are replaced by their labels; for rating questions this is the selected rating value"
                                    },
                                    "metadata": {
                                      "type": "object",
                                      "properties": {
                                        "mandatory": {
                                          "type": "boolean",
                                          "description": "Whether an answer is required"
                                        },
                                        "semantic_type": {
                                          "type": "string",
                                          "enum": [
                                            "section_rating",
                                            "overall_rating"
                                          ],
                                          "description": "Semantic role of the question"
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
                                        },
                                        "has_conditional_navigation": {
                                          "type": "boolean"
                                        },
                                        "navigation_config": {
                                          "type": "object"
                                        }
                                      },
                                      "description": "Optional question metadata"
                                    }
                                  }
                                }
                              }
                            }
                          }
                        }
                      },
                      "description": "The review's questionnaire (sections and questions) merged with any saved answers"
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
                    "value": "{\n    \"id\": {\n        \"code\": \"spiKey.format\",\n        \"message\": \"\\\"id\\\" must be a valid spi key\"\n    }\n}"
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
                    "value": "{\n    \"message\": \"Review not found\"\n}"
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