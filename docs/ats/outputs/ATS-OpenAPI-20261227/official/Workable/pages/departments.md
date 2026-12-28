---
updatedAt: 2025-12-09T10:18:56.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /departments

Returns a collection of your account departments. Required scope: `r_account`. Accessible with all token types.

> 🚧 This endpoint uses `r_account` scope which can be enabled through the Integrations section found within the Settings menu. This endpoint is only accessible for accounts that have enabled Employee Management features.

## Results

Calling the `/departments` endpoint will return a collection of the defined `departments` for the account. An example of the response follows:

```json
[
    {
        "id": "3ff4d641",
        "name": "Commercial",
        "parent_id": null
    },
    {
        "id": "3ff4d642",
        "name": "Customer Success",
        "parent_id": "3ff4d641"
    },
    {
        "id": "3ff4d643",
        "name": "Support",
        "parent_id": "3ff4d642"
    },
    {
        "id": "3ff4d644",
        "name": "Marketing",
        "parent_id": "3ff4d641"
    },
    {
        "id": "3ff4d645",
        "name": "Content",
        "parent_id": "3ff4d644"
    },
    {
        "id": "3ff4d646",
        "name": "Sales",
        "parent_id": "3ff4d641"
    },
    {
        "id": "3ff4d647",
        "name": "Account Executive",
        "parent_id": "3ff4d646"
    },
    {
        "id": "3ff4d648",
        "name": "Business Development",
        "parent_id": "3ff4d646"
    },
    {
        "id": "3ff4d649",
        "name": "Engineering",
        "parent_id": null
    },
    {
        "id": "3ff4d64a",
        "name": "Finance",
        "parent_id": null
    },
    {
        "id": "3ff4d64b",
        "name": "HR",
        "parent_id": null
    }
]
```

Each `department` will have the following keys:

| key        | type     | description                                                                                                                                              |
| :--------- | :------- | :------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id         | `string` | The department identifier. Note that this `id` should be used when creating or updating an employee using the `POST` and `PATCH` endpoints respectively. |
| name       | `string` | The name of the department                                                                                                                               |
| parent\_id | `string` | The department identifier of the parent department or null if it is a top level department                                                               |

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
      "get": {
        "summary": "/departments",
        "description": "Returns a collection of your account departments. Required scope: `r_account`. Accessible with all token types.",
        "operationId": "departments",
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
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "[\n    {\n        \"id\": \"3ff4d641\",\n        \"name\": \"Commercial\",\n        \"parent_id\": null\n    },\n    {\n        \"id\": \"3ff4d642\",\n        \"name\": \"Customer Success\",\n        \"parent_id\": \"3ff4d641\"\n    },\n    {\n        \"id\": \"3ff4d643\",\n        \"name\": \"Support\",\n        \"parent_id\": \"3ff4d642\"\n    },\n    {\n        \"id\": \"3ff4d644\",\n        \"name\": \"Marketing\",\n        \"parent_id\": \"3ff4d641\"\n    },\n    {\n        \"id\": \"3ff4d645\",\n        \"name\": \"Content\",\n        \"parent_id\": \"3ff4d644\"\n    },\n    {\n        \"id\": \"3ff4d646\",\n        \"name\": \"Sales\",\n        \"parent_id\": \"3ff4d641\"\n    },\n    {\n        \"id\": \"3ff4d647\",\n        \"name\": \"Account Executive\",\n        \"parent_id\": \"3ff4d646\"\n    },\n    {\n        \"id\": \"3ff4d648\",\n        \"name\": \"Business Development\",\n        \"parent_id\": \"3ff4d646\"\n    },\n    {\n        \"id\": \"3ff4d649\",\n        \"name\": \"Engineering\",\n        \"parent_id\": null\n    },\n    {\n        \"id\": \"3ff4d64a\",\n        \"name\": \"Finance\",\n        \"parent_id\": null\n    },\n    {\n        \"id\": \"3ff4d64b\",\n        \"name\": \"HR\",\n        \"parent_id\": null\n    }\n]"
                  }
                },
                "schema": {
                  "type": "array",
                  "items": {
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
                      }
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