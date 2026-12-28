---
updatedAt: 2025-06-10T22:05:55.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/recruiters

Returns a collection of your account external recruiters. Required scope: `r_jobs`. Accessible with account tokens and user tokens.

## Results

Calling the `/jobs/:subdomain/recruiters` endpoint will return a collection of the [external recruiters](http://www.workable.com/backend/account/recruiters) that are collaborators in the specified job.

Each `recruiter` will have the following keys:

<Table align={["left","left","left"]}>
  <thead>
    <tr>
      <th>
        key
      </th>

      <th>
        type
      </th>

      <th>
        description
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td>
        id
      </td>

      <td>
        `string`
      </td>

      <td>
        The recruiter identifier
      </td>
    </tr>

    <tr>
      <td>
        name
      </td>

      <td>
        `string`
      </td>

      <td>
        The full name of the recruiter
      </td>
    </tr>

    <tr>
      <td>
        email
      </td>

      <td>
        `string`
      </td>

      <td>
        The email address of the recruiter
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
    "/jobs/{shortcode}/recruiters": {
      "get": {
        "summary": "/jobs/:shortcode/recruiters",
        "description": "Returns a collection of your account external recruiters. Required scope: `r_jobs`. Accessible with account tokens and user tokens.",
        "operationId": "new-jobsshortcoderecruiters",
        "parameters": [
          {
            "name": "shortcode",
            "in": "path",
            "description": "The job's shortcode",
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
                    "value": "{\n  \"recruiters\": [\n    {\n      \"id\": \"19782abc\",\n      \"name\": \"Nadia Sawahla\",\n      \"email\": \"nadia.sawahla@name.com\"\n    },\n    {\n      \"id\": \"3c00c3ac\",\n      \"name\": \"David Bodello\",\n      \"email\": \"david.bodellos@gmail.com\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "recruiters": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "19782abc"
                          },
                          "name": {
                            "type": "string",
                            "example": "Nadia Sawahla"
                          },
                          "email": {
                            "type": "string",
                            "example": "nadia.sawahla@name.com"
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