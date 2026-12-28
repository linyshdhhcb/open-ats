---
updatedAt: 2025-06-12T11:26:26.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# /search/new/candidates

Calling this endpoint will return a collection of the company's candidates.

> 📘 Limits
>
> A call without parameters returns **60 candidates** - just like the default pagination in Recruitee
>
> Maximum number of candidates that can be returned with a single call is **10 000** - setting the **limit** parameter above the limit will return "Server internal error"

> 👍 Note for Time filters
>
> When applying filters involving time (e.g., *created\_at*), ensure you use **Unix Time** format. For easy conversion, refer to the Unix Time Stamp [website](https://www.unixtimestamp.com/). This requirement applies to all fields in the column **Possible values** marked **timestamp**.

Candidates search accepts filters in a form of JSON array.

| Field                                                                       | Type of filter                                                           | Possible values                                               | Example                                                                                        |
| --------------------------------------------------------------------------- | ------------------------------------------------------------------------ | ------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| all                                                                         | query                                                                    | any string                                                    | \{"field":"all","query":"Smith"}                                                               |
| average\_score                                                              | gte (>=), gt (>), lte (<=), lt (<)                                       | percentage values                                             | \{"field":"average\_score","gte":76,"lte":100}                                                 |
| average\_score                                                              | has\_any, has\_none, has\_hidden                                         | TRUE                                                          | \{"field":"average\_score","has\_none":true} \{"field":"average\_score","has\_any":true}       |
| created\_at (UI: Date created)                                              | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"field":"created\_at","gte":1548975600,"lte":1549061999}                                     |
| emails\_received\_from\_admins\_ids (UI: Candidate received emails from...) | has\_any, has\_none                                                      | TRUE                                                          | \{"field":"emails\_received\_from\_admins\_ids","has\_any":true}                               |
| emails\_received\_from\_admins\_ids (UI: Candidate received emails from...) | has\_one\_of, has\_all\_of, has\_none\_of                                | array of IDs                                                  | \{"field":"emails\_received\_from\_admins\_ids","has\_one\_of":\[4256]}                        |
| emails\_sent\_to\_admins\_ids (UI: Candidate sent emails to...)             | has\_any, has\_none                                                      | TRUE                                                          | \{"field":"emails\_sent\_to\_admins\_ids","has\_any":true}                                     |
| emails\_sent\_to\_admins\_ids (UI: Candidate sent emails to...)             | has\_one\_of, has\_all\_of, has\_none\_of                                | array of IDs                                                  | \{"field":"emails\_sent\_to\_admins\_ids","has\_one\_of":\[4191]}                              |
| gdpr\_expires\_at (UI: Retention period ends within...)                     | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"field":"gdpr\_expires\_at","gte":1548975600,"lte":1549061999}                               |
| gdpr\_uncompleted\_change\_request\_created\_at (UI: Correction requests)   | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"field":"gdpr\_uncompleted\_change\_request\_created\_at","gte":0}                           |
| gdpr\_uncompleted\_removal\_request\_created\_at (UI: Removal requests)     | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"field":"gdpr\_uncompleted\_removal\_request\_created\_at","gte":0}                          |
| has\_cover\_letter (UI: Cover letter)                                       | eq                                                                       | true, false                                                   | \{"field":"has\_cover\_letter","eq":true}                                                      |
| has\_cv (UI: CV or resume)                                                  | eq                                                                       | true, false                                                   | \{"field":"has\_cv","eq":true}                                                                 |
| has\_email (UI: Email address)                                              | eq                                                                       | true, false                                                   | \{"field":"has\_email","eq":true}                                                              |
| interviewers\_ids (UI: Evaluated by)                                        | has\_any                                                                 | TRUE                                                          | \{"field":"interviewers\_ids","has\_any":true}                                                 |
| interviewers\_ids (UI: Not evaluated by)                                    | has\_none                                                                | TRUE                                                          | \{"field":"interviewers\_ids","has\_none":true}                                                |
| interviewers\_ids (UI: Evaluated by)                                        | has\_one\_of, has\_all\_of                                               | array of IDs                                                  | \{"field":"interviewers\_ids","has\_one\_of":\[4256]}                                          |
| job\_fit\_score (UI: Job fit score)                                         | gte (>=), gt (>), lte (<=), lt (<)                                       | percentage values                                             | \{"field":"job\_fit\_score","gte":76,"lte":100}                                                |
| job\_fit\_score (UI: Job fit score)                                         | has\_any, has\_none, has\_hidden                                         | TRUE                                                          | \{"field":"job\_fit\_score","has\_none":true} \{"field":"job\_fit\_score","has\_any":true}     |
| last\_activity\_at                                                          | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"field":"last\_activity\_at","gte":1548975600,"lte":1549061999}                              |
| positive\_ratings (UI: Evaluations)                                         | gte (>=), gt (>), lte (<=), lt (<)                                       | percentage values                                             | \{"field":"positive\_ratings","gte":76,"lte":100}                                              |
| positive\_ratings (UI: Evaluations)                                         | has\_any, has\_none                                                      | TRUE                                                          | \{"field":"positive\_ratings","has\_none":true} \{"field":"positive\_ratings","has\_any":true} |
| source (UI: Candidate origin)                                               | in, not\_in                                                              | array of strings; \["career\_site","email","manual","import"] | \{"field":"source","in":\["career\_site"]}                                                     |
| status (UI: Candidate Status)                                               | in                                                                       | array of strings; \["Qualified", "Disqualified", "New"]       | \{"field":"status","in":\["qualified"]}                                                        |
| updated\_at                                                                 | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"field":"updated\_at","gte":1548975600,"lte":1549061999}                                     |
| address                                                                     | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"address", "has\_any":true}                                                         |
| address, text (UI: Address contains/does not contain)                       | contains, not\_contains                                                  | array of strings                                              | \{"filter":"address", "text": \{"contains":\["street"]}}                                       |
| admin, id (UI: Added by)                                                    | has\_any                                                                 | TRUE                                                          | \{"filter":"admin","id":\{"has\_any":true}}                                                    |
| admin, id (UI: Added by)                                                    | in, not\_in                                                              | array of IDs                                                  | \{"filter":"admin", "id":\{"not\_in":\[123]}}                                                  |
| boolean\_ *(candidate*\* "\*yes/no field title"\*\*)                        | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"boolean\_is\_available", "has\_any":true}                                          |
| boolean\_ *(candidate*\* "\*yes/no field title"\*\*), flag                  | eq                                                                       | true, false                                                   | \{"filter":"boolean\_is\_available", "flag":\{"eq":true}}                                      |
| date\_of\_birth                                                             | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"date\_of\_birth", "has\_any":true}                                                 |
| date\_of\_birth, date                                                       | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"filter":"date\_of\_birth", "date":\{"lte":946684800}}                                       |
| disqualifies, kind                                                          | in, not\_in                                                              | array of strings ("admin", "system")                          | \{"filter":"disqualifies", "kind":\{"in":\["admin"]}}                                          |
| disqualifies, reason                                                        | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"disqualifies", "reason":\{"has\_any":true}}                                        |
| disqualifies, reason                                                        | in, not\_in, all\_in                                                     | array of strings                                              | \{"filter":"disqualifies", "reason":\{"in":\["Not a fit"]}}                                    |
| dropdown\_\* (candidate **"\*dropdown field title"**)                       | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"dropdown\_mentor", "has\_any":true}                                                |
| dropdown\_\* (candidate **"\*dropdown field title"**), value                | in, not\_in                                                              | array of strings                                              | \{"filter":"dropdown\_mentor", "value":\{"in":\["John"]}}                                      |
| education                                                                   | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"education", "has\_any":true}                                                       |
| education, degree (UI: Degree contains/does not contain)                    | contains, not\_contains                                                  | array of strings                                              | \{"filter":"education", "degree":\{"contains":\["major"]}}                                     |
| education, description                                                      | contains, not\_contains                                                  | array of strings                                              | \{"filter":"education", "description":\{"contains":\["programming"]}}                          |
| education, start\_date                                                      | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"filter":"education", "start\_date":\{"gte": 946684800}}                                     |
| education, end\_date                                                        | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"filter":"education", "end\_date":\{"gte": 946684800}}                                       |
| education, major                                                            | contains, not\_contains                                                  | array of strings                                              | \{"filter":"education", "major":\{"contains":\["biology"]}}                                    |
| education, school                                                           | contains, not\_contains                                                  | array of strings                                              | \{"filter":"education", "school":\{"contains":\["university"]}}                                |
| eeo\_status, template\_name                                                 | in                                                                       | array of strings                                              | \{"filter":"eeo\_status", "template\_name":\{"in":\["x"]}}                                     |
| eeo\_data\_status                                                           | in                                                                       |                                                               | \{"filter":"eeo\_data\_status","in":\["completed"]}                                            |
| events                                                                      | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"events", "has\_any":true}                                                          |
| events, kind                                                                | in, not\_in                                                              | array of strings; \["meeting","onsite","video", "call"]       | \{"filter":"events", "kind":\{"in":\["meeting"]}}                                              |
| events, starts\_at                                                          | gte (>=), gt (>), lte (<=), lt (<), not\_gte, not\_gt, not\_lte, not\_lt | timestamp (string / number)                                   | \{"filter":"events", "starts\_at":\{"gte": 1549061999}}                                        |
| experience                                                                  | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"experience", "has\_any":true}                                                      |
| experience, company                                                         | contains, not\_contains                                                  | array of strings                                              | \{"filter":"experience", "company":\{"contains":\["Tellent"]}}                                 |
| experience, description                                                     | contains, not\_contains                                                  | array of strings                                              | \{"filter":"experience", "description":\{"contains":\["programming"]}}                         |
| experience, start\_date                                                     | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"filter":"experience", "start\_date":\{"gte": 1549061999}}                                   |
| experience, end\_date                                                       | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"filter":"experience", "end\_date":\{"gte": 1549061999}}                                     |
| experience, location                                                        | contains, not\_contains                                                  | array of strings                                              | \{"filter":"experience", "location":\{"contains":\["London"]}}                                 |
| experience, title                                                           | contains, not\_contains                                                  | array of strings                                              | \{"filter":"experience", "title":\{"contains":\["manager"]}}                                   |
| followers, id                                                               | has\_any, has\_none                                                      | TRUE                                                          | \{"field":"followers","has\_any":true}                                                         |
| followers, id                                                               | in, not\_in, all\_in                                                     | array of IDs                                                  | \{"filter":"followers","id":\{"not\_in":\[123]}}                                               |
| gender                                                                      | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"gender", "has\_any":true}                                                          |
| gender, value                                                               | in, not\_in                                                              | array of strings                                              | \{"filter":"gender", "value":\{"in":\["female"]}}                                              |
| hiring, hired\_at                                                           | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"filter":"hiring", "hired\_at":\{"gte":946684800}}                                           |
| hiring, job\_starts\_at                                                     | gte (>=), gt (>), lte (<=), lt (<)                                       | timestamp (string / number)                                   | \{"filter":"hiring", "job\_starts\_at":\{"gte":946684800}}                                     |
| hiring, status                                                              | in                                                                       | array of strings                                              | \{"filter":"hiring", "status":\{"in":\["active"]}}                                             |
| interviewers, id                                                            | in, not\_in                                                              | array of IDs (int)                                            | \{"filter":"interviewers","id":\{"not\_in":\[4256]}}                                           |
| jobs                                                                        | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"jobs", "has\_any":true}                                                            |
| jobs, city                                                                  | in, not\_in                                                              | array of strings                                              | \{"filter":"jobs", "city":\{"in":\["Chicago"]}}                                                |
| jobs, country\_code                                                         | in, not\_in                                                              | array of strings                                              | \{"filter":"jobs", "country\_code":\{"in":\["US"]}}                                            |
| jobs, department\_id                                                        | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"jobs", "department\_id":\{"has\_any":true}}                                        |
| jobs, department\_id                                                        | in, not\_in                                                              | array of numbers / strings                                    | \{"filter":"jobs", "department\_id":\{"in":\[1758224]}}                                        |
| jobs, id                                                                    | has\_any, has\_none, has\_any\_followed, has\_none\_followed             | TRUE                                                          | \{"filter":"jobs", "id":\{"has\_any":true}}                                                    |
| jobs, id                                                                    | in, not\_in, all\_in                                                     | array of IDs (int)                                            | \{"filter":"jobs", "id":\{"in":\[1]}}                                                          |
| jobs, locations.id                                                          | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"jobs", "locations.id":\{"has\_any":true}}                                          |
| jobs, locations.id                                                          | in, not\_in                                                              | array of IDs (int)                                            | \{"filter":"jobs", "locations.id":\{"in":\[2]}}                                                |
| jobs, state\_code                                                           | in, not\_in                                                              | array of strings                                              | \{"filter":"jobs", "state\_code":\{"in":\["AZ"]}}                                              |
| jobs, status                                                                | in, not\_in                                                              | array of strings                                              | \{"filter":"jobs", "status":\{"in":\["applied"]}}                                              |
| language\_skill                                                             | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"language\_skill", "has\_any":true}                                                 |
| language\_skill, language\_code                                             | in, not\_in, has\_all\_of                                                | array of strings                                              | \{"filter":"language\_skill", "language\_code":\{"in":\["en"]}}                                |
| locations, id                                                               | in, not\_in                                                              | array of IDs (int)                                            | \{"filter":"locations", "id":\{"in":\[1]}}                                                     |
| multi*line*\* (candidate **"\*multi-line field title"**)                    | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"multi\_line\_interests", "has\_any":true}                                          |
| multi*line*\* (candidate **"\*multi-line field title"**), text              | contains, not\_contains                                                  | array of strings                                              | \{"filter":"multi\_line\_interests", "text":\{"contains":\["swimming"]}}                       |
| nationality                                                                 | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"nationality", "has\_any":true}                                                     |
| nationality, country\_code                                                  | in, not\_in                                                              | array of strings                                              | \{"filter":"nationality", "country\_code":\{"in":\["US"]}}                                     |
| potential\_duplicate                                                        | eq                                                                       | true, false                                                   | \{"filter":"potential\_duplicate", "eq":true}                                                  |
| questionnaire\_answers                                                      | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"questionnaire\_answers", "has\_any":true}                                          |
| questionnaire\_answers, question\_title                                     | in, not\_in                                                              | array of strings                                              | \{"filter":"questionnaire\_answers", "question\_title":\{"in":\["Describe your experience"]}}  |
| questionnaires\_filled                                                      | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"questionnaires\_filled", "has\_any":true}                                          |
| questionnaires\_filled, template\_name                                      | in, not\_in                                                              | array of strings                                              | \{"filter":"questionnaires\_filled", "template\_name":\{"in":\["Initial questionnaire"]}}      |
| questionnaires\_received                                                    | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"questionnaires\_received", "has\_any":true}                                        |
| questionnaires\_received, template\_name                                    | in, not\_in                                                              | array of strings                                              | \{"filter":"questionnaires\_received", "template\_name":\{"in":\["Initial questionnaire"]}}    |
| single*line*\* (candidate **"\*single-line field title"**)                  | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"single\_line\_region", "has\_any":true}                                            |
| single*line*\* (candidate **"\*single-line field title"**), text            | contains, not\_contains                                                  | array of strings                                              | \{"filter":"single\_line\_region", "text":\{"contains":\["Europe"]}}                           |
| skills                                                                      | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"skills", "has\_any":true}                                                          |
| skills, text                                                                | in, not\_in, contains, not\_contains, has\_all\_of                       | array of strings                                              | \{"filter":"skills", "text":\{"in":\["programming"]}}                                          |
| sources, id                                                                 | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"sources", "id":\{"has\_any":true}}                                                 |
| sources, id                                                                 | in, not\_in, all\_in                                                     | array of IDs (int)                                            | \{"filter":"sources", "id":\{"in":\[1]}}                                                       |
| stages, name                                                                | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"stages", "name":\{"has\_any":true}}                                                |
| stages, name                                                                | in, not\_in                                                              | array of strings                                              | \{"filter":"stages", "name":\{"in":"Phone interview"}}                                         |
| tags, id (UI: Has tag)                                                      | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"tags", "id":\{"has\_any":true}}                                                    |
| tags, id (UI: Has tag)                                                      | in, not\_in, all\_in                                                     | array of IDs (int)                                            | \{"filter":"tags", "id":\{"in":\[1]}}                                                          |
| talent\_pools, id                                                           | has\_any, has\_none, has\_any\_followed, has\_none\_followed             | TRUE                                                          | \{"filter":"talent\_pools", "id":\{"has\_any":true}}                                           |
| talent\_pools, id                                                           | in, not\_in, all\_in                                                     | array of IDs (int)                                            | \{"filter":"talent\_pools", "id":\{"in":\[1]}}                                                 |
| tasks                                                                       | has\_any, has\_none                                                      | TRUE                                                          | \{"filter":"tasks", "has\_any":true}                                                           |

