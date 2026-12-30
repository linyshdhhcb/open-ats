package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.permission.role.controller.RoleController;
import org.openats.modules.permission.role.controller.RoleEmployeeController;
import org.openats.modules.permission.role.dto.RoleEmployeeUpdateDTO;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercise read grants through live sessions and verify committed membership changes independently. */
class PermissionAccessPostgresTest extends ManagementPostgresFixture {
    private static final int ADMIN_ONLY = 0;
    private static final long READER = 31000, DELEGATE = 31001, ADMIN = 31002;
    private static final long TARGET = 32002, OTHER = 32003;
    private static final String ADD = "system:role:employee:add";
    private static final String SINGLE = "system:role:employee:delete";
    private static final String BATCH = "system:role:employee:batch:delete";
    private final ObjectMapper json = new ObjectMapper();
    private RoleEmployeeController members;
    private String token;

    @BeforeEach
    void seedPermissionData() {
        members = bean(RoleEmployeeController.class);
        db.batchUpdate("""
                INSERT INTO t_employee (employee_id,login_name,login_pwd,actual_name,department_id,
                                        disabled_flag,deleted_flag,administrator_flag)
                SELECT id, 'fixture-' || id, '', label, 1, false, false, id = 31002 FROM (VALUES
                    (31000,'Reader'), (31001,'Delegate'), (31002,'Admin'), (31003,'Cedar West'),
                    (31004,'Cedar East'), (31005,'Pine'), (31006,'Cedar South')) AS staff(id,label)
                """, """
                INSERT INTO t_role (role_id,role_name,role_code) VALUES
                    (32001,'Delegate','delegate'), (32002,'Target','target'), (32003,'Other','other')
                """, """
                INSERT INTO t_role_employee (role_id,employee_id) VALUES
                    (32001,31001), (32002,31003), (32002,31004), (32002,31005), (32003,31003), (32003,31006)
                """, """
                INSERT INTO t_menu (menu_id,menu_name,menu_type,parent_id,create_user_id,disabled_flag,deleted_flag)
                VALUES (33001,'Root',1,0,31002,false,false), (33002,'Page',2,33001,31002,false,false),
                       (33003,'Action',3,33002,31002,false,false), (33004,'Disabled',2,33001,31002,true,false),
                       (33005,'Deleted',2,33001,31002,false,true), (33006,'Orphan',2,33005,31002,false,false)
                """, """
                INSERT INTO t_role_menu (role_id,menu_id) VALUES
                    (32001,33002), (32002,33002), (32003,33001), (32003,33004)
                """, """
                INSERT INTO t_role_data_scope (role_id,data_scope_type,view_type)
                VALUES (32001,1,1), (32002,1,0), (32003,1,10)
                """);
    }

    @AfterEach
    void clearPermissionData() {
        if (token != null) {
            bean(StaffSessions.class).logout(token);
            token = null;
        }
        db.batchUpdate("DELETE FROM t_role_employee WHERE role_id BETWEEN 32001 AND 32003",
                "DELETE FROM t_role_menu WHERE role_id BETWEEN 32001 AND 32003",
                "DELETE FROM t_role_data_scope WHERE role_id BETWEEN 32001 AND 32003",
                "DELETE FROM t_role WHERE role_id BETWEEN 32001 AND 32003",
                "DELETE FROM t_menu WHERE menu_id BETWEEN 33001 AND 33006",
                "DELETE FROM t_employee WHERE employee_id BETWEEN 31000 AND 31006");
    }

