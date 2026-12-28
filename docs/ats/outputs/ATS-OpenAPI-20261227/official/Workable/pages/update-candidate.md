---
updatedAt: 2026-05-15T14:42:19.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id

Partially updates a candidate. Required scope: `w_candidates`. Accessible with all token types.

This can help a user keep the candidate DB in sync with another system.

Here is a list of fields that can be provided:

| key                 | type            | description                                                                            |
| :------------------ | :-------------- | :------------------------------------------------------------------------------------- |
| firstname           | `string`        | The candidate's first name                                                             |
| lastname            | `string`        | The candidate's last name                                                              |
| email               | `string`        | The candidate's email                                                                  |
| headline            | `string`        | One line description as provided by the candidate or you                               |
| summary             | `string`        | The profile summary provided by the candidate                                          |
| address             | `string`        | The candidate's address                                                                |
| phone               | `string`        | The candidate's phone number                                                           |
| texting\_consent    | `string`        | The candidate's texting\_consent. Either `forced` or `declined`.                       |
| cover\_letter       | `string`        | The candidate's cover letter                                                           |
| resume              | `object`        | Explained [below](update-candidate#how-can-i-update-the-candidates-resume-along-with-) |
| resume\_url         | `string`        | Explained [below](update-candidate#how-can-i-update-the-candidates-resume-along-with-) |
| image\_url          | `string`        | Explained [below](update-candidate#how-can-i-update-the-candidates-image-along-with-t) |
| image               | `object`        | Explained [below](update-candidate#how-can-i-update-the-candidates-image-along-with-t) |
| image\_source       | `string`        | Explained [below](update-candidate#how-can-i-update-the-candidates-image-along-with-t) |
| education\_entries  | `array`         | Explained [below](update-candidate#how-can-i-update-the-candidates-education)          |
| experience\_entries | `array`         | Explained [below](update-candidate#how-can-i-update-the-candidates-experience)         |
| skills              | `string` (list) | The candidate's skills.                                                                |
| tags                | `array`         | A list of the candidate's tags                                                         |
| social\_profiles    | `array`         | Explained [below](update-candidate#can-i-also-update-candidates-the-social-profiles)   |

> ❗️ Attention!
>
> For all array keys (`education_entries`, `experience_entries`, `social_profiles`, `tags`) this works like a `PUT` request; i.e the end result will match exactly your input. **Any pre-existing entries or values that are not included in the request will be deleted**. If you provide an empty array as a value, all entries will be deleted. **If you don't provide the top level keys, their values will remain as is**.

Here is the structure of a complete example:

```json
{
  "candidate": {
    "firstname": "Jj",
    "lastname": "Botha",
    "headline": "Professional Administration Manager",
    "summary": "A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions.",
    "address": "25772 Gustave Shore, Iowa, USA",
    "phone": "1-859-557-6573",
    "texting_consent": "forced",
    "email": "jj_botha@fakemail.com",
    "cover_letter": "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.",

    "resume": { "name": "jjBotha.rtf", data: "SGVsbG8h" },
    "image": { "name": "me.jpg", data: "SGVsbG8h" },
    
    "education_entries": [
      { "degree": "MBA", "school": "University of Pennsylvania", "field_of_study": null, "start_date": "2008-03-01", "end_date": "2011-03-30" },
      { "degree": "B.S.", "school": "University of Chicago", "field_of_study": "Marketing Communication & Economics", "start_date": "2004-09-01", "end_date": "2007-03-30" }
    ],

    "experience_entries": [
      {
        "title": "Sales Director",
        "summary": null,
        "start_date": "2011-03-01",
        "end_date": "2014-03-30",
        "current": false,
        "company": "Vox Mobile",
        "industry": "Telecommunications"
      }
    ],

    "tags": [ "globetrotter", "adventurer" ],
    
    "skills": [ "Travel Planning", "Problem Solving"],
    "social_profiles": [
        {
          "type": "twitter",
          "name": "Twitter",
          "username": "jj_botha",
          "url": "http://www.twitter.com/jj_botha"
        },
        {
          "type": "linkedin",
          "name": "LinkedIn",
          "url": "http://www.linkedin.com/in/jj_botha"
        },
        {
          "type": "googleplus",
          "url": "https://plus.google.com/6908286706342698"
        }
    ]
  }
}
```

## How can I update the candidate’s resume along with the candidate information?

You can update the candidate’s resume in `.pdf`, `.doc`, `.docx`, `.rtf` format. The API accepts one of the following:

| key         | type     | description                              |
| :---------- | :------- | :--------------------------------------- |
| resume\_url | `string` | a url pointing to the candidate’s resume |

Alternatively, you can post the resume encoded in base64 by including a 'resume' key with an object as a value, that has the following keys:

| key  | type     | description                              |
| :--- | :------- | :--------------------------------------- |
| name | `string` | the candidate’s resume name              |
| data | `string` | the candidate’s resume encoded in base64 |

Here is an example including a resume encoded in base64 format:

```json
{
  "candidate": {
    "name": "Jj Botha",
    "firstname": "Jj",
    "lastname": "Botha",
    "headline": "Professional Administration Manager",
    "summary": "A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions.",
    "address": "25772 Gustave Shore, Iowa, USA",
    "phone": "1-859-557-6573",
    "email": "jj_botha@fakemail.com",
    "resume": {
      "name": "jj_botha.doc",
      "data": "6622116356e175ed0394b0d=="
    }
  }
}
```

## How can I update the candidate’s image along with the candidate information?

You can update the candidate’s photo (avatar) in common image formats such as `.jpg`, `.jpeg`, `.png`, or `.gif`. The API accepts one of the following at the `candidate` level:

| key           | type     | description                                                                                                                                     |
| :------------ | :------- | :---------------------------------------------------------------------------------------------------------------------------------------------- |
| image\_url    | `string` | A publicly accessible URL of the image. Workable downloads the file from this URL.                                                              |
| image\_source | `string` | Optional. Indicates where the photo came from. Use `candidate` when you want the `image_url` field populated in API responses (see note below). |

Alternatively, post the image encoded in base64 by including an `image` object with these keys:

| key  | type     | description                                                   |
| :--- | :------- | :------------------------------------------------------------ |
| name | `string` | The image file name (include the extension, e.g. `photo.jpg`) |
| data | `string` | The image file encoded in base64                              |

> 📘 `image_url` in responses
>
> The `image_url` field is returned in candidate responses only when the stored photo has `image_source` set to `candidate`. If you omit `image_source` or use another value, the image may still be saved but `image_url` in responses will be `null`.

Example using `image_url`:

```json
{
  "candidate": {
    "image_url": "https://example.com/photo.jpg",
    "image_source": "candidate"
  }
}
```

Example using a base64-encoded image:

```json
{
  "candidate": {
    "image": {
      "name": "photo.jpg",
      "data": "SGVsbG8h"
    },
    "image_source": "candidate"
  }
}
```

Example `curl` request using `image_url`:

```bash
curl -X PATCH "https://{subdomain}.workable.com/spi/v3/accounts/{subdomain}/jobs/{shortcode}/candidates/{candidate_id}" \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "candidate": {
      "image_url": "https://example.com/photo.jpg",
      "image_source": "candidate"
    }
  }'
```

Replace `{subdomain}`, `{shortcode}`, `{candidate_id}`, and `{access_token}` with your account subdomain, job shortcode, candidate id, and OAuth token (requires the `w_candidates` scope).

## How can I update the candidate’s education?

> ❗️ Attention!
>
> This works like a `PUT` request; i.e. the end result will match exactly your input. **Any pre-existing entries or values that are not included in the request will be deleted**.

Candidate’s education is a list of entries. To update an entry you *must* use the id. Each entry may contain the following fields:

| key               | type     | description                                                                                                                  |
| :---------------- | :------- | :--------------------------------------------------------------------------------------------------------------------------- |
| id (optional)     | `string` | The education id. If it is provided, the corresponding education entry will be updated. If not, a new entry will be created. |
| school (required) | `string` | The candidate's school                                                                                                       |
| degree            | `string` | The candidate's degree                                                                                                       |
| field\_of\_study  | `string` | The candidate's field of study                                                                                               |
| start\_date       | `string` | In ISO 8601 format (YYYY-MM-DD)                                                                                              |
| end\_date         | `string` | In ISO 8601 format (YYYY-MM-DD)                                                                                              |

## How can I update the candidate’s experience?

> ❗️ Important!
>
> This works like a `PUT` request; i.e. the end result will match exactly your input. **Any pre-existing entries or values that are not included in the request will be deleted**.

Candidate’s experience is a list of entries. To update an entry you *must* use the id key. Each entry may contain the following fields:

| key              | type      | description                                                                                                                   |
| :--------------- | :-------- | :---------------------------------------------------------------------------------------------------------------------------- |
| id (optional)    | `string`  | The experience id. If it is provided the corresponding experience entry will be updated. If not, a new entry will be created. |
| title (required) | `string`  | The candidate's title                                                                                                         |
| summary          | `string`  | A summary of the candidate's experience                                                                                       |
| company          | `string`  | The candidate's company                                                                                                       |
| industry         | `string`  | The candidate's working industry                                                                                              |
| start\_date      | `string`  | In ISO 8601 format (YYYY-MM-DD)                                                                                               |
| end\_date        | `string`  | In ISO 8601 format (YYYY-MM-DD)                                                                                               |
| current          | `boolean` | True if candidate still works there                                                                                           |

## Can I also update the candidate's social profiles?

> ❗️ Attention!
>
> This works like a `PUT` request; i.e. the end result will match exactly your input. **Any pre-existing entries or values that are not included in the request will be deleted**.

Yes, you can provide social profiles by including the ‘social\_profiles’ section:

```json
{
   "candidate":{
      "name":"John Doe",
      "email":"john.doe@samplemail.com",
      "headline":"Superhero developer",
      "summary":"",
      "address":"",
      "phone":"",

      ....

      "social_profiles":[
         {
            "type":"twitter",
            "username":"Workable",
            "url":"https://twitter.com/workable" 
         }
      ]

      ....

}
```

‘social\_profiles’ is a list of social profiles, and you can provide one social profile url for each social network type. Each entry contains the following fields:

| key             | type     | description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| :-------------- | :------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| type (required) | `string` | One of the following types: `academiaedu`, `angellist`, `behance`, `bitbucket`, `blogger`, `crunchbase`, `dandyid`, `delicious`, `deviantart`, `digg`, `doyoubuzz`, `dribble`, `dribbble`, `econsultancy`, `facebook`, `flavorsme`, `flickr`, `fullcontact`, `getglue`, `gist`, `github`, `goodreads`, `googleplus`, `gravatar`, `hackernews`, `hiim`, `klout`, `lanyrd`, `linkedin`, `myspace`, `ohloh`, `orkut`, `pinterest`, `quora`, `reddit`, `scribd`, `skype`, `slideshare`, `stackexchange`, `stackoverflow`, `tumblr`, `twitter`, `typepad`, `vk`, `wordpress`, `xing` |
| username        | `string` | The candidate's username                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| url (required)  | `string` | The candidate's URL                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |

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
    "/candidates/{id}": {
      "patch": {
        "summary": "/candidates/:id",
        "description": "Partially updates a candidate. Required scope: `w_candidates`. Accessible with all token types.",
        "operationId": "update-candidate",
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
                    "value": "{\n  \"candidate\": {\n    \"id\": \"3fc9a80f\",\n    \"name\": \"Jj Botha\",\n    \"firstname\": null,\n    \"lastname\": null,\n    \"headline\": \"Professional Administration Manager\",\n    \"image_url\": null,\n    \"account\": {\n      \"subdomain\": \"groove-tech\",\n      \"name\": \"Groove Tech\"\n    },\n    \"job\": {\n      \"shortcode\": \"GROOV005\",\n      \"title\": \"Office Manager\"\n    },\n    \"stage\": \"Sourced\",\n    \"disqualified\": false,\n    \"disqualified_at\": null,\n    \"disqualification_reason\": null,\n    \"sourced\": true,\n    \"profile_url\": \"https://groove-tech.workable.com/backend/jobs/376844767/candidates/1070179133\",\n    \"address\": \"25772 Gustave Shore, Iowa, USA\",\n    \"phone\": \"1-859-557-6573\",\n    \"email\": \"jj_botha@fakemail.com\",\n    \"outbound_mailbox\": \"b-6adwdc@outbound.dev-workable.mailgun.org\",\n    \"domain\": null,\n    \"uploader_id\": null,\n    \"created_at\": \"2015-07-09T10:55:53Z\",\n    \"updated_at\": \"2015-07-09T10:55:53Z\",\n    \"cover_letter\": \"Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.\",\n    \"summary\": \"A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions.\",\n    \"education_entries\": [\n      {\n        \"id\": \"3fcbeee1\",\n        \"degree\": \"MBA\",\n        \"school\": \"University of Pennsylvania\",\n        \"field_of_study\": null,\n        \"start_date\": \"2008-03-01\",\n        \"end_date\": \"2011-03-30\"\n      },\n      {\n        \"id\": \"3fcbeee2\",\n        \"degree\": \"B.S.\",\n        \"school\": \"University of Chicago\",\n        \"field_of_study\": \"Marketing Communication & Economics\",\n        \"start_date\": \"2004-09-01\",\n        \"end_date\": \"2007-03-30\"\n      }\n    ],\n    \"experience_entries\": [\n      {\n        \"id\": \"3fdbfd10\",\n        \"title\": \"Sales Director\",\n        \"summary\": null,\n        \"start_date\": \"2011-03-01\",\n        \"end_date\": \"2014-03-30\",\n        \"company\": \"Vox Mobile\",\n        \"industry\": \"Telecommunications\",\n        \"current\": false\n      }\n    ],\n    \"skills\": [\n      {\n        \"name\": \"travel planning\"\n      },\n      {\n        \"name\": \"problem solving\"\n      }\n    ],\n    \"answers\": [\n      {\n        \"question\": {\n          \"body\": \"Explain one aspect of this role you believe you will excel at.\"\n        },\n        \"answer\": {\n          \"body\": \"<p>Planning</p>\"\n        }\n      },\n      {\n        \"question\": {\n          \"body\": \"How many years administrative experience do you have?\"\n        },\n        \"answer\": {\n          \"choices\": [\n            {\n              \"body\": \"Over 5 years\"\n            }\n          ]\n        }\n      }\n    ],\n    \"resume_url\": null,\n    \"social_profiles\": [\n      {\n        \"type\": \"twitter\",\n        \"username\": \"jj_botha\",\n        \"url\": \"http://www.twitter.com/jj_botha\"\n      },\n      {\n        \"type\": \"linkedin\",\n        \"url\": \"http://www.linkedin.com/in/jj_botha\"\n      },\n      {\n        \"type\": \"googleplus\",\n        \"url\": \"https://plus.google.com/6908286706342698\"\n      }\n    ],\n    \"tags\": [\"globetrotter\", \"adventurer\"]\n  }\n}"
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
                          "example": "3fc9a80f"
                        },
                        "name": {
                          "type": "string",
                          "example": "Jj Botha"
                        },
                        "firstname": {},
                        "lastname": {},
                        "headline": {
                          "type": "string",
                          "example": "Professional Administration Manager"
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
                          "example": "Sourced"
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
                          "example": true,
                          "default": true
                        },
                        "profile_url": {
                          "type": "string",
                          "example": "https://groove-tech.workable.com/backend/jobs/376844767/candidates/1070179133"
                        },
                        "address": {
                          "type": "string",
                          "example": "25772 Gustave Shore, Iowa, USA"
                        },
                        "phone": {
                          "type": "string",
                          "example": "1-859-557-6573"
                        },
                        "email": {
                          "type": "string",
                          "example": "jj_botha@fakemail.com"
                        },
                        "outbound_mailbox": {
                          "type": "string",
                          "example": "b-6adwdc@outbound.dev-workable.mailgun.org"
                        },
                        "domain": {},
                        "uploader_id": {},
                        "created_at": {
                          "type": "string",
                          "example": "2015-07-09T10:55:53Z"
                        },
                        "updated_at": {
                          "type": "string",
                          "example": "2015-07-09T10:55:53Z"
                        },
                        "cover_letter": {
                          "type": "string",
                          "example": "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
                        },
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
                                "example": "MBA"
                              },
                              "school": {
                                "type": "string",
                                "example": "University of Pennsylvania"
                              },
                              "field_of_study": {},
                              "start_date": {
                                "type": "string",
                                "example": "2008-03-01"
                              },
                              "end_date": {
                                "type": "string",
                                "example": "2011-03-30"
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
                                "example": "3fdbfd10"
                              },
                              "title": {
                                "type": "string",
                                "example": "Sales Director"
                              },
                              "summary": {},
                              "start_date": {
                                "type": "string",
                                "example": "2011-03-01"
                              },
                              "end_date": {
                                "type": "string",
                                "example": "2014-03-30"
                              },
                              "company": {
                                "type": "string",
                                "example": "Vox Mobile"
                              },
                              "industry": {
                                "type": "string",
                                "example": "Telecommunications"
                              },
                              "current": {
                                "type": "boolean",
                                "example": false,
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
                                "example": "travel planning"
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
                                    "example": "Explain one aspect of this role you believe you will excel at."
                                  }
                                }
                              },
                              "answer": {
                                "type": "object",
                                "properties": {
                                  "body": {
                                    "type": "string",
                                    "example": "<p>Planning</p>"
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
                              "username": {
                                "type": "string",
                                "example": "jj_botha"
                              },
                              "url": {
                                "type": "string",
                                "example": "http://www.twitter.com/jj_botha"
                              }
                            }
                          }
                        },
                        "tags": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "globetrotter"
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
          },
          "422": {
            "description": "422",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": "{\n  \"error\": \"Validation failed: Email candidate already exists\",\n  \"validation_errors\": {\n    \"email\": [\n      \"candidate already exists\"\n    ]\n  }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Validation failed: Email candidate already exists"
                    },
                    "validation_errors": {
                      "type": "object",
                      "properties": {
                        "email": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "candidate already exists"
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