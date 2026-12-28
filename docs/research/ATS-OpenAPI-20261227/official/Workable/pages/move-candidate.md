---
updatedAt: 2025-06-10T22:06:12.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/move

Moves the candidate to another stage. Required scope: `w_candidates`. Accessible with all token types.

> 🚧 Hiring plan
>
> When an account has hiring plan enabled, in order to move a candidate to a stage of kind `hired` a requisition has to be filled. In order to use this endpoint when moving candidates to the hired stage, there are 2 options:
>
> * If the candidate has a reserved requisition on them, you can use the `fill_reserved_requisition` parameter to fill that requisition.
> * If you want to use a different requisition (of state `Opened`, `On hold`, `Approved`), you can specify the requisition code, start date and the salary information, as specified in the docs below.

A complete request would be:

```json
{ 
  "member_id": "13e0eb0e",  
  "target_stage": "applied" 
}
```

**With hiring plan enabled**, and when moving to the hired stage a candidate with a reserved requisition with all the data filled in (start date and salary information), the request would be:

```json
{ 
  "member_id": "13e0eb0e",  
  "target_stage": "hired",
  "fill_reserved_requisition": true
}
```

**With hiring plan enabled**, and when moving to the hired stage a candidate with a reserved requisition with some the data filled in (start date) and some missing (salary information), the request would be:

```json
{ 
  "member_id": "13e0eb0e",  
  "target_stage": "hired",
  "fill_reserved_requisition": true,
  "requisition": {
    "salary": {
      "amount": 12345,
      "frequency": "year",
      "currency_iso": "EUR"
    }
  }
}
```

**With hiring plan enabled**, and when moving to the hired stage a candidate with and want to associate them with a requisition, the request would be:

```json
{ 
  "member_id": "13e0eb0e",  
  "target_stage": "hired",
  "requisition": {
    "code": "REQ-1234",
    "start_date": "2024-01-01",
    "salary": {
      "amount": 12345,
      "frequency": "year",
      "currency_iso": "EUR"
    }
  }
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
    "/candidates/{id}/move": {
      "post": {
        "summary": "/candidates/:id/move",
        "description": "Moves the candidate to another stage. Required scope: `w_candidates`. Accessible with all token types.",
        "operationId": "move-candidate",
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
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "required": [
                  "member_id"
                ],
                "properties": {
                  "member_id": {
                    "type": "string",
                    "description": "The member perfoming the move"
                  },
                  "target_stage": {
                    "type": "string",
                    "description": "The stage the candidate should be moved to"
                  },
                  "fill_reserved_requisition": {
                    "type": "boolean",
                    "description": "When the candidate has a reserved requisition, set this to true to use that requisition. If the requisition has already a start date and the salary information (amount, frequency and currency) you don't need any additional parameters. If there is missing information, you can use the requisition key to provide it.",
                    "default": false
                  },
                  "requisition": {
                    "type": "object",
                    "description": "In case the candidate doesn't have a reserved requisition, you can select an open, approved or on-hold requisition. You can use this object to specify which requisition to fill, and set some of its properties. You can also use this key to provide missing information from the reserved requisition.",
                    "properties": {
                      "code": {
                        "type": "string",
                        "description": "The code of the requisition you want to fill."
                      },
                      "start_date": {
                        "type": "string",
                        "description": "The start date of the requisition."
                      },
                      "salary": {
                        "type": "object",
                        "description": "The salary properties.",
                        "properties": {
                          "amount": {
                            "type": "integer",
                            "description": "The amount of the salary",
                            "format": "int32"
                          },
                          "frequency": {
                            "type": "string",
                            "description": "The frequency of the salary. Can be one of hour, day, week, month, year"
                          },
                          "currency_iso": {
                            "type": "string",
                            "description": "Can be a 3 letter ISO code for currency. Example: USD, EUR."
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
        "responses": {
          "202": {
            "description": "202",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": " "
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
                    "value": "{\n  \"error\": \"Not authorized\"\n}"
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
                    "value": "{\n  \"error\": \"Not found\"\n}"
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