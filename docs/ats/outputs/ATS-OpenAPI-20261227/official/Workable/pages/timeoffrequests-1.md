---
updatedAt: 2026-04-21T11:09:59.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /timeoff/requests

Returns a collection of time off requests. Required scope: `r_timeoff`.

<br />

> 🚧 This endpoint uses the `r_timeoff` scope, which can be enabled through the Integrations section found within the Settings menu.

## Token behaviour

This endpoint supports both **user tokens** and **account tokens**.

**Account token** — when `employee_id` and `employee_ids` are omitted, the response contains every time off request in the account. Either parameter can be used to scope the result to specific employees.

**User token** — when `employee_id` and `employee_ids` are omitted, the response contains the authenticated user's own requests plus those of all direct and indirect descendants in the org chart. Users with the **time off requests view** permission receive every request in the account regardless of the org chart.

When either filter is provided, the user token is authorized per employee: if any supplied id cannot be viewed, the request fails with `403`.

When both `employee_id` and `employee_ids` are provided, the values are merged and deduplicated.

## Results

Calling the `/timeoff/requests` endpoint will return a paginated collection of time off requests between the time frame of `from_date` and `to_date`. An example of the response follows:

```json
{
	"total_count": 2,
	"requests": [
		{
			"id": "135b",
			"employee_id": "4d3",
			"from_date": "2024-04-04T00:00:00.000",
			"to_date": "2024-04-12T00:00:00.000",
			"formatted_period": "04 April 2024 - 12 April 2024",
			"state": "approved",
			"requesting_total": 7,
			"timeoff_tracking_unit": "half_days",
			"half_days": [],
			"updated_by": "Dan Snow",
			"updated_at": "2024-04-04T09:58:08.724Z",
			"category_name": "Paid time off ",
			"pending_approvals": []
		},
		{
			"id": "135c",
			"employee_id": "4d4",
			"from_date": "2024-05-02T00:00:00.000",
			"to_date": "2024-05-09T00:00:00.000",
			"formatted_period": "02 May 2024 - 09 May 2024",
			"state": "pending",
			"requesting_total": 4,
			"timeoff_tracking_unit": "full_days",
			"half_days": [],
			"updated_by": "Dan Snow",
			"updated_at": "2024-04-04T09:58:40.252Z",
			"category_name": "Sick leave",
			"pending_approvals": []
		}
	]
}
```

The response object has the following top-level keys:

| key          | type      | description                                                            |
| :----------- | :-------- | :--------------------------------------------------------------------- |
| total\_count | `integer` | Total number of requests matching the query, ignoring `limit`/`offset` |
| requests     | `array`   | Page of time off requests                                              |

Each `timeoff request` has the following keys:

| key                     | type      | description                                                                        |
| :---------------------- | :-------- | :--------------------------------------------------------------------------------- |
| id                      | `string`  | Unique identifier for the time off request                                         |
| employee\_id            | `string`  | SPI key of the employee the request belongs to                                     |
| from\_date              | `string`  | Iso date without timezone string                                                   |
| to\_date                | `string`  | Iso date without timezone string                                                   |
| formatted\_period       | `string`  | More convenient way to display the period of the time off request                  |
| state                   | `string`  | Available states are:  `pending`, `approved`, `rejected` and `canceled`            |
| requesting\_total       | `integer` | Total days that will be deducted from the relevant time off category pool          |
| timeoff\_tracking\_unit | `string`  | `full_days`, `half_days`, or `hours`                                               |
| half\_days              | `string`  | The days that were counted as half day requests                                    |
| updated\_by             | `string`  | The full name of the time off requester                                            |
| updated\_at             | `string`  | Iso date without timezone string                                                   |
| pending\_approvals      | `array`   | List of approvals still awaiting action. Empty array when no approvals are pending |

### half\_days

| key  | type     | description                                            |
| :--- | :------- | :----------------------------------------------------- |
| date | `string` | Iso date without timezone string                       |
| half | `string` | valid options are `first` and `second` half of the day |

### pending\_approvals

