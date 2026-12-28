---
updatedAt: 2026-04-15T15:12:32.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /requisitions

Creates a requisition. Required scope: `w_requisitions`. For accounts with Hiring Plan.

<br />

## Request

An example of the request body:

```json
{
  "job_id": "AbC123",
  "department_id": "dEf456",
  "owner_id": "gHi789",
  "hiring_manager_id": "jKl012",
  "code": { "value": "REQ-001" },
  "employment_type": "Full-time",
  "reason": "new_hire",
  "plan_date": "2026-06",
  "requisition_attributes": [
    { "slug": "cost_center", "value": "Engineering" },
    { "slug": "hiring_reason", "value": "Replacement" },
    { "slug": "budget", "value": { "amount": "75000", "frequency": "annual", "currency": "USD" } },
    { "slug": "required_skills", "value": [1, 2, 3] }
  ]
}
```

##

## Results

Calling the `/requisitions` endpoint will return the full requisition JSON object.

The object will have the following keys:

| key                         | type             | description                                                                                                                               |
| :-------------------------- | :--------------- | :---------------------------------------------------------------------------------------------------------------------------------------- |
| id                          | `string`         | The requisition identifier                                                                                                                |
| code                        | `string`         | The code of the requisition                                                                                                               |
| job                         | `object`         | The job of the requisition                                                                                                                |
| job.id                      | `string`         | The ID of the job                                                                                                                         |
| job.title                   | `string`         | The title of the job                                                                                                                      |
| department                  | `object`         | The department of the requisition                                                                                                         |
| department.id               | `string`         | The ID of the department                                                                                                                  |
| department.name             | `string`         | The name of the department                                                                                                                |
| location                    | `object`         | The location of the requisition                                                                                                           |
| location.location\_str      | `string`         | The string representation of the location                                                                                                 |
| location.country            | `string`         | The country full name                                                                                                                     |
| location.country\_code      | `string`         | The 2-letter ISO code of the country                                                                                                      |
| location.region             | `string`         | The region of the location                                                                                                                |
| location.region\_code       | `string`         | The code of the region of the location                                                                                                    |
| location.city               | `string`         | The city of the location                                                                                                                  |
| location.zip\_code          | `string`         | The ZIP code of the location                                                                                                              |
| requester                   | `object`         | The requester of the requisition                                                                                                          |
| requester.id                | `string`         | The ID of the requester                                                                                                                   |
| requester.name              | `string`         | The name of the requester                                                                                                                 |
| hiring\_manager             | `object`         | The hiring manager of the requisition                                                                                                     |
| hiring\_manager.id          | `string`         | The ID of the hiring manager                                                                                                              |
| hiring\_manager.name        | `string`         | The name of the hiring manager                                                                                                            |
| owner                       | `object`         | The owner of the requisition                                                                                                              |
| owner.id                    | `string`         | The ID of the owner                                                                                                                       |
| owner.name                  | `string`         | The name of the owner                                                                                                                     |
| plan\_date                  | `string`         | The plan date of the requisition in `YYYY-MM-DD` format (ie `2022-01-31`)                                                                 |
| start\_date                 | `string`         | The start date of the requisition in `YYYY-MM-DD` format (ie `2022-01-31`)                                                                |
| salary\_range               | `object`         | The salary range of the requisition.                                                                                                      |
| salary\_range.from          | `number`         | The minimum salary of the requisition                                                                                                     |
| salary\_range.to            | `number`         | The maximum salary of the requisition                                                                                                     |
| salary\_range.frequency     | `string`         | The frequency of the salary range. Can be one of hour, day, week, month, year.                                                            |
| salary\_range.currency\_iso | `string`         | The 3-digit ISO code of the currency (ie 978 for EUR, 840 for USD).                                                                       |
| salary                      | `object`         | The salary of the requisition. Only exists for filled requisitions.                                                                       |
| salary.amount               | `number`         | The amount of the salary                                                                                                                  |
| salary.frequency            | `string`         | The frequency of the salary range. Can be one of hour, day, week, month, year.                                                            |
| salary.currency\_iso        | `string`         | The 3-digit ISO code of the currency (ie 978 for EUR, 840 for USD).                                                                       |
| candidate\_id               | `string`         |                                                                                                                                           |
| employment\_type            | `string`         | The employment type. Can be one of Full-time, Part-time, Contract, Temporary, Other.                                                      |
| reason                      | `string`         | The reason for the requisition. Can be one of new\_hire, replacement, backfill.                                                           |
| state                       | `string`         | The state of the requisition. Can be one of processing, draft, pending, approved, open, filled, rejected, cancelled, reserved, on\_hold.  |
| requisition\_attributes     | `array (object)` | The attributes of the requisition. For the keys of each requisition attribute check the table below.                                      |
| approval\_groups            | `array`          | The approval groups of the requisition, in the order of the approval workflow. For the keys of each approval group check the table below. |

