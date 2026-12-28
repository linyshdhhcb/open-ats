---
updatedAt: 2026-10-05T07:16:03.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /requisitions/custom_attributes

Returns the field metadata of the account's requisition custom attributes. Required scope: `r_requisitions`. Accessible with all token types for accounts with Hiring Plan.

## Results

Calling the `/requisitions/custom_attributes` endpoint will return the field metadata of the account's requisition custom attributes.

> 📘 Choices are fetched separately
>
> This endpoint does not return the choices of `dropdown` and `multiple_choice` attributes. Use [/requisitions/custom\_attributes/:id/choices](https://workable.readme.io/reference/requisitions-custom-attributes-choices) to fetch the allowed choices of a specific attribute.

| key                | type    | description                            |
| :----------------- | :------ | :------------------------------------- |
| custom\_attributes | `array` | Array of requisition custom attributes |

Each requisition custom attribute will have the following keys:

| key     | type      | description                                                                                                                                                        |
| :------ | :-------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id      | `string`  | The requisition custom attribute identifier                                                                                                                        |
| slug    | `string`  | The key used to set the attribute's value when creating or updating a requisition                                                                                  |
| type    | `string`  | The field type. Can be one of short\_text, free\_text, bulleted\_list, numeric, boolean, date, dropdown, multiple\_choice, file, salary, salary\_range, signature. |
| enabled | `boolean` | Whether the attribute is enabled for the account                                                                                                                   |
| label   | `string`  | The label of the attribute                                                                                                                                         |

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
    "/requisitions/custom_attributes": {
      "get": {
        "summary": "/requisitions/custom_attributes",
        "description": "Returns the field metadata of the account's requisition custom attributes. Choices for `dropdown` and `multiple_choice` attributes are not included; fetch them with `/requisitions/custom_attributes/:id/choices`. Required scope: `r_requisitions`. Accessible with all token types for accounts with Hiring Plan.",
        "operationId": "requisitions-custom-attributes",
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"custom_attributes\": [\n        {\n            \"id\": \"4d7\",\n            \"slug\": \"cost_center\",\n            \"type\": \"short_text\",\n            \"enabled\": true,\n            \"label\": \"Cost center\"\n        },\n        {\n            \"id\": \"52e\",\n            \"slug\": \"budget_owner\",\n            \"type\": \"dropdown\",\n            \"enabled\": true,\n            \"label\": \"Budget owner\"\n        },\n        {\n            \"id\": \"52f\",\n            \"slug\": \"office_locations\",\n            \"type\": \"multiple_choice\",\n            \"enabled\": true,\n            \"label\": \"Office locations\"\n        },\n        {\n            \"id\": \"4fe\",\n            \"slug\": \"backfill\",\n            \"type\": \"boolean\",\n            \"enabled\": false,\n            \"label\": \"Is this a backfill?\"\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "custom_attributes": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "description": "The requisition custom attribute's id",
                            "example": "52e"
                          },
                          "slug": {
                            "type": "string",
                            "description": "The key used to set this attribute's value when creating or updating a requisition",
                            "example": "budget_owner"
                          },
                          "type": {
                            "type": "string",
                            "description": "The attribute's field type",
                            "enum": [
                              "short_text",
                              "free_text",
                              "bulleted_list",
                              "numeric",
                              "boolean",
                              "date",
                              "dropdown",
                              "multiple_choice",
                              "file",
                              "salary",
                              "salary_range",
                              "signature"
                            ],
                            "example": "dropdown"
                          },
                          "enabled": {
                            "type": "boolean",
                            "description": "Whether the attribute is enabled for the account",
                            "example": true
                          },
                          "label": {
                            "type": "string",
                            "description": "The attribute's label",
                            "example": "Budget owner"
                          }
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