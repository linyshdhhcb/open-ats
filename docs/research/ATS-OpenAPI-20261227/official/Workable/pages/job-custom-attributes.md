---
updatedAt: 2025-06-10T22:16:46.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/custom_attributes

Returns a collection of the custom attributes that are relevant to a specific job. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the endpoint will return a collection of the custom attributes that are applicable for the specified job.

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
        array if custom attributes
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
        choices/translations/&lt;language&gt;/body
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
        choices/translations/&lt;language&gt;/hint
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
    "/jobs/{shortcode}/custom_attributes": {
      "get": {
        "summary": "/jobs/:shortcode/custom_attributes",
        "description": "Returns a collection of the custom attributes that are relevant to a specific job. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "job-custom-attributes",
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
                    "value": "{\n  \"custom_attributes\": [\n    {\n      \"id\": \"1be9dd21\",\n      \"label\": \"Past professional experience\",\n      \"type\": \"boolean\",\n      \"required\": false,\n      \"provider\": \"candidate\"\n    },\n    {\n      \"id\": \"2e08ec9\",\n      \"label\": \"Driver license expiration\",\n      \"type\": \"date\",\n      \"required\": false,\n      \"provider\": \"candidate\"\n    },\n    {\n      \"id\": \"35e7be38\",\n      \"label\": \"Driver license grade\",\n      \"type\": \"dropdown\",\n      \"required\": false,\n      \"provider\": \"candidate\",\n      \"single_answer\": true,\n      \"choices\": [\n        {\n          \"id\": \"125a1aab\",\n          \"body\": \"Perfect\"\n        },\n        {\n          \"id\": \"b53493f\",\n          \"body\": \"Good\"\n        },\n        {\n          \"id\": \"3c5479cc\",\n          \"body\": \"Pass\"\n        }\n      ]\n    },\n    {\n      \"id\": \"2b833193\",\n      \"label\": \"Driver license\",\n      \"type\": \"file\",\n      \"required\": false,\n      \"provider\": \"candidate\",\n      \"supported_file_types\": [\n        \"pdf\",\n        \"doc\",\n        \"docx\",\n        \"odt\",\n        \"rtf\",\n        \"ppt\",\n        \"pptx\",\n        \"png\",\n        \"jpg\",\n        \"jpeg\",\n        \"gif\",\n        \"tiff\",\n        \"xlsx\",\n        \"xls\",\n        \"zip\"\n      ],\n      \"max_file_size\": 20971520\n    },\n    {\n      \"id\": \"1c842128\",\n      \"label\": \"Disabilities\",\n      \"type\": \"free_text\",\n      \"required\": false,\n      \"provider\": \"user\"\n    },\n    {\n      \"id\": \"58d52c0\",\n      \"label\": \"Languages\",\n      \"type\": \"multiple_choice\",\n      \"required\": false,\n      \"provider\": \"candidate\",\n      \"single_answer\": false,\n      \"choices\": [\n        {\n          \"id\": \"1491dc12\",\n          \"body\": \"English\"\n        },\n        {\n          \"id\": \"d988b5a\",\n          \"body\": \"German\"\n        },\n        {\n          \"id\": \"3a9fbae3\",\n          \"body\": \"French\"\n        }\n      ]\n    },\n    {\n      \"id\": \"328a824f\",\n      \"label\": \"Age\",\n      \"type\": \"numeric\",\n      \"required\": false,\n      \"provider\": \"user\"\n    },\n    {\n      \"id\": \"223565be\",\n      \"label\": \"Preferred car models\",\n      \"type\": \"short_text\",\n      \"required\": false,\n      \"provider\": \"candidate\"\n    }\n  ]\n}"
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
                            "example": "1be9dd21"
                          },
                          "label": {
                            "type": "string",
                            "example": "Past professional experience"
                          },
                          "type": {
                            "type": "string",
                            "example": "boolean"
                          },
                          "required": {
                            "type": "boolean",
                            "example": false,
                            "default": true
                          },
                          "provider": {
                            "type": "string",
                            "example": "candidate"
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