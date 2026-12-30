package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class OfferResponseAccessPostgresTest extends OfferPostgresFixture {
    @Test
    void deadlineWhileBlocked() throws Exception {
        var issue=issued("date-lock");
        assertEquals(1,count("""
            SELECT count(*) FROM t_offer_dispatch WHERE deadline =
            timezone('Asia/Shanghai',(timezone('Asia/Shanghai',issued_at)::date+7)::timestamp)
            """));
        var source=java.util.Objects.requireNonNull(db.getDataSource());
        var pool=java.util.concurrent.Executors.newSingleThreadExecutor();
        try (var blocker=source.getConnection();var sql=blocker.createStatement()) {
            blocker.setAutoCommit(false);
            sql.execute("select offer_id from t_offer for update");
            var waiting=pool.submit(() -> respond(reply(issue,"ACCEPT")));
            boolean locked=false;
            for (int i=0;i<250 && !locked;i++) {
                try(var result=sql.executeQuery("select exists(select from pg_locks where not granted and pg_backend_pid()=any(pg_blocking_pids(pid)))")) {
                    result.next();
                    locked=result.getBoolean(1);
                }
                if (!locked) Thread.sleep(20);
            }
            assertTrue(locked);
            sql.executeUpdate("update t_offer_dispatch set issued_at=now()-interval '7 days',deadline=clock_timestamp()");
            blocker.commit();
            rejected(waiting.get(10,TimeUnit.SECONDS));
        } finally { pool.shutdownNow(); }
        assertEquals(0,count("select count(*) from t_offer_response"));
        assertEquals(1,count("select count(*) from t_seat_occupation where released_at is null"));
        var dispute=action(issue,2,"dispute");
        dispute.put("operation","DISPUTE");
        dispute.put("issueSeq",1);
        success(submit(HR,"/offer/followup",dispute));
        assertEquals(1,count("select count(*) from t_offer_followup where operation='DISPUTE'"));
        bean(org.openats.modules.offer.service.OfferLifecycleService.class).expire();
        assertEquals(1,count("select count(*) from t_offer_dispatch where state='EXPIRED'"));
    }

    @Test
    void expiryBeforeScanner() throws Exception {
        var issue=issued("expired");
        var api=bean(org.openats.modules.application.api.OnlineOffer.class);
        assertNotNull(api.current(application).deadline());
        db.update("update t_offer_dispatch set issued_at=now()-interval '8 days', deadline=now()");
        assertNull(api.current(application));
        rejected(respond(reply(issue,"ACCEPT")));
        var scanner=bean(org.openats.modules.offer.service.OfferLifecycleService.class);
        scanner.expire();
        scanner.expire();
        assertEquals(1,count("select count(*) from t_offer_dispatch where state='EXPIRED'"));
        var form=action(issue,3,"expiry-release");
        form.put("operation","RELEASE");
        form.put("issueSeq",1);
        success(submit(HR,"/offer/settle",form));
    }

    @Test
    void dispatchLifecycle() throws Exception {
        var issue=issued("lifecycle");
        var withdraw=action(issue,2,"withdraw");
        withdraw.put("operation","WITHDRAW");
        withdraw.put("issueSeq",1);
        rejected(submit(BACKUP,"/offer/followup",withdraw));
        success(submit(HR,"/offer/followup",withdraw));
        rejected(respond(reply(issue,"ACCEPT")));
        var release=action(issue,3,"settle");
        release.put("operation","RELEASE");
        release.put("issueSeq",1);
        rejected(submit(BACKUP,"/offer/settle",release));
        db.execute("alter table t_application add constraint fixture_stop check(stage!='OFFER_CLOSED')");
        try {
            rejected(submit(HR,"/offer/settle",release));
            assertEquals(1,count("select count(*) from t_seat_occupation where released_at is null"));
            assertEquals(0,count("select count(*) from t_offer_followup where operation='RELEASE'"));
        } finally { db.execute("alter table t_application drop constraint fixture_stop"); }
        success(submit(HR,"/offer/settle",release));
        success(submit(HR,"/offer/settle",release));
        assertEquals("OFFER_CLOSED",db.queryForObject("select stage from t_application where application_id=?",String.class,application));
    }

    @Test
    void withdrawalRace() throws Exception {
        var issue=issued("withdraw-race");
        var form=action(issue,2,"withdraw");
        form.put("operation","WITHDRAW");
        form.put("issueSeq",1);
        rejected(orderedRace(() -> respond(reply(issue,"ACCEPT")), () -> submit(HR,"/offer/followup",form)));
        assertEquals(1,count("SELECT count(*) FROM t_offer_response WHERE decision='ACCEPT'"));
    }

    @Test
    void correctedDispatch() throws Exception { correctAndReply(false); }

    @Test
    void correctedApproval() throws Exception { correctAndReply(true); }

    private void correctAndReply(boolean approval) throws Exception {
        var issue=issued("correction");
        var form=action(issue,2,"correct");
        form.put("operation","CORRECT");
        form.put("issueSeq",1);
        form.put("replacement",Map.of("amount","12000","currency","CNY","period","MONTH"));
        rejected(submit(HR,"/offer/followup",form));
        form.put("unsignedVerified",true);
        success(submit(HR,"/offer/followup",form));
        var api=bean(org.openats.modules.application.api.OnlineOffer.class);
        assertNull(api.current(application));
        form.remove("replacement");
        form.put("contentVersion",2);
        form.put("expectedVersion",3);
        form.put("requestId","resend");
        form.put("operation","RESEND");
        form.put("ruleVersion","v1");
        rejected(submit(HR,"/offer/followup",form));
        form.put("operation","NOTIFY");
        form.put("requestId","verified");
        success(submit(HR,"/offer/followup",form));
        form.put("expectedVersion",4);
        form.put("operation","RESEND");
        form.put("requestId","resend");
        if (!approval) {
            success(submit(HR,"/opening/freezeSeat",freeze(inventory(opening),0,"before-reissue")));
            rejected(submit(HR,"/offer/followup",form));
            success(submit(HR,"/opening/unfreezeSeat",freeze(inventory(opening),0,"resume-reissue")));
        }
        if (approval) {
            long reviewer=enableReview();
            rejected(submit(HR,"/offer/followup",form));
            var cmd=new HashMap<String,Object>(Map.of("offerId",issue.required("offerId").asLong(),
                    "expectedVersion",4,"contentVersion",2,"ruleVersion","v1","requestId","approve-correction"));
            var decision=requestReview(cmd,reviewer);
            checkRestore();
            decision.put("contentVersion",2);
            success(submit(BACKUP,"/offer/decide",decision));
        }
        success(submit(HR,"/offer/followup",form));
        assertEquals(2,api.current(application).issueSeq());
        if (approval) checkRestore();
        var answer=reply(issue,"ACCEPT");
        answer.put("expectedVersion",5);
        answer.put("contentVersion",2);
        answer.put("respondedAt",java.time.Instant.now().toString());
        rejected(respond(answer));
        answer.remove("issueSeq");
        rejected(respond(answer));
        answer.put("issueSeq",2);
        success(respond(answer));
        if (!approval) verifyReissueMetrics(issue);
    }

    private void verifyReissueMetrics(JsonNode issue) throws Exception {
        long id=issue.required("offerId").asLong();
        var report=bean(org.openats.modules.application.mapper.ReportMapper.class);
        var period=new org.openats.modules.application.dto.ReportDTO(company,null,List.of(opening),
                java.time.LocalDate.of(2025,1,1),java.time.LocalDate.now().plusDays(1));
        var facts=report.fills(period,report.cutoff(),false);
        assertEquals(1,facts.size());
        assertNotNull(facts.get(0).accepted());
        assertNull(facts.get(0).arrived());
        assertEquals(1,count("select count(*) from t_offer_issue"));
        assertEquals(2,count("select count(*) from t_offer_dispatch"));
        assertEquals(1,filtered(HR,"PENDING_ARRIVAL").required("total").asInt());
        long access=db.queryForObject("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash)
                VALUES (?,?,'fixture@example.invalid',repeat('c',64)) RETURNING access_id
                """,Long.class,company,application);
        var joining=bean(org.openats.modules.application.api.Joining.class);
        assertTrue(joining.apply(company,application,access,
                new org.openats.modules.application.api.Joining.Command(id,6L,"ABANDON","travel",null,null,null)));
        assertEquals(0,filtered(HR,"PENDING_ARRIVAL").required("total").asInt());
        assertEquals(1,filtered(HR,"PENDING_RELEASE").required("total").asInt());
        var release=action(issue,7,"after-reissue");
        release.put("issueSeq",2);
        release.put("contentVersion",2);
        release.put("operation","RELEASE");
        success(submit(HR,"/offer/settle",release));
        var after=report.fills(period,report.cutoff(),false);
        assertEquals(1,after.size());
        assertNotNull(after.get(0).released());
        assertNull(after.get(0).arrived());
        assertEquals(0L,report.work(period,report.cutoff()).stream().mapToLong(r -> r.pending()).sum());
    }

    @Test
    void onlineResponse() throws Exception {
        verifyOnline("ACCEPT");
    }

    @Test
    void onlineRejection() throws Exception {
        verifyOnline("REJECT");
    }

    @Test
    void competingReplies() throws Exception {
        verifyOnline("RACE");
    }

    @Test
    void portalWithdrawalBlocksAcceptance() throws Exception {
        verifyOnline("WITHDRAW");
    }

    private void verifyOnline(String decision) throws Exception {
        var issued = issued("online");
        long access = db.queryForObject("""
                INSERT INTO t_portal_access(company_id,application_id,email,reference_hash)
                VALUES (?,?,'fixture@example.invalid',repeat('a',64)) RETURNING access_id
                """,Long.class,company,application);
        var api = bean(org.openats.modules.application.api.OnlineOffer.class);
        var offer = api.current(application);
        var reply = new org.openats.modules.application.api.OnlineOffer.Reply(offer.offerId(),offer.version(),
                offer.contentVersion(),offer.occupationId(),decision,offer.issueSeq());
        if ("RACE".equals(decision)) {
            var online = new org.openats.modules.application.api.OnlineOffer.Reply(offer.offerId(),offer.version(),
                    offer.contentVersion(),offer.occupationId(),"ACCEPT",offer.issueSeq());
            var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
            try {
                var results = pool.<Boolean>invokeAll(List.of(
                        () -> api.respond(company,application,access,online),
                        () -> respond(reply(issued,"REJECT")).required("code").asInt()==0));
                boolean accepted = results.get(0).get();
                assertNotEquals(accepted,results.get(1).get());
                responseFacts(accepted);
            } finally {
                pool.shutdownNow();
            }
            return;
        }
        if ("WITHDRAW".equals(decision)) {
            var token = java.util.UUID.randomUUID().toString();
            var digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            db.update("UPDATE t_portal_access SET session_hash=?,session_until=now()+interval '1 minute' WHERE access_id=?",digest,access);
            long version = db.queryForObject("SELECT version FROM t_application WHERE application_id=?",Long.class,application);
            var portal = bean(org.openats.modules.application.service.PortalService.class);
            assertEquals("PENDING",portal.withdraw(token,version).getData().withdrawal());
            rejected(respond(reply(issued,"ACCEPT")));
            assertFalse(api.respond(company,application,access,new org.openats.modules.application.api.OnlineOffer.Reply(
                    offer.offerId(),offer.version(),offer.contentVersion(),offer.occupationId(),"ACCEPT",offer.issueSeq())));
            assertEquals(0,count("SELECT count(*) FROM t_offer_response"));
            return;
        }
        assertFalse(api.respond(company,application+1,access,reply));
        assertFalse(api.respond(company,application,access,new org.openats.modules.application.api.OnlineOffer.Reply(
                offer.offerId(),offer.version(),offer.contentVersion()+1,offer.occupationId(),decision,offer.issueSeq())));
        assertTrue(api.respond(company,application,access,reply));
        assertTrue(api.respond(company,application,access,reply));
        assertNull(api.current(application));
        responseFacts("ACCEPT".equals(decision));
        rejected(respond(reply(issued,"ACCEPT".equals(decision) ? "REJECT" : "ACCEPT")));
        var timeline = bean(org.openats.modules.application.mapper.PortalMapper.class);
        assertTrue(timeline.progress(-1L).isEmpty());
        if ("ACCEPT".equals(decision)) {
            var before = timeline.progress(access);
            assertEquals("待到岗",before.get(before.size()-1).label());
            var form = arrival(issued,success(detail(HR,offer.offerId())));
            success(submit(HR,"/offer/confirmArrival",form));
            var after = timeline.progress(access);
            assertEquals(before.size()+1,after.size());
            assertEquals("已到岗",after.get(before.size()).label());
            assertNotNull(after.get(before.size()).enteredAt());
        }
        if ("REJECT".equals(decision)) {
            var ended = timeline.progress(access);
            assertEquals("应聘已结束",ended.get(ended.size()-1).label());
            var form = release(issued,success(detail(HR,offer.offerId())));
            var receipt = success(submit(HR,"/offer/confirmRelease",form));
            assertEquals(receipt,success(submit(HR,"/offer/confirmRelease",form)));
            assertEquals(1,count("SELECT count(*) FROM t_seat_occupation WHERE released_at IS NOT NULL"));
        }
    }

    @Test
    void offlineAuthorityAndVersion() throws Exception {
        var issued = issued("authorize");
        var request = reply(issued, "ACCEPT");
        for (long actor : List.of(BACKUP, SECOND_MANAGER)) rejected(submit(actor, "/offer/respondOffline", request));
        var reduced = ACTIONS.stream().filter(a -> !a.equals("OFFER_RESPOND")).sorted().toList();
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", reduced), owner.required("assignmentId").asLong()));
        denied(respond(request));
        assertEquals(1, db.update("UPDATE t_recruiting_assignment SET actions=? WHERE assignment_id=?",
                String.join(",", ACTIONS.stream().sorted().toList()), owner.required("assignmentId").asLong()));
        for (var entry : Map.of("expectedVersion", 1, "contentVersion", 2, "occupationId", 999999L,
                "evidence", " ", "respondedAt", "2099-01-01T00:00:00Z", "recordedBy", HR).entrySet()) {
            var invalid = new HashMap<>(request);
            invalid.put(entry.getKey(), entry.getValue());
            rejected(respond(invalid));
        }
        var early = new HashMap<>(request);
        early.put("respondedAt", Instant.parse(issued.required("issuedAt").asText()).minusSeconds(60).toString());
        rejected(respond(early));
        assertEquals(0, count("SELECT count(*) FROM t_offer_response"));
        var receipt = success(respond(request));
        hidden(receipt);
        assertEquals(receipt, success(respond(request)));
        rejected(respond(reply(issued, "REJECT")));
        request.put("decision", "REJECT");
        rejected(respond(request));
        responseFacts(true);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void oppositeDecisionsCommitOrder(boolean acceptFirst) throws Exception {
        var issued = issued("ordered");
        var first = reply(issued, acceptFirst ? "ACCEPT" : "REJECT");
        var second = reply(issued, acceptFirst ? "REJECT" : "ACCEPT");
        rejected(orderedRace(() -> respond(first), () -> respond(second)));
        success(respond(first));
        responseFacts(acceptFirst);
        assertEquals(1, count("SELECT count(*) FROM t_offer_action"));
    }

    @Test
    void oppositeDecisionsRace() throws Exception {
        var issued = issued("race");
        var replies = concurrently(() -> respond(reply(issued, "REJECT")), () -> respond(reply(issued, "ACCEPT")));
        int winner = replies.get(0).required("code").asInt() == 0 ? 0 : 1;
        var accepted = success(replies.get(winner));
        rejected(replies.get(1 - winner));
        assertEquals(accepted, success(respond(reply(issued, winner == 1 ? "ACCEPT" : "REJECT"))));
        responseFacts(winner == 1);
        assertEquals(1, count("SELECT count(*) FROM t_offer_action"));
    }

    @Test
    void auditSeparatesMenuDenialFromBusinessDenialWithoutRevealingExistence() throws Exception {
        initializeNorth();
        var issued = issued("audit");
        long id = issued.required("offerId").asLong();
        var path = "/offer/detail/{id}";
        var ownerView = success(audited(HR, get(path, id), null, AMOUNT));
        assertEquals(AMOUNT, ownerView.required("amount").asText());
        var menuDenied = audited(MANAGER, get(path, id), "AuthorizationDeniedException|AccessDeniedException", AMOUNT);
        denied(menuDenied);
        assertEquals(menuDenied, detail(MANAGER, Long.MAX_VALUE));
        var scopedDenied = audited(SECOND_MANAGER, get(path, id), null, AMOUNT);
        denied(scopedDenied);
        assertEquals(scopedDenied, detail(SECOND_MANAGER, Long.MAX_VALUE));
        assertEquals(scopedDenied, detail(BACKUP, id));
    }

    @Test
    void auditExcludesEvidenceAcrossDecisionReplayAndRevocation() throws Exception {
        var issued = issued("audit-proof");
        var command = reply(issued, "ACCEPT");
        var proof = "private-offline-proof-9105";
        command.put("evidence", proof);
        var payload = json.writeValueAsBytes(command);
        for (int attempt = 0; attempt < 2; attempt++) {
            var receipt = success(audited(HR, post("/offer/respondOffline").contentType(MediaType.APPLICATION_JSON)
                    .content(payload), null, proof, AMOUNT));
            hidden(receipt);
            assertFalse(receipt.toString().contains(proof));
        }
        long id = issued.required("offerId").asLong();
        assertFalse(success(detail(HR, id)).toString().contains(proof));
        success(send(MANAGER, "revoke", revoke(owner, "end-access")));
        denied(audited(HR, post("/offer/respondOffline").contentType(MediaType.APPLICATION_JSON)
                .content(payload), null, proof, AMOUNT));
        assertEquals(1, count("SELECT count(*) FROM t_offer_response"));
        assertEquals(1, count("SELECT count(*) FROM t_offer_action"));
    }

    @Test
    void rejectedBindingHasOnlySafeMetadata() throws Exception {
        String marker = "invalid-quote-51003";
        var form = draft("invalid-input");
        form.put("amount", marker);
        var invalid = audited(HR, post("/offer/create").contentType(MediaType.APPLICATION_JSON)
                .header("User-Agent", marker).content(json.writeValueAsBytes(form)),
                "MethodArgumentNotValidException", marker);
        rejected(invalid);
        assertFalse(invalid.toString().contains(marker));
        form.put("unexpected", marker);
        rejected(audited(HR, post("/offer/create").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(form)), "HttpMessageNotReadableException", marker));
        counts(0);
    }
}
