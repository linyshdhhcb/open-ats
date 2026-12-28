---
updatedAt: 2026-05-08T14:04:51.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /time-tracking/employees/:id/time-entries

Creates a single time entry for the specified employee. Required scope: `w_time_tracking`.

> 🚧 This endpoint uses the `w_time_tracking` scope, which must be enabled through the Integrations section found within the Settings menu.

This endpoint supports both **user tokens** and **account tokens**.

## Entry types

The `type` field determines which additional fields are required:

| type               | required fields                           | optional fields                |
| :----------------- | :---------------------------------------- | :----------------------------- |
| `time-entry`       | `clock_in_time`, `clock_out_time`         | `note`, `override_overlapping` |
| `clock-in`         | `clock_in_time`                           | `override_overlapping`         |
| `clock-out`        | `clock_out_time`                          | `note`, `override_overlapping` |
| `ergani-clock-in`  | *(none — timestamp assigned server-side)* | `override_overlapping`         |
| `ergani-clock-out` | *(none — timestamp assigned server-side)* | `note`, `override_overlapping` |

`ergani-*` types are for the Greek Ergani work registry and do not accept an explicit timestamp.

> 📘 With **user tokens**, `clock-in`, `clock-out`, `ergani-clock-in`, and `ergani-clock-out` only act on the token owner's own time entries — even managers and admins cannot clock another employee in or out on their behalf. Use the `time-entry` type (with both `clock_in_time` and `clock_out_time`) to record entries for other employees, or use an account token.

Setting `override_overlapping: true` archives any overlapping time entries for the same employee. When an active clock-in exists, subsequent clock-in requests will return a conflict error even if `override_overlapping: true` — the employee must be clocked out first.

## Validation rules

* **Time format**: ISO 8601 with a timezone designator — UTC (`Z`) or a numeric offset (e.g. `2024-09-27T09:00:00Z`, `2024-09-27T11:00:00+02:00`). Times are stored in UTC.
* **Seconds and milliseconds**: Truncated to the start of the minute server-side (e.g. `09:00:45.123` is persisted as `09:00:00.000`).
* **Clock-out time**: Must be greater than or equal to clock-in time, and on the same date as clock-in or exactly at the start of the next day **in the employee's timezone**.
* **Employee start date**: Time entries cannot be prior to the employee's start date (compared against the employee's local time).
* **Active clock**: Cannot clock in if the employee already has an active clock.
* **Clock-out**: Cannot clock out if the employee has no active clock.

## Response

