---
updatedAt: 2025-06-09T23:12:29.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# /custom_fields/candidates/:id/fields

Allows to add profile fields to a candidate with provided ID.

## Profile fields types

Specify the input type of profile field you want to add to the candidate profile in the *kind* field. Below you can find example payloads for different profile fields types:

```json Single-line text
{
    "field": {
        "name": "Example single-line field",
        "values": [
            {
                "text": "Example value"
            }
        ],
        "kind": "single_line"
    }
}
```
```json Multiple-line text
{
    "field": {
        "name": "Example multi-line field",
        "values": [
            {
                "text": "Example value 1"
            },
            {
                "text": "Example value 2"
            }
        ],
        "kind": "multi_line"
    }
}
```
```json Yes/No
{
    "field": {
        "name": "Example Yes/No field",
        "values": [
            {
                "flag": true
            }
        ],
        "kind": "boolean"
    }
}
```
```json Address
{
    "field": {
        "values": [
            {
                "text": "Keizersgracht 313, 1016 EE Amsterdam, Netherlands"
            }
        ],
        "kind": "address"
    }
}
```
```json Gender
{
    "field": {
        "values": [
            {
                "value": "female"
            }
        ],
        "kind": "gender"
    }
}
```
```json Number
{
  "field": {
    "name": "Example number field",
    "values": [
      {
        "number": "12345"
      }
    ],
    "kind": "number"
  }
}
```

```json Nationality
{
    "field": {
        "values": [
            {
                "country_code": "NL"
            }
        ],
        "kind": "nationality"
    }
}
```
```json Language skills
{
    "field": {
        "values": [
            {
                "language_code": "en",
                "level": "advanced"
            },
            {
                "language_code": "nl",
                "level": "native"
            }
        ],
        "kind": "language_skill"
    }
}
```
```json Skills
{
    "field": {
        "values": [
            {
                "text": "SQL"
            },
            {
                "text": "HTML"
            },
            {
                "text": "CSS"
            }
        ],
        "kind": "skills"
    }
}
```
```json Salary
{
  "field": {
    "fixed": true,
    "id": null,
    "kind": "salary",
    "name": "Example salary field",
    "origin": "manual",
    "values": [
      {
        "amount": "5000",
        "currency": "EUR"
      }
    ],
    "visible": true
  }
}
```
```json Date of birth
{
    "field": {
        "values": [
            {
                "date": "1990-01-01"
            }
        ],
        "kind": "date_of_birth"
    }
}
```
```json Date
{
  "field": {
    "name": "Example date field",
    "values": [
      {
        "date": "YYYY-MM-DD"
      }
    ],
    "kind": "date"
  }
}
```
```json Experience
{
  "field": {
    "kind": "experience",
    "values": [
      {
        "title": "Experience title",
        "company": "Company name ",
        "location": "Location",
        "description": "Description",
        "startDate": "YYYY-MM-DD",
        "endDate": "YYYY-MM-DD"
      }
    ]
  }
}
```
```json Education
{
  "field": {
    "kind": "education",
    "values": [
      {
        "school": "School name",
        "degree": "Degree name",
        "description": "Description",
        "major": "Course type",
        "startDate": "YYYY-MM-DD",
        "endDate": "YYYY-MM-DD"
      }
    ]
  }
}
```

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
    "/c/{company_id}/custom_fields/candidates/{id}/fields": {
      "post": {
        "summary": "/custom_fields/candidates/:id/fields",
        "description": "Allows to add profile fields to a candidate with provided ID.",
        "operationId": "custom_fieldscandidatesidfields-post",
        "parameters": [
          {
            "name": "company_id",
            "in": "path",
            "description": "Company ID",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "id",
            "in": "path",
            "description": "Candidate ID",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "Content-Type",
            "in": "header",
            "schema": {
              "type": "string",
              "default": "application/json"
            }
          }
        ],
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "properties": {
                  "field": {
                    "properties": {
                      "name": {
                        "type": "string",
                        "description": "Profile field name"
                      },
                      "values": {
                        "type": "array",
                        "description": "Profile field values",
                        "items": {
                          "properties": {
                            "text": {
                              "type": "string"
                            },
                            "flag": {
                              "type": "string"
                            },
                            "value": {
                              "type": "string"
                            },
                            "date": {
                              "type": "string"
                            },
                            "country_code": {
                              "type": "string"
                            },
                            "language_code": {
                              "type": "string"
                            },
                            "level": {
                              "type": "string"
                            }
                          },
                          "type": "object"
                        }
                      },
                      "kind": {
                        "type": "string",
                        "description": "Input type. Possible values: single_line, multi_line, boolean, address, gender, date_of_birth, nationality, language_skill, skills"
                      }
                    },
                    "required": [],
                    "type": "object"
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
                    "value": "{\n    \"field\": {\n        \"fixed\": null,\n        \"id\": 50282189,\n        \"kind\": \"single_line\",\n        \"name\": \"Example field name\",\n        \"origin\": \"manual\",\n        \"values\": [\n            {\n                \"text\": \"Example value\"\n            }\n        ],\n        \"visibility\": {\n            \"admin_ids\": [],\n            \"level\": \"public\",\n            \"role_ids\": []\n        },\n        \"visible\": true\n    }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "field": {
                      "type": "object",
                      "properties": {
                        "fixed": {},
                        "id": {
                          "type": "integer",
                          "example": 50282189,
                          "default": 0
                        },
                        "kind": {
                          "type": "string",
                          "example": "single_line"
                        },
                        "name": {
                          "type": "string",
                          "example": "Example field name"
                        },
                        "origin": {
                          "type": "string",
                          "example": "manual"
                        },
                        "values": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "text": {
                                "type": "string",
                                "example": "Example value"
                              }
                            }
                          }
                        },
                        "visibility": {
                          "type": "object",
                          "properties": {
                            "admin_ids": {
                              "type": "array"
                            },
                            "level": {
                              "type": "string",
                              "example": "public"
                            },
                            "role_ids": {
                              "type": "array"
                            }
                          }
                        },
                        "visible": {
                          "type": "boolean",
                          "example": true,
                          "default": true
                        }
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
                    "value": "{\n    \"error\": [\n        \"Kind can't be blank\"\n    ],\n    \"error_fields\": {\n        \"kind\": [\n            \"can't be blank\"\n        ]\n    }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "array",
                      "items": {
                        "type": "string",
                        "example": "Kind can't be blank"
                      }
                    },
                    "error_fields": {
                      "type": "object",
                      "properties": {
                        "kind": {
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
        "deprecated": false,
        "x-readme": {
          "code-samples": [
            {
              "language": "curl",
              "code": "curl -X POST 'https://api.recruitee.com/c/{company_id}/custom_fields/candidates/{id}/fields' \\\n-H 'Authorization: Bearer {token}' \\\n-H 'Content-Type: application/json' \\\n-d '{\n    \"field\": {\n        \"name\": \"Example field name\",\n        \"values\": [\n            {\n                \"text\": \"Example value\"\n            }\n        ],\n        \"kind\": \"single_line\"\n    }\n}'"
            }
          ],
          "samples-languages": [
            "curl"
          ]
        }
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