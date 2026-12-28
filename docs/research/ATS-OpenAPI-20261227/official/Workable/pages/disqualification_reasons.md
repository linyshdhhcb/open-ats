---
updatedAt: 2025-06-10T22:18:29.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /disqualification_reasons

Returns a collection of account’s disqualification reasons. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the `/disqualification_reasons` endpoint will return a collection of the account’s disqualification reasons used while disqualifying candidates.

Each `disqualification reason` will have the following keys:

| key                 | type      | description                                                                                                   |
| :------------------ | :-------- | :------------------------------------------------------------------------------------------------------------ |
| id                  | `string`  | The disqualification unique key                                                                               |
| description         | `string`  | The string disqualification reason description                                                                |
| candidate\_withdrew | `boolean` | If true the disqualification reason is of category “candidate withdrew”. Otherwise is of “candidate rejected” |
| position            | `integer` | The position of the disqualification rule in the disqualification list                                        |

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
    "/disqualification_reasons": {
      "get": {
        "summary": "/disqualification_reasons",
        "description": "Returns a collection of account’s disqualification reasons. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "disqualification_reasons",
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
          "400": {
            "description": "400",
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