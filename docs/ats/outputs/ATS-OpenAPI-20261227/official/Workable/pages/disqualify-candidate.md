---
updatedAt: 2025-06-10T22:06:08.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/disqualify

Disqualifies a candidate. Required scope: `w_candidates`. Accessible with all token types.

A complete request would be:

```json
{ 
  "member_id": "13e0eb0e", 
  "disqualification_reason": "Very tardy" 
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
    "/candidates/{id}/disqualify": {
      "post": {
        "summary": "/candidates/:id/disqualify",
        "description": "Disqualifies a candidate. Required scope: `w_candidates`. Accessible with all token types.",
        "operationId": "disqualify-candidate",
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
                  "member_id"
                ],
                "properties": {
                  "member_id": {
                    "type": "string",
                    "description": "The id of the member performing the disqualification"
                  },
                  "disqualify_reason_id": {
                    "type": "string",
                    "description": "The id of the disqualification reason as provided in GET /disqualification_reasons"
                  },
                  "disqualify_note": {
                    "type": "string",
                    "description": "Add additional info regarding the disqualification here. (Max length 256 characters)"
                  },
                  "withdrew": {
                    "type": "boolean",
                    "description": "Indicates the disqualification category, if the candidate withdrew (true). or was rejected (false)"
                  },
                  "disqualification_reason": {
                    "type": "string",
                    "description": "** DEPRECATED ** A short description of why the candidate should be disqualified"
                  }
                }
              }
            }
          }
        },
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "text/plain": {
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