The response shape depends on the submitted `type`. Time strings are returned as ISO 8601 in UTC (with the `Z` suffix, e.g. `2024-09-27T09:00:00.000Z`) — see [GET /time-tracking/time-entries](https://workable.readme.io/reference/time-tracking-list-entries#time-format) for details. Responses also include a `timezone` field with the IANA timezone resolved for the timesheet — use it to render wall-clock time when needed.

### `time-entry`

Returns the created entry.

```json
{
  "type": "time-entry",
  "uuid": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "clock_in_time": "2024-09-27T09:00:00.000Z",
  "clock_out_time": "2024-09-27T17:00:00.000Z",
  "note": null,
  "timezone": "Europe/London"
}
```

| key              | type             | description                                                                |
| :--------------- | :--------------- | :------------------------------------------------------------------------- |
| type             | `string`         | `time-entry`                                                               |
| uuid             | `string`         | UUID of the created entry                                                  |
| clock\_in\_time  | `string`         | Clock-in time in UTC (with `Z` suffix)                                     |
| clock\_out\_time | `string`         | Clock-out time in UTC (with `Z` suffix)                                    |
| note             | `string \| null` | Note attached to the entry                                                 |
| timezone         | `string`         | IANA timezone resolved for the timesheet (e.g. `Europe/London`, `Etc/UTC`) |

### `clock-in` / `ergani-clock-in`

Returns a single object describing the resulting active clock.

```json
{
  "type": "clock-in",
  "uuid": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "clock_in_time": "2024-09-27T09:00:00.000Z",
  "subsequent_clock_in_times": [],
  "timezone": "Europe/London"
}
```

| key                          | type       | description                                                                             |
| :--------------------------- | :--------- | :-------------------------------------------------------------------------------------- |
| type                         | `string`   | `clock-in` or `ergani-clock-in`                                                         |
| uuid                         | `string`   | UUID of the active clock entry                                                          |
| clock\_in\_time              | `string`   | Clock-in time in UTC (with `Z` suffix)                                                  |
| subsequent\_clock\_in\_times | `string[]` | Clock-in timestamps (UTC) that were aggregated into this active clock (empty when none) |
| timezone                     | `string`   | IANA timezone resolved for the timesheet                                                |

### `clock-out` / `ergani-clock-out`

Returns a **JSON array** of the entries closed by the clock-out. A single clock-out can close multiple prior clock-ins, so this may contain more than one element.

```json
[
  {
    "type": "clock-out",
    "uuid": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
    "clock_in_time": "2024-09-27T09:00:00.000Z",
    "clock_out_time": "2024-09-27T17:00:00.000Z",
    "note": "End of shift",
    "worked_hours": 8,
    "worked_minutes": 0,
    "timezone": "Europe/London"
  }
]
```

| key              | type             | description                                                |
| :--------------- | :--------------- | :--------------------------------------------------------- |
| type             | `string`         | `clock-out` or `ergani-clock-out`                          |
| uuid             | `string`         | UUID of the closed entry                                   |
| clock\_in\_time  | `string`         | Clock-in time of the closed entry in UTC (with `Z` suffix) |
| clock\_out\_time | `string`         | Clock-out time in UTC (with `Z` suffix)                    |
| worked\_hours    | `integer`        | Whole hours worked in the closed entry                     |
| worked\_minutes  | `integer`        | Remaining minutes (0–59) after `worked_hours`              |
| note             | `string \| null` | Note attached to the entry                                 |
| timezone         | `string`         | IANA timezone resolved for the timesheet                   |

## Error responses

| Status  | Code                                                | Description                                                                                                                                                                                          |
| :------ | :-------------------------------------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **400** |                                                     | Invalid request body or validation error (e.g. invalid time format, `clock_out_time` before `clock_in_time`, or `clock_out_time` more than one day after `clock_in_time` in the employee's timezone) |
| **403** | `timeTracking.erganiRestriction`                    | Employee uses Ergani-related time tracking, or Ergani operation attempted for non-Ergani employee                                                                                                    |
| **403** | `timeEntry.previousToEmployeeStartDateNotPermitted` | Time entry is prior to employee's start date                                                                                                                                                         |
| **403** | `timeTrackingPolicy.notAssigned`                    | Employee does not have a time tracking policy assigned                                                                                                                                               |
| **404** | `employee.notExists`                                | Employee not found                                                                                                                                                                                   |
| **409** | `clockIn.conflictingEntriesExist`                   | Employee already has an active clock (when attempting clock-in)                                                                                                                                      |
| **409** | `timeEntryCreate.conflictingEntriesExist`           | Conflicting time entries exist (when `override_overlapping` is `false`)                                                                                                                              |
| **422** | `clockOut.activeEntryNotExists`                     | Employee has no active clock (when attempting clock-out)                                                                                                                                             |
| **422** | `clockOut.isBeforeClockIn`                          | Clock-out time is before clock-in time                                                                                                                                                               |
| **500** | `timeTracking.lockError`                            | Concurrent modification error. Retry the request.                                                                                                                                                    |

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
    "/time-tracking/employees/{key}/time-entries": {
      "post": {
        "summary": "/time-tracking/employees/:id/time-entries",
        "description": "Creates a single time entry for the specified employee. Supports five clock modes. Supports both user and account tokens. Required scope: `w_time_tracking`.",
        "operationId": "time-tracking-create-entry",
        "parameters": [
          {
            "name": "key",
            "in": "path",
            "required": true,
            "description": "SPI key of the employee",
            "schema": {
              "type": "string"
            }
          }
        ],
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "type"
                ],
                "properties": {
                  "type": {
                    "type": "string",
                    "description": "Entry type. One of: `time-entry`, `clock-in`, `clock-out`, `ergani-clock-in`, `ergani-clock-out`"
                  },
                  "clock_in_time": {
                    "type": "string",
                    "description": "ISO 8601 clock-in timestamp with timezone designator (UTC `Z` or numeric offset). Stored in UTC. Seconds and milliseconds are truncated to the start of the minute. Required for `time-entry` and `clock-in` types."
                  },
                  "clock_out_time": {
                    "type": "string",
                    "description": "ISO 8601 clock-out timestamp with timezone designator (UTC `Z` or numeric offset). Stored in UTC. Seconds and milliseconds are truncated to the start of the minute. Required for `time-entry` and `clock-out` types."
                  },
                  "note": {
                    "type": "string",
                    "description": "Optional note. Supported by `time-entry`, `clock-out`, `ergani-clock-out` types."
                  },
                  "override_overlapping": {
                    "type": "boolean",
                    "description": "When true, archives any overlapping time entries."
                  }
                }
              }
            }
          }
        },
        "responses": {
          "200": {
            "description": "200. Response shape depends on `type`: `time-entry` returns the created entry; `clock-in` / `ergani-clock-in` return a single object with `clock_in_time` and `subsequent_clock_in_times`; `clock-out` / `ergani-clock-out` return a JSON array of the entries closed by the clock-out. All times are in UTC (with `Z` suffix); responses include a `timezone` field with the IANA timezone resolved for the timesheet.",
            "content": {
              "application/json": {
                "examples": {
                  "time-entry": {
                    "summary": "type: time-entry",
                    "value": "{\n  \"type\": \"time-entry\",\n  \"uuid\": \"a1b2c3d4-e5f6-7890-abcd-ef1234567890\",\n  \"clock_in_time\": \"2024-09-27T09:00:00.000Z\",\n  \"clock_out_time\": \"2024-09-27T17:00:00.000Z\",\n  \"note\": null,\n  \"timezone\": \"Europe/London\"\n}"
                  },
                  "clock-in": {
                    "summary": "type: clock-in / ergani-clock-in",
                    "value": "{\n  \"type\": \"clock-in\",\n  \"uuid\": \"a1b2c3d4-e5f6-7890-abcd-ef1234567890\",\n  \"clock_in_time\": \"2024-09-27T09:00:00.000Z\",\n  \"subsequent_clock_in_times\": [],\n  \"timezone\": \"Europe/London\"\n}"
                  },
                  "clock-out": {
                    "summary": "type: clock-out / ergani-clock-out",
                    "value": "[\n  {\n    \"type\": \"clock-out\",\n    \"uuid\": \"a1b2c3d4-e5f6-7890-abcd-ef1234567890\",\n    \"clock_in_time\": \"2024-09-27T09:00:00.000Z\",\n    \"clock_out_time\": \"2024-09-27T17:00:00.000Z\",\n    \"note\": \"End of shift\",\n    \"worked_hours\": 8,\n    \"worked_minutes\": 0,\n    \"timezone\": \"Europe/London\"\n  }\n]"
                  }
                },
                "schema": {
                  "oneOf": [
                    {
                      "type": "object",
                      "description": "Response for `type: time-entry`",
                      "properties": {
                        "type": {
                          "type": "string",
                          "example": "time-entry"
                        },
                        "uuid": {
                          "type": "string",
                          "example": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
                        },
                        "clock_in_time": {
                          "type": "string",
                          "description": "Clock-in time in UTC (with `Z` suffix)",
                          "example": "2024-09-27T09:00:00.000Z"
                        },
                        "clock_out_time": {
                          "type": "string",
                          "description": "Clock-out time in UTC (with `Z` suffix)",
                          "example": "2024-09-27T17:00:00.000Z"
                        },
                        "note": {
                          "type": "string",
                          "nullable": true
                        },
                        "timezone": {
                          "type": "string",
                          "description": "IANA timezone resolved for the timesheet",
                          "example": "Europe/London"
                        }
                      }
                    },
                    {
                      "type": "object",
                      "description": "Response for `type: clock-in` / `ergani-clock-in`",
                      "properties": {
                        "type": {
                          "type": "string",
                          "example": "clock-in"
                        },
                        "uuid": {
                          "type": "string",
                          "example": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
                        },
                        "clock_in_time": {
                          "type": "string",
                          "description": "Clock-in time in UTC (with `Z` suffix)",
                          "example": "2024-09-27T09:00:00.000Z"
                        },
                        "subsequent_clock_in_times": {
                          "type": "array",
                          "description": "Clock-in timestamps (UTC) that were aggregated into this active clock",
                          "items": {
                            "type": "string"
                          }
                        },
                        "timezone": {
                          "type": "string",
                          "description": "IANA timezone resolved for the timesheet",
                          "example": "Europe/London"
                        }
                      }
                    },
                    {
                      "type": "array",
                      "description": "Response for `type: clock-out` / `ergani-clock-out` — array of closed entries",
                      "items": {
                        "type": "object",
                        "properties": {
                          "type": {
                            "type": "string",
                            "example": "clock-out"
                          },
                          "uuid": {
                            "type": "string",
                            "example": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
                          },
                          "clock_in_time": {
                            "type": "string",
                            "description": "Clock-in time of the closed entry in UTC (with `Z` suffix)",
                            "example": "2024-09-27T09:00:00.000Z"
                          },
                          "clock_out_time": {
                            "type": "string",
                            "description": "Clock-out time in UTC (with `Z` suffix)",
                            "example": "2024-09-27T17:00:00.000Z"
                          },
                          "worked_hours": {
                            "type": "integer",
                            "example": 8
                          },
                          "worked_minutes": {
                            "type": "integer",
                            "description": "Remaining minutes (0–59) after `worked_hours`",
                            "example": 0
                          },
                          "note": {
                            "type": "string",
                            "nullable": true,
                            "example": "End of shift"
                          },
                          "timezone": {
                            "type": "string",
                            "description": "IANA timezone resolved for the timesheet",
                            "example": "Europe/London"
                          }
                        }
                      }
                    }
                  ]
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
                    "value": "{\"error\": \"Invalid request body\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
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
                    "value": "{\"error\": \"Time entry is prior to employee's start date\", \"code\": \"timeEntry.previousToEmployeeStartDateNotPermitted\"}"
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
                    "value": "{\"error\": \"Employee not found\", \"code\": \"employee.notExists\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
                }
              }
            }
          },
          "409": {
            "description": "409",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\"error\": \"Conflicting entries exist\", \"code\": \"timeEntryCreate.conflictingEntriesExist\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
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
                    "value": "{\"error\": \"Employee has no active clock\", \"code\": \"clockOut.activeEntryNotExists\"}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {}
                }
              }
            }
          },
          "500": {
            "description": "500",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\"error\": \"Lock error\", \"code\": \"timeTracking.lockError\"}"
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