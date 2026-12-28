---
updatedAt: 2026-04-23T10:44:20.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /employees/orgchart

Returns org chart nodes for the account. Required scope: `r_employees`.

> 🚧 This endpoint uses the `r_employees` scope, which must be enabled through the Integrations section found within the Settings menu.

Returns the account's org chart as a flat array of nodes. Each node carries the employee's `content`, a `parent_id` pointing to its manager and a `direct_reports_count` for the nodes whose children have been loaded at the requested level.

## Navigation modes

The shape of the response depends on which query parameters are supplied:

| Parameters                                 | Response                                                                                                                                                                                      |
| :----------------------------------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| *(none)*                                   | Top-level employees (those with no manager) plus their first-level direct reports.                                                                                                            |
| `employee_id`                              | The direct reports of `employee_id`.                                                                                                                                                          |
| `employee_id`, `include_manager=true`      | The employee referenced by `employee_id`, its manager and its direct reports.                                                                                                                 |
| `legal_entity_ids` and/or `department_ids` | Every employee that matches the filters across the whole chart. `content.filler_node` is `true` for ancestors that are included only to preserve the hierarchy path to a matching descendant. |

`include_manager=true` requires `employee_id`.

## Employee visibility

Published employees are always included. Draft employees appear only when they have a manager; top-level drafts (no manager) are hidden. When a published employee's direct and indirect managers are all in `draft`, the employee is reattached to the root of the chart — its `parent_id` becomes `null` in the response.

## Results

```json
[
  {
    "id": "2fce",
    "name": "Jane Boss",
    "avatar_url": "https://officedroid-hris.s3.amazonaws.com/avatars/jane.jpeg",
    "content": {
      "id": "2fce",
      "name": "Jane Boss",
      "avatar": "https://officedroid-hris.s3.amazonaws.com/avatars/jane.jpeg",
      "initials": "JB",
      "title": "VP Engineering",
      "state": "published",
      "department": "Engineering",
      "entity": "Acme Corp",
      "email": "jane@acme.com",
      "employee_number": "EMP001",
      "hire_date": "2021-10-08T00:00:00.000Z",
      "division": "Product",
      "manager": "John CEO"
    },
    "parent_id": "2fbc",
    "direct_reports_count": 3
  },
  {
    "id": "2fb6",
    "name": "Bob Lead",
    "avatar_url": "https://officedroid-hris.s3.amazonaws.com/avatars/bob.jpeg",
    "content": {
      "id": "2fb6",
      "name": "Bob Lead",
      "avatar": "https://officedroid-hris.s3.amazonaws.com/avatars/bob.jpeg",
      "initials": "BL",
      "title": "Tech Lead",
      "state": "published",
      "department": "Engineering",
      "entity": "Acme Corp",
      "email": "bob@acme.com",
      "employee_number": "EMP042",
      "hire_date": "2022-06-17T00:00:00.000Z",
      "division": "Product",
      "manager": "Jane Boss"
    },
    "parent_id": "2fce",
    "direct_reports_count": 0
  }
]
```

Each node has the following keys:

| key                    | type              | description                                                                                        |
| :--------------------- | :---------------- | :------------------------------------------------------------------------------------------------- |
| id                     | `string`          | SPI key of the employee                                                                            |
| name                   | `string`          | Full name of the employee                                                                          |
| avatar\_url            | `string \| null`  | URL of the employee's avatar                                                                       |
| parent\_id             | `string \| null`  | SPI key of the employee's manager, or `null` at the top of the tree                                |
| direct\_reports\_count | `integer \| null` | Number of direct reports. Returned only for nodes whose children are loaded at the requested level |
| content                | `object`          | Employee payload (see below)                                                                       |

Each `content` object has the following keys:

| key              | type             | description                                                                                                                                                                 |
| :--------------- | :--------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id               | `string`         | SPI key of the employee                                                                                                                                                     |
| name             | `string`         | Full name of the employee                                                                                                                                                   |
| avatar           | `string \| null` | Avatar URL. Falls back to the CSV-import avatar when no primary avatar is set                                                                                               |
| initials         | `string`         | Initials derived from the employee's name                                                                                                                                   |
| title            | `string`         | Job title                                                                                                                                                                   |
| state            | `string`         | Employee state — `draft`, `published` or `inactive`                                                                                                                         |
| department       | `string \| null` | Name of the department                                                                                                                                                      |
| entity           | `string \| null` | Name of the legal entity                                                                                                                                                    |
| email            | `string \| null` | Work email                                                                                                                                                                  |
| employee\_number | `string \| null` | Employee number                                                                                                                                                             |
| hire\_date       | `string \| null` | Start date (ISO 8601)                                                                                                                                                       |
| division         | `string \| null` | Division label                                                                                                                                                              |
| manager          | `string \| null` | Full name of the employee's manager                                                                                                                                         |
| filler\_node     | `boolean`        | Only present when `legal_entity_ids` or `department_ids` filters are applied. `true` when the node is included only to preserve the hierarchy path to a matching descendant |

## Error responses

