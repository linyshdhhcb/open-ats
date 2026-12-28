---
updatedAt: 2025-12-11T12:16:46.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /members/invite

Invites a member. Required scope: `w_members`. Accessible with all token types.

## Result

Invites the member to Workable by sending them an email to the email address specified in the body of the request.

It is important to note that when inviting a new member using the parameter `member_id` (e.g. using account token), then that member must not be a reviewer or a member without access or else a `403 Forbidden` error is expected.

It is also important to note that when inviting a new member, the following role combinations are not allowed and will result in a `422 Unprocessable Entity` error:

* No recruiting or superadmin role in roles array *if**HRIS** application is deactivated*
* No recruiting, no HR and no superadmin role in roles array - *if**HRIS** application is activated*

Making requests to the `POST /members/invite` endpoint will invite the given member and return it. It will also send an email to invite the member to the email address specified in the request. An example of the response follows:

```json
{
  "id": "3ff4d641",
  "email": "john.doe@workable.com",
  "roles": ["ats.simple", "hris.limited"],
  "collaboration_rules": []
}
```

Each `member` will have the following keys:

| key                  | type       | description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| :------------------- | :--------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| id                   | `string`   | The member identifier                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| email                | `string`   | The email address of the member                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| roles                | `string[]` | The member's roles in an array. Possible values are `ats.admin`, `ats.simple`, `ats.reviewer`, `hris.admin`, `hris.employee`, `hris.limited`, `workable.superadmin` plus any permission sets assigned to the member. You can find more info regarding permission sets <Anchor label="here" target="_blank" href="https://help.workable.com/hc/en-us/articles/35457815738135-Configuring-custom-access-with-permissions-sets#Creatingpermissionsets">here</Anchor> and the endpoint to get the permission sets currently created in the account <Anchor label="here" target="_blank" href="https://workable.readme.io/reference/permission-sets">here</Anchor> |
| collaboration\_rules | `Array`    | An array of the collaboration rules the member has. Each rule contains the role of the member in the collaboration, an array of departments and an array of locations that this collaborations is applicable for. More info [here](https://workable.readme.io/reference/collaboration-rules)                                                                                                                                                                                                                                                                                                                                                                  |

If you try to create a member Workable API will response with  `401 Unauthorized`, `403 Forbidden` and `422 Unprocessable Entity` as error codes when an error occurs. Such errors can be mistakes in the authentication, trying to create a member with an email that already exists, mandatory fields missing, or make more invitations that your subscription plan allows.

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
    "/members/invite": {
      "post": {
        "summary": "/members/invite",
        "description": "Invites a member. Required scope: `w_members`. Accessible with all token types.",
        "operationId": "members-invite",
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
                  "email",
                  "roles"
                ],
                "properties": {
                  "email": {
                    "type": "string",
                    "description": "The email of the new member"
                  },
                  "roles": {
                    "type": "array",
                    "description": "The member's roles in an array. Possible values are `ats.admin`, `ats.simple`, `ats.reviewer`, `hris.admin`, `hris.employee`, `hris.limited`, `workable.superadmin` plus any permission sets assigned to the member. ",
                    "items": {
                      "type": "string"
                    }
                  },
                  "member_id": {
                    "type": "string",
                    "description": "Mandatory in case of using an account-wide access token. This identifier specifies the member who is sending this invitation"
                  },
                  "collaboration_rules": {
                    "type": "array",
                    "description": "The member's collaboration rules",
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
                    "email": "john.doe@workable.com",
                    "member_id": "3dae63e5",
                    "role": "admin"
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
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"id\": \"196b\",\n    \"email\": \"john.doe@workable.com\",\n    \"role\": \"admin\",\n    \"hris_role\": \"hris_no_access\",\n    \"collaboration_rules\": []\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "196b"
                    },
                    "email": {
                      "type": "string",
                      "example": "john.doe@workable.com"
                    },
                    "roles": {
                      "type": "array",
                      "items": {
                        "type": "string"
                      }
                    },
                    "collaboration_rules": {
                      "type": "array"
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
          "422": {
            "description": "422",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"email\": \"john.doe@workable.com\",\n    \"collaboration_rules\": null,\n    \"errors\": {\n        \"role\": [\n            \"can't be blank\",\n            \"is not included in the list\"\n        ]\n    }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "email": {
                      "type": "string",
                      "example": "john.doe@workable.com"
                    },
                    "collaboration_rules": {},
                    "errors": {
                      "type": "object",
                      "properties": {
                        "role": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "can't be blank"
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