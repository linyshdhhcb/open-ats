---
updatedAt: 2025-06-10T21:54:12.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /legal_entities

Returns a collection of your account legal entities. Required scope: `r_account`. Accessible with all token types.

> 🚧 This endpoint uses `r_account` scope which can be enabled through the Integrations section found within the Settings menu. This endpoint is only accessible for accounts that have enabled Employee Management features.

## Results

Calling the `/legal_entities` endpoint will return a collection of the defined `legal_entities` for the account. An example of the response follows:

```json
[
    {
        "id": "8b588cb9-8ab2-4ae4-9b14-99a8e0f910f6",
        "name": "Demo Entity US",
        "legal_name": "",
        "type": "entity",
        "parent_id": null,
        "display_name": "Demo Entity US"
    },
    {
        "id": "218baa69-a0f2-44bb-a0b4-11cd002f2d6a",
        "name": "Boston, MA, USA",
        "legal_name": null,
        "type": "location",
        "parent_id": "8b588cb9-8ab2-4ae4-9b14-99a8e0f910f6",
        "display_name": "Demo Entity US | Boston, MA, USA"
    },
    {
        "id": "f06cd9dd-005c-4a87-bf2d-f972953d96a8",
        "name": "Financial District",
        "legal_name": null,
        "type": "site",
        "parent_id": "218baa69-a0f2-44bb-a0b4-11cd002f2d6a",
        "display_name": "Demo Entity US | Boston, MA, USA | Financial District"
    },
    {
        "id": "ae48fc93-6b2c-453e-9e51-5909e090044d",
        "name": "Demo Entity UK",
        "legal_name": "",
        "type": "entity",
        "parent_id": null,
        "display_name": "Demo Entity UK"
    },
    {
        "id": "e697173f-5853-48c0-8eb4-b9c67ca11a93",
        "name": "London, England, United Kingdom",
        "legal_name": null,
        "type": "location",
        "parent_id": "ae48fc93-6b2c-453e-9e51-5909e090044d",
        "display_name": "Demo Entity UK | London, England, United Kingdom"
    },
    {
        "id": "ab745273-9327-4baf-860f-8ec0a267303c",
        "name": "London",
        "legal_name": null,
        "type": "site",
        "parent_id": "e697173f-5853-48c0-8eb4-b9c67ca11a93",
        "display_name": "Demo Entity UK | London, England, United Kingdom | London"
    },
    {
        "id": "552e100e-b12e-4712-99e9-abb456373019",
        "name": "Demo Entity Australia",
        "legal_name": "",
        "type": "entity",
        "parent_id": null,
        "display_name": "Demo Entity Australia"
    },
    {
        "id": "ebc4650f-3f8b-4306-90f3-7a18558cdd8f",
        "name": "Sydney, New South Wales, Australia",
        "legal_name": null,
        "type": "location",
        "parent_id": "552e100e-b12e-4712-99e9-abb456373019",
        "display_name": "Demo Entity Australia | Sydney, New South Wales, Australia"
    }
]
```

Each `legal_entity` will have the following keys:

