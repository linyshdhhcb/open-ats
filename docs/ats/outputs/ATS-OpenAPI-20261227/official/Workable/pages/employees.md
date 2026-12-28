---
updatedAt: 2025-06-10T22:06:27.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /employees

Returns a collection of your account employees. Required scope: `r_employees`.

> 🚧 This particular endpoint uses `r_employees` scope, which can be enabled through the Integrations section found within the Settings menu.

## Results

Calling the `/employees` endpoint will return a collection of the available `employees` for the account. If you are using an account level token you will get only published employees with publicly available info. To get all types of employees there is a need to add `member_id` of an hr admin. There are some query parameters that can be used to paginate through the results. By using the `offset` one can control the starting point of the list and by using the `limit` one can control the returned size of the list. By using the `order_by` one can control the ordering by department or division. Finally, there is a `query` parameter that can be used to search through the `firstname`, `lastname` and `email` fields. An example of the response follows:

```json
{
    "totalCount": 72,
    "employees": [
        {
            "id": "2fbc",
            "firstname": "Rex",
            "lastname": "Abernathy",
            "email": "rex_abernathy@sampleemployee.com",
            "start_date": "2021-10-08T00:00:00.000Z",
            "state": "published",
            "employee_number": "5",
            "avatar": "https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/2.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=y%2BLxX2muLIYU1u2GTSmJfigCi%2F8%3D",
            "phone": "+18579909723",
            "address": "London Road, Highfield, Sheffield, UK",
            "job_title": "Account Manager ",
            "manager_id": "2fce",
            "department_id": "3ff4d641",
            "template_id": null,
            "division_id": null,
            "candidate_id": null,
            "roles": null,
            "legal_entity_id": "e697173f-5853-48c0-8eb4-b9c67ca11a93",
            "work_schedule_id": "5c6",
            "work_email": "rex_abernathy@sampleemployee.com"
        },
        {
            "id": "2fb6",
            "firstname": "Okey",
            "lastname": "Adams",
            "email": "okey_adams@sampleemployee.com",
            "start_date": "2022-06-17T00:00:00.000Z",
            "state": "published",
            "employee_number": "41",
            "avatar": "https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/20.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=RqeRPkykyiKcTVorfkOXEA7I5PQ%3D",
            "phone": "857-990-9703",
            "address": "95737 Dessie Place",
            "job_title": "Senior Account Executive ",
            "manager_id": "2fb5",
            "department_id": "3ff4d647",
            "template_id": null,
            "division_id": null,
            "candidate_id": null,
            "roles": null,
            "legal_entity_id": null,
            "work_schedule_id": null,
            "work_email": "okey_adams@sampleemployee.com"
        },
    ...  // The pattern continues for other objects in the list
  ]
}
```

Each `employee` will have the following keys:

