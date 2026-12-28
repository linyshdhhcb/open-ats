---
updatedAt: 2025-12-09T10:15:53.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /permission_sets

Returns a collection of your account permission sets. Required scope: `r_account`. Accessible with all token types.

> 🚧 This endpoint uses `r_account` scope which can be enabled through the Integrations section found within the Settings menu.

## Results

Calling the `/permission_sets` endpoint will return a collection of the defined `permission_sets` for the account. An example of the response follows:

```json
[
  {
    "id": "1d16",
    "name": "custom.b954b6007d8a4f_e7252cddae5345d18",
    "label": {
      "en": "IT Admin"
    },
    "description": {
      "en": "A test custom role for the IT admins"
    }
  },
  {
    "id": "1d2f",
    "name": "custom.b954b6007d8a4f_0e1b9e25bf9b4f9c",
    "label": {
      "en": "Simpler Admin"
    },
    "description": {
      "en": "A test custom role for the users with specific admin role"
    }
  }
]
```

Each `permission_set` will have the following keys:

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
        The unique identifier for the permission set.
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
        The unique reference name.  
        **Important:** Use this specific value (not the `id` or `label`) when assigning permissions to a member, such as when inviting new members or updating the roles of existing members.
      </td>
    </tr>

    <tr>
      <td>
        label
      </td>

      <td>
        `object`
      </td>

      <td>
        The display title of the permission set. This is a dictionary object containing localized strings, where the key is the language code (e.g., `en`) and the value is the title in that language.
      </td>
    </tr>

    <tr>
      <td>
        description
      </td>

      <td>
        `object`
      </td>

      <td>
        A summary of the permission set's purpose. Like `label`, this is a dictionary object mapping language codes to localized description text.
      </td>
    </tr>
  </tbody>
</Table>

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
    "/permission_sets": {
      "get": {
        "summary": "Copy of /departments",
        "description": "Returns a collection of your account departments. Required scope: `r_account`. Accessible with all token types.",
        "operationId": "get_departments-1",
        "parameters": [],
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": [
                      {
                        "id": "1d16",
                        "name": "custom.b954b6007d8a4f_e7252cddae5345d18",
                        "label": {
                          "en": "IT Admin"
                        },
                        "description": {
                          "en": "A test custom role for the IT admins"
                        }
                      },
                      {
                        "id": "1d2f",
                        "name": "custom.b954b6007d8a4f_0e1b9e25bf9b4f9c",
                        "label": {
                          "en": "Simpler Admin"
                        },
                        "description": {
                          "en": "A test custom role for the users with specific admin role"
                        }
                      }
                    ]
                  }
                },
                "schema": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "properties": {
                      "id": {
                        "type": "string",
                        "example": "3ff4d641",
                        "description": "The unique identifier for the permission set"
                      },
                      "name": {
                        "type": "string",
                        "example": "Commercial",
                        "description": "The unique reference name. Important: Use this specific value (not the `id` or `label`) when assigning permissions to a user, such as when inviting new members or updating the roles of existing members"
                      },
                      "label": {
                        "type": "object",
                        "properties": {
                          "en": {
                            "type": "string",
                            "description": "The display title of the permission set in English"
                          }
                        },
                        "description": "The display title of the permission set. This is an object containing localized strings, where the key is the language code (e.g., `en`) and the value is the title in that language"
                      },
                      "description": {
                        "type": "object",
                        "properties": {
                          "en": {
                            "type": "string",
                            "description": "The description of the permission set in English"
                          }
                        },
                        "description": "A summary of the permission set's purpose. This is an object mapping language codes to localized description text"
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