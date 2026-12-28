---
updatedAt: 2026-10-22T07:09:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /review-cycles/:reviewCycleId/employees/:employeeId

Returns an employee's review task in a cycle with the reviews, questionnaires and answers the caller may see. Required scope: `r_reviews`.

> 🚧 This endpoint uses the `r_reviews` scope, which must be enabled through the Integrations section found within the Settings menu.

Requires a **user token**, or an **account token** together with the `member_id` query parameter (the request is then evaluated with that member's permissions). An account token without `member_id` gets `403` `Account tokens need a member_id for this operation`. `member_id` is ignored for user tokens.

The member must be able to view review cycles: either through the **View review cycles** permission (global or scoped role), or through **View employee directory** in an account with performance reviews enabled.

The member must participate in the employee's review: as the reviewee, the reviewing manager, a manager higher in the reporting line, a peer or upward reviewer, or as a global or scoped review admin. Otherwise the endpoint returns `404`.

Within the task, `reviews` only contains the reviews the member is allowed to see. Members who are only peer or upward reviewers of the employee see just the review(s) they wrote. Each review is returned in the same shape as [GET /review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType](https://workable.readme.io/reference/performance-review-form-get).

The `view` action URL of an active task in [GET /review-cycles/:reviewCycleId/tasks](https://workable.readme.io/reference/performance-review-tasks-list) points to this endpoint.

## Results

```json
{
  "id": "4d3",
  "status": "ready",
  "state": "in_progress",
  "review_cycle": {
    "id": "4d3",
    "name": "Annual Review 2024",
    "state": "active",
    "customization_start_date": "2024-10-01T00:00:00.000Z",
    "customization_end_date": "2024-10-15T00:00:00.000Z"
  },
  "reviewee": {
    "id": "4d4",
    "name": "Doe, Jane"
  },
  "manager": {
    "id": "4d3",
    "name": "Smith, John"
  },
  "reviews": [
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
        "write_url": null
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
    },
    {
      "review": {
        "id": "4d4",
        "type": "manager",
        "status": "ready",
        "master_template_id": "1001",
        "follower_template_id": null,
        "update_form_url": "/spi/v3/review-cycles/4d3/tasks/4d3/forms/manager",
        "state": "not_started",
        "submit_deadline": "2024-11-20T00:00:00.000Z",
        "share_deadline": "2024-11-25T00:00:00.000Z",
        "write_url": "/spi/v3/review-cycles/4d3/reviews/4d4"
      },
      "questionnaire": {
        "template_id": "3",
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
  ]
}
```

| key           | type             | description                                                                                                                                                                                      |
| :------------ | :--------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id            | `string`         | Review task (aggregate) SPI key                                                                                                                                                                  |
| status        | `string`         | Form preparation status. One of: `ready`, `draft`, `not_ready`                                                                                                                                   |
| state         | `string`         | Overall state of the task. One of: `not_started`, `in_progress`, `shared`, `signed`                                                                                                              |
| review\_cycle | `object`         | `id`, `name`, `state`, `customization_start_date`, `customization_end_date` of the cycle                                                                                                         |
| reviewee      | `object`         | The employee being reviewed: `id` (SPI key) and `name` (`Lastname, Firstname`)                                                                                                                   |
| manager       | `object \| null` | The reviewing manager: `id` and `name`                                                                                                                                                           |
| reviews       | `array`          | Visible reviews, each an object with `review` and `questionnaire` (see [GET /review-cycles/:reviewCycleId/tasks/:id/forms/:reviewType](https://workable.readme.io/reference/performance-review-form-get) for the full field list) |

## Error responses

Error bodies come in three shapes. **400** validation errors are a JSON object keyed by the invalid parameter, e.g. `{"limit": {"code": "number.max", "message": "\"limit\" must be less than or equal to 200"}}`. **401** and **403** are plain-text bodies, e.g. `Required scopes missing: ["r_reviews"]`, or `Forbidden` when the member lacks permission. **404** is JSON, e.g. `{"message": "Review cycle not found"}`.

| Status  | Condition                                                                                                                |
| :------ | :----------------------------------------------------------------------------------------------------------------------- |
| **400** | `reviewCycleId` or `employeeId` is not a valid SPI key                                                                   |
| **401** | Missing or invalid token                                                                                                 |
| **403** | Missing `r_reviews` scope, account token without `member_id`, or the member cannot view review cycles                    |
| **404** | The employee has no review task in the cycle, the member does not participate in it, or the cycle is archived or deleted |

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
    "/review-cycles/{reviewCycleId}/employees/{employeeId}": {
      "get": {
        "summary": "/review-cycles/:reviewCycleId/employees/:employeeId",
        "description": "Returns an employee's review task (aggregate) in a cycle, including every review the caller may see, each with its questionnaire and saved answers. Required scope: `r_reviews`. Requires a user token, or an account token with `member_id` (the request is then evaluated with that member's permissions); an account token without `member_id` gets `403`. The caller must be able to view review cycles: either the `View review cycles` permission (global or scoped), or `View employee directory` in an account with performance reviews enabled.\n\nThe caller must participate in the employee's review (reviewee, manager, someone in the reporting line, reviewer, or scoped/global review admin); otherwise `404`. Callers who are only peer or upward reviewers see just their own review.",
        "operationId": "performance-review-employee-aggregate",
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
            "name": "employeeId",
            "in": "path",
            "required": true,
            "description": "Employee SPI key of the reviewee",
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
                    "value": "{\n    \"id\": \"4d3\",\n    \"status\": \"ready\",\n    \"state\": \"in_progress\",\n    \"review_cycle\": {\n        \"id\": \"4d3\",\n        \"name\": \"Annual Review 2024\",\n        \"state\": \"active\",\n        \"customization_start_date\": \"2024-10-01T00:00:00.000Z\",\n        \"customization_end_date\": \"2024-10-15T00:00:00.000Z\"\n    },\n    \"reviewee\": {\n        \"id\": \"4d4\",\n        \"name\": \"Doe, Jane\"\n    },\n    \"manager\": {\n        \"id\": \"4d3\",\n        \"name\": \"Smith, John\"\n    },\n    \"reviews\": [\n        {\n            \"review\": {\n                \"id\": \"4d3\",\n                \"type\": \"self\",\n                \"status\": \"ready\",\n                \"master_template_id\": \"1000\",\n                \"follower_template_id\": null,\n                \"update_form_url\": \"/spi/v3/review-cycles/4d3/tasks/4d3/forms/self\",\n                \"state\": \"draft\",\n                \"submit_deadline\": \"2024-11-30T00:00:00.000Z\",\n                \"share_deadline\": \"2024-11-15T00:00:00.000Z\",\n                \"write_url\": null\n            },\n            \"questionnaire\": {\n                \"template_id\": \"1\",\n                \"overall_rating\": 4,\n                \"sections\": [\n                    {\n                        \"id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                        \"name\": \"<p>Job Performance</p>\",\n                        \"rating\": 4,\n                        \"questions\": [\n                            {\n                                \"id\": \"25012946-72fb-5069-8797-6b5ccc2912dd\",\n                                \"body\": \"<p>How do you feel you have performed in fulfilling the core responsibilities of your role?</p>\",\n                                \"position\": 0,\n                                \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                                \"answer\": \"I delivered three major projects on time and improved our release process.\",\n                                \"type\": \"paragraph\"\n                            },\n                            {\n                                \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56a162\",\n                                \"body\": \"<p>What are your main pillars of improvement?</p>\",\n                                \"position\": 1,\n                                \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                                \"answer\": null,\n                                \"type\": \"multiple_choice\",\n                                \"metadata\": {\n                                    \"mandatory\": true,\n                                    \"answer_options\": {\n                                        \"choices\": {\n                                            \"1\": \"Team building\",\n                                            \"2\": \"Technical skills\",\n                                            \"3\": \"Interpersonal skills\"\n                                        }\n                                    }\n                                },\n                                \"choices\": [\n                                    \"Technical skills\",\n                                    \"Interpersonal skills\"\n                                ]\n                            },\n                            {\n                                \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b295\",\n                                \"body\": \"<p>Section Rating</p>\",\n                                \"position\": 2,\n                                \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23648\",\n                                \"answer\": null,\n                                \"type\": \"numeric_rated\",\n                                \"metadata\": {\n                                    \"mandatory\": true,\n                                    \"semantic_type\": \"section_rating\",\n                                    \"rating_options\": {}\n                                },\n                                \"choices\": [\n                                    \"4\"\n                                ]\n                            }\n                        ]\n                    },\n                    {\n                        \"id\": \"25012984-7b5b-57df-86ce-43d640f23610\",\n                        \"name\": \"<p>Overall rating</p>\",\n                        \"rating\": null,\n                        \"questions\": [\n                            {\n                                \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b335\",\n                                \"body\": \"<p>Overall rating</p>\",\n                                \"position\": 0,\n                                \"section_id\": \"25012984-7b5b-57df-86ce-43d640f23610\",\n                                \"answer\": null,\n                                \"type\": \"numeric_rated\",\n                                \"metadata\": {\n                                    \"mandatory\": true,\n                                    \"semantic_type\": \"overall_rating\",\n                                    \"rating_options\": {}\n                                },\n                                \"choices\": [\n                                    \"4\"\n                                ]\n                            }\n                        ]\n                    }\n                ]\n            }\n        },\n        {\n            \"review\": {\n                \"id\": \"4d4\",\n                \"type\": \"manager\",\n                \"status\": \"ready\",\n                \"master_template_id\": \"1001\",\n                \"follower_template_id\": null,\n                \"update_form_url\": \"/spi/v3/review-cycles/4d3/tasks/4d3/forms/manager\",\n                \"state\": \"not_started\",\n                \"submit_deadline\": \"2024-11-20T00:00:00.000Z\",\n                \"share_deadline\": \"2024-11-25T00:00:00.000Z\",\n                \"write_url\": \"/spi/v3/review-cycles/4d3/reviews/4d4\"\n            },\n            \"questionnaire\": {\n                \"template_id\": \"3\",\n                \"overall_rating\": null,\n                \"sections\": [\n                    {\n                        \"id\": \"25012962-fd35-5082-aaed-dafc65bb3c29\",\n                        \"name\": \"<p>Job Performance</p>\",\n                        \"rating\": null,\n                        \"questions\": [\n                            {\n                                \"id\": \"25012920-c56d-5b70-b968-834e49ed95d4\",\n                                \"body\": \"<p>Are there any areas where the employee's performance could improve?</p>\",\n                                \"position\": 0,\n                                \"section_id\": \"25012962-fd35-5082-aaed-dafc65bb3c29\",\n                                \"type\": \"paragraph\"\n                            },\n                            {\n                                \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b265\",\n                                \"body\": \"<p>Section Rating</p>\",\n                                \"position\": 1,\n                                \"section_id\": \"25012962-fd35-5082-aaed-dafc65bb3c29\",\n                                \"type\": \"numeric_rated\",\n                                \"metadata\": {\n                                    \"mandatory\": true,\n                                    \"semantic_type\": \"section_rating\",\n                                    \"rating_options\": {}\n                                }\n                            }\n                        ]\n                    },\n                    {\n                        \"id\": \"25012902-3adc-4a89-88a0-62a105b06fdd\",\n                        \"name\": \"<p>Overall Rating</p>\",\n                        \"rating\": null,\n                        \"questions\": [\n                            {\n                                \"id\": \"2501297b-1920-5e4c-b21b-fc3caf56b335\",\n                                \"body\": \"<p>Overall Rating</p>\",\n                                \"position\": 0,\n                                \"section_id\": \"25012902-3adc-4a89-88a0-62a105b06fdd\",\n                                \"type\": \"custom_rated\",\n                                \"metadata\": {\n                                    \"mandatory\": true,\n                                    \"semantic_type\": \"overall_rating\",\n                                    \"rating_options\": {\n                                        \"1\": \"Meets expectations\",\n                                        \"2\": \"Exceeds expectations\"\n                                    }\n                                }\n                            }\n                        ]\n                    }\n                ]\n            }\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "description": "Review task (aggregate) SPI key"
                    },
                    "status": {
                      "type": "string",
                      "enum": [
                        "ready",
                        "draft",
                        "not_ready"
                      ],
                      "description": "Form preparation status of the task"
                    },
                    "state": {
                      "type": "string",
                      "enum": [
                        "not_started",
                        "in_progress",
                        "shared",
                        "signed"
                      ],
                      "description": "Overall state of the task"
                    },
                    "review_cycle": {
                      "type": "object",
                      "properties": {
                        "id": {
                          "type": "string",
                          "description": "Review cycle SPI key"
                        },
                        "name": {
                          "type": "string"
                        },
                        "state": {
                          "type": "string",
                          "enum": [
                            "draft",
                            "scheduled",
                            "in_preparation",
                            "active",
                            "ended"
                          ]
                        },
                        "customization_start_date": {
                          "type": "string",
                          "nullable": true,
                          "format": "date-time"
                        },
                        "customization_end_date": {
                          "type": "string",
                          "nullable": true,
                          "format": "date-time"
                        }
                      }
                    },
                    "reviewee": {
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
                      }
                    },
                    "manager": {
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
                      "description": "Reviewing manager, or `null`"
                    },
                    "reviews": {
                      "type": "array",
                      "items": {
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
                      },
                      "description": "Reviews of the aggregate visible to the caller"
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
                    "value": "{\n    \"employeeId\": {\n        \"code\": \"spiKey.format\",\n        \"message\": \"\\\"employeeId\\\" must be a valid spi key\"\n    }\n}"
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