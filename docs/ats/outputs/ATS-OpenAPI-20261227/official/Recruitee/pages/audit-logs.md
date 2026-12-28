---
updatedAt: 2026-11-20T14:28:11.000Z
agentTools:
  projectIndex: https://docs.recruitee.com/llms.txt
---

# Audit logs

This page presents the list of events available in audit logs as well as clarifying notes

<HTMLBlock>{`
<div></div>

<style>

.markdown-body .rdmd-table table {
  --table-text: black;
  }
</style>
`}</HTMLBlock>

<Table align={["left","left","left"]}>
  <thead>
    <tr>
      <th>
        Context
      </th>

      <th style={{ width: "46.1%" }}>
        Event
      </th>

      <th style={{ width: "36.3%" }}>
        Notes
      </th>
    </tr>
  </thead>

  <tbody>
    <tr>
      <td>
        Admin
      </td>

      <td>
        Superadmin created admin lock <br />Superadmin deleted admin lock
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Attachment
      </td>

      <td>
        Admin created attachment <br />Admin deleted attachment <br />Guest created attachment
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Billing
      </td>

      <td>
        Admin updated billing information <br />Admin updated subscription <br />Admin created subscription <br />Admin cancelled subscription <br />Admin reactivated subscription
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Brockmeyer
      </td>

      <td>
        Campaign created <br />Campaign status changed
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Candidate
      </td>

      <td>
        Candidate applied via email <br /> Candidate applied via careers site <br /> Candidate created from referral portal <br /> Admin created candidate <br /> Admin created candidate by copy <br /> Admin created candidate by file import <br /> Importer created candidate <br /> Admin updated candidate <br /> Admin deleted candidate <br /> Admin retrieved candidate <br /> Admin merged candidates <br /> Admin reset candidate photo <br /> Admin deleted candidate cv <br /> Admin updated candidate cv <br /> Admin changed candidate cv <br /> Admin viewed candidate <br /> Admin assigned admins to candidate <br /> Admin deassigned admins from candidate <br /> Admin followed candidate <br /> Admin unfollowed candidate <br /> Candidate cv parsed <br /> Triggered action failed <br /> Admin granted access to candidate <br /> Admin revoked access to candidate <br /> Admin anonymized candidates <br /> Admin deanonymized candidates <br /> Admin revealed candidates <br /> Admin enabled candidate anonymization feature <br /> Admin disabled candidate anonymization feature <br /> System deanonimzed candidates
      </td>

      <td>
        **Ad**min viewed candidate Information about users accessing data is not logged in Audit logs. The event designated as Admin viewed candidate represents a situation when there is a new candidate in Recruitee, with a "new" badge displayed, which is represented as a "viewed: false" flag on his record. The first admin who opens the profile will update a "viewed" flag on the backend from "false" to "true". Therefore, the audit log presents information about the first admin accessing the candidate. We maintain audit logs to be able to track changes to the data - it is not used to track data access.
      </td>
    </tr>

    <tr>
      <td>
        Careers
      </td>

      <td>
        Admin updated terms <br /> Admin updated settings <br /> Admin deleted past subdomain
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Company
      </td>

      <td>
        Admin created company <br /> Admin updated company <br /> Admin left company <br /> Admin created invitation <br /> Admin deleted invitation <br /> Admin resent invitation <br /> System created SSO invitation <br /> Admin updated membership <br /> Admin deleted membership <br /> Admin assigned admin to offers <br /> Admin unassigned admin from offers <br /> Admin created role <br /> Admin duplicated role <br /> Admin updated role <br /> Admin deleted role <br /> Admin created deletion request <br /> Admin created primary contact <br /> Admin changed primary contact <br /> System created membership <br /> System deleted membership <br /> System reactivated membership
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Consent
      </td>

      <td>
        Admin granted sign in consent <br /> Admin revoked sign in consent
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Container
      </td>

      <td>
        Admin created container <br /> Admin updated container <br /> Admin deleted container <br /> Admin sent share links
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Custom fields
      </td>

      <td>
        Admin created candidate field <br /> Admin updated candidate field <br /> Admin deleted candidate field <br /> Admin created field <br /> Admin updated field <br /> Candidate field visibility changed
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        EEO
      </td>

      <td>
        Admin updated company settings <br /> Admin updated job settings <br /> Admin created data request <br /> Candidate completed data request <br /> Candidate skipped data request <br /> Data request link sent
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        GDPR
      </td>

      <td>
        Admin changed configuration <br /> Admin updated candidates custom expires at <br /> Admin completed request <br /> Candidate created request <br /> Candidate accepted retention period <br /> Candidate declined retention period <br /> Candidate deleted <br /> Consent status updated <br /> Consent link sent
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Import
      </td>

      <td>
        Admin finished import <br /> Admin reverted import <br /> Admin deleted import
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Intelligence
      </td>

      <td>
        Admin updated company settings <br />Admin enabled offer screening <br />Admin disabled offer screening <br />Admin edited offer screening criteria <br />Screening completed  <br /> Screening failed  <br /> Admin overwrote screening result  <br /> Admin enabled offer matching <br /> Admin disabled offer matching <br /> Matching generation started <br /> Matching generation completed <br /> Matching generation failed <br /> Admin dismissed candidate matching <br /> Admin assigned candidate matching <br />Admin overwrote evaluation insight
        Admin overwrote evaluation summary
        Admin overwrote question summary
        Admin refreshed evaluation summary
        Admin refreshed question summary
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Interview
      </td>

      <td>
        Admin scheduled event <br /> Admin updated event <br /> Admin deleted event <br /> Admin rescheduled event <br /> Admin assigned admins to event <br /> Admin unassigned admins from event <br /> Admin filled result <br /> Admin updated result <br /> Admin deleted result <br /> Admin requested results <br /> Admin dismissed result requests <br /> Admin reverted result request <br /> Admin dismissed result request <br /> Admin deleted result request <br /> Guest filled result <br /> Guest updated result <br /> Guest deleted result `API only`<br /> Admin created result request link <br /> Result request link is created <br /> Admin created event request link <br /> Event request link is created <br /> Admin deleted request link <br /> Candidate filled result <br /> Candidate scheduled event <br /> Triggered action failed <br /> Admin created template <br /> Admin duplicated template <br /> Admin updated template <br /> Admin deleted template <br /> System changed video provider<br />Admin assigned interview template to offer<br />Admin removed interview template from offer<br />Admin assigned interview template to offer template<br />Admin removed interview template from offer template
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Language
      </td>

      <td>
        Settings created for company <br /> Settings updated for company <br /> Language created for company <br /> Language updated for company <br /> Language deleted for company
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        LinkedIn
      </td>

      <td>
        Admin enabled integration <br /> Admin disabled integration
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Location
      </td>

      <td>
        Admin created location <br /> Admin updated location <br /> Admin deleted location <br /> Admin archived location <br /> Admin retrieved location <br /> Admin duplicated location <br /> Admin merged locations
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Mailbox
      </td>

      <td>
        Admin archived thread <br /> Admin archived threads `API only`<br /> Admin unarchived thread <br /> Admin unarchived threads `API only`<br /> Admin read threads <br /> Admin unread threads <br /> Admin pinned thread to candidate <br /> Admin converted thread to candidate <br /> Admin converted attachment to candidate <br /> Admin deleted thread <br /> Admin deleted message <br /> Admin scheduled deliveries <br /> Application confirmation scheduled for delivery <br /> Candidate interview invite scheduled for delivery <br /> Interviewers interview invite scheduled for delivery <br /> Message rescheduled for delivery <br /> Message updated <br /> Triggered action failed <br /> Admin created email template <br /> Admin updated email template <br /> Admin duplicated email template <br /> Admin deleted email template <br /> Admin created event invitation template <br /> Admin updated event invitation template <br /> Admin duplicated event invitation template <br /> Admin deleted event invitation template <br /> Email provider created <br /> Email provider updated <br /> Email provider toggled <br /> System disconnected email provider <br /> Admin created auto reply template <br /> Admin updated auto reply template <br /> Admin duplicated auto reply template <br /> Admin set default auto reply template <br /> Admin unset default auto reply template `API only`<br /> Admin deleted auto reply template
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Note
      </td>

      <td>
        Admin created note <br /> Admin updated note <br /> Admin deleted note <br /> Admin pinned note <br /> Admin unpinned note <br /> Admin updated note checklist <br /> Admin changed note visibility <br /> Admin mentioned admins <br /> Guest created note <br /> Guest updated note `API only`<br /> Guest deleted note `API only`
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Offer
      </td>

      <td>
        Admin created offer <br /> Admin updated offer <br /> Admin deleted offer <br /> Admin duplicated offer <br /> Admin changed offer status <br /> Admin published offer <br /> Admin unpublished offer <br /> Admin closed offer <br /> Admin archived offer <br /> Admin unarchived offer <br /> Admin set offer as draft <br /> Admin changed job scheduler <br /> Offer automatically published <br /> Offer automatically closed <br /> Offer failed to automatically published <br /> Offer submitted to job boards <br /> Admin assigned admins to offer <br /> Admin unassigned admins from offer <br /> Admin assigned fieldset to offer <br /> Admin unassigned fieldset from offer <br /> Admin saved custom fieldset as template <br /> Admin followed offer <br /> Admin unfollowed offer <br /> Admin created open question <br /> Admin updated open question <br /> Admin deleted open question <br /> Admin updated open question visibility <br /> Admin created open question template <br /> Admin deleted open question template <br /> Admin updated open question template <br /> Admin duplicated open question template <br /> Admin saved custom open question template as template <br /> Admin created departments <br /> Admin updated department <br /> Admin deleted departments <br /> Admin merged departments <br /> Admin assigned auto reply template to offer <br /> Admin unassigned auto reply template from offer `API only`<br /> Admin saved custom auto reply template as template <br /> Admin assigned open question template to offer <br /> Admin unassigned open question template from offer <br /> Admin set default open question template <br /> Admin unset default open question template <br /> Admin saved custom pipeline template as template <br /> Admin created custom pipeline template <br /> Admin assigned pipeline template to offer <br /> Admin saved custom referral template as template <br /> Admin updated locations in offer <br /> Admin inserted data from job template <br /> Admin created job template <br /> Admin deleted job template <br /> Admin duplicated job template <br /> Admin updated job template
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Offer letters
      </td>

      <td>
        Admin created offer letter <br /> Admin updated offer letter <br /> Admin deleted offer letter <br /> Admin sent offer letter
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Offer letter templates
      </td>

      <td>
        Admin created offer letter template <br /> Admin updated offer letter template <br /> Admin deleted offer letter template
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Pipeline
      </td>

      <td>
        Admin disqualified candidate <br /> Admin requalified candidate <br /> Admin changed candidate stage <br /> Admin changed candidate offer `API only`<br /> Admin assigned candidate to offer <br /> Admin assigned offer to new candidate <br /> Admin created pipeline template <br /> Admin updated pipeline template <br /> Admin duplicated pipeline template <br /> Admin set default pipeline template <br /> Admin deassigned candidate from offer <br /> Admin created stage <br /> Admin updated stage <br /> Admin updated stage time limit <br /> Admin deleted stage <br /> Admin updated default disqualify reason <br /> Admin created default disqualify reason <br /> Admin deleted default disqualify reason <br /> Admin deleted pipeline template <br /> Admin assigned work location to placement <br /> Admin updated locations in placement <br /> Candidate gone overdue
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Position
      </td>

      <td>
        Admin created position
        Admin updated position
        Admin deleted position<br />Admin assigned position to offer  <br /> Admin changed position on offer  <br /> Admin removed position from offer  <br /> Admin assigned position to offer template  <br /> Admin changed position on offer template  <br /> Admin removed position from offer template  <br />
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Referral admin
      </td>

      <td>
        Admin updated program <br /> Admin enabled program <br /> Admin disabled program <br /> Admin created reward <br /> Admin updated reward <br /> Admin deleted reward <br /> Admin sent invitations <br /> Admin updated conditions <br /> Admin enabled referrals for offer <br /> Admin disabled referrals for offer <br /> Admin assigned reward to offer <br /> Admin unassigned reward from offer <br /> Admin updated terms <br /> Admin deleted referrer <br /> Admin set default template <br /> Admin unset default template <br /> System marked applications as claimed <br /> System marked applications as process complete <br /> Admin reopened application <br /> Admin accepted application <br /> Admin rejected application
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Referral portal
      </td>

      <td>
        Referrer signed up <br /> Referrer updated program <br /> Referrer added application
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Requisition Approvals
      </td>

      <td>
        Admin created requisition <br /> Admin updated requisition <br /> Admin deleted requisition <br /> Admin duplicated requisition <br /> Admin archived requisition <br /> Admin retrieved requisition <br /> Requisition status changed <br /> Requisition step started <br /> Admin assigned admin to requisitions <br /> Admin unassigned admin from requisitions <br /> Admin followed requisition <br /> Admin unfollowed requisition <br /> Admin canceled approval request <br /> Admin created approver decision <br /> Admin approved requisition <br /> Admin rejected requisition <br /> Admin sent approver decision reminder <br /> Admin updated approvers in requisition <br /> Admin assigned requisition to offer <br /> Admin unassigned requisition from offer <br /> Admin created approval flow <br /> Admin deleted approval flow <br /> Admin updated approval flow <br /> Admin updated form <br /> Admin updated locations in requisition <br /> Admin updated settings <br /> Offer automatically created from requisition
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Search
      </td>

      <td>
        Admin exported candidates
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Taggings
      </td>

      <td>
        Admin created candidate tags <br /> Admin updated candidate tag <br /> Admin deleted candidate tags <br /> Admin merged candidate tags <br /> Admin added tags to candidate <br /> Admin removed tags from candidate <br /> Admin created offer tags <br /> Admin updated offer tags <br /> Admin deleted offer tags <br /> Admin merged offer tags <br /> Admin added tags to offer <br /> Admin removed tags from offer
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Task
      </td>

      <td>
        Admin created task <br /> Admin updated task <br /> Admin completed task <br /> Admin deleted task <br /> Admin assigned admins to task <br /> Admin unassigned admins from task <br /> Triggered action failed
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Texting
      </td>

      <td>
        Admin added texting consent <br /> Admin created campaign request <br /> Admin created text message <br /> Admin deleted phone number for texting <br /> Admin deleted text message <br /> Admin disabled texting <br /> Admin enabled texting <br /> Admin registered phone number for texting <br /> Admin scheduled text message <br /> Admin sent text message <br /> Admin withdrawn texting consent <br /> Candidate granted texting consent <br /> Candidate sent text message <br /> Candidate withdrew texting consent <br /> System deleted texting campaign <br /> System finished phone deletion task
      </td>

      <td>

      </td>
    </tr>

    <tr>
      <td>
        Workflow automation
      </td>

      <td>
        Admin created automation <br /> Admin updated automation <br /> Admin deleted automation <br /> Admin deleted automation from offer <br /> Admin deleted automation from offer template <br /> Admin granted access to candidate <br /> Admin revoked access to candidate <br />
      </td>

      <td>

      </td>
    </tr>
  </tbody>
</Table>