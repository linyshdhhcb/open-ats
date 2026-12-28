---
updatedAt: 2026-04-23T13:30:06.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /timeoff/requests

Creates a new time off request. Required scope: `w_timeoff`.

> 🚧 This endpoint uses the `w_timeoff` scope, which can be enabled through the Integrations section found within the Settings menu.

## Token behaviour

This endpoint supports both **user tokens** and **account tokens**.

**User token** — `employee_id` and `member_id` are optional. When omitted, the employee and member are derived from the authenticated user.

**Account token** — `employee_id` and `member_id` are **required**. `member_id` identifies the member context for the request (used to track who created the request).

### Example request with account token

```json
{
  "employee_id": "4d3",
  "member_id": "188948e7-28fb-460e-85fe-79de4cd7926f:1839d70f-7caa-4f02-9e3f-c46cced76f5b",
  "category_id": "4d3",
  "from_date": "2024-03-26T12:00:00.000",
  "to_date": "2024-03-28T12:00:00.000",
  "note": "Optional note"
}
```

### Example request with user token

```json
{
  "category_id": "4d3",
  "from_date": "2024-03-26T12:00:00.000",
  "to_date": "2024-03-28T12:00:00.000",
  "note": "Optional note"
}
```

## Validation rules

`from_date`, `to_date` and every `half_days[].date` are ISO 8601 date-times **without a timezone**, with required milliseconds — format `YYYY-MM-DDTHH:mm:ss.SSS`.

| ✅ Accepted                | ❌ Rejected                                   |
| :------------------------ | :------------------------------------------- |
| `2026-03-03T00:00:00.000` | `2026-03-03` (time component missing)        |
| `2026-03-03T09:30:00.500` | `2026-03-03T00:00:00.000Z` (trailing `Z`)    |
|                           | `2026-03-03T00:00:00+02:00` (offset)         |
|                           | `2026-03-03T00:00:00` (milliseconds missing) |

Additional constraints:

* `to_date` must be **on or after** `from_date` (same day is allowed).
* `to_date` must be within **less than 3 calendar years** of `from_date`. Internally the check is `differenceInYears(to_date, from_date) ≤ 2`, which floors — so e.g. `from_date = 2024-01-01` with `to_date = 2026-12-31` is accepted but `to_date = 2027-01-01` is rejected.
* `from_date` must be **on or after the employee's start date** (truncated to the start of day). Requesting time off before the employee's `start_date` returns `400` with message `fromDate can't be less than {startDate}`.

## Response

The response includes the created time off request. If the category requires approvals, `pending_approvals` will list the approvers whose action is still required.

