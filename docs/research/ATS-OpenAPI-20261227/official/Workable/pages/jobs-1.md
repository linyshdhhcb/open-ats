---
updatedAt: 2025-06-10T22:44:18.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# api/accounts/:subdomain

Returns a collection of the public jobs for an account

## Results

The response has the following top-level keys

| key         | type     | description                    |
| :---------- | :------- | :----------------------------- |
| name        | `string` | The name of the account        |
| description | `string` | The description of the account |
| jobs        | `array`  | The public jobs of the account |

Each job has the following keys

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
        title
      </td>

      <td>
        `string`
      </td>

      <td>
        The job title
      </td>
    </tr>

    <tr>
      <td>
        code
      </td>

      <td>
        `string`
      </td>

      <td>
        The job code
      </td>
    </tr>

    <tr>
      <td>
        shortcode
      </td>

      <td>
        `string`
      </td>

      <td>
        Job code as defined in editor
      </td>
    </tr>

    <tr>
      <td>
        country
      </td>

      <td>
        `string`
      </td>

      <td>
        The country name as defined in job editor
      </td>
    </tr>

    <tr>
      <td>
        state
      </td>

      <td>
        `string`
      </td>

      <td>
        The geographical state this job is located at
      </td>
    </tr>

    <tr>
      <td>
        city
      </td>

      <td>
        `string`
      </td>

      <td>
        The city as defined in job editor
      </td>
    </tr>

    <tr>
      <td>
        department
      </td>

      <td>
        `string`
      </td>

      <td>
        The department as defined in job editor
      </td>
    </tr>

    <tr>
      <td>
        telecommuting
      </td>

      <td>
        `boolean`
      </td>

      <td>
        Indicates if this is a remote/telecommute job
      </td>
    </tr>

    <tr>
      <td>
        published\_on
      </td>

      <td>
        `date`
      </td>

      <td>
        The publication date of the job
      </td>
    </tr>

    <tr>
      <td>
        url
      </td>

      <td>
        `string`
      </td>

      <td>
        URL to the application form
      </td>
    </tr>

    <tr>
      <td>
        application\_url
      </td>

      <td>
        `string`
      </td>

      <td>
        URL to the job page
      </td>
    </tr>

    <tr>
      <td>
        shortlink
      </td>

      <td>
        `string`
      </td>

      <td>
        short URL to the job page
      </td>
    </tr>

    <tr>
      <td>
        created\_at
      </td>

      <td>
        `date`
      </td>

      <td>
        The timestamp the job created
      </td>
    </tr>

    <tr>
      <td>
        description
      </td>

      <td>
        `string`
      </td>

      <td>
        The job description
      </td>
    </tr>

    <tr>
      <td>
        employment\_type
      </td>

      <td>
        `string`
      </td>

      <td>
        The employment type of the job
      </td>
    </tr>

    <tr>
      <td>
        industry
      </td>

      <td>
        `string`
      </td>

      <td>
        The job's industry
      </td>
    </tr>

    <tr>
      <td>
        function
      </td>

      <td>
        `string`
      </td>

      <td>
        The job's function
      </td>
    </tr>

    <tr>
      <td>
        experience
      </td>

      <td>
        `string`
      </td>

      <td>
        The experience required for the job
      </td>
    </tr>

    <tr>
      <td>
        education
      </td>

      <td>
        `string`
      </td>

      <td>
        The education level required for the job
      </td>
    </tr>

    <tr>
      <td>
        workplace\_type
      </td>

      <td>
        `string`
      </td>

      <td>
        The workplace type. Possible values are\
        `on_site`,`hybrid`,`remote`. Superset to telecommuting property.
      </td>
    </tr>
  </tbody>
</Table>

# OpenAPI definition

