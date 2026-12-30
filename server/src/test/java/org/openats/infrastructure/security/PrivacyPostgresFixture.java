package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Synthetic only. MVC controls, current grants and committed facts are tested separately. */
abstract class PrivacyPostgresFixture extends RecruitingPostgresFixture {
    protected static final List<String> STAFF = List.of("OPENING_CREATE","OPENING_READ","APPLICATION_READ",
            "APPLICATION_REGISTER","RESUME_READ","PRIVACY_REGISTER");
    protected static final List<String> SPECIAL = List.of("PRIVACY_ASSIGN","PRIVACY_REVIEW","PRIVACY_EXECUTE",
            "PRIVACY_DOWNLOAD","PRIVACY_POLICY","PRIVACY_REGISTER","APPLICATION_READ","OPENING_READ");
    protected long company, application, assignment, opening;
    protected RecruitingApprovalProperties.Approval approved;

    @BeforeEach
    void setupPrivacy() throws Exception {
        db.batchUpdate("INSERT INTO t_role(role_id,role_name,role_code) VALUES(43701,'Privacy','privacy')",
                "INSERT INTO t_role_menu(role_id,menu_id) SELECT 43701,menu_id FROM t_menu WHERE menu_id IN(321,322,331,332,341,410,411,412,413,414,415,416)",
                "INSERT INTO t_role_employee(role_id,employee_id) VALUES(43701,41003),(43701,41004),(43701,41008)");
        startSession(BACKUP);
        startSession(OTHER);
        approved = approval("main",MANAGER,List.of(EAST,WEST),List.of(MANAGER,HR,BACKUP,OTHER));
        approved.setManagerEmployeeIds(List.of(BACKUP,OTHER));
        approved.setPrivacyEmployeeIds(List.of(BACKUP));
        var rights = new HashSet<>(STAFF);
        rights.addAll(SPECIAL);
        approved.setActions(List.copyOf(rights));
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(approved));
        company = initialize().required("companyId").asLong();
        var hr = grant(company,"register");
        hr.put("actions",STAFF);
        success(send(MANAGER,"grant",hr));
        assignment = special(BACKUP,SPECIAL);
        opening = success(call(HR,"/opening/create",Map.of("companyId",company,"departmentId",WEST,
                "title","Local","location","West","ownerEmployeeId",HR,"seatCount",1,"requestId","vacancy"))).required("openingId").asLong();
        var input = new HashMap<String,Object>(Map.of("openingId",opening,"requestId","apply",
                "name","Fictional","email","person@example.invalid","resumeText","Synthetic original",
                "sourceCode","EVENT","intentConfirmed",true,"evidenceRef","demo","appliedDate","2025-01-02","precision","DATE"));
        application = success(call(HR,"/application/register",input)).required("applicationId").asLong();
    }

    protected long special(long person, List<String> rights) throws Exception {
        var body = grant(company,UUID.randomUUID().toString());
        body.put("employeeId",person);
        body.put("roleCode","R03");
        body.put("actions",rights);
        return success(send(MANAGER,"grant",body)).required("assignmentId").asLong();
    }

    @AfterEach
    void cleanPrivacy() {
        db.batchUpdate("DELETE FROM t_message WHERE work_company_id IS NOT NULL","DELETE FROM t_stage_pause",
                "DELETE FROM t_talent_access","DELETE FROM t_talent_invite","DELETE FROM t_talent_member",
                "DELETE FROM t_privacy_event","DELETE FROM t_privacy_request","DELETE FROM t_retention_rule",
                "DELETE FROM t_portal_event","DELETE FROM t_portal_access","DELETE FROM t_portal_account","DELETE FROM t_application_supplement",
                "DELETE FROM t_application_receipt","DELETE FROM t_stage_visit","DELETE FROM t_application",
                "DELETE FROM t_resume","DELETE FROM t_resume_asset","DELETE FROM t_candidate","DELETE FROM t_opening_receipt",
                "DELETE FROM t_opening_seat","DELETE FROM t_opening_period","DELETE FROM t_opening",
                "DELETE FROM t_role_employee WHERE role_id=43701","DELETE FROM t_role_menu WHERE role_id=43701",
                "DELETE FROM t_role WHERE role_id=43701");
    }

    protected JsonNode call(long person, String path, Map<String,?> input) throws Exception {
        return perform(person,post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)));
    }

    protected Map<String,Object> body() {
        return new HashMap<>(Map.of("companyId",company,"commandId",UUID.randomUUID().toString(),"basis","CASE-1"));
    }

    protected Map<String,Object> registration(String type) {
        var b = body();
        b.put("departmentId",WEST);
        b.put("applicationId",application);
        b.put("type",type);
        b.put("channel","IN_PERSON");
        b.put("purpose","APPLICATION");
        b.put("dueAt",Instant.now().plusSeconds(3600).toString());
        return b;
    }

    protected Map<String,Object> next(JsonNode row) {
        var b = body();
        b.put("id",row.required("id").asLong());
        b.put("version",row.required("version").asLong());
        return b;
    }

    protected JsonNode assign(JsonNode row) throws Exception {
        var b = next(row);
        b.put("assignmentId",assignment);
        return success(call(BACKUP,"/privacy/assign",b));
    }

    protected JsonNode approve(JsonNode row) throws Exception {
        var b = next(row);
        b.put("decision","APPROVE");
        return success(call(BACKUP,"/privacy/review",b));
    }

    protected JsonNode query(long actor) throws Exception {
        return success(call(actor,"/privacy/query",Map.of("companyId",company)));
    }

}
