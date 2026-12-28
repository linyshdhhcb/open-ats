---
updatedAt: 2025-06-10T22:33:20.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /members/:id

Deactivates a member. Required scope: `w_members`. Accessible with all token types.

## Results

Calling the `DELETE /members/:id` endpoint will deactivate the given member. In case the member is not found, a`404 Not Found` error will be returned. In case of any other error a `422 Unprocessable Entity` will be returned. In case of a successful deactivation a `204 No Content` response will be returned. You can always reactivate the member by using the [`POST /members/:id/enable`](https://workable.readme.io/reference/members-enable) endpoint.

It is important to note here that it is not allowed to delete the last admin or last HRIS admin member of the account. It is also not allowed to delete a member if the member is the **only** one who is an admin and also an HRIS admin. In cases like that, an `422 Unprocessable Entity` error is expected.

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
    "/members/{id}": {
      "delete": {
        "summary": "/members/:id",
        "description": "Deactivates a member. Required scope: `w_members`. Accessible with all token types.",
        "operationId": "members-delete",
        "parameters": [
          {
            "name": "subdomain",
            "in": "path",
            "description": "The account subdomain",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "id",
            "in": "path",
            "description": "The id of the member to be deactivated",
            "schema": {
              "type": "string"
            },
            "required": true
          }
        ],
        "responses": {
          "204": {
            "description": "204",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": ""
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
                    "value": "{\n    \"error\": \"Not found\"\n}"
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
          },
          "422": {
            "description": "422",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"error\": \"Something went wrong\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Something went wrong"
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