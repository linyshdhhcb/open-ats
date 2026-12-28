---
updatedAt: 2026-05-15T14:42:19.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /jobs/:shortcode/candidates

Creates a candidate at the specified job. Required scope: `w_candidates`. Accessible with all token types.

This endpoint creates candidates in a specific job. There are a few cases where this might come in handy:

* **Custom application form**: If you have built an application form on your web site that you’d like to keep using, you can continue to have candidates apply using that form and then use the API to transfer the candidates to your Workable account.
* **Migration of existing candidates**: If you have a list of candidates in a spreadsheet or in another system, you can use the API to create all these candidates in Workable.
* **Integration with other systems**: Any system that holds people profiles can use the API to transfer these profiles to Workable.

> 📘 Process as uploaded or applied?
>
> Candidates created through the API can be processed by Workable either as candidates uploaded by a Workable user or as candidates that applied through the application form. The difference is that, in the latter case,  they will also receive a ‘thank you for applying’ email.
>
> You can create an 'applied' candidate by including the `"sourced": false` at the root level. This will ensure that the candidate does receive the “thank you for applying” e-mail.

> 🚧 Candidates in job or talent pool?
>
> Use this endpoint if you want to create candidates in a specific jobs. To create candidates in the account's talent pool use the [POST /talent\_pool/candidates](https://workable.readme.io/reference/talent-pool-candidates-create) endpoint.

> ❗️ Important!
>
> A major difference with the previous API versions is that if the `sourced` flag is not included, candidates are considered as uploaded and not as applied, thus not receiving the "thank you for applying" email.

Here is a list of fields that can be provided:

