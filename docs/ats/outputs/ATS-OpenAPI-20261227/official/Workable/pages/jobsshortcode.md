---
updatedAt: 2026-04-30T07:46:16.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode

Returns the details of the specified job. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the `jobs/:shortcode` will return the full job JSON object.

<Table align={["left","left","left"]}>
  <thead>
    <tr>
      <th style={{ textAlign: "left" }}>
        key
      </th>

      <th style={{ textAlign: "left" }}>
        type
      </th>

      <th style={{ textAlign: "left" }}>
        description
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td style={{ textAlign: "left" }}>
        id
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The job identifier
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        title
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The short title of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        full_title
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The full title of the job (title + code)
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        shortcode
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        System generated job code
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        code
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        Job code as defined in editor
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        state
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The job state. Possible values are `draft`, `published`, `closed`, `archived`. Where `closed` is a job used internally or confidentially
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        confidential
      </td>

      <td style={{ textAlign: "left" }}>
        `boolean`
      </td>

      <td style={{ textAlign: "left" }}>
        Indicates if this job is confidential
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        department
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The job department as defined in job editor
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        url
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        short URL to the job page
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        application_url
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        URL to the job application form
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        shortlink
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        short URL to the job page
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        workplace_type
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The workplace type. Possible values are `on_site`, `hybrid` and `remote`.
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location
      </td>

      <td style={{ textAlign: "left" }}>
        `object`
      </td>

      <td style={{ textAlign: "left" }}>
        Location of the job. When _`advertise elsewhere`_ is used  it contains the _`advertise location`_. When _`advertise elsewhere`_ is not used, it contains the _`primary location`_ of the job as defined in the job editor.
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/country
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The country name as defined in job editor
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/country_code
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The two digit country code
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/region
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The region as defined in job editor
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/region_code
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The two digit region code
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/city
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The city as defined in job editor
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/zip_code
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The zip code as defined in job editor
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/telecommuting
      </td>

      <td style={{ textAlign: "left" }}>
        `boolean`
      </td>

      <td style={{ textAlign: "left" }}>
        True if job is telecommuting
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/workplace_type
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The workplace type. Possible values are `on_site`,`hybrid`,`remote`. Superset to telecommuting property.
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        locations
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        All  `locations` of the job as defined in job editor. First entry matches the _`primary location`_ of the job, as defined in job editor

        _For the keys of each location entry, please check the table below._

        * _Note_*: _Will not contain entries for older`draft`, `archived` and `closed` jobs, until they have a `state transition`_
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        created_at
      </td>

      <td style={{ textAlign: "left" }}>
        `timestamp`
      </td>

      <td style={{ textAlign: "left" }}>
        The timestamp the job was created
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        updated_at
      </td>

      <td style={{ textAlign: "left" }}>
        `timestamp`
      </td>

      <td style={{ textAlign: "left" }}>
        The timestamp the job last updated
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        full_description
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        Description + requirements + benefits
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        description
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The description of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        requirements
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The requirements section of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        benefits
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The benefits section of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        employment_type
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The employment type of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        industry
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The job's industry
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        function
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The job's function
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The experience required for the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        education
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The education level required for the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        keywords
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        The keywords of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        salary/salary_from
      </td>

      <td style={{ textAlign: "left" }}>
        `integer`
      </td>

      <td style={{ textAlign: "left" }}>
        The lower bound of the salary
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        salary/salary_to
      </td>

      <td style={{ textAlign: "left" }}>
        `integer`
      </td>

      <td style={{ textAlign: "left" }}>
        The upper bound of the salary
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        salary/salary_currency
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The ISO code of the salary currency
      </td>
    </tr>
  </tbody>
</Table>

Each `location` in `locations` will have the following keys:

