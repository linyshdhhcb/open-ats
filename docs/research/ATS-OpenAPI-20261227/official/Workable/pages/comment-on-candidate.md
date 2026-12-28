---
updatedAt: 2025-07-15T15:14:18.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/comments

Creates a comment on the candidate's timeline. Required scope: `w_candidates` or `w_comments`. Accessible with all token types.

Here is a list of fields that can be provided for the comment object:

<Table align={["left","left","left"]}>
  <thead>
    <tr>
      <th style={{ textAlign: "left" }}>
        key
      </th>

      <th style={{ textAlign: "left" }}>
        type
      </th>

      <th style={{ textAlign: "left" }}>
        description
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td style={{ textAlign: "left" }}>
        body (required)
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The comment's text
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        policy
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        This sets the view rights of the comment. See [below](comment-on-candidate#comment-policy)
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        attachment
      </td>

      <td style={{ textAlign: "left" }}>
        `object`
      </td>

      <td style={{ textAlign: "left" }}>
        This can include an attachment for the comment to be created.

        Note: only one attachment may be created per comment through this API
      </td>
    </tr>
  </tbody>
</Table>

The attachment field should have 2 attributes:

| key             | type     | description                                      |
| :-------------- | :------- | :----------------------------------------------- |
| name (required) | `string` | The filename of the attachment                   |
| data (required) | `string` | The payload of the attachment, encoded in base64 |

## Comment Policy

Comment policy defines the visibility of the new comment. There are 6 categories for members: `admin` (includes all access), `recruiting_admin`, `hiring_manager`, `simple` (standard members), `reviewer` and `recruiter`. The comments are always visible to admins. Depending on the values provided in this array you can have more fine grained visibility settings. The following table displays the possible outcomes:

<Table align={["left","left","left","left","left","left","left"]}>
  <thead>
    <tr>
      <th style={{ textAlign: "left" }}>
        Field Value
      </th>

      <th style={{ textAlign: "left" }}>
        Recruiter
      </th>

      <th style={{ textAlign: "left" }}>
        Reviewer
      </th>

      <th style={{ textAlign: "left" }}>
        Simple
      </th>

      <th style={{ textAlign: "left" }}>
        Hiring Manager
      </th>

      <th style={{ textAlign: "left" }}>
        Recruiting Admin
      </th>

      <th style={{ textAlign: "left" }}>
        Admin
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td style={{ textAlign: "left" }}>
        `[]`
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["recruiter", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["recruiter","recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["hiring_manager","recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["recruiter","hiring_manager","recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["simple","hiring_manager","recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["reviewer","simple","hiring_manager","recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["reviewer","simple","hiring_manager","recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        ‒
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        `["recruiter","reviewer","simple","hiring_manager","recruiting_admin", "admin"]`
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>

      <td style={{ textAlign: "left" }}>
        :heavy_check_mark:
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{
	"member_id": "3247e8c7",
  "comment": {
    "body": "He is really good",
    "policy": ["recruiter","admin"],
    "attachment": {
      "name": "tiny.gif",
      "data": "R0lGODlhAQABAAD/ACwAAAAAAQABAAACADs="
    }
  }
}
```

The mapping between the values and the names of the collaboration roles in Workable is the following:

admin corresponds to Admin. recruiting\_admin corresponds to Recruiter. hiring\_manager corresponds to Hiring Manager. simple corresponds to Hiring Contributor. reviewer corresponds to Candidate Reviewer. recruiter corresponds to External Recruiter.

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
    "/candidates/{id}/comments": {
      "post": {
        "summary": "/candidates/:id/comments",
        "description": "Creates a comment on the candidate's timeline. Required scope: `w_candidates` or `w_comments`. Accessible with all token types.",
        "operationId": "comment-on-candidate",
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
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "member_id",
                  "comment"
                ],
                "properties": {
                  "member_id": {
                    "type": "string"
                  },
                  "comment": {
                    "type": "string",
                    "format": "json"
                  }
                }
              }
            }
          }
        },
        "responses": {
          "201": {
            "description": "201",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": " "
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
                    "value": "{\n  \"error\": \"Not authorized\"\n}"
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
                    "value": "{\n  \"error\": \"Not found\"\n}"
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