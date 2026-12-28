---
updatedAt: 2025-06-10T22:06:41.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /timeoff/categories

Lists the time off categories configured for your account. Required scope: `r_timeoff`.

<br />

> 🚧 This particular endpoint uses `r_timeoff` scope, which can be enabled through the Integrations section found within the Settings menu.

## Results

Calling the `/timeoff/categories` endpoint will return a collection of all time off categories configured for an account. An example of the response follows:

```json
{
	"categories": [
		{
			"id": "76e",
			"name": "Paid time off ",
			"type": "paid",
			"description": "For vacations, holidays and other paid time away from work."
		},
		{
			"id": "76f",
			"name": "Sick leave",
			"type": "paid",
			"description": "For paid time away from work due to illness or sickness."
		},
		{
			"id": "770",
			"name": "Unpaid leave",
			"type": "unpaid",
			"description": "For unpaid time away from work."
		}
	]
}
```

Each `timeoff category` will have the following keys:

| key         | type     | description                                            |
| :---------- | :------- | :----------------------------------------------------- |
| id          | `string` | Unique identifier for the time off category            |
| name        | `string` | The name of the time off category                      |
| type        | `string` | Two different types are supported, `paid` and `unpaid` |
| description | `string` | A short description of the time off category           |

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
    "/timeoff/categories": {
      "get": {
        "summary": "/timeoff/categories",
        "description": "Lists the time off categories configured for your account. Required scope: `r_timeoff`.",
        "operationId": "timeoffcategories",
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n\t\"categories\": [\n\t\t{\n\t\t\t\"id\": \"76e\",\n\t\t\t\"name\": \"Paid time off \",\n\t\t\t\"type\": \"paid\",\n\t\t\t\"description\": \"For vacations, holidays and other paid time away from work.\"\n\t\t},\n\t\t{\n\t\t\t\"id\": \"76f\",\n\t\t\t\"name\": \"Sick leave\",\n\t\t\t\"type\": \"paid\",\n\t\t\t\"description\": \"For paid time away from work due to illness or sickness.\"\n\t\t},\n\t\t{\n\t\t\t\"id\": \"770\",\n\t\t\t\"name\": \"Unpaid leave\",\n\t\t\t\"type\": \"unpaid\",\n\t\t\t\"description\": \"For unpaid time away from work.\"\n\t\t},\n\t\t{\n\t\t\t\"id\": \"7f1\",\n\t\t\t\"name\": \"Maternity leave\",\n\t\t\t\"type\": \"paid\",\n\t\t\t\"description\": \"\"\n\t\t},\n\t\t{\n\t\t\t\"id\": \"809\",\n\t\t\t\"name\": \"rrewrew\",\n\t\t\t\"type\": \"paid\",\n\t\t\t\"description\": \"\"\n\t\t}\n\t]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "categories": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "76e"
                          },
                          "name": {
                            "type": "string",
                            "example": "Paid time off "
                          },
                          "type": {
                            "type": "string",
                            "example": "paid"
                          },
                          "description": {
                            "type": "string",
                            "example": "For vacations, holidays and other paid time away from work."
                          }
                        }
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