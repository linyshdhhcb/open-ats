---
updatedAt: 2025-06-13T08:14:56.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /timeoff/balances

Returns a collection of your time off balances concerning all time off categories. Required scope: `r_timeoff`.

<br/>

> 🚧 This particular endpoint uses `r_timeoff` scope, which can be enabled through the Integrations section found within the Settings menu. Account level tokens need `employee_id` as query parameter to work.

## Results

Calling the `/timeoff/balances` endpoint will return a collection of all time off balances for a specific employee for the current cycle. An example of the response follows:

```json
{
	"balances": [
		{
			"units_available": "13.00",
			"units_carry_over_available": "0.00",
			"units_used": "0.00",
			"has_unlimited_timeoff": false,
			"category_id": "76f",
			"time_off_tracking_unit": "full_days",
			"name": "Sick leave",
			"description": "For paid time away from work due to illness or sickness."
		},
		{
			"units_available": "1.62",
			"units_carry_over_available": "0.00",
			"units_used": "0.00",
			"has_unlimited_timeoff": false,
			"category_id": "76e",
			"time_off_tracking_unit": "half_days",
			"name": "Paid time off ",
			"description": "For vacations, holidays and other paid time away from work."
		}
	]
}
```

Each `timeoff balance` will have the following keys:

| key                           | type      | description                                                                            |
| :---------------------------- | :-------- | :------------------------------------------------------------------------------------- |
| units\_available              | `string`  | A string representation of the available units for the specific time off category      |
| units\_carry\_over\_available | `string`  | A string representation of the available units derived from a previous time off cycle  |
| units\_used                   | `string`  | A string representation of the units used during the current cycle                     |
| has\_unlimited\_timeoff       | `boolean` | A boolean representation whether the category refers to an unlimited time off category |
| category\_id                  | `string`  | The uid of the time off category                                                       |
| time\_off\_tracking\_unit     | `integer` | Time off tracking unit, `half_days` or `full_days` are the valid options               |
| description                   | `string`  | A description of the time off category implied by the time off balance                 |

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
    "/timeoff/balances": {
      "get": {
        "summary": "/timeoff/balances",
        "description": "Returns a collection of your time off balances concerning all time off categories. Required scope: `r_timeoff`.",
        "operationId": "timeoffbalances",
        "parameters": [
          {
            "name": "employee_id",
            "in": "query",
            "description": "The employee to retrieve time off requests for. Required for account tokens. Optional for user tokens — when omitted, defaults to the authenticated user's employee.",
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
                    "value": "{\n\t\"balances\": [\n\t\t{\n\t\t\t\"units_available\": \"13.00\",\n\t\t\t\"units_carry_over_available\": \"0.00\",\n\t\t\t\"units_used\": \"0.00\",\n\t\t\t\"has_unlimited_timeoff\": false,\n\t\t\t\"category_id\": \"76f\",\n\t\t\t\"time_off_tracking_unit\": \"full_days\",\n\t\t\t\"name\": \"Sick leave\",\n\t\t\t\"description\": \"For paid time away from work due to illness or sickness.\"\n\t\t},\n\t\t{\n\t\t\t\"units_available\": \"1.62\",\n\t\t\t\"units_carry_over_available\": \"0.00\",\n\t\t\t\"units_used\": \"0.00\",\n\t\t\t\"has_unlimited_timeoff\": false,\n\t\t\t\"category_id\": \"76e\",\n\t\t\t\"time_off_tracking_unit\": \"half_days\",\n\t\t\t\"name\": \"Paid time off \",\n\t\t\t\"description\": \"For vacations, holidays and other paid time away from work.\"\n\t\t}\n\t]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "balances": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "units_available": {
                            "type": "string",
                            "example": "13.00"
                          },
                          "units_carry_over_available": {
                            "type": "string",
                            "example": "0.00"
                          },
                          "units_used": {
                            "type": "string",
                            "example": "0.00"
                          },
                          "has_unlimited_timeoff": {
                            "type": "boolean",
                            "example": false,
                            "default": true
                          },
                          "category_id": {
                            "type": "string",
                            "example": "76f"
                          },
                          "time_off_tracking_unit": {
                            "type": "string",
                            "example": "full_days"
                          },
                          "name": {
                            "type": "string",
                            "example": "Sick leave"
                          },
                          "description": {
                            "type": "string",
                            "example": "For paid time away from work due to illness or sickness."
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