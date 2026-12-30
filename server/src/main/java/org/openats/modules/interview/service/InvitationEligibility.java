package org.openats.modules.interview.service;

import lombok.RequiredArgsConstructor;
import org.openats.modules.interview.mapper.InterviewMapper;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InvitationEligibility {
    private final InterviewMapper mapper;
    private final OpeningAccess recruiting;
    private final EmployeeDirectory directory;
    private final EmployeeAccess permissions;

    /** Internal only. Never persist or serialize the address in a preview, receipt or audit event. */
    public record Recipient(Long applicationId, Long accessId, Long consentId, Long version,
                            Integer roundNo, String address, String exclusion) {
        @Override public String toString() { return "Invitation recipient [redacted]"; }
    }

    public boolean lock(Long company) {
        return mapper.lockInvitationCompany(company)!=null;
    }

    private java.util.List<OpeningAccess.Grant> grants(Long company, Long actor) {
        if (company==null || actor==null) return java.util.List.of();
        var menu = permissions.permitted(directory.findById(actor));
        if (!menu.test("interview:invite") || !menu.test("interview:schedule") || !menu.test("interview:query"))
            return java.util.List.of();
        return recruiting.grants(company,actor).stream().filter(g -> !g.manager()
                && g.actions().containsAll(InterviewService.SCHEDULER) && g.fields().contains("CONTACT")).toList();
    }

    public boolean allowedCompany(Long company, Long actor) {
        return !grants(company,actor).isEmpty();
    }

    public Recipient lookup(Long company, Long actor, Long interviewId) {
        var scope = grants(company,actor);
        if (interviewId==null || scope.isEmpty()) return null;
        var row = mapper.invitationSubject(company,actor,interviewId);
        if (row==null || scope.stream().noneMatch(g -> row.assignmentId().equals(g.id())
                && g.permits(row.departmentId(),"INTERVIEW_SCHEDULE")
                && (!row.confidential() || g.actions().contains("OPENING_CONFIDENTIAL_READ")))) return null;
        var id = row.applicationId();
        if (!mapper.awaitingBooking(id,interviewId))
            return new Recipient(id,null,null,row.version(),row.roundNo(),null,"NOT_BOOKABLE");
        var contact = mapper.verifiedContact(company,id);
        if (contact==null) return new Recipient(id,null,null,row.version(),row.roundNo(),null,"NO_CONTACT");
        return new Recipient(id,contact.accessId(),contact.consentId(),row.version(),row.roundNo(),contact.address(),null);
    }
}
