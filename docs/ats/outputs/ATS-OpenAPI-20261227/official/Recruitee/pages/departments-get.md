---
updatedAt: 2025-06-09T23:12:28.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# /departments

Show company departments.

## Selected fields in response

<Table align={["left","left"]}>
  <thead>
    <tr>
      <th style={{ textAlign: "left" }}>
        Field name
      </th>

      <th style={{ textAlign: "left" }}>
        Description
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td style={{ textAlign: "left" }}>
        **offers\_count**
      </td>

      <td style={{ textAlign: "left" }}>
        Number of offers that are assigned to the department
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        **status**
      </td>

      <td style={{ textAlign: "left" }}>
        Status of the job. Is "created" only in POST response, in other requests it's always null.
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        **name**
      </td>

      <td style={{ textAlign: "left" }}>
        Department name
      </td>
    </tr>
  </tbody>
</Table>

# OpenAPI definition

```json
{
  "openapi": "3.1.0",
  "info": {
    "title": "ats-api",
    "version": "1.0"
  },
  "servers": [
    {
      "url": "https://api.recruitee.com"
    }
  ],
  "components": {
    "securitySchemes": {
      "sec0": {
        "type": "oauth2",
        "flows": {}
      }
    }
  },
  "security": [
    {
      "sec0": []
    }
  ],
  "paths": {
    "/c/{company_id}/departments": {
      "get": {
        "summary": "/departments",
        "description": "Show company departments.",
        "operationId": "departments-get",
        "parameters": [
          {
            "name": "company_id",
            "in": "path",
            "description": "Company ID. A company subdomain can also be used.",
            "schema": {
              "type": "integer",
              "format": "int32"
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
                  "OK": {
                    "value": "{\n    \"departments\": [\n        {\n            \"grouped_translations\": {\n                \"en\": {\n                    \"name\": \"Marketing\"\n                }\n            },\n            \"id\": 95726,\n            \"name\": \"Marketing\",\n            \"offers_count\": 0,\n            \"status\": null\n        },\n        {\n            \"grouped_translations\": {\n                \"en\": {\n                    \"name\": \"Product\"\n                }\n            },\n            \"id\": 95727,\n            \"name\": \"Product\",\n            \"offers_count\": 2,\n            \"status\": null\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "departments": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "grouped_translations": {
                            "type": "object",
                            "properties": {
                              "en": {
                                "type": "object",
                                "properties": {
                                  "name": {
                                    "type": "string",
                                    "example": "Marketing"
                                  }
                                }
                              }
                            }
                          },
                          "id": {
                            "type": "integer",
                            "example": 95726,
                            "default": 0
                          },
                          "name": {
                            "type": "string",
                            "example": "Marketing"
                          },
                          "offers_count": {
                            "type": "integer",
                            "example": 0,
                            "default": 0
                          },
                          "status": {}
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
                    "value": "{\n    \"error\": \"Resource access requires authentication!\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Resource access requires authentication!"
                    }
                  }
                }
              }
            }
          },
          "404": {
            "description": "404",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"error\": [\n        \"Page not found\"\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "array",
                      "items": {
                        "type": "string",
                        "example": "Page not found"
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