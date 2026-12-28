---
updatedAt: 2025-07-17T08:55:59.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/members

Returns a collection of your account members. Required scope: `r_jobs`. Accessible with account tokens and user tokens.

## Results

Calling the `/jobs/:shortcode/members` endpoint will return a collection of the [defined members](http://www.workable.com/backend/account/members) that are in the hiring team of the specified job. The role defined is on the account level.

Role mapping:\
`admin` - All Access / Super Admin
`simple` - Standard role
`reviewer` - Limited Acces / Reviewer
`recruiter` - Recruiter

Each `member` will have the following keys:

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
        The member identifier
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
        The full name of the member
      </td>
    </tr>

    <tr>
      <td>
        headline
      </td>

      <td>
        `string`
      </td>

      <td>
        The headline of the member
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
        The email address of the member
      </td>
    </tr>

    <tr>
      <td>
        role
      </td>

      <td>
        `string`
      </td>

      <td>
        The member's role. Possible values are `admin`, `simple`, `recruiter` and `reviewer`
      </td>
    </tr>

    <tr>
      <td>
        collaboration\_role
      </td>

      <td>
        `string`
      </td>

      <td>
        The member's role in the hiring team of the specified job. Possible values are `admin`, `recruiting_admin`, `hiring_manager`, `simple`, `reviewer` and \`recruiter.

        More info [here](https://workable.readme.io/reference/collaboration-rules#/role)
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
    "/jobs/{shortcode}/members": {
      "get": {
        "summary": "/jobs/:shortcode/members",
        "description": "Returns a collection of your account members. Required scope: `r_jobs`. Accessible with account tokens and user tokens.",
        "operationId": "job-members",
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
                    "value": "{\n  \"members\": [\n    {\n      \"id\": \"13e0eb0e\",\n      \"name\": \"Eduardo Vallente\",\n      \"headline\": \"Operations Manager\",\n      \"email\": \"eduardo.vallente@workabledemo.com\",\n      \"role\": \"admin\"\n    },\n    {\n      \"id\": \"19782abc\",\n      \"name\": \"Nadia Sawahla\",\n      \"headline\": \"Talent Manager\",\n      \"email\": \"nadia.sawahla@name.com\",\n      \"role\": \"recruiter\"\n    },\n    {\n      \"id\": \"3247e8c7\",\n      \"name\": \"Alexia Middleton\",\n      \"headline\": \"Commercial Director\",\n      \"email\": \"alexia.middleton@workabledemo.com\",\n      \"role\": \"simple\"\n    },\n    {\n      \"id\": \"3c00c3ac\",\n      \"name\": \"David Bodello\",\n      \"headline\": \"IT Specialist Recruiter\",\n      \"email\": \"david.bodellos@gmail.com\",\n      \"role\": \"recruiter\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "members": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "13e0eb0e"
                          },
                          "name": {
                            "type": "string",
                            "example": "Eduardo Vallente"
                          },
                          "headline": {
                            "type": "string",
                            "example": "Operations Manager"
                          },
                          "email": {
                            "type": "string",
                            "example": "eduardo.vallente@workabledemo.com"
                          },
                          "role": {
                            "type": "string",
                            "example": "admin"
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