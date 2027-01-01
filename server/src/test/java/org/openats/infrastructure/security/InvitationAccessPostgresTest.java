package org.openats.infrastructure.security;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.openats.modules.interview.mapper.InvitationMapper;
import org.openats.modules.interview.service.InvitationQueueService;
import org.openats.modules.interview.service.InvitationQueueService.Receipt;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class InvitationAccessPostgresTest extends InterviewPostgresFixture {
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
        var bounce=Map.of("companyId",company,"batchId",batch.required("batchId").asLong(),
                "itemId",lease.itemId(),"attempt",1,"reason","ADDRESS");
        denied(submit(BACKUP,INVITATION+"bounce",bounce));
        success(submit(HR,INVITATION+"bounce",bounce));
        success(submit(HR,INVITATION+"bounce",bounce));
        assertEquals("BOUNCED",mapper.item(company,lease.itemId()).status());
        rejected(submit(HR,INVITATION+"bounce",Map.of("companyId",company,"batchId",batch.required("batchId").asLong(),
                "itemId",lease.itemId(),"attempt",1,"reason","POLICY")));
        assertNull(bean(org.openats.modules.interview.mapper.InterviewMapper.class)
                .verifiedContact(company,mapper.item(company,lease.itemId()).applicationId()));
        assertFalse(queue.receipt(lease.itemId(),1,Receipt.DELIVERED));
    }
}
