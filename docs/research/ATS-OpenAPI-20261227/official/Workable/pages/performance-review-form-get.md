---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType

Returns a review of a review task together with its questionnaire. Required scope: `r_reviews`.

> 🚧 This endpoint uses the `r_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. `member_id` is ignored for user tokens.

The member must have the **View review cycles** permission, be the reviewee, be the task's reviewing manager, or be a manager higher in the reviewee's reporting line.

Returns the review of the given type within the task (with its status and template ids) together with its questionnaire (sections and questions). Any answers saved so far are merged into the questions. Task ids (`:id`) and the available review types are discovered via [GET /review-cycles/:reviewCycleId/tasks](https://workable.readme.io/reference/performance-review-tasks-list); each review there carries this endpoint as its `update_form_url`. Use [PUT](https://workable.readme.io/reference/performance-review-form-update) on the same URL to customize the form.

> 📘 When a task has several reviews of the same type (for example multiple peer reviews), the first one is returned.

## Path parameters

| Parameter     | Type     | Description                                  |
| :------------ | :------- | :------------------------------------------- |
| reviewCycleId | `string` | Review cycle SPI key                         |
| id            | `string` | Review task (aggregate) SPI key              |
| reviewType    | `string` | One of: `self`, `manager`, `peer`, `upwards` |

## Results

```json
{
  "review": {
    "id": "4d6",
    "type": "manager",
    "status": "draft",
    "master_template_id": "3001",
    "follower_template_id": null,
    "update_form_url": "/spi/v3/review-cycles/4d6/tasks/4d4/forms/manager",
    "state": "not_started",
    "submit_deadline": "2024-11-25T00:00:00.000Z",
    "share_deadline": "2024-11-27T00:00:00.000Z",
    "write_url": "/spi/v3/review-cycles/4d6/reviews/4d6"
  },
  "questionnaire": {
    "template_id": "7",
    "overall_rating": null,
    "sections": [
      {
        "id": "25012962-fd35-5082-aaed-dafc65bb3c29",
        "name": "<p>Job Performance</p>",
        "rating": null,
        "questions": [
          {
            "id": "25012920-c56d-5b70-b968-834e49ed95d4",
            "body": "<p>Are there any areas where the employee's performance could improve?</p>",
            "position": 0,
            "section_id": "25012962-fd35-5082-aaed-dafc65bb3c29",
            "type": "paragraph"
          },
          {
            "id": "2501297b-1920-5e4c-b21b-fc3caf56b265",
            "body": "<p>Section Rating</p>",
            "position": 1,
            "section_id": "25012962-fd35-5082-aaed-dafc65bb3c29",
            "type": "numeric_rated",
            "metadata": {
              "mandatory": true,
              "semantic_type": "section_rating",
              "rating_options": {}
            }
          }
        ]
      },
      {
        "id": "25012902-3adc-4a89-88a0-62a105b06fdd",
        "name": "<p>Overall Rating</p>",
        "rating": null,
        "questions": [
          {
            "id": "2501297b-1920-5e4c-b21b-fc3caf56b335",
            "body": "<p>Overall Rating</p>",
            "position": 0,
            "section_id": "25012902-3adc-4a89-88a0-62a105b06fdd",
            "type": "custom_rated",
            "metadata": {
              "mandatory": true,
              "semantic_type": "overall_rating",
              "rating_options": {
                "1": "Meets expectations",
                "2": "Exceeds expectations"
              }
            }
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

| Status  | Condition                                                                                                            |
| :------ | :------------------------------------------------------------------------------------------------------------------- |
| **400** | `reviewCycleId` or `id` is not a valid SPI key, or `reviewType` is not one of `self`, `manager`, `peer`, `upwards`   |
| **401** | Missing or invalid token                                                                                             |
| **403** | Missing `r_reviews` scope, account token without `member_id`, or the member is not allowed to view the review's form |
| **404** | The task does not exist or does not belong to the cycle, or it has no review of the requested type                   |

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
    "/review-cycles/{reviewCycleId}/tasks/{id}/forms/{reviewType}": {
      "get": {
        "summary": "/review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType",
        "description": "Returns the review of the given type within a review task, together with its questionnaire (sections and questions, merged with any saved answers). Required scope: `r_reviews`. Requires a user token, or an account token with `member_id` (the request is then evaluated with that member's permissions); an account token without `member_id` gets `403`.\n\nThe caller must have the `View review cycles` permission, be the reviewee, be the task's reviewing manager, or be in the reviewee's reporting line. Task ids and available review types are discovered via the tasks list.",
        "operationId": "performance-review-form-get",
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
            "description": "Review task (aggregate) SPI key, as returned by the tasks list",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "reviewType",
            "in": "path",
            "required": true,
            "description": "Review type",
            "schema": {
              "type": "string",
              "enum": [
                "self",
                "manager",
                "peer",
                "upwards"
              ]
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
                    "value": "{\n    \"review\": {\n        \"id\": \"4d6\",\n        \"type\": \"manager\",\n        \"status\": \"draft\",\n        \"master_template_id\": \"3001\",\n        \"follower_template_id\": null,\n        \"update_form_url\": \"/spi/v3/review-cycles/4d6/tasks/4d4/forms/manager\",\n        \"state\": \"not_started\",\n        \"submit_deadline\": \"2024-11-25T00:00:00.000Z\",\n        \"share_deadline\": \"2024-11-27T00:00:00.000Z\",\n        \"write_url\": \"/spi/v3/review-cycles/4d6/reviews/4d6\"\n    },\n    \"questionnaire\": {\n        \"template_id\": \"7\",\n        \"overall_rating\": null,\n        \"sections\": [\n            {\n                \"id\": \"25012962-fd35-5082-aaed-dafc65bb3c29\",\n                \"name\": \"<p>Job Performance</p>\",\n                \"rating\": null,\n                \"questions\": [\n                    {\n                        \"id\": \"25012920-c56d-5b70-b968-834e49ed95d4\",\n                        \"body\": \"<p>Are there any areas where the employee's performance could improve?</p>\",\n                        \"position\": 0,\n                        \"section_id\": \"25012962-fd35-5082-aaed-dafc65bb3c29\",\n                        \"type\": \"paragraph\"\n                    },\n                    {\n                        \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b265\",\n                        \"body\": \"<p>Section Rating</p>\",\n                        \"position\": 1,\n                        \"section_id\": \"25012962-fd35-5082-aaed-dafc65bb3c29\",\n                        \"type\": \"numeric_rated\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"semantic_type\": \"section_rating\",\n                            \"rating_options\": {}\n                        }\n                    }\n                ]\n            },\n            {\n                \"id\": \"25012902-3adc-4a89-88a0-62a105b06fdd\",\n                \"name\": \"<p>Overall Rating</p>\",\n                \"rating\": null,\n                \"questions\": [\n                    {\n                        \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b335\",\n                        \"body\": \"<p>Overall Rating</p>\",\n                        \"position\": 0,\n                        \"section_id\": \"25012902-3adc-4a89-88a0-62a105b06fdd\",\n                        \"type\": \"custom_rated\",\n                        \"metadata\": {\n                            \"mandatory\": true,\n                            \"semantic_type\": \"overall_rating\",\n                            \"rating_options\": {\n                                \"1\": \"Meets expectations\",\n                                \"2\": \"Exceeds expectations\"\n                            }\n                        }\n                    }\n                ]\n            }\n        ]\n    }\n}"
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
                    "value": "{\n    \"reviewType\": {\n        \"code\": \"any.only\",\n        \"message\": \"\\\"reviewType\\\" must be one of [manager, self, peer, upwards]\"\n    }\n}"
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
                    "value": "{\n    \"message\": \"Review aggregate not found\"\n}"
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