## Additional notes

"all" searches the following fields of candidates:

* candidate name,
* email addresses
* phone numbers
* tags
* sources
* candidate offer assignments - returns candidates with assignments to offers fitting the query
* current stage name
* cover letter
* cv content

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
    "/c/{company_id}/search/new/candidates": {
      "get": {
        "summary": "/search/new/candidates",
        "description": "Calling this endpoint will return a collection of the company's candidates.",
        "operationId": "searchnewcandidates",
        "parameters": [
          {
            "name": "limit",
            "in": "query",
            "description": "Specifies the number of candidates to retrieve. Maximum limit in one call is 10 000 candidates.",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 60
            }
          },
          {
            "name": "page",
            "in": "query",
            "description": "Page number.",
            "schema": {
              "type": "integer",
              "format": "int32",
              "default": 1
            }
          },
          {
            "name": "company_id",
            "in": "path",
            "description": "Company ID. A company subdomain can also be used.",
            "schema": {
              "type": "integer",
              "format": "int32"
            },
            "required": true
          },
          {
            "name": "filters_json",
            "in": "query",
            "description": "Array of filters serialized to a JSON string",
            "schema": {
              "type": "array",
              "items": {
                "type": "string"
              }
            }
          },
          {
            "name": "sort_by",
            "in": "query",
            "description": "Possible values with suffix `_asc` or `_desc`: relevance, created_at, candidate_name, candidate_rating, candidate_positive_ratings, candidate_job_title, candidate_stage_name, gdpr_expires_at, gdpr_uncompleted_change_request_created_at, gdpr_uncompleted_removal_request_created_at,",
            "schema": {
              "type": "string",
              "default": "created_at_desc"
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
                    "value": "{\n    \"aggregations\": null,\n    \"hits\": [\n        {\n            \"rating\": null,\n            \"sources\": [],\n            \"gdpr_uncompleted_removal_request_created_at\": null,\n            \"last_activity_at\": \"2021-10-27T15:21:43Z\",\n            \"deleted_by\": null,\n            \"assigned_admins_ids\": [],\n            \"source\": \"manual\",\n            \"gdpr_expires_at\": \"2022-04-25T15:20:20Z\",\n            \"new\": false,\n            \"deleted_by_name\": null,\n            \"id\": 1711504,\n            \"admin_id\": 21775,\n            \"rating_visible\": true,\n            \"name\": \"Stephanie Wood\",\n            \"photo_thumb_url\": \"https://recruitee.s3.eu-central-1.amazonaws.com/candidates/1711504/thumb_photo_un1dgnoee824.png\",\n            \"phones\": [\n                \"123456789\"\n            ],\n            \"tags\": [],\n            \"unread_notifications\": false,\n            \"created_at\": \"2021-10-27T15:20:20Z\",\n            \"gdpr_status\": \"no_consent\",\n            \"initials\": \"SW\",\n            \"company_id\": 155616,\n            \"has_avatar\": false,\n            \"updated_at\": \"2022-03-25T09:00:33Z\",\n            \"deleted_at\": null,\n            \"emails\": [\n                \"stephanie.wood@email.ghostinspector.com\"\n            ],\n            \"placements\": [\n                {\n                    \"disqualified\": false,\n                    \"disqualified_at\": null,\n                    \"disqualified_by\": null,\n                    \"disqualified_by_name\": null,\n                    \"disqualify_kind\": null,\n                    \"disqualify_reason\": null,\n                    \"eeo_data_status\": null,\n                    \"id\": 2001897,\n                    \"offer\": {\n                        \"id\": 433778,\n                        \"kind\": \"job\",\n                        \"slug\": \"backend-developer\",\n                        \"status\": \"internal\",\n                        \"title\": \"Backend Developer\"\n                    },\n                    \"overdue_at\": \"2021-11-03T15:21:43Z\",\n                    \"overdue_diff\": -13460272,\n                    \"positive_ratings\": null,\n                    \"rating_visible\": true,\n                    \"stage\": {\n                        \"id\": 2216727,\n                        \"name\": \"Phone interview\",\n                        \"time_limit\": 604800\n                    }\n                }\n            ],\n            \"gdpr_uncompleted_change_request_created_at\": null,\n            \"example\": false,\n            \"gdpr_consent_ever_given\": false,\n            \"highlight\": null,\n            \"soft_deleted_at\": null,\n            \"positive_ratings\": null,\n            \"deleted\": false\n        }\n    ],\n    \"total\": 1\n}"
                  },
                  "No results": {
                    "value": "{\n    \"aggregations\": null,\n    \"hits\": [],\n    \"total\": 0\n}"
                  }
                },
                "schema": {
                  "oneOf": [
                    {
                      "type": "object",
                      "properties": {
                        "aggregations": {},
                        "hits": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "rating": {},
                              "sources": {
                                "type": "array"
                              },
                              "gdpr_uncompleted_removal_request_created_at": {},
                              "last_activity_at": {
                                "type": "string",
                                "example": "2021-10-27T15:21:43Z"
                              },
                              "deleted_by": {},
                              "assigned_admins_ids": {
                                "type": "array"
                              },
                              "source": {
                                "type": "string",
                                "example": "manual"
                              },
                              "gdpr_expires_at": {
                                "type": "string",
                                "example": "2022-04-25T15:20:20Z"
                              },
                              "new": {
                                "type": "boolean",
                                "example": false,
                                "default": true
                              },
                              "deleted_by_name": {},
                              "id": {
                                "type": "integer",
                                "example": 1711504,
                                "default": 0
                              },
                              "admin_id": {
                                "type": "integer",
                                "example": 21775,
                                "default": 0
                              },
                              "rating_visible": {
                                "type": "boolean",
                                "example": true,
                                "default": true
                              },
                              "name": {
                                "type": "string",
                                "example": "Stephanie Wood"
                              },
                              "photo_thumb_url": {
                                "type": "string",
                                "example": "https://recruitee.s3.eu-central-1.amazonaws.com/candidates/1711504/thumb_photo_un1dgnoee824.png"
                              },
                              "phones": {
                                "type": "array",
                                "items": {
                                  "type": "string",
                                  "example": "123456789"
                                }
                              },
                              "tags": {
                                "type": "array"
                              },
                              "unread_notifications": {
                                "type": "boolean",
                                "example": false,
                                "default": true
                              },
                              "created_at": {
                                "type": "string",
                                "example": "2021-10-27T15:20:20Z"
                              },
                              "gdpr_status": {
                                "type": "string",
                                "example": "no_consent"
                              },
                              "initials": {
                                "type": "string",
                                "example": "SW"
                              },
                              "company_id": {
                                "type": "integer",
                                "example": 155616,
                                "default": 0
                              },
                              "has_avatar": {
                                "type": "boolean",
                                "example": false,
                                "default": true
                              },
                              "updated_at": {
                                "type": "string",
                                "example": "2022-03-25T09:00:33Z"
                              },
                              "deleted_at": {},
                              "emails": {
                                "type": "array",
                                "items": {
                                  "type": "string",
                                  "example": "stephanie.wood@email.ghostinspector.com"
                                }
                              },
                              "placements": {
                                "type": "array",
                                "items": {
                                  "type": "object",
                                  "properties": {
                                    "disqualified": {
                                      "type": "boolean",
                                      "example": false,
                                      "default": true
                                    },
                                    "disqualified_at": {},
                                    "disqualified_by": {},
                                    "disqualified_by_name": {},
                                    "disqualify_kind": {},
                                    "disqualify_reason": {},
                                    "eeo_data_status": {},
                                    "id": {
                                      "type": "integer",
                                      "example": 2001897,
                                      "default": 0
                                    },
                                    "offer": {
                                      "type": "object",
                                      "properties": {
                                        "id": {
                                          "type": "integer",
                                          "example": 433778,
                                          "default": 0
                                        },
                                        "kind": {
                                          "type": "string",
                                          "example": "job"
                                        },
                                        "slug": {
                                          "type": "string",
                                          "example": "backend-developer"
                                        },
                                        "status": {
                                          "type": "string",
                                          "example": "internal"
                                        },
                                        "title": {
                                          "type": "string",
                                          "example": "Backend Developer"
                                        }
                                      }
                                    },
                                    "overdue_at": {
                                      "type": "string",
                                      "example": "2021-11-03T15:21:43Z"
                                    },
                                    "overdue_diff": {
                                      "type": "integer",
                                      "example": -13460272,
                                      "default": 0
                                    },
                                    "positive_ratings": {},
                                    "rating_visible": {
                                      "type": "boolean",
                                      "example": true,
                                      "default": true
                                    },
                                    "stage": {
                                      "type": "object",
                                      "properties": {
                                        "id": {
                                          "type": "integer",
                                          "example": 2216727,
                                          "default": 0
                                        },
                                        "name": {
                                          "type": "string",
                                          "example": "Phone interview"
                                        },
                                        "time_limit": {
                                          "type": "integer",
                                          "example": 604800,
                                          "default": 0
                                        }
                                      }
                                    }
                                  }
                                }
                              },
                              "gdpr_uncompleted_change_request_created_at": {},
                              "example": {
                                "type": "boolean",
                                "example": false,
                                "default": true
                              },
                              "gdpr_consent_ever_given": {
                                "type": "boolean",
                                "example": false,
                                "default": true
                              },
                              "highlight": {},
                              "soft_deleted_at": {},
                              "positive_ratings": {},
                              "deleted": {
                                "type": "boolean",
                                "example": false,
                                "default": true
                              }
                            }
                          }
                        },
                        "total": {
                          "type": "integer",
                          "example": 1,
                          "default": 0
                        }
                      }
                    },
                    {
                      "title": "No results",
                      "type": "object",
                      "properties": {
                        "aggregations": {},
                        "hits": {
                          "type": "array"
                        },
                        "total": {
                          "type": "integer",
                          "example": 0,
                          "default": 0
                        }
                      }
                    }
                  ]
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
        "deprecated": false,
        "x-readme": {
          "code-samples": [
            {
              "language": "curl",
              "code": "curl -X GET \\\n  'https://api.recruitee.com/c/3096/search/new/candidates?limit=30&page=1&filters_json=[{%22field%22:%22stages%22,%22has_one_of%22:[%22Applied%22]},%20{%22field%22:%22status%22,%22in%22:[%22qualified%22]}]' \\\n  -H 'Authorization: Bearer {{token}}'",
              "name": "cURL"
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