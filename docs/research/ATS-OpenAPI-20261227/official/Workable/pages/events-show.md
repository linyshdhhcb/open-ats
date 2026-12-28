---
updatedAt: 2025-06-10T22:06:25.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /events/:id

Returns date for the identified event. Required scope: `r_jobs`. Accessible with account tokens and user tokens.

## Results

The event has the following keys:

<Table align={["left","left","left"]}>
  <thead>
    <tr>
      <th style={{ textAlign: "left" }}>

      </th>

      <th style={{ textAlign: "left" }}>

      </th>

      <th style={{ textAlign: "left" }}>

      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td style={{ textAlign: "left" }}>
        id
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The id of the event
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        title
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The title of the event
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        description
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        A description of the event
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        type
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The type of the event. One of (`call`, `interview` & `meeting`)
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        starts\_at
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The start of the event
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        ends\_at
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The end of the event
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        job
      </td>

      <td style={{ textAlign: "left" }}>
        `object`
      </td>

      <td style={{ textAlign: "left" }}>
        Contains the `id` and the `title` of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        members
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        An array of the members participating in the event. Each member object contains the `id` and `name` of the member as well as the status of their RSVP.
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        candidate
      </td>

      <td style={{ textAlign: "left" }}>
        `object`
      </td>

      <td style={{ textAlign: "left" }}>
        Contains the `id` and the `name` of the candidate participating in the event
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        conference
      </td>

      <td style={{ textAlign: "left" }}>
        `object`
      </td>

      <td style={{ textAlign: "left" }}>
        Contains the `id` the `url` and the `type` of the event's conference (if any).\
        Possible values for `conference.type` are: `google_meet`, `zoom_meeting` and `teams_meeting`
      </td>
    </tr>
  </tbody>
</Table>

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
    "/events/{id}": {
      "get": {
        "summary": "/events/:id",
        "description": "Returns date for the identified event. Required scope: `r_jobs`. Accessible with account tokens and user tokens.",
        "operationId": "events-show",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The id of the event",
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
                    "value": "{\n  \"id\": \"3ed9b6ad\",\n  \"title\": \"Call with Steve Parks\",\n  \"description\": \"We will call you on your cell\",\n  \"type\": \"CallEvent\",\n  \"starts_at\": \"2016-12-28T22:00:00.000Z\",\n  \"ends_at\": \"2016-12-28T22:30:00.000Z\",\n  \"job\": {\n    \"shortcode\": \"GROOV005\",\n    \"title\": \"Office Manager\"\n  },\n  \"members\": [\n    {\n      \"id\": \"3f8918be\",\n      \"name\": \"Natalie Sung\",\n      \"status\": \"needs-action\"\n    },\n    {\n      \"id\": \"3247e8c7\",\n      \"name\": \"Alexia Middleton\",\n      \"status\": \"declined\"\n    },\n    {\n      \"id\": \"13e0eb0e\",\n      \"name\": \"Eduardo Vallente\",\n      \"status\": \"accepted\"\n    }\n  ],\n  \"candidate\": {\n    \"id\": \"34bc3e59\",\n    \"name\": \"Steve Parks\"\n  },\n  \"conference\": {\n    \"type\": \"zoom_meeting\",\n     \"id\": 1100001,\n     \"url\": \"https://zoom.us/j/1100001\"\n  }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "3ed9b6ad"
                    },
                    "title": {
                      "type": "string",
                      "example": "Call with Steve Parks"
                    },
                    "description": {
                      "type": "string",
                      "example": "We will call you on your cell"
                    },
                    "type": {
                      "type": "string",
                      "example": "CallEvent"
                    },
                    "starts_at": {
                      "type": "string",
                      "example": "2016-12-28T22:00:00.000Z"
                    },
                    "ends_at": {
                      "type": "string",
                      "example": "2016-12-28T22:30:00.000Z"
                    },
                    "job": {
                      "type": "object",
                      "properties": {
                        "shortcode": {
                          "type": "string",
                          "example": "GROOV005"
                        },
                        "title": {
                          "type": "string",
                          "example": "Office Manager"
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
                            "example": "needs-action"
                          }
                        }
                      }
                    },
                    "candidate": {
                      "type": "object",
                      "properties": {
                        "id": {
                          "type": "string",
                          "example": "34bc3e59"
                        },
                        "name": {
                          "type": "string",
                          "example": "Steve Parks"
                        }
                      }
                    },
                    "conference": {
                      "type": "object",
                      "properties": {
                        "type": {
                          "type": "string",
                          "example": "zoom_meeting"
                        },
                        "id": {
                          "type": "integer",
                          "example": 1100001,
                          "default": 0
                        },
                        "url": {
                          "type": "string",
                          "example": "https://zoom.us/j/1100001"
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