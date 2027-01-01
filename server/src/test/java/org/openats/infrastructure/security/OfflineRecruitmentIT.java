package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.AfterAll;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openats.modules.offer.config.OfferProperties;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Browser driving the compiled release with the real Spring MVC stack and disposable PostgreSQL/Redis.
 * The bridge is private process stdio. Staff authentication stays in RecruitingPostgresFixture.
 */
class OfflineRecruitmentIT extends RecruitingPostgresFixture {
    private static final List<String> BUSINESS = List.of("OPENING_READ","OPENING_CREATE","APPLICATION_REGISTER",
            "APPLICATION_READ","RESUME_READ","APPLICATION_ADVANCE","INTERVIEW_SCHEDULE","INTERVIEW_ATTENDANCE",
            "OFFER_CREATE","OFFER_READ","SALARY_WRITE","OFFER_ISSUE","OFFER_RESPOND","OFFER_ARRIVAL","ONBOARD_EXPORT");

    private record Snapshot(String mode, JdbcTemplate copy, Map<String,String> expected) {}
    private final List<Snapshot> snapshots = new ArrayList<>();
    private long company;
    private final Map<String, Long> actors = Map.of("owner",HR,"interviewer",OTHER,"reviewer",BACKUP,"manager",MANAGER,"first",WILDCARD);
    private long initialAssignment;

    private long assign(long employee,String role,List<String> actions,List<String> fields) throws Exception {
        var data=grant(company,role+"-"+employee);
        data.put("employeeId",employee);
        data.put("roleCode",role);
        data.put("actions",actions);
        data.put("fields",fields);
        if ("R11".equals(role)) data.remove("departmentId");
        return success(send(MANAGER,"grant",data)).required("assignmentId").asLong();
    }

    private void prepare(String mode) throws Exception {
        db.batchUpdate("INSERT INTO t_role(role_id,role_name,role_code) VALUES (43030,'Owner','f_owner'),(43031,'Scorer','f_scorer'),(43032,'Approver','f_approve')",
                "INSERT INTO t_role_menu(role_id,menu_id) VALUES (43001,50),(43001,340),(43001,401),(43001,402),(43001,403)",
                "INSERT INTO t_role_menu(role_id,menu_id) SELECT 43030,menu_id FROM t_menu WHERE menu_id IN (50,310,314,315,320,321,322,330,331,332,340,341,342,350,351,352,353,359,360,361,362,363,364,365,367,368,397)",
                "INSERT INTO t_role_menu(role_id,menu_id) SELECT 43031,menu_id FROM t_menu WHERE menu_id IN (50,310,340,341,342,350,351,353)",
                "INSERT INTO t_role_menu(role_id,menu_id) SELECT 43032,menu_id FROM t_menu WHERE menu_id IN (50,310,359,360)",
                "INSERT INTO t_role_employee(role_id,employee_id) VALUES (43030,41003),(43031,41004),(43032,41008)");
        startSession(OTHER);
        startSession(BACKUP);
        var main=approval("main",MANAGER,List.of(EAST,WEST),List.of(MANAGER,HR,OTHER,BACKUP,WILDCARD));
        main.setConfigActions(List.of("FORM_READ","FORM_EDIT","FORM_PUBLISH"));
        main.setApproverEmployeeIds(List.of(HR,BACKUP));
        main.setInterviewerEmployeeIds(List.of(OTHER));
        var all=new ArrayList<>(BUSINESS);
        all.addAll(List.of("INTERVIEW_RESULT","OFFER_APPROVE","SCREEN_EVALUATE","OPENING_REASSIGN","TEAM_COLLABORATE"));
        main.setManagerEmployeeIds(List.of(BACKUP));
        main.setActions(all);
        main.setFields(List.of("CONTACT","SALARY"));
        bean(RecruitingApprovalProperties.class).setApprovals(List.of(main));
        company=initialize().required("companyId").asLong();
        assign(HR,"R04",BUSINESS,List.of("CONTACT","SALARY"));
        assign(OTHER,"R08",List.of("SCREEN_EVALUATE"),List.of());
        if ("SINGLE".equals(mode)) {
            db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES(43030,41005)");
            db.update("INSERT INTO t_role_menu(role_id,menu_id) VALUES(43032,321),(43032,323),(43032,341)");
            var first = new ArrayList<>(BUSINESS);
            first.add("TEAM_COLLABORATE");
            initialAssignment = assign(WILDCARD,"R04",first,List.of("CONTACT","SALARY"));
            assign(BACKUP,"R03",List.of("OPENING_READ","OPENING_REASSIGN"),List.of());
            assign(BACKUP,"R08",List.of("SCREEN_EVALUATE"),List.of());
        }
        assign(OTHER,"R09",List.of("INTERVIEW_RESULT"),List.of());
        var rule=new OfferProperties.Rule();
        rule.setCompanyId(company);
        rule.setDepartmentId(WEST);
        rule.setVersion("f1");
        rule.setApprovalMode(mode);
        rule.setIssueEnabled(true);
        bean(OfferProperties.class).setRules(List.of(rule));
    }