Each `requisition_attribute` contains the following keys

<HTMLBlock>{`
<table style="width: 100%; border-collapse: collapse;">
<thead>
<tr>
  <th style="border: 1px solid #ddd; padding: 8px;">key</th>
  <th style="border: 1px solid #ddd; padding: 8px;">type</th>
  <th style="border: 1px solid #ddd; padding: 8px;">description</th>
</tr>
</thead>
<tbody>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>name</p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>string</code></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>The name of the requisition attribute</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>value.body</p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>string</code>, <code>number</code> or <code>boolean</code></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>The value of the requisition attribute. It&#39;s type varies depending on the type of the requisition attribute:  </p>
<p><code>string</code> if the type is of case short text, free text or date<br><code>number</code> if the type is numeric<br><code>boolean</code> if the type is boolean</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>value.choices</p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>array</code></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>Array of the labels of the selected choices</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>data</p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>object</code></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>The value data (only for salary requisition attributes)</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>data.amount</p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>number</code></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>The amount of salary</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>data.frequency</p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>string</code></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>The frequency of the salary. Can be one of hour, day, week, month, year.</p>
</td>
</tr>
<tr>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>data.currency_iso</p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p><code>string</code></p>
</td>
  <td style="border: 1px solid #ddd; padding: 8px;"><p>The 3-letter ISO code of the currency (ie EUR, USD).</p>
</td>
</tr>
</tbody>
</table>
`}</HTMLBlock>

Each `approval group` contains the following keys

| key                | type     | description                                                                                                                                                                                                                     |
| :----------------- | :------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| id                 | `string` | The approval group identifier                                                                                                                                                                                                   |
| approvers          | `array`  | Array of the approvers of the approval group for the specific requisition. For groups with a decision (positive or negative), only that approver will be present. For groups without a decision, all the approvers will appear. |
| approvers.id       | `string` | The identifier of the approver                                                                                                                                                                                                  |
| approvers.name     | `string` | The name of the approver                                                                                                                                                                                                        |
| approvers.decision | `string` | The decision of the approver (only if the approver has submitted a decision). If present, it is one of `approved`, `rejected`.                                                                                                  |

***

### Clarifications on Body Parameters

**Mandatory fields**\
In addition to the mandatory fields described here, please review your hiring plan settings and take appropriate action regarding the required fields.

**Custom Attributes**\
To utilize custom attributes, use the dynamic variable `{custom_attr_slug}`. You can include multiple custom attributes by specifying the slug as the parameter name and assigning it the corresponding value.

### General Clarifications

