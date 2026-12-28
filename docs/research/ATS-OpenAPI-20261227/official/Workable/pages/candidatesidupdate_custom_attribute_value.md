---
updatedAt: 2025-06-10T22:06:14.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id/update_custom_attribute_value

Updates a custom attribute value for a candidate. Required scope: `r_jobs`. Accessible with all token types.

## Boolean

<Table align={["left","left","left"]}>
  <thead>
    <tr>
      <th style={{ textAlign: "left" }}>
        key
      </th>

      <th style={{ textAlign: "left" }}>
        type
      </th>

      <th style={{ textAlign: "left" }}>
        description
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td style={{ textAlign: "left" }}>
        custom\_attribute\_key (required)
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        checked (required)
      </td>

      <td style={{ textAlign: "left" }}>
        `boolean`
      </td>

      <td style={{ textAlign: "left" }}>
        true | false
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{ 
  "custom_attribute_key": "13e0eb0e", 
  "checked": "true"
}
```

## Short text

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td>
        value (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's response (maximum 128 characters)
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{ 
  "custom_attribute_key": "13e0eb0e", 
  "value": "This is a test"
}
```

## Free text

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td>
        value (required)
      </td>

      <td>
        `text`
      </td>

      <td>
        The candidate's response
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{ 
  "custom_attribute_key": "13e0eb0e", 
  "value": "Lorem ipsum dolor sit amet, consectetuer adipiscing elit. Aenean commodo ligula eget dolor. Aenean massa. Cum sociis natoque penatibus et magnis dis parturient montes, nascetur ridiculus mus. Donec quam felis, ultricies nec, pellentesque eu, pretium quis, sem. Nulla consequat massa quis enim. Donec pede justo, fringilla vel, aliquet nec, vulputate eget, arcu. In enim justo, rhoncus ut, imperdiet a, venenatis vitae, justo. Nullam dictum felis eu pede mollis pretium. Integer tincidunt. Cras dapibus. Vivamus elementum semper nisi. Aenean vulputate eleifend tellus. Aenean leo ligula, porttitor eu, consequat vitae, eleifend ac, enim. Aliquam lorem ante, dapibus in, viverra quis, feugiat a, tellus. Phasellus viverra nulla ut metus varius laoreat."
}
```

## Numeric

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td>
        value (required)
      </td>

      <td>
        `integer`
      </td>

      <td>
        The value may be an integer or floating point number (use '.' as decimal point separator)
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{
    "custom_attribute_key": "5331",
    "value": 1234
}
```

