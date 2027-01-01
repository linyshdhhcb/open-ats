package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class EvaluationAccessPostgresTest extends InterviewPostgresFixture {
    @Test
    void independentRolesAndPrivateEvaluation() throws Exception {
        denied(submit(OTHER, "/interview/schedule", plan(OTHER)));
        rejected(schedule(plan(HR)));
        var scheduled = success(schedule(plan(OTHER)));
        assertEquals(0, success(page(BACKUP, company)).required("total").asInt());
        denied(page(OTHER, initializeNorth()));
        denied(perform(OTHER, get("/application/detail/{id}", application)));
        denied(perform(OTHER, get("/opening/detail/{id}", opening)));
        denied(result(BACKUP, attendance(scheduled)));
        denied(result(OTHER, attendance(scheduled)));
        assertFalse(row(OTHER).required("canAttend").asBoolean());
        var record = attendance(scheduled);
        var zone = java.time.ZoneId.of("Asia/Shanghai");
        var yesterday = java.time.LocalDate.now(zone).minusDays(1);
        var actual = yesterday.atTime(10, 0).atZone(zone).toInstant();
        record.put("actualAt", actual.toString());
        var present = success(result(HR, record));
        var rate = evaluation(present);
        denied(result(HR, rate));
        denied(result(BACKUP, rate));
        assertTrue(row(OTHER).required("canEvaluate").asBoolean());
        var replies = concurrently(() -> result(OTHER, rate), () -> result(OTHER, rate));
        var saved = success(replies.get(0));
        assertEquals(saved, success(replies.get(1)));
        assertEquals(saved, success(result(OTHER, rate)));
        var view = row(OTHER);
        assertEquals(NOTE, view.required("conclusion").asText());
        assertEquals(actual, Instant.parse(view.required("actualAt").asText()));
        assertEquals(yesterday.plusDays(1),
                Instant.parse(view.required("evaluatedAt").asText()).atZone(zone).toLocalDate());
        var summary = row(HR);
        assertTrue(summary.required("evaluated").asBoolean());
        assertFalse(summary.hasNonNull("conclusion"));
        assertFalse(summary.toString().contains(NOTE));
        var duplicate = evaluation(saved);
        duplicate.put("requestId", "second-rating");
        rejected(result(OTHER, duplicate));
        success(send(MANAGER, "revoke", revoke(interviewer, "stop-evaluating")));
        denied(page(OTHER, company));
        denied(result(OTHER, rate));
        counts(1, 1, 3);
    }

    @Test
    void dualRoleNeedsSeparateAssignment() throws Exception {
        var invalid = grant(company, "invalid-role");
        invalid.put("roleCode", "R09");
        invalid.put("actions", List.of("INTERVIEW_RESULT"));
        rejected(send(MANAGER, "grant", invalid)); // CONTACT is never an interviewer field.
        invalid.put("fields", List.of());
        invalid.put("actions", List.of("INTERVIEW_RESULT", "OPENING_READ"));
        rejected(send(MANAGER, "grant", invalid));
        invalid.put("actions", List.of("INTERVIEW_ATTENDANCE"));
        rejected(send(MANAGER, "grant", invalid));
        invalid.put("actions", List.of("INTERVIEW_RESULT"));
        invalid.put("employeeId", MANAGER);
        invalid.put("departmentId", EAST);
        rejected(send(MANAGER, "grant", invalid));
        rejected(schedule(plan(HR)));
        var separate = grantInterviewer(HR, true);
        var planned = success(schedule(plan(HR)));
        var attended = success(result(HR, attendance(planned)));
        var rate = evaluation(attended);
        success(result(HR, rate));
        assertEquals(NOTE, row(HR).required("conclusion").asText());
        success(send(MANAGER, "revoke", revoke(separate, "keep-owner-only")));
        denied(result(HR, rate));
        assertFalse(row(HR).hasNonNull("conclusion"));
        counts(1, 1, 3);
    }

    private JsonNode summary(long actor, JsonNode interview) throws Exception {
        return submit(actor, "/interview/reviewSummary", Map.of("interviewId", interview.required("interviewId").asLong()));
    }

    private Map<String, Object> review(JsonNode participant, String label, int score) {
        var body = evaluation(participant);
        body.put("score", score);
        body.put("conclusion", "shared-" + label);
        body.put("privateNote", "private-" + label);
        return body;
    }

    private Map<String, Object> panel() {
        var form = plan(OTHER);
        form.put("flowVersion",1);
        form.put("visitId", db.queryForObject(
                "SELECT visit_id FROM t_stage_visit WHERE application_id=? AND exited_at IS NULL", Long.class, application));
        return form;
    }

    @Test
    void applicantAndUnsubmittedOwnerCannotReadColleagueReview() throws Exception {
        grantInterviewer(HR,true);
        var form = panel();
        form.put("additionalScorers",List.of(HR));
        var scheduled = success(schedule(form));
        var present = success(result(HR,attendance(scheduled)));
        success(result(OTHER,review(present,"applicant-boundary",4)));
        denied(summary(HR,scheduled));
        var agenda = success(page(HR,company)).required("list");
        for (var item : agenda) assertFalse(item.required("canReadSummary").asBoolean());
        assertFalse(agenda.toString().contains("applicant-boundary"));
        seedPortalSession();
        try {
            var profile = success(portal("profile", Map.of()));
            assertTrue(profile.findValues("privateNote").isEmpty());
            assertTrue(profile.findValues("conclusion").isEmpty());
            assertFalse(profile.toString().contains("applicant-boundary"));
            var request = post("/interview/reviewSummary").header("X-Portal-Session","round-fixture")
                    .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(
                            Map.of("interviewId",scheduled.required("interviewId").asLong())));
            var response = json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
            rejected(response);
            assertFalse(response.toString().contains("applicant-boundary"));
        } finally {
            db.update("DELETE FROM t_portal_access WHERE application_id=?",application);
        }
    }

    private long publishInterviewForm(int revision) throws Exception {
        String route = "/application/forms/";
        var question = Map.of("key","ASSESS","type","SHORT","maxLength",100,"required",true,
                "label",Map.of("zh_CN","评估","zh_TW","評估","en_US","Assessment "+revision));
        var draft = success(submit(MANAGER,route+"save",Map.of("companyId",company,"kind","INTERVIEW","code","DEFAULT",
                "expectedRevision",revision-1,"requestId","save-"+revision,"definition",Map.of("fields",List.of(question)))));
        long id = draft.required("formRevisionId").asLong();
        success(submit(MANAGER,route+"publish",Map.of("companyId",company,"formRevisionId",id,
                "expectedVersion",1,"requestId","publish-"+revision)));
        return id;
    }

    @Test
    void frozenReviewForm() throws Exception {
        var approved = bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        approved.setConfigActions(List.of("FORM_READ","FORM_EDIT","FORM_PUBLISH"));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,401),(43001,402),(43001,403)");
        var id = publishInterviewForm(1);
        var form = panel();
        form.put("additionalScorers",List.of(BACKUP));
        var interview = success(schedule(form));
        success(result(HR,attendance(interview)));
        var first = review(row(OTHER),"first",4);
        rejected(result(OTHER,first));
        first.put("formRevisionId",id);
        first.put("formAnswers",Map.of("ASSESS","private assessment"));
        var saved = success(result(OTHER,first));
        assertEquals(saved,success(result(OTHER,first)));
        first.put("formAnswers",Map.of("ASSESS","changed"));
        rejected(result(OTHER,first));
        var nextId = publishInterviewForm(2);
        var second = review(row(BACKUP),"second",4);
        second.put("formRevisionId",nextId);
        second.put("formAnswers",Map.of("ASSESS","other assessment"));
        rejected(result(BACKUP,second));
        second.put("formRevisionId",id);
        success(result(BACKUP,second));
        assertTrue(row(OTHER).required("formAnswers").toString().contains("private assessment"));
        assertFalse(row(BACKUP).toString().contains("private assessment"));
        assertFalse(success(summary(HR,interview)).toString().contains("private assessment"));
        assertFalse(success(summary(BACKUP,interview)).toString().contains("private assessment"));
        var next = panel();
        next.put("requestId","second-round");
        next.put("roundNo",2);
        success(schedule(next));
        assertEquals(List.of(id,nextId),db.queryForList("SELECT form_revision_id FROM t_interview ORDER BY round_no",Long.class));
    }

    @Test
    void competingCorrectionsKeepOneRevision() throws Exception {
        var planned=success(schedule(panel()));
        success(result(HR,attendance(planned)));
        success(result(OTHER,review(row(OTHER),"first",3)));
        var latest=row(OTHER);
        var left=review(latest,"left",4);
        var right=review(latest,"right",5);
        left.put("correctionReason","recheck"); left.put("requestId","left");
        right.put("correctionReason","recheck"); right.put("requestId","right");
        var race=orderedWrites(()->result(OTHER,left),()->result(OTHER,right));
        rejected(race.get(1));
        assertEquals(1,count("SELECT count(*) FROM t_interview_evaluation WHERE score=4 AND jsonb_array_length(revisions)=1"));
    }

    @Test
    void draftCorrectionAndDefaultBlindness() throws Exception {
        var form=panel();
        form.put("additionalScorers",List.of(BACKUP));
        var scheduled=success(schedule(form));
        success(result(HR,attendance(scheduled)));
        var draft=review(row(OTHER),"temporary",3);
        draft.put("draft",true);
        draft.put("requestId","draft");
        success(result(OTHER,draft));
        assertTrue(row(OTHER).required("draft").toString().contains("temporary"));
        assertFalse(page(HR,company).toString().contains("temporary"));
        assertEquals(0,success(summary(HR,scheduled)).required("submittedCount").asInt());
        success(result(OTHER,review(row(OTHER),"first",3)));
        success(result(BACKUP,review(row(BACKUP),"second",5)));
        assertFalse(success(summary(BACKUP,scheduled)).toString().contains("shared-first"));
        var change=review(row(OTHER),"fixed",4);
        change.put("requestId","amend");
        change.put("correctionReason"," ");
        rejected(result(OTHER,change));
        change.put("correctionReason","reviewed");
        denied(result(BACKUP,change));
        success(result(OTHER,change));
        success(result(OTHER,change));
        assertEquals(1,count("SELECT count(*) FROM t_interview_evaluation WHERE score=4 AND revisions->0->>'score'='3' AND jsonb_array_length(revisions)=1"));
        var view=success(summary(HR,scheduled));
        assertTrue(view.toString().contains("shared-fixed"));
        assertEquals(3,view.required("corrections").get(0).required("previousScore").asInt());
        assertFalse(success(summary(BACKUP,scheduled)).toString().contains("shared-first"));
        assertFalse(view.toString().contains("private-"));
    }

    @Test
    void independentReviewVisibilityAndPrivacy() throws Exception {
        var form = panel();
        form.put("peerSharing",true);
        form.put("additionalScorers", List.of(BACKUP));
        var scheduled = success(schedule(form));
        success(result(HR,attendance(scheduled)));
        denied(summary(OTHER,scheduled));
        denied(summary(BACKUP,scheduled));
        var first = review(row(OTHER),"alpha",4);
        var invalidScore = new HashMap<>(first);
        invalidScore.put("score",6);
        rejected(result(OTHER,invalidScore));
        assertEquals(0,count("SELECT count(*) FROM t_interview_evaluation"));
        var saved = success(audited(OTHER, post("/interview/result").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(first)),null,"private-alpha","shared-alpha"));
        assertEquals(saved,success(result(OTHER,first)));
        var altered = new HashMap<>(first);
        altered.put("privateNote","different");
        rejected(result(OTHER,altered));
        denied(summary(BACKUP,scheduled));
        assertFalse(row(BACKUP).required("canReadSummary").asBoolean());
        var ownerView = success(summary(HR,scheduled));
        assertEquals(2,ownerView.required("scorerCount").asInt());
        assertEquals(1,ownerView.required("submittedCount").asInt());
        assertFalse(ownerView.toString().contains("shared-alpha"));
        assertTrue(ownerView.findValues("score").isEmpty());
        assertTrue(ownerView.findValues("privateNote").isEmpty());
        var ownView = success(summary(OTHER,scheduled));
        assertTrue(ownView.toString().contains("private-alpha"));
        success(result(BACKUP,review(row(BACKUP),"beta",2)));
        for (long actor : List.of(OTHER,BACKUP,HR)) {
            var view = success(audited(actor,post("/interview/reviewSummary").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsBytes(Map.of("interviewId",scheduled.get("interviewId").asLong()))),
                    null,"private-alpha","private-beta","shared-alpha","shared-beta"));
            assertEquals(2,view.required("submittedCount").asInt());
            assertTrue(view.toString().contains("shared-alpha") && view.toString().contains("shared-beta"));
            assertEquals(actor == OTHER,view.toString().contains("private-alpha"));
            assertEquals(actor == BACKUP,view.toString().contains("private-beta"));
            assertEquals(actor == HR ? 0 : 1,view.findValues("privateNote").size());
        }
        var another = candidate("outside-panel");
        var outside = plan(HR,another);
        outside.put("requestId","other-panel");
        grantInterviewer(HR,true);
        denied(summary(OTHER,success(schedule(outside))));
        success(send(MANAGER,"revoke",revoke(interviewer,"revoke-reviewed")));
        denied(summary(OTHER,scheduled));
    }

    @Test
    void observerAndUnscoredReviewBoundaries() throws Exception {
        var form = panel();
        form.put("observers", List.of(BACKUP));
        var scheduled = success(schedule(form));
        var present = success(result(HR,attendance(scheduled)));
        var noScore = evaluation(present);
        noScore.remove("score");
        rejected(result(OTHER,noScore));
        assertEquals(0,count("SELECT count(*) FROM t_interview_evaluation"));
        success(result(OTHER,evaluation(present)));
        // A stored conclusion without a score remains private even though new writes require a score.
        assertEquals(1, db.update("UPDATE t_interview_evaluation SET score=NULL"));
        denied(summary(BACKUP,scheduled));
        denied(result(BACKUP,review(row(BACKUP),"observer",4)));
        assertEquals(1,count("SELECT count(*) FROM t_interview_evaluation"));
        var ownerView = success(summary(HR,scheduled));
        assertEquals(1,ownerView.required("scorerCount").asInt());
        assertFalse(ownerView.toString().contains(NOTE));
        assertTrue(ownerView.findValues("score").isEmpty());
        var ownView = success(summary(OTHER,scheduled));
        assertTrue(ownView.toString().contains(NOTE));
        assertTrue(ownView.findValues("score").isEmpty());
        assertTrue(ownView.findValues("legacy").isEmpty());
    }

    @Test
    void observerOwnerCannotReadOtherScores() throws Exception {
        grantInterviewer(HR,true);
        var form = panel();
        form.put("observers",List.of(HR));
        var scheduled = success(schedule(form));
        var present = success(result(HR,attendance(scheduled)));
        success(result(OTHER,review(present,"hidden",4)));
        denied(summary(HR,scheduled));
        assertFalse(success(page(HR,company)).toString().contains("shared-hidden"));
    }

    @Test
    void pendingAndAbsentAreNotEvaluations() throws Exception {
        var planned = success(schedule(plan(BACKUP)));
        var pending = row(BACKUP);
        assertEquals("PENDING", pending.required("attendance").asText());
        assertFalse(pending.required("canEvaluate").asBoolean());
        rejected(result(BACKUP, evaluation(planned)));
        var command = attendance(planned);
        command.put("actualAt", "2999-01-01T00:00:00Z");
        rejected(result(BACKUP, command));
        command.put("attendance", "ABSENT");
        command.put("actualAt", ACTUAL);
        rejected(result(BACKUP, command));
        command.remove("actualAt");
        var absent = success(result(BACKUP, command));
        rejected(result(BACKUP, evaluation(absent)));
        var view = row(BACKUP);
        assertEquals("ABSENT", view.required("attendance").asText());
        assertFalse(view.hasNonNull("actualAt"));
        assertFalse(view.required("evaluated").asBoolean());
        assertFalse(view.hasNonNull("conclusion"));
        counts(1, 0, 2);
    }

    @Test
    void mixedCommandsAreAtomic() throws Exception {
        var planned = success(schedule(plan(BACKUP)));
        var command = attendance(planned);
        command.put("conclusion", NOTE);
        rejected(result(HR, command));
        command.put("conclusion", null);
        rejected(result(BACKUP, command));
        assertEquals("PENDING", row(BACKUP).required("attendance").asText());
        counts(1, 0, 1);
        var clean = attendance(planned);
        var replies = concurrently(() -> result(HR, clean), () -> result(BACKUP, clean));
        assertEquals(1, replies.stream().filter(reply -> reply.required("code").asInt() == 0).count());
        var present = row(BACKUP);
        assertEquals("PRESENT", present.required("attendance").asText());
        var invalid = evaluation(present);
        invalid.put("attendance", "ABSENT");
        rejected(result(BACKUP, invalid));
        invalid.remove("attendance");
        invalid.put("actualAt", null);
        rejected(result(BACKUP, invalid));
        counts(1, 0, 2);
    }

    @Test
    void receiptFailureRollsBack() throws Exception {
        db.execute("ALTER TABLE t_interview_receipt ADD CONSTRAINT fixture_no_plan CHECK (request_id <> 'plan')");
        try {
            rejected(schedule(plan(OTHER)));
            counts(0, 0, 0);
        } finally {
            db.execute("ALTER TABLE t_interview_receipt DROP CONSTRAINT fixture_no_plan");
        }
        success(schedule(plan(OTHER)));
        counts(1, 0, 1);
    }

    @Test
    void auditExcludesInterviewConclusionOnSubmissionAndReview() throws Exception {
        var scheduled = success(schedule(plan(OTHER)));
        var present = success(result(HR, attendance(scheduled)));
        var payload = json.writeValueAsBytes(evaluation(present));
        denied(audited(BACKUP, post("/interview/result").contentType(MediaType.APPLICATION_JSON)
                .content(payload), null, NOTE));
        success(audited(OTHER, post("/interview/result").contentType(MediaType.APPLICATION_JSON)
                .content(payload), null, NOTE));
        var view = success(audited(OTHER, post("/interview/queryPage").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("companyId", company, "pageNum", 1, "pageSize", 10))),
                null, NOTE));
        assertEquals(NOTE, view.required("list").get(0).required("conclusion").asText());
        assertFalse(row(HR).hasNonNull("conclusion"));
    }
}
