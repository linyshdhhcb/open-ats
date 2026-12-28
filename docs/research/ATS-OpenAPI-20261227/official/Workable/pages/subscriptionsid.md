---
updatedAt: 2025-06-10T21:55:19.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /subscriptions/:id

Unsubscribe from an event. Required scope: `r_candidates` or `r_employees`. Accessible with all token types.

Use this endpoint for deleting subscriptions. It's recommended to delete obsolete subscriptions if you're a third party.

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
    "/subscriptions/{id}": {
      "delete": {
        "summary": "/subscriptions/:id",
        "description": "Unsubscribe from an event. Required scope: `r_candidates` or `r_employees`. Accessible with all token types.",
        "operationId": "subscriptionsid",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The ID of the webhook subscription",
            "required": true,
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
                    "value": "{}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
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