```json
{
  "openapi": "3.1.0",
  "info": {
    "title": "public",
    "version": "3.16.2"
  },
  "servers": [
    {
      "url": "https://www.workable.com/api"
    }
  ],
  "security": [
    {}
  ],
  "paths": {
    "/accounts/{subdomain}": {
      "get": {
        "summary": "api/accounts/:subdomain",
        "description": "Returns a collection of the public jobs for an account",
        "operationId": "jobs-1",
        "parameters": [
          {
            "name": "subdomain",
            "in": "path",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "details",
            "in": "query",
            "description": "Includes description field for jobs",
            "schema": {
              "type": "boolean",
              "default": false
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
                    "value": "{\n  \"name\": \"Groove Tech\",\n  \"description\": \"<p>We’ve all spent tons of hours trying to book a trip! Well, our guys finally got tired of going through this frustrating process and passionately decided to do something about it: To change the traveller’s experience. Four years later, we stick to that idea by daily plotting the traveling revolution.</p> <p>Like busy little bees, all 98 of us, customise our user-friendly software and innovative services to match leisure and business travellers needs throughout the entire journey. We create innovative and top notch travel products for a simple reason: You deserve it.</p> <p>Whether it’s about booking tickets or hotels, whatever the budget, us travel lovers are dedicated to deliver you a lifetime experience. How? By empowering you to easily discover, book and have fun at the whole world!</p> <p>We are innovators, idealists and perfectionists. We love raising the bar to delight and amaze our customers and that’s exactly why working with us requires a lot of you. But it’s a lot more than that. We’ll brightly reward you. We’ll develop your career. We’ll keep you excited! In other words we promise being the most exciting place for you to work at.</p> <p>We are growing as crazy and we need you industry experts and passionate individuals to do things that matter and take us off! Come aboard ready to share, learn and grow.</p>\",\n  \"jobs\": [\n    {\n      \"title\": \"Finance Manager\",\n      \"code\": \"UK/1/FM\",\n      \"shortcode\": \"GROOV006\",\n      \"country\": \"United Kingdom\",\n      \"state\": \"London\",\n      \"city\": \"London\",\n      \"department\": \"Finance\",\n      \"telecommuting\": false,\n      \"published_on\": \"2019-04-07\",\n      \"url\": \"https://groove-tech.workable.com/jobs/724378555\",\n      \"application_url\": \"https://groove-tech.workable.com/jobs/724378555/candidates/new\",\n      \"shortlink\": \"https://groove-tech.workable.com/j/GROOV006\",\n      \"created_at\": \"2019-04-07\",\n      \"description\": \" <p>We are looking for an experienced Finance Manager to undertake all aspects of financial management, including corporate accounting, regulatory and financial reporting, budget and forecasts preparation, as well as development of internal control policies and procedures.</p> <p>Responsibilities:<ul> <li>Manage all accounting operations including Billing, A/R, A/P, GL and Counsel, Cost Accounting, Inventory Accounting and Revenue Recognition</li> <li>Coordinate and direct the preparation of the budget and financial forecasts and report variances</li> <li>Prepare and publish timely monthly financial statementsCoordinate the preparation of regulatory reporting</li> <li>Research technical accounting issues for compliance</li> <li>Support month-end and year-end close process</li> <li>Ensure quality control over financial transactions and financial reporting</li> <li>Manage and comply with local, state, and federal government reporting requirements and tax filings</li> <li>Develop and document business processes and accounting policies to maintain and strengthen internal controls</li> </ul></p><p><strong>Requirements</strong></p><ul> <li>3+ years of experience as a Manager</li> <li>5+ years of overall combined accounting and finance experience</li> <li>Advanced degree in Accounting</li> <li>CPA or CMA preferred</li> <li>Thorough knowledge of accounting principles and procedures</li> <li>Experience with creating financial statements</li> <li>Experience with general ledger functions and the month-end/year end close process</li> <li>Excellent accounting software user and administration skills</li> </ul><p><strong>Benefits</strong></p><ul>\\n <li>Great opportunities for career development</li>\\r\\n <li>All your equipment provided including a laptop</li>\\r\\n <li>Increasing vacation days with each year of employment</li>\\r\\n </ul>\",\n      \"employment_type\": \"Full-time\",\n      \"industry\": \"Business Supplies and <equipment></equipment>\",\n      \"function\": \"Finance\",\n      \"experience\": \"Mid-senior Level\",\n      \"education\": \"Bachelor's Degree\"\n    },\n    {\n      \"title\": \"Head of Account Management\",\n      \"code\": \"US/4/HAM\",\n      \"shortcode\": \"GROOV004\",\n      \"country\": \"United States\",\n      \"state\": \"New York\",\n      \"city\": \"New York\",\n      \"department\": \"Sales\",\n      \"telecommuting\": false,\n      \"published_on\": \"2019-04-07\",\n      \"url\": \"https://groove-tech.workable.com/jobs/887982564\",\n      \"application_url\": \"https://groove-tech.workable.com/jobs/887982564/candidates/new\",\n      \"shortlink\": \"https://groove-tech.workable.com/j/GROOV004\",\n      \"created_at\": \"2019-04-07\",\n      \"description\": \" <p>Account management is a key discipline at our company. Our team of account managers are our front line interacting on a daily basis to train, assist, and answer questions.</p> <p>As we grow we're looking for someone to lead our account management team, help us build out the department/discipline and create a process that will scale as the business grows. If this sounds like you (or someone you know), please let us know. Below is more detail on what we're looking for.</p><p><strong>Requirements</strong></p><ul> <li>Love customer service.</li> <li>Great person-to-person skills</li> <li>Deep understanding of technology </li> <li>Process oriented</li> <li>Hiring experience</li> <li>Salesforce experience</li> <li>Relevant industry experience</li> </ul><p><strong>Benefits</strong></p><ul>\\n <li>Great opportunities for career development</li>\\r\\n <li>All your equipment provided including a laptop</li>\\r\\n <li>Increasing vacation days with each year of employment</li>\\r\\n </ul>\",\n      \"employment_type\": \"Full-time\",\n      \"industry\": \"Business Supplies and equipment\",\n      \"function\": \"Sales\",\n      \"experience\": \"Director\",\n      \"education\": \"Bachelor's Degree\"\n    },\n    {\n      \"title\": \"Office Manager\",\n      \"code\": \"US/4/OM\",\n      \"shortcode\": \"GROOV005\",\n      \"country\": \"United States\",\n      \"state\": \"Illinois\",\n      \"city\": \"Chicago\",\n      \"department\": \"Administration\",\n      \"telecommuting\": false,\n      \"published_on\": \"2019-04-07\",\n      \"url\": \"https://groove-tech.workable.com/jobs/376844767\",\n      \"application_url\": \"https://groove-tech.workable.com/jobs/376844767/candidates/new\",\n      \"shortlink\": \"https://groove-tech.workable.com/j/GROOV005\",\n      \"created_at\": \"2019-04-07\",\n      \"description\": \" <p>We are looking for an Office Manager to organize and coordinate office operations and procedures, in order to ensure organizational effectiveness, efficiency and safety.The ideal candidate will be experienced in handling a wide range of administrative and executive support related tasks and will be able to work independently with little or no supervision. This person must be exceedingly well organized, flexible and enjoy the administrative challenges of supporting an office of diverse people.</p> <p>Responsibilities:<ul> <li>Serve as the point person for maintenance, mailing, shopping, supplies, equipment, bills, and errands</li> <li>Organize and schedule meetings and appointments</li> <li>Partner with HR to maintain office policies as necessary</li> <li>Organize office operations and proceduresCoordinate with IT department on all office equipment</li> <li>Manage relationships with vendors, service providers, and landlord, ensuring that all items are invoiced and paid on time</li> <li>Manage contract and price negotiations with office vendors, service providers and office lease</li> <li>Manage office G&A budget, ensure accurate and timely reporting</li> <li>Provide general support to visitors</li> </ul></p><p><strong>Requirements</strong></p><ul> <li>4+ years of office management, administrative or assistant experience</li> <li>Knowledge of office management systems and procedures</li> <li>Excellent time management skills and ability to multi-task and prioritize work</li> <li>Attention to detail and problem solving skills</li> <li>Excellent written and verbal communication skills</li> <li>Strong organizational and planning skills</li> <li>Proficiency in MS Office</li> </ul><p><strong>Benefits</strong></p><ul>\\n <li>Great opportunities for career development</li>\\r\\n <li>All your equipment provided including a laptop</li>\\r\\n <li>Increasing vacation days with each year of employment</li>\\r\\n </ul>\",\n      \"employment_type\": \"Full-time\",\n      \"industry\": \"Business Supplies and equipment\",\n      \"function\": \"Administrative\",\n      \"experience\": \"Associate\",\n      \"education\": \"High School or equivalent\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "name": {
                      "type": "string",
                      "example": "Groove Tech"
                    },
                    "description": {
                      "type": "string",
                      "example": "<p>We’ve all spent tons of hours trying to book a trip! Well, our guys finally got tired of going through this frustrating process and passionately decided to do something about it: To change the traveller’s experience. Four years later, we stick to that idea by daily plotting the traveling revolution.</p> <p>Like busy little bees, all 98 of us, customise our user-friendly software and innovative services to match leisure and business travellers needs throughout the entire journey. We create innovative and top notch travel products for a simple reason: You deserve it.</p> <p>Whether it’s about booking tickets or hotels, whatever the budget, us travel lovers are dedicated to deliver you a lifetime experience. How? By empowering you to easily discover, book and have fun at the whole world!</p> <p>We are innovators, idealists and perfectionists. We love raising the bar to delight and amaze our customers and that’s exactly why working with us requires a lot of you. But it’s a lot more than that. We’ll brightly reward you. We’ll develop your career. We’ll keep you excited! In other words we promise being the most exciting place for you to work at.</p> <p>We are growing as crazy and we need you industry experts and passionate individuals to do things that matter and take us off! Come aboard ready to share, learn and grow.</p>"
                    },
                    "jobs": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "title": {
                            "type": "string",
                            "example": "Finance Manager"
                          },
                          "code": {
                            "type": "string",
                            "example": "UK/1/FM"
                          },
                          "shortcode": {
                            "type": "string",
                            "example": "GROOV006"
                          },
                          "country": {
                            "type": "string",
                            "example": "United Kingdom"
                          },
                          "state": {
                            "type": "string",
                            "example": "London"
                          },
                          "city": {
                            "type": "string",
                            "example": "London"
                          },
                          "department": {
                            "type": "string",
                            "example": "Finance"
                          },
                          "telecommuting": {
                            "type": "boolean",
                            "example": false,
                            "default": true
                          },
                          "published_on": {
                            "type": "string",
                            "example": "2019-04-07"
                          },
                          "url": {
                            "type": "string",
                            "example": "https://groove-tech.workable.com/jobs/724378555"
                          },
                          "application_url": {
                            "type": "string",
                            "example": "https://groove-tech.workable.com/jobs/724378555/candidates/new"
                          },
                          "shortlink": {
                            "type": "string",
                            "example": "https://groove-tech.workable.com/j/GROOV006"
                          },
                          "created_at": {
                            "type": "string",
                            "example": "2019-04-07"
                          },
                          "description": {
                            "type": "string",
                            "example": " <p>We are looking for an experienced Finance Manager to undertake all aspects of financial management, including corporate accounting, regulatory and financial reporting, budget and forecasts preparation, as well as development of internal control policies and procedures.</p> <p>Responsibilities:<ul> <li>Manage all accounting operations including Billing, A/R, A/P, GL and Counsel, Cost Accounting, Inventory Accounting and Revenue Recognition</li> <li>Coordinate and direct the preparation of the budget and financial forecasts and report variances</li> <li>Prepare and publish timely monthly financial statementsCoordinate the preparation of regulatory reporting</li> <li>Research technical accounting issues for compliance</li> <li>Support month-end and year-end close process</li> <li>Ensure quality control over financial transactions and financial reporting</li> <li>Manage and comply with local, state, and federal government reporting requirements and tax filings</li> <li>Develop and document business processes and accounting policies to maintain and strengthen internal controls</li> </ul></p><p><strong>Requirements</strong></p><ul> <li>3+ years of experience as a Manager</li> <li>5+ years of overall combined accounting and finance experience</li> <li>Advanced degree in Accounting</li> <li>CPA or CMA preferred</li> <li>Thorough knowledge of accounting principles and procedures</li> <li>Experience with creating financial statements</li> <li>Experience with general ledger functions and the month-end/year end close process</li> <li>Excellent accounting software user and administration skills</li> </ul><p><strong>Benefits</strong></p><ul>\n <li>Great opportunities for career development</li>\r\n <li>All your equipment provided including a laptop</li>\r\n <li>Increasing vacation days with each year of employment</li>\r\n </ul>"
                          },
                          "employment_type": {
                            "type": "string",
                            "example": "Full-time"
                          },
                          "industry": {
                            "type": "string",
                            "example": "Business Supplies and <equipment></equipment>"
                          },
                          "function": {
                            "type": "string",
                            "example": "Finance"
                          },
                          "experience": {
                            "type": "string",
                            "example": "Mid-senior Level"
                          },
                          "education": {
                            "type": "string",
                            "example": "Bachelor's Degree"
                          }
                        }
                      }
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
                    "value": "{\n  \"error\": \"not-found\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "not-found"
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
              "code": "curl -X GETv'https://www.workable.com/api/accounts/groove-tech?details=true'"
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