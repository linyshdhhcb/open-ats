---
updatedAt: 2026-05-08T12:23:57.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /employees/:id/documents

Returns a collection of the uploaded and signed documents for a specific employee. Required scope: `r_employees`. Accessible with user level tokens and account level tokens that provide the member_id query param.

> 🚧 This particular endpoint uses `r_employees` scope, which can be enabled through the Integrations section found within the Settings menu. Account level tokens need `member_id` to work.

## Results

Calling the `/employees/:id/documents` endpoint will return a collection of documents associated with an employee. An example of the response follows:

```json
{
    "total_count": 2,
    "employee_documents": [
        {
            "id": "dde",
            "filename": "Employee Handbook.pdf",
            "filepath": "https://officedroid-hris.s3.amazonaws.com/uploads/1034258416/employee-documents/10986/10ee844d-61c3-4a07-b557-9e06f3c4f0dc",
            "filesize": 60048,
	          "created_by": "John Doe",
          	"created_at": "2025-01-06T09:01:01.000Z",
						"updated_at": "2025-02-06T09:01:01.000Z"


        },
        {
            "id": "ddd",
            "filename": "Offer Letter.pdf",
            "filepath": "https://officedroid-hris.s3.amazonaws.com/uploads/1034258416/employee-documents/10986/ec6c9d6e-1835-4f47-b8b4-faae0142f26b",
            "filesize": 44009,
         		"created_by": "John Doe",
          	"created_at": "2025-01-06T09:01:01.000Z",
						"updated_at": "2025-02-06T09:01:01.000Z"

        }
    ]
}
```

Each `employee_document` will have the following keys:

| key         | type      | description                                                                                                                                                       |
| :---------- | :-------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id          | `string`  | Unique identifier for the document                                                                                                                                |
| filename    | `string`  | Name of the file/document                                                                                                                                         |
| filepath    | `string`  | Complete URL where the file/document is hosted or stored. This is a signed AWS URL, with a  TTL of 1 hour and can be used to download the respective file locally |
| filesize    | `integer` | Size of the file in bytes                                                                                                                                         |
| created\_by | `string`  | Name of the individual who uploaded or created the document                                                                                                       |
| created\_at | `string`  | Timestamp of employee document creation                                                                                                                           |
| updated\_at | `string`  | Timestamp of employee document update                                                                                                                             |

## Document types

The optional `type` query parameter selects which class of document is returned:

| type                                  | description                         |
| :------------------------------------ | :---------------------------------- |
| `simple_employee_document` (default)  | Uploaded employee documents         |
| `signature_request_employee_document` | Signature request documents         |
| `timeoff_attachment`                  | Files attached to time off requests |
| `i_9_form_document`                   | Completed I-9 form documents        |

### I-9 form documents

`type=i_9_form_document` returns completed I-9 form documents and is only accessible to:

* the employee who owns the document, or
* a member with the `SignaturesView` permission.

Other callers receive `403 Forbidden`.

The response payload for I-9 documents only includes `filename`, `filepath`, and `filesize`:

```json
{
    "total_count": 1,
    "employee_documents": [
        {
            "filename": "I-9-form.pdf",
            "filepath": "https://officedroid-hris.s3.amazonaws.com/uploads/1034258416/employee-documents/10986/i-9-form.pdf",
            "filesize": 512
        }
    ]
}
```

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
    "/employees/{id}/documents": {
      "get": {
        "summary": "/employees/:id/documents",
        "description": "Returns a collection of the uploaded documents for a specific employee. Required scope: `r_employees`. Accessible with user level tokens and account level tokens that provide the member_id query param.\n\nUse the `type` query parameter to select which class of documents to return. `type=i_9_form_document` is only accessible to the employee who owns the document or a member with the `SignaturesView` permission; other callers receive `403 Forbidden`.",
        "operationId": "employeesiddocuments",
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
            "name": "member_id",
            "in": "query",
            "description": "Optional member id for user tokens. Required for account tokens. Members endpoint GET /members",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "id",
            "in": "path",
            "description": "The employee id",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "type",
            "in": "query",
            "schema": {
              "type": "string",
              "enum": [
                "simple_employee_document",
                "signature_request_employee_document",
                "timeoff_attachment",
                "i_9_form_document"
              ],
              "default": "simple_employee_document"
            }
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Limits the number of the returned results",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 10
            }
          },
          {
            "name": "offset",
            "in": "query",
            "description": "Skips the first n entries. Using limit and offset one can navigate through the entire employee database",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 0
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
                    "value": {
                      "total_count": 2,
                      "employee_documents": [
                        {
                          "id": "dde",
                          "filename": "Employee Handbook.pdf",
                          "filepath": "https://officedroid-hris.s3.amazonaws.com/uploads/1034258416/employee-documents/10986/10ee844d-61c3-4a07-b557-9e06f3c4f0dc",
                          "filesize": 60048,
                          "created_by": "John Doe",
                          "created_at": "2025-01-06T09:01:01.000Z",
                          "updated_at": "2025-02-06T09:01:01.000Z"
                        },
                        {
                          "id": "ddd",
                          "filename": "Offer Letter.pdf",
                          "filepath": "https://officedroid-hris.s3.amazonaws.com/uploads/1034258416/employee-documents/10986/ec6c9d6e-1835-4f47-b8b4-faae0142f26b",
                          "filesize": 44009,
                          "created_by": "John Doe",
                          "created_at": "2025-01-06T09:01:01.000Z",
                          "updated_at": "2025-02-06T09:01:01.000Z"
                        }
                      ]
                    }
                  },
                  "I-9 documents": {
                    "value": {
                      "total_count": 1,
                      "employee_documents": [
                        {
                          "filename": "I-9-form.pdf",
                          "filepath": "https://officedroid-hris.s3.amazonaws.com/uploads/1034258416/employee-documents/10986/i-9-form.pdf",
                          "filesize": 512
                        }
                      ]
                    }
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "total_count": {
                      "type": "integer",
                      "example": 2,
                      "default": 0
                    },
                    "employee_documents": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "dde"
                          },
                          "filename": {
                            "type": "string",
                            "example": "Employee Handbook.pdf"
                          },
                          "filepath": {
                            "type": "string",
                            "example": "https://officedroid-hris.s3.amazonaws.com/uploads/1034258416/employee-documents/10986/10ee844d-61c3-4a07-b557-9e06f3c4f0dc"
                          },
                          "filesize": {
                            "type": "integer",
                            "example": 60048,
                            "default": 0
                          },
                          "created_by": {
                            "type": "string",
                            "example": "John Doe"
                          }
                        }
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