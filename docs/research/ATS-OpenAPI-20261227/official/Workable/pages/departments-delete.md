---
updatedAt: 2025-06-10T22:14:49.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /departments/:id

Deletes a department. Required scope: `w_departments`. Accessible with all token types.

## Results

Calling the `DELETE /departments/:id` endpoint will delete the given department. If the `force` param is not present or different than value `DELETE` then first will make a check to see if there are any affected resources with this department and then will return a `409 Conflict` error with the according affected resources if any found. When passed value `DELETE` then will bypass those affected resources and will proceed to the deletion anyway. In successful deletion the the response will be a `204 No Content`.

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
    "/departments/{id}": {
      "delete": {
        "summary": "/departments/:id",
        "description": "Deletes a department. Required scope: `w_departments`. Accessible with all token types.",
        "operationId": "departments-delete",
        "parameters": [
          {
            "name": "subdomain",
            "in": "path",
            "description": "The account subdomain",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "id",
            "in": "path",
            "description": "The department id that you want to delete",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "force",
            "in": "query",
            "description": "If not present or different than value DELETE then first will make a check to see if there are any affected resources with this department and then will return error with the affected resources, if any were found. When passed value DELETE then will bypass those affected resources and will proceed to the deletion anyway",
            "schema": {
              "type": "string"
            }
          }
        ],
        "responses": {
          "204": {
            "description": "204",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": ""
                  }
                }
              }
            }
          },
          "401": {
            "description": "401",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": ""
                  }
                }
              }
            }
          },
          "403": {
            "description": "403",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": ""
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
                    "value": ""
                  }
                }
              }
            }
          },
          "409": {
            "description": "409",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"affected_resources\": [\n    \"collaboration_rules\"\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "affected_resources": {
                      "type": "array",
                      "items": {
                        "type": "string",
                        "example": "collaboration_rules"
                      }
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