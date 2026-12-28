---
updatedAt: 2025-06-10T22:06:33.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /work_schedules

Returns a collection of your account work_schedules. Required scope: `r_account`.

> 🚧 This particular endpoint uses `r_account` scope, which can be enabled through the Integrations section found within the Settings menu.

## Results

Calling the `/work_schedules` endpoint will return a collection of the defined `work_schedules` for the account. An example of the response follows:

```json
[
    {
        "id": "5c6",
        "name": "08:30 - 17:00 | 30' break",
        "status": "active",
        "work_days": [
            {
                "day_of_week": "monday",
                "work_hours": "8.00",
                "break_duration": "00:30",
                "work_intervals": [
                    {
                        "to_time": "17:00",
                        "from_time": "08:30"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "tuesday",
                "work_hours": "8.00",
                "break_duration": "00:30",
                "work_intervals": [
                    {
                        "to_time": "17:00",
                        "from_time": "08:30"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "wednesday",
                "work_hours": "8.00",
                "break_duration": "00:30",
                "work_intervals": [
                    {
                        "to_time": "17:00",
                        "from_time": "08:30"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "thursday",
                "work_hours": "8.00",
                "break_duration": "00:30",
                "work_intervals": [
                    {
                        "to_time": "17:00",
                        "from_time": "08:30"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "friday",
                "work_hours": "8.00",
                "break_duration": "00:30",
                "work_intervals": [
                    {
                        "to_time": "17:00",
                        "from_time": "08:30"
                    }
                ],
                "break_intervals": []
            }
        ],
        "week_starts_on": "monday",
        "work_hours": "40.00"
    },
    {
        "id": "5c7",
        "name": "Mon - Fri | 09.00 - 15.00 & 18.00 - 21.00 | 1h break",
        "status": "active",
        "work_days": [
            {
                "day_of_week": "monday",
                "work_hours": "8.00",
                "break_duration": "01:00",
                "work_intervals": [
                    {
                        "to_time": "15:00",
                        "from_time": "09:00"
                    },
                    {
                        "to_time": "21:00",
                        "from_time": "18:00"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "tuesday",
                "work_hours": "8.00",
                "break_duration": "01:00",
                "work_intervals": [
                    {
                        "to_time": "15:00",
                        "from_time": "09:00"
                    },
                    {
                        "to_time": "21:00",
                        "from_time": "18:00"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "wednesday",
                "work_hours": "8.00",
                "break_duration": "01:00",
                "work_intervals": [
                    {
                        "to_time": "15:00",
                        "from_time": "09:00"
                    },
                    {
                        "to_time": "21:00",
                        "from_time": "18:00"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "thursday",
                "work_hours": "8.00",
                "break_duration": "01:00",
                "work_intervals": [
                    {
                        "to_time": "15:00",
                        "from_time": "09:00"
                    },
                    {
                        "to_time": "21:00",
                        "from_time": "18:00"
                    }
                ],
                "break_intervals": []
            },
            {
                "day_of_week": "friday",
                "work_hours": "8.00",
                "break_duration": "01:00",
                "work_intervals": [
                    {
                        "to_time": "15:00",
                        "from_time": "09:00"
                    },
                    {
                        "to_time": "21:00",
                        "from_time": "18:00"
                    }
                ],
                "break_intervals": []
            }
        ],
        "week_starts_on": "monday",
        "work_hours": "40.00"
    }
]
```

Each `work_schedule` item will have the following keys:

| key    | type     | description                                                                                                                                                 |
| :----- | :------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id     | `string` | The work schedule identifier. Note that this `id` should be used when creating or updating an employee using the `POST` and `PATCH` endpoints respectively. |
| name   | `string` | The name of the work schedule                                                                                                                               |
| status | `string` | The status of the specific work schedule. Available values are `active` and `archived`                                                                      |

