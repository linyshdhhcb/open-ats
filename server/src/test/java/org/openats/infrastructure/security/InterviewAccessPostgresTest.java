package org.openats.infrastructure.security;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class InterviewAccessPostgresTest extends InterviewPostgresFixture {
    @Test
    void baselineRejectsMissingOrAmbiguousInterviewVisit() throws Exception {
        success(schedule(plan(OTHER)));
        assertEquals(1L, baseline(company).get("interviews"));
        assertEquals(0L, baseline(company).get("mapping_errors"));
        withRolledBackFixture(() -> {
            assertEquals(1, db.update("""
                    INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,exited_at,entered_by)
                    SELECT company_id,application_id,stage,entered_at,entered_at,entered_by
                    FROM t_stage_visit WHERE application_id=? AND stage='INTERVIEW'
                    """, application));
            assertEquals(1L, baseline(company).get("interview_errors"));
            assertEquals(2, db.update("""
                    UPDATE t_stage_visit SET stage='SCREENING' WHERE application_id=? AND stage='INTERVIEW'
                    """, application));
            assertEquals(1L, baseline(company).get("interview_errors"));
            assertEquals(1L, baseline(company).get("flow_errors"));
        });
        assertEquals(0L, baseline(company).get("mapping_errors"));
    }

    @Test
    void booking() throws Exception {
        var booking = bean(org.openats.modules.application.api.Booking.class);
        long another = candidate("second-booking");
        for (long id : List.of(application,another)) {
            var form = plan(OTHER,id);
            form.put("requestId","slots-"+id);
            form.put("startLocal","2038-03-01T10:00:00");
            form.put("endLocal","2038-03-01T11:00:00");
            form.remove("startOffset");
            form.remove("endOffset");
            form.put("alternatives",List.of("2038-03-02T10:00:00","2038-03-03T10:00:00"));
            success(schedule(form));
        }
        var one = booking.options(application);
        var two = booking.options(another);
        assertEquals(3,one.size());
        assertFalse(booking.choose(application,two.get(0).optionId(),null));
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var results = pool.<Boolean>invokeAll(List.of(
                () -> booking.choose(application,one.get(0).optionId(),null),
                () -> booking.choose(another,two.get(0).optionId(),null)));
            boolean won = results.get(0).get();
            assertNotEquals(won,results.get(1).get());
            var options = won ? two : one;
            long loser = won ? another : application;
            assertTrue(booking.choose(loser,options.get(1).optionId(),null));
            assertFalse(booking.choose(loser,options.get(0).optionId(),options.get(1).optionId()));
            assertTrue(booking.options(loser).get(1).selected());
            assertTrue(booking.choose(loser,options.get(2).optionId(),options.get(1).optionId()));
            var selected = booking.options(loser).get(2);
            assertTrue(selected.selected());
            assertFalse(booking.cancelSelected(won ? application : another, selected.optionId(), selected.arrangementVersion()));
            assertFalse(booking.cancelSelected(loser, selected.optionId(), selected.arrangementVersion()-1));
            assertFalse(booking.cancelSelected(loser, options.get(1).optionId(), selected.arrangementVersion()));
            assertTrue(booking.cancelSelected(loser, selected.optionId(), selected.arrangementVersion()));
            assertTrue(booking.options(loser).isEmpty());
            assertTrue(booking.cancelledRounds(loser).contains(selected.roundNo()));
            assertFalse(booking.cancelSelected(loser, selected.optionId(), selected.arrangementVersion()));
            assertFalse(booking.options(won ? application : another).isEmpty());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void scoredInterviewAndFutureBookingStayIndependent() throws Exception {
        var scored = success(schedule(plan(OTHER)));
        var present = success(result(HR, attendance(scored)));
        success(result(OTHER, evaluation(present)));
        long upcoming = candidate("future");
        var form = plan(BACKUP,upcoming);
        form.put("requestId", "future");
        form.put("startLocal", "2038-03-01T10:00:00");
        form.put("endLocal", "2038-03-01T11:00:00");
        form.remove("startOffset");
        form.remove("endOffset");
        form.put("alternatives", List.of("2038-03-02T10:00:00"));
        success(schedule(form));
        var booking = bean(org.openats.modules.application.api.Booking.class);
        var options = booking.options(upcoming);
        assertTrue(booking.choose(upcoming, options.get(0).optionId(), null));
        assertTrue(booking.choose(upcoming, options.get(1).optionId(), options.get(0).optionId()));
        assertEquals(NOTE, row(OTHER).required("conclusion").asText());
        assertEquals(2, db.queryForObject("select count(*) from t_application", Integer.class));
        assertEquals(2, count("SELECT count(*) FROM t_interview"));
        assertEquals(1, count("SELECT count(*) FROM t_interview_evaluation WHERE score=4"));
        assertEquals(1, count("SELECT count(*) FROM t_interview_option WHERE selected_at IS NOT NULL"));
    }

    @Test
    void workbenchCalendarFollowsConfirmedRoundsAndRevocation() throws Exception {
        var first = futureRound(application,1,1);
        var second = futureRound(application,2,2);
        var booking = bean(org.openats.modules.application.api.Booking.class);
        var options = booking.options(application);
        var search = new HashMap<String,Object>(Map.of("scope","MINE","kind","INTERVIEW","companyId",company,
                "pageNum",1,"pageSize",1,"from","2038-10-01T00:00:00Z","to","2038-11-01T00:00:00Z"));
        String route = "/workbench/queryPage";
        assertEquals(0,success(submit(OTHER,route,search)).required("total").asInt());
        assertTrue(booking.choose(application,options.get(0).optionId(),null,1L));
        assertTrue(booking.choose(application,options.get(2).optionId(),null,1L));
        search.put("keyword","Analyst");
        var both = success(submit(OTHER,route,search));
        assertEquals(2,both.required("total").asInt());
        assertEquals(1,both.required("list").size());
        assertEquals(2,both.required("calendar").size());
        assertEquals(2,both.required("counts").required("pending").asInt());
        assertFalse(both.toString().contains("private@example.invalid"));
        var key = both.required("list").get(0).required("itemKey");
        search.put("pageNum",2);
        assertNotEquals(key,success(submit(OTHER,route,search)).required("list").get(0).required("itemKey"));
        search.put("pageNum",1);
        success(change(HR,first,2,"CANCEL",Map.of()));
        var one = success(submit(OTHER,route,search));
        assertEquals(1,one.required("total").asInt());
        assertEquals(second.required("interviewId"),one.required("calendar").get(0).required("interviewId"));
        search.put("itemKey",one.required("list").get(0).required("itemKey").asText());
        success(send(MANAGER,"revoke",revoke(interviewer,"workbench-revoke")));
        var revoked = submit(OTHER,route,search);
        if (revoked.required("code").asInt()==0) {
            var data = success(revoked);
            assertEquals(0,data.required("total").asInt());
            assertTrue(data.required("calendar").isEmpty());
            assertTrue(data.required("owners").isEmpty());
            assertTrue(data.required("list").isEmpty());
        } else denied(revoked);
        assertFalse(revoked.toString().contains("Analyst"));
    }

    @Test
    void crossZoneAndCancellationKeepOtherRoundAndApplication() throws Exception {
        var first = futureRound(application, 1, 1);
        var second = futureRound(application, 2, 2);
        seedPortalSession();
        try {
            var profile = success(portal("profile", Map.of()));
            var old = profile.required("options").get(0);
            var other = profile.required("options").get(2);
            success(portal("book", Map.of("optionId", other.get("optionId").asLong(), "arrangementVersion", 1)));
            var before = db.queryForMap("select stage,version from t_application where application_id=?", application);
            var local = new HashMap<String,String>();
            local.put("zoneId","America/New_York");
            local.put("startLocal","2038-03-14T02:15:00");
            rejected(change(HR,first,1,"RESCHEDULE",local));
            local.put("startLocal","2038-11-07T01:30:00");
            rejected(change(HR,first,1,"RESCHEDULE",local));
            local.put("startOffset","-05:00");
            denied(change(OTHER,first,1,"RESCHEDULE",local));
            assertEquals(2,success(change(HR,first,1,"RESCHEDULE",local)).asInt());
            rejected(portal("book", Map.of("optionId",old.get("optionId").asLong())));
            var fresh = success(portal("profile",Map.of())).required("options").get(0);
            var staff = success(page(HR,company)).required("list");
            var staffFirst = staff.get(1);
            assertEquals(first.get("interviewId"),staffFirst.get("interviewId"));
            assertEquals(Instant.parse("2038-11-07T06:30:00Z"),Instant.parse(staffFirst.required("startsAt").asText()));
            assertEquals(Instant.parse(staffFirst.get("startsAt").asText()),Instant.parse(fresh.get("startsAt").asText()));
            assertEquals("America/New_York",fresh.get("zoneId").asText());
            success(portal("book",Map.of("optionId",fresh.get("optionId").asLong(),"arrangementVersion",2)));
            rejected(change(HR,first,2,"CANCEL",Map.of()));
            success(change(HR,first,3,"CANCEL",Map.of()));
            assertEquals(4,success(change(HR,first,3,"CANCEL",Map.of())).asInt());
            assertEquals(1,success(portal("profile",Map.of())).required("cancelledRounds").get(0).asInt());
            rejected(portal("book",Map.of("optionId",fresh.get("optionId").asLong())));
            var remaining = success(portal("profile",Map.of())).required("options");
            assertEquals(2,remaining.size());
            assertEquals(other.get("optionId"),remaining.get(0).get("optionId"));
            assertTrue(remaining.get(0).required("selected").asBoolean());
            assertEquals(before,db.queryForMap("select stage,version from t_application where application_id=?",application));
            success(change(HR,second,2,"CANCEL",Map.of()));
            var visit = db.queryForObject("SELECT visit_id FROM t_interview WHERE interview_id=?", Long.class,first.get("interviewId").asLong());
            var facts = bean(org.openats.modules.application.api.VisitFacts.class).interviews(company,List.of(visit));
            assertTrue(facts.pending().isEmpty());
            assertTrue(facts.completed().isEmpty());
        } finally {
            db.update("DELETE FROM t_portal_access WHERE application_id=?",application);
        }
    }

    @Test
    void handoffAndPauseRecheckCurrentResponsibility() throws Exception {
        var first = futureRound(application,1,1);
        var second = futureRound(application,2,2);
        var booking = bean(org.openats.modules.application.api.Booking.class);
        var oldOption = booking.options(application).get(0);
        var assignment = grant(company,"new-scheduler");
        assignment.put("actions",OWNER);
        assignment.put("fields",List.of());
        assignment.put("employeeId",BACKUP);
        long next = success(send(MANAGER,"grant",assignment)).required("assignmentId").asLong();
        // Isolate the scheduling contract after a handoff; the opening suite drives the handoff command.
        db.update("UPDATE t_opening SET owner_employee_id=?,owner_assignment_id=? WHERE opening_id=?",BACKUP,next,opening);
        var time = Map.of("zoneId","Europe/Paris","startLocal","2038-11-08T09:00:00");
        denied(change(HR,first,1,"RESCHEDULE",time));
        assertFalse(booking.choose(application,oldOption.optionId(),null));
        success(change(BACKUP,first,1,"RESCHEDULE",time));
        var revised = booking.options(application);
        assertEquals(1,revised.size());
        assertNotEquals(oldOption.optionId(),revised.get(0).optionId());
        db.update("""
                INSERT INTO t_stage_pause(company_id,application_id,visit_id,created_by,created_assignment_id,
                    reason_code,resume_condition,review_date,handler_assignment_id)
                SELECT company_id,application_id,visit_id,?,?,'TEST','review',current_date,?
                FROM t_interview WHERE interview_id=?
                """,BACKUP,next,next,first.get("interviewId").asLong());
        try {
            rejected(change(BACKUP,first,2,"RESCHEDULE",time));
            assertFalse(booking.choose(application,revised.get(0).optionId(),null));
            success(change(BACKUP,second,1,"CANCEL",Map.of()));
        } finally {
            db.update("DELETE FROM t_stage_pause WHERE application_id=?",application);
        }
    }

    @Test
    void concurrentMovesLeaveLosingBookingIntact() throws Exception {
        long other = candidate("concurrent");
        var first = futureRound(application,1,1);
        var second = futureRound(other,1,2);
        var booking = bean(org.openats.modules.application.api.Booking.class);
        var a = booking.options(application).get(0);
        var b = booking.options(other).get(0);
        assertTrue(booking.choose(application,a.optionId(),null,1L));
        assertTrue(booking.choose(other,b.optionId(),null,1L));
        var time = Map.of("zoneId","Europe/Paris","startLocal","2038-10-20T11:00:00");
        var replies = concurrently(() -> change(HR,first,2,"RESCHEDULE",time),
                () -> change(HR,second,2,"RESCHEDULE",time));
        boolean firstWon = replies.get(0).get("code").asInt()==0;
        assertNotEquals(firstWon,replies.get(1).get("code").asInt()==0);
        var original = firstWon ? b : a;
        var options = booking.options(firstWon ? other : application);
        assertEquals(original.optionId(),options.get(0).optionId());
        assertEquals(original.startsAt(),options.get(0).startsAt());
        assertTrue(options.get(0).selected());
        assertEquals(2,options.get(0).arrangementVersion());
        assertEquals(original.startsAt(),db.queryForObject("select starts_at from t_interview where interview_id=?",
                java.sql.Timestamp.class,(firstWon ? second : first).get("interviewId").asLong()).toInstant());
    }

    @Test
    void multipleSelectedRoundsKeepTheirOwnPreviousOption() throws Exception {
        var booking = bean(org.openats.modules.application.api.Booking.class);
        long visit = db.queryForObject("SELECT visit_id FROM t_stage_visit WHERE application_id=? AND exited_at IS NULL",
                Long.class, application);
        for (int round = 1; round <= 2; round++) {
            var form = plan(OTHER);
            form.put("roundNo",round);
            form.put("visitId",visit);
            form.put("flowVersion",1);
            form.put("requestId","future-"+round);
            form.put("additionalScorers",List.of(BACKUP));
            form.put("startLocal","2038-03-0"+round+"T10:00:00");
            form.put("endLocal","2038-03-0"+round+"T11:00:00");
            form.remove("startOffset");
            form.remove("endOffset");
            form.put("alternatives",List.of("2038-03-0"+round+"T13:00:00"));
            success(schedule(form));
        }
        var options = booking.options(application);
        assertEquals(4, options.size());
        assertEquals(List.of(1,1,2,2), options.stream().map(o -> o.roundNo()).toList());
        assertTrue(booking.choose(application,options.get(0).optionId(),null));
        assertTrue(booking.choose(application,options.get(2).optionId(),null));
        assertFalse(booking.choose(application,options.get(3).optionId(),options.get(0).optionId()));
        assertTrue(booking.choose(application,options.get(3).optionId(),options.get(2).optionId()));
        assertTrue(booking.options(application).get(0).selected());
    }

    @Test
    void multipleRoundsPreserveParticipationScopeAndCounts() throws Exception {
        var first = success(schedule(plan(OTHER)));
        success(result(OTHER, evaluation(success(result(HR, attendance(first))))));
        long visit = row(OTHER).required("visitId").asLong();
        var form = plan(OTHER);
        form.put("flowVersion", 1);
        form.put("visitId", visit);
        form.put("roundNo", 2);
        form.put("additionalScorers", List.of(BACKUP));
        form.put("requestId", "second");
        var replies = concurrently(() -> schedule(form), () -> schedule(form));
        var second = success(replies.get(0));
        assertEquals(second, success(replies.get(1)));
        assertEquals(2, count("SELECT count(*) FROM t_interview"));
        assertEquals(3, count("SELECT count(*) FROM t_interview_participation"));
        assertEquals(1, count("SELECT count(*) FROM t_application"));
        var facts = bean(org.openats.modules.application.api.VisitFacts.class);
        assertFalse(facts.interviews(company, List.of(visit)).completed().contains(visit));
        assertEquals(1, success(page(BACKUP, company)).required("total").asInt());
        var shared = attendance(second);
        shared.put("requestId", "second-attend");
        success(result(HR, shared));
        var backup = row(BACKUP);
        assertEquals("PRESENT", backup.required("attendance").asText());
        success(result(BACKUP, evaluation(backup)));
        assertFalse(facts.interviews(company, List.of(visit)).completed().contains(visit));
        var own = success(page(OTHER, company)).required("list").get(1);
        var score = evaluation(own);
        score.put("requestId", "second-score");
        success(result(OTHER, score));
        assertTrue(facts.interviews(company, List.of(visit)).completed().contains(visit));
        form.put("roundNo", 3);
        form.put("requestId", "third");
        form.remove("additionalScorers");
        form.put("observers", List.of(BACKUP));
        var third = success(schedule(form));
        shared = attendance(third);
        shared.put("requestId", "third-attend");
        success(result(HR, shared));
        var observer = success(page(BACKUP, company)).required("list").get(1);
        assertEquals("OBSERVER", observer.required("participantRole").asText());
        assertFalse(observer.required("canEvaluate").asBoolean());
        denied(result(BACKUP, evaluation(observer)));
        form.put("additionalScorers", List.of(BACKUP));
        rejected(schedule(form));
    }

    @Test
    void confidentialParticipantScope() throws Exception {
        var receipt = success(schedule(plan(OTHER)));
        success(submit(HR, "/opening/setConfidentiality", Map.of("openingId", opening, "expectedVersion", 1,
                "reason", "Restrict", "requestId", "restrict", "confidential", true)));
        assertEquals(0, success(page(BACKUP, company)).required("total").asInt());
        assertEquals(receipt.required("participationId"), row(OTHER).required("participationId"));
        denied(perform(OTHER, get("/opening/detail/{id}", opening)));
        denied(perform(OTHER, get("/application/detail/{id}", application)));
        denied(result(BACKUP, attendance(receipt)));
        var attended = success(result(HR, attendance(receipt)));
        success(result(OTHER, evaluation(attended)));
        counts(1, 1, 3);
    }

    @Test
    void scheduleAcrossOffsetChange() throws Exception {
        for (String key : List.of("startOffset", "endOffset")) {
            var ambiguous = plan(OTHER);
            ambiguous.remove(key);
            rejected(schedule(ambiguous));
        }
        var gap = plan(OTHER);
        gap.put("startLocal", "2025-03-09T02:30:00");
        gap.put("endLocal", "2025-03-09T03:45:00");
        gap.remove("startOffset");
        gap.remove("endOffset");
        rejected(schedule(gap));
        var invalid = plan(OTHER);
        invalid.put("startOffset", "+08:00");
        rejected(schedule(invalid));
        var stale = plan(OTHER);
        stale.put("expectedVersion", 1);
        rejected(schedule(stale));
        counts(0, 0, 0);
        success(schedule(plan(OTHER)));
        var view = row(OTHER);
        assertEquals("America/New_York", view.required("zoneId").asText());
        assertEquals("2025-11-02", view.required("localDate").asText());
        assertEquals(Instant.parse("2025-11-02T05:30:00Z"), Instant.parse(view.required("startsAt").asText()));
        assertEquals(Instant.parse("2025-11-02T06:45:00Z"), Instant.parse(view.required("endsAt").asText()));
        for (String bound : List.of("from", "to")) {
            var page = success(submit(OTHER, "/interview/queryPage", Map.of("companyId", company, "pageNum", 1,
                    "pageSize", 1, bound, "2025-11-02T05:30:00Z")));
            assertEquals(bound.equals("from") ? 1 : 0, page.required("total").asInt());
        }
    }

    @Test
    void scheduleRequiresVisitAndCurrentReceipt() throws Exception {
        for (String missing : List.of("flowVersion","visitId","both")) {
            var input = plan(OTHER);
            if (!missing.equals("visitId")) input.remove("flowVersion");
            if (!missing.equals("flowVersion")) input.remove("visitId");
            rejected(schedule(input));
            counts(0,0,0);
        }
        var form = plan(OTHER);
        var original = success(schedule(form));
        assertEquals(original,success(schedule(form)));
        assertEquals(1,db.update("UPDATE t_interview_receipt SET digest_version=1 WHERE command='SCHEDULE'"));
        rejected(schedule(form));
        counts(1,0,1);
    }

    @Test
    void scheduleReplayAndConflicts() throws Exception {
        var form = plan(OTHER);
        var results = concurrently(() -> schedule(form), () -> schedule(form));
        assertEquals(success(results.get(0)), success(results.get(1)));
        var changed = plan(BACKUP);
        rejected(schedule(changed));
        changed.put("requestId", "second");
        rejected(schedule(changed));
        success(send(MANAGER, "revoke", revoke(owner, "stop-scheduling")));
        denied(schedule(form));
        counts(1, 0, 1);
    }
}
