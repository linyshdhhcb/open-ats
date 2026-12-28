---
updatedAt: 2025-06-10T22:05:43.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/stages

Returns a collection of your recruitment pipeline stages. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the `/stages` endpoint will return a collection of the recruitment pipeline stages as defined in [recruiting preferences](https://www.workable.com/backend/account/recruiting_preferences) page

Each `stage` will have the following keys:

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
        slug
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique token of the stage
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
        The stage name
      </td>
    </tr>

    <tr>
      <td>
        kind
      </td>

      <td>
        `string`
      </td>

      <td>
        The type of the stage. Possible values are `sourced`, `applied`, `shortlisted`, `assessment`, `phone-screen`, `interview`, `offer` & `hired`
      </td>
    </tr>

    <tr>
      <td>
        position
      </td>

      <td>
        `integer`
      </td>

      <td>
        The position of the stage in the pipeline (zero based)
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
    "/jobs/{shortcode}/stages": {
      "get": {
        "summary": "/jobs/:shortcode/stages",
        "description": "Returns a collection of your recruitment pipeline stages. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "job-stages",
        "parameters": [
          {
            "name": "shortcode",
            "in": "path",
            "description": "The job's shortcode",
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
                    "value": "{\n  \"stages\": [\n    {\n      \"slug\": \"sourced\",\n      \"name\": \"Sourced\",\n      \"kind\": \"sourced\",\n      \"position\": 0\n    },\n    {\n      \"slug\": \"applied\",\n      \"name\": \"Applied\",\n      \"kind\": \"applied\",\n      \"position\": 1\n    },\n    {\n      \"slug\": \"phone-screen\",\n      \"name\": \"Phone Screen\",\n      \"kind\": \"phone-screen\",\n      \"position\": 2\n    },\n    {\n      \"slug\": \"interview\",\n      \"name\": \"Interview\",\n      \"kind\": \"interview\",\n      \"position\": 3\n    },\n    {\n      \"slug\": \"offer\",\n      \"name\": \"Offer\",\n      \"kind\": \"offer\",\n      \"position\": 4\n    },\n    {\n      \"slug\": \"hired\",\n      \"name\": \"Hired\",\n      \"kind\": \"hired\",\n      \"position\": 5\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "stages": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "slug": {
                            "type": "string",
                            "example": "sourced"
                          },
                          "name": {
                            "type": "string",
                            "example": "Sourced"
                          },
                          "kind": {
                            "type": "string",
                            "example": "sourced"
                          },
                          "position": {
                            "type": "integer",
                            "example": 0,
                            "default": 0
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