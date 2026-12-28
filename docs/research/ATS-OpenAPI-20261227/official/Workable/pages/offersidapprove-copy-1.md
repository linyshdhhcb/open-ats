---
updatedAt: 2025-06-10T22:05:36.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /offers/:id/reject

Rejects an offer (must be in a compatible state). Required scope: `w_offers`. Accessible only with user tokens.

## Results

Calling the `/offers/:id/reject` endpoint returns a JSON representation of the offer.

This is an example object that has the following keys (response may differ per account):

| key                 | type     | description                                                         |
| :------------------ | :------- | :------------------------------------------------------------------ |
| candidate/id        | `string` | The candidate key                                                   |
| candidate/name      | `string` | The candidate full name                                             |
| created\_at         | `date`   | The offer creation date                                             |
| document\_variables | `array`  | The document variables of the offer                                 |
| documents           | `array`  | The documents related to the offer (Offer letter & other documents) |
| state               | `string` | The state of the offer ('accepted', 'rejected' etc.)                |

## Document variables

The *document\_variables* array contains variable objects in the following format:

| key                      | type      | description                                                |
| :----------------------- | :-------- | :--------------------------------------------------------- |
| document\_variable/name  | `string`  | The name of the document variable                          |
| document\_variable/slug  | `string`  | Slug of the document variable                              |
| value/body               | `string`  | The value body (in all cases except salary type variables) |
| value/data               | `object`  | The value data (only in salary type variables)             |
| value/data/amount        | `integer` | The amount of salary                                       |
| value/data/frequency     | `string`  | The frequency of the amount of salary                      |
| value/data/currency\_iso | `string`  | The currency of salary                                     |
| value/data/cached\_value | `string`  | The salary details in plain language                       |

## Documents

The *documents* array contains offer related documents in the following format:

| key          | type     | description                             |
| :----------- | :------- | :-------------------------------------- |
| name         | `string` | The name of the filename                |
| preview\_url | `string` | The full url to the document            |
| kind         | `string` | The type of the document ("Offer" etc.) |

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
    "/offers/{id}/reject": {
      "patch": {
        "summary": "/offers/:id/reject",
        "description": "Rejects an offer (must be in a compatible state). Required scope: `w_offers`. Accessible only with user tokens.",
        "operationId": "offersidapprove-copy-1",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The ID of the offer",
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
                  "rejection_reason": {
                    "type": "string",
                    "description": "An optional rejection reason"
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