The other configuration objects are not relevant with the employee creation and only affect the `time off` calculations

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
    "/work_schedules": {
      "get": {
        "summary": "/work_schedules",
        "description": "Returns a collection of your account work_schedules. Required scope: `r_account`.",
        "operationId": "work_schedules",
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
                    "value": "[\n    {\n        \"id\": \"5c6\",\n        \"name\": \"08:30 - 17:00 | 30' break\",\n        \"status\": \"active\",\n        \"work_days\": [\n            {\n                \"day_of_week\": \"monday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"00:30\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"17:00\",\n                        \"from_time\": \"08:30\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"tuesday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"00:30\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"17:00\",\n                        \"from_time\": \"08:30\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"wednesday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"00:30\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"17:00\",\n                        \"from_time\": \"08:30\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"thursday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"00:30\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"17:00\",\n                        \"from_time\": \"08:30\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"friday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"00:30\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"17:00\",\n                        \"from_time\": \"08:30\"\n                    }\n                ],\n                \"break_intervals\": []\n            }\n        ],\n        \"week_starts_on\": \"monday\",\n        \"work_hours\": \"40.00\"\n    },\n    {\n        \"id\": \"5c7\",\n        \"name\": \"Mon - Fri | 09.00 - 15.00 & 18.00 - 21.00 | 1h break\",\n        \"status\": \"active\",\n        \"work_days\": [\n            {\n                \"day_of_week\": \"monday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"01:00\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"15:00\",\n                        \"from_time\": \"09:00\"\n                    },\n                    {\n                        \"to_time\": \"21:00\",\n                        \"from_time\": \"18:00\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"tuesday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"01:00\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"15:00\",\n                        \"from_time\": \"09:00\"\n                    },\n                    {\n                        \"to_time\": \"21:00\",\n                        \"from_time\": \"18:00\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"wednesday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"01:00\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"15:00\",\n                        \"from_time\": \"09:00\"\n                    },\n                    {\n                        \"to_time\": \"21:00\",\n                        \"from_time\": \"18:00\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"thursday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"01:00\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"15:00\",\n                        \"from_time\": \"09:00\"\n                    },\n                    {\n                        \"to_time\": \"21:00\",\n                        \"from_time\": \"18:00\"\n                    }\n                ],\n                \"break_intervals\": []\n            },\n            {\n                \"day_of_week\": \"friday\",\n                \"work_hours\": \"8.00\",\n                \"break_duration\": \"01:00\",\n                \"work_intervals\": [\n                    {\n                        \"to_time\": \"15:00\",\n                        \"from_time\": \"09:00\"\n                    },\n                    {\n                        \"to_time\": \"21:00\",\n                        \"from_time\": \"18:00\"\n                    }\n                ],\n                \"break_intervals\": []\n            }\n        ],\n        \"week_starts_on\": \"monday\",\n        \"work_hours\": \"40.00\"\n    }\n]"
                  }
                },
                "schema": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "properties": {
                      "id": {
                        "type": "string",
                        "example": "5c6"
                      },
                      "name": {
                        "type": "string",
                        "example": "08:30 - 17:00 | 30' break"
                      },
                      "status": {
                        "type": "string",
                        "example": "active"
                      },
                      "work_days": {
                        "type": "array",
                        "items": {
                          "type": "object",
                          "properties": {
                            "day_of_week": {
                              "type": "string",
                              "example": "monday"
                            },
                            "work_hours": {
                              "type": "string",
                              "example": "8.00"
                            },
                            "break_duration": {
                              "type": "string",
                              "example": "00:30"
                            },
                            "work_intervals": {
                              "type": "array",
                              "items": {
                                "type": "object",
                                "properties": {
                                  "to_time": {
                                    "type": "string",
                                    "example": "17:00"
                                  },
                                  "from_time": {
                                    "type": "string",
                                    "example": "08:30"
                                  }
                                }
                              }
                            },
                            "break_intervals": {
                              "type": "array"
                            }
                          }
                        }
                      },
                      "week_starts_on": {
                        "type": "string",
                        "example": "monday"
                      },
                      "work_hours": {
                        "type": "string",
                        "example": "40.00"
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