---
updatedAt: 2025-06-10T22:46:58.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /employees

Creates an employee for your account. Required scope: `w_employees`.

> 🚧 This particular endpoint uses `w_employees` scope, which can be enabled through the Integrations section found within the Settings menu.

## Body

An example body for the POST endpoint follows:

```json JSON
{  
    "member_id": "9ab4b",
    "state": "draft",
    "employee":
    {
        "firstname": "Zinedin",
        "lastname": "Doe",
        "preferred_name": "Zizu",
        "country": "GB",
        "address":
        {
            "locationString": "Kifisias 95, Athens, Greece"
        },
        "gender": "gender_male",
        "birthdate": "1987-09-23T00:00:00.000Z",
        "marital_status_group":
        {
            "marital_status": "marital_status_married"
        },
        "phone_group":
        [
            {
                "value":
                {
                    "phone_type": "phone_type_mobile",
                    "phone": "+18579909723"
                }
            }
        ],
        "work_email": "zinedin_doe@sampleemployee.com",
        "personal_email":
        [
            {
                "value": "zinedin_doe@gmail.com"
            }
        ],
        "chat_group":
        [
            {
                "value":
                {
                    "chat_type": "chat_type_slack",
                    "chat_username": "zizu"
                }
            },
            {
                "value":
                {
                    "chat_type": "chat_type_google_meet",
                    "chat_username": "zizu"
                }
            }
        ],
        "social_group":
        [
            {
                "value":
                {
                    "social_type": "social_type_facebook",
                    "social_url": "https://facebook.com/im/zizu"
                }
            }
        ],
        "job_title": "Account Manager ",
        "hire_date": "2021-10-01T00:00:00.000Z",
        "start_date": "2021-10-08T00:00:00.000Z",
        "legal_entity": "e697173f-5853-48c0-8eb4-b9c67ca11a93",
        "department": "3ff4d641",
        "reports_to": "2fce",
        "employment_group":
        [
            {
                "value":
                {
                    "employment_effective_date": "2021-10-08T00:00:00.000Z",
                    "employment_status": "employement_type_full_time"
                }
            }
        ],
        "work_schedule": "5c6",
        "salary_group":
        [
            {
                "value":
                {
                    "salary_effective_date": "2021-10-08T00:00:00.000Z",
                    "salary_pay_type": "salary_pay_type_salary",
                    "salary_pay_rate":
                    {
                        "amount": 90000,
                        "currency": "USD",
                        "frequency": "year"
                    },
                    "salary_pay_schedule": "salary_pay_schedule_every_15_days",
                    "salary_overtime_status": "salary_overtime_status_exempt",
                    "salary_justification": "salary_justification_new_hire"
                }
            }
        ],
        "bank_details_group":
        {
            "bank_details_bank_name": "Sterling",
            "bank_details_iban": "STR123456789",
            "bank_details_account_number": "234434"
        },
        "social_security_number_group":
        {
            "social_security_number_number": "XI5542",
            "social_security_number_issue_date": "1992-05-05T00:00:00.000Z"
        },
        "national_identification_number_group":
        {
            "national_identification_number_number": "XI5542",
            "national_identification_number_issue_date": "1992-05-05T00:00:00.000Z"
        },
        "social_insurance_number_group":
        [
            {
                "value":
                {
                    "social_insurance_number_number": "XI5543",
                    "social_insurance_number_issue_date": "1992-05-05T00:00:00.000Z"
                }
            }
        ],
        "tax_identification_number_group":
        {
            "tax_identification_number_number": "IX444301",
            "tax_identification_number_issue_date": "1992-05-05T00:00:00.000Z"
        },
        "nationality": "GB",
        "citizenship":
        [
            {
                "value": "GB"
            }
        ],
        "passport_group":
        [
            {
                "value":
                {
                    "passport_country": "GB",
                    "passport_number": "XIPAS12345",
                    "passport_issue_date": "2005-05-05T00:00:00.000Z",
                    "passport_expiration_date": "2024-05-05T00:00:00.000Z"
                }
            }
        ],
        "education_group":
        [
            {
                "value":
                {
                    "education_start_date": "2004-09-01T00:00:00.000Z",
                    "education_end_date": "2005-09-01T00:00:00.000Z",
                    "education_degree": "MSc",
                    "education_field_of_study": "Marketing",
                    "education_school": "UMIST"
                }
            }
        ],
        "work_experience_group":
        [
            {
                "value":
                {
                    "work_experience_start_date": "2008-05-01T00:00:00.000Z",
                    "work_experience_end_date": "2019-05-01T00:00:00.000Z",
                    "work_experience_job_title": "Marketing Associate",
                    "work_experience_company": "Tesco"
                }
            }
        ],
        "skills":
        [
            {
                "value": "MS Office"
            }
        ],
        "language":
        [
            {
                "value": "Hebrew"
            }
        ],
        "contact_group":
        [
            {
                "value":
                {
                    "contact_name": "Svetlana Doe",
                    "contact_relationship": "contact_relationship_type_mother",
                    "contact_phone": "+1123456789",
                    "contact_email": "sve@samplemail.com",
                    "contact_country": "GB"
                }
            }
        ]
    }
}
```

The request body for creating a new employee has the following fields:

| key      | type       | description                                                                                                                                                                                                                                                                                                    |
| :------- | :--------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| state    | `string`   | The state of the employee. Available values should be `draft` or `published`. If the employee is already published (has finished the onboarding process) then this value should be `published`. If there is the need to create an employee and then start the onboarding process, the state should be `draft`. |
| employee | `employee` | Employee keys and values are described in the [/employees/:id](https://workable.readme.io/reference/employeesid) section.                                                                                                                                                                                                                       |

For custom field example please refer to the [/employees/:id](https://workable.readme.io/reference/update-employee) PATCH endpoint.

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
    "/employees": {
      "post": {
        "summary": "/employees",
        "description": "Creates an employee for your account. Required scope: `w_employees`.",
        "operationId": "create-employee",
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
                    "value": "{\n    \"id\": \"375b\",\n    \"firstname\": \"Zinedin\",\n    \"lastname\": \"Doe\",\n    \"email\": \"zinedin_doe@gmail.com\",\n    \"start_date\": \"2021-10-08T00:00:00.000Z\",\n    \"state\": \"draft\",\n    \"employee_number\": \"80\",\n    \"avatar\": null,\n    \"phone\": \"+18579909723\",\n    \"job_title\": \"Account Manager \",\n    \"manager_id\": \"2fce\",\n    \"department_id\": \"3ff4d641\",\n    \"template_id\": null,\n    \"division_id\": null,\n    \"candidate_id\": null,\n    \"roles\": null,\n    \"legal_entity_id\": \"e697173f-5853-48c0-8eb4-b9c67ca11a93\",\n    \"work_schedule_id\": \"5c6\",\n    \"work_email\": \"zinedin_doe@sampleemployee.com\",\n    \"address\": null\n}"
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
                      "example": "Zinedin"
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
                      "example": "draft"
                    },
                    "employee_number": {
                      "type": "string",
                      "example": "80"
                    },
                    "avatar": {},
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
                    },
                    "address": {}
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