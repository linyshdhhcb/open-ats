---
updatedAt: 2026-04-29T12:55:14.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /time-tracking/time-entries

Bulk creates complete time entries for one or more employees (max 500). Required scope: `w_time_tracking`.

> 🚧 This endpoint uses the `w_time_tracking` scope, which must be enabled through the Integrations section found within the Settings menu.

This endpoint supports both **user tokens** and **account tokens**.

> 📘 Unlike the single-entry endpoint, bulk creation only supports complete entries where both `clock_in_time` and `clock_out_time` are provided for each item.

A maximum of **500** entries can be submitted per request.

## Validation rules

* **Time format**: ISO 8601 with a timezone designator — UTC (`Z`) or a numeric offset (e.g. `2024-09-27T09:00:00Z`, `2024-09-27T11:00:00+02:00`). Times are stored in UTC.
* **Seconds and milliseconds**: Truncated to the start of the minute server-side.
* **Clock-out time**: Must be greater than or equal to clock-in time, and on the same date as clock-in or exactly at the start of the next day **in the employee's timezone**.
* **Employee start date**: Time entries prior to an employee's start date are not permitted.
* **Future entries**: Clock-out time cannot be after the end of the current day in the employee's timezone.
* **Active clocks**: Active clocks are treated as conflicting entries if they overlap with the new entry. Use `override_overlapping: true` to archive them automatically.

## Response

Returns an array of the created entries. `clock_in_time` and `clock_out_time` are returned as ISO 8601 in UTC (with the `Z` suffix) — see [GET /time-tracking/time-entries](https://workable.readme.io/reference/time-tracking-list-entries#time-format).

```json
[
  {
    "uuid": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
    "employee_id": "3fc9a811",
    "clock_in_time": "2024-01-15T09:00:00.000Z",
    "clock_out_time": "2024-01-15T17:30:00.000Z",
    "note": "Regular shift"
  },
  {
    "uuid": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
    "employee_id": "4ad7b922",
    "clock_in_time": "2024-01-15T08:00:00.000Z",
    "clock_out_time": "2024-01-15T16:00:00.000Z",
    "note": null
  }
]
```

## Error responses

| Status  | Code                             | Description                                                                     |
| :------ | :------------------------------- | :------------------------------------------------------------------------------ |
| **400** |                                  | Invalid request body (e.g. invalid format, too many entries)                    |
| **400** | `timeEntry.bulkValidationFailed` | One or more entries failed validation. See below for the error response format. |

### Validation error response

When validation fails for one or more entries, the response includes a structured `errors` array with details for each failed entry. Entries are processed as a transaction — if any entry fails, the entire request fails.

```json
{
  "error": "Validation failed for one or more time entries.",
  "code": "timeEntry.bulkValidationFailed",
  "errors": [
    {
      "index": 0,
      "employee_id": "12345",
      "code": "clockIn.conflictingEntriesExist",
      "error": "There already exists an active clock."
    },
    {
      "index": 2,
      "employee_id": "67890",
      "code": "timeEntry.previousToEmployeeStartDateNotPermitted",
      "error": "Employees may not enter worked hours prior to their start date."
    }
  ]
}
```

### Validation error codes

| Code                                                | Description                                                             |
| :-------------------------------------------------- | :---------------------------------------------------------------------- |
| `employee.notExists`                                | Employee does not exist or is not active                                |
| `timeTrackingPolicy.notAssigned`                    | Employee does not have a time tracking policy assigned                  |
| `timeTracking.erganiRestriction`                    | This operation is not available for Ergani-related time tracking        |
| `timeEntry.previousToEmployeeStartDateNotPermitted` | Time entry is prior to employee's start date                            |
| `timeEntryCreate.futureDayNotPermitted`             | Entries after the end of day (in employee's timezone) are not allowed   |
| `clockIn.conflictingEntriesExist`                   | Cannot create entry when the employee already has an active clock       |
| `clockOut.isBeforeClockIn`                          | Clock-out time is before clock-in time                                  |
| `timeEntryCreate.conflictingEntriesExist`           | Overlapping time entries exist (when `override_overlapping` is `false`) |
| `timeTracking.lockError`                            | Concurrent modification error                                           |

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
      "post": {
        "summary": "/time-tracking/time-entries",
        "description": "Bulk creates complete time entries for one or more employees (max 500). Supports both user and account tokens. Required scope: `w_time_tracking`.",
        "operationId": "time-tracking-bulk-create",
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "time_entries"
                ],
                "properties": {
                  "time_entries": {
                    "type": "array",
                    "description": "Array of time entry objects (max 500)",
                    "items": {
                      "type": "object",
                      "required": [
                        "employee_id",
                        "clock_in_time",
                        "clock_out_time"
                      ],
                      "properties": {
                        "employee_id": {
                          "type": "string",
                          "description": "SPI key of the employee"
                        },
                        "clock_in_time": {
                          "type": "string",
                          "description": "ISO 8601 clock-in timestamp with timezone designator (UTC `Z` or numeric offset). Stored in UTC. Seconds and milliseconds are truncated to the start of the minute."
                        },
                        "clock_out_time": {
                          "type": "string",
                          "description": "ISO 8601 clock-out timestamp with timezone designator (UTC `Z` or numeric offset). Stored in UTC. Seconds and milliseconds are truncated to the start of the minute."
                        },
                        "note": {
                          "type": "string",
                          "description": "Optional note"
                        },
                        "override_overlapping": {
                          "type": "boolean",
                          "description": "When true, archives any overlapping time entries"
                        }
                      }
                    }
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
                    "value": "[\n  {\n    \"uuid\": \"a1b2c3d4-e5f6-7890-abcd-ef1234567890\",\n    \"employee_id\": \"3fc9a811\",\n    \"clock_in_time\": \"2024-01-15T09:00:00.000Z\",\n    \"clock_out_time\": \"2024-01-15T17:30:00.000Z\",\n    \"note\": \"Regular shift\"\n  }\n]"
                  }
                },
                "schema": {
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
                      "clock_in_time": {
                        "type": "string",
                        "description": "ISO 8601 clock-in timestamp in UTC (with `Z` suffix)",
                        "example": "2024-01-15T09:00:00.000Z"
                      },
                      "clock_out_time": {
                        "type": "string",
                        "description": "ISO 8601 clock-out timestamp in UTC (with `Z` suffix)",
                        "example": "2024-01-15T17:30:00.000Z"
                      },
                      "note": {
                        "type": "string",
                        "nullable": true,
                        "example": "Regular shift"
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
                    "value": "{\n  \"error\": \"Validation failed for one or more time entries.\",\n  \"code\": \"timeEntry.bulkValidationFailed\",\n  \"errors\": [\n    {\n      \"index\": 0,\n      \"employee_id\": \"12345\",\n      \"code\": \"clockIn.conflictingEntriesExist\",\n      \"error\": \"There already exists an active clock.\"\n    }\n  ]\n}"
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