| key          | type     | description                                                                               |
| :----------- | :------- | :---------------------------------------------------------------------------------------- |
| id           | `string` | SPI key of the approval — used with [PATCH /timeoff/approvals/:key](https://workable.readme.io/reference/timeoffapprovals) |
| approver\_id | `string` | Identifier of the member whose approval action is required                                |

## Query parameters

| parameter     | type       | description                                                                                          |
| :------------ | :--------- | :--------------------------------------------------------------------------------------------------- |
| from\_date    | `string`   | Iso date without timezone string. **Required.**                                                      |
| to\_date      | `string`   | Iso date without timezone string                                                                     |
| category\_ids | `string[]` | Filter by category ids (see [GET /timeoff/categories](https://workable.readme.io/reference/timeoffcategories))                        |
| states        | `string[]` | Filter by request state: `pending`, `approved`, `rejected`, `canceled`                               |
| employee\_id  | `string`   | Filter by a single employee SPI key. Optional. Merged with `employee_ids` when both are provided.    |
| employee\_ids | `string[]` | Filter by one or more employee SPI keys. Optional. Merged with `employee_id` when both are provided. |
| limit         | `integer`  | Number of results per page. Allowed values: `10`, `20`, `50`, `100`. Default `10`.                   |
| offset        | `integer`  | Number of requests to skip (for pagination). Default `0`.                                            |

## Error responses

| Status  | Condition                                                                                                         |
| :------ | :---------------------------------------------------------------------------------------------------------------- |
| **400** | Invalid query parameters (e.g. `limit` not in the allowed enum, `offset` negative, malformed `from_date`)         |
| **403** | Missing required scope `r_timeoff`, or a user token supplied an `employee_id`/`employee_ids` value it cannot view |
| **404** | Account token supplied an `employee_id` that does not belong to the account                                       |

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
    "/timeoff/requests": {
      "get": {
        "summary": "/timeoff/requests",
        "description": "Returns a paginated collection of time off requests. Required scope: `r_timeoff`. Supports both user and account tokens.\n\n**Account token** — when `employee_id`/`employee_ids` are omitted, returns all requests in the account.\n\n**User token** — when `employee_id`/`employee_ids` are omitted, returns the user's own requests plus all direct and indirect descendants' requests. A user with the **time off requests view** permission receives all account requests.",
        "operationId": "timeoffrequests-1",
        "parameters": [
          {
            "name": "from_date",
            "in": "query",
            "description": "Iso date without timezone string",
            "required": true,
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "to_date",
            "in": "query",
            "description": "Iso date without timezone string",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "category_ids",
            "in": "query",
            "description": "Filter the response by category ids that can be retrieved through /timeoff/categories endpoint",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "states",
            "in": "query",
            "description": "Filter the response by states",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "employee_id",
            "in": "query",
            "description": "Filter by a single employee SPI key. Optional. When combined with `employee_ids`, the values are merged and deduplicated. User tokens are authorized per employee and receive a 403 if any id cannot be viewed.",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "employee_ids",
            "in": "query",
            "description": "Filter by one or more employee SPI keys. Optional. When combined with `employee_id`, the values are merged and deduplicated. User tokens are authorized per employee and receive a 403 if any id cannot be viewed.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Number of results per page. Allowed values: `10`, `20`, `50`, `100`. Default `10`.",
            "schema": {
              "type": "integer",
              "enum": [
                10,
                20,
                50,
                100
              ],
              "default": 10
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Number of requests to skip (for pagination). Default `0`.",
            "schema": {
              "type": "integer",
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
                    "value": "{\n\t\"total_count\": 1,\n\t\"requests\": [\n\t\t{\n\t\t\t\"id\": \"135b\",\n\t\t\t\"employee_id\": \"4d3\",\n\t\t\t\"from_date\": \"2024-04-04T00:00:00.000\",\n\t\t\t\"to_date\": \"2024-04-12T00:00:00.000\",\n\t\t\t\"formatted_period\": \"04 April 2024 - 12 April 2024\",\n\t\t\t\"state\": \"approved\",\n\t\t\t\"requesting_total\": 7,\n\t\t\t\"timeoff_tracking_unit\": \"half_days\",\n\t\t\t\"half_days\": [],\n\t\t\t\"updated_by\": \"Dan Snow\",\n\t\t\t\"updated_at\": \"2024-04-04T09:58:08.724Z\",\n\t\t\t\"category_name\": \"Paid time off \",\n\t\t\t\"pending_approvals\": []\n\t\t}\n\t]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "total_count": {
                      "type": "integer",
                      "description": "Total number of requests matching the query, ignoring `limit`/`offset`.",
                      "example": 1
                    },
                    "requests": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "135b"
                          },
                          "employee_id": {
                            "type": "string",
                            "description": "SPI key of the employee the request belongs to",
                            "example": "4d3"
                          },
                          "from_date": {
                            "type": "string",
                            "example": "2024-04-04T00:00:00.000"
                          },
                          "to_date": {
                            "type": "string",
                            "example": "2024-04-12T00:00:00.000"
                          },
                          "formatted_period": {
                            "type": "string",
                            "example": "04 April 2024 - 12 April 2024"
                          },
                          "state": {
                            "type": "string",
                            "example": "approved"
                          },
                          "requesting_total": {
                            "type": "integer",
                            "example": 7,
                            "default": 0
                          },
                          "timeoff_tracking_unit": {
                            "type": "string",
                            "enum": [
                              "full_days",
                              "half_days",
                              "hours"
                            ],
                            "example": "half_days"
                          },
                          "half_days": {
                            "type": "array"
                          },
                          "updated_by": {
                            "type": "string",
                            "example": "Dan Snow"
                          },
                          "updated_at": {
                            "type": "string",
                            "example": "2024-04-04T09:58:08.724Z"
                          },
                          "category_name": {
                            "type": "string",
                            "example": "Paid time off "
                          },
                          "pending_approvals": {
                            "type": "array",
                            "description": "List of approvals still awaiting action. Empty array when no approvals are pending.",
                            "items": {
                              "type": "object",
                              "properties": {
                                "id": {
                                  "type": "string",
                                  "description": "SPI key of the approval",
                                  "example": "4d3"
                                },
                                "approver_id": {
                                  "type": "string",
                                  "description": "Identifier of the member whose approval action is required",
                                  "example": "1839d70f-7caa-4f02-9e3f-c46cced76f5b"
                                }
                              }
                            }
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