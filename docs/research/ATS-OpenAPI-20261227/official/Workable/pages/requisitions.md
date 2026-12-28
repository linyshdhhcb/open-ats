---
updatedAt: 2025-12-11T09:35:07.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /requisitions

Returns a collection of your account requisitions. Required scope: `r_requisitions`. Accessible with all token types for accounts with Hiring Plan.

> 📘 Timestamp parameters input format
>
> Supported input formats for the timestamp fields `created_after` & `updated_after` are:
>
> * [ISO8601](https://en.wikipedia.org/?title=ISO_8601) e.g. 20150708T115616Z
> * Unix time (e.g. 1436356721)

## Results

Calling the `/requisitions` endpoint will return a collection of the defined `requisitions` sorted by the time inserted on system, in ascending order (older requisitions come first).

By default results are limited to **50**. The limit can be updated via the request parameter `limit`. The value specified cannot be more than **100**.

| key            | description                                                                                                       |
| :------------- | :---------------------------------------------------------------------------------------------------------------- |
| `requisitions` | array of the requisitions                                                                                         |
| `paging`       | Includes the `next` URL pointing to the next results page, in case there are more results than the provided limit |

Each `requisition` will have the following keys:

| key                         | type     | description                                                                                                                               |
| :-------------------------- | :------- | :---------------------------------------------------------------------------------------------------------------------------------------- |
| id                          | `string` | The requisition identifier                                                                                                                |
| code                        | `string` | The code of the requisition                                                                                                               |
| job                         | `object` | The job of the requisition                                                                                                                |
| job.id                      | `string` | The ID of the job                                                                                                                         |
| job.title                   | `string` | The title of the job                                                                                                                      |
| department                  | `object` | The department of the requisition                                                                                                         |
| department.id               | `string` | The ID of the department                                                                                                                  |
| department.name             | `string` | The name of the department                                                                                                                |
| location                    | `object` | The location of the requisition                                                                                                           |
| location.location\_str      | `string` | The string representation of the location                                                                                                 |
| location.country            | `string` | The country full name                                                                                                                     |
| location.country\_code      | `string` | The 2-letter ISO code of the country                                                                                                      |
| location.region             | `string` | The region of the location                                                                                                                |
| location.region\_code       | `string` | The code of the region of the location                                                                                                    |
| location.city               | `string` | The city of the location                                                                                                                  |
| location.zip\_code          | `string` | The ZIP code of the location                                                                                                              |
| requester                   | `object` | The requester of the requisition                                                                                                          |
| requester.id                | `string` | The ID of the requester                                                                                                                   |
| requester.name              | `string` | The name of the requester                                                                                                                 |
| hiring\_manager             | `object` | The hiring manager of the requisition                                                                                                     |
| hiring\_manager.id          | `string` | The ID of the hiring manager                                                                                                              |
| hiring\_manager.name        | `string` | The name of the hiring manager                                                                                                            |
| owner                       | `object` | The owner of the requisition                                                                                                              |
| owner/id                    | `string` | The ID of the owner                                                                                                                       |
| owner/name                  | `string` | The name of the owner                                                                                                                     |
| plan\_date                  | `string` | The plan date of the requisition in `YYYY-MM-DD` format (ie `2022-01-31`)                                                                 |
| start\_date                 | `string` | The start date of the requisition in `YYYY-MM-DD` format (ie `2022-01-31`)                                                                |
| salary\_range               | `object` | The salary range of the requisition.                                                                                                      |
| salary\_range.from          | `number` | The minimum salary of the requisition                                                                                                     |
| salary\_range.to            | `number` | The maximum salary of the requisition                                                                                                     |
| salary\_range.frequency     | `string` | The frequency of the salary range. Can be one of hour, day, week, month, year.                                                            |
| salary\_range.currency\_iso | `string` | The 3-digit ISO code of the currency (ie 978 for EUR, 840 for USD).                                                                       |
| salary                      | `object` | The salary of the requisition. Only exists for filled requisitions.                                                                       |
| salary.amount               | `number` | The amount of the salary                                                                                                                  |
| salary.frequency            | `string` | The frequency of the salary range. Can be one of hour, day, week, month, year.                                                            |
| salary.currency\_iso        | `string` | The 3-digit ISO code of the currency (ie 978 for EUR, 840 for USD).                                                                       |
| candidate\_id               | `string` | The ID of the candidate. Only exists for filled and reserved requisitions.                                                                |
| employment\_type            | `string` | The employment type. Can be one of Full-time, Part-time, Contract, Temporary, Other.                                                      |
| reason                      | `string` | The reason for the requisition. Can be one of new\_hire, replacement, backfill.                                                           |
| state                       | `string` | The state of the requisition. Can be one of processing, draft, pending, approved, open, filled, rejected, cancelled, reserved, on\_hold.  |
| requisition\_attributes     | `array`  | The attributes of the requisition. For the keys of each requisition attribute check the table below.                                      |
| approval\_groups            | `array`  | The approval groups of the requisition, in the order of the approval workflow. For the keys of each approval group check the table below. |

Each `requisition_attributes` contains the following keys

<Table align={["left","left","left"]}>
  <thead>
    <tr>
      <th>
        key
      </th>

      <th>
        type
      </th>

      <th>
        description
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td>
        name
      </td>

      <td>
        `string`
      </td>

      <td>
        The name of the requisition attribute
      </td>
    </tr>

    <tr>
      <td>
        value.body
      </td>

      <td>
        `string`, `number` or `boolean`
      </td>

      <td>
        The value of the requisition attribute. It's type varies depending on the type of the requisition attribute:

        `string` if the type is of case short text, free text or date  
        `number` if the type is numeric  
        `boolean` if the type is boolean
      </td>
    </tr>

    <tr>
      <td>
        value.choices
      </td>

      <td>
        `array`
      </td>

      <td>
        Array of the labels of the selected choices
      </td>
    </tr>

    <tr>
      <td>
        data
      </td>

      <td>
        `object`
      </td>

      <td>
        The value data (only for salary requisition attributes)
      </td>
    </tr>

    <tr>
      <td>
        data.amount
      </td>

      <td>
        `number`
      </td>

      <td>
        The amount of salary
      </td>
    </tr>

    <tr>
      <td>
        data.frequency
      </td>

      <td>
        `string`
      </td>

      <td>
        The frequency of the salary. Can be one of hour, day, week, month, year.
      </td>
    </tr>

    <tr>
      <td>
        data.currency_iso
      </td>

      <td>
        `string`
      </td>

      <td>
        The 3-digits ISO code of the currency (ie 978 for EUR, 840 for USD).
      </td>
    </tr>
  </tbody>
</Table>

Each approval group contains the following keys

| key                | type     | description                                                                                                                                                                                                                     |
| :----------------- | :------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| id                 | `string` | The approval group identifier                                                                                                                                                                                                   |
| approvers          | `array`  | Array of the approvers of the approval group for the specific requisition. For groups with a decision (positive or negative), only that approver will be present. For groups without a decision, all the approvers will appear. |
| approvers.id       | `string` | The identifier of the approver                                                                                                                                                                                                  |
| approvers.name     | `string` | The name of the approver                                                                                                                                                                                                        |
| approvers.decision | `string` | The decision of the approver (only if the approver has submitted a decision). If present, it is one of `approved`, `rejected`.                                                                                                  |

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
      "get": {
        "summary": "/requisitions",
        "description": "Returns a collection of your account requisitions. Required scope: `r_requisitions`. Accessible with all token types for accounts with Hiring Plan.",
        "operationId": "requisitions",
        "parameters": [
          {
            "name": "state",
            "in": "query",
            "description": "Returns requisitions with the current state. Possible values (processing, draft, pending, approved, open, filled, rejected, cancelled, reserved, on_hold).",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "job_id",
            "in": "query",
            "description": "Returns requisitions for the job with the specified ID.",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "plan_date_from",
            "in": "query",
            "description": "Returns requisitions with plan date after the specified month. Format is YYYY-MM (example: 2022-01).",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "plan_date_to",
            "in": "query",
            "description": "Returns requisitions with plan date before the specified month. Format is YYYY-MM (example: 2022-12).",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "limit",
            "in": "query",
            "description": "Specifies the number of requisitions to try and retrieve per page (optional)",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 50
            }
          },
          {
            "name": "since_id",
            "in": "query",
            "description": "Returns results with an ID greater than or equal to the specified ID. (optional)",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "max_id",
            "in": "query",
            "description": "Returns results with an ID less than or equal to the specified ID. (optional)",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "created_after",
            "in": "query",
            "description": "Returns results created after the specified timestamp. (optional)",
            "schema": {
              "type": "string",
              "format": "date-time"
            }
          },
          {
            "name": "updated_after",
            "in": "query",
            "description": "Returns results updated after the specified timestamp.",
            "schema": {
              "type": "string",
              "format": "date-time"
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