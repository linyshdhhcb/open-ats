---
updatedAt: 2025-06-10T22:05:42.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/questions

Returns the questions for the specified job. Required scope: `r_jobs`. Accessible with all token types.

## Results

Calling the `/jobs/:shortcode/questions` endpoint returns a JSON array of the job's questions.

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
        questions
      </td>

      <td>
        array of questions
      </td>
    </tr>
  </tbody>
</Table>

Each question has the following keys:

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
        The question's id
      </td>
    </tr>

    <tr>
      <td>
        body
      </td>

      <td>
        `string`
      </td>

      <td>
        The question's body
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
        The question's type. Possible values are `free_text`, `multiple_choice`, `boolean`, `dropdown`, `numeric`, `date`, `file`
      </td>
    </tr>

    <tr>
      <td>
        required
      </td>

      <td>
        `boolean`
      </td>

      <td>
        Specifies whether providing an answer for this question is required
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
        Defined only if question's type is `multiple_choice`
      </td>
    </tr>

    <tr>
      <td>
        choices
      </td>

      <td>
        `array`
      </td>

      <td>
        Defined only if question's type is `multiple_choice` or `dropdown`. An array specifying the possible answers.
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
        The choice's id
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
        The choice's text
      </td>
    </tr>

    <tr>
      <td>
        supported\_file\_types
      </td>

      <td>
        `array`
      </td>

      <td>
        Defined only if question type is `file`. An array specifying the accepted file types for this question.
      </td>
    </tr>

    <tr>
      <td>
        max\_file\_size
      </td>

      <td>
        `integer`
      </td>

      <td>
        Defined only if question type is `file`. The maximum file size in bytes.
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
    "/jobs/{shortcode}/questions": {
      "get": {
        "summary": "/jobs/:shortcode/questions",
        "description": "Returns the questions for the specified job. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "job-questions",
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
                    "value": "{\n  \"questions\": [\n    {\n      \"id\": \"2128d717\",\n      \"body\": \"Explain one aspect of this role you believe you will excel at.\",\n      \"type\": \"free_text\",\n      \"required\": true\n    },\n    {\n      \"id\": \"a8ee3a9\",\n      \"body\": \"Explain one aspect of this role you believe will be a challenge.\",\n      \"type\": \"free_text\",\n      \"required\": true\n    },\n    {\n      \"id\": \"1914385\",\n      \"body\": \"How many years administrative experience do you have?\",\n      \"type\": \"dropdown\",\n      \"required\": true,\n      \"single_answer\": true,\n      \"choices\": [\n        {\n          \"id\": \"3f3c0265\",\n          \"body\": \"0-3 years\"\n        },\n        {\n          \"id\": \"2632b0fd\",\n          \"body\": \"3-5 years\"\n        },\n        {\n          \"id\": \"1135a194\",\n          \"body\": \"Over 5 years\"\n        }\n      ]\n    },\n    {\n      \"id\": \"1d3f348f\",\n      \"body\": \"Intermediate or above proficiency with MS Office?\",\n      \"type\": \"boolean\",\n      \"required\": true\n    },\n    {\n      \"id\": \"2cc66842\",\n      \"body\": \"How would you describe yourself in a sentence?\",\n      \"type\": \"short_text\",\n      \"required\": true\n    },\n    {\n      \"id\": \"3399e6cd\",\n      \"body\": \"Which Microsoft Office tools are you familiar with?\",\n      \"type\": \"multiple_choice\",\n      \"required\": true,\n      \"single_answer\": false,\n      \"choices\": [\n        {\n          \"id\": \"3049114a\",\n          \"body\": \"Word\"\n        },\n        {\n          \"id\": \"29406296\",\n          \"body\": \"Excel\"\n        },\n        {\n          \"id\": \"1e477229\",\n          \"body\": \"Powerpoint\"\n        }\n      ]\n    },\n    {\n      \"id\": \"386d95ed\",\n      \"body\": \"When does your work permit expire? (please fill in only if applicable)\",\n      \"type\": \"date\",\n      \"required\": true\n    },\n    {\n      \"id\": \"1e6c9547\",\n      \"body\": \"Work permit (please fill in only if applicable)\",\n      \"type\": \"file\",\n      \"required\": true,\n      \"supported_file_types\": [\n        \"pdf\",\n        \"doc\",\n        \"docx\",\n        \"odt\",\n        \"html\",\n        \"rtf\",\n        \"ppt\",\n        \"pptx\",\n        \"png\",\n        \"jpg\",\n        \"jpeg\",\n        \"gif\",\n        \"tiff\",\n        \"txt\",\n        \"xlsx\",\n        \"xls\",\n        \"pptx\",\n        \"ppt\",\n        \"zip\"\n      ],\n      \"max_file_size\": 20971520\n    }\n  ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "questions": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "string",
                            "example": "2128d717"
                          },
                          "body": {
                            "type": "string",
                            "example": "Explain one aspect of this role you believe you will excel at."
                          },
                          "type": {
                            "type": "string",
                            "example": "free_text"
                          },
                          "required": {
                            "type": "boolean",
                            "example": true,
                            "default": true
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