**Create Approved Requisitions**\
To create approved requisitions, your approval workflow must include the requester of the action as an approver.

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
    "/requisitions": {
      "post": {
        "summary": "/requisitions",
        "description": "Creates a requisition. Required scope: `w_requisitions`. For accounts with Hiring Plan.",
        "operationId": "requisitions-post",
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "code",
                  "owner_id",
                  "member_id",
                  "hiring_manager_id",
                  "job_title",
                  "plan_date"
                ],
                "properties": {
                  "code": {
                    "type": "object",
                    "description": "The code of the requisition",
                    "properties": {
                      "value": {
                        "type": "string"
                      }
                    }
                  },
                  "owner_id": {
                    "type": "string",
                    "description": "The ID of the owner"
                  },
                  "member_id": {
                    "type": "string",
                    "description": "The ID of the creator (required in account access tokens)"
                  },
                  "hiring_manager_id": {
                    "type": "string",
                    "description": "The ID of the hiring manager"
                  },
                  "job_id": {
                    "type": "string",
                    "description": "The ID of the job"
                  },
                  "job_title": {
                    "type": "string",
                    "description": "The title of the job"
                  },
                  "department_id": {
                    "type": "string",
                    "description": "The ID of the department"
                  },
                  "country_code": {
                    "type": "string",
                    "description": "The 2-letter ISO code of the country"
                  },
                  "state_code": {
                    "type": "string",
                    "description": "The state of the location"
                  },
                  "city": {
                    "type": "string",
                    "description": "The city of the location"
                  },
                  "subregion": {
                    "type": "string",
                    "description": "The subregion of the location"
                  },
                  "coords": {
                    "type": "string",
                    "description": "The coordinations of the location"
                  },
                  "location_string": {
                    "type": "string",
                    "description": "The string representation of the location"
                  },
                  "employment_type": {
                    "type": "string",
                    "description": "The employment type. Can be one of Full-time, Part-time, Contract, Temporary, Other."
                  },
                  "experience": {
                    "type": "string",
                    "description": "The experience. Can be one of Not Applicable, Internship, Entry Level, Associate, Mid-senior Level, Director, Executive"
                  },
                  "salary_from": {
                    "type": "string",
                    "description": "The lower boundary of the salary"
                  },
                  "salary_to": {
                    "type": "string",
                    "description": "The upper boundary of the salary"
                  },
                  "salary_currency": {
                    "type": "string",
                    "description": "The currency of the salary"
                  },
                  "salary_frequency": {
                    "type": "string",
                    "description": "The frequency of the salary"
                  },
                  "reason": {
                    "type": "string",
                    "description": "The reason. Can be one of new_hire, replacement, backfill."
                  },
                  "notes": {
                    "type": "string",
                    "description": "The notes of the requisition"
                  },
                  "plan_date": {
                    "type": "string",
                    "description": "The plan date of the requisition"
                  },
                  "requisition_attributes": {
                    "type": "array",
                    "description": "",
                    "items": {
                      "properties": {
                        "name": {
                          "type": "string",
                          "description": "The name of the custom attribute"
                        },
                        "value": {
                          "type": "string",
                          "description": "The value of the custom attribute"
                        }
                      },
                      "type": "object"
                    }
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
                    "value": "{\n  \"requisitions\": [\n    {\n      \"id\": \"16d60890\",\n      \"code\": \"REQ101\",\n      \"job\": {\n        \"id\": \"23c47225\",\n        \"title\": \"Pilot\"\n      },\n      \"department\": {\n        \"id\": \"1ee2e1d2\",\n        \"name\": \"Flight\"\n      },\n      \"location\": {\n        \"location_str\": \"California, USA\",\n        \"country\": \"United States\",\n        \"country_code\": \"US\",\n        \"region\": \"California\",\n        \"region_code\": \"CA\",\n        \"city\": null,\n        \"zip_code\": null\n      },\n      \"hiring_manager\": {\n        \"id\": \"31169ee\",\n        \"name\": \"Jack Shephard\"\n      },\n      \"owner\": {\n        \"id\": \"2310f579\",\n        \"name\": \"John Locke\"\n      },\n      \"plan_date\": \"2022-12-31\",\n      \"start_date\": null,\n      \"salary_range\": {\n        \"from\": 60000,\n        \"to\": 80000,\n        \"frequency\": \"year\",\n        \"currency\": \"EUR\"\n      },\n      \"employment_type\": \"Full-time\",\n      \"reason\": \"replacement\",\n      \"state\": \"pending\",\n      \"requisition_attributes\": [\n        {\n          \"name\": \"Level\",\n          \"value\": {\n            \"body\": \"Senior\"\n          }\n        },\n        {\n          \"name\": \"Relocation Package?\",\n          \"value\": {\n            \"body\": true\n          }\n        },\n        {\n          \"name\": \"Shift\",\n          \"value\": {\n            \"choices\": [\n              \"Morning\"\n            ]\n          }\n        },\n        {\n          \"name\": \"Number of shares\",\n          \"value\": {\n            \"body\": 150\n          }\n        },\n        {\n          \"name\": \"Just a random date\",\n          \"value\": {\n            \"body\": \"2018-11-30\"\n          }\n        },\n        {\n          \"name\": \"The *real* reason\",\n          \"value\": {\n            \"body\": \"It was more of a spur of the moment thing. We don't really need another stranger bring a fresh perspective.\"\n          }\n        },\n        {\n          \"name\": \"T-Shirt colors\",\n          \"value\": {\n            \"choices\": [\n              \"Creamy White\",\n              \"Salmon Pink\"\n            ]\n          }\n        },\n        {\n          \"name\": \"Unofficial salary\",\n          \"value\": {\n            \"data\": {\n              \"amount\": 5000,\n              \"frequency\": \"month\",\n              \"currency_iso\": \"USD\"\n            }\n          }\n        }\n      ],\n      \"approval_groups\": [\n        {\n          \"id\": \"129cf872\",\n          \"approvers\": [\n            {\n              \"id\": \"15046d4c\",\n              \"name\": \"Kate Austen\",\n              \"decision\": \"approved\"\n            }\n          ]\n        },\n        {\n          \"id\": \"b95a6fa\",\n          \"approvers\": [\n            {\n              \"id\": \"2310f579\",\n              \"name\": \"John Locke\",\n              \"decision\": \"rejected\"\n            }\n          ]\n        }\n      ]\n    }\n  ]\n}\n"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "requisitions": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "16d60890"
                          },
                          "code": {
                            "type": "string",
                            "example": "REQ101"
                          },
                          "job": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "23c47225"
                              },
                              "title": {
                                "type": "string",
                                "example": "Pilot"
                              }
                            }
                          },
                          "department": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "1ee2e1d2"
                              },
                              "name": {
                                "type": "string",
                                "example": "Flight"
                              }
                            }
                          },
                          "location": {
                            "type": "object",
                            "properties": {
                              "location_str": {
                                "type": "string",
                                "example": "California, USA"
                              },
                              "country": {
                                "type": "string",
                                "example": "United States"
                              },
                              "country_code": {
                                "type": "string",
                                "example": "US"
                              },
                              "region": {
                                "type": "string",
                                "example": "California"
                              },
                              "region_code": {
                                "type": "string",
                                "example": "CA"
                              },
                              "city": {},
                              "zip_code": {}
                            }
                          },
                          "hiring_manager": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "31169ee"
                              },
                              "name": {
                                "type": "string",
                                "example": "Jack Shephard"
                              }
                            }
                          },
                          "owner": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "2310f579"
                              },
                              "name": {
                                "type": "string",
                                "example": "John Locke"
                              }
                            }
                          },
                          "plan_date": {
                            "type": "string",
                            "example": "2022-12-31"
                          },
                          "start_date": {},
                          "salary_range": {
                            "type": "object",
                            "properties": {
                              "from": {
                                "type": "integer",
                                "example": 60000,
                                "default": 0
                              },
                              "to": {
                                "type": "integer",
                                "example": 80000,
                                "default": 0
                              },
                              "frequency": {
                                "type": "string",
                                "example": "year"
                              },
                              "currency": {
                                "type": "string",
                                "example": "EUR"
                              }
                            }
                          },
                          "employment_type": {
                            "type": "string",
                            "example": "Full-time"
                          },
                          "reason": {
                            "type": "string",
                            "example": "replacement"
                          },
                          "state": {
                            "type": "string",
                            "example": "pending"
                          },
                          "requisition_attributes": {
                            "type": "array",
                            "items": {
                              "type": "object",
                              "properties": {
                                "name": {
                                  "type": "string",
                                  "example": "Level"
                                },
                                "value": {
                                  "type": "object",
                                  "properties": {
                                    "body": {
                                      "type": "string",
                                      "example": "Senior"
                                    }
                                  }
                                }
                              }
                            }
                          },
                          "approval_groups": {
                            "type": "array",
                            "items": {
                              "type": "object",
                              "properties": {
                                "id": {
                                  "type": "string",
                                  "example": "129cf872"
                                },
                                "approvers": {
                                  "type": "array",
                                  "items": {
                                    "type": "object",
                                    "properties": {
                                      "id": {
                                        "type": "string",
                                        "example": "15046d4c"
                                      },
                                      "name": {
                                        "type": "string",
                                        "example": "Kate Austen"
                                      },
                                      "decision": {
                                        "type": "string",
                                        "example": "approved"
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
          "404": {
            "description": "404",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\":\"Not found\"\n}"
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