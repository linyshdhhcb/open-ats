---
updatedAt: 2026-12-23T10:57:15.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /employees/:id

Returns all relevant information for a specific employee. Required scope: `r_employees`. Accessible with user access tokens and with account level tokens that provide member_id query param.

> 🚧 This particular endpoint uses `r_employees` scope, which can be enabled through the Integrations section found within the Settings menu. Account level tokens need `member_id` to work.

## Results

Calling the `/employees/:id` endpoint will return an instance of an employee. This structure provides a detailed overview of the employee's profile, covering various aspects of their professional details, personal details, and other related attributes. An example of the response follows:

```json
{
    "id": "2fbc",
    "firstname": "Rex",
    "lastname": "Abernathy",
    "preferred_name": "Rex",
    "employee_number": "5",
    "status": "status_active",
    "country": {
        "display": "United Kingdom of Great Britain and Northern Ireland",
        "value": "GB"
    },
    "address": {
        "id": "EiVMb25kb24gUm9hZCwgSGlnaGZpZWxkLCBTaGVmZmllbGQsIFVLIi4qLAoUChIJIdmY0omCeUgRIY6G2ETqMl0SFAoSCaX6k4JignlIEeIrQ_I8jUrB",
        "city": "Sheffield",
        "bounds": {
            "northeast": "53.36983958029149,-1.474926019708498",
            "southwest": "53.36714161970849,-1.477623980291502"
        },
        "coords": "53.36849059999999, -1.476275",
        "status": "PARTIAL_SUCCESS",
        "country": "United Kingdom",
        "zip_code": "S2",
        "state_code": "England",
        "subregion": "England",
        "street_name": "London Road",
        "country_code": "GB",
        "street_number": "",
        "location_string": "London Road, Highfield, Sheffield, UK"
    },
    "gender": "gender_male",
    "birthdate": "1987-09-23T00:00:00.000Z",
    "marital_status_group": {
        "marital_status": "marital_status_married"
    },
    "phone_group": [
        {
            "row_id": "22b5e",
            "is_primary": true,
            "value": {
                "phone_type": "phone_type_mobile",
                "phone": "+18579909723"
            }
        }
    ],
    "work_email": "rex_abernathy@sampleemployee.com",
    "personal_email": [
        {
            "row_id": "2432e",
            "is_primary": true,
            "value": "rex_abernathy@gmail.com"
        }
    ],
    "chat_group": [
        {
            "row_id": "2431e",
            "is_primary": true,
            "value": {
                "chat_type": "chat_type_slack",
                "chat_username": "rex"
            }
        },
        {
            "row_id": "2431f",
            "is_primary": false,
            "value": {
                "chat_type": "chat_type_google_meet",
                "chat_username": "rex"
            }
        }
    ],
    "social_group": [
        {
            "row_id": "24320",
            "is_primary": true,
            "value": {
                "social_type": "social_type_facebook",
                "social_url": "https://facebook.com/im/rex"
            }
        }
    ],
    "job_title": "Account Manager ",
    "hire_date": "2021-10-01T00:00:00.000Z",
    "start_date": "2021-10-08T00:00:00.000Z",
    "legal_entity": "e697173f-5853-48c0-8eb4-b9c67ca11a93",
    "department": "3ff4d641",
    "department_hierarchy": [
        {
            "id": "a1b2c3d4",
            "name": "Engineering",
            "level": 1
        },
        {
            "id": "e5f6a7b8",
            "name": "Product Engineering",
            "level": 2
        },
        {
            "id": "3ff4d641",
            "name": "Squad A",
            "level": 3
        }
    ],
    "reports_to": "2fce",
    "direct_reports": [],
    "employment_group": [
        {
            "row_id": "22b5f",
            "is_primary": true,
            "value": {
                "employment_effective_date": "2021-10-08T00:00:00.000Z",
                "employment_status": "employement_type_full_time"
            }
        }
    ],
    "work_schedule": "5c6",
    "salary_group": [
        {
            "row_id": "22b60",
            "is_primary": true,
            "value": {
                "salary_effective_date": "2021-10-08T00:00:00.000Z",
                "salary_pay_type": "salary_pay_type_salary",
                "salary_pay_rate": {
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
    "bank_details_group": {
        "bank_details_bank_name": "Sterling",
        "bank_details_iban": "STR123456789",
        "bank_details_account_number": "234434"
    },
    "social_security_number_group": {
        "social_security_number_number": "XI5542",
        "social_security_number_issue_date": "1992-05-05T00:00:00.000Z"
    },
    "national_identification_number_group": {
        "national_identification_number_number": "XI5542",
        "national_identification_number_issue_date": "1992-05-05T00:00:00.000Z"
    },
    "social_insurance_number_group": [
        {
            "row_id": "24324",
            "is_primary": true,
            "value": {
                "social_insurance_number_number": "XI5543",
                "social_insurance_number_issue_date": "1992-05-05T00:00:00.000Z"
            }
        }
    ],
    "tax_identification_number_group": {
        "tax_identification_number_number": "IX444301",
        "tax_identification_number_issue_date": "1992-05-05T00:00:00.000Z"
    },
    "nationality": {
        "display": "United Kingdom of Great Britain and Northern Ireland",
        "value": "GB"
    },
    "citizenship": [
        {
            "row_id": "24327",
            "is_primary": true,
            "value": {
                "display": "United Kingdom of Great Britain and Northern Ireland",
                "value": "GB"
            }
        }
    ],
    "passport_group": [
        {
            "row_id": "24328",
            "is_primary": true,
            "value": {
                "passport_country": {
                    "display": "United Kingdom of Great Britain and Northern Ireland",
                    "value": "GB"
                },
                "passport_number": "XIPAS12345",
                "passport_issue_date": "2005-05-05T00:00:00.000Z",
                "passport_expiration_date": "2024-05-05T00:00:00.000Z"
            }
        }
    ],
    "visa_group": [],
    "education_group": [
        {
            "row_id": "24329",
            "is_primary": true,
            "value": {
                "education_start_date": "2004-09-01T00:00:00.000Z",
                "education_end_date": "2005-09-01T00:00:00.000Z",
                "education_degree": "MSc",
                "education_field_of_study": "Marketing",
                "education_school": "UMIST"
            }
        }
    ],
    "work_experience_group": [
        {
            "row_id": "2432a",
            "is_primary": true,
            "value": {
                "work_experience_start_date": "2008-05-01T00:00:00.000Z",
                "work_experience_end_date": "2019-05-01T00:00:00.000Z",
                "work_experience_job_title": "Marketing Associate",
                "work_experience_company": "Tesco"
            }
        }
    ],
    "skills": [
        {
            "row_id": "2432b",
            "is_primary": true,
            "value": "MS Office"
        }
    ],
    "language": [
        {
            "row_id": "2432c",
            "is_primary": true,
            "value": "Hebrew"
        }
    ],
    "contact_group": [
        {
            "row_id": "2432d",
            "is_primary": true,
            "value": {
                "contact_name": "Roxane Abernathy",
                "contact_relationship": "contact_relationship_type_mother",
                "contact_phone": "+1123456789",
                "contact_email": "roxane@gmail.com",
                "contact_country": {
                    "display": "United Kingdom of Great Britain and Northern Ireland",
                    "value": "GB"
                }
            }
        }
    ],
    "1195b": [
        {
            "row_id": "282b1",
            "is_primary": true,
            "value": {
                "1195c": "7f64",
                "1195d": "Custom contact field value 1"
            }
        }
    ]
}
```

