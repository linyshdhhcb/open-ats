---
updatedAt: 2025-06-10T22:46:59.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /employees/:id

Updates an existing employee. Required scope: `w_employees`.

> 🚧 This particular endpoint uses `w_employees` scope, which can be enabled through the Integrations section found within the Settings menu.

## Body

An example body for updating the values for an already created employee follows:

```Text JSON
{
    "member_id": "79ab3f",
    "employee": {
        "firstname": "Zinedina",
        "tax_identification_number_group": {
            "tax_identification_number_number": "IX444301",
            "tax_identification_number_issue_date": "1992-05-05T00:00:00.000Z",
            "tax_identification_number_file": {
                "url": "https://www.cheggindia.com/wp-content/uploads/2023/06/Tax-Identification-Number-India_-How-to-Apply-for-a-TIN-Online.png",
                "name": "tax_identification"
            }
        },
        "1195b": [
            {
                "value": {
                    "1195c": "7f63",
                    "1195d": "Manually created contact field value"
                }
            }
        ]
    }
}
```

The above example contains 3 different updates.

One for the `firstname` which is a simple text field that is straightforward.

The second is for a single-value composite field named `tax_identification_number_group`. It is important to note here that even if the `tax_identification_number_number` and  `tax_identification_number_issue_date` where already set in the profile, we should send them again with the changed value which in this case is the `tax_identification_number_file`.

This example shows how one can upload a document sending it as an object with keys `url` a signed url that contains the file and `name` for the name of the file.

The third update refers to the custom field with id `1195b`.

As we have seen in the [/employee\_fields](https://workable.readme.io/reference/employee_fields)response for the specific account, the structure for the custom field with id `1195b` is the following:

```json
{
  "id": "1195b",
  "account_id": "3da58cc2",
  "label": "Custom contact field",
  "hint": null,
  "type": "composite",
  "editable_by": "admin",
  "approvable_by": "admin",
  "viewable_by": "employee",
  "subfields": [
    {
      "id": "1195c",
      "account_id": "3da58cc2",
      "label": "Custom contact field dropdown",
      "hint": "Hint for custom contact field dropdown",
      "type": "dropdown",
      "position": 0,
      "choices": [
        {
          "id": "7f62",
          "employee_field_id": 70794,
          "account_id": "3da58cc2",
          "label": "Custom choice 1",
          "position": 0,
          "can_edit_mapping": true
        },
        {
          "id": "7f63",
          "employee_field_id": 70794,
          "account_id": "3da58cc2",
          "label": "Custom choice 2",
          "position": 1,
          "can_edit_mapping": true
        },
        {
          "id": "7f64",
          "employee_field_id": 70794,
          "account_id": "3da58cc2",
          "label": "Custom choice 3",
          "position": 2,
          "can_edit_mapping": true
        }
      ]
    },
    {
      "id": "1195d",
      "account_id": "3da58cc2",
      "label": "Custom contact field",
      "hint": "Hint for custom contact field",
      "type": "text",
      "position": 1
    }
  ],
  "keep_history": false,
  "is_multiple": true
}
```

This is a multi-value (`is_multiple` is true) composite field with id `1195b` and it is comprised of two different subfields, the one with id: `1195c` and the one with id: `1195d`.

The first subfield is a drop down field, with 3 different values available (`7f62`, `7f63`, `7f64`). The second subfield is a text type field.

In the above example, the array denotes the multi value nature of the field. The subfield with id `1195c` which is a dropdown field has the value `7f63` which is the second option. The value of subfield with id `1195d` which is a text field has the value `Manually created contact field value`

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
    "/employees/{id}": {
      "patch": {
        "summary": "/employees/:id",
        "description": "Updates an existing employee. Required scope: `w_employees`.",
        "operationId": "update-employee",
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
            "description": "The employee id",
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
                "properties": {
                  "member_id": {
                    "type": "string",
                    "description": "Optional value, this can be retrieved by GET /members endpoint"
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
                    "value": "{\n    \"id\": \"375b\",\n    \"firstname\": \"Zinedina\",\n    \"lastname\": \"Doe\",\n    \"email\": \"zinedin_doe@gmail.com\",\n    \"start_date\": \"2021-10-08T00:00:00.000Z\",\n    \"state\": \"published\",\n    \"employee_number\": \"80\",\n    \"avatar\": \"\",\n    \"phone\": \"+18579909723\",\n    \"job_title\": \"Account Manager \",\n    \"manager_id\": \"2fce\",\n    \"department_id\": \"3ff4d641\",\n    \"template_id\": null,\n    \"division_id\": null,\n    \"candidate_id\": null,\n    \"roles\": null,\n    \"legal_entity_id\": \"e697173f-5853-48c0-8eb4-b9c67ca11a93\",\n    \"work_schedule_id\": \"5c6\",\n    \"work_email\": \"zinedin_doe@sampleemployee.com\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "375b"
                    },
                    "firstname": {
                      "type": "string",
                      "example": "Zinedina"
                    },
                    "lastname": {
                      "type": "string",
                      "example": "Doe"
                    },
                    "email": {
                      "type": "string",
                      "example": "zinedin_doe@gmail.com"
                    },
                    "start_date": {
                      "type": "string",
                      "example": "2021-10-08T00:00:00.000Z"
                    },
                    "state": {
                      "type": "string",
                      "example": "published"
                    },
                    "employee_number": {
                      "type": "string",
                      "example": "80"
                    },
                    "avatar": {
                      "type": "string",
                      "example": ""
                    },
                    "phone": {
                      "type": "string",
                      "example": "+18579909723"
                    },
                    "job_title": {
                      "type": "string",
                      "example": "Account Manager "
                    },
                    "manager_id": {
                      "type": "string",
                      "example": "2fce"
                    },
                    "department_id": {
                      "type": "string",
                      "example": "3ff4d641"
                    },
                    "template_id": {},
                    "division_id": {},
                    "candidate_id": {},
                    "roles": {},
                    "legal_entity_id": {
                      "type": "string",
                      "example": "e697173f-5853-48c0-8eb4-b9c67ca11a93"
                    },
                    "work_schedule_id": {
                      "type": "string",
                      "example": "5c6"
                    },
                    "work_email": {
                      "type": "string",
                      "example": "zinedin_doe@sampleemployee.com"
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