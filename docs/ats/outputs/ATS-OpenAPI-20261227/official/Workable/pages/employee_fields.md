---
updatedAt: 2025-06-10T22:06:28.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# /employee_fields

Returns a collection of your account employee_fields. Required scope: `r_account`.

> 🚧 This particular endpoint utilizes the`r_account` scope, which can be enabled through the Integrations section found within the Settings menu.

## Results

Calling the `/employee_fields` endpoint will return a collection of the defined `employee_fields` for the account. An example result with all available options follows:

```json
[
    {
        "id": "firstname",
        "label": "First name",
        "hint": null,
        "type": "text",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "middle_name",
        "label": "Middle name",
        "hint": null,
        "type": "text",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "lastname",
        "label": "Last name",
        "hint": null,
        "type": "text",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "employee_number",
        "label": "Employee ID",
        "hint": null,
        "type": "text",
        "editable_by": "admin",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false,
        "autogenerate": true
    },
    {
        "id": "preferred_name",
        "label": "Preferred name",
        "hint": null,
        "type": "text",
        "editable_by": "employee",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "status",
        "label": "Status",
        "hint": null,
        "type": "dropdown",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "choices": [
            {
                "id": "status_active",
                "employee_field_id": 66911,
                "label": "Active",
                "position": 0
            },
            {
                "id": "status_draft",
                "employee_field_id": 66911,
                "label": "Draft",
                "position": 1
            },
            {
                "id": "status_inactive",
                "employee_field_id": 66911,
                "label": "Inactive",
                "position": 2
            }
        ],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "country",
        "label": "Country",
        "hint": null,
        "type": "country",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "address",
        "label": "Address",
        "hint": null,
        "type": "location",
        "editable_by": "employee",
        "viewable_by": "employee",
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "gender",
        "label": "Gender",
        "hint": null,
        "type": "dropdown",
        "editable_by": "employee",
        "viewable_by": "employee",
        "choices": [
            {
                "id": "gender_male",
                "employee_field_id": 66914,
                "label": "Male",
                "position": 0
            },
            {
                "id": "gender_female",
                "employee_field_id": 66914,
                "label": "Female",
                "position": 1
            },
            {
                "id": "gender_non_binary",
                "employee_field_id": 66914,
                "label": "Non-binary",
                "position": 2
            }
        ],
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "marital_status_group",
        "label": "Marital status",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "marital_status",
                "label": "Status",
                "hint": null,
                "type": "dropdown",
                "position": 0,
                "choices": [
                    {
                        "id": "marital_status_single",
                        "employee_field_id": 66962,
                        "label": "Single",
                        "position": 0
                    },
                    {
                        "id": "marital_status_married",
                        "employee_field_id": 66962,
                        "label": "Married",
                        "position": 1
                    },
                    {
                        "id": "marital_status_common_law",
                        "employee_field_id": 66962,
                        "label": "Common Law",
                        "position": 2
                    },
                    {
                        "id": "marital_status_domestic_partnership",
                        "employee_field_id": 66962,
                        "label": "Domestic Partnership",
                        "position": 3
                    }
                ]
            },
            {
                "id": "marital_status_certificate",
                "label": "Certificate",
                "hint": null,
                "type": "file",
                "position": 1
            }
        ],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "birthdate",
        "label": "Birthdate",
        "hint": null,
        "type": "date",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false,
        "date_format": "fullDate"
    },
    {
        "id": "phone_group",
        "label": "Phone",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "viewable_by": "all",
        "subfields": [
            {
                "id": "phone_type",
                "label": "Type",
                "hint": null,
                "type": "dropdown",
                "position": 0,
                "choices": [
                    {
                        "id": "phone_type_work",
                        "employee_field_id": 66964,
                        "label": "Work",
                        "position": 0
                    },
                    {
                        "id": "phone_type_mobile",
                        "employee_field_id": 66964,
                        "label": "Mobile",
                        "position": 1
                    },
                    {
                        "id": "phone_type_home",
                        "employee_field_id": 66964,
                        "label": "Home",
                        "position": 2
                    },
                    {
                        "id": "phone_type_other",
                        "employee_field_id": 66964,
                        "label": "Other",
                        "position": 3
                    }
                ]
            },
            {
                "id": "phone",
                "label": "Phone",
                "hint": null,
                "type": "phone",
                "position": 1
            },
            {
                "id": "phone_ext",
                "label": "Extension",
                "hint": null,
                "type": "numeric",
                "position": 2
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "chat_group",
        "label": "Chat & video call",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "viewable_by": "all",
        "subfields": [
            {
                "id": "chat_type",
                "label": "Type",
                "hint": null,
                "type": "dropdown",
                "position": 0,
                "choices": [
                    {
                        "id": "chat_type_skype",
                        "employee_field_id": 66967,
                        "label": "Skype",
                        "position": 0
                    },
                    {
                        "id": "chat_type_zoom",
                        "employee_field_id": 66967,
                        "label": "Zoom",
                        "position": 1
                    },
                    {
                        "id": "chat_type_whatsapp",
                        "employee_field_id": 66967,
                        "label": "WhatsApp",
                        "position": 2
                    },
                    {
                        "id": "chat_type_messenger",
                        "employee_field_id": 66967,
                        "label": "Messenger",
                        "position": 3
                    },
                    {
                        "id": "chat_type_google_meet",
                        "employee_field_id": 66967,
                        "label": "Google meet",
                        "position": 4
                    },
                    {
                        "id": "chat_type_slack",
                        "employee_field_id": 66967,
                        "label": "Slack",
                        "position": 5
                    }
                ]
            },
            {
                "id": "chat_username",
                "label": "Username",
                "hint": null,
                "type": "text",
                "position": 1
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "work_email",
        "label": "Work email",
        "hint": null,
        "type": "email",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "personal_email",
        "label": "Personal email",
        "hint": null,
        "type": "email",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "email_group",
        "label": "Email",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "viewable_by": "all",
        "subfields": [
            {
                "id": "email_type",
                "label": "Type",
                "hint": null,
                "type": "dropdown",
                "position": 0,
                "choices": [
                    {
                        "id": "email_type_personal",
                        "employee_field_id": 66969,
                        "label": "Personal",
                        "position": 0
                    },
                    {
                        "id": "email_type_work",
                        "employee_field_id": 66969,
                        "label": "Work",
                        "position": 1
                    },
                    {
                        "id": "email_type_other",
                        "employee_field_id": 66969,
                        "label": "Other",
                        "position": 2
                    }
                ]
            },
            {
                "id": "email",
                "label": "Email",
                "hint": null,
                "type": "email",
                "position": 1
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "social_group",
        "label": "Social media",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "viewable_by": "all",
        "subfields": [
            {
                "id": "social_type",
                "label": "Type",
                "hint": null,
                "type": "dropdown",
                "position": 0,
                "choices": [
                    {
                        "id": "social_type_facebook",
                        "employee_field_id": 66971,
                        "label": "Facebook",
                        "position": 0
                    },
                    {
                        "id": "social_type_twitter",
                        "employee_field_id": 66971,
                        "label": "Twitter",
                        "position": 1
                    },
                    {
                        "id": "social_type_linkedin",
                        "employee_field_id": 66971,
                        "label": "LinkedIn",
                        "position": 2
                    }
                ]
            },
            {
                "id": "social_url",
                "label": "URL",
                "hint": null,
                "type": "text",
                "position": 1
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "allergies",
        "label": "Allergies",
        "hint": null,
        "type": "text",
        "editable_by": "employee",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "dietary_restrictions",
        "label": "Dietary restrictions",
        "hint": null,
        "type": "text",
        "editable_by": "employee",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "garment_size_group",
        "label": "Clothing size",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "garment_size_type",
                "label": "Clothing type",
                "hint": null,
                "type": "dropdown",
                "position": 0,
                "choices": [
                    {
                        "id": "garment_type_shirt",
                        "employee_field_id": 66973,
                        "label": "shirt",
                        "position": 0
                    },
                    {
                        "id": "garment_type_t_shirt",
                        "employee_field_id": 66973,
                        "label": "t-shirt",
                        "position": 1
                    },
                    {
                        "id": "garment_type_jacket",
                        "employee_field_id": 66973,
                        "label": "jacket",
                        "position": 2
                    }
                ]
            },
            {
                "id": "garment_size",
                "label": "Size",
                "hint": null,
                "type": "text",
                "position": 1
            }
        ],
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "job_title",
        "label": "Job title",
        "hint": null,
        "type": "text",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "hire_date",
        "label": "Hire date",
        "hint": null,
        "type": "date",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": false,
        "date_format": "fullDate"
    },
    {
        "id": "start_date",
        "label": "Start date",
        "hint": null,
        "type": "date",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false,
        "date_format": "fullDate"
    },
    {
        "id": "legal_entity",
        "label": "Entity",
        "hint": null,
        "type": "legalEntity",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "department",
        "label": "Department",
        "hint": null,
        "type": "department",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "division",
        "label": "Division",
        "hint": null,
        "type": "dropdown",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "all",
        "choices": [],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "team",
        "label": "Team",
        "hint": null,
        "type": "dropdown",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "all",
        "choices": [],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "reports_to",
        "label": "Manager",
        "hint": null,
        "type": "employee",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "all",
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "direct_reports",
        "label": "Direct reports",
        "hint": null,
        "type": "directReports",
        "editable_by": "admin",
        "viewable_by": "all",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "notice_period",
        "label": "Notice period in days",
        "hint": null,
        "type": "numeric",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "probation_group",
        "label": "Probation",
        "hint": null,
        "type": "composite",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "probation_start_date",
                "label": "Start date",
                "hint": null,
                "type": "date",
                "position": 0,
                "date_format": "fullDate"
            },
            {
                "id": "probation_end_date",
                "label": "End date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "fullDate"
            },
            {
                "id": "probation_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 2
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "employment_group",
        "label": "Contract details",
        "hint": null,
        "type": "composite",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "employment_effective_date",
                "label": "Effective date",
                "hint": null,
                "type": "date",
                "position": 0,
                "date_format": "fullDate"
            },
            {
                "id": "employment_status",
                "label": "Employment type",
                "hint": null,
                "type": "dropdown",
                "position": 1,
                "choices": [
                    {
                        "id": "employement_type_contractor",
                        "employee_field_id": 66979,
                        "label": "Contractor",
                        "position": 0
                    },
                    {
                        "id": "employement_type_full_time",
                        "employee_field_id": 66979,
                        "label": "Full-Time",
                        "position": 1
                    },
                    {
                        "id": "employement_type_part_time",
                        "employee_field_id": 66979,
                        "label": "Part-Time",
                        "position": 2
                    }
                ]
            },
            {
                "id": "employment_work_place",
                "label": "Workplace",
                "hint": null,
                "type": "dropdown",
                "position": 2,
                "choices": [
                    {
                        "id": "employment_work_place_onsite",
                        "employee_field_id": 66980,
                        "label": "Onsite",
                        "position": 0
                    },
                    {
                        "id": "employment_work_place_remote",
                        "employee_field_id": 66980,
                        "label": "Remote",
                        "position": 1
                    },
                    {
                        "id": "employment_work_place_hybrid",
                        "employee_field_id": 66980,
                        "label": "Hybrid",
                        "position": 2
                    }
                ]
            },
            {
                "id": "employment_working_hours",
                "label": "Work hours",
                "hint": null,
                "type": "timetable",
                "position": 3
            },
            {
                "id": "employment_total_hours_per_week",
                "label": "Total hours per week",
                "hint": null,
                "type": "numeric",
                "position": 4
            },
            {
                "id": "employment_expiry_date",
                "label": "Expiry date",
                "hint": null,
                "type": "date",
                "position": 5,
                "date_format": "fullDate"
            },
            {
                "id": "employment_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 6
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "work_schedule",
        "label": "Work schedule",
        "hint": null,
        "type": "workSchedule",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "salary_group",
        "label": "Salary details",
        "hint": null,
        "type": "composite",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "salary_effective_date",
                "label": "Effective date",
                "hint": null,
                "type": "date",
                "position": 0,
                "date_format": "fullDate"
            },
            {
                "id": "salary_pay_type",
                "label": "Pay type",
                "hint": null,
                "type": "dropdown",
                "position": 1,
                "choices": [
                    {
                        "id": "salary_pay_type_salary",
                        "employee_field_id": 66986,
                        "label": "Salary",
                        "position": 0
                    },
                    {
                        "id": "salary_pay_type_hourly",
                        "employee_field_id": 66986,
                        "label": "Hourly",
                        "position": 1
                    },
                    {
                        "id": "salary_pay_type_commission_only",
                        "employee_field_id": 66986,
                        "label": "Commission Only",
                        "position": 2
                    }
                ]
            },
            {
                "id": "salary_pay_rate",
                "label": "Pay rate",
                "hint": null,
                "type": "payRate",
                "position": 2
            },
            {
                "id": "salary_pay_schedule",
                "label": "Pay schedule",
                "hint": null,
                "type": "dropdown",
                "position": 3,
                "choices": [
                    {
                        "id": "salary_pay_schedule_monthly",
                        "employee_field_id": 66988,
                        "label": "Monthly",
                        "position": 0
                    },
                    {
                        "id": "salary_pay_schedule_every_15_days",
                        "employee_field_id": 66988,
                        "label": "Every 15 days",
                        "position": 1
                    },
                    {
                        "id": "salary_pay_schedule_annually",
                        "employee_field_id": 66988,
                        "label": "Annually",
                        "position": 2
                    },
                    {
                        "id": "salary_pay_schedule_weekly",
                        "employee_field_id": 66988,
                        "label": "Weekly",
                        "position": 3
                    },
                    {
                        "id": "salary_pay_schedule_daily",
                        "employee_field_id": 66988,
                        "label": "Daily",
                        "position": 4
                    }
                ]
            },
            {
                "id": "salary_overtime_status",
                "label": "Overtime status",
                "hint": null,
                "type": "dropdown",
                "position": 4,
                "choices": [
                    {
                        "id": "salary_overtime_status_exempt",
                        "employee_field_id": 66989,
                        "label": "Exempt",
                        "position": 0
                    },
                    {
                        "id": "salary_overtime_status_non_exempt",
                        "employee_field_id": 66989,
                        "label": "Non-exempt",
                        "position": 1
                    }
                ]
            },
            {
                "id": "salary_justification",
                "label": "Reason",
                "hint": null,
                "type": "dropdown",
                "position": 5,
                "choices": [
                    {
                        "id": "salary_justification_new_hire",
                        "employee_field_id": 66990,
                        "label": "New Hire",
                        "position": 0
                    },
                    {
                        "id": "salary_justification_adjustment",
                        "employee_field_id": 66990,
                        "label": "Adjustment",
                        "position": 1
                    },
                    {
                        "id": "salary_justification_new_role",
                        "employee_field_id": 66990,
                        "label": "New Role",
                        "position": 2
                    },
                    {
                        "id": "salary_justification_promotion",
                        "employee_field_id": 66990,
                        "label": "Promotion",
                        "position": 3
                    },
                    {
                        "id": "salary_justification_other",
                        "employee_field_id": 66990,
                        "label": "Other",
                        "position": 4
                    }
                ]
            },
            {
                "id": "salary_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 6
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "commission_group",
        "label": "Commission details",
        "hint": null,
        "type": "composite",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "commission_percentage",
                "label": "Commission %",
                "hint": null,
                "type": "percentage",
                "position": 0
            },
            {
                "id": "commission_tier",
                "label": "Tier",
                "hint": null,
                "type": "numeric",
                "position": 1
            },
            {
                "id": "commission_effective_date",
                "label": "Effective date",
                "hint": null,
                "type": "date",
                "position": 2,
                "date_format": "fullDate"
            },
            {
                "id": "commission_pay_schedule",
                "label": "Pay schedule",
                "hint": null,
                "type": "dropdown",
                "position": 3,
                "choices": [
                    {
                        "id": "commission_pay_schedule_montly",
                        "employee_field_id": 66995,
                        "label": "Monthly",
                        "position": 0
                    },
                    {
                        "id": "commission_pay_schedule_every_15_days",
                        "employee_field_id": 66995,
                        "label": "Every 15 days",
                        "position": 1
                    },
                    {
                        "id": "commission_pay_schedule_annually",
                        "employee_field_id": 66995,
                        "label": "Annually",
                        "position": 2
                    },
                    {
                        "id": "commission_pay_schedule_weekly",
                        "employee_field_id": 66995,
                        "label": "Weekly",
                        "position": 3
                    },
                    {
                        "id": "commission_pay_schedule_daily",
                        "employee_field_id": 66995,
                        "label": "Daily",
                        "position": 4
                    }
                ]
            },
            {
                "id": "commission_reason",
                "label": "Reason",
                "hint": null,
                "type": "dropdown",
                "position": 4,
                "choices": []
            },
            {
                "id": "commission_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 5
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "bonus_group",
        "label": "Bonus details",
        "hint": null,
        "type": "composite",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "bonus_amount",
                "label": "Amount",
                "hint": null,
                "type": "currency",
                "position": 0
            },
            {
                "id": "bonus_salary_percentage",
                "label": "Salary %",
                "hint": null,
                "type": "percentage",
                "position": 1
            },
            {
                "id": "bonus_effective_date",
                "label": "Effective date",
                "hint": null,
                "type": "date",
                "position": 2,
                "date_format": "fullDate"
            },
            {
                "id": "bonus_pay_schedule",
                "label": "Pay schedule",
                "hint": null,
                "type": "dropdown",
                "position": 3,
                "choices": [
                    {
                        "id": "bonus_pay_schedule_monthly",
                        "employee_field_id": 67001,
                        "label": "Monthly",
                        "position": 0
                    },
                    {
                        "id": "bonus_pay_schedule_every_15_days",
                        "employee_field_id": 67001,
                        "label": "Every 15 days",
                        "position": 1
                    },
                    {
                        "id": "bonus_pay_schedule_annually",
                        "employee_field_id": 67001,
                        "label": "Annually",
                        "position": 2
                    },
                    {
                        "id": "bonus_pay_schedule_weekly",
                        "employee_field_id": 67001,
                        "label": "Weekly",
                        "position": 3
                    },
                    {
                        "id": "bonus_pay_schedule_daily",
                        "employee_field_id": 67001,
                        "label": "Daily",
                        "position": 4
                    }
                ]
            },
            {
                "id": "bonus_reason",
                "label": "Reason",
                "hint": null,
                "type": "dropdown",
                "position": 4,
                "choices": []
            },
            {
                "id": "bonus_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 5
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "stock_options_group",
        "label": "Stock options",
        "hint": null,
        "type": "composite",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "stock_options_price",
                "label": "Stock option price",
                "hint": null,
                "type": "currency",
                "position": 0
            },
            {
                "id": "stock_options_grant_date",
                "label": "Grant date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "fullDate"
            },
            {
                "id": "stock_options_vesting_date",
                "label": "Vesting date",
                "hint": null,
                "type": "date",
                "position": 2,
                "date_format": "fullDate"
            },
            {
                "id": "stock_options_plan",
                "label": "Plan",
                "hint": null,
                "type": "dropdown",
                "position": 3,
                "choices": []
            },
            {
                "id": "stock_options_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 4
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "assets_group",
        "label": "Asset details",
        "hint": null,
        "type": "composite",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "assets_name",
                "label": "Asset name",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "assets_grant_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "fullDate"
            },
            {
                "id": "assets_expiry_date",
                "label": "Expiry date",
                "hint": null,
                "type": "date",
                "position": 2,
                "date_format": "fullDate"
            },
            {
                "id": "assets_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 3
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "credit_card_group",
        "label": "Card details",
        "hint": null,
        "type": "composite",
        "editable_by": "manager",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "credit_card_number",
                "label": "Card number (last 4 digits)",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "credit_card_type",
                "label": "Card type",
                "hint": null,
                "type": "dropdown",
                "position": 1,
                "choices": [
                    {
                        "id": "credit_card_type_visa",
                        "employee_field_id": 67014,
                        "label": "Visa",
                        "position": 0
                    },
                    {
                        "id": "credit_card_type_mastercard",
                        "employee_field_id": 67014,
                        "label": "Mastercard",
                        "position": 1
                    },
                    {
                        "id": "credit_card_type_amex",
                        "employee_field_id": 67014,
                        "label": "Amex",
                        "position": 2
                    }
                ]
            },
            {
                "id": "credit_card_expiration_date",
                "label": "Expiry date",
                "hint": null,
                "type": "date",
                "position": 2,
                "date_format": "fullDate"
            },
            {
                "id": "credit_card_cardholder",
                "label": "Cardholder name",
                "hint": null,
                "type": "text",
                "position": 3
            },
            {
                "id": "credit_card_grant_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 4,
                "date_format": "fullDate"
            },
            {
                "id": "credit_card_note",
                "label": "Note",
                "hint": null,
                "type": "text",
                "position": 5
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "bank_details_group",
        "label": "Bank details",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "bank_details_bank_name",
                "label": "Bank name",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "bank_details_iban",
                "label": "IBAN",
                "hint": null,
                "type": "text",
                "position": 1
            },
            {
                "id": "bank_details_account_number",
                "label": "Account number",
                "hint": null,
                "type": "text",
                "position": 2
            },
            {
                "id": "bank_details_bic",
                "label": "BIC (SWIFT)",
                "hint": null,
                "type": "text",
                "position": 3
            },
            {
                "id": "bank_details_transit_number",
                "label": "ABA/Transit number",
                "hint": null,
                "type": "text",
                "position": 4
            },
            {
                "id": "bank_details_bank_state_branch",
                "label": "Bank State Branch (BSB)",
                "hint": null,
                "type": "text",
                "position": 5
            },
            {
                "id": "bank_details_routing_number",
                "label": "Routing number",
                "hint": null,
                "type": "text",
                "position": 6
            },
            {
                "id": "bank_details_sort_code",
                "label": "Sort code",
                "hint": null,
                "type": "text",
                "position": 7
            }
        ],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "social_security_number_group",
        "label": "Social security number",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "social_security_number_number",
                "label": "Number",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "social_security_number_issue_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "fullDate"
            },
            {
                "id": "social_security_number_file",
                "label": "File",
                "hint": null,
                "type": "file",
                "position": 2
            }
        ],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "national_identification_number_group",
        "label": "National identification number",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "national_identification_number_number",
                "label": "Number",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "national_identification_number_issue_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "fullDate"
            },
            {
                "id": "national_identification_number_file",
                "label": "File",
                "hint": null,
                "type": "file",
                "position": 2
            }
        ],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "social_insurance_number_group",
        "label": "Social insurance number",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "social_insurance_number_number",
                "label": "Number",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "social_insurance_number_issue_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "fullDate"
            },
            {
                "id": "social_insurance_number_insurance_carrier",
                "label": "Insurance carrier",
                "hint": null,
                "type": "dropdown",
                "position": 2,
                "choices": []
            },
            {
                "id": "social_insurance_number_file",
                "label": "File",
                "hint": null,
                "type": "file",
                "position": 3
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "tax_identification_number_group",
        "label": "Tax identification number",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "tax_identification_number_number",
                "label": "Number",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "tax_identification_number_issue_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "fullDate"
            },
            {
                "id": "tax_identification_number_file",
                "label": "File",
                "hint": null,
                "type": "file",
                "position": 2
            }
        ],
        "keep_history": true,
        "is_multiple": false
    },
    {
        "id": "nationality",
        "label": "Nationality",
        "hint": null,
        "type": "country",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "birthPlace",
        "label": "Birthplace",
        "hint": null,
        "type": "location",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "citizenship",
        "label": "Citizenship",
        "hint": null,
        "type": "country",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "passport_group",
        "label": "Passport details",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "passport_country",
                "label": "Country",
                "hint": null,
                "type": "country",
                "position": 0
            },
            {
                "id": "passport_number",
                "label": "Number",
                "hint": null,
                "type": "text",
                "position": 1
            },
            {
                "id": "passport_issue_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 2,
                "date_format": "fullDate"
            },
            {
                "id": "passport_expiration_date",
                "label": "Expiry date",
                "hint": null,
                "type": "date",
                "position": 3,
                "date_format": "fullDate"
            },
            {
                "id": "passport_attachment",
                "label": "File",
                "hint": null,
                "type": "file",
                "position": 4
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "visa_group",
        "label": "Visa details",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "visa_country",
                "label": "Country",
                "hint": null,
                "type": "country",
                "position": 0
            },
            {
                "id": "visa_type",
                "label": "Type",
                "hint": null,
                "type": "dropdown",
                "position": 1,
                "choices": []
            },
            {
                "id": "visa_number",
                "label": "Number",
                "hint": null,
                "type": "text",
                "position": 2
            },
            {
                "id": "visa_issue_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 3,
                "date_format": "fullDate"
            },
            {
                "id": "visa_expiration_date",
                "label": "Expiry date",
                "hint": null,
                "type": "date",
                "position": 4,
                "date_format": "fullDate"
            },
            {
                "id": "visa_attachment",
                "label": "File",
                "hint": null,
                "type": "file",
                "position": 5
            }
        ],
        "keep_history": true,
        "is_multiple": true
    },
    {
        "id": "driver_license_group",
        "label": "License details",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "driver_license_country",
                "label": "Country",
                "hint": null,
                "type": "country",
                "position": 0
            },
            {
                "id": "driver_license_state",
                "label": "State",
                "hint": null,
                "type": "text",
                "position": 1
            },
            {
                "id": "driver_license_number",
                "label": "Number",
                "hint": null,
                "type": "text",
                "position": 2
            },
            {
                "id": "driver_license_class",
                "label": "Class",
                "hint": null,
                "type": "text",
                "position": 3
            },
            {
                "id": "driver_license_issue_date",
                "label": "Issue date",
                "hint": null,
                "type": "date",
                "position": 4,
                "date_format": "fullDate"
            },
            {
                "id": "driver_license_expiration_date",
                "label": "Expiry date",
                "hint": null,
                "type": "date",
                "position": 5,
                "date_format": "fullDate"
            },
            {
                "id": "driver_license_attachment",
                "label": "File",
                "hint": null,
                "type": "file",
                "position": 6
            }
        ],
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "education_group",
        "label": "Education details",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "education_start_date",
                "label": "Start date",
                "hint": null,
                "type": "date",
                "position": 0,
                "date_format": "monthYear"
            },
            {
                "id": "education_end_date",
                "label": "End date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "monthYear"
            },
            {
                "id": "education_degree",
                "label": "Degree",
                "hint": null,
                "type": "text",
                "position": 2
            },
            {
                "id": "education_field_of_study",
                "label": "Field of study",
                "hint": null,
                "type": "text",
                "position": 3
            },
            {
                "id": "education_school",
                "label": "School",
                "hint": null,
                "type": "text",
                "position": 4
            }
        ],
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "work_experience_group",
        "label": "Job details",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "work_experience_start_date",
                "label": "Start date",
                "hint": null,
                "type": "date",
                "position": 0,
                "date_format": "monthYear"
            },
            {
                "id": "work_experience_end_date",
                "label": "End date",
                "hint": null,
                "type": "date",
                "position": 1,
                "date_format": "monthYear"
            },
            {
                "id": "work_experience_job_title",
                "label": "Job title",
                "hint": null,
                "type": "text",
                "position": 2
            },
            {
                "id": "work_experience_company",
                "label": "Company",
                "hint": null,
                "type": "text",
                "position": 3
            },
            {
                "id": "work_experience_summary",
                "label": "Summary",
                "hint": null,
                "type": "paragraph",
                "position": 4
            },
            {
                "id": "work_experience_present",
                "label": "Present",
                "hint": null,
                "type": "boolean",
                "position": 5
            }
        ],
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "skills",
        "label": "Skill",
        "hint": null,
        "type": "text",
        "editable_by": "employee",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "language",
        "label": "Language",
        "hint": null,
        "type": "text",
        "editable_by": "employee",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "resume",
        "label": "File",
        "hint": null,
        "type": "file",
        "editable_by": "employee",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "keep_history": false,
        "is_multiple": false
    },
    {
        "id": "1195b",
        "label": "Custom contact field",
        "hint": null,
        "type": "composite",
        "editable_by": "admin",
        "approvable_by": "admin",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "1195c",
                "label": "Custom contact field dropdown",
                "hint": "Hint for custom contact field dropdown",
                "type": "dropdown",
                "position": 0,
                "choices": [
                    {
                        "id": "7f62",
                        "employee_field_id": 70794,
                        "label": "Custom choice 1",
                        "position": 0
                    },
                    {
                        "id": "7f63",
                        "employee_field_id": 70794,
                        "label": "Custom choice 2",
                        "position": 1
                    },
                    {
                        "id": "7f64",
                        "employee_field_id": 70794,
                        "label": "Custom choice 3",
                        "position": 2
                    }
                ]
            },
            {
                "id": "1195d",
                "label": "Custom contact field",
                "hint": "Hint for custom contact field",
                "type": "text",
                "position": 1
            }
        ],
        "keep_history": false,
        "is_multiple": true
    },
    {
        "id": "contact_group",
        "label": "Contact details",
        "hint": null,
        "type": "composite",
        "editable_by": "employee",
        "viewable_by": "employee",
        "subfields": [
            {
                "id": "contact_name",
                "label": "Name",
                "hint": null,
                "type": "text",
                "position": 0
            },
            {
                "id": "contact_relationship",
                "label": "Relationship",
                "hint": null,
                "type": "dropdown",
                "position": 1,
                "choices": [
                    {
                        "id": "contact_relationship_type_husband",
                        "employee_field_id": 67070,
                        "label": "Husband",
                        "position": 0
                    },
                    {
                        "id": "contact_relationship_type_wife",
                        "employee_field_id": 67070,
                        "label": "Wife",
                        "position": 1
                    },
                    {
                        "id": "contact_relationship_type_partner",
                        "employee_field_id": 67070,
                        "label": "Partner",
                        "position": 2
                    },
                    {
                        "id": "contact_relationship_type_mother",
                        "employee_field_id": 67070,
                        "label": "Mother",
                        "position": 3
                    },
                    {
                        "id": "contact_relationship_type_father",
                        "employee_field_id": 67070,
                        "label": "Father",
                        "position": 4
                    },
                    {
                        "id": "contact_relationship_type_brother",
                        "employee_field_id": 67070,
                        "label": "Brother",
                        "position": 5
                    },
                    {
                        "id": "contact_relationship_type_sister",
                        "employee_field_id": 67070,
                        "label": "Sister",
                        "position": 6
                    },
                    {
                        "id": "contact_relationship_type_son",
                        "employee_field_id": 67070,
                        "label": "Son",
                        "position": 7
                    },
                    {
                        "id": "contact_relationship_type_daughter",
                        "employee_field_id": 67070,
                        "label": "Daughter",
                        "position": 8
                    },
                    {
                        "id": "contact_relationship_type_friend",
                        "employee_field_id": 67070,
                        "label": "Friend",
                        "position": 9
                    },
                    {
                        "id": "contact_relationship_type_other",
                        "employee_field_id": 67070,
                        "label": "Other",
                        "position": 10
                    }
                ]
            },
            {
                "id": "contact_phone",
                "label": "Phone",
                "hint": null,
                "type": "phone",
                "position": 2
            },
            {
                "id": "contact_email",
                "label": "Email",
                "hint": null,
                "type": "email",
                "position": 3
            },
            {
                "id": "contact_country",
                "label": "Country",
                "hint": null,
                "type": "country",
                "position": 4
            },
            {
                "id": "contact_address",
                "label": "Address",
                "hint": null,
                "type": "location",
                "position": 5
            }
        ],
        "keep_history": false,
        "is_multiple": true
    }
]
```

