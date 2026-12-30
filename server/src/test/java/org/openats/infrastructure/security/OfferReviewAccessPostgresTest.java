package org.openats.infrastructure.security;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class OfferReviewAccessPostgresTest extends OfferPostgresFixture {
    @Test
    void versionedTemplate() throws Exception {
        enableCatalog();
        success(perform(MANAGER,get("/offer/config/{company}",company)));
        rejected(perform(HR,get("/offer/config/{company}",company)));
        success(perform(HR,get("/offer/catalog/{company}",company)));
        rejected(perform(HR,get("/offer/catalog/{company}",company+999)));
        var template = config("WELCOME","Welcome {title} at {location}");
        rejected(submit(HR,"/offer/config",template));
        rejected(submit(MANAGER,"/offer/config",config("BAD","{salary}")));
        success(submit(MANAGER,"/offer/config",template));
        rejected(submit(MANAGER,"/offer/config",template));
        var form = draft("first");
        form.put("templateCode","WELCOME");
        form.put("templateRevision",1);
        var first = success(save(form));
        long id = first.required("offerId").asLong();
        var original = history(id).get(0);
        assertTrue(original.path("snapshot").path("body").asText().startsWith("Welcome "));
        template.put("revision",1);
        template.put("body","New {department}");
        success(submit(MANAGER,"/offer/config",template));
        assertEquals(first,success(save(form)));
        form.put("requestId","second");
        rejected(save(form));
        form.putAll(Map.of("draftVersion",1,"contentVersion",1,"reviseOfferId",id,"templateRevision",2,"amount","123.45"));
        var second = success(save(form));
        assertEquals(2,second.required("contentVersion").asInt());
        assertEquals(second,success(save(form)));
        form.put("requestId","stale");
        rejected(save(form));
        template.put("revision",2);
        template.put("enabled",false);
        success(submit(MANAGER,"/offer/config",template));
        var inactive = draft("inactive");
        inactive.put("templateCode","WELCOME");
        inactive.put("templateRevision",2);
        rejected(save(inactive));
        assertEquals(original,history(id).get(1));
        assertEquals("123.45",history(id).get(0).required("amount").asText());
        allowIssue();
        var issue = new HashMap<String,Object>(Map.of("offerId",id,"ruleVersion","v1","requestId","issued",
                "expectedVersion",2,"contentVersion",1));
        rejected(issue(issue));
        issue.put("contentVersion",2);
        assertEquals(2,success(issue(issue)).required("contentVersion").asInt());
        db.update("UPDATE t_recruiting_assignment SET fields='' WHERE assignment_id=?", owner.required("assignmentId").asLong());
        var redacted = history(id);
        hidden(redacted);
        assertFalse(redacted.toString().contains("123.45"));
        assertTrue(redacted.findValues("snapshot").isEmpty());
        rejected(perform(BACKUP,get("/offer/history/{id}",id)));
    }

    @Test
    void structuredTerms() throws Exception {
        enableCatalog();
        var config = config("BONUS",null);
        success(submit(MANAGER,"/offer/config",config));
        var form = draft("bonus");
        rejected(save(form));
        var item = new HashMap<String,Object>(Map.of("code","BONUS","revision",1,"amount","420.10","currency","EUR","period","YEAR"));
        form.put("items",List.of(item));
        for (var bad : Map.of("currency","USD","period","MONTH","amount","-1","revision",2).entrySet()) {
            var original = item.put(bad.getKey(),bad.getValue());
            rejected(save(form));
            item.put(bad.getKey(),original);
        }
        counts(0);
        var id = success(save(form)).required("offerId").asLong();
        assertEquals("420.10",history(id).get(0).path("snapshot").path("items").get(0).required("amount").asText());
        item.put("amount","999");
        rejected(save(form));
        counts(1);
        allowIssue();
        success(issue(Map.of("offerId",id,"expectedVersion",1,"contentVersion",1,"requestId","send","ruleVersion","v1")));
        var offer = bean(org.openats.modules.application.api.OnlineOffer.class).current(application);
        assertTrue(offer.items().isEmpty());
    }

    @Test
    void concurrentRevisionAndCandidateProjection() throws Exception {
        enableCatalog();
        var bonus = config("BONUS",null);
        bonus.put("visible",true);
        success(submit(MANAGER,"/offer/config",bonus));
        success(submit(MANAGER,"/offer/config",config("WELCOME","Welcome {title}")));
        var form = draft("first");
        form.put("items",List.of(Map.of("code","BONUS","revision",1,"amount","28.15","currency","EUR","period","YEAR")));
        long id = success(save(form)).required("offerId").asLong();
        form.putAll(Map.of("requestId","second","reviseOfferId",id,"draftVersion",1,"contentVersion",1,
                "templateCode","WELCOME","templateRevision",1));
        var other = new HashMap<>(form);
        other.put("requestId","different");
        var replies = concurrently(() -> save(form), () -> save(other));
        assertEquals(1,replies.stream().filter(r -> r.required("code").asInt()==0).count());
        assertEquals(2,history(id).size());
        allowIssue();
        success(issue(Map.of("offerId",id,"expectedVersion",2,"contentVersion",2,"requestId","send","ruleVersion","v1")));
        var offer = bean(org.openats.modules.application.api.OnlineOffer.class).current(application);
        assertEquals("Welcome "+offer.title(),offer.body());
        assertEquals("28.15",offer.items().get(0).amount());
        assertEquals(2L,offer.contentVersion());
        other.putAll(Map.of("requestId","after","draftVersion",3,"contentVersion",2));
        rejected(save(other));
    }

    @Test
    void submitAndTransferReview() throws Exception {
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES (43007,359)");
        var approval = bean(RecruitingApprovalProperties.class).getApprovals().get(0);
        var actions = new java.util.ArrayList<>(approval.getActions());
        actions.add("OFFER_APPROVE");
        approval.setActions(actions);
        approval.setApproverEmployeeIds(List.of(HR,BACKUP,OTHER));
        var self = reviewer(HR);
        var send = command("review",application,seat);
        long id = (Long)send.get("offerId");
        var rule = rule(WEST,"v1");
        rule.setIssueEnabled(true);
        bean(OfferProperties.class).setRules(List.of(rule));
        rejected(issue(send));
        assertEquals("UNMAPPED",success(perform(HR,get("/offer/reviewOptions/{id}",id))).path("mode").asText());
        rule.setApprovalMode("SINGLE");
        rejected(issue(send));
        rejected(perform(BACKUP,get("/offer/reviewOptions/{id}",id)));
        var options = success(perform(HR,get("/offer/reviewOptions/{id}",id)));
        assertEquals(0,options.required("reviewers").size());
        var form = new HashMap<>(send);
        form.putAll(Map.of("roundNo",0,"taskVersion",0,"reason","verify","reviewerAssignment",self.required("assignmentId").asLong()));
        rejected(submit(HR,"/offer/submitReview",form));
        var badGrant = grant(company,"review-no-salary");
        badGrant.putAll(Map.of("employeeId",BACKUP,"roleCode","R11","actions",List.of("OFFER_APPROVE"),"fields",List.of()));
        rejected(send(MANAGER,"grant",badGrant));
        var first = reviewer(BACKUP);
        var second = reviewer(OTHER);
        form.put("reviewerAssignment",first.required("assignmentId").asLong());
        rejected(submit(OTHER,"/offer/submitReview",form));
        long assignment = first.required("assignmentId").asLong();
        db.update("UPDATE t_recruiting_assignment SET department_id=? WHERE assignment_id=?",EAST,assignment);
        rejected(submit(HR,"/offer/submitReview",form));
        db.update("UPDATE t_recruiting_assignment SET department_id=NULL WHERE assignment_id=?",assignment);
        db.update("UPDATE t_offer_content SET author_id=? WHERE offer_id=?",BACKUP,id);
        rejected(submit(HR,"/offer/submitReview",form));
        db.update("UPDATE t_offer_content SET author_id=? WHERE offer_id=?",HR,id);
        db.update("DELETE FROM t_role_menu WHERE role_id=43007 AND menu_id=359");
        rejected(submit(HR,"/offer/submitReview",form));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43007,359)");
        assertEquals(0,count("SELECT count(*) FROM t_offer_review"));
        var parallel = concurrently(() -> submit(HR,"/offer/submitReview",form), () -> submit(HR,"/offer/submitReview",form));
        var receipt = success(parallel.get(0));
        assertEquals(receipt,success(parallel.get(1)));
        assertEquals(receipt,success(submit(HR,"/offer/submitReview",form)));
        assertEquals(1,success(reviews(BACKUP)).size());
        hidden(success(reviews(BACKUP)));
        var path = "/offer/review/{id}/{round}/{version}";
        assertEquals(AMOUNT,success(perform(BACKUP,get(path,id,1,1))).required("amount").asText());
        rejected(perform(OTHER,get(path,id,1,1)));
        assertEquals(0,success(reviews(OTHER)).size());
        assertEquals(0,success(reviews(HR)).size());
        form.putAll(Map.of("roundNo",1,"taskVersion",1,"requestId","move","reviewerAssignment",second.required("assignmentId").asLong()));
        assertEquals(2,success(submit(HR,"/offer/submitReview",form)).required("taskVersion").asInt());
        assertEquals(0,success(reviews(BACKUP)).size());
        rejected(perform(BACKUP,get(path,id,1,1)));
        rejected(perform(BACKUP,get(path,id,1,2)));
        rejected(perform(OTHER,get(path,id,1,1)));
        assertEquals(AMOUNT,success(perform(OTHER,get(path,id,1,2))).required("amount").asText());
        form.put("requestId","stale");
        rejected(submit(HR,"/offer/submitReview",form));
        assertEquals(2,count("SELECT count(*) FROM t_offer_review_event"));
        success(send(MANAGER,"revoke",revoke(second,"remove-reviewer")));
        rejected(reviews(OTHER));
        rejected(perform(OTHER,get(path,id,1,2)));
        rule.setApprovalMode("EXEMPT");
        rejected(issue(send));
        var update = draft("replace");
        update.putAll(Map.of("reviseOfferId",id,"draftVersion",1,"contentVersion",1));
        success(save(update));
        assertEquals(1,count("SELECT count(*) FROM t_offer_review WHERE status='SUPERSEDED'"));
        assertEquals(0,count("SELECT count(*) FROM t_seat_occupation"));
    }

    @Test
    void approvalDecision() throws Exception {
        long reviewer = enableReview();
        var send = command("approved",application,seat);
        var decision = requestReview(send,reviewer);
        var query = Map.of("companyId",company,"scope","MINE","kind","OFFER","pageNum",1,"pageSize",10);
        var page = success(submit(BACKUP,"/workbench/queryPage",query));
        assertEquals(1,page.required("total").asInt());
        hidden(page);
        rejected(submit(HR,"/offer/decide",decision));
        var denied = new HashMap<>(decision);
        denied.put("decision","RETURNED");
        rejected(submit(BACKUP,"/offer/decide",denied));
        var receipt = success(submit(BACKUP,"/offer/decide",decision));
        assertEquals(receipt,success(submit(BACKUP,"/offer/decide",decision)));
        denied.put("reason","different");
        rejected(submit(BACKUP,"/offer/decide",denied));
        assertEquals(0,success(submit(BACKUP,"/workbench/queryPage",query)).required("total").asInt());
        db.update("UPDATE t_recruiting_assignment SET fields='' WHERE assignment_id=?",reviewer);
        rejected(issue(send));
        db.update("UPDATE t_recruiting_assignment SET fields='SALARY' WHERE assignment_id=?",reviewer);
        var policy = bean(OfferProperties.class).getRules().get(0);
        policy.setVersion("v2");
        send.put("ruleVersion","v2");
        rejected(issue(send));
        policy.setVersion("v1");
        send.put("ruleVersion","v1");
        success(issue(send));
        assertEquals(1,count("SELECT count(*) FROM t_offer_issue WHERE approval_mode='SINGLE' AND approval_round=1"));
    }

    @Test
    void approvalRaceAndRevision() throws Exception {
        var send = command("round",application,seat);
        var approve = requestReview(send,enableReview());
        var reject = new HashMap<>(approve);
        reject.putAll(Map.of("decision","RETURNED","requestId","reject","reason","revise"));
        var replies = concurrently(() -> submit(BACKUP,"/offer/decide",approve), () -> submit(BACKUP,"/offer/decide",reject));
        assertEquals(1,replies.stream().filter(v -> v.required("code").asInt()==0).count());
        assertEquals(1,count("SELECT count(*) FROM t_offer_review_event WHERE decision IS NOT NULL"));
        var revision = draft("revision");
        revision.putAll(Map.of("reviseOfferId",send.get("offerId"),"draftVersion",1,"contentVersion",1,"amount","400"));
        success(save(revision));
        send.putAll(Map.of("expectedVersion",2,"contentVersion",2));
        rejected(issue(send));
        assertEquals(0,count("SELECT count(*) FROM t_seat_occupation"));
    }

    @Test
    void competingApprovals() throws Exception {
        long reviewer = enableReview();
        long other = register("second");
        advance(other,"move-second");
        var a = command("first",application,seat);
        var b = command("second",other,seat);
        for (var send : List.of(a,b)) success(submit(BACKUP,"/offer/decide",requestReview(send,reviewer)));
        contest(a,b);
    }
}
