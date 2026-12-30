<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · English

OpenATS is a self-hosted applicant tracking system for a single employer. Candidates can apply through the careers site. HR can also enter applications and process employee referrals. Recruiters, hiring managers, interviewers and approvers work on the same application record.

**This checkout targets 0.6.1 and PostgreSQL schema 056.** These changes have not been merged into main, released or deployed to the daily environment on port 5308. Use fictional records in an isolated environment. [Engineering plan](docs/versions/v0.6.1/tasks.md) · [Acceptance and limitations](docs/versions/v0.6.1/acceptance.md) · [Project status](docs/STATUS.md)

The published open-source preview remains `v0.3.0-preview.1`. Its [acceptance record](docs/versions/v0.3/acceptance.md) describes that release. Current source no longer supports older clients or servers, in-place upgrades from earlier schemas or downgrades.

## Choose a setup

| Goal | Instructions |
|---|---|
| Explore a disposable preview | Follow the [preview guide](docs/guides/preview-deployment.md). Use `--demo-data` for three jobs, four applications and an interview awaiting feedback. Exit to discard this session's data. |
| Try the new workflows | Add `--governance-demo` to `--demo-data` to try branding, multilingual form revisions, moving active applications and privacy review. Add `--single-approval` for an independent offer approver. See the [walkthrough](docs/guides/preview-demo.md). |
| Keep local development data | Set up dedicated storage, a cache, a local administrator and recruiting assignments using the [development guide](docs/guides/local-development.md). |
| Install or restore in isolation | See the [offline guide](docs/versions/v0.6.1/offline.md) for new installations. For an existing 056 database, [verify the schema and review menu changes](docs/versions/v0.6.1/database.md). Never reapply the baseline to an existing database. |

## Hiring workflow

Publish jobs, keep application-specific originals and supplements, assign anonymized screening, and collect scores across interview rounds. Offer rules must specify an exemption or a single independent approval. Candidates can respond online. HR can record offline decisions, verify handoffs and confirm start dates. Publishing to external job boards, importing their applications and reporting by external channel remain deferred.

The interface supports Simplified Chinese, Traditional Chinese and English. Change languages on the careers site, the staff sign-in page or in workspace settings. Employer copy and candidate submissions retain their original wording.

## Local checks

Prepare PowerShell 7, Git, JDK 21, Maven 3.9, Node.js 24, Python 3.12, PostgreSQL 16 and Redis. Follow the preview guide to prepare dependencies. Open the printed address for the staff workspace and `/careers.html` on the same host for the careers site. Use a local test inbox only.

From the source root, run `pwsh -File scripts/check-regression.ps1 -Mode Quick` during development and use `-Mode Full` before delivery. Both default to offline mode and require prepared dependencies. [Verification details](docs/guides/local-development.md#分层验证)

## Development and contributions

[Product definition](docs/product/definition.md) · [Architecture](docs/architecture/foundation-normalization.md) · [Documentation index](docs/README.md) · [Contributing](CONTRIBUTING.md). The linked guides are in Simplified Chinese.

## License

OpenATS is distributed under the [MIT License](LICENSE) and builds on SmartAdmin. Include the [upstream notices](THIRD-PARTY-NOTICES.txt) when redistributing it.
