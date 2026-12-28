---
updatedAt: 2025-12-09T10:21:00.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /departments

Creates a department in your account. Required scope: `w_departments`. Accessible with all token types.

## Request

An example of the request body:

```json
{
    "name": "Commercial",
    "parent_id": null
}
```

## Results

Calling the `POST /departments` endpoint will create a new department and return the newly created department for the account for the account. An example of the response follows:

```json
{
    "id": "3ff4d641",
    "name": "Commercial",
    "parent_id": null,
    "sample": false
}
```

Each `department` will have the following keys:

| key        | type      | description                                                                                |
| :--------- | :-------- | :----------------------------------------------------------------------------------------- |
| id         | `string`  | The department identifier                                                                  |
| name       | `string`  | The name of the department                                                                 |
| parent\_id | `string`  | The department identifier of the parent department or null if it is a top level department |
| sample     | `boolean` | Indicates whether the department is a sample created department                            |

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
    "/departments": {
      "post": {
        "summary": "/departments",
        "description": "Creates a department in your account. Required scope: `w_departments`. Accessible with all token types.",
        "operationId": "departments-post",
        "parameters": [
          {
            "name": "subdomain",
            "in": "path",
            "description": "The account subdomain",
            "schema": {
              "type": "string"
            },
            "required": true
          }
        ],
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "name"
                ],
                "properties": {
                  "name": {
                    "type": "string",
                    "description": "The name of the new department"
                  },
                  "parent_id": {
                    "type": "string",
                    "description": "The department identifier of the parent department if it is a top level department"
                  }
                }
              },
              "examples": {
                "Request Example": {
                  "value": {
                    "name": "Commercial",
                    "parent_id": null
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
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"id\": \"3ff4d641\",\n    \"name\": \"Commercial\",\n    \"parent_id\": null,\n    \"sample\": false\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "3ff4d641"
                    },
                    "name": {
                      "type": "string",
                      "example": "Commercial"
                    },
                    "parent_id": {
                      "type": "string"
                    },
                    "sample": {
                      "type": "boolean",
                      "example": false,
                      "default": true
                    }
                  }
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
          },
          "401": {
            "description": "401",
            "content": {
              "text/plain": {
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
                    "value": ""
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