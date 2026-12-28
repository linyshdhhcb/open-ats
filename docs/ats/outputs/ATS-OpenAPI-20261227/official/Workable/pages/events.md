---
updatedAt: 2025-06-10T22:06:24.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /events

Returns a collection of events. Required scope: `r_jobs`. Accessible with account tokens and user tokens.

## Results

Each event will have the following keys:

| key         | type      | description                                                                                                                                                                    |
| :---------- | :-------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id          | `string`  | The id of the event                                                                                                                                                            |
| title       | `string`  | The title of the event                                                                                                                                                         |
| description | `string`  | A description of the event                                                                                                                                                     |
| type        | `string`  | The type of the event. One of (`call`, `interview` & `meeting`)                                                                                                                |
| starts\_at  | `string`  | The start of the event                                                                                                                                                         |
| ends\_at    | `string`  | The end of the event                                                                                                                                                           |
| cancelled   | `boolean` | Indicates if the event is cancelled                                                                                                                                            |
| job         | `object`  | Contains the `id` and the `title` of the job                                                                                                                                   |
| members     | `array`   | An array of the members participating in the event. Each member object contains the `id` and `name` of the member as well as the status of their RSVP.                         |
| candidate   | `object`  | Contains the `id` and the `name` of the candidate participating in the event                                                                                                   |
| conference  | `object`  | Contains the `id` the `url` and the `type` of the event's conference (if any). Possible values for the`conference.type` are: `google_meet`, `zoom_meeting` and `teams_meeting` |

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
    "/events": {
      "get": {
        "summary": "/events",
        "description": "Returns a collection of events. Required scope: `r_jobs`. Accessible with account tokens and user tokens.",
        "operationId": "events",
        "parameters": [
          {
            "name": "type",
            "in": "query",
            "description": "Returns events of the provided type. Available types are (call, interview & meeting)",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Specifies the number of jobs to try and retrieve per page (optional)",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 50
            }
          },
          {
            "name": "since_id",
            "in": "query",
            "description": "Returns results with an ID greater than or equal to the specified ID. (optional)",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "max_id",
            "in": "query",
            "description": "Returns results with an ID less than or equal to the specified ID. (optional)",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "start_date",
            "in": "query",
            "description": "Returns events that are scheduled for after the specified date",
            "schema": {
              "type": "string",
              "format": "date-time"
            }
          },
          {
            "name": "end_date",
            "in": "query",
            "description": "Returns events that are scheduled for before the specified date",
            "schema": {
              "type": "string",
              "format": "date-time"
            }
          },
          {
            "name": "candidate_id",
            "in": "query",
            "description": "Filters events for specified candidate",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "shortcode",
            "in": "query",
            "description": "Filters events for specified job shortcode",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "member_id",
            "in": "query",
            "description": "Filters events for specified member",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "context",
            "in": "query",
            "description": "Specifies the source of the events fetched (applicable only for user tokens) `user`: Events the user is attending (default). `team`: All events that are for candidates in jobs the user is collaborating in. `all`: All scheduled events in the account for candidates the user has access to.",
            "schema": {
              "type": "string",
              "enum": [
                "user",
                "team",
                "all"
              ]
            }
          },
          {
            "name": "include_cancelled",
            "in": "query",
            "description": "When set `true` will also include cancelled events",
            "schema": {
              "type": "boolean",
              "default": false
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
                    "value": "{\n  \"events\": [\n    {\n      \"id\": \"4770c5c\",\n      \"title\": \"Interview with\",\n      \"description\": null,\n      \"type\": \"InterviewEvent\",\n      \"starts_at\": \"2017-01-17T22:00:00.000Z\",\n      \"ends_at\": \"2017-01-17T22:30:00.000Z\",\n      \"cancelled\": false,\n      \"job\": {\n        \"shortcode\": \"GROOV001\",\n        \"title\": \"Operations Manager\"\n      },\n      \"members\": [\n        {\n          \"id\": \"3f8918be\",\n          \"name\": \"Natalie Sung\",\n          \"status\": \"accepted\"\n        },\n        {\n          \"id\": \"13e0eb0e\",\n          \"name\": \"Eduardo Vallente\",\n          \"status\": \"accepted\"\n        }\n      ],\n      \"candidate\": {\n        \"id\": \"3189bacb\",\n        \"name\": \"Lakita Marrero\"\n      }\n    },\n    {\n      \"id\": \"47fdddd\",\n      \"title\": \"Interview with\",\n      \"description\": null,\n      \"type\": \"InterviewEvent\",\n      \"starts_at\": \"2017-01-17T22:00:00.000Z\",\n      \"ends_at\": \"2017-01-17T22:30:00.000Z\",\n      \"job\": {\n        \"shortcode\": \"GROOV001\",\n        \"title\": \"Operations Manager\"\n      },\n      \"members\": [\n        {\n          \"id\": \"3f8918be\",\n          \"name\": \"Natalie Sung\",\n          \"status\": \"accepted\"\n        },\n        {\n          \"id\": \"13e0eb0e\",\n          \"name\": \"Eduardo Vallente\",\n          \"status\": \"accepted\"\n        }\n      ],\n      \"candidate\": {\n        \"id\": \"2b50e243\",\n        \"name\": \"Wayne Walsh\"\n      },\n      \"conference\": {\n      \t\"type\": \"zoom_meeting\",\n      \t\"id\": 1100001,\n      \t\"url\": \"https://zoom.us/j/1100001\"\n    \t}\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "events": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "4770c5c"
                          },
                          "title": {
                            "type": "string",
                            "example": "Interview with"
                          },
                          "description": {},
                          "type": {
                            "type": "string",
                            "example": "InterviewEvent"
                          },
                          "starts_at": {
                            "type": "string",
                            "example": "2017-01-17T22:00:00.000Z"
                          },
                          "ends_at": {
                            "type": "string",
                            "example": "2017-01-17T22:30:00.000Z"
                          },
                          "cancelled": {
                            "type": "boolean",
                            "example": false,
                            "default": true
                          },
                          "job": {
                            "type": "object",
                            "properties": {
                              "shortcode": {
                                "type": "string",
                                "example": "GROOV001"
                              },
                              "title": {
                                "type": "string",
                                "example": "Operations Manager"
                              }
                            }
                          },
                          "members": {
                            "type": "array",
                            "items": {
                              "type": "object",
                              "properties": {
                                "id": {
                                  "type": "string",
                                  "example": "3f8918be"
                                },
                                "name": {
                                  "type": "string",
                                  "example": "Natalie Sung"
                                },
                                "status": {
                                  "type": "string",
                                  "example": "accepted"
                                }
                              }
                            }
                          },
                          "candidate": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "3189bacb"
                              },
                              "name": {
                                "type": "string",
                                "example": "Lakita Marrero"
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
          "401": {
            "description": "401",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\":\"Not authorized\"\n}"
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
            "description": "404",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\":\"Not found\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Not found"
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