    @AfterEach
    void clean() {
        bean(OfferProperties.class).setRules(List.of());
        db.batchUpdate("DELETE FROM t_report_snapshot","DELETE FROM t_offer_action","DELETE FROM t_onboarding",
                "DELETE FROM t_offer_response","DELETE FROM t_offer_issue","DELETE FROM t_offer_review_event",
                "DELETE FROM t_offer_review","DELETE FROM t_seat_occupation","DELETE FROM t_offer_content","DELETE FROM t_offer",
                "DELETE FROM t_interview_receipt","DELETE FROM t_interview_evaluation","DELETE FROM t_interview_participation",
                "DELETE FROM t_interview","DELETE FROM t_form_revision","DELETE FROM t_screen_round","DELETE FROM t_advance_receipt",
                "DELETE FROM t_application_receipt","DELETE FROM t_stage_visit","DELETE FROM t_application",
                "DELETE FROM t_resume","DELETE FROM t_candidate","DELETE FROM t_opening_handoff","DELETE FROM t_opening_receipt","DELETE FROM t_opening_seat",
                "DELETE FROM t_opening_period","DELETE FROM t_opening","DELETE FROM t_role_employee WHERE role_id BETWEEN 43030 AND 43032",
                "DELETE FROM t_role_menu WHERE role_id BETWEEN 43030 AND 43032","DELETE FROM t_role WHERE role_id BETWEEN 43030 AND 43032");
    }

    private Object reply(JsonNode command) throws Exception {
        var actor=actors.get(command.required("actor").asText());
        assertNotNull(actor);
        String path=command.required("path").asText();
        if ("/fixture/reviewer".equals(path)) {
            assertEquals(MANAGER,actor);
            return Map.of("self",assign(HR,"R11",List.of("OFFER_APPROVE"),List.of("SALARY")),
                    "reviewer",assign(BACKUP,"R11",List.of("OFFER_APPROVE"),List.of("SALARY")));
        }
        assertTrue(path.matches("/[a-zA-Z0-9/_-]+"));
        var request="GET".equals(command.path("method").asText()) ? get(path)
                : post(path).contentType("application/json").content(command.path("data").toString());
        if ("GET".equals(command.path("method").asText())) {
            command.path("data").fields().forEachRemaining(entry ->
                    request.param(entry.getKey(),entry.getValue().asText()));
        }
        var response=perform(actor,request);
        if ("/login/getLoginInfo".equals(path) && response.path("data") instanceof ObjectNode data)
            data.put("token","synthetic-browser");
        return response;
    }

    @ParameterizedTest
    @ValueSource(strings={"EXEMPT","SINGLE"})
    void offlineHiring(String mode) throws Exception {
        prepare(mode);
        Path script=Path.of("../scripts/offline/verify_recruitment.py").toAbsolutePath();
        var process=new ProcessBuilder("python","-I","-B","-X","utf8",script.toString(),
                System.getProperty("openats.web","../web/dist"))
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try (var reader=process.inputReader(StandardCharsets.UTF_8);
             var stdin=new PrintWriter(process.getOutputStream(),true,StandardCharsets.UTF_8)) {
            stdin.println(json.writeValueAsString(Map.of("company",company,"owner","SINGLE".equals(mode) ? WILDCARD : HR,"interviewer",OTHER,
                    "department",WEST,"mode",mode,"lead",BACKUP,"successor",HR,"initialAssignment",initialAssignment)));
            for (String command; (command=reader.readLine())!=null;)
                stdin.println(json.writeValueAsString(reply(json.readTree(command))));
            assertTrue(process.waitFor(15,TimeUnit.SECONDS));
            assertEquals(0,process.exitValue());
        } finally { if (process.isAlive()) process.destroyForcibly(); }
        if ("SINGLE".equals(mode)) {
            assertEquals(1,count("SELECT count(*) FROM t_opening_handoff WHERE previous_employee_id=41005 AND new_employee_id=41003"));
            assertEquals(2,count("SELECT count(*) FROM t_screen_task WHERE submitted_at IS NOT NULL"));
        }
        assertEquals(1,count("SELECT count(*) FROM t_application WHERE stage='ARRIVED'"));
        assertEquals(1,count("SELECT count(*) FROM t_candidate"));
        assertEquals(1,count("SELECT count(*) FROM t_opening_seat WHERE status='FILLED'"));
        assertEquals(1,count("SELECT count(*) FROM t_seat_occupation"));
        assertEquals(1,count("SELECT count(*) FROM t_screen_round WHERE decision='PASS'"));
        assertEquals(2,count("SELECT count(*) FROM t_interview"));
        assertEquals(2,count("SELECT count(*) FROM t_interview_evaluation"));
        assertEquals(0,count("SELECT count(*) FROM t_interview_invite_item"));
        assertEquals(1,db.queryForObject("SELECT count(*) FROM t_offer_issue WHERE approval_mode=?",Integer.class,mode));
        assertEquals(1,count("SELECT count(*) FROM t_onboarding WHERE verified_at IS NOT NULL"));
        if ("EXEMPT".equals(mode)) assertEquals(1,count("SELECT count(*) FROM t_form_revision WHERE status='PUBLISHED'"));
        assertEquals(2,count("SELECT count(*) FROM t_onboarding_handoff WHERE channel IN ('MANUAL','RECEIVED')"));
        var snapshot = new Snapshot(mode, restoreSnapshot(), fingerprint(db));
        verifyCopy(snapshot);
        snapshots.add(snapshot);
    }

