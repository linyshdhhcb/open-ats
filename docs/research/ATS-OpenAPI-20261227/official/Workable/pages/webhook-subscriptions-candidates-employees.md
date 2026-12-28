---
updatedAt: 2026-05-06T11:25:51.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# Webhook Subscriptions - Candidates & Employees

You can subscribe to an event and Workable will notify you when it's triggered. To do this:

1. Use the subscriptions endpoint to register your endpoint. You can further filter by job and/or stage. This filtering applies only to candidate related events.
2. When the event is triggered, Workable will POST to the registered endpoint with the associated resource.

For example, a webhook created to get notifications on candidate creation would work as follows:

<Image align="center" src="https://files.readme.io/650495f-mermaid-diagram-2024-01-16-140559.png" />

The Workable SPI is enhanced with Employee related events. For example, a webhook created to get notifications on employee events would work as follows:

<Image align="center" src="https://files.readme.io/3282cce-mermaid-diagram-2024-01-16-141501.png" />

List of available events:

| Events               | Registration label    | Resource  |
| :------------------- | :-------------------- | :-------- |
| Candidate Created    | candidate\_created    | Candidate |
| Candidate Deleted    | candidate\_deleted    | Candidate |
| Candidate Moved      | candidate\_moved      | Candidate |
| Employee Created     | employee\_created     | Employee  |
| Employee Updated     | employee\_updated     | Employee  |
| Employee Published   | employee\_published   | Employee  |
| Job Deleted          | job\_deleted          | Job       |
| Onboarding Completed | onboarding\_completed | Employee  |
| Timeoff Updated      | timeoff\_updated      | Employee  |

Workable will POST a Candidate object when the event is triggered, with a payload similar to [candidate details](https://workable.readme.io/docs/job-candidates-show). The payload will reflect the state at the time of the request and not the state of the resource from when the event fired. In most cases this state will be the same, but there are some race conditions that might cause a slightly different payload.

Employee and time off related events are summarised in the relevant page [/employee-events](https://workable.readme.io/reference/employee-events)

> Response status should be `200` so that Workable won't consider it an error and replays the request.

## Encryption

> The requests from Workable to your system will be signed. The key for the signature will be either the account token or the oauth application secret, depending on the type of the integration. The algorithm used for creating the signature is HMAC SHA256 on the payload of the request and the signature itself is sent on the `X-Workable-Signature` header.