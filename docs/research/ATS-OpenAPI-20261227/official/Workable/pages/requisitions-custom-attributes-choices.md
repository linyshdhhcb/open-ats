---
updatedAt: 2026-10-05T07:16:03.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /requisitions/custom_attributes/:id/choices

Returns the allowed choices of a requisition custom attribute. Required scope: `r_requisitions`. Accessible with all token types for accounts with Hiring Plan.

## Results

Calling the `/requisitions/custom_attributes/:id/choices` endpoint will return the allowed choices of the specified requisition custom attribute, ordered by position. The attribute must be enabled and of type `dropdown` or `multiple_choice`.

Results are paginated with the `limit` (default 50, maximum 1000) and `offset` (default 0) query parameters. Use `total` to determine whether more choices remain.

| key     | type      | description                                                                      |
| :------ | :-------- | :------------------------------------------------------------------------------- |
| choices | `array`   | Array of choices                                                                 |
| total   | `integer` | The total number of choices of the attribute, regardless of `limit` and `offset` |

Each choice will have the following keys:

| key          | type     | description                                                                        |
| :----------- | :------- | :--------------------------------------------------------------------------------- |
| id           | `string` | The choice identifier. Use this value when setting the attribute on a requisition. |
| body         | `string` | The label of the choice                                                            |
| hint         | `string` | The hint of the choice                                                             |
| translations | `object` | The label (`body`) and `hint` of the choice, keyed by language code                |

## Errors

| status | description                                                                                   |
| :----- | :-------------------------------------------------------------------------------------------- |
| 404    | No requisition custom attribute with the specified `id` exists in the account                 |
| 422    | The attribute is not of type `dropdown` or `multiple_choice`, or the attribute is not enabled |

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
    "/requisitions/custom_attributes/{id}/choices": {
      "get": {
        "summary": "/requisitions/custom_attributes/:id/choices",
        "description": "Returns the allowed choices of an enabled `dropdown` or `multiple_choice` requisition custom attribute, ordered by position. Required scope: `r_requisitions`. Accessible with all token types for accounts with Hiring Plan.",
        "operationId": "requisitions-custom-attributes-choices",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The requisition custom attribute's id, as returned by `/requisitions/custom_attributes`",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Specifies the number of choices to retrieve (optional). Defaults to 50, maximum 1000.",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 50
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Specifies the number of choices to skip (optional). Defaults to 0.",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 0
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
                    "value": "{\n    \"choices\": [\n        {\n            \"id\": \"1227\",\n            \"body\": \"Finance\",\n            \"hint\": null,\n            \"translations\": {\n                \"en\": {\n                    \"body\": \"Finance\",\n                    \"hint\": null\n                }\n            }\n        },\n        {\n            \"id\": \"1228\",\n            \"body\": \"Engineering\",\n            \"hint\": null,\n            \"translations\": {\n                \"en\": {\n                    \"body\": \"Engineering\",\n                    \"hint\": null\n                }\n            }\n        }\n    ],\n    \"total\": 2\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "choices": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "description": "The choice's id. Use this value when setting the attribute on a requisition.",
                            "example": "1227"
                          },
                          "body": {
                            "type": "string",
                            "description": "The choice's label",
                            "example": "Finance"
                          },
                          "hint": {
                            "type": [
                              "string",
                              "null"
                            ],
                            "description": "The choice's hint",
                            "example": null
                          },
                          "translations": {
                            "type": "object",
                            "description": "The choice's label and hint per language code",
                            "additionalProperties": {
                              "type": "object",
                              "properties": {
                                "body": {
                                  "type": "string",
                                  "example": "Finance"
                                },
                                "hint": {
                                  "type": [
                                    "string",
                                    "null"
                                  ],
                                  "example": null
                                }
                              }
                            }
                          }
                        }
                      }
                    },
                    "total": {
                      "type": "integer",
                      "description": "The total number of choices of the attribute, regardless of `limit` and `offset`",
                      "example": 2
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
                    "value": "{\n    \"error\": \"Not authorized\"\n}"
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
            "description": "404 - No requisition custom attribute with the specified id exists in the account. The response has an empty body."
          },
          "422": {
            "description": "422 - The attribute is not of type `dropdown` or `multiple_choice`, or it is not enabled",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"error\": \"Requisition custom attribute 4d7 does not have choices\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Requisition custom attribute 4d7 does not have choices"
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