| key                | type     | description                                                                                                                                                                                                                                                                |
| :----------------- | :------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                 | `string` | The employee identifier                                                                                                                                                                                                                                                    |
| firstname          | `string` | The first name of the employee                                                                                                                                                                                                                                             |
| lastname           | `string` | The last name of the employee                                                                                                                                                                                                                                              |
| email              | `string` | The email that has been assigned to the employee                                                                                                                                                                                                                           |
| start\_date        | `string` | Indicates the start data of the employee profile                                                                                                                                                                                                                           |
| state              | `string` | The state of the employee. Available values are `draft`, `published` and `inactive`. More information can be found [here](https://workable.readme.io/reference/employees#state)                                                                                                                             |
| employee\_number   | `string` | The unique identifier for each employee, often used for payroll or HR tracking purposes                                                                                                                                                                                    |
| avatar             | `string` | A url to the image representing the employee, used for profile pictures or directory listings. The image has an expiry time of 1 hour                                                                                                                                      |
| phone              | `string` | The direct contact number for the employee, used for communication or emergency contact purposes                                                                                                                                                                           |
| job\_title         | `string` | The designated role or position that the employee holds within the company, such as 'Software Engineer' or 'Product Manager'                                                                                                                                               |
| manager\_id        | `string` | A reference to the unique identifier of the employee's direct supervisor or manager, allowing for hierarchy representation                                                                                                                                                 |
| department\_id     | `string` | A reference to the unique identifier of the department or team the employee is part of, aiding in organizational structuring. Refers to the id that can be retrieved from calling the `/departments` endpoint                                                              |
| template\_id       | `string` | A reference to the unique identifier of the employee profile template that was used to depict information for this employee                                                                                                                                                |
| division\_id       | `string` | A reference to the unique identifier of a specific division or business unit within the company. Helps in grouping employees based on business segments or specialized teams                                                                                               |
| candidate\_id      | `string` | The unique identifier of the candidate that was hired for a requisition that was filled in by the Applicant Tracking System                                                                                                                                                |
| legal\_entity\_id  | `string` | Refers to the unique identifier of the legal entity that the employee is associated with. Especially useful in conglomerates or multinational corporations with multiple legal entities. Refers to the id that can be retrieved from calling the `legal_entities` endpoint |
| work\_schedule\_id | `string` | A reference to the unique identifier for an employee's assigned work schedule. This  links to details like working hours, shifts, or special arrangements. Refers to the id that can be retrieved from calling the `/work_schedules` endpoint                              |
| work\_email        | `string` | The official company email address assigned to the employee. Used for professional communication and work-related correspondence                                                                                                                                           |

## Employee State

### 1. **Draft**

* **Initial State:** When an HR administrator creates a new employee profile, it starts in the "draft" state. Same applies when the employee profile is rehired (applicable for inactive). Remains in this status until an HR Admin publishes the profile to the rest employees
* **Visibility:** Profiles in the draft state are not visible to anyone except users with the `hr_admin` role and the management line of the profile
* **Usage:** The draft state is typically used to initiate the onboarding process. This allows HR administrators to prepare an employee's profile and complete any relevant tasks before making the profile publicly visible within the company.

### 2. **Published**

* **Transition:** Once the onboarding tasks are completed, the HR administrator can change the employee's profile state from "draft" to "published". Remains in this status until Offboarding is complete or there is no active "Empoyment"
* **Visibility:** Once published, the employee's public information becomes visible in the employee directory. Additionally, the employee's profile will appear in the organization chart of the account
* **Implication:** This indicates that the employee is now officially a part of the company, with their details accessible to other employees (as allowed by the organization's visibility settings). This status is eligible for off boarding

### 3. **Inactive**

* **Meaning:** This state suggests that the employee is no longer active within the company. This could be due to various reasons like resignation, retirement, or any other form of separation. This state is enabled when off boarding is complete or when an end date exists in all employment entries and is in the past
* **Visibility:** Depending on the organization's policy, inactive profiles might be hidden from the general directory to avoid confusion. Is visible to HR Admins and the management line of the profile when they update the filter in employee directory. Can be moved to draft for cases of re-hiring

## Workflow Overview:

1. **Profile Creation:** HR administrator creates a new employee profile -> Profile is in the `draft` state.
2. **Onboarding:** HR administrator uses the draft profile to handle onboarding tasks and prepare the profile.
3. **Profile Publishing:** Once onboarding is completed, the HR administrator publishes the profile -> Profile state changes to `published`.
4. **Profile Deactivation (If Applicable):** If an employee leaves or separates from the company for any reason, their profile might be marked as `inactive`.

This system allows for a seamless transition of an employee's journey in a company, from their onboarding process to their eventual departure, while ensuring that the right people have access to the right information at the right time.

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
      "get": {
        "summary": "/employees",
        "description": "Returns a collection of your account employees. Required scope: `r_employees`.",
        "operationId": "employees",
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
          },
          {
            "name": "query",
            "in": "query",
            "description": "Query the list using firstname, lastname and email",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "order_by",
            "in": "query",
            "description": "Optional query param to order by division or department",
            "schema": {
              "type": "string",
              "enum": [
                "division",
                "department"
              ]
            }
          },
          {
            "name": "member_id",
            "in": "query",
            "description": "Optional member_id that can be retrieved by GET /members. Needed to see information with elevated access.",
            "schema": {
              "type": "string"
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
                    "value": "{\n    \"totalCount\": 72,\n    \"employees\": [\n        {\n            \"id\": \"2fbc\",\n            \"firstname\": \"Rex\",\n            \"lastname\": \"Abernathy\",\n            \"email\": \"rex_abernathy@sampleemployee.com,\n            \"start_date\": \"2021-10-08T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"5\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/2.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=y%2BLxX2muLIYU1u2GTSmJfigCi%2F8%3D\",\n            \"phone\": \"+18579909723\",\n            \"address\": \"London Road, Highfield, Sheffield, UK\",\n            \"job_title\": \"Account Manager \",\n            \"manager_id\": \"2fce\",\n            \"department_id\": \"3ff4d641\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": \"e697173f-5853-48c0-8eb4-b9c67ca11a93\",\n            \"work_schedule_id\": \"5c6\",\n            \"work_email\": \"rex_abernathy@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2fb6\",\n            \"firstname\": \"Okey\",\n            \"lastname\": \"Adams\",\n            \"email\": \"okey_adams@sampleemployee.com\",\n            \"start_date\": \"2022-06-17T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"41\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/20.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=RqeRPkykyiKcTVorfkOXEA7I5PQ%3D\",\n            \"phone\": \"857-990-9703\",\n            \"address\": \"95737 Dessie Place\",\n            \"job_title\": \"Senior Account Executive \",\n            \"manager_id\": \"2fb5\",\n            \"department_id\": \"3ff4d647\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"okey_adams@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2fd3\",\n            \"firstname\": \"Katlynn\",\n            \"lastname\": \"Ankunding\",\n            \"email\": \"katlynn_ankunding@sampleemployee.com\",\n            \"start_date\": \"2022-09-16T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"29\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/women/16.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=Fg2k72WbzwCSF0YQZIbKE9pTb7s%3D\",\n            \"phone\": \"857-990-9765\",\n            \"address\": \"78178 Wilfredo Wells\",\n            \"job_title\": \"Principal Security Engineer\",\n            \"manager_id\": \"2fe5\",\n            \"department_id\": \"3ff4d649\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"katlynn_ankunding@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2ff5\",\n            \"firstname\": \"Berniece\",\n            \"lastname\": \"Aufderhar\",\n            \"email\": \"berniece.aufderhar@mailinator.com\",\n            \"start_date\": \"2023-09-25T21:00:00.000Z\",\n            \"state\": \"draft\",\n            \"employee_number\": \"70\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/women/35.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=3YfZNcxfaRBFOGnLPMeq1qIqah4%3D\",\n            \"phone\": \"857-990-9707\",\n            \"address\": \"5083 Schmeler Heights, United Kingdom, England\",\n            \"job_title\": \"Sales Development Representative\",\n            \"manager_id\": null,\n            \"department_id\": null,\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": \"e697173f-5853-48c0-8eb4-b9c67ca11a93\",\n            \"work_schedule_id\": null,\n            \"work_email\": null\n        },\n        {\n            \"id\": \"2fda\",\n            \"firstname\": \"Sierra\",\n            \"lastname\": \"Barrows\",\n            \"email\": \"sierra_barrows@sampleemployee.com\",\n            \"start_date\": \"2022-09-16T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"42\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/women/22.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=tKFLBxQ0fyvpxW859Bed5KDHBho%3D\",\n            \"phone\": \"857-990-9773\",\n            \"address\": \"8647 Mante Ports\",\n            \"job_title\": \"Senior Data Scientist \",\n            \"manager_id\": \"2fe8\",\n            \"department_id\": \"3ff4d649\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"sierra_barrows@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2fcf\",\n            \"firstname\": \"Carmella\",\n            \"lastname\": \"Barton\",\n            \"email\": \"carmella_barton@sampleemployee.com\",\n            \"start_date\": \"2021-12-17T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"30\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/women/17.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=5S0HAAE7pff3NchWz2z0Wm95hkk%3D\",\n            \"phone\": \"857-990-9730\",\n            \"address\": \"569 Odell Drive\",\n            \"job_title\": \"Product Designer\",\n            \"manager_id\": \"2fea\",\n            \"department_id\": \"3ff4d649\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"carmella_barton@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2fe2\",\n            \"firstname\": \"Breanna\",\n            \"lastname\": \"Batz\",\n            \"email\": \"breanna_batz@sampleemployee.com\",\n            \"start_date\": \"2022-09-16T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"50\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/women/26.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=A3juQMk%2FoiTCzY3pq2YZlY10qRg%3D\",\n            \"phone\": \"857-990-9772\",\n            \"address\": \"228 Dominique Knoll\",\n            \"job_title\": \"Software Engineer\",\n            \"manager_id\": \"2feb\",\n            \"department_id\": \"3ff4d649\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"breanna_batz@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2fd6\",\n            \"firstname\": \"Nick\",\n            \"lastname\": \"Bojovic\",\n            \"email\": \"nick_bojovic@sampleemployee.com\",\n            \"start_date\": \"2022-06-17T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"35\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/18.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=cXr4KOk0ixplXsWvpfH981BsvMw%3D\",\n            \"phone\": \"857-990-9709\",\n            \"address\": \"5846 Stroman Springs\",\n            \"job_title\": \"Revenue Operations Manager\",\n            \"manager_id\": \"2fdc\",\n            \"department_id\": null,\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"nick_bojovic@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2fef\",\n            \"firstname\": \"Jay\",\n            \"lastname\": \"Botha\",\n            \"email\": \"jay_botha@sampleemployee.com\",\n            \"start_date\": \"2022-06-17T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"63\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/32.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=27CIzho8mVd3rjU7wE0ucV26x1w%3D\",\n            \"phone\": \"857-990-9694\",\n            \"address\": \"8561 Roob Mall\",\n            \"job_title\": \"VP of Revenue\",\n            \"manager_id\": \"2fbf\",\n            \"department_id\": \"3ff4d64a\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"jay_botha@sampleemployee.com\"\n        },\n        {\n            \"id\": \"2fe6\",\n            \"firstname\": \"Guillermo\",\n            \"lastname\": \"Cormier\",\n            \"email\": \"guillermo_cormier@sampleemployee.com\",\n            \"start_date\": \"2021-12-17T00:00:00.000Z\",\n            \"state\": \"published\",\n            \"employee_number\": \"54\",\n            \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/demo/avatars/men/26.jpeg?AWSAccessKeyId=AKIAZ2DSJVUU35ZD65CF&Expires=1693593051&Signature=vc6qZmk8TdZ1ST64MWnwLlKMQtQ%3D\",\n            \"phone\": \"857-990-9725\",\n            \"address\": \"44448 Labadie Junction\",\n            \"job_title\": \"UI/UX Engineer\",\n            \"manager_id\": \"2fea\",\n            \"department_id\": \"3ff4d649\",\n            \"template_id\": null,\n            \"division_id\": null,\n            \"candidate_id\": null,\n            \"roles\": null,\n            \"legal_entity_id\": null,\n            \"work_schedule_id\": null,\n            \"work_email\": \"guillermo_cormier@sampleemployee.com\"\n        }\n    ]\n}"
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