package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** A01/A02/A14/A29 on the real MVC chain, with committed state checked on an independent connection. */
class OpeningAccessPostgresTest extends RecruitingPostgresFixture {
    private static final long LEAD = BACKUP, EAST_HR = WILDCARD, NORTH_HR = 41009;
    private long main;
    private long north;
    private long originalAssignment;

    @BeforeEach
    void prepareOpenings() throws Exception {
        db.batchUpdate("""
                INSERT INTO t_employee (employee_id,login_name,login_pwd,actual_name,department_id,
                                        disabled_flag,deleted_flag,administrator_flag)
                VALUES (41009,'staff-41009','','North HR',42003,false,false,false)
                """, """
                INSERT INTO t_role (role_id,role_name,role_code) VALUES (43003,'Opening','opening')
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES (43003,321),(43003,322),(43003,323),(43003,369),(43003,370),(43003,371),(43003,372),
                    (43003,373),(43003,374),(43003,375),(43001,373),(43001,374),(43001,375)
                """, """
                INSERT INTO t_role_employee (role_id,employee_id)
                VALUES (43003,41003),(43003,41004),(43003,41005),(43003,41008),(43003,41009)
                """);
        db.update("UPDATE t_employee SET department_id=? WHERE employee_id=?", EAST, EAST_HR);
        for (long employee : List.of(OTHER, LEAD, NORTH_HR)) startSession(employee);
        var approved = approval("main", MANAGER, List.of(EAST, WEST), List.of(MANAGER, HR, OTHER, LEAD, EAST_HR));
        approved.setManagerEmployeeIds(List.of(LEAD));
        approved.setConfigActions(List.of("TEMPLATE_QUERY", "TEMPLATE_SAVE"));
        approved.setActions(List.of("OPENING_READ", "OPENING_CREATE", "OPENING_REASSIGN", "OPENING_REVISE_JD",
                "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE"));
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved,
                approval("north", SECOND_MANAGER, List.of(NORTH), List.of(SECOND_MANAGER, NORTH_HR))));
        main = initialize().required("companyId").asLong();
        north = initializeNorth();
        originalAssignment = assign(HR, WEST);
        assign(OTHER, WEST);
        assign(LEAD, WEST);
        assign(EAST_HR, EAST);
        assign(NORTH_HR, NORTH);
    }

    private long assign(long employee, long department) throws Exception {
        var command = grant(department == NORTH ? north : main, "assign-" + employee);
        command.put("employeeId", employee);
        command.put("departmentId", department);
        command.put("approvalRef", department == NORTH ? "north" : "main");
        command.put("actions", List.of("OPENING_CREATE", "OPENING_READ"));
        if (employee == HR || employee == EAST_HR) command.put("actions", List.of("OPENING_CREATE", "OPENING_READ",
                "OPENING_REVISE_JD",
                "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY", "OPENING_STOP_INTAKE", "OPENING_RESUME_INTAKE"));
        if (employee == LEAD) {
            command.put("roleCode", "R03");
            command.put("actions", List.of("OPENING_CREATE", "OPENING_READ", "OPENING_REASSIGN"));
        }
        return success(send(department == NORTH ? SECOND_MANAGER : MANAGER, "grant", command))
                .required("assignmentId").asLong();
    }

    @AfterEach
    void clearOpenings() {
        db.batchUpdate("DELETE FROM t_opening_publication", "DELETE FROM t_form_revision WHERE save_request='test-save'", "UPDATE t_opening SET jd_revision_no=NULL", "DELETE FROM t_opening_jd_revision",
                "DELETE FROM t_opening_jd_template", "DELETE FROM t_opening_receipt", "DELETE FROM t_opening_handoff",
                "DELETE FROM t_opening_seat", "DELETE FROM t_opening_period", "DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43003", "DELETE FROM t_role_menu WHERE role_id=43003",
                "DELETE FROM t_role WHERE role_id=43003", "DELETE FROM t_employee WHERE employee_id=41009");
    }

    private Map<String, Object> create(long owner, String key) {
        long department = owner == NORTH_HR ? NORTH : owner == EAST_HR ? EAST : WEST;
        return new HashMap<>(Map.of("requestId", key, "companyId", department == NORTH ? north : main,
                "departmentId", department, "title", "Analyst", "location", "Fixture",
                "ownerEmployeeId", owner, "seatCount", 2, "targetDate", "2035-03-10"));
    }

    private JsonNode write(long actor, String operation, Map<String, ?> body) throws Exception {
        return perform(actor, post("/opening/" + operation).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    private JsonNode detail(long actor, long opening) throws Exception {
        return perform(actor, get("/opening/detail/{id}", opening));
    }

    private JsonNode page(long actor, int number) throws Exception {
        return success(write(actor, "queryPage", Map.of("pageNum", number, "pageSize", 1,
                "keyword", "Analyst", "companyId", main)));
    }

    private JsonNode publicJobs() throws Exception {
        var result = mvc.perform(get("/careers/jobs")).andReturn().getResponse();
        assertEquals(200, result.getStatus());
        return success(json.readTree(result.getContentAsByteArray()));
    }

    @Test
    void publicationRequiresGrantsAndTracksIntakeWithoutLeakingInternalFields() throws Exception {
        long id = success(write(HR, "create", create(HR, "career"))).required("openingId").asLong();
        success(write(HR, "reviseJD", Map.of("openingId", id, "expectedVersion", 1,
                "responsibilities", "Build", "requirements", "SQL", "bodyFormat", "PLAIN", "requestId", "career-jd")));
        var content = new HashMap<String, Object>(Map.of("title", "数据分析", "englishTitle", "Analyst",
                "location", "Shanghai", "description", "岗位职责", "englishDescription", "Build",
                "category", "CAMPUS", "requiredFields", List.of("EDUCATION"), "currency", "CNY", "payPeriod", "MONTH"));
        var body = Map.of("openingId", id, "expectedVersion", 2, "startsAt", "2020-01-01T00:00:00Z",
                "endsAt", "2099-01-01T00:00:00Z", "content", content);
        denied(write(EAST_HR, "publish", body));
        denied(detail(EAST_HR, id));
        db.update("""
                INSERT INTO t_form_revision(company_id,kind,code,revision,version,status,definition,created_by,
                    created_assignment_id,save_request,save_digest,published_by,published_assignment_id,published_at,
                    publish_request,publish_digest)
                SELECT company_id,'APPLICATION','HOURLY',1,2,'PUBLISHED','{"fields":[]}',owner_employee_id,
                    owner_assignment_id,'test-save',repeat('a',64),owner_employee_id,owner_assignment_id,now(),
                    'test-publish',repeat('b',64) FROM t_opening WHERE opening_id=?
                """,id);
        var forms = success(detail(HR, id)).required("publishedForms");
        assertEquals(1, forms.size());
        assertEquals("HOURLY", forms.get(0).required("code").asText());
        assertEquals(3, forms.get(0).size());
        content.put("disclosePay", true);
        assertNotEquals(0, write(HR, "publish", body).required("code").asInt());
        content.put("minimum", 8000);
        content.put("maximum", 12000);
        var publication = success(audited(HR, post("/opening/publish").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)), null, "数据分析", "岗位职责", "12000"));
        assertNotEquals(0, write(HR, "publish", body).required("code").asInt());
        var jobs = publicJobs();
        assertEquals(1, jobs.size());
        assertEquals(publication.asLong(), jobs.get(0).required("publicationId").asLong());
        assertFalse(jobs.toString().contains("ownerEmployeeId"));
        assertTrue(jobs.toString().contains("EDUCATION"));
        db.update("UPDATE t_opening_publication SET content=content||jsonb_build_object('budget',997733,'disclosePay',false) WHERE publication_id=?",publication.asLong());
        String hidden = publicJobs().get(0).required("content").asText();
        assertFalse(hidden.contains("997733") || hidden.contains("8000") || hidden.contains("12000"));
        db.update("UPDATE t_opening_publication SET content=(content-'budget')||jsonb_build_object('disclosePay',true) WHERE publication_id=?",publication.asLong());
        var policy=bean(org.openats.modules.opening.config.CareersPolicy.class);
        assertEquals(404,mvc.perform(get("/careers/embed")).andReturn().getResponse().getStatus());
        try {
            policy.setEmbedOrigins(List.of("https://jobs.example.invalid"));
            var embed=mvc.perform(get("/careers/embed").param("lang","en")).andReturn().getResponse();
            assertTrue(embed.getHeader("Content-Security-Policy").contains("frame-ancestors https://jobs.example.invalid"));
            assertTrue(embed.getContentAsString().contains("Analyst"));
            assertFalse(embed.getContentAsString().contains("<form"));
            var replacement=new HashMap<String,Object>(body);
            replacement.put("expectedVersion",3);
            var unpublished=new HashMap<>(content);
            unpublished.remove("minimum"); unpublished.remove("maximum"); unpublished.put("disclosePay",false);
            replacement.put("content",unpublished);
            policy.setEnabled(false);
            assertTrue(publicJobs().isEmpty());
            assertNull(bean(org.openats.modules.opening.service.PublicationService.class).acceptingCompany(publication.asLong()));
            policy.setEnabled(true);
            policy.setPayRequiredOpenings(java.util.Set.of(id));
            assertNotEquals(0,write(HR,"publish",replacement).get("code").asInt());
            policy.setPayRequiredOpenings(java.util.Set.of());
            policy.setPayRequired(true);
            assertNotEquals(0,write(HR,"publish",replacement).get("code").asInt());
            assertEquals(publication.asLong(),publicJobs().get(0).get("publicationId").asLong());
        } finally {
            policy.setEnabled(true);
            policy.setPayRequired(false);
            policy.setPayRequiredOpenings(java.util.Set.of());
            policy.setEmbedOrigins(List.of());
        }
        db.update("UPDATE t_opening_period SET closed_at=statement_timestamp(), closed_by=?, "
                + "closed_assignment_id=?,close_reason='closed' WHERE opening_id=?", HR, originalAssignment, id);
        assertTrue(publicJobs().isEmpty());
        db.update("UPDATE t_opening_period SET closed_at=NULL,closed_by=NULL,closed_assignment_id=NULL,"
                + "close_reason=NULL WHERE opening_id=?", id);
        db.update("UPDATE t_opening SET intake_status='STOPPED' WHERE opening_id=?", id);
        assertTrue(publicJobs().isEmpty());
        db.update("UPDATE t_opening SET intake_status='ACCEPTING' WHERE opening_id=?", id);
        assertEquals(1, publicJobs().size());
        assertEquals(publication.asLong(), success(perform(HR, get("/opening/publication/" + id)))
                .required("publicationId").asLong());
        denied(perform(EAST_HR, get("/opening/publication/" + id)));
        denied(write(EAST_HR, "withdrawPublication/" + id + "/3", Map.of()));
        success(write(HR, "withdrawPublication/" + id + "/3", Map.of()));
        assertTrue(publicJobs().isEmpty());
        var next = new HashMap<String, Object>(body);
        next.put("expectedVersion", 4);
        success(write(HR, "publish", next));
        success(write(HR, "setConfidentiality", Map.of("openingId", id, "expectedVersion", 5,
                "confidential", true, "reason", "Private", "requestId", "hide")));
        assertTrue(publicJobs().isEmpty());
        next.put("expectedVersion", 6);
        assertNotEquals(0, write(HR, "publish", next).required("code").asInt());
        success(write(HR, "setConfidentiality", Map.of("openingId", id, "expectedVersion", 6,
                "confidential", false, "reason", "Normal", "requestId", "restore")));
        assertTrue(publicJobs().isEmpty());
    }

    @Test
    void concurrentTemplateAndJdReplay() throws Exception {
        var create = Map.of("companyId", main, "expectedVersion", 0, "scope", "COMPANY",
                "name", "General", "bodyFormat", "PLAIN", "responsibilities", "Build",
                "requirements", "SQL", "status", "ACTIVE", "requestId", "general");
        var created = concurrently(() -> write(MANAGER, "saveTemplate", create),
                () -> write(MANAGER, "saveTemplate", create));
        var first = success(created.get(0));
        assertEquals(first, success(created.get(1)));
        assertEquals(1, count("SELECT count(*) FROM t_opening_jd_template"));
        long source = first.required("templateId").asLong();
        long id = success(write(HR, "create", create(HR, "general-job"))).required("openingId").asLong();
        var publish = Map.of("openingId", id, "expectedVersion", 1, "templateId", source,
                "templateRevisionNo", 1, "responsibilities", "Build", "requirements", "SQL",
                "bodyFormat", "PLAIN", "requestId", "first-publish");
        var published = concurrently(() -> write(HR, "reviseJD", publish), () -> write(HR, "reviseJD", publish));
        var original = success(published.get(0));
        assertEquals(original, success(published.get(1)));
        assertEquals(1, count("SELECT count(*) FROM t_opening_jd_revision"));

        var edit = new HashMap<String, Object>(create);
        edit.put("templateId", source);
        edit.put("expectedVersion", 1);
        edit.put("responsibilities", "Ship");
        edit.put("requestId", "change");
        var apply = new HashMap<String, Object>(publish);
        apply.put("expectedVersion", 2);
        apply.put("requestId", "copy");
        var race = concurrently(() -> write(MANAGER, "saveTemplate", edit), () -> write(HR, "reviseJD", apply));
        assertEquals(2, success(race.get(0)).required("revisionNo").asInt());
        // Either order must leave an exact source reference. A superseded source must never be newly attached.
        boolean copied = race.get(1).required("code").asInt() == 0;
        if (!copied) assertEquals(write(HR, "reviseJD", apply).required("code"), race.get(1).required("code"));
        assertEquals(copied ? 2 : 1, count("SELECT count(*) FROM t_opening_jd_revision WHERE template_revision_no=1"));
        assertEquals(0, count("SELECT count(*) FROM t_opening_jd_revision WHERE responsibilities!='Build'"));
        var stale = new HashMap<>(apply);
        stale.put("requestId", "stale-template");
        stale.put("expectedVersion", copied ? 3 : 2);
        assertNotEquals(0, write(HR, "reviseJD", stale).required("code").asInt());

        db.update("DELETE FROM t_role_menu WHERE role_id=43003 AND menu_id=373");
        denied(write(HR, "reviseJD", publish));
        db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43003,373)");
        assertEquals(original, success(write(HR, "reviseJD", publish)));
        db.update("UPDATE t_recruiting_assignment SET actions='OPENING_READ' WHERE assignment_id=?", originalAssignment);
        denied(write(HR, "reviseJD", publish));
        bean(RecruitingApprovalProperties.class).getApprovals().get(0).setConfigActions(List.of("TEMPLATE_QUERY"));
        denied(write(MANAGER, "saveTemplate", create));
    }

    @Test
    void templateScopeAndSnapshots() throws Exception {
        var template = new HashMap<String, Object>(Map.of("companyId", main, "expectedVersion", 0,
                "scope", "DEPARTMENT", "departmentId", WEST, "name", "Engineering", "bodyFormat", "MARKDOWN",
                "responsibilities", "## Build", "requirements", "SQL", "status", "ACTIVE", "requestId", "create-jd"));
        denied(write(HR, "saveTemplate", template));
        var first = success(write(MANAGER, "saveTemplate", template));
        long source = first.required("templateId").asLong();
        assertEquals(first, success(write(MANAGER, "saveTemplate", template)));
        var create = create(HR, "private-job");
        create.put("confidential", true);
        long id = success(write(HR, "create", create)).required("openingId").asLong();
        long east = success(write(EAST_HR, "create", create(EAST_HR, "east-job"))).required("openingId").asLong();
        var query = new HashMap<String, Object>(Map.of("companyId", main, "pageNum", 1, "pageSize", 10));
        denied(write(HR, "templatePage", query));
        assertEquals(1, success(write(MANAGER, "templatePage", query)).required("total").asInt());
        query.put("openingId", east);
        assertEquals(0, success(write(EAST_HR, "templatePage", query)).required("total").asInt());
        query.put("openingId", id);
        denied(write(LEAD, "templatePage", query));
        denied(write(MANAGER, "templatePage", query));
        assertEquals(1, success(write(HR, "templatePage", query)).required("total").asInt());
        var revision = new HashMap<String, Object>(Map.of("openingId", id, "expectedVersion", 1,
                "templateId", source, "templateRevisionNo", 1, "responsibilities", "## Restricted",
                "requirements", "SQL", "bodyFormat", "MARKDOWN", "requestId", "publish-first"));
        denied(write(MANAGER, "reviseJD", revision));
        denied(write(OTHER, "reviseJD", revision));
        revision.put("openingId", east);
        denied(write(EAST_HR, "reviseJD", revision));
        revision.put("openingId", id);
        var published = success(write(HR, "reviseJD", revision));
        assertEquals(1, published.required("revisionNo").asInt());
        template.put("requirements", "Updated");
        assertNotEquals(0, write(MANAGER, "saveTemplate", template).required("code").asInt());
        template.put("requestId", "edit");
        template.put("templateId", source);
        template.put("expectedVersion", 1);
        template.remove("departmentId");
        assertNotEquals(0, write(MANAGER, "saveTemplate", template).required("code").asInt());
        template.put("scope", "COMPANY");
        denied(write(MANAGER, "saveTemplate", template));
        template.put("scope", "DEPARTMENT");
        template.put("departmentId", WEST);
        assertEquals(2, success(write(MANAGER, "saveTemplate", template)).required("revisionNo").asInt());
        template.put("requestId", "retire");
        template.put("expectedVersion", 2);
        template.put("status", "DISABLED");
        assertEquals(3, success(write(MANAGER, "saveTemplate", template)).required("revisionNo").asInt());
        assertEquals(0, success(write(HR, "templatePage", query)).required("total").asInt());
        query.remove("openingId");
        query.put("templateId", source);
        var archive = success(write(MANAGER, "templatePage", query));
        assertEquals(3, archive.required("total").asInt());
        assertFalse(archive.toString().contains("Restricted"));
        assertEquals(published, success(write(HR, "reviseJD", revision)));
        revision.put("requirements", "Other");
        assertNotEquals(0, write(HR, "reviseJD", revision).required("code").asInt());
        revision.put("expectedVersion", 2);
        revision.put("requestId", "publish-next");
        revision.put("templateRevisionNo", 3);
        assertNotEquals(0, write(HR, "reviseJD", revision).required("code").asInt());
        revision.remove("templateRevisionNo");
        revision.remove("templateId");
        success(write(HR, "reviseJD", revision));
        var job = success(detail(HR, id));
        assertEquals(2, job.required("jdRevisionNo").asInt());
        var old = job.required("jdHistory").required(1);
        assertEquals("SQL", old.required("requirements").asText());
        assertEquals("## Restricted", old.required("responsibilities").asText());
        assertEquals(1, old.required("templateRevisionNo").asInt());
        denied(detail(LEAD, id));
        var reverse = new HashMap<>(template);
        reverse.put("openingId", id);
        reverse.put("scope", "COMPANY");
        reverse.remove("departmentId");
        reverse.remove("templateId");
        reverse.put("status", "ACTIVE");
        reverse.put("expectedVersion", 0);
        reverse.put("requestId", "reverse");
        assertNotEquals(0, write(MANAGER, "saveTemplate", reverse).required("code").asInt());
        assertEquals(3, count("SELECT count(*) FROM t_opening_jd_template"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_jd_revision"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_receipt WHERE command='REVISE_JD'"));
        bean(RecruitingApprovalProperties.class).getApprovals().get(0).setConfigActions(List.of());
        denied(write(MANAGER, "saveTemplate", template));
    }

    @Test
    void confidentialScopeAndIntakeControl() throws Exception {
        long id = success(write(HR, "create", create(HR, "privacy"))).required("openingId").asLong();
        long period = success(detail(LEAD, id)).required("periodId").asLong();
        assertTrue(period > 0);
        var preview = Map.of("openingId", id, "expectedVersion", 1, "confidential", true);
        denied(write(LEAD, "changePreview", preview));
        assertTrue(success(write(HR, "changePreview", preview)).required("allowed").asBoolean());
        var restrict = Map.of("openingId", id, "expectedVersion", 1, "confidential", true,
                "reason", "Restrict", "requestId", "restrict");
        denied(write(LEAD, "setConfidentiality", restrict));
        var result = success(write(HR, "setConfidentiality", restrict));
        assertEquals(result, success(write(HR, "setConfidentiality", restrict)));
        denied(detail(LEAD, id));
        denied(detail(OTHER, id));
        assertEquals(0, page(LEAD, 1).required("total").asInt());
        assertEquals(1, page(HR, 1).required("total").asInt());
        var stop = Map.of("openingId", id, "expectedVersion", 2, "reason", "Pause", "requestId", "pause");
        denied(write(LEAD, "stopIntake", stop));
        var stopped = success(write(HR, "stopIntake", stop));
        assertEquals("STOPPED", success(detail(HR, id)).required("intakeStatus").asText());
        var resume = Map.of("openingId", id, "expectedVersion", 3, "reason", "Resume", "requestId", "resume");
        denied(write(LEAD, "resumeIntake", resume));
        success(write(HR, "resumeIntake", resume));
        assertEquals(stopped, success(write(HR, "stopIntake", stop)));
        var row = success(detail(HR, id));
        assertEquals(period, row.required("periodId").asLong());
        assertEquals(4, row.required("version").asInt());
        assertEquals("ACCEPTING", row.required("intakeStatus").asText());
        assertEquals(4, row.required("timeline").size());
        assertEquals(1, count("SELECT count(*) FROM t_opening_period"));
        assertNotEquals(0, write(HR, "changePreview", preview).required("code").asInt());
    }

    @Test
    void ownerUsesRecruiterEvenWhenManagerGrantIsNewer() throws Exception {
        denied(write(LEAD, "create", create(LEAD, "manager-only")));
        bean(RecruitingApprovalProperties.class).getApprovals().get(0).setManagerEmployeeIds(List.of(LEAD, HR));
        var manager = grant(main, "dual-role");
        manager.put("roleCode", "R03");
        manager.put("actions", List.of("OPENING_CREATE", "OPENING_READ", "OPENING_REASSIGN",
                "OPENING_CONFIDENTIAL_READ", "OPENING_CONFIDENTIALITY"));
        success(send(MANAGER, "grant", manager));
        var open = success(write(LEAD, "create", create(HR, "dual-owner")));
        assertEquals(originalAssignment, success(detail(HR, open.required("openingId").asLong()))
                .required("ownerAssignmentId").asLong());
        var secret = create(HR, "dual-secret");
        secret.put("confidential", true);
        var created = success(write(HR, "create", secret));
        assertEquals(originalAssignment, success(detail(HR, created.required("openingId").asLong()))
                .required("ownerAssignmentId").asLong());
        var source = success(write(OTHER, "create", create(OTHER, "peer")));
        long id = source.required("openingId").asLong();
        long previous = success(detail(OTHER, id)).required("ownerAssignmentId").asLong();
        success(write(LEAD, "reassign", Map.of("openingId", id, "ownerEmployeeId", HR,
                "previousAssignmentId", previous, "expectedVersion", source.required("version").asLong(),
                "reason", "Fixture handoff", "requestId", "dual-transfer")));
        assertEquals(originalAssignment, success(detail(HR, id)).required("ownerAssignmentId").asLong());
    }

    @Test
    void managerDelegationNeedsNamedApprovalAndCorrectRole() throws Exception {
        int before = count("SELECT count(*) FROM t_recruiting_assignment");
        var command = grant(main, "reject-manager");
        command.put("employeeId", HR);
        command.put("roleCode", "R03");
        command.put("actions", List.of("OPENING_READ", "OPENING_REASSIGN"));
        denied(send(MANAGER, "grant", command));
        command.put("roleCode", "R04");
        denied(send(MANAGER, "grant", command));
        assertEquals(before, count("SELECT count(*) FROM t_recruiting_assignment"));
        assertEquals(0, count("SELECT count(*) FROM t_recruiting_receipt WHERE request_id='reject-manager'"));
    }

    @Test
    void creationChecksScope() throws Exception {
        denied(write(ADMIN, "create", create(HR, "admin")));
        denied(write(HR, "create", create(EAST_HR, "foreign-dept")));
        denied(write(HR, "create", create(NORTH_HR, "foreign-company")));
        var bad = create(HR, "wrong-owner");
        bad.put("ownerEmployeeId", EAST_HR);
        denied(write(HR, "create", bad));
        for (int n : List.of(0, 101)) {
            var invalid = create(HR, "bad-count-" + n);
            invalid.put("seatCount", n);
            assertNotEquals(0, write(HR, "create", invalid).required("code").asInt());
        }
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=?", OTHER);
        denied(write(LEAD, "create", create(OTHER, "inactive")));
        assertEquals(0, count("SELECT count(*) FROM t_opening"));
        assertEquals(0, count("SELECT count(*) FROM t_opening_seat"));
        assertEquals(0, count("SELECT count(*) FROM t_opening_receipt"));
    }

    @Test
    void repeatedCreationIsAtomic() throws Exception {
        var body = create(HR, "same");
        var results = concurrently(() -> write(HR, "create", body), () -> write(HR, "create", body));
        var receipt = success(results.get(0));
        assertEquals(receipt, success(results.get(1)));
        assertEquals(receipt, success(write(HR, "create", body)));
        assertEquals(1, count("""
                SELECT count(*) FROM t_opening_receipt r JOIN t_opening_period p
                    USING(company_id,opening_id,period_id)
                WHERE r.command='CREATE' AND r.assignment_id=p.created_assignment_id AND r.actor_id=p.created_by
                """));
        body.put("seatCount", 3);
        assertNotEquals(0, write(HR, "create", body).required("code").asInt());
        assertEquals(1, count("SELECT count(*) FROM t_opening"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_seat"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_receipt"));
        var value = success(detail(HR, receipt.required("openingId").asLong()));
        assertEquals(2, value.required("seatCount").asInt());
        assertEquals(2, value.required("availableCount").asInt());
        assertEquals("2035-03-10", value.required("targetDate").asText());
        var seats = value.required("seats");
        assertEquals(2, seats.size());
        assertEquals(2, receipt.required("seatIds").size());
        assertNotEquals(seats.get(0).required("seatId"), seats.get(1).required("seatId"));
        for (var seat : seats) {
            assertEquals("STANDARD", seat.required("seatType").asText());
            assertEquals("OPEN", seat.required("status").asText());
            assertEquals("2035-03-10", seat.required("targetDate").asText());
            assertTrue(seat.required("openedAt").isTextual());
            assertEquals(value.required("openedAt"), seat.required("openedAt"));
            assertEquals(HR, seat.required("ownerEmployeeId").asLong());
            assertEquals(receipt.get("seatIds").get(seat.required("seatNo").asInt() - 1), seat.required("seatId"));
        }
    }

    @Test
    void secondSeatFailureRollsBack() throws Exception {
        var body = create(HR, "two-seats");
        // Inject a database failure on seat 2 only in this test's disposable PostgreSQL cluster.
        db.execute("ALTER TABLE t_opening_seat ADD CONSTRAINT fixture_second_seat CHECK (seat_no <> 2)");
        try {
            assertNotEquals(0, write(HR, "create", body).required("code").asInt());
            assertEquals(0, count("SELECT count(*) FROM t_opening"));
            assertEquals(0, count("SELECT count(*) FROM t_opening_seat"));
            assertEquals(0, count("SELECT count(*) FROM t_opening_receipt"));
        } finally {
            db.execute("ALTER TABLE t_opening_seat DROP CONSTRAINT fixture_second_seat");
        }
        success(write(HR, "create", body));
        assertEquals(1, count("SELECT count(*) FROM t_opening"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_seat"));
    }

    @Test
    void visibleRowsAndTotals() throws Exception {
        long own = success(write(HR, "create", create(HR, "one"))).required("openingId").asLong();
        long peer = success(write(OTHER, "create", create(OTHER, "two"))).required("openingId").asLong();
        long east = success(write(EAST_HR, "create", create(EAST_HR, "three"))).required("openingId").asLong();
        long foreign = success(write(NORTH_HR, "create", create(NORTH_HR, "four"))).required("openingId").asLong();
        denied(write(ADMIN, "queryPage", Map.of("pageNum", 1, "pageSize", 10, "companyId", main)));
        denied(write(HR, "queryPage", Map.of("pageNum", 1, "pageSize", 10, "companyId", north)));
        denied(detail(HR, peer));
        denied(detail(HR, foreign));
        denied(detail(LEAD, east));
        denied(detail(ADMIN, own));
        var visible = page(HR, 1);
        assertEquals(1, visible.required("total").asInt());
        assertEquals(own, visible.required("list").get(0).required("openingId").asLong());
        assertEquals(0, page(HR, 2).required("list").size());
        var seen = new java.util.HashSet<Long>();
        for (int n : List.of(1, 2)) {
            var page = page(LEAD, n);
            assertEquals(2, page.required("total").asInt());
            assertEquals(2, page.required("pages").asInt());
            assertEquals(1, page.required("list").size());
            seen.add(page.required("list").get(0).required("openingId").asLong());
        }
        assertEquals(java.util.Set.of(own, peer), seen);
        assertEquals(0, page(LEAD, 3).required("list").size());
    }

    @Test
    void baselinePartitionsCompaniesAndDetectsBrokenOwnership() throws Exception {
        long id = success(write(HR, "create", create(HR, "baseline-west"))).required("openingId").asLong();
        success(write(OTHER, "create", create(OTHER, "baseline-peer")));
        success(write(NORTH_HR, "create", create(NORTH_HR, "baseline-north")));
        assertEquals(2L, baseline(main).get("openings"));
        assertEquals(1L, baseline(north).get("openings"));
        withRolledBackFixture(() -> {
            assertEquals(1, db.update("UPDATE t_opening SET version=version+1 WHERE opening_id=?", id));
            assertEquals(1L, baseline(main).get("owner_errors"));
            assertEquals(0L, baseline(north).get("mapping_errors"));
        });
        assertEquals(0L, baseline(main).get("mapping_errors"));
    }

    @Test
    void handoffChangesBothOpeningAndSeats() throws Exception {
        var request = create(HR, "transfer-source");
        var receipt = success(write(HR, "create", request));
        long id = receipt.required("openingId").asLong();
        var before = success(detail(HR, id));
        assertEquals(originalAssignment, before.required("ownerAssignmentId").asLong());
        var transfer = new HashMap<String, Object>(Map.of("openingId", id, "ownerEmployeeId", OTHER,
                "previousAssignmentId", originalAssignment, "expectedVersion", receipt.required("version").asLong(),
                "reason", "Fixture reassignment", "requestId", "transfer"));
        denied(write(HR, "reassign", transfer));
        for (long target : List.of(LEAD, EAST_HR, NORTH_HR)) {
            var invalid = new HashMap<>(transfer);
            invalid.put("ownerEmployeeId", target);
            invalid.put("requestId", "reject-" + target);
            denied(write(LEAD, "reassign", invalid));
        }
        assertEquals(0, count("SELECT count(*) FROM t_opening_handoff"));
        var result = success(write(LEAD, "reassign", transfer));
        assertEquals(result, success(write(LEAD, "reassign", transfer)));
        assertEquals(receipt.required("version").asLong() + 1, result.required("version").asLong());
        var stale = new HashMap<>(transfer);
        stale.put("requestId", "stale");
        stale.put("ownerEmployeeId", HR);
        assertNotEquals(0, write(LEAD, "reassign", stale).required("code").asInt());
        denied(detail(HR, id));
        assertEquals(0, page(HR, 1).required("total").asInt());
        assertEquals(1, page(OTHER, 1).required("total").asInt());
        var after = success(detail(OTHER, id));
        assertEquals(OTHER, after.required("ownerEmployeeId").asLong());
        assertNotEquals(originalAssignment, after.required("ownerAssignmentId").asLong());
        assertEquals(before.required("openedAt"), after.required("openedAt"));
        assertEquals(before.required("seats").findValues("openedAt"), after.required("seats").findValues("openedAt"));
        assertEquals(2, count("SELECT count(*) FROM t_opening_seat WHERE owner_employee_id=41004"));
        assertEquals(0L, baseline(main).get("mapping_errors"));
        assertEquals(1, count("SELECT count(*) FROM t_opening_handoff"));
        assertEquals(1, count("""
                SELECT count(*) FROM t_opening_handoff
                WHERE previous_employee_id=41003 AND new_employee_id=41004 AND changed_by=41008
                """));
    }
}
