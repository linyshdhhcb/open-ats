---
updatedAt: 2025-06-10T22:06:11.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/relocate

Moves a candidate to another job. Required scope: `w_candidates`. Accessible with all token types.

> ❗️ Copy vs Relocate
>
> The only difference between these two endpoints is that the Copy method preserves the source candidate while the Relocate method deletes it.

> 📘 Want to retrieve the created candidate?
>
> This endpoint creates a new candidate on the specified job and stage. To get the new candidate follow the URL from the body of the response.

A complete request would be

```json
{ 
  "member_id": "13e0eb0e", 
  "target_job_shortcode": "GROOV005", 
  "target_stage": "applied" 
}
```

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
    "/candidates/{id}/relocate": {
      "post": {
        "summary": "/candidates/:id/relocate",
        "description": "Moves a candidate to another job. Required scope: `w_candidates`. Accessible with all token types.",
        "operationId": "relocate-candidates",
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
                  "target_job_shortcode"
                ],
                "properties": {
                  "member_id": {
                    "type": "string",
                    "description": "The member perfoming the relocation"
                  },
                  "target_job_shortcode": {
                    "type": "string",
                    "description": "The shortcode of the job that the candidate will be moved to"
                  },
                  "target_stage": {
                    "type": "string",
                    "description": "The stage the candidate should be moved to"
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
                    "value": "{\n  \"candidate\": {\n    \"id\": \"3fc9a80f\",\n    \"url\": \"https://groove-tech.workable.com/spi/v3/candidates/3fc9a80f\"\n  }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "candidate": {
                      "type": "object",
                      "properties": {
                        "id": {
                          "type": "string",
                          "example": "3fc9a80f"
                        },
                        "url": {
                          "type": "string",
                          "example": "https://groove-tech.workable.com/spi/v3/candidates/3fc9a80f"
                        }
                      }
                    }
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