---
updatedAt: 2025-06-10T22:33:11.000Z
agentTools:
  projectIndex: https://workable.readme.io/llms.txt
---

# Getting started

API access to your recruiting data

Need to display your positions in different ways, or to extract additional information from your [Workable](https://www.workable.com) account? We provide you with an API that gives you full control over your data.

The Workable API can be used in the following ways:

* Extract information about your:
  * [account](https://workable.readme.io/reference/accounts)
  * [hiring members](https://workable.readme.io/reference/members) and [recruiters](https://workable.readme.io/docs/recruiters)
  * [pipeline stages](https://workable.readme.io/reference/stages)
  * [jobs](https://workable.readme.io/reference/jobs) and [questions](https://workable.readme.io/reference/job-questions)
  * scheduled [events](https://workable.readme.io/reference/events)
  * [job's](https://workable.readme.io/reference/job-activities) and/or [candidate's](https://workable.readme.io/reference/candidate-activities) activity
* Manage your candidates by:
  * Fetching [candidates](https://workable.readme.io/reference/job-candidates-index)
  * Extracting detail [candidate](https://workable.readme.io/reference/job-candidates-show) info
  * [Creating candidates](https://workable.readme.io/reference/job-candidates-create)
  * [Updating candidates](https://workable.readme.io/reference/update-candidate)
  * Execute various actions on candidates e.g. [copy](https://workable.readme.io/docs/copy-candidate), [relocate](https://workable.readme.io/reference/relocate-candidates) or [disqualify](https://workable.readme.io/reference/disqualify-candidate)
  * Adding [comments](https://workable.readme.io/reference/comment-on-candidate) or [ratings](https://workable.readme.io/reference/rate-candidate)
* Manage your employees by:
  * Listing your [/employees](https://workable.readme.io/reference/employees)
  * Getting information about a specific [/employees/:id](https://workable.readme.io/reference/employeesid)
  * Creating a specific [/employees](https://workable.readme.io/reference/employees)
  * Updating a specific [/employees/:id](https://workable.readme.io/reference/update-employee)
  * Getting documents about a specific employee [/employees/:id/documents](https://workable.readme.io/reference/employeesiddocuments)
  * Creating documents for a specific employee [/employees/:id/documents](https://workable.readme.io/reference/employeesiddocuments-1)
* Retrieve information about your account by:
  * Listing your [/departments](https://workable.readme.io/reference/departments)
  * Listing your [/work\_schedules](https://workable.readme.io/reference/work_schedules)
  * Listing your [/employee\_fields](https://workable.readme.io/reference/employee_fields)
  * Listing your configured [/legal\_entities](https://workable.readme.io/reference/legal_entities)

Currently we do not support the following:

* Viewing candidates in the Talent pool

> 🚧 Notes
>
> * Workable does not support Cross-Origin Resource Sharing (CORS)
> * The resource IDs exposed in the API are not the same as in the application for non-disclosure reasons

## Generate an API access token

This guide shows how to generate an API access token for your Workable account.

To start, open the drop-down menu on the top right of your screen and select “Integrations” or press [here](https://www.workable.com/backend/account/integrations):

<Image align="center" src="https://files.readme.io/608f533-Screenshot_2023-12-12_at_4.15.55_PM.png" />

Now click on the “Generate new token” button:

<Image align="center" src="https://files.readme.io/03fb4da-Screenshot_2023-12-12_at_4.17.22_PM.png" />

Once you click the generate button, you’ll see the Generate API token form where you should specify the relevant scopes for your use case:

<Image align="center" src="https://files.readme.io/4943edf-Screenshot_2023-12-12_at_4.18.15_PM.png" />

> 🚧 There are some scopes like the `r_employees` scope, grant access to confidential employee data.

> 🚧 It is imperative to securely store a copy of the token upon generation, as it will be displayed only a single time. In the event that the token is not securely stored, it is advisable to generate a new one.

For more information on selecting scopes please refer to [this](https://help.workable.com/hc/en-us/articles/115015785428).

If you're using Mac OS X or Linux, test it on the spot just by typing the following command in your terminal window (remember to replace the ‘account subdomain’):

```shell
curl -H "Authorization:Bearer <ACCESS TOKEN>" 
     https://<account subdomain>.workable.com/spi/v3/jobs
```

You will also need the account subdomain which you can find in the company profile settings page:

![](https://files.readme.io/6b1bcd3-Screenshot_2022-08-11_at_12.34.55_PM.png "Screenshot 2022-08-11 at 12.34.55 PM.png")

> ❗️ Revoking The Access Token
>
> Be aware that you can revoke this access token anytime, but if you decide to proceed, every script or application that accesses the Workable API through this token will stop functioning. To keep things running smoothly after revoking your current token, you will have to generate a new access token and update every script or application bound to the previous one.