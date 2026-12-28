---
updatedAt: 2025-06-10T22:20:49.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /custom_attributes

Returns a collection of the account's custom attributes. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the `/custom_attributes` endpoint will return a collection of the account's custom attributes.

<Table align={["left","left"]}>
  <thead>
    <tr>
      <th>
        key
      </th>
      <th>
        description
      </th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td>
        custom\_attributes
      </td>
      <td>
        array of custom attributes
      </td>
    </tr>
  </tbody>
</Table>

Each custom attribute will have the following keys:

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
        id
      </td>
      <td>
        `string`
      </td>
      <td>
        The custom attribute identifier
      </td>
    </tr>
    <tr>
      <td>
        type
      </td>
      <td>
        `string`
      </td>
      <td>
        Custom attribute's type
      </td>
    </tr>
    <tr>
      <td>
        enabled
      </td>
      <td>
        `boolean`
      </td>
      <td>
        Custom attribute's state (enabled or disabled)
      </td>
    </tr>
    <tr>
      <td>
        label
      </td>
      <td>
        `string`
      </td>
      <td>
        Custom attribute's label
      </td>
    </tr>
    <tr>
      <td>
        hint
      </td>
      <td>
        `string`
      </td>
      <td>
        Custom attribute's hint
      </td>
    </tr>
    <tr>
      <td>
        single\_answer
      </td>
      <td>
        `boolean`
      </td>
      <td>
        Custom attribute's single answer state (enabled/disabled) when its type is `multiple_choice`
      </td>
    </tr>
    <tr>
      <td>
        choices/id
      </td>
      <td>
        `string`
      </td>
      <td>
        The choice attribute identifier
      </td>
    </tr>
    <tr>
      <td>
        choices/body
      </td>
      <td>
        `string`
      </td>
      <td>
        Choice's title
      </td>
    </tr>
    <tr>
      <td>
        choices/hint
      </td>
      <td>
        `string`
      </td>
      <td>
        Choice's hint
      </td>
    </tr>
    <tr>
      <td>
        choices/translations/`<language>`/body
      </td>
      <td>
        `string`
      </td>
      <td>
        Choice's title in specific language
      </td>
    </tr>
    <tr>
      <td>
        choices/translations/`<language>`/hint
      </td>
      <td>
        `string`
      </td>
      <td>
        Choice's hint in specific language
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
    "/custom_attributes": {
      "get": {
        "summary": "/custom_attributes",
        "description": "Returns a collection of the account's custom attributes. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "custom_attributes",
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"custom_attributes\": [\n        {\n            \"id\": \"4d7\",\n            \"type\": \"short_text\",\n            \"enabled\": true,\n            \"label\": \"Short description of yourself\",\n            \"hint\": \"Describe yourself in a few words\"\n        },\n        {\n            \"id\": \"4d4\",\n            \"type\": \"multiple_choice\",\n            \"enabled\": true,\n            \"label\": \"Blood type\",\n            \"hint\": \"What is your blood type?\",\n            \"single_answer\": false,\n            \"choices\": [\n                {\n                    \"id\": \"4d3\",\n                    \"body\": \"A\",\n                    \"hint\": null,\n                    \"translations\": {\n                        \"en\": {\n                            \"body\": \"A\",\n                            \"hint\": null\n                        }\n                    }\n                },\n                {\n                    \"id\": \"4d4\",\n                    \"body\": \"B\",\n                    \"hint\": null,\n                    \"translations\": {\n                        \"en\": {\n                            \"body\": \"B\",\n                            \"hint\": null\n                        }\n                    }\n                },\n                {\n                    \"id\": \"4d5\",\n                    \"body\": \"AB\",\n                    \"hint\": null,\n                    \"translations\": {\n                        \"en\": {\n                            \"body\": \"AB\",\n                            \"hint\": null\n                        }\n                    }\n                },\n                {\n                    \"id\": \"4d6\",\n                    \"body\": \"0\",\n                    \"hint\": null,\n                    \"translations\": {\n                        \"en\": {\n                            \"body\": \"0\",\n                            \"hint\": null\n                        }\n                    }\n                }\n            ]\n        },\n        {\n            \"id\": \"4fe\",\n            \"type\": \"boolean\",\n            \"enabled\": true,\n            \"label\": \"Are you interested in this role?\",\n            \"hint\": null\n        },\n        {\n            \"id\": \"4d5\",\n            \"type\": \"file\",\n            \"enabled\": false,\n            \"label\": \"Profile image\",\n            \"hint\": null\n        },\n        {\n            \"id\": \"4db\",\n            \"type\": \"numeric\",\n            \"enabled\": false,\n            \"label\": \"How many times can you yawn?\",\n            \"hint\": null\n        },\n        {\n            \"id\": \"4da\",\n            \"type\": \"date\",\n            \"enabled\": false,\n            \"label\": \"When did you first yawn?\",\n            \"hint\": null\n        },\n        {\n            \"id\": \"4d8\",\n            \"type\": \"free_text\",\n            \"enabled\": false,\n            \"label\": \"Longer description of yourself\",\n            \"hint\": \"Hint!\"\n        },\n        {\n            \"id\": \"52e\",\n            \"type\": \"dropdown\",\n            \"enabled\": true,\n            \"label\": \"Please select an option\",\n            \"hint\": null,\n            \"single_answer\": true,\n            \"choices\": [\n                {\n                    \"id\": \"1227\",\n                    \"body\": \"option 1\",\n                    \"hint\": null,\n                    \"translations\": {\n                        \"en\": {\n                            \"body\": \"option 1\",\n                            \"hint\": null\n                        }\n                    }\n                },\n                {\n                    \"id\": \"1228\",\n                    \"body\": \"option 2\",\n                    \"hint\": null,\n                    \"translations\": {\n                        \"en\": {\n                            \"body\": \"option2\",\n                            \"hint\": null\n                        }\n                    }\n                },\n                {\n                    \"id\": \"1229\",\n                    \"body\": \"option 3\",\n                    \"hint\": null,\n                    \"translations\": {\n                        \"en\": {\n                            \"body\": \"option3\",\n                            \"hint\": null\n                        }\n                    }\n                }\n            ]\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "custom_attributes": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "4d7"
                          },
                          "type": {
                            "type": "string",
                            "example": "short_text"
                          },
                          "enabled": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          },
                          "label": {
                            "type": "string",
                            "example": "Short description of yourself"
                          },
                          "hint": {
                            "type": "string",
                            "example": "Describe yourself in a few words"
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