    // The table list is independent of the response model. Never serialize staff sessions or contact data to logs.
    private static Map<String,String> fingerprint(JdbcTemplate source) {
        var result = new LinkedHashMap<String,String>();
        // Source and copies share the same cluster timezone and locale.
        for (String table : List.of("t_opening","t_opening_seat","t_opening_period","t_opening_receipt","t_candidate",
                "t_resume","t_application","t_application_receipt","t_stage_visit","t_stage_pause","t_advance_receipt",
                "t_screen_round","t_screen_task","t_interview","t_interview_participation","t_interview_evaluation",
                "t_interview_receipt","t_interview_invite_item","t_offer","t_offer_content","t_offer_review",
                "t_offer_review_event","t_offer_issue","t_offer_action","t_offer_dispatch","t_offer_response",
                "t_seat_occupation","t_onboarding","t_onboarding_handoff","t_onboarding_event","t_recruiting_assignment",
                "t_form_revision","t_flow_revision","t_opening_handoff","t_team_item")) {
            result.put(table,source.queryForObject("""
                SELECT encode(sha256(convert_to(coalesce(jsonb_agg(to_jsonb(x) ORDER BY to_jsonb(x)), '[]')::text, 'UTF8')), 'hex')
                FROM %s x
                """.formatted(table), String.class));
        }
        return result;
    }

    private static void verifyCopy(Snapshot snapshot) {
        var copy = snapshot.copy();
        assertNotEquals("openats_fixture",copy.queryForObject("SELECT current_database()",String.class));
        assertEquals(snapshot.expected(),fingerprint(copy),snapshot.mode());
        assertEquals(1,copy.queryForObject("""
            SELECT count(*) FROM t_application a
            JOIN t_offer_issue i USING(company_id,application_id)
            JOIN t_seat_occupation c ON c.occupation_id=i.occupation_id
            JOIN t_opening_seat s ON s.seat_id=c.seat_id
            JOIN t_onboarding n ON n.offer_id=i.offer_id
            WHERE a.stage='ARRIVED' AND s.status='FILLED' AND n.verified_at IS NOT NULL
              AND i.approval_mode=? AND NOT EXISTS(SELECT FROM t_stage_visit v
                  WHERE v.application_id=a.application_id AND v.exited_at IS NULL)
            """,Integer.class,snapshot.mode()));
        assertEquals(0,copy.queryForObject("SELECT count(*) FROM t_interview_invite_item",Integer.class));
        assertEquals(0,copy.queryForObject("SELECT count(*) FROM t_opening_seat WHERE status='OPEN'",Integer.class));
    }

    @AfterAll
    void closedCasesSurviveRestart() throws Exception {
        if (snapshots.isEmpty()) return; // A failed browser workflow already reports its original error.
        restartFixtureDatabase();
        for (var snapshot : snapshots) {
            verifyCopy(snapshot);
            System.out.println("PostgreSQL snapshot and restart verified: "+snapshot.mode()
                    +", "+snapshot.expected().size()+" tables, 1 arrival, 0 open seats, 0 invite jobs");
        }
    }
}
