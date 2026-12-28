---
updatedAt: 2026-02-27T11:32:19.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /subscriptions

Retrieves a list with your active subscriptions. Required scope: `r_candidates` or `r_employees`. Accessible with all token types.

Use this endpoint to list your subscriptions.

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
    "/subscriptions": {
      "get": {
        "summary": "/subscriptions",
        "description": "Subscribe to an event. Required scope: `r_candidates` or `r_employees`. Accessible with all token types.",
        "operationId": "subscriptions",
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"subscriptions\": [\n    {\n      \"id\": 772571818,\n      \"target\": \"https://www.acme.com/workable_subscriptions\",\n      \"valid_until\": \"2021-09-11T11:34:34.685Z\",\n      \"created_at\": \"2020-09-11T11:34:34.685Z\",\n      \"stage_slug\": \"applied\",\n      \"job_shortcode\": \"JOB2001\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "subscriptions": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "integer",
                            "example": 772571818,
                            "default": 0
                          },
                          "target": {
                            "type": "string",
                            "example": "https://www.acme.com/workable_subscriptions"
                          },
                          "valid_until": {
                            "type": "string",
                            "example": "2021-09-11T11:34:34.685Z"
                          },
                          "created_at": {
                            "type": "string",
                            "example": "2020-09-11T11:34:34.685Z"
                          },
                          "stage_slug": {
                            "type": "string",
                            "example": "applied"
                          },
                          "job_shortcode": {
                            "type": "string",
                            "example": "JOB2001"
                          }
                        }
                      }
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
                    "value": "{}"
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