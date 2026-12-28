---
updatedAt: 2025-06-10T22:06:05.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/offer

Returns the offer related data of the given candidate. Required scope: `r_candidates`. Accessible with all token types.

## Results

Calling the `/candidates/:id/offer` endpoint returns a JSON array of the candidate's latest offer.

This is an example object that has the following keys (response may differ per account):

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
        candidate/id
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate key
      </td>
    </tr>

    <tr>
      <td>
        candidate/name
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate full name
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
        The offer creation date
      </td>
    </tr>

    <tr>
      <td>
        document\_variables
      </td>

      <td>
        `array`
      </td>

      <td>
        The document variables of the offer
      </td>
    </tr>

    <tr>
      <td>
        documents
      </td>

      <td>
        `array`
      </td>

      <td>
        The documents related to the offer (Offer letter & other documents)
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
        The state of the offer ('accepted', 'rejected' etc.)
      </td>
    </tr>
  </tbody>
</Table>

## Document variables

The *document\_variables* array contains variable objects in the following format:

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
        document\_variable/name
      </td>

      <td>
        `string`
      </td>

      <td>
        The name of the document variable
      </td>
    </tr>

    <tr>
      <td>
        document\_variable/slug
      </td>

      <td>
        `string`
      </td>

      <td>
        Slug of the document variable
      </td>
    </tr>

    <tr>
      <td>
        value/body
      </td>

      <td>
        `string`
      </td>

      <td>
        The value body (in all cases except salary type variables)
      </td>
    </tr>

    <tr>
      <td>
        value/data
      </td>

      <td>
        `object`
      </td>

      <td>
        The value data (only in salary type variables)
      </td>
    </tr>

    <tr>
      <td>
        value/data/amount
      </td>

      <td>
        `integer`
      </td>

      <td>
        The amount of salary
      </td>
    </tr>

    <tr>
      <td>
        value/data/frequency
      </td>

      <td>
        `string`
      </td>

      <td>
        The frequency of the amount of salary
      </td>
    </tr>

    <tr>
      <td>
        value/data/currency\_iso
      </td>

      <td>
        `string`
      </td>

      <td>
        The currency of salary
      </td>
    </tr>

    <tr>
      <td>
        value/data/cached\_value
      </td>

      <td>
        `string`
      </td>

      <td>
        The salary details in plain language
      </td>
    </tr>
  </tbody>
</Table>

## Documents

The *documents* array contains offer related documents in the following format:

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
        The name of the filename
      </td>
    </tr>

    <tr>
      <td>
        preview\_url
      </td>

      <td>
        `string`
      </td>

      <td>
        The full url to the document
      </td>
    </tr>

    <tr>
      <td>
        kind
      </td>

      <td>
        `string`
      </td>

      <td>
        The type of the document ("Offer" etc.)
      </td>
    </tr>
  </tbody>
</Table>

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
    "/candidates/{id}/offer": {
      "get": {
        "summary": "/candidates/:id/offer",
        "description": "Returns the offer related data of the given candidate. Required scope: `r_candidates`. Accessible with all token types.",
        "operationId": "candidatesidoffer",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The candidate's id",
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
                    "value": "{\n  \"candidate\": {\n    \"id\": \"3a2b35a4\",\n    \"location\": \"San Diego, California, USA\",\n    \"name\": \"James Jameson\"\n  },\n  \"created_at\": \"2021-06-10T13:43:40.442Z\",\n  \"document_variables\": [\n    {\n      \"document_variable\": {\n        \"name\": \"Today Date\",\n        \"slug\": \"today_date\"\n      },\n      \"value\": {\n        \"body\": \"2012-12-10\"\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Candidate\",\n        \"slug\": \"candidate\"\n      },\n      \"value\": {\n        \"body\": \"James Jameson\"\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Job\",\n        \"slug\": \"job\"\n      },\n      \"value\": {\n        \"body\": \"Software engineer\"\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Company\",\n        \"slug\": \"company\"\n      },\n      \"value\": {\n        \"body\": \"Some software company\"\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Start Date\",\n        \"slug\": \"start_date\"\n      },\n      \"value\": {\n        \"body\": \"2012-12-12\"\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Direct Manager\",\n        \"slug\": \"direct_manager\"\n      },\n      \"value\": {\n        \"body\": \"John Johnson\"\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Salary\",\n        \"slug\": \"salary\"\n      },\n      \"value\": {\n        \"data\": {\n          \"amount\": 2000,\n          \"frequency\": \"month\",\n          \"cached_value\": \"$2,000.00 per month\",\n          \"currency_iso\": \"USD\"\n        }\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Bonus\",\n        \"slug\": \"bonus\"\n      },\n      \"value\": {\n        \"body\": 1000\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Paid Time Off\",\n        \"slug\": \"paid_time_off\"\n      },\n      \"value\": {\n        \"body\": 20\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Expiration Date\",\n        \"slug\": \"offer_expiration_date\"\n      },\n      \"value\": {\n        \"body\": \"2012-12-15\"\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Job Responsibilities\",\n        \"slug\": \"job_responsibilities\"\n      },\n      \"value\": {\n        \"body\": [\n          \"Duty A\",\n          \"Duty B\",\n          \"Duty C\"\n        ]\n      }\n    },\n    {\n      \"document_variable\": {\n        \"name\": \"Other Notes\",\n        \"slug\": \"other_notes\"\n      },\n      \"value\": {\n        \"body\": \"This is a paragraph\"\n      }\n    }\n  ],\n  \"documents\": [\n    {\n      \"name\": \"signed-offer.pdf\",\n      \"preview_url\": \"https://signature/offer/signed-offer.pdf\",\n      \"kind\": \"offer\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "candidate": {
                      "type": "object",
                      "properties": {
                        "id": {
                          "type": "string",
                          "example": "3a2b35a4"
                        },
                        "location": {
                          "type": "string",
                          "example": "San Diego, California, USA"
                        },
                        "name": {
                          "type": "string",
                          "example": "James Jameson"
                        }
                      }
                    },
                    "created_at": {
                      "type": "string",
                      "example": "2021-06-10T13:43:40.442Z"
                    },
                    "document_variables": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "document_variable": {
                            "type": "object",
                            "properties": {
                              "name": {
                                "type": "string",
                                "example": "Today Date"
                              },
                              "slug": {
                                "type": "string",
                                "example": "today_date"
                              }
                            }
                          },
                          "value": {
                            "type": "object",
                            "properties": {
                              "body": {
                                "type": "string",
                                "example": "2012-12-10"
                              }
                            }
                          }
                        }
                      }
                    },
                    "documents": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "name": {
                            "type": "string",
                            "example": "signed-offer.pdf"
                          },
                          "preview_url": {
                            "type": "string",
                            "example": "https://signature/offer/signed-offer.pdf"
                          },
                          "kind": {
                            "type": "string",
                            "example": "offer"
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