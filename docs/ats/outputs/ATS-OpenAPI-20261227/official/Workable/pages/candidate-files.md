---
updatedAt: 2026-04-24T11:17:40.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/files

Returns the files associated with the given candidate. Accessible with all token types.

## Results

Calling the `/candidates/:id/files` endpoint returns a JSON array of the candidate's files found in the Files tab.

| key   | description    |
| :---- | :------------- |
| files | array of files |

Each file has the following keys:

| key          | type     | description                                                |
| :----------- | :------- | :--------------------------------------------------------- |
| name         | `string` | The name of the file                                       |
| preview\_url | `string` | The URL to preview or download the file                    |
| kind         | `string` | The kind of document. Only present for offer-related files |
| source       | `string` | The source/type of the file                                |

**File URL expiration**

The file URLs returned by this endpoint are pre-signed Amazon S3 URLs and are temporary. Each URL includes an X-Amz-Expires parameter set to 60000, meaning the link expires 60,000 seconds (16 hours and 40 minutes) after it is generated.
Do not store or cache these URLs for long-term use. If you need to access a file after the URL has expired, make a new request to this endpoint to retrieve a fresh link.

<br />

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
    "/candidates/{id}/files": {
      "get": {
        "summary": "/candidates/:id/files",
        "description": "Returns the files associated with the given candidate. Accessible with all token types.",
        "operationId": "candidate-activities-1",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The candidate's id",
            "required": true,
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
                    "value": "{\n  \"activities\": [\n    {\n      \"action\": \"applied\",\n      \"stage_name\": \"Applied\",\n      \"created_at\": \"2016-09-29T00:00:00.000Z\",\n      \"body\": null\n    },\n    {\n      \"action\": \"comment\",\n      \"stage_name\": null,\n      \"created_at\": \"2016-10-01T00:00:00.000Z\",\n      \"member\": {\n        \"id\": \"13e0eb0e\",\n        \"name\": \"Eduardo Vallente\"\n      },\n      \"body\": \"Sure, looks very promising. Let’s schedule a phone interview\"\n    },\n    {\n      \"action\": \"phone-screen\",\n      \"stage_name\": \"Phone Screen\",\n      \"created_at\": \"2016-10-02T00:00:00.000Z\",\n      \"member\": {\n        \"id\": \"3f8918be\",\n        \"name\": \"Natalie Sung\"\n      },\n      \"body\": null\n    },\n    {\n      \"action\": \"message\",\n      \"stage_name\": null,\n      \"created_at\": \"2016-10-03T00:00:00.000Z\",\n      \"body\": \"<p>Hi, Natalie</p>\\n<p>Thank you for your email. It would be great to speak to you and I am available any time this week for a call at your convenience.<p>\\n<p>Many, thanks,</p>\\nSteve Parks\\n\"\n    },\n    {\n      \"action\": \"event\",\n      \"stage_name\": null,\n      \"created_at\": \"2016-10-03T01:00:00.000Z\",\n      \"member\": {\n        \"id\": \"3f8918be\",\n        \"name\": \"Natalie Sung\"\n      },\n      \"body\": null\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "files": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "name": {
                            "type": "string",
                            "example": "applied"
                          },
                          "preview_url": {
                            "type": "string",
                            "example": "Applied"
                          },
                          "source": {
                            "type": "string",
                            "example": "2016-09-29T00:00:00.000Z"
                          },
                          "kind": {
                            "type": "string"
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