| key                     | type      | description                                                                                      |
| :---------------------- | :-------- | :----------------------------------------------------------------------------------------------- |
| id                      | `string`  | Unique identifier for the time off request                                                       |
| employee\_id            | `string`  | SPI key of the employee the request belongs to                                                   |
| from\_date              | `string`  | ISO date without timezone string                                                                 |
| to\_date                | `string`  | ISO date without timezone string                                                                 |
| formatted\_period       | `string`  | Human-readable representation of the request period                                              |
| state                   | `string`  | `pending`, `approved`, `rejected`, or `canceled`                                                 |
| requesting\_total       | `integer` | Total days to be deducted from the time off category pool                                        |
| timeoff\_tracking\_unit | `string`  | `full_days`, `half_days`, or `hours`                                                             |
| half\_days              | `array`   | Days counted as half-day requests (see [GET /timeoff/requests](https://workable.readme.io/reference/timeoffrequests-1#half_days)) |
| updated\_by             | `string`  | Full name of the requester                                                                       |
| category\_name          | `string`  | Name of the time off category                                                                    |
| pending\_approvals      | `array`   | List of approvals still awaiting action. Empty array when no approvals are pending               |

### pending\_approvals

| key          | type     | description                                                                               |
| :----------- | :------- | :---------------------------------------------------------------------------------------- |
| id           | `string` | SPI key of the approval — used with [PATCH /timeoff/approvals/:key](https://workable.readme.io/reference/timeoffapprovals) |
| approver\_id | `string` | Identifier of the member whose approval action is required                                |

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
      "post": {
        "summary": "/timeoff/requests",
        "description": "Creates a new time off request. Required scope: `w_timeoff`. Supports both user and account level tokens.",
        "operationId": "timeoffrequests",
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "category_id",
                  "from_date",
                  "to_date"
                ],
                "properties": {
                  "employee_id": {
                    "type": "string",
                    "description": "SPI key of the employee. Required for account tokens, optional for user tokens."
                  },
                  "member_id": {
                    "type": "string",
                    "description": "Identifies the member context for the request. Required for account tokens, optional for user tokens."
                  },
                  "category_id": {
                    "type": "string",
                    "description": "The hex id retrieved by /timeoff/categories endpoint"
                  },
                  "from_date": {
                    "type": "string",
                    "pattern": "^\\d{4}-[01]\\d-[0-3]\\dT[0-2]\\d:[0-5]\\d:[0-5]\\d\\.\\d+$",
                    "description": "ISO 8601 date-time without timezone, with milliseconds — format `YYYY-MM-DDTHH:mm:ss.SSS`. A trailing `Z` or `±HH:mm` offset is not accepted. Must be on or after the employee's start date (truncated to the start of day).",
                    "example": "2024-04-15T00:00:00.000"
                  },
                  "to_date": {
                    "type": "string",
                    "pattern": "^\\d{4}-[01]\\d-[0-3]\\dT[0-2]\\d:[0-5]\\d:[0-5]\\d\\.\\d+$",
                    "description": "ISO 8601 date-time without timezone, with milliseconds — format `YYYY-MM-DDTHH:mm:ss.SSS`. Must be on or after `from_date` (same day is allowed) and within less than 3 calendar years of it.",
                    "example": "2024-04-20T00:00:00.000"
                  },
                  "half_days": {
                    "type": "array",
                    "items": {
                      "properties": {
                        "date": {
                          "type": "string",
                          "pattern": "^\\d{4}-[01]\\d-[0-3]\\dT[0-2]\\d:[0-5]\\d:[0-5]\\d\\.\\d+$",
                          "description": "ISO 8601 date-time without timezone, with milliseconds — format `YYYY-MM-DDTHH:mm:ss.SSS`. A trailing `Z` or `±HH:mm` offset is not accepted.",
                          "example": "2024-04-15T00:00:00.000"
                        },
                        "half": {
                          "type": "string",
                          "description": "first, second are valid options"
                        }
                      },
                      "required": [
                        "date",
                        "half"
                      ],
                      "type": "object"
                    }
                  },
                  "note": {
                    "type": "string",
                    "description": "Note string max 140"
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
                    "value": "{\n\t\"id\": \"1374\",\n\t\"employee_id\": \"4d3\",\n\t\"from_date\": \"2024-04-15T00:00:00.000\",\n\t\"to_date\": \"2024-04-20T00:00:00.000\",\n\t\"formatted_period\": \"15 April 2024 - 20 April 2024\",\n\t\"state\": \"approved\",\n\t\"requesting_total\": 5,\n\t\"timeoff_tracking_unit\": \"half_days\",\n\t\"half_days\": [],\n\t\"updated_by\": \"Nikolaos Dimos\",\n\t\"category_name\": \"Paid time off \",\n\t\"pending_approvals\": []\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "1374"
                    },
                    "employee_id": {
                      "type": "string",
                      "description": "SPI key of the employee the request belongs to",
                      "example": "4d3"
                    },
                    "from_date": {
                      "type": "string",
                      "example": "2024-04-15T00:00:00.000"
                    },
                    "to_date": {
                      "type": "string",
                      "example": "2024-04-20T00:00:00.000"
                    },
                    "formatted_period": {
                      "type": "string",
                      "example": "15 April 2024 - 20 April 2024"
                    },
                    "state": {
                      "type": "string",
                      "example": "approved"
                    },
                    "requesting_total": {
                      "type": "integer",
                      "example": 5,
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
                      "example": "Nikolaos Dimos"
                    },
                    "updated_at": {
                      "type": "string",
                      "example": "2024-04-09T10:02:57.424Z"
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