    private JsonNode read(int action, MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request).andExpect(jsonPath("$.code").value(30007)).andExpect(jsonPath("$.data").doesNotExist());
        boolean first = token == null;
        if (first) token = bean(StaffSessions.class).issue(DELEGATE, LoginDeviceEnum.PC);
        request.header("Authorization", "Bearer " + token);
        if (first) {
            mvc.perform(request).andExpect(jsonPath("$.code").value(30005)).andExpect(jsonPath("$.data").doesNotExist());
            if (action == ADMIN_ONLY) db.update("UPDATE t_employee SET administrator_flag=true WHERE employee_id=?", DELEGATE);
            else grant(action);
        }
        var result = mvc.perform(request)
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0)).andReturn();
        return json.readTree(result.getResponse().getContentAsByteArray()).required("data");
    }

    private static List<Long> ids(JsonNode rows, String field) {
        return rows.findValues(field).stream().map(JsonNode::asLong).sorted().toList();
    }

    private static List<Long> fixtureMenus(JsonNode rows) {
        return ids(rows, "menuId").stream().filter(id -> id >= 33001 && id <= 33006).toList();
    }

    @Test void menuListRequiresConnectedNonDeletedRows() throws Exception {
        assertEquals(List.of(33001L, 33002L, 33003L, 33004L), fixtureMenus(read(270, get("/menu/query"))));
    }

    @Test void menuDetailUsesRequestedId() throws Exception {
        var page = read(270, get("/menu/detail/33002"));
        assertEquals(33002, page.required("menuId").asLong());
        assertEquals("Page", page.required("menuName").asText());
        for (long missing : List.of(33005L, 33999L)) {
            mvc.perform(get("/menu/detail/{id}", missing).header("Authorization", "Bearer " + token))
                    .andExpect(jsonPath("$.code").value(10001)).andExpect(jsonPath("$.data").doesNotExist());
        }
    }

    @Test void menuTreeHonorsOnlyMenu() throws Exception {
        var tree = read(270, get("/menu/tree").param("onlyMenu", "false"));
        assertEquals(List.of(33001L, 33002L, 33003L, 33004L), fixtureMenus(tree));
        var root = tree.findParents("menuId").stream().filter(n -> n.path("menuId").asLong() == 33001).findFirst().orElseThrow();
        assertEquals(List.of(33002L, 33003L, 33004L), fixtureMenus(root.required("children")));
        var pages = read(270, get("/menu/tree").param("onlyMenu", "true"));
        assertEquals(List.of(33001L, 33002L, 33004L), fixtureMenus(pages));
    }

    @Test void urlCatalogExcludesPublicEndpoints() throws Exception {
        var urls = read(ADMIN_ONLY, get("/menu/auth/url")).findValuesAsText("url");
        for (var route : ApiAuthorization.readMatrix().values()) {
            assertEquals(!route.rule().equals("PUBLIC"), urls.contains(route.path()), route.route());
        }
    }

    @Test void roleDetailUsesRequestedId() throws Exception {
        var role = read(271, get("/role/get/{id}", TARGET));
        assertEquals(TARGET, role.required("roleId").asLong());
        assertEquals("target", role.required("roleCode").asText());
        mvc.perform(get("/role/get/32999").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(30002)).andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test void roleCatalogIsShared() throws Exception {
        assertEquals(List.of(32001L, TARGET, OTHER), ids(read(271, get("/role/getAll")), "roleId"));
    }

    @Test void selectedMenusBelongToRequestedRole() throws Exception {
        var target = read(272, get("/role/menu/getRoleSelectedMenu/{id}", TARGET));
        assertEquals(TARGET, target.required("roleId").asLong());
        assertArrayEquals(new long[]{33002}, json.convertValue(target.required("selectedMenuId"), long[].class));
        // Disabled items retain their assignment but are excluded from the selectable tree.
        var other = read(272, get("/role/menu/getRoleSelectedMenu/{id}", OTHER));
        assertEquals(List.of(33001L, 33002L, 33003L), fixtureMenus(other.required("menuTreeList")));
        assertEquals(Set.of(33001L, 33004L), Set.of(json.convertValue(other.required("selectedMenuId"), Long[].class)));
    }

    @Test void scopeOptionsAreOrdered() throws Exception {
        var scopes = read(273, get("/dataScope/list"));
        assertEquals(1, scopes.size());
        assertEquals(1, scopes.get(0).required("dataScopeType").asInt());
        var options = scopes.get(0).required("viewTypeList");
        assertEquals(List.of("0", "1", "2", "10"), options.findValuesAsText("viewType"));
        assertEquals(List.of("0", "5", "10", "100"), options.findValuesAsText("viewTypeLevel"));
    }

    @Test void scopesBelongToRequestedRole() throws Exception {
        String route = "/role/dataScope/getRoleDataScopeList/{id}";
        var target = read(273, get(route, TARGET));
        assertEquals(List.of(1L), ids(target, "dataScopeType"));
        assertEquals(List.of(0L), ids(target, "viewType"));
        assertEquals(List.of(10L), ids(read(273, get(route, OTHER)), "viewType"));
        assertTrue(read(273, get(route, 32999)).isEmpty());
    }

    @Test void memberPageCombinesRoleAndKeyword() throws Exception {
        String query = """
                {"roleId":"32002","keywords":"cEdAr","pageNum":2,"pageSize":1,
                 "sortItemList":[{"column":"t_employee.employee_id","isAsc":true}]}
                """;
        var page = read(274, post("/role/employee/queryEmployee").contentType(MediaType.APPLICATION_JSON).content(query));
        assertEquals(2, page.required("total").asLong());
        assertEquals(List.of(31004L), ids(page.required("list"), "employeeId"));
        assertEquals("OpenATS", page.path("list").get(0).required("departmentName").asText());
        for (String invalid : List.of("null", "0", "-1", "\"abc\"", "\"9223372036854775808\"")) {
            mvc.perform(post("/role/employee/queryEmployee").contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + token)
                            .content("{\"pageNum\":1,\"pageSize\":10,\"roleId\":" + invalid + "}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").isNumber())
                    .andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.not(0)))
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
    }

    private static MockHttpServletRequestBuilder members(long roleId, boolean residual) {
        return post("/role/employee/queryEmployee").contentType(MediaType.APPLICATION_JSON).content("""
                {"roleId":%d,"pageNum":1,"pageSize":10,"residual":%s}
                """.formatted(roleId,residual));
    }

    @Test void memberPageIsRoleSpecific() throws Exception {
        var target = read(274, members(TARGET,false));
        var other = read(274, members(OTHER,false));
        assertEquals(3, target.required("total").asLong());
        assertEquals(2, other.required("total").asLong());
        assertEquals(List.of(31003L, 31004L, 31005L), ids(target.required("list"), "employeeId"));
        assertEquals(List.of(31003L, 31006L), ids(other.required("list"), "employeeId"));
    }

    @Test void retiredMemberListDoesNotDispatchEvenForAuthorizedReader() throws Exception {
        var before = assignments();
        read(274, members(TARGET,false));
        var result = mvc.perform(get("/role/employee/getAllEmployeeByRoleId/{id}", TARGET)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound()).andReturn();
        assertNull(result.getHandler());
        assertFalse(result.getResponse().getContentAsString().contains("employeeId"));
        assertEquals(before, assignments());
    }

    @Test void membershipSeparatesDisabledAndResidualAccounts() throws Exception {
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=31004");
        db.update("UPDATE t_employee SET deleted_flag=true WHERE employee_id=31005");
        db.update("INSERT INTO t_role_employee(role_id,employee_id) VALUES (32002,31999)");
        var before = assignments();
        var page = read(274, members(TARGET,false));
        var rows = page.required("list");
        assertEquals(List.of(31003L, 31004L), ids(rows, "employeeId"));
        assertTrue(rows.findParents("employeeId").stream().anyMatch(row ->
                row.get("employeeId").asLong() == 31004 && row.required("disabledFlag").asBoolean()));
        assertTrue(rows.findValues("loginPwd").isEmpty());
        assertTrue(rows.findValues("employeeUid").isEmpty());
        assertEquals(2, page.required("total").asLong());
        var residual = read(274, members(TARGET,true));
        assertEquals(2, residual.required("total").asLong());
        assertEquals(List.of(31005L, 31999L), ids(residual.required("list"), "employeeId"));
        for (var row : residual.required("list")) assertEquals(1, row.size());
        assertEquals(before, assignments());
    }

    @Test void selectedIdsExcludeDeletedAndCarryNoProfiles() throws Exception {
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=31004");
        db.update("UPDATE t_employee SET deleted_flag=true WHERE employee_id=31005");
        var ids = read(103, get("/role/employee/selectedIds/{id}", TARGET));
        assertEquals(2, ids.size());
        assertEquals(Set.of(31003L, 31004L), Set.of(ids.get(0).asLong(), ids.get(1).asLong()));
        var before = assignments();
        for (boolean residual : List.of(false,true)) {
            mvc.perform(members(TARGET,residual).header("Authorization","Bearer " + token))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(30005))
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
        assertEquals(before, assignments());
    }

    @Test void assignableRolesRespectBothDelegationLimits() throws Exception {
        var options = read(103, get("/role/assignable"));
        assertEquals(List.of(32001L, TARGET), ids(options, "roleId"));
        for (var role : options) {
            assertTrue(role.hasNonNull("roleName"));
            assertEquals(2, role.size());
        }
        db.update("UPDATE t_role_data_scope SET view_type=10 WHERE role_id=32002");
        assertEquals(List.of(32001L), ids(read(103, get("/role/assignable")), "roleId"));
        mvc.perform(get("/role/getAll").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(30005)).andExpect(jsonPath("$.data").doesNotExist());
        db.update("UPDATE t_employee SET administrator_flag=true WHERE employee_id=?", DELEGATE);
        assertEquals(List.of(32001L, TARGET, OTHER), ids(read(ADMIN_ONLY, get("/role/assignable")), "roleId"));
    }

    @Test void newAssignmentsRequireActiveTargets() {
        db.update("UPDATE t_employee SET disabled_flag=true WHERE employee_id=31004");
        db.update("UPDATE t_employee SET deleted_flag=true WHERE employee_id=31005");
        login(ADMIN, true);
        for (long invalid : List.of(31004L, 31005L, 31999L)) {
            denied(() -> members.addEmployeeList(batch(OTHER, invalid, READER)));
        }
        checkChange(() -> members.addEmployeeList(batch(TARGET, 31004L, READER)), TARGET, true, READER);
    }

    @Test void residualAssignmentsStillBlockRoleDeletion() {
        db.update("UPDATE t_employee SET deleted_flag=true WHERE employee_id IN (31003,31006)");
        login(ADMIN, true);
        var roles = bean(RoleController.class);
        var before = assignments();
        assertFalse(roles.deleteRole(OTHER).getOk());
        assertEquals(before, assignments());
        checkChange(() -> members.batchRemoveEmployee(batch(OTHER, 31003L, 31006L)), OTHER, false, 31003L, 31006L);
        assertTrue(roles.deleteRole(OTHER).getOk());
    }

    @Test void selectedRolesBelongToRequestedEmployee() throws Exception {
        String route = "/role/employee/getRoles/{id}";
        var rows = read(ADMIN_ONLY, get(route, 31003));
        assertEquals(List.of(32001L, TARGET, OTHER), ids(rows, "roleId"));
        for (var row : rows) {
            assertEquals(row.required("roleId").asLong() != 32001, row.required("selected").asBoolean());
        }
        var none = read(ADMIN_ONLY, get(route, READER));
        assertEquals(List.of("false", "false", "false"), none.findValuesAsText("selected"));
    }

    private record Membership(long role, long employee) {}

    /** Include PostgreSQL row versions to catch accidental rewrites of retained assignments. */
    private Map<Membership, String> assignments() {
        return db.query("SELECT role_id, employee_id, xmin::text FROM t_role_employee", rows -> {
            Map<Membership, String> values = new HashMap<>();
            while (rows.next()) {
                assertNull(values.put(new Membership(rows.getLong(1), rows.getLong(2)), rows.getString(3)));
            }
            return values;
        });
    }

    private static RoleEmployeeUpdateDTO batch(long role, Long... employees) {
        var change = new RoleEmployeeUpdateDTO();
        change.setRoleId(role);
        change.setEmployeeIdList(Set.of(employees));
        return change;
    }

    private void denied(Runnable call) {
        var before = assignments();
        assertThrows(AccessDeniedException.class, call::run);
        assertEquals(before, assignments());
    }

    private void checkChange(Supplier<ApiResponse<String>> write, long role, boolean adding, long... employees) {
        var before = assignments();
        assertTrue(write.get().getOk());
        var after = assignments();
        for (long employee : employees) {
            var row = new Membership(role, employee);
            assertNotNull((adding ? after : before).remove(row), row::toString);
        }
        assertEquals(before, after);
    }

    private void grant(long actionMenuId) {
        db.update("INSERT INTO t_role_menu (role_id,menu_id) VALUES (32001,?)", actionMenuId);
    }

    @Test void addMembersChecksDelegationAndRejectsSelf() {
        var request = batch(TARGET, 31003L, 31006L, READER);
        login(DELEGATE, false, SINGLE);
        denied(() -> members.addEmployeeList(request));
        login(DELEGATE, false, ADD);
        denied(() -> members.addEmployeeList(request)); // Snapshot permits it, the locked database view does not.
        denied(() -> members.addEmployeeList(batch(TARGET, 31003L)));
        grant(103);
        denied(() -> members.addEmployeeList(batch(TARGET, DELEGATE, READER)));

        db.update("INSERT INTO t_role_menu (role_id,menu_id) VALUES (32002,33001)");
        denied(() -> members.addEmployeeList(request));
        db.update("DELETE FROM t_role_menu WHERE role_id=32002 AND menu_id=33001");
        db.update("UPDATE t_role_data_scope SET view_type=10 WHERE role_id=32002");
        denied(() -> members.addEmployeeList(request));
        db.update("UPDATE t_role_data_scope SET view_type=1 WHERE role_id=32002");

        checkChange(() -> members.addEmployeeList(request), TARGET, true, READER, 31006L);
        checkChange(() -> members.addEmployeeList(request), TARGET, true);
        login(ADMIN, true);
        denied(() -> members.addEmployeeList(batch(OTHER, ADMIN, 31004L)));
        checkChange(() -> members.addEmployeeList(batch(OTHER, 31004L)), OTHER, true, 31004L);
    }

    @Test void singleRemovalNeedsItsOwnAction() {
        grant(101);
        login(DELEGATE, false, BATCH);
        denied(() -> members.removeEmployee(31003L, TARGET));
        login(DELEGATE, false, SINGLE);
        denied(() -> members.removeEmployee(31003L, TARGET));
        grant(102);
        var before = assignments();
        assertFalse(members.removeEmployee(null, TARGET).getOk());
        assertFalse(members.removeEmployee(31003L, null).getOk());
        assertEquals(before, assignments());
        checkChange(() -> members.removeEmployee(31003L, TARGET), TARGET, false, 31003L);
        checkChange(() -> members.removeEmployee(31003L, TARGET), TARGET, false);
        login(ADMIN, true);
        checkChange(() -> members.removeEmployee(31006L, OTHER), OTHER, false, 31006L);
    }

    @Test void batchRemovalNeedsItsOwnAction() {
        var request = batch(TARGET, 31003L, 31004L, 31006L);
        grant(102);
        login(DELEGATE, false, SINGLE);
        denied(() -> members.batchRemoveEmployee(request));
        login(DELEGATE, false, BATCH);
        denied(() -> members.batchRemoveEmployee(request));
        grant(101);
        checkChange(() -> members.batchRemoveEmployee(request), TARGET, false, 31003L, 31004L);
        checkChange(() -> members.batchRemoveEmployee(request), TARGET, false);
        login(ADMIN, true);
        checkChange(() -> members.batchRemoveEmployee(batch(OTHER, 31003L, 31006L)), OTHER, false, 31003L, 31006L);
    }
}