| key                      | type            | description                                                                                                                             |
| :----------------------- | :-------------- | :-------------------------------------------------------------------------------------------------------------------------------------- |
| name (required)          | `string`        | This field is optional if `firstname` and `lastname` are provided                                                                       |
| firstname (required)     | `string`        | The candidate's first name, It's optional if `name` is provided                                                                         |
| lastname (required)      | `string`        | The candidate's last name, it's optional if `name` is provided                                                                          |
| email (required)         | `string`        | The candidate's email                                                                                                                   |
| headline                 | `string`        | One line description as provided by the candidate or you                                                                                |
| summary                  | `string`        | The profile summary provided by the candidate                                                                                           |
| address                  | `string`        | The candidate's address                                                                                                                 |
| phone                    | `string`        | The candidate's phone number                                                                                                            |
| cover\_letter            | `string`        | The candidate's cover letter                                                                                                            |
| education\_entries       | `array`         | Explained [below](job-candidates-create#how-can-i-post-the-candidates-education)                                                        |
| experience\_entries      | `array`         | Explained [below](job-candidates-create#how-can-i-post-the-candidates-experience)                                                       |
| answers                  | `array`         | Explained [below](job-candidates-create#how-can-i-post-the-candidates-answers)                                                          |
| skills                   | `string` (list) | The candidate's skills.                                                                                                                 |
| tags                     | `array`         | A list of the candidate's tags                                                                                                          |
| disqualified             | `boolean`       | If true, it will mark the candidate as diqualified                                                                                      |
| disqualification\_reason | `string`        | Required only when EOCC is enabled for your account                                                                                     |
| disqualified\_at         | `string`        | In ISO 8601 format (YYYY-MM-DD). If you leave this field empty, we will use the current timestamp                                       |
| social\_profiles         | `array`         | Explained [below](job-candidates-create#can-i-also-provide-social-profiles-for-my-candidat)                                             |
| image\_url               | `string`        | Explained [below](job-candidates-create#how-can-i-post-the-candidates-image-along-with-the-candidate-information)                       |
| image                    | `object`        | Explained [below](job-candidates-create#how-can-i-post-the-candidates-image-along-with-the-candidate-information)                       |
| image\_source            | `string`        | Explained [below](job-candidates-create#how-can-i-post-the-candidates-image-along-with-the-candidate-information)                       |
| domain                   | `string`        | The source of the candidate                                                                                                             |
| recruiter\_key           | `string`        | Explained [below](job-candidates-create#i-am-collaborating-with-recruiters-how-can-i-create-a-candidate-that-is-sourced-by-a-recruiter) |

Here is the structure of a complete example:

```json
{
  "sourced": true,
  "candidate": {
    "name": "Jj Botha",
    "firstname": "Jj",
    "lastname": "Botha",
    "headline": "Professional Administration Manager",
    "summary": "A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions.",
    "address": "25772 Gustave Shore, Iowa, USA",
    "phone": "1-859-557-6573",
    "email": "jj_botha@fakemail.com",
    "cover_letter": "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.",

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

    "answers": [
      {
        "question_key": "2128d717",
        "body": "Planning"
      },
      {
        "question_key": "3399e6cd",
        "choices": ["1e477229"]
      }
    ],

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

## How can I post the candidate’s resume along with the candidate information?

You can post the candidate’s resume in `.pdf`, `.doc`, `.docx`, `.rtf` format. The API accepts one of the following

| key         | type     | description                              |
| :---------- | :------- | :--------------------------------------- |
| resume\_url | `string` | a url pointing to the candidate’s resume |

or alternatively you can post the resume encoded in base64 by including a 'resume' key with an object as a value, that has the following keys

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

## How can I post the candidate’s image along with the candidate information?

You can post the candidate’s photo (avatar) in common image formats such as `.jpg`, `.jpeg`, `.png`, or `.gif`. The API accepts one of the following:

| key           | type     | description                                                                                                                                                                                                                                                                                     |
| :------------ | :------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| image\_url    | `string` | A publicly accessible URL of the image. Workable downloads the file from this URL.                                                                                                                                                                                                              |
| image\_source | `string` | Optional. Indicates where the photo came from. Use `candidate` when the photo was provided by the candidate or your integration and you want the `image_url` field populated in API responses (see note below). You may use other values (for example `linkedin`) to record an external source. |

Alternatively, you can post the image encoded in base64 by including an `image` key with an object as a value that has the following keys:

| key  | type     | description                                                   |
| :--- | :------- | :------------------------------------------------------------ |
| name | `string` | The image file name (include the extension, e.g. `photo.jpg`) |
| data | `string` | The image file encoded in base64                              |

> 📘 `image_url` in responses
>
> The `image_url` field is returned in candidate responses only when the stored photo has `image_source` set to `candidate`. If you omit `image_source` or use another value, the image may still be saved but `image_url` in GET/create/update responses will be `null`.

> 🚧 Invalid or unreachable `image_url`
>
> If the image cannot be downloaded or fails validation during create, the candidate is still created and the image is skipped (the request is retried without the image). For update requests, an invalid `image_url` returns an error.

Here is an example using `image_url`:

```json
{
  "sourced": true,
  "candidate": {
    "name": "Jane Doe",
    "email": "jane.doe@example.com",
    "image_url": "https://example.com/photo.jpg",
    "image_source": "candidate"
  }
}
```

Here is an example including an image encoded in base64:

```json
{
  "sourced": true,
  "candidate": {
    "name": "Jane Doe",
    "email": "jane.doe@example.com",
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
curl -X POST "https://{subdomain}.workable.com/spi/v3/accounts/{subdomain}/jobs/{shortcode}/candidates" \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "sourced": true,
    "candidate": {
      "name": "Jane Doe",
      "email": "jane.doe@example.com",
      "image_url": "https://example.com/photo.jpg",
      "image_source": "candidate"
    }
  }'
```

Replace `{subdomain}`, `{shortcode}`, and `{access_token}` with your account subdomain, job shortcode, and OAuth token (requires the `w_candidates` scope).

## How can I post the candidate’s education?

Candidate’s education is a list of entries. Each entry containing the following fields:

| key               | type     | description                     |
| :---------------- | :------- | :------------------------------ |
| school (required) | `string` | The candidate's school          |
| degree            | `string` | The candidate's degree          |
| field\_of\_study  | `string` | The candidate's field of study  |
| start\_date       | `string` | In ISO 8601 format (YYYY-MM-DD) |
| end\_date         | `string` | In ISO 8601 format (YYYY-MM-DD) |

## How can I post the candidate’s experience?

Candidate’s experience is a list of entries. Each entry containing the following fields:

| key              | type      | description                             |
| :--------------- | :-------- | :-------------------------------------- |
| title (required) | `string`  | The candidate's title                   |
| summary          | `string`  | A summary of the candidate's experience |
| company          | `string`  | The candidate's company                 |
| industry         | `string`  | The candidate's working industry        |
| start\_date      | `string`  | In ISO 8601 format (YYYY-MM-DD)         |
| end\_date        | `string`  | In ISO 8601 format (YYYY-MM-DD)         |
| current          | `boolean` | True if candidate still works there     |

## How can I post the candidate's answers?

Each workable position can have a list of associated questions that can be retrieved from the  `/jobs/:shortcode/questions` endpoint. For each question, an answer can be provided by adding the answers list in the posted data. For each question, add to the answers list the following attributes based on question’s type.

**Free text questions**

| key                      | type     | description              |
| :----------------------- | :------- | :----------------------- |
| question\_key (required) | `string` | The question key         |
| body (required)          | `string` | The candidate's response |

**Short text questions**

| key                      | type     | description                                       |
| :----------------------- | :------- | :------------------------------------------------ |
| question\_key (required) | `string` | The question key                                  |
| body (required)          | `string` | The candidate's response (maximum 128 characters) |

**Boolean questions**

| key                      | type      | description      |
| :----------------------- | :-------- | :--------------- |
| question\_key (required) | `string`  | The question key |
| checked (required)       | `boolean` | true \| false    |

**Multiple choice questions**

| key                      | type     | description                                                                   |
| :----------------------- | :------- | :---------------------------------------------------------------------------- |
| question\_key (required) | `string` | The question key                                                              |
| choices (required)       | `array`  | \[choices\_ids]. For single answer questions provide only one selected choice |

**Dropdown questions**

| key                      | type     | description                                       |
| :----------------------- | :------- | :------------------------------------------------ |
| question\_key (required) | `string` | The question key                                  |
| choices (required)       | `array`  | \[choices\_ids]. Provide only one selected choice |

**Date questions**

| key                      | type     | description                                     |
| :----------------------- | :------- | :---------------------------------------------- |
| question\_key (required) | `string` | The question key                                |
| date                     | `string` | The date in ISO 8601 format (i.e. "2017-05-22") |

**Numeric question**

| key                      | type     | description                                                                               |
| :----------------------- | :------- | :---------------------------------------------------------------------------------------- |
| question\_key (required) | `string` | The question key                                                                          |
| value                    | `number` | The value may be an integer or floating point number (use '.' as decimal point separator) |

**File question**

| key                      | type     | description                              |
| :----------------------- | :------- | :--------------------------------------- |
| question\_key (required) | `string` | The question key                         |
| file\_url                | `string` | a url pointing to the candidate’s answer |

or alternatively you can post the answer encoded in base64 by including a file key with an object as a value, that has the following keys:

| key  | type     | description                              |
| :--- | :------- | :--------------------------------------- |
| name | `string` | The file name                            |
| data | `string` | The candidate’s answer encoded in base64 |

You can have a look below:

```json Example answers
{
  "answers": [
    {
      "question_key": "dc3e",
      "body": "Sublime Editor"
    },
    {
      "question_key": "2d30",
      "checked": true
    },
    {
      "question_key": "dc3f",
      "choices": ["e2b", "e2d"]
    },
    {
      "question_key": "dc3b",
      "date": "2017-01-28"
    },
    {
      "question_key": "dc3c",
      "value": 21.87
    },
    {
      "question_key": "dc3d",
      "file": {
        "name": "answer.pdf",
        "data": "SGVsbG8h....SbGh"
      }
    }
  ]
}
```

## I am collaborating with recruiters. How can I create a candidate that is sourced by a recruiter?

You can include the recruiter\_key in the posted data. Recruiter keys can be retrieved from the `jobs/:shortcode/recruiters` endpoint.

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

      "recruiter_key":"a34526b"

      ....

}
```

## Can I also provide social profiles for my candidates?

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

| key             | type     | description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| :-------------- | :------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| type (required) | `string` | One of the following types: `academiaedu`, `angellist`, `behance`, `bitbucket`, `blogger`, `crunchbase`, `dandyid`, `delicious`, `deviantart`, `digg`, `doyoubuzz`, `dribble`, `dribbble`, `econsultancy`, `facebook`, `flavorsme`, `flickr`, `fullcontact`, `getglue`, `gist`, `github`, `goodreads`, `googleplus`, `gravatar`, `hackernews`, `hiim`, `klout`, `lanyrd`, `linkedin`, `myspace`, `ohloh`, `orkut`, `pinterest`, `quora`, `reddit`, `scribd`, `slideshare`, `stackexchange`, `stackoverflow`, `tumblr`, `twitter`, `typepad`, `vk`, `wordpress`, `xing` |
| username        | `string` | The candidate's username                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| url (required)  | `string` | The candidate's URL                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |

## How can I post candidates that are already disqualified?

You can do that by including the `"disqualified": true` along with the candidate’s data. This will ensure that the candidate is marked disqualified in workable. Notice that if EOCC is enabled for your account, you will also need to provide the `"disqualification_reason": "some reason"` field too.

```json
{
   "candidate":{
      "name":"John Doe",
      "email":"john.doe@samplemail.com",
      ....
      "disqualified":true
      ....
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
    "/jobs/{shortcode}/candidates": {
      "post": {
        "summary": "/jobs/:shortcode/candidates",
        "description": "Creates a candidate at the specified job. Required scope: `w_candidates`. Accessible with all token types.",
        "operationId": "job-candidates-create",
        "parameters": [
          {
            "name": "stage",
            "in": "query",
            "description": "Depending on the value of the `sourced` flag, candidates are put into the `sourced` or `applied` stage. But you can set this if you want to create a candidate directly in another stage. Values can be retrieved from the `jobs/:shortcode/stages` endpoint",
            "schema": {
              "type": "string"
            }
          },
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
        "requestBody": {
          "content": {
            "application/json": {
              "schema": {
                "type": "object",
                "properties": {
                  "candidate": {
                    "type": "string",
                    "description": "The candidate data",
                    "format": "json"
                  },
                  "sourced": {
                    "type": "boolean",
                    "description": "Indication that a candidate is sourced (Uploaded) or not (Applied)",
                    "default": true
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
                    "value": "{\n  \"status\": \"created\",\n  \"candidate\": {\n    \"id\": \"3fc9a80f\",\n    \"name\": \"Jj Botha\",\n    \"firstname\": null,\n    \"lastname\": null,\n    \"headline\": \"Professional Administration Manager\",\n    \"account\": {\n      \"subdomain\": \"groove-tech\",\n      \"name\": \"Groove Tech\"\n    },\n    \"job\": {\n      \"shortcode\": \"GROOV005\",\n      \"title\": \"Office Manager\"\n    },\n    \"stage\": \"Sourced\",\n    \"disqualified\": false,\n    \"disqualified_at\": null,\n    \"disqualification_reason\": null,\n    \"sourced\": true,\n    \"profile_url\": \"https://groove-tech.workable.com/backend/jobs/376844767/candidates/1070179133\",\n    \"address\": \"25772 Gustave Shore, Iowa, USA\",\n    \"phone\": \"1-859-557-6573\",\n    \"email\": \"jj_botha@fakemail.com\",\n    \"outbound_mailbox\": \"b-6adwdc@outbound.dev-workable.mailgun.org\",\n    \"domain\": null,\n    \"uploader_id\": null,\n    \"created_at\": \"2015-07-09T10:55:53Z\",\n    \"updated_at\": \"2015-07-09T10:55:53Z\",\n    \"cover_letter\": \"Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.\",\n    \"summary\": \"A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions.\",\n    \"education_entries\": [\n      {\n        \"id\": \"3fcbeedf\",\n        \"degree\": \"MBA\",\n        \"school\": \"University of Pennsylvania\",\n        \"field_of_study\": null,\n        \"start_date\": \"2008-03-01\",\n        \"end_date\": \"2011-03-30\"\n      },\n      {\n        \"id\": \"3fcbeee0\",\n        \"degree\": \"B.S.\",\n        \"school\": \"University of Chicago\",\n        \"field_of_study\": \"Marketing Communication & Economics\",\n        \"start_date\": \"2004-09-01\",\n        \"end_date\": \"2007-03-30\"\n      }\n    ],\n    \"experience_entries\": [\n      {\n        \"id\": \"3fdbfd0d\",\n        \"title\": \"Sales Director\",\n        \"summary\": null,\n        \"start_date\": \"2011-03-01\",\n        \"end_date\": \"2014-03-30\",\n        \"company\": \"Vox Mobile\",\n        \"industry\": \"Telecommunications\",\n        \"current\": false\n      }\n    ],\n    \"skills\": [\n      {\n        \"name\": \"travel planning\"\n      },\n      {\n        \"name\": \"problem solving\"\n      }\n    ],\n    \"answers\": [\n      {\n        \"question\": {\n          \"body\": \"Explain one aspect of this role you believe you will excel at.\"\n        },\n        \"answer\": {\n          \"body\": \"<p>Planning</p>\"\n        }\n      },\n      {\n        \"question\": {\n          \"body\": \"How many years administrative experience do you have?\"\n        },\n        \"answer\": {\n          \"choices\": [\n            {\n              \"body\": \"Over 5 years\"\n            }\n          ]\n        }\n      }\n    ],\n    \"resume_url\": null,\n    \"social_profiles\": [\n      {\n        \"type\": \"twitter\",\n        \"username\": \"jj_botha\",\n        \"url\": \"http://www.twitter.com/jj_botha\"\n      },\n      {\n        \"type\": \"linkedin\",\n        \"url\": \"http://www.linkedin.com/in/jj_botha\"\n      },\n      {\n        \"type\": \"googleplus\",\n        \"url\": \"https://plus.google.com/6908286706342698\"\n      }\n    ],\n    \"tags\": []\n  }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "status": {
                      "type": "string",
                      "example": "created"
                    },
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
                                "example": "3fcbeedf"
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
                                "example": "3fdbfd0d"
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