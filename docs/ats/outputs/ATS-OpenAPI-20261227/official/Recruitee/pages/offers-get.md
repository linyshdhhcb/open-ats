---
updatedAt: 2025-12-16T13:58:08.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# /offers

Calling the `/offers` endpoint will return a collection of the company's offers (jobs)

<Callout icon="❗️" theme="error">
  **Legacy endpoint** - find the new set of parameters [here](https://support.recruitee.com/en/articles/12087172-upcoming-changes-to-your-custom-api-integrations)
</Callout>

# OpenAPI definition

```json
{
  "openapi": "3.1.0",
  "info": {
    "title": "ats-api",
    "version": "1.0"
  },
  "servers": [
    {
      "url": "https://api.recruitee.com"
    }
  ],
  "components": {
    "securitySchemes": {
      "sec0": {
        "type": "oauth2",
        "flows": {}
      }
    }
  },
  "security": [
    {
      "sec0": []
    }
  ],
  "paths": {
    "/c/{company_id}/offers": {
      "get": {
        "summary": "/offers",
        "description": "Calling the `/offers` endpoint will return a collection of the company's offers (jobs)",
        "operationId": "offers-get",
        "parameters": [
          {
            "name": "company_id",
            "in": "path",
            "description": "Company ID. A company subdomain can also be used.",
            "schema": {
              "type": "integer",
              "format": "int32"
            },
            "required": true
          }
        ],
        "responses": {
          "401": {
            "description": "401",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"error\": \"Resource access requires authentication!\",\n    \"error_code\": null\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Resource access requires authentication!"
                    },
                    "error_code": {}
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
              "code": "curl -X GET 'https://api.recruitee.com/c/{company_id}/offers' \\\n  -H 'Authorization: Bearer {token}'",
              "name": "no filters applied"
            },
            {
              "language": "curl",
              "code": "curl -X GET 'https://api.recruitee.com/c/{company_id}/offers?scope=active&view_mode=brief' \\\n  -H 'Authorization: Bearer {token}'",
              "name": "scope, view_mode"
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