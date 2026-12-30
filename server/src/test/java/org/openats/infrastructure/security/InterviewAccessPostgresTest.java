package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.interview.mapper.InvitationMapper;
import org.openats.modules.interview.service.InvitationQueueService;
import org.openats.modules.interview.service.InvitationQueueService.Receipt;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** T06. Real staff sessions with a disposable company and a second scope. */
class InterviewAccessPostgresTest extends RecruitingPostgresFixture {
    private static final List<String> OWNER = List.of("OPENING_CREATE", "OPENING_READ", "APPLICATION_READ",
            "APPLICATION_REGISTER", "APPLICATION_ADVANCE", "INTERVIEW_SCHEDULE", "INTERVIEW_ATTENDANCE",
            "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY");
    private static final String ACTUAL = "2025-11-02T05:40:00Z";
    private static final String NOTE = "Private interviewer conclusion";
    private long company;
    private long opening;
    private long application;
    private JsonNode interviewer;
    private JsonNode owner;

    @BeforeEach
    void prepare() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43006,'Intake','intake')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                (43006,370),(43006,321),(43006,322),(43006,323),(43006,331),(43006,332),(43006,341),(43006,342),
                (43006,351),(43006,352),(43006,353)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43006,41003),(43006,41004),(43006,41008)
                """);
        startSession(OTHER);
        startSession(BACKUP);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, BACKUP, WILDCARD));
        approved.setManagerEmployeeIds(List.of(WILDCARD));
        approved.setInterviewerEmployeeIds(List.of(HR, OTHER, BACKUP));
        var actions = new java.util.ArrayList<>(OWNER);
        actions.addAll(List.of("INTERVIEW_RESULT","OPENING_REASSIGN"));
        approved.setActions(actions);
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved,
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER))));
        company = initialize().required("companyId").asLong();
        var assignment = grant(company, "owner");
        assignment.put("actions", OWNER);
        assignment.put("fields", List.of());
        owner = success(send(MANAGER, "grant", assignment));
        interviewer = grantInterviewer(OTHER, false);
        grantInterviewer(BACKUP, true);
        opening = create(HR).required("openingId").asLong();
        application = candidate("intake");
    }

    private JsonNode grantInterviewer(long employee, boolean attendance) throws Exception {
        var assignment = grant(company, "interviewer-" + employee);
        assignment.put("roleCode", "R09");
        assignment.put("employeeId", employee);
        assignment.put("fields", List.of());
        assignment.put("actions", attendance ? List.of("INTERVIEW_RESULT", "INTERVIEW_ATTENDANCE")
                : List.of("INTERVIEW_RESULT"));
        return success(send(MANAGER, "grant", assignment));
    }

    @AfterEach
    void cleanInterviews() {
        db.batchUpdate("DELETE FROM t_interview_invite_batch","DELETE FROM t_interview_invite_item",
                "DELETE FROM t_portal_access");
        db.batchUpdate("DELETE FROM t_interview_receipt", "DELETE FROM t_interview_evaluation",
                "DELETE FROM t_interview_participation", "DELETE FROM t_interview", "DELETE FROM t_form_revision", "DELETE FROM t_advance_receipt",
                "DELETE FROM t_application_receipt", "DELETE FROM t_stage_visit", "DELETE FROM t_application",
                "DELETE FROM t_resume", "DELETE FROM t_candidate", "DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_handoff", "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43006", "DELETE FROM t_role_menu WHERE role_id=43006",
                "DELETE FROM t_role WHERE role_id=43006");
    }

    private JsonNode submit(long actor, String path, Map<String, ?> input) throws Exception {
        return perform(actor, post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)));
    }

    private JsonNode create(long owner) throws Exception {
        return success(submit(owner, "/opening/create", Map.of("companyId", company, "departmentId", WEST,
                "title", "Analyst", "location", "West", "ownerEmployeeId", owner, "seatCount", 1,
                "requestId", "create-" + owner)));
    }

    private long candidate(String key) throws Exception {
        var form = Map.of("openingId", opening, "requestId", key, "name", "Fixture Candidate",
                "email", "private@example.invalid", "resumeText", "Confidential", "sourceCode", "REFERRAL",
                "intentConfirmed", true, "evidenceRef", "intent", "appliedDate", "2025-01-02", "precision", "DATE");
        long id = success(submit(HR, "/application/register", form)).required("applicationId").asLong();
        success(submit(HR, "/application/advance", Map.of("applicationId", id, "requestId", key,
                "expectedVersion", 1, "targetStage", "INTERVIEW")));
        return id;
    }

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

    private Map<String, Object> plan(long person) {
        return new HashMap<>(Map.of("applicationId", application, "expectedVersion", 2,
                "interviewerEmployeeId", person, "startLocal", "2025-11-02T01:30:00",
                "endLocal", "2025-11-02T01:45:00", "zoneId", "America/New_York",
                "startOffset", "-04:00", "endOffset", "-05:00", "location", "West", "requestId", "plan"));
    }

    @Test
    void booking() throws Exception {
        var booking = bean(org.openats.modules.application.api.Booking.class);
        long another = candidate("second-booking");
        for (long id : List.of(application,another)) {
            var form = plan(OTHER);
            form.put("applicationId",id);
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
            assertTrue(booking.options(loser).get(2).selected());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void legacyFixtureAcrossUpgrade() throws Exception {
        var scored = success(schedule(plan(OTHER)));
        var present = success(result(HR, attendance(scored)));
        success(result(OTHER, evaluation(present)));
        long upcoming = candidate("future");
        var form = plan(BACKUP);
        form.put("applicationId", upcoming);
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
        if (Boolean.getBoolean("openats.captureV03")) {
            var source = (org.springframework.jdbc.datasource.DriverManagerDataSource) db.getDataSource();
            var uri = java.net.URI.create(source.getUrl().substring(5));
            var dump = new ProcessBuilder("pg_dump", "-h", uri.getHost(), "-p", Integer.toString(uri.getPort()),
                    "-U", source.getUsername(), "-d", "openats_fixture", "-f", "target/t01-fixture.sql");
            dump.environment().put("PGPASSWORD", source.getPassword());
            assertEquals(0, dump.inheritIO().start().waitFor());
        }
    }

    private JsonNode futureRound(long app, int round, int day) throws Exception {
        var form = plan(OTHER);
        form.put("applicationId", app);
        form.put("roundNo", round);
        form.put("flowVersion", 1);
        form.put("visitId", db.queryForObject("SELECT visit_id FROM t_stage_visit WHERE application_id=? AND exited_at IS NULL",
                Long.class, app));
        form.put("requestId", "arrange-" + app + "-" + round);
        form.put("zoneId", "Asia/Shanghai");
        String date = "2038-10-%02d".formatted(day);
        form.put("startLocal", date + "T10:00:00");
        form.put("endLocal", date + "T11:00:00");
        form.remove("startOffset");
        form.remove("endOffset");
        form.put("alternatives", List.of(date + "T13:00:00"));
        return success(schedule(form));
    }

    private static final String INVITATION = "/interview/invitation/";

    private void enableInvitations() {
        reset(bean(JavaMailSender.class));
        db.update("INSERT INTO t_role_menu (role_id,menu_id) VALUES(43006,319)");
        db.update("UPDATE t_recruiting_assignment SET fields='CONTACT' WHERE employee_id=? AND company_id=?",HR,company);
        seedPortalSession();
        db.update("UPDATE t_portal_access SET verified_at=clock_timestamp() WHERE application_id=?",application);
        consent("GRANT");
    }

    private void consent(String action) {
        db.update("""
            INSERT INTO t_portal_event (access_id,action,purpose,notice_version)
            SELECT access_id,?,'INTERVIEW_CONTACT','INTERVIEW-1' FROM t_portal_access WHERE application_id=?
            """,action,application);
    }

    private Map<String,Object> confirmation(String request, Long... ids) throws Exception {
        var preview = success(submit(HR,INVITATION+"preview",Map.of("companyId",company,"interviewIds",List.of(ids))));
        assertFalse(preview.toString().contains("round@example.invalid"));
        var selections = new java.util.ArrayList<Map<String,Object>>();
        for (int i=0; i<ids.length; i++) {
            var visible = preview.required("items").get(i);
            var selection = new HashMap<String,Object>(Map.of("interviewId",ids[i]));
            if (visible.hasNonNull("snapshot")) selection.put("snapshot",visible.get("snapshot").asText());
            selections.add(selection);
        }
        return new HashMap<>(Map.of("companyId",company,"requestId",request,"items",selections,
                "templateVersion",preview.required("templateVersion").asText()));
    }

    @Test
    void invitationBatchesAndRecovery() throws Exception {
        long id = futureRound(application,1,1).required("interviewId").asLong();
        var preview = Map.of("companyId",company,"interviewIds",List.of(id));
        denied(submit(HR,INVITATION+"preview",preview));
        enableInvitations();
        denied(submit(OTHER,INVITATION+"preview",preview));
        var backup = grant(company,"inviter");
        backup.put("employeeId",BACKUP);
        backup.put("actions",OWNER);
        success(send(MANAGER,"grant",backup));
        var outside = success(submit(BACKUP,INVITATION+"preview",preview)).required("items").get(0);
        assertEquals("UNAVAILABLE",outside.required("exclusion").asText());
        assertFalse(outside.hasNonNull("interviewId"));
        var command = confirmation("same",id,id,9999999L);
        var route = INVITATION+"submit";
        denied(submit(OTHER,route,command));
        var foreign = new HashMap<>(command);
        foreign.put("companyId",company+1000);
        denied(audited(HR,post(route).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(foreign)),
                null,"round@example.invalid","INTERVIEW_V1","#proof=","snapshot"));
        denied(submit(HR,INVITATION+"queryPage",Map.of("companyId",company+1000,"pageNum",1,"pageSize",10)));
        assertEquals(0,count("SELECT count(*) FROM t_interview_invite_batch"));
        var attempts = concurrently(() -> submit(HR,route,command), () -> submit(HR,route,command));
        var batch = success(attempts.get(0));
        assertEquals(batch,success(attempts.get(1)));
        var replay = success(audited(HR,post(route).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(command)),null,"round@example.invalid","INTERVIEW_V1","#proof=","snapshot"));
        assertEquals(batch,replay);
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_batch"));
        var rows = batch.required("items");
        long itemId = rows.get(0).required("itemId").asLong();
        assertEquals(itemId,rows.get(1).required("itemId").asLong());
        assertTrue(rows.get(1).required("duplicate").asBoolean());
        assertFalse(rows.get(2).hasNonNull("interviewId"));
        rejected(submit(HR,route,confirmation("same",id)));
        var otherBatch = success(submit(HR,route,confirmation("other",id)));
        assertEquals(itemId,otherBatch.required("items").get(0).required("itemId").asLong());
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item"));
        assertEquals(0,count("SELECT count(*) FROM t_interview_invite_batch WHERE items::text LIKE '%@%'"));
        var ref = Map.of("companyId",company,"batchId",batch.required("batchId").asLong());
        denied(submit(OTHER,INVITATION+"detail",ref));
        var page = Map.of("companyId",company,"pageNum",1,"pageSize",10);
        assertEquals(2,success(submit(HR,INVITATION+"queryPage",page)).required("total").asInt());
        assertEquals(0,success(submit(BACKUP,INVITATION+"queryPage",page)).required("total").asInt());

        var queue = bean(InvitationQueueService.class);
        var mapper = bean(InvitationMapper.class);
        var lease = mapper.claim(mapper.next());
        db.update("UPDATE t_interview_invite_item SET lease_until=clock_timestamp()-interval '1 min'");
        var sender = bean(JavaMailSender.class);
        doThrow(new org.springframework.mail.MailAuthenticationException("fixture"))
                .doAnswer(invocation -> {
                    assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
                    return null;
                }).when(sender).send(any(SimpleMailMessage.class));
        queue.dispatch();
        assertEquals(0,mapper.enter(lease));
        assertEquals("FAILED",mapper.item(company,itemId).status());
        queue.dispatch();
        verify(sender,times(1)).send(any(SimpleMailMessage.class));
        var retry = new HashMap<String,Object>(ref);
        retry.putAll(Map.of("itemId",itemId,"attempt",1));
        var race = concurrently(() -> submit(HR,INVITATION+"retry",retry), () -> submit(HR,INVITATION+"retry",retry));
        assertEquals(1,race.stream().filter(row -> row.required("code").asInt()==0).count());
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item WHERE attempt=2 AND jsonb_array_length(attempt_history)=1"));
        assertFalse(queue.receipt(itemId,1,Receipt.ACCEPTED));
        queue.dispatch();
        queue.dispatch();
        verify(sender,times(2)).send(any(SimpleMailMessage.class));
        assertEquals("ACCEPTED",mapper.item(company,itemId).status());
        assertFalse(queue.receipt(itemId,2,Receipt.FAILED));
        assertTrue(queue.receipt(itemId,2,Receipt.DELIVERED));
        assertFalse(queue.receipt(itemId,2,Receipt.DELIVERED));
        assertEquals("DELIVERED",success(submit(HR,INVITATION+"detail",ref)).required("items").get(1).required("status").asText());
    }

    @Test
    void invitationChangesBeforeDelivery() throws Exception {
        enableInvitations();
        var first = futureRound(application,1,1);
        var second = futureRound(application,2,2);
        var one = first.required("interviewId").asLong();
        var two = second.required("interviewId").asLong();
        var preview = confirmation("versions",one,two);
        success(change(HR,first,1,"RESCHEDULE",Map.of("zoneId","Asia/Shanghai","startLocal","2038-10-10T11:00:00")));
        var batch = success(submit(HR,INVITATION+"submit",preview));
        assertEquals("EXCLUDED",batch.required("items").get(0).required("status").asText());
        assertEquals("QUEUED",batch.required("items").get(1).required("status").asText());
        success(change(HR,second,1,"CANCEL",Map.of()));
        var queue = bean(InvitationQueueService.class);
        queue.dispatch();
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item WHERE status='INVALID'"));
        var another = futureRound(application,3,3).required("interviewId").asLong();
        success(submit(HR,INVITATION+"submit",confirmation("revoke",another)));
        consent("REVOKE");
        queue.dispatch();
        assertEquals(2,count("SELECT count(*) FROM t_interview_invite_item WHERE status='INVALID'"));
        var previewInput = Map.of("companyId",company,"interviewIds",List.of(another));
        assertEquals("NO_CONTACT",success(submit(HR,INVITATION+"preview",previewInput))
                .required("items").get(0).required("exclusion").asText());
        consent("GRANT");
        long fourth = futureRound(application,4,4).required("interviewId").asLong();
        var claimed = success(submit(HR,INVITATION+"submit",confirmation("withdraw",fourth)));
        db.update("UPDATE t_recruiting_assignment SET fields='' WHERE employee_id=? AND company_id=?",HR,company);
        queue.dispatch();
        assertEquals(3,count("SELECT count(*) FROM t_interview_invite_item WHERE status='INVALID'"));
        denied(submit(HR,INVITATION+"detail",Map.of("companyId",company,
                "batchId",claimed.required("batchId").asLong())));
        verifyNoInteractions(bean(JavaMailSender.class));
    }

    @Test
    void invitationHandoffRequiresFreshArrangement() throws Exception {
        enableInvitations();
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES(43006,?)",WILDCARD);
        var supervisor = grant(company,"supervisor");
        supervisor.putAll(Map.of("employeeId",WILDCARD,"roleCode","R03","actions",List.of("OPENING_READ","OPENING_REASSIGN"),
                "fields",List.of()));
        success(send(MANAGER,"grant",supervisor));
        var backup = grant(company,"backup");
        backup.put("employeeId",BACKUP);
        backup.put("actions",OWNER);
        success(send(MANAGER,"grant",backup));
        var round = futureRound(application,1,1);
        var id = round.required("interviewId").asLong();
        var submitted = confirmation("first",id);
        var batch = success(submit(HR,INVITATION+"submit",submitted));
        var queue = bean(InvitationQueueService.class);
        queue.dispatch();
        assertEquals("ACCEPTED",db.queryForObject("SELECT status FROM t_interview_invite_item",String.class));
        success(submit(WILDCARD,"/opening/reassign",Map.of("openingId",opening,"ownerEmployeeId",BACKUP,
                "previousAssignmentId",owner.required("assignmentId").asLong(),"expectedVersion",1,
                "requestId","handoff","reason","transfer")));
        var original = success(submit(HR,INVITATION+"detail",Map.of("companyId",company,
                "batchId",batch.required("batchId").asLong()))).required("items").get(0);
        assertEquals("UNAVAILABLE",original.required("exclusion").asText());
        assertFalse(original.hasNonNull("itemId"));
        var next = success(submit(BACKUP,INVITATION+"submit",submitted)).required("items").get(0);
        assertEquals("NOT_BOOKABLE",next.required("exclusion").asText());
        queue.dispatch();
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item"));
        verify(bean(JavaMailSender.class),times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void invitationWithdrawalAndMenuRevocation() throws Exception {
        enableInvitations();
        long one = futureRound(application,1,1).required("interviewId").asLong();
        long two = futureRound(application,2,2).required("interviewId").asLong();
        success(submit(HR,INVITATION+"submit",confirmation("withdraw-menu",one)));
        db.update("DELETE FROM t_role_menu WHERE role_id=43006 AND menu_id=319");
        var queue = bean(InvitationQueueService.class);
        queue.dispatch();
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item WHERE status='INVALID'"));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43006,319)");
        success(submit(HR,INVITATION+"submit",confirmation("withdraw-candidate",two)));
        success(portal("withdraw/2",Map.of()));
        queue.dispatch();
        assertEquals(2,count("SELECT count(*) FROM t_interview_invite_item WHERE status='INVALID'"));
        verifyNoInteractions(bean(JavaMailSender.class));
    }

    @Test
    void invitationConsentRevokedBetweenClaimAndDelivery() throws Exception {
        enableInvitations();
        long id = futureRound(application,1,1).required("interviewId").asLong();
        success(submit(HR,INVITATION+"submit",confirmation("pending-consent",id)));
        var queue = bean(InvitationQueueService.class);
        try (var connection = db.getDataSource().getConnection(); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            try (var lock = statement.executeQuery("SELECT access_id FROM t_portal_access FOR UPDATE")) {
                assertTrue(lock.next());
            }
            statement.executeUpdate("""
                INSERT INTO t_portal_event(access_id,action,purpose,notice_version)
                SELECT access_id,'REVOKE','INTERVIEW_CONTACT','INTERVIEW-1' FROM t_portal_access
                """);
            var dispatch = java.util.concurrent.CompletableFuture.runAsync(queue::dispatch);
            var until = Instant.now().plusSeconds(10);
            while (!dispatch.isDone() && Instant.now().isBefore(until)
                    && count("SELECT count(*) FROM t_interview_invite_item WHERE status='CLAIMED'")==0) {
                Thread.sleep(20);
            }
            assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item WHERE status='CLAIMED'"));
            connection.commit();
            dispatch.get(10,java.util.concurrent.TimeUnit.SECONDS);
        }
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item WHERE status='INVALID'"));
        verifyNoInteractions(bean(JavaMailSender.class));
    }

    private long contactDecision(boolean granted) throws Exception {
        var history=success(portal("profile",Map.of())).required("contactHistory");
        long previous=history.required(0).required("eventId").asLong();
        var decision=success(portal("consent",Map.of("purpose","INTERVIEW_CONTACT","noticeVersion","INTERVIEW-1",
                "granted",granted,"expectedEvent",previous))).required("contactHistory").required(0);
        assertEquals(granted ? "GRANT" : "REVOKE",decision.required("action").asText());
        long current=decision.required("eventId").asLong();
        assertTrue(current>previous);
        return current;
    }

    private InvitationQueueService restartDispatcher() {
        // No previous worker state is carried into this instance. Reuse the isolated durable store and test transport.
        var executors=new org.springframework.beans.factory.support.DefaultListableBeanFactory()
                .getBeanProvider(org.springframework.core.task.AsyncTaskExecutor.class);
        return new InvitationQueueService(bean(InvitationMapper.class),
                bean(org.openats.modules.interview.service.InvitationEligibility.class),
                bean(org.openats.modules.notification.api.InterviewMail.class),
                bean(org.springframework.transaction.PlatformTransactionManager.class),executors,false);
    }

    @ParameterizedTest
    @ValueSource(booleans={true,false})
    void invitationRevokeWhileSendingKeepsReceipt(boolean acknowledged) throws Exception {
        enableInvitations();
        long confirmed=futureRound(application,1,1).required("interviewId").asLong();
        var booking=bean(org.openats.modules.application.api.Booking.class);
        long selected=booking.options(application).get(0).optionId();
        assertTrue(booking.choose(application,selected,null,1L));
        long sent=futureRound(application,2,2).required("interviewId").asLong();
        long waiting=futureRound(application,3,3).required("interviewId").asLong();
        var batch=success(submit(HR,INVITATION+"submit",confirmation("queued-and-sending",sent,waiting)));
        long first=batch.required("items").required(0).required("itemId").asLong();
        long queued=batch.required("items").required(1).required("itemId").asLong();
        var mapper=bean(InvitationMapper.class);
        var queue=bean(InvitationQueueService.class);
        var transport=bean(JavaMailSender.class);
        var received=new java.util.concurrent.ConcurrentLinkedQueue<String>();
        var atReceiver=new CountDownLatch(1);
        var release=new CountDownLatch(1);
        doAnswer(call -> {
            SimpleMailMessage message=call.getArgument(0);
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            assertArrayEquals(new String[]{"round@example.invalid"},message.getTo());
            assertTrue(message.getText().endsWith(" "+first+"-1"));
            received.add(first+"-1");
            atReceiver.countDown();
            assertTrue(release.await(30,TimeUnit.SECONDS));
            if (!acknowledged) throw new org.springframework.mail.MailSendException("Synthetic missing acknowledgement");
            return null;
        }).when(transport).send(any(SimpleMailMessage.class));
        var pool=Executors.newSingleThreadExecutor();
        try {
            var dispatch=pool.submit(queue::dispatch);
            assertTrue(atReceiver.await(30,TimeUnit.SECONDS));
            // Separate JDBC connection observes SENDING committed before transport. Withdraw while it is blocked.
            assertEquals("SENDING",db.queryForObject("SELECT status FROM t_interview_invite_item WHERE item_id=?",String.class,first));
            assertEquals("QUEUED",mapper.item(company,queued).status());
            long stopped=contactDecision(false);
            assertEquals("SENDING",mapper.item(company,first).status());
            assertEquals("INVALID",mapper.item(company,queued).status());
            assertEquals("REVOKE",db.queryForObject("SELECT action FROM t_portal_event WHERE event_id=?",String.class,stopped));
            release.countDown();
            dispatch.get(30,TimeUnit.SECONDS);
        } finally {
            release.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15,TimeUnit.SECONDS));
        }
        assertEquals(acknowledged ? "ACCEPTED" : "UNKNOWN",mapper.item(company,first).status());
        if (acknowledged) assertTrue(queue.receipt(first,1,Receipt.DELIVERED));
        assertFalse(queue.receipt(first,2,Receipt.DELIVERED));
        contactDecision(true);
        var restarted=restartDispatcher();
        restarted.dispatch();
        restarted.dispatch();
        for (long old : new long[]{first,queued}) {
            denied(submit(HR,INVITATION+"retry",Map.of("companyId",company,
                    "batchId",batch.required("batchId").asLong(),"itemId",old,"attempt",1)));
            assertEquals(1,mapper.item(company,old).attempt());
        }
        assertEquals(acknowledged ? "DELIVERED" : "UNKNOWN",mapper.item(company,first).status());
        assertEquals("INVALID",mapper.item(company,queued).status());
        assertEquals(List.of(first+"-1"),List.copyOf(received));
        assertTrue(db.queryForObject("""
            SELECT EXISTS(SELECT FROM t_interview i JOIN t_interview_option o USING(interview_id)
                WHERE i.interview_id=? AND i.cancelled_at IS NULL AND o.option_id=? AND o.selected_at IS NOT NULL)
            """,Boolean.class,confirmed,selected));
        verify(transport,times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void invitationRegrantCannotRetryEarlierFailureOrEnableThirdParty() throws Exception {
        enableInvitations();
        long round=futureRound(application,1,1).required("interviewId").asLong();
        var batch=success(submit(HR,INVITATION+"submit",confirmation("before-revoke",round)));
        long first=batch.required("items").required(0).required("itemId").asLong();
        var sender=bean(JavaMailSender.class);
        doThrow(new org.springframework.mail.MailAuthenticationException("No acceptance"))
                .doNothing().when(sender).send(any(SimpleMailMessage.class));
        bean(InvitationQueueService.class).dispatch();
        var mapper=bean(InvitationMapper.class);
        assertEquals("FAILED",mapper.item(company,first).status());
        contactDecision(false);
        long renewed=contactDecision(true);
        var restarted=restartDispatcher();
        restarted.dispatch();
        var retry=Map.of("companyId",company,"batchId",batch.required("batchId").asLong(),"itemId",first,"attempt",1);
        denied(submit(HR,INVITATION+"retry",retry));
        rejected(portal("consent",Map.of("purpose","THIRD_PARTY","noticeVersion","INTERVIEW-1",
                "granted",true,"expectedEvent",0)));
        assertEquals(0,count("SELECT count(*) FROM t_portal_event WHERE purpose='THIRD_PARTY'"));
        assertEquals("FAILED",mapper.item(company,first).status());
        assertEquals(1,mapper.item(company,first).attempt());
        assertEquals(1,count("SELECT count(*) FROM t_interview_invite_item"));
        verify(sender,times(1)).send(any(SimpleMailMessage.class));
        long fresh=futureRound(application,2,2).required("interviewId").asLong();
        var second=success(submit(HR,INVITATION+"submit",confirmation("renewed",fresh)));
        long newItem=second.required("items").required(0).required("itemId").asLong();
        assertNotEquals(first,newItem);
        assertEquals(renewed,mapper.item(company,newItem).consentId());
        restarted.dispatch();
        restartDispatcher().dispatch();
        assertEquals("ACCEPTED",mapper.item(company,newItem).status());
        assertEquals("FAILED",mapper.item(company,first).status());
        verify(sender,times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void invitationUnknownNeverAutoRetries() throws Exception {
        enableInvitations();
        long id = futureRound(application,1,1).required("interviewId").asLong();
        var batch = success(submit(HR,INVITATION+"submit",confirmation("unknown",id)));
        var mapper = bean(InvitationMapper.class);
        var lease = mapper.claim(mapper.next());
        assertEquals(1,mapper.enter(lease));
        var mail = bean(org.openats.modules.notification.api.InterviewMail.class);
        assertEquals(org.openats.modules.notification.api.InterviewMail.Outcome.ACCEPTED,
                mail.sendInvitation("round@example.invalid",1,lease.itemId(),1));
        db.update("UPDATE t_interview_invite_item SET lease_until=clock_timestamp()-interval '1 min'");
        var queue = bean(InvitationQueueService.class);
        queue.dispatch();
        queue.dispatch();
        assertEquals("UNKNOWN",mapper.item(company,lease.itemId()).status());
        rejected(submit(HR,INVITATION+"retry",Map.of("companyId",company,"batchId",batch.required("batchId").asLong(),
                "itemId",lease.itemId(),"attempt",1)));
        verify(bean(JavaMailSender.class),times(1)).send(any(SimpleMailMessage.class));
        assertTrue(queue.receipt(lease.itemId(),1,Receipt.ACCEPTED));
        assertFalse(queue.receipt(lease.itemId(),1,Receipt.UNKNOWN));
    }

    private JsonNode change(long actor, JsonNode receipt, long version, String action, Map<String, ?> time) throws Exception {
        var command = new HashMap<String,Object>(time);
        command.put("participationId", receipt.required("participationId").asLong());
        command.put("expectedVersion", version);
        command.put("action", action);
        return submit(actor, "/interview/arrangement", command);
    }

    private JsonNode portal(String action, Map<String, ?> body) throws Exception {
        var request = post("/portal/" + action).contentType(MediaType.APPLICATION_JSON)
                .header("X-Portal-Session", "round-fixture").content(json.writeValueAsBytes(body));
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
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
    @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named="openats.replayV03", matches="true")
    void replayV03Snapshot() throws Exception {
        // Only this fixture creates the datasource. Verify its database name before replacing its schema.
        assertEquals("openats_fixture", db.queryForObject("select current_database()", String.class));
        var source = (org.springframework.jdbc.datasource.DriverManagerDataSource) db.getDataSource();
        var uri = java.net.URI.create(source.getUrl().substring(5));
        var dump = java.nio.file.Path.of(System.getProperty("openats.v03Snapshot", "target/t01-fixture.sql"));
        assertTrue(java.nio.file.Files.isRegularFile(dump));
        String constraints = """
                SELECT conrelid::regclass::text AS relation,pg_get_constraintdef(oid) AS definition
                FROM pg_constraint WHERE conrelid IN ('t_interview'::regclass,'t_interview_participation'::regclass)
                ORDER BY 1,2
                """;
        var freshConstraints = db.queryForList(constraints);
        db.execute("DROP SCHEMA public CASCADE; CREATE SCHEMA public");
        var restore = new ProcessBuilder("psql", "-X", "-q", "-v", "ON_ERROR_STOP=1",
                "-h", uri.getHost(), "-p", Integer.toString(uri.getPort()), "-U", source.getUsername(),
                "-d", "openats_fixture", "-f", dump.toString()).redirectErrorStream(true)
                .redirectOutput(java.nio.file.Path.of("target/t01-restore.log").toFile());
        restore.environment().put("PGPASSWORD", source.getPassword());
        assertEquals(0, restore.start().waitFor());
        company = db.queryForObject("select company_id from t_opening", Long.class);
        opening = db.queryForObject("select opening_id from t_opening", Long.class);
        application = db.queryForObject("select min(application_id) from t_application", Long.class);
        var history = db.queryForList("select participation_id,company_id,conclusion,submitted_by,submitted_at from t_interview_evaluation order by participation_id");
        var receipts = db.queryForList("select * from t_interview_receipt order by actor_id,request_id");
        var slots = db.queryForList("select option_id,interview_id,starts_at,selected_at from t_interview_option order by option_id");
        var legacy = db.queryForList("select interview_id,attendance,actual_at,recorded_at,recorded_by from t_interview_participation order by interview_id");
        var migration = java.nio.file.Files.readString(java.nio.file.Path.of("../database/migrations/037_interview_round.sql"));
        // Simulate a damaged old installation without changing the valid replay sample.
        withRolledBackFixture(() -> {
            db.update("DELETE FROM t_interview_receipt");
            db.update("DELETE FROM t_interview_participation WHERE interview_id=2");
            String body = migration.substring(migration.indexOf("SET LOCAL"), migration.lastIndexOf("COMMIT;"));
            var error = assertThrows(org.springframework.dao.DataAccessException.class, () -> db.execute(body));
            assertTrue(error.getMessage().contains("exactly one original participant"));
        });
        assertEquals(slots, db.queryForList("select option_id,interview_id,starts_at,selected_at from t_interview_option order by option_id"));
        db.execute(migration);
        db.execute(migration);
        db.execute(java.nio.file.Files.readString(java.nio.file.Path.of("../database/migrations/038_interview_arrangement.sql")));
        for (String name : List.of("039_interview_evaluation.sql","040_interview_waiver.sql","041_work_reminders.sql","042_interview_invitations.sql")) {
            String sql = java.nio.file.Files.readString(java.nio.file.Path.of("../database/migrations",name));
            db.execute(sql);
            db.execute(sql);
        }
        for (int version=43;version<=56;version++) {
            try (var paths=java.nio.file.Files.newDirectoryStream(java.nio.file.Path.of("../database/migrations"),
                    "%03d_*.sql".formatted(version))) {
                var path=paths.iterator().next();
                db.execute(java.nio.file.Files.readString(path));
            }
        }
        assertEquals(0,count("SELECT count(*) FROM t_interview_evaluation WHERE score IS NOT NULL OR private_note IS NOT NULL"));
        assertEquals(freshConstraints, db.queryForList(constraints));
        assertEquals(history, db.queryForList("select participation_id,company_id,conclusion,submitted_by,submitted_at from t_interview_evaluation order by participation_id"));
        assertEquals(receipts, db.queryForList("select * from t_interview_receipt order by actor_id,request_id"));
        assertEquals(slots, db.queryForList("select option_id,interview_id,starts_at,selected_at from t_interview_option order by option_id"));
        assertEquals(legacy, db.queryForList("select interview_id,attendance,actual_at,recorded_at,recorded_by from t_interview order by interview_id"));
        var booking = bean(org.openats.modules.application.api.Booking.class);
        var upcoming = booking.options(2L);
        assertTrue(upcoming.get(1).selected());
        assertTrue(booking.choose(2L, upcoming.get(0).optionId(), upcoming.get(1).optionId()));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43006,315) ON CONFLICT DO NOTHING");
        var query = Map.of("company",company,"department",WEST,"openings",List.of(opening),"start","2025-01-01","end","2025-01-31");
        var before = success(submit(HR,"/application/report/query",query)).required("result");
        assertEquals(2,before.required("people").asInt());
        assertEquals(2,before.required("applications").asInt());
        var form = plan(OTHER);
        form.put("flowVersion",1);
        form.put("visitId",row(OTHER).required("visitId").asLong());
        form.put("roundNo",2);
        form.put("additionalScorers",List.of(BACKUP));
        form.put("requestId","upgraded");
        success(schedule(form));
        var after = success(submit(HR,"/application/report/query",query)).required("result");
        for (String key : List.of("people","applications","interviews","interviewRate"))
            assertEquals(before.required(key),after.required(key));
        assertEquals(3,count("SELECT count(*) FROM t_interview"));
        assertEquals(4,count("SELECT count(*) FROM t_interview_participation"));
        assertEquals(history, db.queryForList("select participation_id,company_id,conclusion,submitted_by,submitted_at from t_interview_evaluation order by participation_id"));
        assertEquals(NOTE, success(page(OTHER,company)).required("list").get(0).required("conclusion").asText());
    }

    private JsonNode schedule(Map<String, Object> command) throws Exception {
        return submit(HR, "/interview/schedule", command);
    }

    private JsonNode result(long actor, Map<String, ?> command) throws Exception {
        return submit(actor, "/interview/result", command);
    }

    private Map<String, Object> attendance(JsonNode receipt) {
        return new HashMap<>(Map.of("participationId", receipt.required("participationId").asLong(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", "attend",
                "operation", "ATTENDANCE", "attendance", "PRESENT", "actualAt", ACTUAL));
    }

    private Map<String, Object> evaluation(JsonNode receipt) {
        return new HashMap<>(Map.of("participationId", receipt.required("participationId").asLong(),
                "expectedVersion", receipt.required("version").asLong(), "requestId", "rate",
                "operation", "EVALUATION", "conclusion", NOTE));
    }

    private JsonNode page(long actor, long scope) throws Exception {
        return submit(actor, "/interview/queryPage", Map.of("companyId", scope, "pageNum", 1, "pageSize", 10));
    }

    private JsonNode row(long actor) throws Exception {
        var visible = success(page(actor, company));
        assertEquals(1, visible.required("total").asInt());
        assertEquals(1, visible.required("list").size());
        assertFalse(visible.toString().contains("private@example.invalid"));
        return visible.required("list").get(0);
    }

    private void rejected(JsonNode reply) {
        assertNotEquals(0, reply.required("code").asInt());
    }

    private void counts(int sessions, int evaluations, int receipts) {
        assertEquals(sessions, count("SELECT count(*) FROM t_interview"));
        assertEquals(sessions, count("SELECT count(*) FROM t_interview_participation"));
        assertEquals(evaluations, count("SELECT count(*) FROM t_interview_evaluation"));
        assertEquals(receipts, count("SELECT count(*) FROM t_interview_receipt"));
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
    void legacyScheduleReceiptKeepsItsOriginalVisit() throws Exception {
        var form = plan(OTHER);
        var original = success(schedule(form));
        StringBuilder payload = new StringBuilder();
        for (String field : List.of("applicationId", "expectedVersion", "interviewerEmployeeId",
                "startLocal", "endLocal", "startOffset", "endOffset", "zoneId", "location")) {
            String value = form.get(field).toString();
            payload.append(value.length()).append(':').append(value);
        }
        var digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(payload.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(1, db.update("UPDATE t_interview_receipt SET digest_version=1,content_digest=? WHERE command='SCHEDULE'",
                java.util.HexFormat.of().formatHex(digest)));
        assertEquals(original, success(schedule(form)));
        form.put("flowVersion", 1);
        form.put("visitId", db.queryForObject("SELECT visit_id FROM t_interview", Long.class));
        rejected(schedule(form));
        counts(1, 0, 1);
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

    private void seedPortalSession() {
        db.update("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash,session_hash,session_until)
                VALUES(?,?,'round@example.invalid',repeat('a',64),encode(sha256(convert_to('round-fixture','UTF8')),'hex'),
                       clock_timestamp()+interval '1 hour')
                """, company, application);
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
    void independentReviewVisibilityAndPrivacy() throws Exception {
        var form = panel();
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
        assertTrue(ownerView.toString().contains("shared-alpha"));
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
        var outside = plan(HR);
        outside.put("applicationId",another);
        outside.put("requestId","other-panel");
        grantInterviewer(HR,true);
        denied(summary(OTHER,success(schedule(outside))));
        success(send(MANAGER,"revoke",revoke(interviewer,"revoke-reviewed")));
        denied(summary(OTHER,scheduled));
    }

    @Test
    void observerAndLegacyReviewBoundaries() throws Exception {
        var form = panel();
        form.put("observers", List.of(BACKUP));
        var scheduled = success(schedule(form));
        var present = success(result(HR,attendance(scheduled)));
        success(result(OTHER,evaluation(present)));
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
