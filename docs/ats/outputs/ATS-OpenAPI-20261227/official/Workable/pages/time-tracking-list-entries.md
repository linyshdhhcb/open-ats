---
updatedAt: 2026-04-29T12:55:14.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /time-tracking/time-entries

Returns a paginated list of time entries. Required scope: `r_time_tracking`.

> 🚧 This endpoint uses the `r_time_tracking` scope, which must be enabled through the Integrations section found within the Settings menu.

This endpoint supports both **user tokens** and **account tokens**.

## Token behaviour

**Account token** — when `employee_ids` is omitted, returns time entries for every employee in the account. Supply `employee_ids` to filter for specific employees.

**User token** — when `employee_ids` is omitted, returns the authenticated user's own entries plus those of all direct and indirect descendants in the org chart. Users with the **time tracking manage** permission receive every entry in the account regardless of the org chart.

When `employee_ids` is provided on a user token, each id is authorized individually: if the user cannot view any of the requested employees, the request fails with `403`.

## Time format

> 📘 **Times are returned in UTC**
>
> `clock_in_time` and `clock_out_time` are returned as ISO 8601 timestamps in UTC (with the `Z` suffix, e.g. `2024-10-15T09:00:00.000Z`). Each entry also includes a `timezone` field with the IANA timezone (e.g. `Europe/London`) that was resolved for the timesheet at the time the entry was persisted — use it to render the wall-clock time when needed.

## Results

Calling the `/time-tracking/time-entries` endpoint returns a paginated list of time entries. An example of the response follows:

```json
{
  "total_count": 2,
  "time_entries": [
    {
      "uuid": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
      "employee_id": "3fc9a811",
      "type": "time-entry",
      "clock_in_time": "2024-01-15T09:00:00.000Z",
      "clock_out_time": "2024-01-15T17:30:00.000Z",
      "worked_minutes": 510,
      "is_active": false,
      "note": "Regular shift",
      "timezone": "Europe/London"
    },
    {
      "uuid": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
      "employee_id": "3fc9a811",
      "type": "clock-in",
      "clock_in_time": "2024-01-16T09:05:00.000Z",
      "clock_out_time": null,
      "worked_minutes": null,
      "is_active": true,
      "note": null,
      "timezone": "Europe/London"
    }
  ]
}
```

Each `time entry` will have the following keys:

| key              | type              | description                                                                                 |
| :--------------- | :---------------- | :------------------------------------------------------------------------------------------ |
| uuid             | `string`          | Unique identifier for the time entry                                                        |
| employee\_id     | `string`          | SPI key of the employee                                                                     |
| type             | `string`          | Entry type: `time-entry`, `clock-in`, `clock-out`, `ergani-clock-in`, or `ergani-clock-out` |
| clock\_in\_time  | `string \| null`  | ISO 8601 clock-in timestamp in UTC (with `Z` suffix); `null` for `clock-out` entries        |
| clock\_out\_time | `string \| null`  | ISO 8601 clock-out timestamp in UTC (with `Z` suffix); `null` for open `clock-in` entries   |
| worked\_minutes  | `integer \| null` | Duration in minutes; `null` if the entry is still active or has no out-time                 |
| is\_active       | `boolean`         | `true` if this is the currently running clock entry                                         |
| note             | `string \| null`  | Optional note attached to the entry                                                         |
| timezone         | `string`          | IANA timezone resolved for the timesheet (e.g. `Europe/London`, `Etc/UTC`)                  |

## Error responses

