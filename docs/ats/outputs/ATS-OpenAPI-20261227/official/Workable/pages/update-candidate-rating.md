---
updatedAt: 2026-05-15T12:14:23.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/ratings

Updates or creates  an evaluation  for a candidate. Required scope: `w_candidates`. Accessible with all token types. If an evaluation already exists for the given member on the given stage, it is updated. Otherwise, a new one is created. The stage defaults to the candidate's current stage when stage_id is not provided.

A complete request would be:

```json
{
  "member_id": "3dae2a86",
  "stage_id": "3fb20959",
  "comment": "Good, I guess",
  "scale": "thumbs",
  "grade": 1,
  "score_card": {
    "settings": {
      "questions_rateable": true
    },
    "sections": [
      {
        "id": 1,
        "name": "Critical Thinking",
        "traits": [
          {
            "id": 2,
            "name": "Analytical Skills",
            "score": "positive",
            "note": "Demonstrates strong reasoning and structure",
            "questions": [
              {
                "id": 3,
                "body": "Please give an example of how your analytical abilities helped you resolve a difficult situation.",
                "score": "positive"
              },
              {
                "id": 4,
                "body": "Tell me about a complex problem where you were able to find a simple and effective solution.",
                "score": "definite",
                "note": "Looks for clarity and simplification"
              }
            ]
          },
          {
            "id": 5,
            "name": "Decision making",
            "score": "definite",
            "note": "Evaluates judgment under uncertainty",
            "questions": [
              {
                "id": 6,
                "body": "Describe a time when you had to make a complex decision. How did you approach it?",
                "score": "definite"
              },
              {
                "id": 7,
                "body": "Describe a poor decision you made and what you did to correct the outcome.",
                "score": "positive",
                "note": "Assesses accountability and learning"
              }
            ]
          }
        ]
      },
      {
        "id": 8,
        "name": "Personal Effectiveness",
        "traits": [
          {
            "id": 9,
            "name": "Adaptable / Flexible",
            "score": "positive",
            "questions": [
              {
                "id": 10,
                "body": "What strategies have you used to adapt to unexpected changes in your work plans?",
                "score": "positive",
                "note": "Change management and resilience"
              }
            ]
          },
          {
            "id": 11,
            "name": "Tenacity",
            "score": "positive",
            "note": "Persistence in challenging situations",
            "questions": [
              {
                "id": 12,
                "body": "Tell me about a significant work-related setback you have faced and how you handled it.",
                "score": "definite"
              }
            ]
          },
          {
            "id": 13,
            "name": "Ambition",
            "score": "definite",
            "questions": [
              {
                "id": 14,
                "body": "What are your long-term career goals, and how does this role fit into them?",
                "score": "positive"
              },
              {
                "id": 15,
                "body": "Why do you believe you are a strong fit for this role?",
                "score": "definite",
                "note": "Evaluates motivation and role alignment"
              }
            ]
          }
        ]
      }
    ]
  }
}
```

## Grade

Grades should fall within the following range, depending on the scale:

`thumbs`: 0 - 2. Interpreted as “negative” (0), “positive” (1) and “definite” (2) respectively

`stars` : 0 - 4. Interpreted as “one star” to “five stars” respectively

`numbers` : 0 - 9. Interpreted as “1 out of 10” to “10 out of 10” respectively

<br />

## Scorecard IDs

Each section, trait, and question within a `score_card` is assigned to a random but unique identifier (integer). These IDs have no semantic meaning, and exist solely to uniquely identify individual elements for referencing, updates, and tracking across API interactions and internal systems.

<br />

## Required fields

Each scorecard consists of `sections`, each section contains `traits`, and each trait may include `questions`. All levels must be present in the payload. If a trait has no questions, include `"questions": [] ` to maintain a consistent and valid schema.

If an evaluation already exists for the given member on the given stage, it is updated. Otherwise, a new one is created. The stage defaults to the candidate's current stage when stage\_id is not provided.

If an evaluation already exists for the given member on the given stage, it is updated. Otherwise, a new one is created. The stage defaults to the candidate's current stage when stage\_id is not provided.

