<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · English

OpenATS is an open-source applicant tracking system for a single employer. Candidates apply through a branded careers site. Recruiters, hiring managers and interviewers work on the same application from screening through offer response and arrival. Employers can host the system themselves and adapt their workflows.

**Current release status: v0.3 local preview candidate.** [Feature status](docs/STATUS.md) · [Acceptance results and limitations](docs/versions/v0.3/delivery.md)

## Hiring workflow

| Stage | What you can do |
| --- | --- |
| Publish and apply | Brand your careers site, publish jobs, receive direct applications and employee referrals |
| Screen and interview | Review anonymized resumes, advance applications, schedule or reschedule interviews and collect feedback |
| Offer and arrival | Draft and issue offers, record online or offline responses, release headcount and confirm a hire's arrival |
| Recruiting operations | Manage talent pools, assign responsibilities, review recruiting metrics and audit activity |

External job-board integrations and their metrics are deferred. Single-level approval is not enabled.

**Interface languages:** Simplified Chinese, Traditional Chinese and English. Use the language selector on the careers site or staff sign-in page, or open Settings in the staff workspace. Employer content and candidate submissions retain their original wording.

## Try it locally

1. Install Git, JDK 21, Maven 3.9, Node.js 22, Python 3.12, PostgreSQL 16 and Redis.
2. Follow the [preview build and launch guide](docs/guides/preview-deployment.md). Use `--demo-data` for three jobs, four candidates and an interview awaiting feedback. The preview creates a temporary database and removes it on exit.
3. Open the address printed by the launcher for the staff workspace. Open `/careers.html` on the same host for the careers site. See [demo data and test inbox](docs/guides/preview-demo.md) for email verification.

## Development and contributions

[Persistent local development](docs/guides/local-development.md) · [Product blueprint](docs/product/definition.md) · [Architecture](docs/architecture/foundation-normalization.md) · [Documentation index](docs/README.md) · [Contributing](CONTRIBUTING.md). The linked guides are in Simplified Chinese.

## License

OpenATS is distributed under the [MIT License](LICENSE) and builds on SmartAdmin. Include the [upstream notices](THIRD-PARTY-NOTICES.txt) when redistributing it.
