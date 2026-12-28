---
updatedAt: 2025-06-09T23:11:47.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# /candidates

Manually add candidate to your account. Watch out when testing the endpoint here! It will create a candidate in your company!

This endpoint allows you to create a candidate in your account in the same way as if you were adding them **manually**. It means that the candidate will **not receive** the auto-confirmation email, and the header in their candidate profile will say that they were *manually added* by the user whose API token was used as a header in the call. The same information can be provided in the API call's body that is visible on the screenshot taken in-app:

![](https://files.readme.io/66ecb90-image.png)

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
    "/c/{company_id}/candidates": {
      "post": {
        "summary": "/candidates",
        "description": "Manually add candidate to your account. Watch out when testing the endpoint here! It will create a candidate in your company!",
        "operationId": "candidates-post",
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
            "name": "Content-Type",
            "in": "header",
            "schema": {
              "type": "string",
              "default": "application/json"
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
                    "properties": {
                      "name": {
                        "type": "string",
                        "description": "Candidate name"
                      },
                      "remote_cv_url": {
                        "type": "string",
                        "description": "Link to file saved on some external website. You can use candidate[cv] instead if you want to upload a file - see examples."
                      },
                      "emails": {
                        "type": "array",
                        "description": "Array of emails",
                        "items": {
                          "type": "string"
                        }
                      },
                      "phones": {
                        "type": "array",
                        "description": "Array of phone numbers",
                        "items": {
                          "type": "string"
                        }
                      },
                      "social_links": {
                        "type": "array",
                        "description": "Array of social links",
                        "items": {
                          "type": "string"
                        }
                      },
                      "links": {
                        "type": "array",
                        "description": "Array of links",
                        "items": {
                          "type": "string"
                        }
                      },
                      "cover_letter": {
                        "type": "string",
                        "description": "Candidate's cover letter"
                      },
                      "sources": {
                        "type": "array",
                        "description": "Array of source tags",
                        "items": {
                          "type": "string"
                        }
                      }
                    },
                    "required": [
                      "name"
                    ],
                    "type": "object"
                  },
                  "offers": {
                    "type": "array",
                    "description": "Offers to which the candidate will be assigned with default stage. You can also pass one ID as `offer_id`",
                    "items": {
                      "type": "integer",
                      "format": "int32"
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
                    "value": "{\n    \"candidate\": {\n        \"last_activity_at\": \"2021-08-19T10:21:09.046935Z\",\n        \"admin_id\": 135145,\n        \"my_last_rating\": null,\n        \"name\": \"John Smith\",\n        \"followed\": false,\n        \"referrer\": null,\n        \"gdpr_status\": \"no_consent\",\n        \"online_data\": null,\n        \"notes_count\": 0,\n        \"last_message_at\": null,\n        \"grouped_open_question_answers\": [],\n        \"gdpr_expires_at\": null,\n        \"photo_thumb_url\": \"https://recruitee-main.s3.eu-central-1.amazonaws.com/candidates/27746490/thumb_photo_vut6khmgetva.png\",\n        \"pending_result_request\": false,\n        \"open_question_answers\": [],\n        \"unread_notifications\": false,\n        \"updated_at\": \"2021-08-19T10:21:07.114867Z\",\n        \"duplicates\": [\n            27721862\n        ],\n        \"gdpr_consent_request_sent_at\": null,\n        \"my_pending_result_request\": false,\n        \"tags\": [],\n        \"id\": 27746490,\n        \"fields\": [\n            {\n                \"fixed\": true,\n                \"id\": null,\n                \"kind\": \"language_skill\",\n                \"options\": {\n                    \"levels\": [\n                        \"none\",\n                        \"basic\",\n                        \"intermediate\",\n                        \"advanced\",\n                        \"near_native\",\n                        \"native\"\n                    ]\n                },\n                \"origin\": \"manual\",\n                \"values\": [],\n                \"visibility\": {\n                    \"admin_ids\": [],\n                    \"level\": \"public\",\n                    \"role_ids\": []\n                },\n                \"visible\": true\n            },\n            {\n                \"fixed\": true,\n                \"id\": null,\n                \"kind\": \"skills\",\n                \"origin\": \"manual\",\n                \"values\": [],\n                \"visibility\": {\n                    \"admin_ids\": [],\n                    \"level\": \"public\",\n                    \"role_ids\": []\n                },\n                \"visible\": true\n            },\n            {\n                \"fixed\": true,\n                \"id\": null,\n                \"kind\": \"address\",\n                \"origin\": \"manual\",\n                \"values\": [],\n                \"visibility\": {\n                    \"admin_ids\": [],\n                    \"level\": \"public\",\n                    \"role_ids\": []\n                },\n                \"visible\": true\n            },\n            {\n                \"fixed\": true,\n                \"id\": null,\n                \"kind\": \"education\",\n                \"origin\": \"manual\",\n                \"values\": [],\n                \"visibility\": {\n                    \"admin_ids\": [],\n                    \"level\": \"public\",\n                    \"role_ids\": []\n                },\n                \"visible\": true\n            },\n            {\n                \"fixed\": true,\n                \"id\": null,\n                \"kind\": \"experience\",\n                \"origin\": \"manual\",\n                \"values\": [],\n                \"visibility\": {\n                    \"admin_ids\": [],\n                    \"level\": \"public\",\n                    \"role_ids\": []\n                },\n                \"visible\": true\n            }\n        ],\n        \"admin_ids\": [],\n        \"cv_original_url\": null,\n        \"cv_processing_status\": \"ok\",\n        \"referral_referrers_ids\": [],\n        \"cover_letter\": \"Example cover letter\",\n        \"positive_ratings\": null,\n        \"attachments_count\": 0,\n        \"photo_url\": \"https://recruitee-main.s3.eu-central-1.amazonaws.com/candidates/27746490/normal_photo_vut6khmgetva.png\",\n        \"gdpr_consent_request_type\": null,\n        \"sources\": [],\n        \"sourcing_data\": null,\n        \"adminapp_url\": \"https://app.recruitee.com/#/dashboard/overview?candidate=27746490&company=49498\",\n        \"cv_url\": null,\n        \"emails\": [\n            \"john@example.com\"\n        ],\n        \"upcoming_event\": false,\n        \"gdpr_consent_ever_given\": false,\n        \"placements\": [\n            {\n                \"candidate_id\": 27746490,\n                \"created_at\": \"2021-08-19T10:21:08.958698Z\",\n                \"id\": 28978242,\n                \"language\": null,\n                \"offer_id\": 487967,\n                \"overdue_at\": null,\n                \"overdue_diff\": null,\n                \"position\": 7,\n                \"stage_id\": 4405724,\n                \"updated_at\": \"2021-08-19T10:21:08.958698Z\"\n            }\n        ],\n        \"example\": false,\n        \"gdpr_consent_request_completed_at\": null,\n        \"ratings\": {},\n        \"gdpr_scheduled_to_delete_at\": null,\n        \"in_active_share\": false,\n        \"links\": [\n            \"https://www.example.com/\"\n        ],\n        \"source\": \"manual\",\n        \"social_links\": [\n            \"https://www.facebook.com/johnexamplecom/\"\n        ],\n        \"custom_fields\": [],\n        \"tasks_count\": 0,\n        \"pending_request_link\": false,\n        \"my_upcoming_event\": false,\n        \"phones\": [\n            \"123123123\"\n        ],\n        \"ratings_count\": 0,\n        \"rating\": 0.0,\n        \"created_at\": \"2021-08-19T10:21:07.114867Z\",\n        \"mailbox_messages_count\": 0,\n        \"viewed\": false,\n        \"sourcing_origin\": null\n    },\n    \"references\": [\n        {\n            \"id\": 487967,\n            \"kind\": \"job\",\n            \"lang_code\": \"en\",\n            \"location\": \"Berlin, Germany\",\n            \"position\": 21,\n            \"slug\": \"test-offer\",\n            \"status\": \"published\",\n            \"title\": \"Test offer\",\n            \"type\": \"Offer\"\n        },\n        {\n            \"action_templates\": [],\n            \"category\": \"apply\",\n            \"created_at\": \"2020-06-04T08:13:47.399484Z\",\n            \"id\": 4405724,\n            \"locked\": true,\n            \"name\": \"Applied\",\n            \"placements_count\": null,\n            \"position\": -1,\n            \"time_limit\": null,\n            \"type\": \"Stage\",\n            \"updated_at\": \"2021-08-19T10:20:59.246793Z\"\n        },\n        {\n            \"email\": \"marceline@example.com\",\n            \"first_name\": \"Marceline\",\n            \"id\": 135145,\n            \"last_name\": \"Example\",\n            \"offer_ids\": null,\n            \"photo_normal_url\": \"https://recruitee-main.s3.eu-central-1.amazonaws.com/admins/135145/normal_avatar_f18wn17pty9s.png\",\n            \"photo_thumb_url\": \"https://recruitee-main.s3.eu-central-1.amazonaws.com/admins/135145/thumb_avatar_f18wn17pty9s.png\",\n            \"time_format24\": true,\n            \"timezone\": \"Europe/Warsaw\",\n            \"type\": \"Admin\",\n            \"view_all_jobs\": false\n        }\n    ]\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "candidate": {
                      "type": "object",
                      "properties": {
                        "last_activity_at": {
                          "type": "string",
                          "example": "2021-08-19T10:21:09.046935Z"
                        },
                        "admin_id": {
                          "type": "integer",
                          "example": 135145,
                          "default": 0
                        },
                        "my_last_rating": {},
                        "name": {
                          "type": "string",
                          "example": "John Smith"
                        },
                        "followed": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "referrer": {},
                        "gdpr_status": {
                          "type": "string",
                          "example": "no_consent"
                        },
                        "online_data": {},
                        "notes_count": {
                          "type": "integer",
                          "example": 0,
                          "default": 0
                        },
                        "last_message_at": {},
                        "grouped_open_question_answers": {
                          "type": "array"
                        },
                        "gdpr_expires_at": {},
                        "photo_thumb_url": {
                          "type": "string",
                          "example": "https://recruitee-main.s3.eu-central-1.amazonaws.com/candidates/27746490/thumb_photo_vut6khmgetva.png"
                        },
                        "pending_result_request": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "open_question_answers": {
                          "type": "array"
                        },
                        "unread_notifications": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "updated_at": {
                          "type": "string",
                          "example": "2021-08-19T10:21:07.114867Z"
                        },
                        "duplicates": {
                          "type": "array",
                          "items": {
                            "type": "integer",
                            "example": 27721862,
                            "default": 0
                          }
                        },
                        "gdpr_consent_request_sent_at": {},
                        "my_pending_result_request": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "tags": {
                          "type": "array"
                        },
                        "id": {
                          "type": "integer",
                          "example": 27746490,
                          "default": 0
                        },
                        "fields": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "fixed": {
                                "type": "boolean",
                                "example": true,
                                "default": true
                              },
                              "id": {},
                              "kind": {
                                "type": "string",
                                "example": "language_skill"
                              },
                              "options": {
                                "type": "object",
                                "properties": {
                                  "levels": {
                                    "type": "array",
                                    "items": {
                                      "type": "string",
                                      "example": "none"
                                    }
                                  }
                                }
                              },
                              "origin": {
                                "type": "string",
                                "example": "manual"
                              },
                              "values": {
                                "type": "array"
                              },
                              "visibility": {
                                "type": "object",
                                "properties": {
                                  "admin_ids": {
                                    "type": "array"
                                  },
                                  "level": {
                                    "type": "string",
                                    "example": "public"
                                  },
                                  "role_ids": {
                                    "type": "array"
                                  }
                                }
                              },
                              "visible": {
                                "type": "boolean",
                                "example": true,
                                "default": true
                              }
                            }
                          }
                        },
                        "admin_ids": {
                          "type": "array"
                        },
                        "cv_original_url": {},
                        "cv_processing_status": {
                          "type": "string",
                          "example": "ok"
                        },
                        "referral_referrers_ids": {
                          "type": "array"
                        },
                        "cover_letter": {
                          "type": "string",
                          "example": "Example cover letter"
                        },
                        "positive_ratings": {},
                        "attachments_count": {
                          "type": "integer",
                          "example": 0,
                          "default": 0
                        },
                        "photo_url": {
                          "type": "string",
                          "example": "https://recruitee-main.s3.eu-central-1.amazonaws.com/candidates/27746490/normal_photo_vut6khmgetva.png"
                        },
                        "gdpr_consent_request_type": {},
                        "sources": {
                          "type": "array"
                        },
                        "sourcing_data": {},
                        "adminapp_url": {
                          "type": "string",
                          "example": "https://app.recruitee.com/#/dashboard/overview?candidate=27746490&company=49498"
                        },
                        "cv_url": {},
                        "emails": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "john@example.com"
                          }
                        },
                        "upcoming_event": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "gdpr_consent_ever_given": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "placements": {
                          "type": "array",
                          "items": {
                            "type": "object",
                            "properties": {
                              "candidate_id": {
                                "type": "integer",
                                "example": 27746490,
                                "default": 0
                              },
                              "created_at": {
                                "type": "string",
                                "example": "2021-08-19T10:21:08.958698Z"
                              },
                              "id": {
                                "type": "integer",
                                "example": 28978242,
                                "default": 0
                              },
                              "language": {},
                              "offer_id": {
                                "type": "integer",
                                "example": 487967,
                                "default": 0
                              },
                              "overdue_at": {},
                              "overdue_diff": {},
                              "position": {
                                "type": "integer",
                                "example": 7,
                                "default": 0
                              },
                              "stage_id": {
                                "type": "integer",
                                "example": 4405724,
                                "default": 0
                              },
                              "updated_at": {
                                "type": "string",
                                "example": "2021-08-19T10:21:08.958698Z"
                              }
                            }
                          }
                        },
                        "example": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "gdpr_consent_request_completed_at": {},
                        "ratings": {
                          "type": "object",
                          "properties": {}
                        },
                        "gdpr_scheduled_to_delete_at": {},
                        "in_active_share": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "links": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "https://www.example.com/"
                          }
                        },
                        "source": {
                          "type": "string",
                          "example": "manual"
                        },
                        "social_links": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "https://www.facebook.com/johnexamplecom/"
                          }
                        },
                        "custom_fields": {
                          "type": "array"
                        },
                        "tasks_count": {
                          "type": "integer",
                          "example": 0,
                          "default": 0
                        },
                        "pending_request_link": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "my_upcoming_event": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "phones": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "123123123"
                          }
                        },
                        "ratings_count": {
                          "type": "integer",
                          "example": 0,
                          "default": 0
                        },
                        "rating": {
                          "type": "integer",
                          "example": 0,
                          "default": 0
                        },
                        "created_at": {
                          "type": "string",
                          "example": "2021-08-19T10:21:07.114867Z"
                        },
                        "mailbox_messages_count": {
                          "type": "integer",
                          "example": 0,
                          "default": 0
                        },
                        "viewed": {
                          "type": "boolean",
                          "example": false,
                          "default": true
                        },
                        "sourcing_origin": {}
                      }
                    },
                    "references": {
                      "type": "array",
                      "items": {
                        "type": "object",
                        "properties": {
                          "id": {
                            "type": "integer",
                            "example": 487967,
                            "default": 0
                          },
                          "kind": {
                            "type": "string",
                            "example": "job"
                          },
                          "lang_code": {
                            "type": "string",
                            "example": "en"
                          },
                          "location": {
                            "type": "string",
                            "example": "Berlin, Germany"
                          },
                          "position": {
                            "type": "integer",
                            "example": 21,
                            "default": 0
                          },
                          "slug": {
                            "type": "string",
                            "example": "test-offer"
                          },
                          "status": {
                            "type": "string",
                            "example": "published"
                          },
                          "title": {
                            "type": "string",
                            "example": "Test offer"
                          },
                          "type": {
                            "type": "string",
                            "example": "Offer"
                          }
                        }
                      }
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
                    "value": "{\n    \"error\": [\n        \"Name can't be blank\"\n    ],\n    \"error_fields\": {\n        \"name\": [\n            \"can't be blank\"\n        ]\n    }\n}"
                  }
                },
                "schema": {
                  "type": "object",
                  "properties": {
                    "error": {
                      "type": "array",
                      "items": {
                        "type": "string",
                        "example": "Name can't be blank"
                      }
                    },
                    "error_fields": {
                      "type": "object",
                      "properties": {
                        "name": {
                          "type": "array",
                          "items": {
                            "type": "string",
                            "example": "can't be blank"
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
        "deprecated": false,
        "x-readme": {
          "code-samples": [
            {
              "language": "curl",
              "code": "curl -X POST 'https://api.recruitee.com/c/{company_id}/candidates' \\\n-H 'Authorization: Bearer {token}' \\\n-H 'Content-Type: application/json' \\\n-d '{\n  \"candidate\": {\n    \"name\": \"John Smith\",\n    \"emails\": [\"john@example.com\"],\n    \"phones\": [\"123123123\"],\n    \"social_links\": [\"https://www.facebook.com/johnexamplecom/\"],\n    \"links\": [\"https://www.example.com/\"],\n    \"cover_letter\": \"Example cover letter\"\n  },\n  \"offer_id\": \"487967\"\n}'"
            },
            {
              "language": "curl",
              "code": "curl -X POST 'https://api.recruitee.com/c/{company_id}/candidates' \\\n  -H 'Authorization: Bearer {token}' \\\n  -H 'content-type: multipart/form-data;' \\\n  -F 'candidate[name]=John Doe' \\\n  -F 'candidate[phones][]=123123123' \\\n  -F 'candidate[emails][]=doe@example.com' \\\n  -F 'candidate[cv]=@path/to/file.pdf'",
              "name": "With CV upload"
            },
            {
              "language": "curl",
              "code": "curl -X POST 'https://api.recruitee.com/c/{company_id}/candidates' \\\n  -H 'Authorization: Bearer {token}' \\\n  -H 'Content-Type: application/json' \\\n  -d '{\n  \"candidate\": {\n    \"name\": \"Leire Miguel-Noriega\",\n    \"remote_cv_url\": \"https://example.com/CV.pdf\"\n  }\n}'",
              "name": "With remote CV URL"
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