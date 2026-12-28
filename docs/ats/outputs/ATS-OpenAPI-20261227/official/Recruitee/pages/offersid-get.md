---
updatedAt: 2025-06-09T23:12:24.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# /offers/:id

Show company offer (job or talent pool) with provided ID.

## Selected offer fields in response

| Field name              | Description                                                                      |
| :---------------------- | :------------------------------------------------------------------------------- |
| **position**            | Position of the offer in the web app.                                            |
| **status**              | Status of the job. Possible values: draft, internal, published, closed, archived |
| **followed**            | True if token owner follows the offer                                            |
| **title**               | Offer title                                                                      |
| **slug**                | Parameterized title of the offer, used in offer URLs                             |
| **kind**                | Type of the offer. Can be `job` or `talent_pool`                                 |
| **hiring\_manager\_id** | ID of the offer's Hiring manager                                                 |
| **recruiter\_id**       | ID of the offer's Recruiter                                                      |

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
    "/c/{company_id}/offers/{id}": {
      "get": {
        "summary": "/offers/:id",
        "description": "Show company offer (job or talent pool) with provided ID.",
        "operationId": "offersid-get",
        "parameters": [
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
            "name": "id",
            "in": "path",
            "description": "ID of an offer",
            "schema": {
              "type": "string"
            },
            "required": true
          }
        ],
        "responses": {
          "200": {
            "description": "200",
            "content": {
              "application/json": {
                "examples": {
                  "OK": {
                    "value": "{\n  \"offer\": {\n    \"education\": \"master_degree\",\n    \"pipeline\": false,\n    \"state_code\": \"WP\",\n    \"email_confirmation\": false,\n    \"url\": \"http://{company_subdomain}.recruitee.internal:3003/o/best-offer545\",\n    \"default_translations\": {\n      \"email_confirmation_body\": \"<p>Body</p>\",\n      \"email_confirmation_subject\": \"subject\",\n      \"title\": \"EN title\"\n    },\n    \"category\": \"information_technology\",\n    \"published_at\": null,\n    \"hiring_manager_id\": null,\n    \"candidates_count\": 0,\n    \"status\": \"draft\",\n    \"country_code\": \"PL\",\n    \"shared_openings_count\": null,\n    \"disqualified_candidates_count\": 0,\n    \"min_hours\": 10,\n    \"qualified_candidates_count\": 0,\n    \"pipeline_template_id\": 2438,\n    \"slug\": \"best-offer545\",\n    \"employment_type\": \"fulltime\",\n    \"city\": \"Poznań\",\n    \"sharing_description\": null,\n    \"issues\": {\n      \"is_required_data_missing\": true,\n      \"is_requisition_missing\": true\n    },\n    \"id\": 945,\n    \"lang_code\": \"de\",\n    \"visibility_options\": [\n      \"linkedin\",\n      \"indeed\",\n      \"xing\",\n      \"social_share\",\n      \"job_location\"\n    ],\n    \"auto_reply_template_id\": 6,\n    \"enabled_for_referrals\": false,\n    \"fieldset_id\": null,\n    \"followed\": false,\n    \"primary_lang_code\": \"en\",\n    \"adminapp_url\": \"http://app.recruitee.internal:3003/#/offers/best-offer545\",\n    \"salary\": {\n      \"currency\": null,\n      \"max\": null,\n      \"min\": null,\n      \"period\": null\n    },\n    \"description\": \"DE description\",\n    \"closed_at\": null,\n    \"location\": \"Poznań, Poland\",\n    \"pipeline_template\": {\n      \"category\": \"SAMPLE CATEGORY\",\n      \"custom\": false,\n      \"default\": false,\n      \"id\": 2438,\n      \"position\": 978,\n      \"requires_adjustment\": false,\n      \"stages\": [\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19481,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"referred\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"applicants\",\n          \"id\": 19792,\n          \"locked\": true,\n          \"name\": \"Referred\",\n          \"placements_count\": 0,\n          \"position\": -3,\n          \"time_limit\": null\n        },\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19482,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"sourced\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"applicants\",\n          \"id\": 19793,\n          \"locked\": true,\n          \"name\": \"Sourced\",\n          \"placements_count\": 0,\n          \"position\": -2,\n          \"time_limit\": null\n        },\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19483,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"apply\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"applicants\",\n          \"id\": 19794,\n          \"locked\": true,\n          \"name\": \"Applied\",\n          \"placements_count\": 0,\n          \"position\": -1,\n          \"time_limit\": null\n        },\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19484,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"phone_screen\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"active\",\n          \"id\": 19795,\n          \"locked\": false,\n          \"name\": \"Phone interview\",\n          \"placements_count\": 0,\n          \"position\": 1,\n          \"time_limit\": null\n        },\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19485,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"interview\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"active\",\n          \"id\": 19796,\n          \"locked\": false,\n          \"name\": \"On-site interview\",\n          \"placements_count\": 0,\n          \"position\": 2,\n          \"time_limit\": null\n        },\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19486,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"evaluation\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"active\",\n          \"id\": 19797,\n          \"locked\": false,\n          \"name\": \"Evaluation\",\n          \"placements_count\": 0,\n          \"position\": 3,\n          \"time_limit\": null\n        },\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19487,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"offer\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"active\",\n          \"id\": 19798,\n          \"locked\": false,\n          \"name\": \"Offer\",\n          \"placements_count\": 0,\n          \"position\": 4,\n          \"time_limit\": null\n        },\n        {\n          \"action_templates\": [\n            {\n              \"data\": {\n                \"tags\": [\n                  \"one\",\n                  \"two\"\n                ]\n              },\n              \"id\": 19488,\n              \"kind\": \"add_tags\",\n              \"references\": []\n            }\n          ],\n          \"category\": \"hire\",\n          \"fair_evaluations_enabled\": false,\n          \"group\": \"hires\",\n          \"id\": 19799,\n          \"locked\": false,\n          \"name\": \"Hired\",\n          \"placements_count\": 0,\n          \"position\": 5,\n          \"time_limit\": null\n        }\n      ],\n      \"title\": \"Pipeline Template\"\n    },\n    \"experience\": \"senior_manager\",\n    \"has_additional_info\": true,\n    \"admins\": [],\n    \"cover_image_url\": null,\n    \"hired_candidates_without_openings_count\": null,\n    \"options_photo\": \"optional\",\n    \"kind\": \"job\",\n    \"department_id\": null,\n    \"has_active_campaign\": false,\n    \"fieldset\": null,\n    \"email_confirmation_body\": \"<p>Body</p>\",\n    \"number_of_openings\": null,\n    \"state_name\": null,\n    \"title\": \"DE title\",\n    \"fields\": [],\n    \"mailbox_email\": \"job.guid545@company1989.test.recruitee.com\",\n    \"street\": null,\n    \"position\": 546,\n    \"eeo_settings\": null,\n    \"hired_candidates_count\": 0,\n    \"recruiter_id\": null,\n    \"open_question_template_id\": null,\n    \"attachments_count\": 0,\n    \"created_at\": \"2024-02-16T15:03:42.049831Z\",\n    \"notes_count\": 0,\n    \"offer_tags\": [],\n    \"department\": null,\n    \"postal_code\": \"60-00545\",\n    \"updated_at\": \"2024-02-16T15:03:42.049831Z\",\n    \"example\": false,\n    \"job_scheduler\": null,\n    \"careers_url\": \"http://company1989.recruitee.internal:3003/o/best-offer545\",\n    \"max_hours\": 40,\n    \"email_confirmation_subject\": \"subject\",\n    \"sharing_title\": null,\n    \"guid\": \"guid545\",\n    \"remote\": false,\n    \"requirements\": \"DE requirements\",\n    \"options_phone\": \"required\",\n    \"sharing_image_url\": <url to the image from the Social sharing section>,\n    \"options_cv\": \"required\",\n    \"followers\": [],\n    \"options_cover_letter\": \"optional\"\n  }\n}"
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
                    "value": "{\n    \"error\": \"Resource access requires authentication!\"\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "string",
                      "example": "Resource access requires authentication!"
                    }
                  }
                }
              }
            }
          },
          "404": {
            "description": "404",
            "content": {
              "text/plain": {
                "examples": {
                  "Result": {
                    "value": "{\n    \"error\": [\n        \"Page not found\"\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "array",
                      "items": {
                        "type": "string",
                        "example": "Page not found"
                      }
                    }
                  }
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
              "code": "curl -X GET ' https://api.recruitee.com/c/{company_id}/offers/{id}' \\\n  -H 'Authorization: Bearer {token}'"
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