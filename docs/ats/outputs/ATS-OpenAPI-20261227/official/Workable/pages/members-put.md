---
updatedAt: 2025-12-11T11:31:42.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /members

Updates a member. Required scope: `w_members`. Accessible with all token types.

## Results

Calling the `/members` endpoint will return a collection of the [defined members](http://www.workable.com/backend/account/members)

Recruiting Role mapping:\
`ats.admin` - All Access

`ats.simple` - Standard Access

`ats.reviewer` - Limited Access / Reviewer

Employee Management Role mapping:

`hris.admin` - All Access

`hris.employee` - Standard Access

`hris.limited` - Limited Access

If a member has full access to all account settings, data and user permissions across Recruiting (and HR, if enabled) then the member will also have the `workable.superadmin` role.

Each `member` will have the following keys:

| key                  | type       | description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| :------------------- | :--------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| id                   | `string`   | The member identifier                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| name                 | `string`   | The full name of the member                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| headline             | `string`   | The headline of the member                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| email                | `string`   | The email address of the member                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| roles                | `string[]` | The member's roles in an array. Possible values are `ats.admin`, `ats.simple`, `ats.reviewer`, `hris.admin`, `hris.employee`, `hris.limited`, `workable.superadmin` plus any permission sets assigned to the member. You can find more info regarding permission sets <Anchor label="here" target="_blank" href="https://help.workable.com/hc/en-us/articles/35457815738135-Configuring-custom-access-with-permissions-sets#Creatingpermissionsets">here</Anchor> and the endpoint to get the permission sets currently created in the account <Anchor label="here" target="_blank" href="https://workable.readme.io/reference/permission-sets">here</Anchor> |
| active               | `boolean`  | The member's status. `true`if active, `false` if inactive.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| collaboration\_rules | `Array`    | An array of the collaboration rules the member has. Each rule contains the role of the member in the collaboration, an array of departments and an array of locations that this collaborations is applicable for. More info [here](https://workable.readme.io/reference/collaboration-rules)                                                                                                                                                                                                                                                                                                                                                                  |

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
    "/members": {
      "put": {
        "summary": "/members",
        "description": "Updates a member. Required scope: `w_members`. Accessible with all token types.",
        "operationId": "members-put",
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
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "id",
                  "roles"
                ],
                "properties": {
                  "id": {
                    "type": "string",
                    "description": "The identifier of the member to be updated"
                  },
                  "roles": {
                    "type": "array",
                    "description": "The member's roles in an array. Possible values are `ats.admin`, `ats.simple`, `ats.reviewer`, `hris.admin`, `hris.employee`, `hris.limited`, `workable.superadmin` plus any permission sets assigned to the member. ",
                    "items": {
                      "type": "string"
                    }
                  },
                  "collaboration_rules": {
                    "type": "array",
                    "description": "The collaboration rules that will be set for this member",
                    "items": {
                      "properties": {
                        "role": {
                          "type": "string",
                          "description": "The role the member will have in this collaboration. Possible values are admin, recruiting_admin, hiring_manager, simple, reviewer. More info [here](https://workable.readme.io/reference/collaboration-rules#/role)"
                        },
                        "departments": {
                          "type": "array",
                          "description": "The departments this collaboration rule will apply to",
                          "items": {
                            "properties": {
                              "any": {
                                "type": "boolean",
                                "description": "If any is set to true, it acts as a wildcard that enables this collaboration rule regardless of the department. If this is set to true you should ignore the following properties"
                              },
                              "id": {
                                "type": "string",
                                "description": "The identifier of the department"
                              }
                            },
                            "type": "object"
                          }
                        },
                        "locations": {
                          "type": "array",
                          "description": "The locations this collaboration rule will apply to",
                          "items": {
                            "properties": {
                              "any": {
                                "type": "boolean",
                                "description": "If any is true, it acts as a wildcard that enables the collaboration_rule regardless of location. If it is set to true you should ignore the following properties as well."
                              },
                              "country_code": {
                                "type": "string",
                                "description": "The ISO 3166-1 alpha-2 code (e.g. US)"
                              },
                              "city": {
                                "type": "string",
                                "description": "The name of the city (e.g. Seattle)"
                              },
                              "state_code": {
                                "type": "string",
                                "description": "The code of the state, if applicable, (e.g. WA)"
                              },
                              "subregion": {
                                "type": "string",
                                "description": "The name of the subregion, if applicable"
                              },
                              "zip_code": {
                                "type": "string",
                                "description": "The zip code of the location, if applicable (e.g. 98119)"
                              },
                              "location_string": {
                                "type": "string",
                                "description": "The string representation of the location (e.g. Seattle, Washington, U.S.)"
                              },
                              "country_name": {
                                "type": "string",
                                "description": "The name of the country (e.g. United States of America)"
                              },
                              "center": {
                                "type": "string",
                                "description": "The latitude and longitude of the location seperated by a comma (e.g. \"47.6038, -122.3301\" for Downtown Seattle)"
                              }
                            },
                            "type": "object"
                          }
                        }
                      },
                      "type": "object"
                    }
                  }
                }
              },
              "examples": {
                "Request Example": {
                  "value": {
                    "id": "3dae63e5",
                    "role": "admin",
                    "hris_role": "hris_admin"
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
                    "value": "{\n    \"id\": \"3dae63e5\",\n    \"name\": \"John Doe\",\n    \"headline\": null,\n    \"email\": \"john.doe@workable.com\",\n    \"role\": \"admin\",\n    \"hris_role\": \"hris_admin\",\n    \"collaboration_rules\": []\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "3dae63e5"
                    },
                    "name": {
                      "type": "string",
                      "example": "John Doe"
                    },
                    "headline": {
                      "type": "string"
                    },
                    "email": {
                      "type": "string",
                      "example": "john.doe@workable.com"
                    },
                    "roles": {
                      "type": "array",
                      "example": "admin",
                      "items": {
                        "type": "string"
                      }
                    },
                    "collaboration_rules": {
                      "type": "array"
                    },
                    "role": {
                      "type": "string",
                      "example": "admin"
                    },
                    "hris_role": {
                      "type": "string",
                      "example": "hris_admin"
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
          "403": {
            "description": "403",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\":\"Forbidden\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Forbidden"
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
                    "value": "{\n    \"error\": \"Not found\"\n}"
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
          },
          "422": {
            "description": "422",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"errors\": \"Member is being updated\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "errors": {
                      "type": "string",
                      "example": "Member is being updated"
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