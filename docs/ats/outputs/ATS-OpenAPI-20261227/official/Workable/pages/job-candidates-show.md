---
updatedAt: 2026-05-15T14:42:19.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /candidates/:id

Returns specified candidate. Required scope: `r_candidates`. Accessible with all token types.

## Response

Calling the `candidates/:id` will return the full job JSON object of a specific `candidate`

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
        id
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The candidate identifier
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        name
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The full name of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        firstname
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The first name of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        lastname
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The last name of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        headline
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The headline of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        image_url
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        Public URL of the candidate's avatar. Returned only when the photo was stored with `image_source` set to `candidate` (see [create](https://workable.readme.io/reference/job-candidates-create#how-can-i-post-the-candidates-image-along-with-the-candidate-information) or [update](https://workable.readme.io/reference/update-candidate#how-can-i-update-the-candidates-image-along-with-t) candidate image docs)
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        account/subdomain
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The subdomain of the account
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        account/name
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The name of the account
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        job/shortcode
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The shortcode of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        job/title
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The title of the job
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        stage
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The name of the current stage. See [stages endpoint](https://workable.readme.io/docs/stages)
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        stage_kind
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The kind of the current stage.  See [stages endpoint](https://workable.readme.io/docs/stages)
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        disqualified
      </td>

      <td style={{ textAlign: "left" }}>
        `boolean`
      </td>

      <td style={{ textAlign: "left" }}>
        Indicates if the candidate is disqualified
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        withdrew
      </td>

      <td style={{ textAlign: "left" }}>
        `boolean`
      </td>

      <td style={{ textAlign: "left" }}>
        True if the candidate withdrew and was disqualified
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        disqualified_at
      </td>

      <td style={{ textAlign: "left" }}>
        `timestamp`
      </td>

      <td style={{ textAlign: "left" }}>
        The timestamp the candidate  was disqualified
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        disqualification_reason
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The reason the candidate was disqualified
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        sourced
      </td>

      <td style={{ textAlign: "left" }}>
        `boolean`
      </td>

      <td style={{ textAlign: "left" }}>
        Indicates if the candidate is sourced `true` or applied `false`
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        profile_url
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        Url to the candidate's profile
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        address
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The address of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        phone
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The phone number of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        email
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The email address of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        outbound_mailbox
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        Mailbox that can be used to communicate with the candidate and inform the recruitment team of the job as well
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        domain
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The domain of the referrer site that linked to the job page or the job board the job advertised
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        uploader_id
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The id of the member uploaded the candidate.
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        created_at
      </td>

      <td style={{ textAlign: "left" }}>
        `timestamp`
      </td>

      <td style={{ textAlign: "left" }}>
        The timestamp the candidate  created
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        updated_at
      </td>

      <td style={{ textAlign: "left" }}>
        `timestamp`
      </td>

      <td style={{ textAlign: "left" }}>
        The timestamp the candidate  last updated
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        cover_letter
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The cover letter provided when candidate applied
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        summary
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The summary of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        education_entries
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        A collection with education entries
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        education_entries/degree
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The graduation degree
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        education_entries/school
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The name of the school graduated
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        education_entries/field_of_study
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The field of study
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        education_entries/start_date
      </td>

      <td style={{ textAlign: "left" }}>
        `date`
      </td>

      <td style={{ textAlign: "left" }}>
        The date started
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        education_entries/end_date
      </td>

      <td style={{ textAlign: "left" }}>
        `date`
      </td>

      <td style={{ textAlign: "left" }}>
        The date ended
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        A collection with working experience entries
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries/title
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The title of the experience entry
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries/summary
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The summary of the experience entry
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries/start_date
      </td>

      <td style={{ textAlign: "left" }}>
        `date`
      </td>

      <td style={{ textAlign: "left" }}>
        The date started
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries/end_date
      </td>

      <td style={{ textAlign: "left" }}>
        `date`
      </td>

      <td style={{ textAlign: "left" }}>
        The date ended
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries/company
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The company name
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries/industry
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The industry of the company
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        experience_entries/current
      </td>

      <td style={{ textAlign: "left" }}>
        `boolean`
      </td>

      <td style={{ textAlign: "left" }}>
        Indicates if currently works there
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        skills
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        A collection with skill names
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        answers
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        A collection with the answers provided
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        resume_url
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        Url to the candidate resume
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        resume_metadata
      </td>

      <td style={{ textAlign: "left" }}>
        `object`
      </td>

      <td style={{ textAlign: "left" }}>
        Information extracted from candidate’s resume. It includes  
        `filename`, `filetype`, `created_at`, `updated_at`
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        social_profiles
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        A collection with social profiles of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        social_profiles/type
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The slug name of the social profile. It can be one of the following types: `academiaedu`, `angellist`, `behance`, `bitbucket`, `blogger`, `crunchbase`, `dandyid`, `delicious`, `deviantart`, `digg`, `doyoubuzz`, `dribble`, `dribbble`, `econsultancy`, `facebook`, `flavorsme`, `flickr`, `fullcontact`, `getglue`, `gist`, `github`, `goodreads`, `googleplus`, `gravatar`, `hackernews`, `hiim`, `klout`, `lanyrd`, `linkedin`, `myspace`, `ohloh`, `orkut`, `pinterest`, `quora`, `reddit`, `scribd`, `skype`, `slideshare`, `stackexchange`, `stackoverflow`, `tumblr`, `twitter`, `typepad`, `vk`, `wordpress`, `xing`
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        social_profiles/name
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The full name of the social profile
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        social_profiles/url
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        Url to the candidate's social profile page
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        tags
      </td>

      <td style={{ textAlign: "left" }}>
        `array`
      </td>

      <td style={{ textAlign: "left" }}>
        A collection with tags
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        hired_at
      </td>

      <td style={{ textAlign: "left" }}>
        `date`
      </td>

      <td style={{ textAlign: "left" }}>
        The date the candidate was moved to the hired stage
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location
      </td>

      <td style={{ textAlign: "left" }}>
        `object`
      </td>

      <td style={{ textAlign: "left" }}>
        The location of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/location_str
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The string representation of the location
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/country
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The country full name
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/country_code
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The 2-letter ISO code of the country
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/region
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The region of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/region_code
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The code of the region of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/city
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The city of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        location/zip_code
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The ZIP code of the candidate
      </td>
    </tr>

    <tr>
      <td style={{ textAlign: "left" }}>
        originating_candidate_id
      </td>

      <td style={{ textAlign: "left" }}>
        `string`
      </td>

      <td style={{ textAlign: "left" }}>
        The ID this candidate originated from (has a value in case of candidate copy / move)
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
    "/candidates/{id}": {
      "get": {
        "summary": "/candidates/:id",
        "description": "Returns specified candidate. Required scope: `r_candidates`. Accessible with all token types.",
        "operationId": "job-candidates-show",
        "parameters": [
          {
            "name": "id",
            "in": "path",
            "description": "The candidates's id",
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
                    "value": "{\n  \"candidate\": {\n    \"id\": \"108d1748\",\n    \"name\": \"Cindy Sawyers\",\n    \"firstname\": \"Cindy\",\n    \"lastname\": \"Sawyers\",\n    \"headline\": \"Operations Manager\",\n    \"image_url\": null,\n    \"account\": {\n      \"subdomain\": \"groove-tech\",\n      \"name\": \"Groove Tech\"\n    },\n    \"job\": {\n      \"shortcode\": \"GROOV005\",\n      \"title\": \"Office Manager\"\n    },\n    \"stage\": \"Applied\",\n    \"disqualified\": false,\n    \"disqualified_at\": null,\n    \"disqualification_reason\": null,\n    \"sourced\": false,\n    \"profile_url\": \"https://groove-tech.workable.com/backend/jobs/376844767/candidates/277680758\",\n    \"address\": \"332 Clemmie Roads, Colorado, USA\",\n    \"phone\": \"(785)991-6256\",\n    \"email\": \"cindy_sawyers@gmail.com\",\n    \"outbound_mailbox\": \"azjp_gws@outbound.workable.mailgun.org\",\n    \"domain\": \"twitter.com\",\n    \"uploader_id\": null,\n    \"created_at\": \"2015-07-01T00:00:00Z\",\n    \"updated_at\": \"2015-07-06T12:16:51Z\",\n    \"cover_letter\": null,\n    \"summary\": \"A focussed, results-driven team player with many year experience in the field. Working my way up to management level, I have experience of every aspect of this role. I understand the challenges it brings, and have a proven track record of providing solutions.\",\n    \"education_entries\": [\n      {\n        \"id\": \"3fcbeee1\",\n        \"degree\": \"B.A. Business Studies\",\n        \"school\": \"University of Chicago\",\n        \"field_of_study\": null,\n        \"start_date\": \"2001-01-01\",\n        \"end_date\": \"2005-01-01\"\n      },\n      {\n        \"id\": \"3fcbeee2\",\n        \"degree\": \"Diploma\",\n        \"school\": \"Juliet Hargreaves High School\",\n        \"field_of_study\": null,\n        \"start_date\": \"1997-01-01\",\n        \"end_date\": \"2001-01-01\"\n      }\n    ],\n    \"experience_entries\": [\n      {\n        \"id\": \"3fdbfd0e\",\n        \"title\": \"Executive Assistant\",\n        \"summary\": \"<ul><li>Dealt with contacts and correspondence.</li><li>Managed suppliers, contractors and office systems.</li><li>Maintained handbooks, policies and practices, ensuring they were understood and adhered to by all staff.</li><li>Coordinated and project managed the office relocation and renovation.</li></ul>\",\n        \"start_date\": \"2013-01-01\",\n        \"end_date\": null,\n        \"company\": \"Overflow Furnishings\",\n        \"industry\": null,\n        \"current\": true\n      },\n      {\n        \"id\": \"3fdbfd0f\",\n        \"title\": \"Resources Manager\",\n        \"summary\": \"<ul><li>Coordinated agendas and papers, minute taking and maintaining records for the management committee.</li><li>Managed vendor/supplier relationships.</li><li>Responsible for overall management of the office, including budgets and building and facilities management.</li><li>Ensured compliance with health and safety and other workplace legislation, including regular risk assessments.</li></ul>\",\n        \"start_date\": \"2009-01-01\",\n        \"end_date\": \"2013-01-01\",\n        \"company\": \"Kidlaw Supplies\",\n        \"industry\": null,\n        \"current\": false\n      },\n      {\n        \"id\": \"3fdbfd10\",\n        \"title\": \"Administrative Officer\",\n        \"summary\": \"<ul><li>Managed the implementation and development of an effective recruitment program.</li><li>Organised Fire and First Aid training.</li><li>Developed induction and handover processes for staff, interns, trustees and volunteers.</li><li>Planned and managed the CEO\\\\\\\\’s diary of internal and external meetings.</li></ul>\",\n        \"start_date\": \"2005-01-01\",\n        \"end_date\": \"2009-01-01\",\n        \"company\": \"Spakes IT Services\",\n        \"industry\": null,\n        \"current\": false\n      }\n    ],\n    \"skills\": [\n      {\n        \"name\": \"Administration\"\n      },\n      {\n        \"name\": \"Organization\"\n      },\n      {\n        \"name\": \"Budgeting\"\n      },\n      {\n        \"name\": \"Project Management\"\n      },\n      {\n        \"name\": \"MS Office\"\n      },\n      {\n        \"name\": \"Event Management\"\n      }\n    ],\n    \"answers\": [],\n    \"resume_url\": null,\n    \"social_profiles\": [\n      {\n        \"type\": \"twitter\",\n        \"name\": \"Twitter\",\n        \"username\": \"cindy_sawyers\",\n        \"url\": \"http://www.twitter.com/cindy_sawyers\"\n      },\n      {\n        \"type\": \"linkedin\",\n        \"name\": \"LinkedIn\",\n        \"url\": \"http://www.linkedin.com/in/cindy_sawyers\"\n      },\n      {\n        \"type\": \"googleplus\",\n        \"url\": \"https://plus.google.com/1849771376195546\"\n      }\n    ],\n    \"tags\": [],\n    \"location\": {\n      \"location_str\": \"Los Angeles, California\",\n      \"country\": \"USA\",\n      \"country_code\": \"US\",\n      \"region\": \"California\",\n      \"region_code\": \"CA\",\n      \"city\": \"Los Angeles\",\n      \"zip_code\": \"90001\"\n    },\n    \"originating_candidate_id\": \"4dbadd20\"\n  }\n}"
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
                          "type": "array"
                        },
                        "resume_url": {},
                        "resume_metadata": {
                          "type": "object",
                          "properties": {
                            "filename": {
                              "type": "string"
                            },
                            "filetype": {
                              "type": "string"
                            },
                            "created_at": {
                              "type": "string",
                              "format": "date-time"
                            },
                            "updated_at": {
                              "type": "string",
                              "format": "date-time"
                            }
                          }
                        },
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
                        },
                        "location": {
                          "type": "object",
                          "properties": {
                            "location_str": {
                              "type": "string",
                              "example": "Los Angeles, California"
                            },
                            "country": {
                              "type": "string",
                              "example": "USA"
                            },
                            "country_code": {
                              "type": "string",
                              "example": "US"
                            },
                            "region": {
                              "type": "string",
                              "example": "California"
                            },
                            "region_code": {
                              "type": "string",
                              "example": "CA"
                            },
                            "city": {
                              "type": "string",
                              "example": "Los Angeles"
                            },
                            "zip_code": {
                              "type": "string",
                              "example": "90001"
                            }
                          }
                        },
                        "originating_candidate_id": {
                          "type": "string",
                          "example": "4dbadd20"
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
              "text/plain": {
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