<br />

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
    "/candidates/{id}/ratings": {
      "put": {
        "summary": "/candidates/:id/ratings",
        "description": "Updates or creates  an evaluation  for a candidate. Required scope: `w_candidates`. Accessible with all token types. If an evaluation already exists for the given member on the given stage, it is updated. Otherwise, a new one is created. The stage defaults to the candidate's current stage when stage_id is not provided.",
        "operationId": "rate-candidate-1",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The candidate's id",
            "required": true,
            "schema": {
              "type": "string"
            }
          }
        ],
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "member_id",
                  "comment",
                  "grade"
                ],
                "properties": {
                  "member_id": {
                    "type": "string",
                    "description": "The member adding the rating"
                  },
                  "stage_id": {
                    "type": "string",
                    "description": "The stage of the rating. If not provided this fallbacks to current stage of candidate",
                    "default": ""
                  },
                  "comment": {
                    "type": "string",
                    "description": "A comment about the scoring of the candidate"
                  },
                  "scale": {
                    "type": "string",
                    "description": "The rating scale that corresponds to the grade. One of `thumbs` (graphic rating), `stars` (star rating) or `numbers` (numeric rating)",
                    "default": "thumbs",
                    "enum": [
                      "thumbs",
                      "stars",
                      "numbers"
                    ]
                  },
                  "grade": {
                    "type": "integer",
                    "description": "The candidate grade. View details in the Grade paragraph above",
                    "format": "int32"
                  },
                  "score": {
                    "type": "string",
                    "description": "**DEPRECATED** One of `negative`, `positive` or `definite`. If the request payload includes score, the scale and grade fields are ignored"
                  },
                  "score_card": {
                    "type": "object",
                    "properties": {
                      "settings": {
                        "type": "object",
                        "properties": {
                          "questions_rateable": {
                            "type": "boolean"
                          }
                        }
                      },
                      "sections": {
                        "type": "array",
                        "items": {
                          "properties": {
                            "id": {
                              "type": "number"
                            },
                            "name": {
                              "type": "string"
                            },
                            "score": {
                              "type": "string",
                              "description": "One of `negative`, `positive` or `definite`"
                            },
                            "traits": {
                              "type": "array",
                              "items": {
                                "properties": {
                                  "id": {
                                    "type": "number"
                                  },
                                  "name": {
                                    "type": "string"
                                  },
                                  "score": {
                                    "type": "string",
                                    "description": "One of `negative`, `positive` or `definite`"
                                  },
                                  "note": {
                                    "type": "string"
                                  },
                                  "questions": {
                                    "type": "array",
                                    "items": {
                                      "properties": {
                                        "id": {
                                          "type": "number"
                                        },
                                        "body": {
                                          "type": "string"
                                        },
                                        "score": {
                                          "type": "string",
                                          "description": "One of `negative`, `positive` or `definite`"
                                        },
                                        "note": {
                                          "type": "string"
                                        }
                                      },
                                      "type": "object",
                                      "required": [
                                        "id",
                                        "body"
                                      ]
                                    }
                                  }
                                },
                                "type": "object",
                                "required": [
                                  "id",
                                  "questions",
                                  "name"
                                ]
                              }
                            }
                          },
                          "type": "object",
                          "required": [
                            "id",
                            "traits",
                            "name"
                          ]
                        }
                      }
                    },
                    "required": [
                      "sections"
                    ]
                  }
                }
              }
            }
          }
        },
        "responses": {
          "200": {
            "description": "OK",
            "content": {
              "application/json": {
                "schema": {
                  "type": "object",
                  "properties": {
                    "name": {
                      "type": "string"
                    }
                  },
                  "required": [
                    "name"
                  ]
                },
                "examples": {
                  "OK": {
                    "summary": "OK",
                    "value": "{}"
                  }
                }
              }
            }
          },
          "201": {
            "description": "201",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": " "
                  }
                }
              }
            }
          },
          "401": {
            "description": "401",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\": \"Not authorized\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Not authorized"
                    }
                  }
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
                    "value": "{\n  \"error\": \"Not found\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Not found"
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