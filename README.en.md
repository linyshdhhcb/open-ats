<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · English

**v0.3 open-source preview** · [Feature status](docs/STATUS.md) · [Acceptance results](docs/versions/v0.3/acceptance.md)

OpenATS is a self-hosted applicant tracking system for a single employer. It suits small and midsize companies that recruit mainly through **their own careers site, applications entered by HR, and employee referrals**. Recruiters, hiring managers and interviewers work on the same application.

## Two limits to check before trying it

- **External job-board integrations are deferred.** Automatic job posting, application imports and reporting by external channel are unavailable. HR can enter applications received through other sites manually.
- **Single-level offer approval has not been implemented.** Recruiters can issue offers that meet a configured approval-exemption rule. Teams that require a manager to approve every offer inside the ATS will need this feature before adopting that workflow.

## Verified hiring workflow

In a local browser test, a candidate applied through the careers site with a PDF and submitted additional material. Staff screened the application, conducted the interview and issued an offer. The candidate accepted online, and HR confirmed the actual start date, all on the same application. [Browser acceptance record](docs/versions/v0.3/acceptance.md)

| Stage | What candidates and staff can do |
| --- | --- |
| Publish and apply | Brand the careers site and publish jobs. Candidates can apply, track progress and submit additional text or a PDF. |
| Screen and interview | Assign anonymized reviews, review scores and advance applications. Candidates can book or reschedule interviews, and interviewers can record feedback. |
| Offer and start | Draft and issue an offer. Candidates can accept or decline online, or HR can record an offline response. HR confirms when the hire actually starts. |
| Recruiting operations | Manage talent pools and employee referrals, control access by role, and review recruiting metrics and audit records. |

**Interface languages:** Simplified Chinese, Traditional Chinese and English. Use the language selector on the careers site or staff sign-in page, or open Settings in the staff workspace. Employer content and candidate submissions retain their original wording.

## Try it locally

1. Install Git, JDK 21, Maven 3.9, Node.js 22, Python 3.12, PostgreSQL 16 and Redis.
2. Follow the [preview build and launch guide](docs/guides/preview-deployment.md). Use `--demo-data` for three jobs, four candidates and an interview awaiting feedback. The preview creates a temporary database and removes it on exit.
3. Open the address printed by the launcher for the staff workspace. Open `/careers.html` on the same host for the careers site. See [demo data and test inbox](docs/guides/preview-demo.md) for email verification.

## Development and contributions

[Persistent local development](docs/guides/local-development.md) · [Product blueprint](docs/product/definition.md) · [Architecture](docs/architecture/foundation-normalization.md) · [Documentation index](docs/README.md) · [Contributing](CONTRIBUTING.md). The linked guides are in Simplified Chinese.

## License

OpenATS is distributed under the [MIT License](LICENSE) and builds on SmartAdmin. Include the [upstream notices](THIRD-PARTY-NOTICES.txt) when redistributing it.