> 📘 Permissions and available employee record values through API
>
> Every employee is set up using a predefined template. This template has settings that determine who can see which fields. The API uses user tokens for authorization. Depending on the role associated with the token, some information might be hidden. For instance, an HR admin can view all the information, but regular members or managers might only see parts of it, based on the template's settings. Below, you'll find an example of how a specific field is configured.

![](https://files.readme.io/a39038f-Screenshot_2023-09-06_at_3.32.23_PM.png)

The above example response is for a user token with HR admin permissions. Let's see what is the response for a simple member that is not a manager of the specific employee.

```json json
{
    "id": "2fbc",
    "firstname": "Rex",
    "lastname": "Abernathy",
    "preferred_name": "Rex",
    "employee_number": "5",
    "country": {
        "display": "United Kingdom of Great Britain and Northern Ireland",
        "value": "GB"
    },
    "birthdate": "1987-09-23T00:00:00.000Z",
    "phone_group": [
        {
            "row_id": "22b5e",
            "is_primary": true,
            "value": {
                "phone_type": "phone_type_mobile",
                "phone": "+18579909723"
            }
        }
    ],
    "personal_email": [
        {
            "row_id": "2432e",
            "is_primary": true,
            "value": "rex_abernathy@gmail.com"
        }
    ],
    "chat_group": [
        {
            "row_id": "2431e",
            "is_primary": true,
            "value": {
                "chat_type": "chat_type_slack",
                "chat_username": "rex"
            }
        },
        {
            "row_id": "2431f",
            "is_primary": false,
            "value": {
                "chat_type": "chat_type_google_meet",
                "chat_username": "rex"
            }
        }
    ],
    "social_group": [
        {
            "row_id": "24320",
            "is_primary": true,
            "value": {
                "social_type": "social_type_facebook",
                "social_url": "https://facebook.com/im/rex"
            }
        }
    ],
    "job_title": "Account Manager ",
    "start_date": "2021-10-08T00:00:00.000Z",
    "legal_entity": "e697173f-5853-48c0-8eb4-b9c67ca11a93",
    "department": "3ff4d641",
    "department_hierarchy": [
        {
            "id": "a1b2c3d4",
            "name": "Engineering",
            "level": 1
        },
        {
            "id": "e5f6a7b8",
            "name": "Product Engineering",
            "level": 2
        },
        {
            "id": "3ff4d641",
            "name": "Squad A",
            "level": 3
        }
    ],
    "reports_to": "2fce",
    "direct_reports": []
}
```

The above response contains only information that is publicly available through the user interface like Job title, Firstname, Lastname etc. Fields like social\_group, chat\_group, phone\_group, personal\_email and birthdate have been configured as visible to simple members through the default or custom profile template configuration.

Each `employee` will have the following keys which are part of the default employee template:

| key                                     | type            | description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| :-------------------------------------- | :-------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                                      | `string`        | Unique identifier for the employee. Note that this `id` should be used when updating an employee using the `PATCH` endpoint                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| firstname                               | `string`        | First name of the employee                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| lastname                                | `string`        | Last name of the employee                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| preferred\_name                         | `string`        | Preferred name of the employee                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| employee\_number                        | `string`        | Employee's unique identification number. There is support for auto-increment or custom                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| status                                  |                 | Current status of the employee. Example value indicates an active status. Other values are `status_inactive` and `status_draft`. `status_draft` is the default initial status when a new employee is created. Draft employees are not visible in the Company Directory or Org Chart by simple members. The user with `hr_admin` role should publish them to become visible and change the status to `status_active`. To start the onboarding process an employee should be `status_draft`. `status_inactive` is the status after the off-boarding process. The employee should have `status_inactive` in order to enable the permanent deletion of the employee record |
| address                                 | `object`        | Contains information related to the employee's address. More information can be found [below](https://workable.readme.io/reference/employeesid#address)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| gender                                  | `string`        | Gender of the employee. Default available options are `gender_male`, `gender_female` and `gender_non-binary`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| birthdate                               | `date`          | Birthdate of the employee in  ISO 8601 format                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| marital\_status\_group                  | `object`        | The marital status of the employee. Contains the marital\_status key where default available options are `marital_status_group_single`, `marital_status_group_married`, `marital_status_group_common_law` and `marital_status_group_domestic_partnership`                                                                                                                                                                                                                                                                                                                                                                                                              |
| phone\_group                            | `array[object]` | Contains information of all the different types an employee can have. Is a multi-value composite field. More information can be found [below](https://workable.readme.io/reference/employeesid#phone_group)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| work\_email                             | `string`        | Employee's work email address                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| personal\_email                         | `array[object]` | List of personal email addresses associated with the employee. Is a multi-value composite field with default email types: `email_type_personal`,`email_type_work`, `email_type_other`                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| chat\_group                             | `array[object]` | Contains information on chat app user names of the employee. Is a multi-value composite field. More information can be found [below](https://workable.readme.io/reference/employeesid#chat_group)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| social\_group                           | `array[object]` | Contains information on the social urls of the employee. Is a multi-value, composite field with default social networks: `social_type_facebook`, `social_type_linkedin` and `social_type_twitter`                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| job\_title                              | `string`        | Job title of the employee                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| hire\_date                              | `date`          | Date related to the employee's hiring date in ISO 8601 format                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| start\_date                             | `date`          | Date related to the employee's start date in ISO 8601 format                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| legal\_entity                           | `string`        | Reference to the legal entity the employee belongs to. This value can be associated with [/legal\_entities](https://workable.readme.io/reference/legal_entities)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| department                              | `string`        | Reference to the department the employee works in. This value can be associated with [/departments](https://workable.readme.io/reference/departments)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| department\_hierarchy                   | `array[object]` | Read-only. The employee's department and its parent departments, ordered from the top level down. For more information see [below](https://workable.readme.io/reference/employeesid#department_hierarchy)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| reports\_to                             | `string`        | Reference to whom the employee reports to (e.g., their manager). This id can be used to retrieve the manager profile using [/employees/:id](https://workable.readme.io/reference/employeesid)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| direct\_reports                         | `array[object]` | List of individuals who report to this employee. For more information see [below](https://workable.readme.io/reference/employeesid#direct_reports)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| work\_schedule                          | `string`        | Reference to the work schedule the employee belongs to. This value can be associated with [/work\_schedules](https://workable.readme.io/reference/work_schedules). Employees without work schedule can not use the time off component                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| salary\_group                           | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| bank\_details\_group                    | `object`        | Single value composite field. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| social\_security\_number\_group         | `object`        | Single value composite field. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| national\_identification\_number\_group | `object`        | Single value composite field. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| social\_insurance\_number\_group        | `aaray[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| employment\_group                       | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| tax\_identification\_number\_group      | `object`        | Single value composite field. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| citizenship                             | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| passport\_group                         | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| visa\_group                             | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| education\_group                        | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| work\_experience\_group                 | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| skills                                  | `array[string]` | Multi value string field. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| language                                | `array[string]` | Multi value string field. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| contact\_group                          | `array[object]` | Multi value composite field. Follows similar structure as phone\_group. See the above example for the specific keys and example values                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |

## address

Here is an example address response snippet:

```json
"address": {
  "id": "EiVMb25kb24gUm9hZCwgSGlnaGZpZWxkLCBTaGVmZmllbGQsIFVLIi4qLAoUChIJIdmY0omCeUgRIY6G2ETqMl0SFAoSCaX6k4JignlIEeIrQ_I8jUrB",
  "city": "Sheffield",
  "bounds": {
    "northeast": "53.36983958029149,-1.474926019708498",
    "southwest": "53.36714161970849,-1.477623980291502"
  },
  "coords": "53.36849059999999, -1.476275",
  "status": "PARTIAL_SUCCESS",
  "country": "United Kingdom",
  "zipCode": "S2",
  "stateCode": "England",
  "subregion": "England",
  "streetName": "London Road",
  "countryCode": "GB",
  "streetNumber": "",
  "locationString": "London Road, Highfield, Sheffield, UK"
}
```

The address value goes through Google Maps normalisation. For more information on the response refer to  [Google Maps Geocoding API doc](https://developers.google.com/maps/documentation/javascript/geocoding)

## phone\_group

Here is an example phone\_group response snippet:

```json
"phone_group": [
  {
    "row_id": "22b5e",
    "is_primary": true,
    "value": {
      "phone_type": "phone_type_mobile",
      "phone": "+18579909723"
    }
  }
]
```

| key               | type      | description                                                                                                                                                      |
| :---------------- | :-------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| row\_id           | `string`  | Each multi-value field has this attribute, that indicates the row number of the array. This value should be used to update the value of the field.               |
| is\_primary       | `boolean` | Indicates if this phone number is the primary contact                                                                                                            |
| value.phone\_type | `string`  | Contains phone type. Default available phone types are: `phone_group_type_work`, `phone_group_type_mobile`, `phone_group_type_home` and `phone_group_type_other` |
| value.phone       | `string`  | Actual phone number                                                                                                                                              |

## personal\_email

Here is an example personal\_email response snippet:

```json
"personal_email": [
  {
    "row_id": "2432e",
    "is_primary": true,
    "value": "rex_abernathy@gmail.com"
  }
]
```

| key         | type      | description                                                                                                                                        |
| :---------- | :-------- | :------------------------------------------------------------------------------------------------------------------------------------------------- |
| row\_id     | `string`  | Each multi-value field has this attribute, that indicates the row number of the array. This value should be used to update the value of the field. |
| is\_primary | `boolean` | Indicates if this personal email is the primary one                                                                                                |
| value       | `string`  | The value of the email                                                                                                                             |

## chat\_group

```json
"chat_group": [
  {
    "row_id": "2431e",
    "is_primary": true,
    "value": {
      "chat_type": "chat_type_slack",
      "chat_username": "rex"
    }
  },
  {
    "row_id": "2431f",
    "is_primary": false,
    "value": {
      "chat_type": "chat_type_google_meet",
      "chat_username": "rex"
    }
  }
]
```

| key                  | type      | description                                                                                                                                                                            |
| :------------------- | :-------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| row\_id              | `string`  | Each multi-value field has this attribute, that indicates the row number of the array. This value should be used to update the value of the field.                                     |
| is\_primary          | `boolean` | Indicates if this chat type is the primary contact for chat communication                                                                                                              |
| value.chat\_type     | `string`  | Contains chat type. Default available chat types are:  `chat_type_skype`, `chat_type_zoom`, `chat_type_whatsapp`, `chat_type_messenger`, `chat_type_google_meet` and `chat_type_slack` |
| value.chat\_username | `string`  | Actual value of the chat username                                                                                                                                                      |

## department\_hierarchy

Shows where the employee's department sits in the department tree, so you don't need to call [/departments](https://workable.readme.io/reference/departments) and follow each `parent_id`. The list starts from the top-level department and ends with the employee's own department, which has the same `id` as the `department` field:

```json
"department_hierarchy": [
  {
    "id": "a1b2c3d4",
    "name": "Engineering",
    "level": 1
  },
  {
    "id": "e5f6a7b8",
    "name": "Product Engineering",
    "level": 2
  },
  {
    "id": "3ff4d641",
    "name": "Squad A",
    "level": 3
  }
]
```

| key   | type     | description                                                                                            |
| :---- | :------- | :----------------------------------------------------------------------------------------------------- |
| id    | `string` | Unique identifier of the department. This value can be associated with [/departments](https://workable.readme.io/reference/departments) |
| name  | `string` | Name of the department                                                                                 |
| level | `number` | Position of the department in the returned list, starting from 1 for the first department              |

* If the employee has no department, the list is empty. If the department is top-level, the list has one item.
* Archived parent departments are skipped, and the levels are numbered without gaps.
* The field is returned only when the `department` field is visible to the caller.
* The field is returned only by this endpoint. It is not part of the [/employees](https://workable.readme.io/reference/employees) list response.
* The field is read-only. Remove it from the payload before you create or update an employee, otherwise the request fails with a validation error.

## direct\_reports

Managers can have direct reports. Below is an example of the snippet of the response of a manager with 3 direct reports:

```json
"direct_reports": [
  {
    "id": "2fcg",
    "name": "Abernathy, Rex",
    "job_title": "Account Manager ",
    "avatar": "https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/2.jpeg",
    "state": "published"
  },
  {
    "id": "2bce",
    "name": "Rodriguez, Mia",
    "job_title": "Account Manager ",
    "avatar": "https://officedroid-hris.s3.amazonaws.com/demo/avatars/women/3.jpeg",
    "state": "published"
  },
  {
    "id": "2cce",
    "name": "Sipes, Marc",
    "job_title": "Account Manager ",
    "avatar": "https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/1.jpeg",
    "state": "published"
  }
]
```

| key        | type     | description                                                                                                                                    |
| :--------- | :------- | :--------------------------------------------------------------------------------------------------------------------------------------------- |
| id         | `string` | Unique identifier for the employee. Note that this `id` could be used when updating or getting an employee using the `PATCH` or `GET` endpoint |
| name       | `string` | The fullname of the employee                                                                                                                   |
| job\_title | `string` | The job title of the employee                                                                                                                  |
| avatar     | `string` | URL of the avatar of the employee. TTL 1 hour                                                                                                  |
| state      | `string` | The state of the employee. The value here can be only `published`                                                                              |

## Custom fields

The power of the employee profile template its fluidity. One can set up the profile with what ever field suits its business better. The manifestation of this fluidity is the support of custom fields. Below is the response for an employee that has a custom field named `Custom Contact field`:

```json
"1195b": [
  {
    "row_id": "282b1",
    "is_primary": true,
    "value": {
      "1195c": "7f63",
      "1195d": "Custom contact field value"
    }
  }
]
```

The above field is a multi value composite field. The first field `1195c` is a dropdown selection with value `7f63` and the second one `1195d` is a short text field with value `Custom contact field value`. The above is described in the response of the `employee_fields` endpoint (snippet for the specific field follows):

```json
{
  "id": "1195b",
  "label": "Custom contact field",
  "hint": null,
  "type": "composite",
  "editable_by": "admin",
  "approvable_by": "admin",
  "viewable_by": "employee",
  "subfields": [
    {
      "id": "1195c",
      "label": "Custom contact field dropdown",
      "hint": "Hint for custom contact field dropdown",
      "type": "dropdown",
      "position": 0,
      "choices": [
        {
          "id": "7f62",
          "label": "Custom choice 1",
          "position": 0
        },
        {
          "id": "7f63",
          "label": "Custom choice 2",
          "position": 1
        },
        {
          "id": "7f64",
          "label": "Custom choice 3",
          "position": 2
        }
      ]
    },
    {
      "id": "1195d",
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
      "get": {
        "summary": "/employees/:id",
        "description": "Returns all relevant information for a specific employee. Required scope: `r_employees`. Accessible with user access tokens and with account level tokens that provide member_id query param.",
        "operationId": "employeesid",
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
          }
        ],
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"id\": \"2fbc\",\n    \"firstname\": \"Rex\",\n    \"lastname\": \"Abernathy\",\n    \"preferred_name\": \"Rex\",\n    \"employee_number\": \"5\",\n    \"status\": \"status_active\",\n    \"country\": {\n        \"display\": \"United Kingdom of Great Britain and Northern Ireland\",\n        \"value\": \"GB\"\n    },\n    \"address\": {\n        \"id\": \"EiVMb25kb24gUm9hZCwgSGlnaGZpZWxkLCBTaGVmZmllbGQsIFVLIi4qLAoUChIJIdmY0omCeUgRIY6G2ETqMl0SFAoSCaX6k4JignlIEeIrQ_I8jUrB\",\n        \"city\": \"Sheffield\",\n        \"bounds\": {\n            \"northeast\": \"53.36983958029149,-1.474926019708498\",\n            \"southwest\": \"53.36714161970849,-1.477623980291502\"\n        },\n        \"coords\": \"53.36849059999999, -1.476275\",\n        \"status\": \"PARTIAL_SUCCESS\",\n        \"country\": \"United Kingdom\",\n        \"zip_code\": \"S2\",\n        \"state_code\": \"England\",\n        \"subregion\": \"England\",\n        \"street_name\": \"London Road\",\n        \"country_code\": \"GB\",\n        \"street_number\": \"\",\n        \"location_string\": \"London Road, Highfield, Sheffield, UK\"\n    },\n    \"gender\": \"gender_male\",\n    \"birthdate\": \"1987-09-23T00:00:00.000Z\",\n    \"marital_status_group\": {\n        \"marital_status\": \"marital_status_married\"\n    },\n    \"phone_group\": [\n        {\n            \"row_id\": \"22b5e\",\n            \"is_primary\": true,\n            \"value\": {\n                \"phone_type\": \"phone_type_mobile\",\n                \"phone\": \"+18579909723\"\n            }\n        }\n    ],\n    \"work_email\": \"rex_abernathy@sampleemployee.com\",\n    \"personal_email\": [\n        {\n            \"row_id\": \"2432e\",\n            \"is_primary\": true,\n            \"value\": \"rex_abernathy@gmail.com\"\n        }\n    ],\n    \"chat_group\": [\n        {\n            \"row_id\": \"2431e\",\n            \"is_primary\": true,\n            \"value\": {\n                \"chat_type\": \"chat_type_slack\",\n                \"chat_username\": \"rex\"\n            }\n        },\n        {\n            \"row_id\": \"2431f\",\n            \"is_primary\": false,\n            \"value\": {\n                \"chat_type\": \"chat_type_google_meet\",\n                \"chat_username\": \"rex\"\n            }\n        }\n    ],\n    \"social_group\": [\n        {\n            \"row_id\": \"24320\",\n            \"is_primary\": true,\n            \"value\": {\n                \"social_type\": \"social_type_facebook\",\n                \"social_url\": \"https://facebook.com/im/rex\"\n            }\n        }\n    ],\n    \"job_title\": \"Account Manager \",\n    \"hire_date\": \"2021-10-01T00:00:00.000Z\",\n    \"start_date\": \"2021-10-08T00:00:00.000Z\",\n    \"legal_entity\": \"e697173f-5853-48c0-8eb4-b9c67ca11a93\",\n    \"department\": \"3ff4d641\",\n    \"department_hierarchy\": [\n        {\n            \"id\": \"a1b2c3d4\",\n            \"name\": \"Engineering\",\n            \"level\": 1\n        },\n        {\n            \"id\": \"e5f6a7b8\",\n            \"name\": \"Product Engineering\",\n            \"level\": 2\n        },\n        {\n            \"id\": \"3ff4d641\",\n            \"name\": \"Squad A\",\n            \"level\": 3\n        }\n    ],\n    \"reports_to\": \"2fce\",\n    \"direct_reports\": [],\n    \"employment_group\": [\n        {\n            \"row_id\": \"22b5f\",\n            \"is_primary\": true,\n            \"value\": {\n                \"employment_effective_date\": \"2021-10-08T00:00:00.000Z\",\n                \"employment_status\": \"employement_type_full_time\"\n            }\n        }\n    ],\n    \"work_schedule\": \"5c6\",\n    \"salary_group\": [\n        {\n            \"row_id\": \"22b60\",\n            \"is_primary\": true,\n            \"value\": {\n                \"salary_effective_date\": \"2021-10-08T00:00:00.000Z\",\n                \"salary_pay_type\": \"salary_pay_type_salary\",\n                \"salary_pay_rate\": {\n                    \"amount\": 90000,\n                    \"currency\": \"USD\",\n                    \"frequency\": \"year\"\n                },\n                \"salary_pay_schedule\": \"salary_pay_schedule_every_15_days\",\n                \"salary_overtime_status\": \"salary_overtime_status_exempt\",\n                \"salary_justification\": \"salary_justification_new_hire\"\n            }\n        }\n    ],\n    \"bank_details_group\": {\n        \"bank_details_bank_name\": \"Sterling\",\n        \"bank_details_iban\": \"STR123456789\",\n        \"bank_details_account_number\": \"234434\"\n    },\n    \"social_security_number_group\": {\n        \"social_security_number_number\": \"XI5542\",\n        \"social_security_number_issue_date\": \"1992-05-05T00:00:00.000Z\"\n    },\n    \"national_identification_number_group\": {\n        \"national_identification_number_number\": \"XI5542\",\n        \"national_identification_number_issue_date\": \"1992-05-05T00:00:00.000Z\"\n    },\n    \"social_insurance_number_group\": [\n        {\n            \"row_id\": \"24324\",\n            \"is_primary\": true,\n            \"value\": {\n                \"social_insurance_number_number\": \"XI5543\",\n                \"social_insurance_number_issue_date\": \"1992-05-05T00:00:00.000Z\"\n            }\n        }\n    ],\n    \"tax_identification_number_group\": {\n        \"tax_identification_number_number\": \"IX444301\",\n        \"tax_identification_number_issue_date\": \"1992-05-05T00:00:00.000Z\"\n    },\n    \"nationality\": {\n        \"display\": \"United Kingdom of Great Britain and Northern Ireland\",\n        \"value\": \"GB\"\n    },\n    \"citizenship\": [\n        {\n            \"row_id\": \"24327\",\n            \"is_primary\": true,\n            \"value\": {\n                \"display\": \"United Kingdom of Great Britain and Northern Ireland\",\n                \"value\": \"GB\"\n            }\n        }\n    ],\n    \"passport_group\": [\n        {\n            \"row_id\": \"24328\",\n            \"is_primary\": true,\n            \"value\": {\n                \"passport_country\": {\n                    \"display\": \"United Kingdom of Great Britain and Northern Ireland\",\n                    \"value\": \"GB\"\n                },\n                \"passport_number\": \"XIPAS12345\",\n                \"passport_issue_date\": \"2005-05-05T00:00:00.000Z\",\n                \"passport_expiration_date\": \"2024-05-05T00:00:00.000Z\"\n            }\n        }\n    ],\n    \"visa_group\": [],\n    \"education_group\": [\n        {\n            \"row_id\": \"24329\",\n            \"is_primary\": true,\n            \"value\": {\n                \"education_start_date\": \"2004-09-01T00:00:00.000Z\",\n                \"education_end_date\": \"2005-09-01T00:00:00.000Z\",\n                \"education_degree\": \"MSc\",\n                \"education_field_of_study\": \"Marketing\",\n                \"education_school\": \"UMIST\"\n            }\n        }\n    ],\n    \"work_experience_group\": [\n        {\n            \"row_id\": \"2432a\",\n            \"is_primary\": true,\n            \"value\": {\n                \"work_experience_start_date\": \"2008-05-01T00:00:00.000Z\",\n                \"work_experience_end_date\": \"2019-05-01T00:00:00.000Z\",\n                \"work_experience_job_title\": \"Marketing Associate\",\n                \"work_experience_company\": \"Tesco\"\n            }\n        }\n    ],\n    \"skills\": [\n        {\n            \"row_id\": \"2432b\",\n            \"is_primary\": true,\n            \"value\": \"MS Office\"\n        }\n    ],\n    \"language\": [\n        {\n            \"row_id\": \"2432c\",\n            \"is_primary\": true,\n            \"value\": \"Hebrew\"\n        }\n    ],\n    \"contact_group\": [\n        {\n            \"row_id\": \"2432d\",\n            \"is_primary\": true,\n            \"value\": {\n                \"contact_name\": \"Roxane Abernathy\",\n                \"contact_relationship\": \"contact_relationship_type_mother\",\n                \"contact_phone\": \"+1123456789\",\n                \"contact_email\": \"roxane@gmail.com\",\n                \"contact_country\": {\n                    \"display\": \"United Kingdom of Great Britain and Northern Ireland\",\n                    \"value\": \"GB\"\n                }\n            }\n        }\n    ],\n    \"1195b\": [\n        {\n            \"row_id\": \"282b1\",\n            \"is_primary\": true,\n            \"value\": {\n                \"1195c\": \"7f63\",\n                \"1195d\": \"Custom contact field value\"\n            }\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "2fbc"
                    },
                    "firstname": {
                      "type": "string",
                      "example": "Rex"
                    },
                    "lastname": {
                      "type": "string",
                      "example": "Abernathy"
                    },
                    "preferred_name": {
                      "type": "string",
                      "example": "Rex"
                    },
                    "employee_number": {
                      "type": "string",
                      "example": "5"
                    },
                    "status": {
                      "type": "string",
                      "example": "status_active"
                    },
                    "country": {
                      "type": "object",
                      "properties": {
                        "display": {
                          "type": "string",
                          "example": "United Kingdom of Great Britain and Northern Ireland"
                        },
                        "value": {
                          "type": "string",
                          "example": "GB"
                        }
                      }
                    },
                    "address": {
                      "type": "object",
                      "properties": {
                        "id": {
                          "type": "string",
                          "example": "EiVMb25kb24gUm9hZCwgSGlnaGZpZWxkLCBTaGVmZmllbGQsIFVLIi4qLAoUChIJIdmY0omCeUgRIY6G2ETqMl0SFAoSCaX6k4JignlIEeIrQ_I8jUrB"
                        },
                        "city": {
                          "type": "string",
                          "example": "Sheffield"
                        },
                        "bounds": {
                          "type": "object",
                          "properties": {
                            "northeast": {
                              "type": "string",
                              "example": "53.36983958029149,-1.474926019708498"
                            },
                            "southwest": {
                              "type": "string",
                              "example": "53.36714161970849,-1.477623980291502"
                            }
                          }
                        },
                        "coords": {
                          "type": "string",
                          "example": "53.36849059999999, -1.476275"
                        },
                        "status": {
                          "type": "string",
                          "example": "PARTIAL_SUCCESS"
                        },
                        "country": {
                          "type": "string",
                          "example": "United Kingdom"
                        },
                        "zip_code": {
                          "type": "string",
                          "example": "S2"
                        },
                        "state_code": {
                          "type": "string",
                          "example": "England"
                        },
                        "subregion": {
                          "type": "string",
                          "example": "England"
                        },
                        "street_name": {
                          "type": "string",
                          "example": "London Road"
                        },
                        "country_code": {
                          "type": "string",
                          "example": "GB"
                        },
                        "street_number": {
                          "type": "string",
                          "example": ""
                        },
                        "location_string": {
                          "type": "string",
                          "example": "London Road, Highfield, Sheffield, UK"
                        }
                      }
                    },
                    "gender": {
                      "type": "string",
                      "example": "gender_male"
                    },
                    "birthdate": {
                      "type": "string",
                      "example": "1987-09-23T00:00:00.000Z"
                    },
                    "marital_status_group": {
                      "type": "object",
                      "properties": {
                        "marital_status": {
                          "type": "string",
                          "example": "marital_status_married"
                        }
                      }
                    },
                    "phone_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "22b5e"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "phone_type": {
                                "type": "string",
                                "example": "phone_type_mobile"
                              },
                              "phone": {
                                "type": "string",
                                "example": "+18579909723"
                              }
                            }
                          }
                        }
                      }
                    },
                    "work_email": {
                      "type": "string",
                      "example": "rex_abernathy@sampleemployee.com"
                    },
                    "personal_email": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "2432e"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "string",
                            "example": "rex_abernathy@gmail.com"
                          }
                        }
                      }
                    },
                    "chat_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "2431e"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "chat_type": {
                                "type": "string",
                                "example": "chat_type_slack"
                              },
                              "chat_username": {
                                "type": "string",
                                "example": "rex"
                              }
                            }
                          }
                        }
                      }
                    },
                    "social_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "24320"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "social_type": {
                                "type": "string",
                                "example": "social_type_facebook"
                              },
                              "social_url": {
                                "type": "string",
                                "example": "https://facebook.com/im/rex"
                              }
                            }
                          }
                        }
                      }
                    },
                    "job_title": {
                      "type": "string",
                      "example": "Account Manager "
                    },
                    "hire_date": {
                      "type": "string",
                      "example": "2021-10-01T00:00:00.000Z"
                    },
                    "start_date": {
                      "type": "string",
                      "example": "2021-10-08T00:00:00.000Z"
                    },
                    "legal_entity": {
                      "type": "string",
                      "example": "e697173f-5853-48c0-8eb4-b9c67ca11a93"
                    },
                    "department": {
                      "type": "string",
                      "example": "3ff4d641"
                    },
                    "department_hierarchy": {
                      "type": "array",
                      "description": "Read-only. The employee's department and its parent departments, ordered from the top level down. Empty if the employee has no department. Archived parent departments are skipped. Returned only when the `department` field is visible to the caller.",
                      "readOnly": true,
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "description": "Unique identifier of the department.",
                            "example": "a1b2c3d4"
                          },
                          "name": {
                            "type": "string",
                            "description": "Name of the department.",
                            "example": "Engineering"
                          },
                          "level": {
                            "type": "integer",
                            "description": "Position in the list, starting from 1.",
                            "example": 1
                          }
                        }
                      }
                    },
                    "reports_to": {
                      "type": "string",
                      "example": "2fce"
                    },
                    "direct_reports": {
                      "type": "array"
                    },
                    "employment_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "22b5f"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "employment_effective_date": {
                                "type": "string",
                                "example": "2021-10-08T00:00:00.000Z"
                              },
                              "employment_status": {
                                "type": "string",
                                "example": "employement_type_full_time"
                              }
                            }
                          }
                        }
                      }
                    },
                    "work_schedule": {
                      "type": "string",
                      "example": "5c6"
                    },
                    "salary_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "22b60"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "salary_effective_date": {
                                "type": "string",
                                "example": "2021-10-08T00:00:00.000Z"
                              },
                              "salary_pay_type": {
                                "type": "string",
                                "example": "salary_pay_type_salary"
                              },
                              "salary_pay_rate": {
                                "type": "object",
                                "properties": {
                                  "amount": {
                                    "type": "integer",
                                    "example": 90000,
                                    "default": 0
                                  },
                                  "currency": {
                                    "type": "string",
                                    "example": "USD"
                                  },
                                  "frequency": {
                                    "type": "string",
                                    "example": "year"
                                  }
                                }
                              },
                              "salary_pay_schedule": {
                                "type": "string",
                                "example": "salary_pay_schedule_every_15_days"
                              },
                              "salary_overtime_status": {
                                "type": "string",
                                "example": "salary_overtime_status_exempt"
                              },
                              "salary_justification": {
                                "type": "string",
                                "example": "salary_justification_new_hire"
                              }
                            }
                          }
                        }
                      }
                    },
                    "bank_details_group": {
                      "type": "object",
                      "properties": {
                        "bank_details_bank_name": {
                          "type": "string",
                          "example": "Sterling"
                        },
                        "bank_details_iban": {
                          "type": "string",
                          "example": "STR123456789"
                        },
                        "bank_details_account_number": {
                          "type": "string",
                          "example": "234434"
                        }
                      }
                    },
                    "social_security_number_group": {
                      "type": "object",
                      "properties": {
                        "social_security_number_number": {
                          "type": "string",
                          "example": "XI5542"
                        },
                        "social_security_number_issue_date": {
                          "type": "string",
                          "example": "1992-05-05T00:00:00.000Z"
                        }
                      }
                    },
                    "national_identification_number_group": {
                      "type": "object",
                      "properties": {
                        "national_identification_number_number": {
                          "type": "string",
                          "example": "XI5542"
                        },
                        "national_identification_number_issue_date": {
                          "type": "string",
                          "example": "1992-05-05T00:00:00.000Z"
                        }
                      }
                    },
                    "social_insurance_number_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "24324"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "social_insurance_number_number": {
                                "type": "string",
                                "example": "XI5543"
                              },
                              "social_insurance_number_issue_date": {
                                "type": "string",
                                "example": "1992-05-05T00:00:00.000Z"
                              }
                            }
                          }
                        }
                      }
                    },
                    "tax_identification_number_group": {
                      "type": "object",
                      "properties": {
                        "tax_identification_number_number": {
                          "type": "string",
                          "example": "IX444301"
                        },
                        "tax_identification_number_issue_date": {
                          "type": "string",
                          "example": "1992-05-05T00:00:00.000Z"
                        }
                      }
                    },
                    "nationality": {
                      "type": "object",
                      "properties": {
                        "display": {
                          "type": "string",
                          "example": "United Kingdom of Great Britain and Northern Ireland"
                        },
                        "value": {
                          "type": "string",
                          "example": "GB"
                        }
                      }
                    },
                    "citizenship": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "24327"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "display": {
                                "type": "string",
                                "example": "United Kingdom of Great Britain and Northern Ireland"
                              },
                              "value": {
                                "type": "string",
                                "example": "GB"
                              }
                            }
                          }
                        }
                      }
                    },
                    "passport_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "24328"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "passport_country": {
                                "type": "object",
                                "properties": {
                                  "display": {
                                    "type": "string",
                                    "example": "United Kingdom of Great Britain and Northern Ireland"
                                  },
                                  "value": {
                                    "type": "string",
                                    "example": "GB"
                                  }
                                }
                              },
                              "passport_number": {
                                "type": "string",
                                "example": "XIPAS12345"
                              },
                              "passport_issue_date": {
                                "type": "string",
                                "example": "2005-05-05T00:00:00.000Z"
                              },
                              "passport_expiration_date": {
                                "type": "string",
                                "example": "2024-05-05T00:00:00.000Z"
                              }
                            }
                          }
                        }
                      }
                    },
                    "visa_group": {
                      "type": "array"
                    },
                    "education_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "24329"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "education_start_date": {
                                "type": "string",
                                "example": "2004-09-01T00:00:00.000Z"
                              },
                              "education_end_date": {
                                "type": "string",
                                "example": "2005-09-01T00:00:00.000Z"
                              },
                              "education_degree": {
                                "type": "string",
                                "example": "MSc"
                              },
                              "education_field_of_study": {
                                "type": "string",
                                "example": "Marketing"
                              },
                              "education_school": {
                                "type": "string",
                                "example": "UMIST"
                              }
                            }
                          }
                        }
                      }
                    },
                    "work_experience_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "2432a"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "work_experience_start_date": {
                                "type": "string",
                                "example": "2008-05-01T00:00:00.000Z"
                              },
                              "work_experience_end_date": {
                                "type": "string",
                                "example": "2019-05-01T00:00:00.000Z"
                              },
                              "work_experience_job_title": {
                                "type": "string",
                                "example": "Marketing Associate"
                              },
                              "work_experience_company": {
                                "type": "string",
                                "example": "Tesco"
                              }
                            }
                          }
                        }
                      }
                    },
                    "skills": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "2432b"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "string",
                            "example": "MS Office"
                          }
                        }
                      }
                    },
                    "language": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "2432c"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "string",
                            "example": "Hebrew"
                          }
                        }
                      }
                    },
                    "contact_group": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "2432d"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "contact_name": {
                                "type": "string",
                                "example": "Roxane Abernathy"
                              },
                              "contact_relationship": {
                                "type": "string",
                                "example": "contact_relationship_type_mother"
                              },
                              "contact_phone": {
                                "type": "string",
                                "example": "+1123456789"
                              },
                              "contact_email": {
                                "type": "string",
                                "example": "roxane@gmail.com"
                              },
                              "contact_country": {
                                "type": "object",
                                "properties": {
                                  "display": {
                                    "type": "string",
                                    "example": "United Kingdom of Great Britain and Northern Ireland"
                                  },
                                  "value": {
                                    "type": "string",
                                    "example": "GB"
                                  }
                                }
                              }
                            }
                          }
                        }
                      }
                    },
                    "1195b": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "row_id": {
                            "type": "string",
                            "example": "282b1"
                          },
                          "is_primary": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "1195c": {
                                "type": "string",
                                "example": "7f63"
                              },
                              "1195d": {
                                "type": "string",
                                "example": "Custom contact field value"
                              }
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