## File (base64 encoded)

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td>
        file/name (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The file name
      </td>
    </tr>

    <tr>
      <td>
        file/data (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate’s file encoded in base64
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{
    "custom_attribute_key": "52f",
    "file": {
        "name": "updated_custom_attribute_file.pdf",
        "data": "d29ya2FibGUgcnVsZXoK"
    }
}
```

## File (URL)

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td>
        file\_url (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        A URL pointing to the candidate’s answer
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{
    "custom_attribute_key": "52f",
    "file_url": "https://somedomain.com/abcdefgh.jpg"
}
```

## Date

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute identifier
      </td>
    </tr>

    <tr>
      <td>
        date (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The date in ISO 8601 format (i.e. "2017-05-22")
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{
    "custom_attribute_key": "52d",
    "date": "1970-01-01"
}
```

## Dropdown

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td>
        choices (required)
      </td>

      <td>
        `array of strings`
      </td>

      <td>
        [choices\_ids][choices_ids]. Provide only one selected choice
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{
    "custom_attribute_key": "52e",
    "choices": ["1228"]
}
```

## Multiple choice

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
        custom\_attribute\_key (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The unique custom attribute key
      </td>
    </tr>

    <tr>
      <td>
        choices (required)
      </td>

      <td>
        `array of strings`
      </td>

      <td>
        [choices\_ids][choices_ids]. For single answer questions provide only one selected choice
      </td>
    </tr>
  </tbody>
</Table>

A complete request would be:

```json
{
    "custom_attribute_key": "534",
    "choices": ["122d", "122e"]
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
    "/candidates/{id}/update_custom_attribute_value": {
      "patch": {
        "summary": "/candidates/:id/update_custom_attribute_value",
        "description": "Updates a custom attribute value for a candidate. Required scope: `r_jobs`. Accessible with all token types.",
        "operationId": "candidatesidupdate_custom_attribute_value",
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
                  "custom_attribute_key"
                ],
                "properties": {
                  "custom_attribute_key": {
                    "type": "string",
                    "description": "The unique custom attribute identifier"
                  },
                  "checked": {
                    "type": "boolean",
                    "description": "Defined only if question's type is `boolean`"
                  },
                  "value": {
                    "type": "integer",
                    "description": "Required only if question's type is `numeric`",
                    "format": "int32"
                  },
                  "file": {
                    "properties": {
                      "name": {
                        "type": "string",
                        "description": "Required only if question's type is `file`"
                      },
                      "data": {
                        "type": "string",
                        "description": "Required only if question's type is `file`"
                      }
                    },
                    "required": [],
                    "type": "object"
                  },
                  "file_url": {
                    "type": "string",
                    "description": "Required only if question's type is `file`"
                  },
                  "date": {
                    "type": "string",
                    "description": "Required only if question's type is `date`",
                    "format": "date"
                  },
                  "choices": {
                    "type": "array",
                    "description": "Required only if question's type is `dropdown` or `multiple_choice`",
                    "items": {
                      "type": "string"
                    }
                  }
                }
              }
            }
          }
        },
        "responses": {
          "201": {
            "description": "201",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": " {\n  \"candidate\": {\n    \"id\": \"108d1748\",\n    \"name\": \"Cindy Sawyers\",\n    \"firstname\": \"Cindy\",\n    \"lastname\": \"Sawyers\",\n    \"headline\": \"Operations Manager\",\n    \"image_url\": null,\n    \"account\": {\n      \"subdomain\": \"groove-tech\",\n      \"name\": \"Groove Tech\"\n    },\n    \"job\": {\n      \"shortcode\": \"GROOV005\",\n      \"title\": \"Office Manager\"\n    },\n    \"stage\": \"Applied\",\n    \"disqualified\": false,\n    \"disqualified_at\": null,\n    \"disqualification_reason\": null,\n    \"sourced\": false,\n    \"profile_url\": \"https://groove-tech.workable.com/backend/jobs/376844767/candidates/277680758\",\n    \"address\": \"332 Clemmie Roads, Colorado, USA\",\n    \"phone\": \"(785)991-6256\",\n    \"email\": \"cindy_sawyers@gmail.com\",\n    \"outbound_mailbox\": \"azjp_gws@outbound.workable.mailgun.org\",\n    \"domain\": \"twitter.com\",\n    \"uploader_id\": null,\n    \"created_at\": \"2015-07-01T00:00:00Z\",\n    \"updated_at\": \"2015-07-06T12:16:51Z\",\n    \"cover_letter\": null,\n    \"summary\": \"A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions.\",\n    \"education_entries\": [\n      {\n        \"id\": \"3fcbeee1\",\n        \"degree\": \"B.A. Business Studies\",\n        \"school\": \"University of Chicago\",\n        \"field_of_study\": null,\n        \"start_date\": \"2001-01-01\",\n        \"end_date\": \"2005-01-01\"\n      },\n      {\n        \"id\": \"3fcbeee2\",\n        \"degree\": \"Diploma\",\n        \"school\": \"Juliet Hargreaves High School\",\n        \"field_of_study\": null,\n        \"start_date\": \"1997-01-01\",\n        \"end_date\": \"2001-01-01\"\n      }\n    ],\n    \"experience_entries\": [\n      {\n        \"id\": \"3fdbfd0e\",\n        \"title\": \"Executive Assistant\",\n        \"summary\": \"<ul><li>Dealt with contacts and correspondence.</li><li>Managed suppliers, contractors and office systems.</li><li>Maintained handbooks, policies and practices, ensuring they were understood and adhered to by all staff.</li><li>Coordinated and project managed the office relocation and renovation.</li></ul>\",\n        \"start_date\": \"2013-01-01\",\n        \"end_date\": null,\n        \"company\": \"Overflow Furnishings\",\n        \"industry\": null,\n        \"current\": true\n      },\n      {\n        \"id\": \"3fdbfd0f\",\n        \"title\": \"Resources Manager\",\n        \"summary\": \"<ul><li>Coordinated agendas and papers, minute taking and maintaining records for the management committee.</li><li>Managed vendor/supplier relationships.</li><li>Responsible for overall management of the office, including budgets and building and facilities management.</li><li>Ensured compliance with health and safety and other workplace legislation, including regular risk assessments.</li></ul>\",\n        \"start_date\": \"2009-01-01\",\n        \"end_date\": \"2013-01-01\",\n        \"company\": \"Kidlaw Supplies\",\n        \"industry\": null,\n        \"current\": false\n      },\n      {\n        \"id\": \"3fdbfd10\",\n        \"title\": \"Administrative Officer\",\n        \"summary\": \"<ul><li>Managed the implementation and development of an effective recruitment program.</li><li>Organised Fire and First Aid training.</li><li>Developed induction and handover processes for staff, interns, trustees and volunteers.</li><li>Planned and managed the CEO\\\\\\\\’s diary of internal and external meetings.</li></ul>\",\n        \"start_date\": \"2005-01-01\",\n        \"end_date\": \"2009-01-01\",\n        \"company\": \"Spakes IT Services\",\n        \"industry\": null,\n        \"current\": false\n      }\n    ],\n    \"skills\": [\n      {\n        \"name\": \"Administration\"\n      },\n      {\n        \"name\": \"Organization\"\n      },\n      {\n        \"name\": \"Budgeting\"\n      },\n      {\n        \"name\": \"Project Management\"\n      },\n      {\n        \"name\": \"MS Office\"\n      },\n      {\n        \"name\": \"Event Management\"\n      }\n    ],\n    \"answers\": [\n      {\n          \"question\": {\n              \"body\": \"Do you understand boolean algebra?\"\n          },\n          \"answer\": {\n              \"checked\": true\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"Favorite vacation activity\"\n          },\n          \"answer\": {\n              \"choices\": [\n                  {\n                      \"body\": \"Sleeping\"\n                  }\n              ]\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"Favorite vacation clothes\"\n          },\n          \"answer\": {\n              \"choices\": [\n                  {\n                      \"body\": \"T-shirts\"\n                  }\n              ]\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"File sample of your vacation\"\n          },\n          \"answer\": {\n              \"file_url\": \"https://somedomain.com/sashdggfgdgs\"\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"How many times can you yawn?\"\n          },\n          \"answer\": {\n              \"number\": 4\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"Random date\"\n          },\n          \"answer\": {\n              \"date\": \"1970-01-01\"\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"Choose an option\"\n          },\n          \"answer\": {\n              \"choices\": [\n                  {\n                      \"body\": \"option 2\"\n                  }\n              ]\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"Choose multiple options\"\n          },\n          \"answer\": {\n              \"choices\": [\n                  {\n                      \"body\": \"option 2b\"\n                  },\n                  {\n                      \"body\": \"option 1b\"\n                  }\n              ]\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"Write a short paragraph\"\n          },\n          \"answer\": {\n              \"body\": \"Lorem ipsum dolor sit amet, consectetuer adipiscing elit. Aenean commodo ligula eget dolor. Aenean massa. Cum sociis natoque penatibus et magnis dis parturient montes, nascetur ridiculus mus. Donec quam felis, ultricies nec, pellentesque eu, pretium quis, sem. Nulla consequat massa quis enim. Donec pede justo, fringilla vel, aliquet nec, vulputate eget, arcu. In enim justo, rhoncus ut, imperdiet a, venenatis vitae, justo. Nullam dictum felis eu pede mollis pretium. Integer tincidunt. Cras dapibus. Vivamus elementum semper nisi. Aenean vulputate eleifend tellus. Aenean leo ligula, porttitor eu, consequat vitae, eleifend ac, enim. Aliquam lorem ante, dapibus in, viverra quis, feugiat a, tellus. Phasellus viverra nulla ut metus varius laoreat.\"\n          }\n      },\n      {\n          \"question\": {\n              \"body\": \"What is it?\"\n          },\n          \"answer\": {\n              \"body\": \"That's it\"\n          }\n      }\n  ],\n    \"resume_url\": null,\n    \"social_profiles\": [\n      {\n        \"type\": \"twitter\",\n        \"name\": \"Twitter\",\n        \"username\": \"cindy_sawyers\",\n        \"url\": \"http://www.twitter.com/cindy_sawyers\"\n      },\n      {\n        \"type\": \"linkedin\",\n        \"name\": \"LinkedIn\",\n        \"url\": \"http://www.linkedin.com/in/cindy_sawyers\"\n      },\n      {\n        \"type\": \"googleplus\",\n        \"url\": \"https://plus.google.com/1849771376195546\"\n      }\n    ],\n    \"tags\": []\n  }\n}"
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
                          "example": "108d1748"
                        },
                        "name": {
                          "type": "string",
                          "example": "Cindy Sawyers"
                        },
                        "firstname": {
                          "type": "string",
                          "example": "Cindy"
                        },
                        "lastname": {
                          "type": "string",
                          "example": "Sawyers"
                        },
                        "headline": {
                          "type": "string",
                          "example": "Operations Manager"
                        },
                        "image_url": {},
                        "account": {
                          "type": "object",
                          "properties": {
                            "subdomain": {
                              "type": "string",
                              "example": "groove-tech"
                            },
                            "name": {
                              "type": "string",
                              "example": "Groove Tech"
                            }
                          }
                        },
                        "job": {
                          "type": "object",
                          "properties": {
                            "shortcode": {
                              "type": "string",
                              "example": "GROOV005"
                            },
                            "title": {
                              "type": "string",
                              "example": "Office Manager"
                            }
                          }
                        },
                        "stage": {
                          "type": "string",
                          "example": "Applied"
                        },
                        "disqualified": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "disqualified_at": {},
                        "disqualification_reason": {},
                        "sourced": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "profile_url": {
                          "type": "string",
                          "example": "https://groove-tech.workable.com/backend/jobs/376844767/candidates/277680758"
                        },
                        "address": {
                          "type": "string",
                          "example": "332 Clemmie Roads, Colorado, USA"
                        },
                        "phone": {
                          "type": "string",
                          "example": "(785)991-6256"
                        },
                        "email": {
                          "type": "string",
                          "example": "cindy_sawyers@gmail.com"
                        },
                        "outbound_mailbox": {
                          "type": "string",
                          "example": "azjp_gws@outbound.workable.mailgun.org"
                        },
                        "domain": {
                          "type": "string",
                          "example": "twitter.com"
                        },
                        "uploader_id": {},
                        "created_at": {
                          "type": "string",
                          "example": "2015-07-01T00:00:00Z"
                        },
                        "updated_at": {
                          "type": "string",
                          "example": "2015-07-06T12:16:51Z"
                        },
                        "cover_letter": {},
                        "summary": {
                          "type": "string",
                          "example": "A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions."
                        },
                        "education_entries": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "3fcbeee1"
                              },
                              "degree": {
                                "type": "string",
                                "example": "B.A. Business Studies"
                              },
                              "school": {
                                "type": "string",
                                "example": "University of Chicago"
                              },
                              "field_of_study": {},
                              "start_date": {
                                "type": "string",
                                "example": "2001-01-01"
                              },
                              "end_date": {
                                "type": "string",
                                "example": "2005-01-01"
                              }
                            }
                          }
                        },
                        "experience_entries": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "id": {
                                "type": "string",
                                "example": "3fdbfd0e"
                              },
                              "title": {
                                "type": "string",
                                "example": "Executive Assistant"
                              },
                              "summary": {
                                "type": "string",
                                "example": "<ul><li>Dealt with contacts and correspondence.</li><li>Managed suppliers, contractors and office systems.</li><li>Maintained handbooks, policies and practices, ensuring they were understood and adhered to by all staff.</li><li>Coordinated and project managed the office relocation and renovation.</li></ul>"
                              },
                              "start_date": {
                                "type": "string",
                                "example": "2013-01-01"
                              },
                              "end_date": {},
                              "company": {
                                "type": "string",
                                "example": "Overflow Furnishings"
                              },
                              "industry": {},
                              "current": {
                                "type": "boolean",
                                "example": true,
                                "default": true
                              }
                            }
                          }
                        },
                        "skills": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "name": {
                                "type": "string",
                                "example": "Administration"
                              }
                            }
                          }
                        },
                        "answers": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "question": {
                                "type": "object",
                                "properties": {
                                  "body": {
                                    "type": "string",
                                    "example": "Do you understand boolean algebra?"
                                  }
                                }
                              },
                              "answer": {
                                "type": "object",
                                "properties": {
                                  "checked": {
                                    "type": "boolean",
                                    "example": true,
                                    "default": true
                                  }
                                }
                              }
                            }
                          }
                        },
                        "resume_url": {},
                        "social_profiles": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "type": {
                                "type": "string",
                                "example": "twitter"
                              },
                              "name": {
                                "type": "string",
                                "example": "Twitter"
                              },
                              "username": {
                                "type": "string",
                                "example": "cindy_sawyers"
                              },
                              "url": {
                                "type": "string",
                                "example": "http://www.twitter.com/cindy_sawyers"
                              }
                            }
                          }
                        },
                        "tags": {
                          "type": "array"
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