| key           | type      | description                                                                               |
| :------------ | :-------- | :---------------------------------------------------------------------------------------- |
| country\_code | `string`  | The two digit country code                                                                |
| country\_name | `string`  | The country name as defined in job editor                                                 |
| state\_code   | `string`  | The two digit state code                                                                  |
| subregion     | `string`  | The subregion as defined in job editor                                                    |
| zip\_code     | `string`  | The zip code as defined in job editor                                                     |
| city          | `string`  | The city as defined in job editor                                                         |
| coords        | `string`  | The coordinates of the location, if exist                                                 |
| hidden        | `boolean` | The indication if the location is **hidden** in `Careers Pages`, as defined in job editor |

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
    "/jobs/{shortcode}": {
      "get": {
        "summary": "/jobs/:shortcode",
        "description": "Returns the details of the specified job. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "jobsshortcode",
        "parameters": [
          {
            "name": "shortcode",
            "in": "path",
            "description": "The job's shortcode",
            "required": true,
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
                    "value": "{\n  \"id\": \"167636b1\",\n  \"title\": \"Office Manager\",\n  \"full_title\": \"Office Manager - US/4/OM\",\n  \"shortcode\": \"GROOV005\",\n  \"code\": \"US/4/OM\",\n  \"state\": \"published\",\n  \"department\": \"Administration\",\n  \"url\": \"https://groove-tech.lvh.me:3000/jobs/376844767\",\n  \"application_url\": \"https://groove-tech.lvh.me:3000/jobs/376844767/candidates/new\",\n  \"shortlink\": \"https://groove-tech.lvh.me:3000/j/GROOV005\",\n  \"location\": {\n    \"country\": \"United States\",\n    \"country_code\": \"US\",\n    \"region\": \"Illinois\",\n    \"region_code\": \"IL\",\n    \"city\": \"Chicago\",\n    \"zip_code\": \"60290\",\n    \"telecommuting\": false\n  },\n  \"created_at\": \"2015-06-08T00:00:00Z\",\n  \"full_description\": \"<p>We are looking for an Office Manager to organize and coordinate office operations and procedures, in order to ensure organizational effectiveness, efficiency and safety.The ideal candidate will be experienced in handling a wide range of administrative and executive support related tasks and will be able to work independently with little or no supervision. This person must be exceedingly well organized, flexible and enjoy the administrative challenges of supporting an office of diverse people.</p> <p>Responsibilities:<ul> <li>Serve as the point person for maintenance, mailing, shopping, supplies, equipment, bills, and errands</li> <li>Organize and schedule meetings and appointments</li> <li>Partner with HR to maintain office policies as necessary</li> <li>Organize office operations and proceduresCoordinate with IT department on all office equipment</li> <li>Manage relationships with vendors, service providers, and landlord, ensuring that all items are invoiced and paid on time</li> <li>Manage contract and price negotiations with office vendors, service providers and office lease</li> <li>Manage office G&A budget, ensure accurate and timely reporting</li> <li>Provide general support to visitors</li> </ul></p><p><strong>Requirements</strong></p><ul> <li>4+ years of office management, administrative or assistant experience</li> <li>Knowledge of office management systems and procedures</li> <li>Excellent time management skills and ability to multi-task and prioritize work</li> <li>Attention to detail and problem solving skills</li> <li>Excellent written and verbal communication skills</li> <li>Strong organizational and planning skills</li> <li>Proficiency in MS Office</li> </ul><p><strong>Benefits</strong></p><ul>\\\\\\n //<li>Great opportunities for career development</li> <li>All your equipment provided including a laptop</li> <li>Increasing vacation days with each year of employment</li> </ul>\",\n  \"description\": \" <p>We are looking for an Office Manager to organize and coordinate office operations and procedures, in order to ensure organizational effectiveness, efficiency and safety.The ideal candidate will be experienced in handling a wide range of administrative and executive support related tasks and will be able to work independently with little or no supervision. This person must be exceedingly well organized, flexible and enjoy the administrative challenges of supporting an office of diverse people.</p> <p>Responsibilities:<ul> <li>Serve as the point person for maintenance, mailing, shopping, supplies, equipment, bills, and errands</li> <li>Organize and schedule meetings and appointments</li> <li>Partner with HR to maintain office policies as necessary</li> <li>Organize office operations and proceduresCoordinate with IT department on all office equipment</li> <li>Manage relationships with vendors, service providers, and landlord, ensuring that all items are invoiced and paid on time</li> <li>Manage contract and price negotiations with office vendors, service providers and office lease</li> <li>Manage office G&A budget, ensure accurate and timely reporting</li> <li>Provide general support to visitors</li> </ul></p>\",\n  \"requirements\": \"<ul> <li>4+ years of office management, administrative or assistant experience</li> <li>Knowledge of office management systems and procedures</li> <li>Excellent time management skills and ability to multi-task and prioritize work</li> <li>Attention to detail and problem solving skills</li> <li>Excellent written and verbal communication skills</li> <li>Strong organizational and planning skills</li> <li>Proficiency in MS Office</li> </ul>\",\n  \"benefits\": \"<ul> <li>Great opportunities for career development</li> <li>All your equipment provided including a laptop</li> <li>Increasing vacation days with each year of employment</li> </ul>\",\n  \"employment_type\": \"Full-time\",\n  \"industry\": \"Business Supplies and equipment\",\n  \"function\": \"Administrative\",\n  \"experience\": \"Associate\",\n  \"education\": \"High School or equivalent\",\n  \"keywords\": [\"manager\", \"administrative\"],\n  \"salary\": {\n        \"salary_from\": 10000,\n        \"salary_to\": 20000,\n        \"salary_currency\": \"eur\"\n   }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "example": "167636b1"
                    },
                    "title": {
                      "type": "string",
                      "example": "Office Manager"
                    },
                    "full_title": {
                      "type": "string",
                      "example": "Office Manager - US/4/OM"
                    },
                    "shortcode": {
                      "type": "string",
                      "example": "GROOV005"
                    },
                    "code": {
                      "type": "string",
                      "example": "US/4/OM"
                    },
                    "state": {
                      "type": "string",
                      "example": "published"
                    },
                    "department": {
                      "type": "string",
                      "example": "Administration"
                    },
                    "url": {
                      "type": "string",
                      "example": "https://groove-tech.lvh.me:3000/jobs/376844767"
                    },
                    "application_url": {
                      "type": "string",
                      "example": "https://groove-tech.lvh.me:3000/jobs/376844767/candidates/new"
                    },
                    "shortlink": {
                      "type": "string",
                      "example": "https://groove-tech.lvh.me:3000/j/GROOV005"
                    },
                    "location": {
                      "type": "object",
                      "properties": {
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
                          "example": "Illinois"
                        },
                        "region_code": {
                          "type": "string",
                          "example": "IL"
                        },
                        "city": {
                          "type": "string",
                          "example": "Chicago"
                        },
                        "zip_code": {
                          "type": "string",
                          "example": "60290"
                        },
                        "telecommuting": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        }
                      }
                    },
                    "created_at": {
                      "type": "string",
                      "example": "2015-06-08T00:00:00Z",
                      "format": "date-time"
                    },
                    "updated_at": {
                      "type": "string",
                      "format": "date-time"
                    },
                    "full_description": {
                      "type": "string",
                      "example": "<p>We are looking for an Office Manager to organize and coordinate office operations and procedures, in order to ensure organizational effectiveness, efficiency and safety.The ideal candidate will be experienced in handling a wide range of administrative and executive support related tasks and will be able to work independently with little or no supervision. This person must be exceedingly well organized, flexible and enjoy the administrative challenges of supporting an office of diverse people.</p> <p>Responsibilities:<ul> <li>Serve as the point person for maintenance, mailing, shopping, supplies, equipment, bills, and errands</li> <li>Organize and schedule meetings and appointments</li> <li>Partner with HR to maintain office policies as necessary</li> <li>Organize office operations and proceduresCoordinate with IT department on all office equipment</li> <li>Manage relationships with vendors, service providers, and landlord, ensuring that all items are invoiced and paid on time</li> <li>Manage contract and price negotiations with office vendors, service providers and office lease</li> <li>Manage office G&A budget, ensure accurate and timely reporting</li> <li>Provide general support to visitors</li> </ul></p><p><strong>Requirements</strong></p><ul> <li>4+ years of office management, administrative or assistant experience</li> <li>Knowledge of office management systems and procedures</li> <li>Excellent time management skills and ability to multi-task and prioritize work</li> <li>Attention to detail and problem solving skills</li> <li>Excellent written and verbal communication skills</li> <li>Strong organizational and planning skills</li> <li>Proficiency in MS Office</li> </ul><p><strong>Benefits</strong></p><ul>\\\n //<li>Great opportunities for career development</li> <li>All your equipment provided including a laptop</li> <li>Increasing vacation days with each year of employment</li> </ul>"
                    },
                    "description": {
                      "type": "string",
                      "example": " <p>We are looking for an Office Manager to organize and coordinate office operations and procedures, in order to ensure organizational effectiveness, efficiency and safety.The ideal candidate will be experienced in handling a wide range of administrative and executive support related tasks and will be able to work independently with little or no supervision. This person must be exceedingly well organized, flexible and enjoy the administrative challenges of supporting an office of diverse people.</p> <p>Responsibilities:<ul> <li>Serve as the point person for maintenance, mailing, shopping, supplies, equipment, bills, and errands</li> <li>Organize and schedule meetings and appointments</li> <li>Partner with HR to maintain office policies as necessary</li> <li>Organize office operations and proceduresCoordinate with IT department on all office equipment</li> <li>Manage relationships with vendors, service providers, and landlord, ensuring that all items are invoiced and paid on time</li> <li>Manage contract and price negotiations with office vendors, service providers and office lease</li> <li>Manage office G&A budget, ensure accurate and timely reporting</li> <li>Provide general support to visitors</li> </ul></p>"
                    },
                    "requirements": {
                      "type": "string",
                      "example": "<ul> <li>4+ years of office management, administrative or assistant experience</li> <li>Knowledge of office management systems and procedures</li> <li>Excellent time management skills and ability to multi-task and prioritize work</li> <li>Attention to detail and problem solving skills</li> <li>Excellent written and verbal communication skills</li> <li>Strong organizational and planning skills</li> <li>Proficiency in MS Office</li> </ul>"
                    },
                    "benefits": {
                      "type": "string",
                      "example": "<ul> <li>Great opportunities for career development</li> <li>All your equipment provided including a laptop</li> <li>Increasing vacation days with each year of employment</li> </ul>"
                    },
                    "employment_type": {
                      "type": "string",
                      "example": "Full-time"
                    },
                    "industry": {
                      "type": "string",
                      "example": "Business Supplies and equipment"
                    },
                    "function": {
                      "type": "string",
                      "example": "Administrative"
                    },
                    "experience": {
                      "type": "string",
                      "example": "Associate"
                    },
                    "education": {
                      "type": "string",
                      "example": "High School or equivalent"
                    },
                    "keywords": {
                      "type": "array",
                      "items": {
                        "type": "string",
                        "example": "manager"
                      }
                    },
                    "salary": {
                      "type": "object",
                      "properties": {
                        "salary_from": {
                          "type": "integer",
                          "example": 10000,
                          "default": 0
                        },
                        "salary_to": {
                          "type": "integer",
                          "example": 20000,
                          "default": 0
                        },
                        "salary_currency": {
                          "type": "string",
                          "example": "eur"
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