| Status  | Condition                                                                                           |
| :------ | :-------------------------------------------------------------------------------------------------- |
| **400** | Invalid query parameters (e.g. `include_manager=true` without `employee_id`)                        |
| **403** | Missing required scope `r_employees`, or the account does not have permission to view the org chart |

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
    "/employees/orgchart": {
      "get": {
        "summary": "/employees/orgchart",
        "description": "Returns org chart nodes for the account. Required scope: `r_employees`. Supports account tokens.\n\nEach node contains an employee `content` payload, its `parent_id` (the manager's SPI key), and `direct_reports_count` (loaded only at the currently requested level).\n\nWhen no filters and no `employee_id` are provided, the response contains top-level employees (those without a manager) together with their first-level direct reports. Provide `employee_id` to return the direct reports of a specific employee, optionally with `include_manager=true` to also receive the employee itself and its manager. Providing `legal_entity_ids` or `department_ids` returns every employee that matches the filters across the entire chart (no pagination level is applied).",
        "operationId": "employees-orgchart",
        "parameters": [
          {
            "name": "legal_entity_ids",
            "in": "query",
            "description": "Filter by one or more legal entity identifiers (UUIDs or numeric ids). Use `-1` to match employees without a legal entity.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "department_ids",
            "in": "query",
            "description": "Filter by one or more department SPI keys.",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "employee_id",
            "in": "query",
            "description": "SPI key of the employee whose direct reports should be returned. Required when `include_manager` is `true`.",
            "schema": {
              "type": "string"
            }
          },
          {
            "name": "include_manager",
            "in": "query",
            "description": "When `true`, the response also includes the employee referenced by `employee_id` and its manager. Requires `employee_id`.",
            "schema": {
              "type": "boolean"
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
                    "value": "[\n  {\n    \"id\": \"2fce\",\n    \"name\": \"Jane Boss\",\n    \"avatar_url\": \"https://officedroid-hris.s3.amazonaws.com/avatars/jane.jpeg\",\n    \"content\": {\n      \"id\": \"2fce\",\n      \"name\": \"Jane Boss\",\n      \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/avatars/jane.jpeg\",\n      \"initials\": \"JB\",\n      \"title\": \"VP Engineering\",\n      \"state\": \"published\",\n      \"department\": \"Engineering\",\n      \"entity\": \"Acme Corp\",\n      \"email\": \"jane@acme.com\",\n      \"employee_number\": \"EMP001\",\n      \"hire_date\": \"2021-10-08T00:00:00.000Z\",\n      \"division\": \"Product\",\n      \"manager\": \"John CEO\"\n    },\n    \"parent_id\": \"2fbc\",\n    \"direct_reports_count\": 3\n  },\n  {\n    \"id\": \"2fb6\",\n    \"name\": \"Bob Lead\",\n    \"avatar_url\": \"https://officedroid-hris.s3.amazonaws.com/avatars/bob.jpeg\",\n    \"content\": {\n      \"id\": \"2fb6\",\n      \"name\": \"Bob Lead\",\n      \"avatar\": \"https://officedroid-hris.s3.amazonaws.com/avatars/bob.jpeg\",\n      \"initials\": \"BL\",\n      \"title\": \"Tech Lead\",\n      \"state\": \"published\",\n      \"department\": \"Engineering\",\n      \"entity\": \"Acme Corp\",\n      \"email\": \"bob@acme.com\",\n      \"employee_number\": \"EMP042\",\n      \"hire_date\": \"2022-06-17T00:00:00.000Z\",\n      \"division\": \"Product\",\n      \"manager\": \"Jane Boss\"\n    },\n    \"parent_id\": \"2fce\",\n    \"direct_reports_count\": 0\n  }\n]"
                  }
                },
                "schema": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "properties": {
                      "id": {
                        "type": "string",
                        "description": "SPI key of the employee",
                        "example": "2fce"
                      },
                      "name": {
                        "type": "string",
                        "description": "Full name of the employee",
                        "example": "Jane Boss"
                      },
                      "avatar_url": {
                        "type": "string",
                        "nullable": true,
                        "description": "URL of the employee's avatar image"
                      },
                      "parent_id": {
                        "type": "string",
                        "nullable": true,
                        "description": "SPI key of the employee's manager (the node's parent in the org chart), or `null` at the top of the tree"
                      },
                      "direct_reports_count": {
                        "type": "integer",
                        "nullable": true,
                        "description": "Number of direct reports for this employee. Present only for nodes whose children are loaded at the requested level.",
                        "example": 3
                      },
                      "content": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "2fce"
                          },
                          "name": {
                            "type": "string",
                            "example": "Jane Boss"
                          },
                          "avatar": {
                            "type": "string",
                            "nullable": true,
                            "description": "URL of the employee's avatar (falls back to the CSV-import avatar when no primary avatar is set)"
                          },
                          "initials": {
                            "type": "string",
                            "example": "JB"
                          },
                          "title": {
                            "type": "string",
                            "description": "Job title of the employee",
                            "example": "VP Engineering"
                          },
                          "state": {
                            "type": "string",
                            "description": "Employee state. One of: `draft`, `published`, `inactive`.",
                            "example": "published"
                          },
                          "department": {
                            "type": "string",
                            "nullable": true,
                            "description": "Name of the department the employee belongs to"
                          },
                          "entity": {
                            "type": "string",
                            "nullable": true,
                            "description": "Name of the legal entity the employee is assigned to"
                          },
                          "email": {
                            "type": "string",
                            "nullable": true,
                            "description": "Work email of the employee"
                          },
                          "employee_number": {
                            "type": "string",
                            "nullable": true,
                            "description": "Employee number as used for payroll or HR tracking"
                          },
                          "hire_date": {
                            "type": "string",
                            "nullable": true,
                            "description": "Employee start date (ISO 8601)"
                          },
                          "division": {
                            "type": "string",
                            "nullable": true,
                            "description": "Label of the division the employee is part of"
                          },
                          "manager": {
                            "type": "string",
                            "nullable": true,
                            "description": "Full name of the employee's manager"
                          },
                          "filler_node": {
                            "type": "boolean",
                            "description": "Only returned when `legal_entity_ids` or `department_ids` filters are applied. `true` when the node is included only to preserve the hierarchy path to a matching descendant and does not itself match the filters."
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          },
          "403": {
            "description": "403",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\"error\": \"Missing required scope r_employees\"}"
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