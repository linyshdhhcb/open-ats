package org.openats.modules.recruiting.service;

import jakarta.validation.constraints.Size;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties.Approval;
import org.openats.modules.recruiting.dto.RecruitingGrantDTO;

import static org.junit.jupiter.api.Assertions.*;

class RecruitingRolePolicyTest {
    @Test
    void roleChoicesAreIntersectedWithCompanyApproval() throws ReflectiveOperationException {
        var approval = new Approval();
        approval.setActions(List.of("OPENING_READ", "INTERVIEW_ATTENDANCE", "APPLICATION_MIGRATE",
                "PRIVACY_EXECUTE", "OFFER_APPROVE", "TRANSFER_EXPORT", "FORM_EDIT", "UNKNOWN"));
        approval.setFields(List.of("CONTACT", "SALARY", "OTHER"));
        assertEquals(List.of("APPLICATION_MIGRATE", "INTERVIEW_ATTENDANCE", "OPENING_READ", "TRANSFER_EXPORT"),
                RecruitingRolePolicy.actions("R04", approval));
        assertEquals(List.of("OPENING_READ", "PRIVACY_EXECUTE", "TRANSFER_EXPORT"),
                RecruitingRolePolicy.actions("R03", approval));
        assertEquals(List.of("OFFER_APPROVE"), RecruitingRolePolicy.actions("R11", approval));
        assertEquals(List.of("SALARY"), RecruitingRolePolicy.fields("R11", approval));
        assertTrue(RecruitingRolePolicy.actions("R09", approval).isEmpty());
        assertTrue(RecruitingRolePolicy.fields("R09", approval).isEmpty());
        assertTrue(RecruitingRolePolicy.actions("R02", approval).isEmpty());
        assertEquals("application:formEdit", RecruitingRolePolicy.CONFIG_PERMISSIONS.get("FORM_EDIT"));
        assertEquals(52, RecruitingGrantDTO.class.getDeclaredField("actions").getAnnotation(Size.class).max());
        assertEquals(2, RecruitingGrantDTO.class.getDeclaredField("fields").getAnnotation(Size.class).max());
    }

    @Test
    void fieldPickerHidesUnusableFieldsWithoutChangingCompanyApproval() {
        var approved = new Approval();
        approved.setFields(List.of("SALARY", "CONTACT"));
        approved.setActions(List.of("FORM_PUBLISH", "UNKNOWN"));
        for (var role : List.of("R03", "R04", "R09", "R11")) {
            assertTrue(RecruitingRolePolicy.actions(role, approved).isEmpty());
            assertTrue(RecruitingRolePolicy.fields(role, approved).isEmpty());
            assertFalse(RecruitingRolePolicy.allowed(role, 4L, List.of(), List.of("SALARY"), approved));
        }
        approved.setActions(List.of("OPENING_READ"));
        assertEquals(List.of("CONTACT", "SALARY"), RecruitingRolePolicy.fields("R04", approved));
        assertTrue(RecruitingRolePolicy.fields("R11", approved).isEmpty());
        assertTrue(RecruitingRolePolicy.allowed("R04", 4L, List.of("OPENING_READ"), List.of("CONTACT"), approved));
        assertEquals(List.of("SALARY", "CONTACT"), approved.getFields());
    }

    @Test
    void specialActionsStillRequirePersonalAuthorization() {
        var approval = new Approval();
        approval.setActions(List.of("PRIVACY_EXECUTE", "TRANSFER_EXPORT", "INTERVIEW_RESULT", "OFFER_APPROVE"));
        approval.setManagerEmployeeIds(List.of(5L));
        approval.setFields(List.of("CONTACT", "SALARY"));
        var privacy = List.of("PRIVACY_EXECUTE");
        assertFalse(RecruitingRolePolicy.allowed("R03", 5L, privacy, List.of(), approval));
        approval.setPrivacyEmployeeIds(List.of(5L));
        assertTrue(RecruitingRolePolicy.allowed("R03", 5L, privacy, List.of(), approval));
        assertFalse(RecruitingRolePolicy.allowed("R04", 5L, privacy, List.of(), approval));
        var transfer = List.of("TRANSFER_EXPORT");
        approval.setTransferEmployeeIds(List.of(6L));
        assertFalse(RecruitingRolePolicy.allowed("R04", 6L, transfer, List.of(), approval));
        approval.setTransferRecipient("TEST-REF");
        assertTrue(RecruitingRolePolicy.allowed("R04", 6L, transfer, List.of(), approval));
        assertFalse(RecruitingRolePolicy.allowed("R04", 5L, transfer, List.of(), approval));
        approval.setInterviewerEmployeeIds(List.of(7L));
        assertTrue(RecruitingRolePolicy.allowed("R09", 7L, List.of("INTERVIEW_RESULT"), List.of(), approval));
        assertFalse(RecruitingRolePolicy.allowed("R09", 7L, List.of("INTERVIEW_RESULT"), List.of("CONTACT"), approval));
        approval.setApproverEmployeeIds(List.of(8L));
        assertFalse(RecruitingRolePolicy.allowed("R11", 8L, List.of("OFFER_APPROVE"), List.of(), approval));
        assertTrue(RecruitingRolePolicy.allowed("R11", 8L, List.of("OFFER_APPROVE"), List.of("SALARY"), approval));
    }
}
