---
updatedAt: 2025-06-18T13:16:02.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/application_form

Returns the application form details for the specified job. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the `/jobs/:shortcode/application_form` endpoint returns a JSON object with two arrays, one with the application form fields and one array with the job's questions.

This endpoint might be handy if you want to build a dynamic application form that will conform with the rules defined in the "Application Form" tab of Job Editor.

| key          | description          |
| :----------- | :------------------- |
| form\_fields | array of form fields |
| questions    | array of questions   |

Each question has the following keys:

| key                    | type      | description                                                                                                               |
| :--------------------- | :-------- | :------------------------------------------------------------------------------------------------------------------------ |
| id                     | `string`  | The question's id                                                                                                         |
| body                   | `string`  | The question's body                                                                                                       |
| type                   | `string`  | The question's type. Possible values are `free_text`, `multiple_choice`, `boolean`, `dropdown`, `numeric`, `date`, `file` |
| required               | `boolean` | Specifies whether providing an answer for this question is required                                                       |
| single\_answer         | `boolean` | Defined only if question's type is `multiple_choice`                                                                      |
| choices                | `array`   | Defined only if question's type is `multiple_choice` or `dropdown`. An array specifying the possible answers.             |
| choices/id             | `string`  | The choice's id                                                                                                           |
| choices/body           | `string`  | The choice's text                                                                                                         |
| supported\_file\_types | `array`   | Defined only if question type is `file`. An array specifying the accepted file types for this question.                   |
| max\_file\_size        | `integer` | Defined only if question type is `file`. The maximum file size in bytes.                                                  |

Each form\_field has the following keys:

| key                    | type      | description                                                                                        |
| :--------------------- | :-------- | :------------------------------------------------------------------------------------------------- |
| key                    | `string`  | The application form's field key. This key matches with the candidate attribute as well            |
| label                  | `string`  | The fields name.                                                                                   |
| type                   | `string`  | The fields type. Possible values are: `string`, `free_text`, `file`, `boolean`, `date`,  `complex` |
| required               | `boolean` | Indicates if this field is mandatory                                                               |
| fields                 | `array`   | Defined in fields of type `complex`                                                                |
| supported\_file\_types | `array`   | Defined in fields of type `file`                                                                   |
| max\_file\_size        | `integer` | Defined in fields of type `file`                                                                   |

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
    "/jobs/{shortcode}/application_form": {
      "get": {
        "summary": "/jobs/:shortcode/application_form",
        "description": "Returns the application form details for the specified job. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "jobsshortcodeapplication_form",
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
                    "value": "{\n  \"form_fields\": [\n    {\n      \"key\": \"headline\",\n      \"label\": \"Headline\",\n      \"type\": \"string\",\n      \"required\": true\n    },\n    {\n      \"key\": \"address\",\n      \"label\": \"Address\",\n      \"type\": \"string\",\n      \"required\": false\n    },\n    {\n      \"key\": \"avatar\",\n      \"label\": \"Photo\",\n      \"type\": \"file\",\n      \"supported_file_types\": [\n        \"jpg\",\n        \"jpeg\",\n        \"gif\",\n        \"png\"\n      ],\n      \"max_file_size\": 5242880,\n      \"required\": true\n    },\n    {\n      \"key\": \"experience\",\n      \"label\": \"Experience\",\n      \"type\": \"complex\",\n      \"multiple\": true,\n      \"required\": false,\n      \"fields\": [\n        {\n          \"key\": \"title\",\n          \"label\": \"Title\",\n          \"type\": \"string\",\n          \"required\": true\n        },\n        {\n          \"key\": \"company\",\n          \"label\": \"Company\",\n          \"type\": \"string\",\n          \"required\": false\n        },\n        {\n          \"key\": \"industry\",\n          \"label\": \"Industry\",\n          \"type\": \"string\",\n          \"required\": false\n        },\n        {\n          \"key\": \"summary\",\n          \"label\": \"Summary\",\n          \"type\": \"free_text\",\n          \"required\": false\n        },\n        {\n          \"key\": \"current\",\n          \"label\": \"I currently work here\",\n          \"type\": \"boolean\",\n          \"required\": true\n        },\n        {\n          \"key\": \"start_date\",\n          \"type\": \"date\",\n          \"required\": false\n        },\n        {\n          \"key\": \"end_date\",\n          \"type\": \"date\",\n          \"required\": false\n        }\n      ]\n    },\n    {\n      \"key\": \"summary\",\n      \"label\": \"Summary\",\n      \"type\": \"free_text\",\n      \"required\": false\n    },\n    {\n      \"key\": \"resume\",\n      \"label\": \"Resume\",\n      \"type\": \"file\",\n      \"supported_file_types\": [\n        \"pdf\",\n        \"doc\",\n        \"docx\",\n        \"odt\",\n        \"rtf\",\n        \"html\",\n        \"htm\",\n        \"txt\"\n      ],\n      \"max_file_size\": 5242880,\n      \"required\": false\n    },\n    {\n      \"key\": \"cover_letter\",\n      \"label\": \"Cover letter\",\n      \"type\": \"free_text\",\n      \"required\": false\n    }\n  ],\n  \"questions\": [\n    {\n      \"id\": \"4da\",\n      \"body\": \"Describe a win situation\",\n      \"type\": \"free_text\"\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "form_fields": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "key": {
                            "type": "string",
                            "example": "headline"
                          },
                          "label": {
                            "type": "string",
                            "example": "Headline"
                          },
                          "type": {
                            "type": "string",
                            "example": "string"
                          },
                          "required": {
                            "type": "boolean",
                            "example": true,
                            "default": true
                          }
                        }
                      }
                    },
                    "questions": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "4da"
                          },
                          "body": {
                            "type": "string",
                            "example": "Describe a win situation"
                          },
                          "type": {
                            "type": "string",
                            "example": "free_text"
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