Each `employee_field` will have the following keys:

| key            | type      | description                                                                                                                                                                                                                                                                             |
| :------------- | :-------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id             | `string`  | The id of the employee field. This is the identifier that should be used when creating/updating employee field values in the `POST`, `PUT` actions for employees. Custom fields will have ids as can be seen from the example above, while default fields have the semantic type as id. |
| label          | `string`  | The label of the employee field that appears in the user interface                                                                                                                                                                                                                      |
| hint           | `string`  | The hint of the employee field that appears in the user interface                                                                                                                                                                                                                       |
| type           | `string`  | The field type of the employee field. Available values are `boolean`, `composite`, `country`, `currency`, `date`, `email`, `file`, `image`, `location`, `numeric`, `payRate`, `paragraph`, `percentage`, `phone`, `text`, `timetable`, `directReports`.                                 |
| editable\_by   | `string`  | Value that defines the role access level for editing the employee field. Available values are `employee`, `line_manager` and `admin`, from the less to most strict access levels.                                                                                                       |
| approvable\_by | `string`  | Value that defines the role access level of the approvals workflow for performing changes in an employee field. Available values are `none` and `admin`.                                                                                                                                |
| viewable\_by   | `string`  | Value that defines the role access level for viewing the employee field. Available values are `all`,`employee`, `line_manager` and `admin`, from the less to most strict access levels. This relates with the information being available to the GET employee/:id endpoint              |
| subfields      | `array`   | A subfield is explained below [/employee\_fields#subfield](https://workable.readme.io/reference/employee_fields#subfield)                                                                                                                                                                                                |
| keep\_history  | `boolean` | Value that defines weather we track the historical evolution of this field or not. Example would be the salary of an employee, or the job position, etc.                                                                                                                                |
| is\_multiple   | `boolean` | Value that defines weather we allow multiple entries for the specific employee field. Example would be the `Contract Details` as can be shown below in the full example.                                                                                                                |
| choices        | `array`   | A choice field is explained below [/employee\_fields#choice](https://workable.readme.io/reference/employee_fields#choice)                                                                                                                                                                                                |
| date\_format   | `string`  | In case of `date` employee field type the available date format options are: `full_date`, `month_year`.                                                                                                                                                                                 |

## Composite

Composite is a special `employee_field` type structure used for capturing grouped information concerning an employee. An example `composite` field is the `Social Security Number` field that is comprised of three subfields:

```json
{
  "id": "social_security_number_group",
  "label": "Social security number",
  "hint": null,
  "type": "composite",
  "editable_by": "employee",
  "approvable_by": "admin",
  "viewable_by": "employee",
  "subfields": [
    {
      "id": "social_security_number_number",
      "label": "Number",
      "hint": null,
      "type": "text",
      "position": 0
    },
    {
      "id": "social_security_number_issue_date",
      "label": "Issue date",
      "hint": null,
      "type": "date",
      "position": 1,
      "date_format": "fullDate"
    },
    {
      "id": "social_security_number_file",
      "label": "File",
      "hint": null,
      "type": "file",
      "position": 2
    }
  ],
  "keep_history": true,
  "is_multiple": false
}
```

## Subfield

Subfields are essentially `employee fields` as part of a `composite` employee field type. Each `subfield` will have a subset of keys of an `employee_field`. Keys like `approvable_by`, `viewable_by` and `editable_by` are inherited by the parent `employee_field`. Subfields have the addition of the below key:

| key      | type      | description                                                                                                                                   |
| :------- | :-------- | :-------------------------------------------------------------------------------------------------------------------------------------------- |
| position | `integer` | Position of the subfield in the composite field structure. Required for keeping the position of display inside the composite field structure. |

## Choice

Choices are options for `dropdown` employee field types. An example for a `dropdown` and `multiselect` employee field named `status` follows:

```json
{
  "id": "status",
  "label": "Status",
  "hint": null,
  "type": "dropdown",
  "editable_by": "admin",
  "approvable_by": "admin",
  "viewable_by": "employee",
  "choices": [
    {
      "id": "status_active",
      "label": "Active",
      "position": 0,
    },
    {
      "id": "status_draft",
      "label": "Draft",
      "position": 1,
    },
    {
      "id": "status_inactive",
      "label": "Inactive",
      "position": 2,
    }
  ],
  "keep_history": true,
  "is_multiple": false
}
```

Each `option` has the following keys:

| key      | type      | description                                                                        |
| :------- | :-------- | :--------------------------------------------------------------------------------- |
| id       | `string`  | The id of the option for a specific dropdown employee field                        |
| label    | `string`  | The label of the dropdown of the employee field that appears in the user interface |
| position | `integer` | The position of the option field in the dropdown menu                              |

## Custom fields

Below is the snippet for a custom field response:

```json
{
  "id": "1195b",
  "label": "Custom contact field",
  "hint": null,
  "type": "composite",
  "editable_by": "admin",
  "approvable_by": "admin",
  "viewable_by": "employee",
  "subfields": [
    {
      "id": "1195c",
      "label": "Custom contact field dropdown",
      "hint": "Hint for custom contact field dropdown",
      "type": "dropdown",
      "position": 0,
      "choices": [
        {
          "id": "7f62",
          "label": "Custom choice 1",
          "position": 0
        },
        {
          "id": "7f63",
          "label": "Custom choice 2",
          "position": 1
        },
        {
          "id": "7f64",
          "label": "Custom choice 3",
          "position": 2       
        }
      ]
    },
    {
      "id": "1195d",
      "label": "Custom contact field",
      "hint": "Hint for custom contact field",
      "type": "text",
      "position": 1
    }
  ],
  "keep_history": false,
  "is_multiple": true
}
```

This is a multi-value (`is_multiple` is true) composite field with id `1195b` and it is comprised of two different subfields, the one with id: `1195c` and the one with id: `1195d`.

The first subfield is a drop down field, with 3 different values available (`7f62`, `7f63`, `7f64`). The second subfield is a text type field. It is important to note these ids as they are used both for displaying the value configured for an employee and for creating programmatically values for these fields.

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
    "/employee_fields": {
      "get": {
        "summary": "/employee_fields",
        "description": "Returns a collection of your account employee_fields. Required scope: `r_account`.",
        "operationId": "employee_fields",
        "parameters": [
          {
            "name": "subdomain",
            "in": "path",
            "description": "The account subdomain",
            "schema": {
              "type": "string"
            },
            "required": true
          },
          {
            "name": "member_id",
            "in": "query",
            "description": "Optional member id that can be derived from GET /members endpoint",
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
                    "value": "[\n    {\n        \"id\": \"firstname\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"First name\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"middle_name\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Middle name\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"lastname\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Last name\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"employee_number\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Employee ID\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false,\n        \"autogenerate\": true\n    },\n    {\n        \"id\": \"preferred_name\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Preferred name\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"status\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Status\",\n        \"hint\": null,\n        \"type\": \"dropdown\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"choices\": [\n            {\n                \"id\": \"status_active\",\n                \"employee_field_id\": 66911,\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Active\",\n                \"position\": 0,\n                \"can_edit_mapping\": true\n            },\n            {\n                \"id\": \"status_draft\",\n                \"employee_field_id\": 66911,\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Draft\",\n                \"position\": 1,\n                \"can_edit_mapping\": true\n            },\n            {\n                \"id\": \"status_inactive\",\n                \"employee_field_id\": 66911,\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Inactive\",\n                \"position\": 2,\n                \"can_edit_mapping\": true\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"country\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Country\",\n        \"hint\": null,\n        \"type\": \"country\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"address\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Address\",\n        \"hint\": null,\n        \"type\": \"location\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"gender\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Gender\",\n        \"hint\": null,\n        \"type\": \"dropdown\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"choices\": [\n            {\n                \"id\": \"gender_male\",\n                \"employee_field_id\": 66914,\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Male\",\n                \"position\": 0,\n                \"can_edit_mapping\": true\n            },\n            {\n                \"id\": \"gender_female\",\n                \"employee_field_id\": 66914,\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Female\",\n                \"position\": 1,\n                \"can_edit_mapping\": true\n            },\n            {\n                \"id\": \"gender_non_binary\",\n                \"employee_field_id\": 66914,\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Non-binary\",\n                \"position\": 2,\n                \"can_edit_mapping\": true\n            }\n        ],\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"marital_status_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Marital status\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"marital_status\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Status\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 0,\n                \"choices\": [\n                    {\n                        \"id\": \"marital_status_single\",\n                        \"employee_field_id\": 66962,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Single\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"marital_status_married\",\n                        \"employee_field_id\": 66962,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Married\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"marital_status_common_law\",\n                        \"employee_field_id\": 66962,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Common Law\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"marital_status_domestic_partnership\",\n                        \"employee_field_id\": 66962,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Domestic Partnership\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"marital_status_certificate\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Certificate\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 1\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"birthdate\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Birthdate\",\n        \"hint\": null,\n        \"type\": \"date\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false,\n        \"date_format\": \"fullDate\"\n    },\n    {\n        \"id\": \"phone_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Phone\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"all\",\n        \"subfields\": [\n            {\n                \"id\": \"phone_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 0,\n                \"choices\": [\n                    {\n                        \"id\": \"phone_type_work\",\n                        \"employee_field_id\": 66964,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Work\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"phone_type_mobile\",\n                        \"employee_field_id\": 66964,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Mobile\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"phone_type_home\",\n                        \"employee_field_id\": 66964,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Home\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"phone_type_other\",\n                        \"employee_field_id\": 66964,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Other\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"phone\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Phone\",\n                \"hint\": null,\n                \"type\": \"phone\",\n                \"position\": 1\n            },\n            {\n                \"id\": \"phone_ext\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Extension\",\n                \"hint\": null,\n                \"type\": \"numeric\",\n                \"position\": 2\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"chat_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Chat & video call\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"all\",\n        \"subfields\": [\n            {\n                \"id\": \"chat_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 0,\n                \"choices\": [\n                    {\n                        \"id\": \"chat_type_skype\",\n                        \"employee_field_id\": 66967,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Skype\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"chat_type_zoom\",\n                        \"employee_field_id\": 66967,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Zoom\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"chat_type_whatsapp\",\n                        \"employee_field_id\": 66967,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"WhatsApp\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"chat_type_messenger\",\n                        \"employee_field_id\": 66967,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Messenger\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"chat_type_google_meet\",\n                        \"employee_field_id\": 66967,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Google meet\",\n                        \"position\": 4,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"chat_type_slack\",\n                        \"employee_field_id\": 66967,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Slack\",\n                        \"position\": 5,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"chat_username\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Username\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 1\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"work_email\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Work email\",\n        \"hint\": null,\n        \"type\": \"email\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"personal_email\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Personal email\",\n        \"hint\": null,\n        \"type\": \"email\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"email_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Email\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"all\",\n        \"subfields\": [\n            {\n                \"id\": \"email_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 0,\n                \"choices\": [\n                    {\n                        \"id\": \"email_type_personal\",\n                        \"employee_field_id\": 66969,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Personal\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"email_type_work\",\n                        \"employee_field_id\": 66969,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Work\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"email_type_other\",\n                        \"employee_field_id\": 66969,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Other\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"email\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Email\",\n                \"hint\": null,\n                \"type\": \"email\",\n                \"position\": 1\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"social_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Social media\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"all\",\n        \"subfields\": [\n            {\n                \"id\": \"social_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 0,\n                \"choices\": [\n                    {\n                        \"id\": \"social_type_facebook\",\n                        \"employee_field_id\": 66971,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Facebook\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": false\n                    },\n                    {\n                        \"id\": \"social_type_twitter\",\n                        \"employee_field_id\": 66971,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Twitter\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": false\n                    },\n                    {\n                        \"id\": \"social_type_linkedin\",\n                        \"employee_field_id\": 66971,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"LinkedIn\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": false\n                    }\n                ]\n            },\n            {\n                \"id\": \"social_url\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"URL\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 1\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"allergies\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Allergies\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"dietary_restrictions\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Dietary restrictions\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"garment_size_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Clothing size\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"garment_size_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Clothing type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 0,\n                \"choices\": [\n                    {\n                        \"id\": \"garment_type_shirt\",\n                        \"employee_field_id\": 66973,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"shirt\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"garment_type_t_shirt\",\n                        \"employee_field_id\": 66973,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"t-shirt\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"garment_type_jacket\",\n                        \"employee_field_id\": 66973,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"jacket\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"garment_size\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Size\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 1\n            }\n        ],\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"job_title\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Job title\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"hire_date\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Hire date\",\n        \"hint\": null,\n        \"type\": \"date\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": false,\n        \"date_format\": \"fullDate\"\n    },\n    {\n        \"id\": \"start_date\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Start date\",\n        \"hint\": null,\n        \"type\": \"date\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false,\n        \"date_format\": \"fullDate\"\n    },\n    {\n        \"id\": \"legal_entity\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Entity\",\n        \"hint\": null,\n        \"type\": \"legalEntity\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"department\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Department\",\n        \"hint\": null,\n        \"type\": \"department\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"division\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Division\",\n        \"hint\": null,\n        \"type\": \"dropdown\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"choices\": [],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"team\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Team\",\n        \"hint\": null,\n        \"type\": \"dropdown\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"choices\": [],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"reports_to\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Manager\",\n        \"hint\": null,\n        \"type\": \"employee\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"direct_reports\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Direct reports\",\n        \"hint\": null,\n        \"type\": \"directReports\",\n        \"editable_by\": \"admin\",\n        \"viewable_by\": \"all\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"notice_period\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Notice period in days\",\n        \"hint\": null,\n        \"type\": \"numeric\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"probation_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Probation\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"probation_start_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Start date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 0,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"probation_end_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"End date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"probation_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 2\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"employment_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Contract details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"employment_effective_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Effective date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 0,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"employment_status\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Employment type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 1,\n                \"choices\": [\n                    {\n                        \"id\": \"employement_type_contractor\",\n                        \"employee_field_id\": 66979,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Contractor\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": false\n                    },\n                    {\n                        \"id\": \"employement_type_full_time\",\n                        \"employee_field_id\": 66979,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Full-Time\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": false\n                    },\n                    {\n                        \"id\": \"employement_type_part_time\",\n                        \"employee_field_id\": 66979,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Part-Time\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": false\n                    }\n                ]\n            },\n            {\n                \"id\": \"employment_work_place\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Workplace\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 2,\n                \"choices\": [\n                    {\n                        \"id\": \"employment_work_place_onsite\",\n                        \"employee_field_id\": 66980,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Onsite\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"employment_work_place_remote\",\n                        \"employee_field_id\": 66980,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Remote\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"employment_work_place_hybrid\",\n                        \"employee_field_id\": 66980,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Hybrid\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"employment_working_hours\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Work hours\",\n                \"hint\": null,\n                \"type\": \"timetable\",\n                \"position\": 3\n            },\n            {\n                \"id\": \"employment_total_hours_per_week\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Total hours per week\",\n                \"hint\": null,\n                \"type\": \"numeric\",\n                \"position\": 4\n            },\n            {\n                \"id\": \"employment_expiry_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Expiry date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 5,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"employment_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 6\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"work_schedule\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Work schedule\",\n        \"hint\": null,\n        \"type\": \"workSchedule\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"salary_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Salary details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"salary_effective_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Effective date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 0,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"salary_pay_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Pay type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 1,\n                \"choices\": [\n                    {\n                        \"id\": \"salary_pay_type_salary\",\n                        \"employee_field_id\": 66986,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Salary\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_pay_type_hourly\",\n                        \"employee_field_id\": 66986,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Hourly\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_pay_type_commission_only\",\n                        \"employee_field_id\": 66986,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Commission Only\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"salary_pay_rate\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Pay rate\",\n                \"hint\": null,\n                \"type\": \"payRate\",\n                \"position\": 2\n            },\n            {\n                \"id\": \"salary_pay_schedule\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Pay schedule\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 3,\n                \"choices\": [\n                    {\n                        \"id\": \"salary_pay_schedule_monthly\",\n                        \"employee_field_id\": 66988,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Monthly\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_pay_schedule_every_15_days\",\n                        \"employee_field_id\": 66988,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Every 15 days\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_pay_schedule_annually\",\n                        \"employee_field_id\": 66988,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Annually\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_pay_schedule_weekly\",\n                        \"employee_field_id\": 66988,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Weekly\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_pay_schedule_daily\",\n                        \"employee_field_id\": 66988,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Daily\",\n                        \"position\": 4,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"salary_overtime_status\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Overtime status\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 4,\n                \"choices\": [\n                    {\n                        \"id\": \"salary_overtime_status_exempt\",\n                        \"employee_field_id\": 66989,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Exempt\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_overtime_status_non_exempt\",\n                        \"employee_field_id\": 66989,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Non-exempt\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"salary_justification\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Reason\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 5,\n                \"choices\": [\n                    {\n                        \"id\": \"salary_justification_new_hire\",\n                        \"employee_field_id\": 66990,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"New Hire\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_justification_adjustment\",\n                        \"employee_field_id\": 66990,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Adjustment\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_justification_new_role\",\n                        \"employee_field_id\": 66990,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"New Role\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_justification_promotion\",\n                        \"employee_field_id\": 66990,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Promotion\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"salary_justification_other\",\n                        \"employee_field_id\": 66990,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Other\",\n                        \"position\": 4,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"salary_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 6\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"commission_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Commission details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"commission_percentage\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Commission %\",\n                \"hint\": null,\n                \"type\": \"percentage\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"commission_tier\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Tier\",\n                \"hint\": null,\n                \"type\": \"numeric\",\n                \"position\": 1\n            },\n            {\n                \"id\": \"commission_effective_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Effective date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 2,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"commission_pay_schedule\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Pay schedule\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 3,\n                \"choices\": [\n                    {\n                        \"id\": \"commission_pay_schedule_montly\",\n                        \"employee_field_id\": 66995,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Monthly\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"commission_pay_schedule_every_15_days\",\n                        \"employee_field_id\": 66995,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Every 15 days\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"commission_pay_schedule_annually\",\n                        \"employee_field_id\": 66995,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Annually\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"commission_pay_schedule_weekly\",\n                        \"employee_field_id\": 66995,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Weekly\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"commission_pay_schedule_daily\",\n                        \"employee_field_id\": 66995,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Daily\",\n                        \"position\": 4,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"commission_reason\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Reason\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 4,\n                \"choices\": []\n            },\n            {\n                \"id\": \"commission_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 5\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"bonus_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Bonus details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"bonus_amount\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Amount\",\n                \"hint\": null,\n                \"type\": \"currency\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"bonus_salary_percentage\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Salary %\",\n                \"hint\": null,\n                \"type\": \"percentage\",\n                \"position\": 1\n            },\n            {\n                \"id\": \"bonus_effective_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Effective date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 2,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"bonus_pay_schedule\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Pay schedule\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 3,\n                \"choices\": [\n                    {\n                        \"id\": \"bonus_pay_schedule_monthly\",\n                        \"employee_field_id\": 67001,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Monthly\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"bonus_pay_schedule_every_15_days\",\n                        \"employee_field_id\": 67001,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Every 15 days\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"bonus_pay_schedule_annually\",\n                        \"employee_field_id\": 67001,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Annually\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"bonus_pay_schedule_weekly\",\n                        \"employee_field_id\": 67001,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Weekly\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"bonus_pay_schedule_daily\",\n                        \"employee_field_id\": 67001,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Daily\",\n                        \"position\": 4,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"bonus_reason\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Reason\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 4,\n                \"choices\": []\n            },\n            {\n                \"id\": \"bonus_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 5\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"stock_options_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Stock options\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"stock_options_price\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Stock option price\",\n                \"hint\": null,\n                \"type\": \"currency\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"stock_options_grant_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Grant date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"stock_options_vesting_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Vesting date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 2,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"stock_options_plan\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Plan\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 3,\n                \"choices\": []\n            },\n            {\n                \"id\": \"stock_options_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 4\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"assets_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Asset details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"assets_name\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Asset name\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"assets_grant_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"assets_expiry_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Expiry date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 2,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"assets_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 3\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"credit_card_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Card details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"manager\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"credit_card_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Card number (last 4 digits)\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"credit_card_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Card type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 1,\n                \"choices\": [\n                    {\n                        \"id\": \"credit_card_type_visa\",\n                        \"employee_field_id\": 67014,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Visa\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"credit_card_type_mastercard\",\n                        \"employee_field_id\": 67014,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Mastercard\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"credit_card_type_amex\",\n                        \"employee_field_id\": 67014,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Amex\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"credit_card_expiration_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Expiry date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 2,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"credit_card_cardholder\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Cardholder name\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 3\n            },\n            {\n                \"id\": \"credit_card_grant_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 4,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"credit_card_note\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Note\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 5\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"bank_details_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Bank details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"bank_details_bank_name\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Bank name\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"bank_details_iban\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"IBAN\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 1\n            },\n            {\n                \"id\": \"bank_details_account_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Account number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 2\n            },\n            {\n                \"id\": \"bank_details_bic\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"BIC (SWIFT)\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 3\n            },\n            {\n                \"id\": \"bank_details_transit_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"ABA/Transit number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 4\n            },\n            {\n                \"id\": \"bank_details_bank_state_branch\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Bank State Branch (BSB)\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 5\n            },\n            {\n                \"id\": \"bank_details_routing_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Routing number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 6\n            },\n            {\n                \"id\": \"bank_details_sort_code\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Sort code\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 7\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"social_security_number_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Social security number\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"social_security_number_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"social_security_number_issue_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"social_security_number_file\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"File\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 2\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"national_identification_number_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"National identification number\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"national_identification_number_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"national_identification_number_issue_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"national_identification_number_file\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"File\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 2\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"social_insurance_number_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Social insurance number\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"social_insurance_number_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"social_insurance_number_issue_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"social_insurance_number_insurance_carrier\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Insurance carrier\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 2,\n                \"choices\": []\n            },\n            {\n                \"id\": \"social_insurance_number_file\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"File\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 3\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"tax_identification_number_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Tax identification number\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"tax_identification_number_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"tax_identification_number_issue_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"tax_identification_number_file\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"File\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 2\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"nationality\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Nationality\",\n        \"hint\": null,\n        \"type\": \"country\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"birthPlace\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Birthplace\",\n        \"hint\": null,\n        \"type\": \"location\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"citizenship\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Citizenship\",\n        \"hint\": null,\n        \"type\": \"country\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"passport_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Passport details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"passport_country\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Country\",\n                \"hint\": null,\n                \"type\": \"country\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"passport_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 1\n            },\n            {\n                \"id\": \"passport_issue_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 2,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"passport_expiration_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Expiry date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 3,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"passport_attachment\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"File\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 4\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"visa_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Visa details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"visa_country\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Country\",\n                \"hint\": null,\n                \"type\": \"country\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"visa_type\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Type\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 1,\n                \"choices\": []\n            },\n            {\n                \"id\": \"visa_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 2\n            },\n            {\n                \"id\": \"visa_issue_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 3,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"visa_expiration_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Expiry date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 4,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"visa_attachment\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"File\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 5\n            }\n        ],\n        \"keep_history\": true,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"driver_license_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"License details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"driver_license_country\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Country\",\n                \"hint\": null,\n                \"type\": \"country\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"driver_license_state\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"State\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 1\n            },\n            {\n                \"id\": \"driver_license_number\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Number\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 2\n            },\n            {\n                \"id\": \"driver_license_class\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Class\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 3\n            },\n            {\n                \"id\": \"driver_license_issue_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Issue date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 4,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"driver_license_expiration_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Expiry date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 5,\n                \"date_format\": \"fullDate\"\n            },\n            {\n                \"id\": \"driver_license_attachment\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"File\",\n                \"hint\": null,\n                \"type\": \"file\",\n                \"position\": 6\n            }\n        ],\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"education_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Education details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"education_start_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Start date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 0,\n                \"date_format\": \"monthYear\"\n            },\n            {\n                \"id\": \"education_end_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"End date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"monthYear\"\n            },\n            {\n                \"id\": \"education_degree\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Degree\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 2\n            },\n            {\n                \"id\": \"education_field_of_study\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Field of study\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 3\n            },\n            {\n                \"id\": \"education_school\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"School\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 4\n            }\n        ],\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"work_experience_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Job details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"work_experience_start_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Start date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 0,\n                \"date_format\": \"monthYear\"\n            },\n            {\n                \"id\": \"work_experience_end_date\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"End date\",\n                \"hint\": null,\n                \"type\": \"date\",\n                \"position\": 1,\n                \"date_format\": \"monthYear\"\n            },\n            {\n                \"id\": \"work_experience_job_title\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Job title\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 2\n            },\n            {\n                \"id\": \"work_experience_company\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Company\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 3\n            },\n            {\n                \"id\": \"work_experience_summary\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Summary\",\n                \"hint\": null,\n                \"type\": \"paragraph\",\n                \"position\": 4\n            },\n            {\n                \"id\": \"work_experience_present\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Present\",\n                \"hint\": null,\n                \"type\": \"boolean\",\n                \"position\": 5\n            }\n        ],\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"skills\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Skill\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"language\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Language\",\n        \"hint\": null,\n        \"type\": \"text\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"resume\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"File\",\n        \"hint\": null,\n        \"type\": \"file\",\n        \"editable_by\": \"employee\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"keep_history\": false,\n        \"is_multiple\": false\n    },\n    {\n        \"id\": \"1195b\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Custom contact field\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"admin\",\n        \"approvable_by\": \"admin\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"1195c\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Custom contact field dropdown\",\n                \"hint\": \"Hint for custom contact field dropdown\",\n                \"type\": \"dropdown\",\n                \"position\": 0,\n                \"choices\": [\n                    {\n                        \"id\": \"7f62\",\n                        \"employee_field_id\": 70794,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Custom choice 1\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": true\n                    },\n                    {\n                        \"id\": \"7f63\",\n                        \"employee_field_id\": 70794,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Custom choice 2\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": true\n                    },\n                    {\n                        \"id\": \"7f64\",\n                        \"employee_field_id\": 70794,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Custom choice 3\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": true\n                    }\n                ]\n            },\n            {\n                \"id\": \"1195d\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Custom contact field\",\n                \"hint\": \"Hint for custom contact field\",\n                \"type\": \"text\",\n                \"position\": 1\n            }\n        ],\n        \"keep_history\": false,\n        \"is_multiple\": true\n    },\n    {\n        \"id\": \"contact_group\",\n        \"account_id\": \"3da58cc2\",\n        \"label\": \"Contact details\",\n        \"hint\": null,\n        \"type\": \"composite\",\n        \"editable_by\": \"employee\",\n        \"viewable_by\": \"employee\",\n        \"subfields\": [\n            {\n                \"id\": \"contact_name\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Name\",\n                \"hint\": null,\n                \"type\": \"text\",\n                \"position\": 0\n            },\n            {\n                \"id\": \"contact_relationship\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Relationship\",\n                \"hint\": null,\n                \"type\": \"dropdown\",\n                \"position\": 1,\n                \"choices\": [\n                    {\n                        \"id\": \"contact_relationship_type_husband\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Husband\",\n                        \"position\": 0,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_wife\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Wife\",\n                        \"position\": 1,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_partner\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Partner\",\n                        \"position\": 2,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_mother\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Mother\",\n                        \"position\": 3,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_father\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Father\",\n                        \"position\": 4,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_brother\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Brother\",\n                        \"position\": 5,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_sister\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Sister\",\n                        \"position\": 6,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_son\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Son\",\n                        \"position\": 7,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_daughter\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Daughter\",\n                        \"position\": 8,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_friend\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Friend\",\n                        \"position\": 9,\n                        \"can_edit_mapping\": null\n                    },\n                    {\n                        \"id\": \"contact_relationship_type_other\",\n                        \"employee_field_id\": 67070,\n                        \"account_id\": \"3da58cc2\",\n                        \"label\": \"Other\",\n                        \"position\": 10,\n                        \"can_edit_mapping\": null\n                    }\n                ]\n            },\n            {\n                \"id\": \"contact_phone\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Phone\",\n                \"hint\": null,\n                \"type\": \"phone\",\n                \"position\": 2\n            },\n            {\n                \"id\": \"contact_email\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Email\",\n                \"hint\": null,\n                \"type\": \"email\",\n                \"position\": 3\n            },\n            {\n                \"id\": \"contact_country\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Country\",\n                \"hint\": null,\n                \"type\": \"country\",\n                \"position\": 4\n            },\n            {\n                \"id\": \"contact_address\",\n                \"account_id\": \"3da58cc2\",\n                \"label\": \"Address\",\n                \"hint\": null,\n                \"type\": \"location\",\n                \"position\": 5\n            }\n        ],\n        \"keep_history\": false,\n        \"is_multiple\": true\n    }\n]"
                  }
                },
                "schema": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "properties": {
                      "id": {
                        "type": "string",
                        "example": "firstname"
                      },
                      "account_id": {
                        "type": "string",
                        "example": "3da58cc2"
                      },
                      "label": {
                        "type": "string",
                        "example": "First name"
                      },
                      "hint": {},
                      "type": {
                        "type": "string",
                        "example": "text"
                      },
                      "editable_by": {
                        "type": "string",
                        "example": "admin"
                      },
                      "approvable_by": {
                        "type": "string",
                        "example": "admin"
                      },
                      "viewable_by": {
                        "type": "string",
                        "example": "all"
                      },
                      "keep_history": {
                        "type": "boolean",
                        "example": false,
                        "default": true
                      },
                      "is_multiple": {
                        "type": "boolean",
                        "example": false,
                        "default": true
                      }
                    }
                  }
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
          },
          "404": {
            "description": "404",
            "content": {
              "application/json": {
                "examples": {
                  "Result": {
                    "value": ""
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