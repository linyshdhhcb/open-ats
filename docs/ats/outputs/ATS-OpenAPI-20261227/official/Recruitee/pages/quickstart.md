---
updatedAt: 2025-06-09T23:12:34.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# Quickstart

> 📘
>
> Procure access to the **Release Candidate (RC)** environment, as described on the [🧩  Integration partners](https://docs.recruitee.com/reference/integration-partners) page.

## 1. Generate API token

Visit **Settings > Personal API Tokens** (<https://app.rc.recruitee.dev/#/settings/api_tokens>)

Click **+ New Token** and generate a new token. Note your **Company ID** and **Token**; this combination will be needed for authentication.

<Image align="center" src="https://files.readme.io/c4bc42dbf0e70ef726791830417080104baf4baf00fcf7daaa6fe14d83c51e55-Token_generation.png" />

**Optional reading** [API Documentation](https://support.recruitee.com/en/articles/1066282-api-documentation)

## 2. Create Partner

Send [`POST` /partner](https://docs.recruitee.com/reference/post-partner) request.

```http
POST https://integrations.rc.recruitee.dev/api/p/{codename}/c/{company_id}/partner HTTP/1.1
Content-Type: application/json
Authorization: Bearer {token}

{
  "kind": "assessment",
  "name": "My Assessments",
  "urls": {
    "help_article": "https://example.com",
    "validate_token": "https://c9d2c92dc329471696e8a6b670ea7c2b.m.pipedream.net",
    "tests": "https://1da22d5d35232651e170c77e943d5a68.m.pipedream.net",
    "send_candidate": "https://44c576c0fcabcf04b41673900b795b1b.m.pipedream.net"
  }
}
```

* `codename` is your URL-friendly name, must be unique,
* `company_id` and `token` noted from the Personal API Tokens page,
* `kind` is one of: `assessment`, `background_check`, `reference_check`,
* `urls` provided here are dummy URLs configured to return data for the integration to work for test purposes.

You can use our documentation to send this request with **Try It!** button, or use [Postman](https://www.postman.com/), cURL, or your HTTP-caller of choice.

<Image title="Screenshot 2022-10-05 at 16.51.29.png" alt={2954} align="center" src="https://files.readme.io/d185d28-before_sending_request.png">
  Before sending request
</Image>

<Image title="Image 2022-10-21 13-04-43.png" alt={2952} align="center" src="https://files.readme.io/620721e-after_sending_request.png">
  After sending request
</Image>

**Reading** [Concepts: Partner](https://docs.recruitee.com/reference/partners-api-concepts#partner)

## 3. Integrate

Visit **Marketplace** (<https://app.rc.recruitee.dev/#/marketplace/all>)

The newly created Partner will be available in the Marketplace. Click **Integrate**. Provide any token. Request to `partner.urls.validate_token` will be sent and, [upon successful response](https://docs.recruitee.com/reference/partners-api-concepts#urls), you will be integrated.

<Image align="center" src="https://files.readme.io/fdd080f-02_marketplace_search.png" />

<Image title="Screenshot 2022-10-05 at 17.00.52.png" alt={3600} align="center" width="100%" src="https://files.readme.io/2ec59b1-03_integrate_assessment.png">
  Click "Integrate"
</Image>

<Image alt="Paste token and Click &#x22;Integrate&#x22;" align="center" src="https://files.readme.io/75bf2e4-04_paste_token.png">
  Paste token and click "Integrate"
</Image>

<Image align="center" src="https://files.readme.io/375d32b-05_settings_after_integrating.png" />

**Reading** [Concepts - Promoted: false](https://docs.recruitee.com/reference/partners-api-concepts#promoted-false) · [Concepts - `validate_token`](https://docs.recruitee.com/reference/partners-api-concepts#validate_token)

## 4. Send candidate

Go to **Jobs** (<https://app.rc.recruitee.dev/#/offers>), open any Job and any Candidate. Click **More ▼** button at the top-right corner. Click **Send My Assessments tests**.

![](https://files.readme.io/aec7f4d-1.png)

Select test. This collection comes from your `partner.urls.tests` response.

![](https://files.readme.io/a5fc3e0-2.png)

Click **Send** to send the payload to your `partner.urls.send_candidate` endpoint.

![](https://files.readme.io/8c3f2b3-3.png)

[Upon successful response](https://docs.recruitee.com/reference/partners-api-concepts#urls), you will see a badge next to the candidate's name (it will look better with a logo) and a report at the bottom.

![](https://files.readme.io/afa98ae-4.png)

**Reading** [Concepts - `tests`](https://docs.recruitee.com/reference/partners-api-concepts#tests) · [Concepts - `send_candidate`](https://docs.recruitee.com/reference/partners-api-concepts#send_candidate)