| Status  | Condition                                                                                                                             |
| :------ | :------------------------------------------------------------------------------------------------------------------------------------ |
| **400** | Invalid query parameters (e.g. `to_date` before `from_date`, `duration` without `duration_operator`, invalid `limit`/`offset` values) |
| **403** | Missing required scope `r_time_tracking`, or a user token supplied an `employee_ids` value it cannot view                             |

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
    "/time-tracking/time-entries": {
      "get": {
        "summary": "/time-tracking/time-entries",
        "description": "Returns a paginated list of time entries. Required scope: `r_time_tracking`. Supports both user and account tokens.\n\n**Account token** — when `employee_ids` is omitted, returns all entries in the account.\n\n**User token** — when `employee_ids` is omitted, returns the user's own entries plus all direct and indirect descendants' entries. A user with the **time tracking manage** permission receives all account entries.",
        "operationId": "time-tracking-list-entries",
        "parameters": [
          {
            "name": "types",
            "in": "query",
            "description": "Filter by entry type(s). Valid values: `time-entry`, `clock-in`, `clock-out`, `ergani-clock-in`, `ergani-clock-out`",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "from_date",
            "in": "query",
            "description": "ISO 8601 date — return entries at or after this date",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "to_date",
            "in": "query",
            "description": "ISO 8601 date — return entries at or before this date",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "employee_ids",
            "in": "query",
            "description": "Filter by one or more employee SPI keys. Available to both account and user tokens. User tokens are authorized per employee and receive a 403 if any id cannot be viewed.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "duration",
            "in": "query",
            "description": "Filter by worked minutes, used together with `duration_operator`",
            "schema": {
              "type": "integer"
            }
          },
          {
            "name": "duration_operator",
            "in": "query",
            "description": "Comparison operator for `duration`. One of: `equal`, `greater_than`, `greater_than_or_equal`, `less_than`, `less_than_or_equal`",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Number of results per page. Allowed values: `10`, `20`, `50`, `100`",
            "schema": {
              "type": "integer",
              "enum": [
                10,
                20,
                50,
                100
              ]
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Number of entries to skip (for pagination)",
            "schema": {
              "type": "integer"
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
                    "value": "{\n  \"total_count\": 2,\n  \"time_entries\": [\n    {\n      \"uuid\": \"a1b2c3d4-e5f6-7890-abcd-ef1234567890\",\n      \"employee_id\": \"3fc9a811\",\n      \"type\": \"time-entry\",\n      \"clock_in_time\": \"2024-01-15T09:00:00.000Z\",\n      \"clock_out_time\": \"2024-01-15T17:30:00.000Z\",\n      \"worked_minutes\": 510,\n      \"is_active\": false,\n      \"note\": \"Regular shift\",\n      \"timezone\": \"Europe/London\"\n    },\n    {\n      \"uuid\": \"b2c3d4e5-f6a7-8901-bcde-f12345678901\",\n      \"employee_id\": \"3fc9a811\",\n      \"type\": \"clock-in\",\n      \"clock_in_time\": \"2024-01-16T09:05:00.000Z\",\n      \"clock_out_time\": null,\n      \"worked_minutes\": null,\n      \"is_active\": true,\n      \"note\": null,\n      \"timezone\": \"Europe/London\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "total_count": {
                      "type": "integer",
                      "example": 2
                    },
                    "time_entries": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "uuid": {
                            "type": "string",
                            "example": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
                          },
                          "employee_id": {
                            "type": "string",
                            "example": "3fc9a811"
                          },
                          "type": {
                            "type": "string",
                            "example": "time-entry"
                          },
                          "clock_in_time": {
                            "type": "string",
                            "nullable": true,
                            "description": "ISO 8601 clock-in timestamp in UTC (with `Z` suffix)",
                            "example": "2024-01-15T09:00:00.000Z"
                          },
                          "clock_out_time": {
                            "type": "string",
                            "nullable": true,
                            "description": "ISO 8601 clock-out timestamp in UTC (with `Z` suffix)",
                            "example": "2024-01-15T17:30:00.000Z"
                          },
                          "worked_minutes": {
                            "type": "integer",
                            "nullable": true,
                            "example": 510
                          },
                          "is_active": {
                            "type": "boolean",
                            "description": "true if this is the currently running clock entry",
                            "example": false
                          },
                          "note": {
                            "type": "string",
                            "nullable": true,
                            "example": "Regular shift"
                          },
                          "timezone": {
                            "type": "string",
                            "description": "IANA timezone resolved for the timesheet",
                            "example": "Europe/London"
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          },
          "403": {
            "description": "403",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\"error\": \"Missing required scope r_time_tracking\"}"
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