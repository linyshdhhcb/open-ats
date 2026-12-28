---
updatedAt: 2026-05-15T14:42:19.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /talent_pool/candidates

Creates a candidate in the talent pool. Required scope: `w_candidates`. Accessible with all token types.

There are a few cases where this might come in handy:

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
> Use this endpoint if you want to create candidates in the account talent pool. To create candidates in specific jobs use the [POST /candidates](https://workable.readme.io/reference/job-candidates-create) endpoint.

> ❗️ Important!
>
> A major difference with the previous API versions is that if the `sourced` flag is not included, candidates are considered as uploaded and not as applied, thus not receiving the "thank you for applying" email.

Here is a list of fields that can be provided:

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
        name (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        This field is optional if `firstname` and `lastname` are provided
      </td>
    </tr>

    <tr>
      <td>
        firstname (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's first name, It's optional if `name` is provided
      </td>
    </tr>

    <tr>
      <td>
        lastname (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's last name, it's optional if `name` is provided
      </td>
    </tr>

    <tr>
      <td>
        email (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's email
      </td>
    </tr>

    <tr>
      <td>
        headline
      </td>

      <td>
        `string`
      </td>

      <td>
        One line description as provided by the candidate or you
      </td>
    </tr>

    <tr>
      <td>
        summary
      </td>

      <td>
        `string`
      </td>

      <td>
        The profile summary provided by the candidate
      </td>
    </tr>

    <tr>
      <td>
        address
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's address
      </td>
    </tr>

    <tr>
      <td>
        phone
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's phone number
      </td>
    </tr>

    <tr>
      <td>
        cover\_letter
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's cover letter
      </td>
    </tr>

    <tr>
      <td>
        education\_entries
      </td>

      <td>
        `array`
      </td>

      <td>
        Explained [below](job-candidates-create#how-can-i-post-the-candidates-education)
      </td>
    </tr>

    <tr>
      <td>
        experience\_entries
      </td>

      <td>
        `array`
      </td>

      <td>
        Explained [below](job-candidates-create#how-can-i-post-the-candidates-experience)
      </td>
    </tr>

    <tr>
      <td>
        skills
      </td>

      <td>
        `string` (list)
      </td>

      <td>
        The candidate's skills.
      </td>
    </tr>

    <tr>
      <td>
        tags
      </td>

      <td>
        `array`
      </td>

      <td>
        A list of the candidate's tags
      </td>
    </tr>

    <tr>
      <td>
        disqualified
      </td>

      <td>
        `boolean`
      </td>

      <td>
        If true, it will mark the candidate as diqualified
      </td>
    </tr>

    <tr>
      <td>
        disqualification\_reason
      </td>

      <td>
        `string`
      </td>

      <td>
        Required only when EOCC is enabled for your account
      </td>
    </tr>

    <tr>
      <td>
        disqualified\_at
      </td>

      <td>
        `string`
      </td>

      <td>
        In ISO 8601 format (YYYY-MM-DD). If you leave this field empty, we will use the current timestamp
      </td>
    </tr>

    <tr>
      <td>
        social\_profiles
      </td>

      <td>
        `array`
      </td>

      <td>
        Explained [below](job-candidates-create#can-i-also-provide-social-profiles-for-my-candidat)
      </td>
    </tr>

    <tr>
      <td>
        domain
      </td>

      <td>
        `string`
      </td>

      <td>
        The source of the candidate
      </td>
    </tr>

    <tr>
      <td>
        recruiter\_key
      </td>

      <td>
        `string`
      </td>

      <td>
        Explained [below](talent-pool-candidates-create#i-am-collaborating-with-recruiters-how-can-i-create-a-candidate-that-is-sourced-by-a-recruiter)
      </td>
    </tr>
  </tbody>
</Table>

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
        resume\_url
      </td>

      <td>
        `string`
      </td>

      <td>
        a url pointing to the candidate’s resume
      </td>
    </tr>
  </tbody>
</Table>

or alternatively you can post the resume encoded in base64 by including a 'resume' key with an object as a value, that has the following keys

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
        name
      </td>

      <td>
        `string`
      </td>

      <td>
        the candidate’s resume name
      </td>
    </tr>

    <tr>
      <td>
        data
      </td>

      <td>
        `string`
      </td>

      <td>
        the candidate’s resume encoded in base64
      </td>
    </tr>
  </tbody>
</Table>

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

The same `image_url`, `image` (base64), and `image_source` fields supported when [creating a candidate on a job](https://workable.readme.io/reference/job-candidates-create#how-can-i-post-the-candidates-image-along-with-the-candidate-information) are also available on this endpoint. Include them inside the `candidate` object of your request body.

## How can I post the candidate’s education?

Candidate’s education is a list of entries. Each entry containing the following fields:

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
        school (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's school
      </td>
    </tr>

    <tr>
      <td>
        degree
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's degree
      </td>
    </tr>

    <tr>
      <td>
        field\_of\_study
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's field of study
      </td>
    </tr>

    <tr>
      <td>
        start\_date
      </td>

      <td>
        `string`
      </td>

      <td>
        In ISO 8601 format (YYYY-MM-DD)
      </td>
    </tr>

    <tr>
      <td>
        end\_date
      </td>

      <td>
        `string`
      </td>

      <td>
        In ISO 8601 format (YYYY-MM-DD)
      </td>
    </tr>
  </tbody>
</Table>

## How can I post the candidate’s experience?

Candidate’s experience is a list of entries. Each entry containing the following fields:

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
        title (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's title
      </td>
    </tr>

    <tr>
      <td>
        summary
      </td>

      <td>
        `string`
      </td>

      <td>
        A summary of the candidate's experience
      </td>
    </tr>

    <tr>
      <td>
        company
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's company
      </td>
    </tr>

    <tr>
      <td>
        industry
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's working industry
      </td>
    </tr>

    <tr>
      <td>
        start\_date
      </td>

      <td>
        `string`
      </td>

      <td>
        In ISO 8601 format (YYYY-MM-DD)
      </td>
    </tr>

    <tr>
      <td>
        end\_date
      </td>

      <td>
        `string`
      </td>

      <td>
        In ISO 8601 format (YYYY-MM-DD)
      </td>
    </tr>

    <tr>
      <td>
        current
      </td>

      <td>
        `boolean`
      </td>

      <td>
        True if candidate still works there
      </td>
    </tr>
  </tbody>
</Table>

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
        type (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        One of the following types: `academiaedu`, `angellist`, `behance`, `bitbucket`, `blogger`, `crunchbase`, `dandyid`, `delicious`, `deviantart`, `digg`, `doyoubuzz`, `dribble`, `dribbble`, `econsultancy`, `facebook`, `flavorsme`, `flickr`, `fullcontact`, `getglue`, `gist`, `github`, `goodreads`, `googleplus`, `gravatar`, `hackernews`, `hiim`, `klout`, `lanyrd`, `linkedin`, `myspace`, `ohloh`, `orkut`, `pinterest`, `quora`, `reddit`, `scribd`, `slideshare`, `stackexchange`, `stackoverflow`, `tumblr`, `twitter`, `typepad`, `vk`, `wordpress`, `xing`
      </td>
    </tr>

    <tr>
      <td>
        username
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's username
      </td>
    </tr>

    <tr>
      <td>
        url (required)
      </td>

      <td>
        `string`
      </td>

      <td>
        The candidate's URL
      </td>
    </tr>
  </tbody>
</Table>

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
    "/talent_pool/{stage}/candidates": {
      "post": {
        "summary": "/talent_pool/candidates",
        "description": "Creates a candidate in the talent pool. Required scope: `w_candidates`. Accessible with all token types.",
        "operationId": "talent-pool-candidates-create",
        "parameters": [
          {
            "name": "stage",
            "in": "path",
            "description": "Depending on the value of the `sourced` flag, candidates are put into the `sourced` or `applied` stage. But you can set this if you want to create a candidate directly in another stage. Values can be retrieved from the `jobs/:shortcode/stages` endpoint",
            "schema": {
              "type": "string"
            },
            "required": true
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