| key           | type     | description                                                                                                                                                                                  |
| :------------ | :------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id            | `string` | The legal entity identifier. Note that this `id` should be used when creating or updating an employee using the `POST` and `PATCH` endpoints respectively.                                   |
| name          | `string` | The common or colloquial name of the `entity`, `location`, or `site`                                                                                                                         |
| legal\_name   | `string` | The official or legal name of the entity. It may be null if not provided or not applicable.                                                                                                  |
| type          | `string` | The classification type of the object. Available values include `entity`, `location`, and `site`                                                                                             |
| parent\_id    | `string` | A reference to the unique identifier of the parent object. For entity types, this is often null. For location, it typically refers to an entity. For site, it typically refers to a location |
| display\_name | `string` | A concatenated, human-readable name which includes the hierarchy from entity to location to site                                                                                             |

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
    "/legal_entities": {
      "get": {
        "summary": "/legal_entities",
        "description": "Returns a collection of your account legal entities. Required scope: `r_account`. Accessible with all token types.",
        "operationId": "legal_entities",
        "parameters": [
          {
            "name": "subdomain",
            "in": "path",
            "description": "The account subdomain",
            "schema": {
              "type": "string"
            },
            "required": true
          }
        ],
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "[\n    {\n        \"id\": \"8b588cb9-8ab2-4ae4-9b14-99a8e0f910f6\",\n        \"name\": \"Demo Entity US\",\n        \"legal_name\": \"\",\n        \"type\": \"entity\",\n        \"parent_id\": null,\n        \"display_name\": \"Demo Entity US\"\n    },\n    {\n        \"id\": \"218baa69-a0f2-44bb-a0b4-11cd002f2d6a\",\n        \"name\": \"Boston, MA, USA\",\n        \"legal_name\": null,\n        \"type\": \"location\",\n        \"parent_id\": \"8b588cb9-8ab2-4ae4-9b14-99a8e0f910f6\",\n        \"display_name\": \"Demo Entity US | Boston, MA, USA\"\n    },\n    {\n        \"id\": \"f06cd9dd-005c-4a87-bf2d-f972953d96a8\",\n        \"name\": \"Financial District\",\n        \"legal_name\": null,\n        \"type\": \"site\",\n        \"parent_id\": \"218baa69-a0f2-44bb-a0b4-11cd002f2d6a\",\n        \"display_name\": \"Demo Entity US | Boston, MA, USA | Financial District\"\n    },\n    {\n        \"id\": \"ae48fc93-6b2c-453e-9e51-5909e090044d\",\n        \"name\": \"Demo Entity UK\",\n        \"legal_name\": \"\",\n        \"type\": \"entity\",\n        \"parent_id\": null,\n        \"display_name\": \"Demo Entity UK\"\n    },\n    {\n        \"id\": \"e697173f-5853-48c0-8eb4-b9c67ca11a93\",\n        \"name\": \"London, England, United Kingdom\",\n        \"legal_name\": null,\n        \"type\": \"location\",\n        \"parent_id\": \"ae48fc93-6b2c-453e-9e51-5909e090044d\",\n        \"display_name\": \"Demo Entity UK | London, England, United Kingdom\"\n    },\n    {\n        \"id\": \"ab745273-9327-4baf-860f-8ec0a267303c\",\n        \"name\": \"London\",\n        \"legal_name\": null,\n        \"type\": \"site\",\n        \"parent_id\": \"e697173f-5853-48c0-8eb4-b9c67ca11a93\",\n        \"display_name\": \"Demo Entity UK | London, England, United Kingdom | London\"\n    },\n    {\n        \"id\": \"552e100e-b12e-4712-99e9-abb456373019\",\n        \"name\": \"Demo Entity Australia\",\n        \"legal_name\": \"\",\n        \"type\": \"entity\",\n        \"parent_id\": null,\n        \"display_name\": \"Demo Entity Australia\"\n    },\n    {\n        \"id\": \"ebc4650f-3f8b-4306-90f3-7a18558cdd8f\",\n        \"name\": \"Sydney, New South Wales, Australia\",\n        \"legal_name\": null,\n        \"type\": \"location\",\n        \"parent_id\": \"552e100e-b12e-4712-99e9-abb456373019\",\n        \"display_name\": \"Demo Entity Australia | Sydney, New South Wales, Australia\"\n    }\n]"
                  }
                },
                "schema": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "properties": {
                      "id": {
                        "type": "string",
                        "example": "8b588cb9-8ab2-4ae4-9b14-99a8e0f910f6"
                      },
                      "name": {
                        "type": "string",
                        "example": "Demo Entity US"
                      },
                      "legal_name": {
                        "type": "string",
                        "example": ""
                      },
                      "type": {
                        "type": "string",
                        "example": "entity"
                      },
                      "parent_id": {},
                      "display_name": {
                        "type": "string",
                        "example": "Demo Entity US"
                      }
                    }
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