package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.organization.api.EmployeeCredentials;
import org.openats.modules.organization.department.cache.DepartmentCache;
import org.openats.modules.organization.employee.controller.EmployeeController;
import org.openats.modules.organization.employee.dto.EmployeeCreateDTO;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real controller proxies, transactions, grants and session revocation in the disposable application. */
class OrganizationAccessPostgresTest extends ManagementPostgresFixture {
    private static final String ADD = "system:employee:add";
    private EmployeeController employees;
    private StaffSessions sessions;

    @BeforeEach
    void seedDirectory() {
        employees = bean(EmployeeController.class);
        sessions = bean(StaffSessions.class);
        db.update("""
                INSERT INTO t_department (department_id, department_name, parent_id, manager_id, sort)
                VALUES (21001,'North',0,20002,10), (21002,'Child',21001,20005,20), (21003,'South',0,NULL,30)
                """);
        db.update("""
                INSERT INTO t_position (position_id, position_name, deleted_flag)
                VALUES (22001,'Analyst',false), (22002,'Planner',false), (22003,'Analyst old',true)
                """);
        db.update("""
                INSERT INTO t_employee (employee_id, employee_uid, login_name, login_pwd, actual_name,
                    department_id, position_id, disabled_flag, deleted_flag, phone, email, avatar, remark)
                SELECT id, 'uid-' || id, 'staff-' || id, 'not-a-credential', 'Name ' || id,
                       dept, 22001, disabled, deleted, '100000' || id, id || '@example.invalid', 'fixture-key', 'internal'
                FROM (VALUES (20001,21003,false,false), (20002,21001,false,false), (20003,21001,true,false),
                             (20004,21001,false,true), (20005,21002,false,false)) staff(id,dept,disabled,deleted)
                """);
        db.update("""
                INSERT INTO t_role (role_id, role_name) VALUES
                (23001,'Creator'), (23002,'Assignable'), (23003,'Extra menu'), (23004,'Extra scope')
                """);
        db.update("INSERT INTO t_role_employee (role_id, employee_id) VALUES (23001,20001), (23002,20005)");
        db.update("INSERT INTO t_role_menu (role_id, menu_id) VALUES (23001,91), (23002,91), (23003,96)");
        db.update("""
                INSERT INTO t_role_data_scope (role_id, data_scope_type, view_type)
                VALUES (23001,1,1), (23002,1,1), (23004,1,10)
                """);
        bean(DepartmentCache.class).clearCache();
    }

    @AfterEach
    void clearDirectory() {
        for (long id : List.of(20001L, 20002L, 20005L)) sessions.revokeAll(id);
        bean(DepartmentCache.class).clearCache();
        db.update("DELETE FROM t_role_employee WHERE role_id BETWEEN 23001 AND 23004");
        db.update("DELETE FROM t_role_menu WHERE role_id BETWEEN 23001 AND 23004");
        db.update("DELETE FROM t_role_data_scope WHERE role_id BETWEEN 23001 AND 23004");
        db.update("DELETE FROM t_role WHERE role_id BETWEEN 23001 AND 23004");
        db.update("DELETE FROM t_employee WHERE employee_id BETWEEN 20001 AND 20005 OR login_name IN ('created-a','created-b')");
        db.update("DELETE FROM t_position WHERE position_id BETWEEN 22001 AND 22003");
        db.update("DELETE FROM t_department WHERE department_id BETWEEN 21001 AND 21003");
    }

    // Compare committed row versions without putting credentials or other profile fields in failure output.
    private List<Map<String, Object>> versions() {
        return db.queryForList("""
                SELECT employee_id, xmin::text AS version, NULL::bigint AS role_id FROM t_employee
                UNION ALL
                SELECT employee_id, xmin::text, role_id FROM t_role_employee
                ORDER BY employee_id, role_id
                """);
    }

    private static EmployeeCreateDTO newEmployee(String name, String phone) {
        var form = new EmployeeCreateDTO();
        form.setLoginName(name);
        form.setPhone(phone);
        form.setActualName("New colleague");
        form.setEmail(name + "@example.invalid");
        form.setDepartmentId(21002L);
        form.setDisabledFlag(false);
        form.setGender(1);
        return form;
    }

    @Test
    void creationRollsBackRejectedAssignments() {
        var before = versions();
        var form = newEmployee("created-a", "10000020006");
        login(20001, false);
        assertThrows(AccessDeniedException.class, () -> employees.addEmployee(form));
        assertEquals(before, versions());

        login(20001, false, ADD);
        form.setRoleIdList(List.of(23002L));
        assertThrows(AccessDeniedException.class, () -> employees.addEmployee(form));
        assertEquals(before, versions());

        db.update("INSERT INTO t_role_menu (role_id, menu_id) VALUES (23001,103)");
        form.setDisabledFlag(true);
        assertThrows(AccessDeniedException.class, () -> employees.addEmployee(form));
        assertEquals(before, versions(), "Cannot assign roles to a new disabled account");
        form.setDisabledFlag(false);
        for (long role : List.of(23003L, 23004L, 23999L)) {
            form.setRoleIdList(List.of(23002L, role));
            assertThrows(AccessDeniedException.class, () -> employees.addEmployee(form));
            assertEquals(before, versions(), "A rejected role must roll back the employee and every assignment");
        }
    }

    @Test
    void creationHonorsIdentityAndRoleBoundaries() {
        var before = versions();
        login(20001, false, ADD);
        var form = newEmployee("created-a", "10000020006");
        var badDepartment = newEmployee("created-b", "10000020007");
        badDepartment.setDepartmentId(21999L);
        for (var invalid : List.of(newEmployee("STAFF-20002", form.getPhone()),
                newEmployee("created-a", "10000020002"), badDepartment)) {
            var result = employees.addEmployee(invalid);
            assertFalse(result.getOk());
            assertNull(result.getData());
            assertEquals(before, versions());
        }
        long first = assertCreated(form);
        assertThat(roles(first)).isEmpty();

        db.update("INSERT INTO t_role_menu (role_id, menu_id) VALUES (23001,103)");
        var assigned = newEmployee("created-b", "10000020007");
        assigned.setRoleIdList(List.of(23002L, 23002L));
        long second = assertCreated(assigned);
        assertNotEquals(first, second);
        assertThat(roles(second)).containsExactly(23002L);
        assertThat(versions()).containsAll(before).hasSize(before.size() + 3);
    }

    private long assertCreated(EmployeeCreateDTO input) {
        var result = employees.addEmployee(input);
        assertTrue(result.getOk());
        assertNotNull(result.getData());
        long id = db.queryForObject("""
                SELECT employee_id FROM t_employee WHERE login_name = ? AND department_id = 21002
                  AND NOT disabled_flag AND NOT deleted_flag AND NOT administrator_flag
                """, Long.class, input.getLoginName());
        assertTrue(bean(EmployeeCredentials.class).matchesPassword(id, result.getData()));
        return id;
    }

    private List<Long> roles(long employeeId) {
        return db.queryForList("SELECT role_id FROM t_role_employee WHERE employee_id = ?", Long.class, employeeId);
    }

    @Test
    void statusChangeRevokesOnlyTargetDevices() {
        var before = versions();
        var desktop = sessions.issue(20002, LoginDeviceEnum.PC);
        var mobile = sessions.issue(20002, LoginDeviceEnum.ANDROID);
        var other = sessions.issue(20005, LoginDeviceEnum.PC);
        login(20001, false);
        assertThrows(AccessDeniedException.class, () -> employees.updateDisableFlag(20002L));
        login(20001, false, "system:employee:disabled");
        assertFalse(employees.updateDisableFlag(20999L).getOk());
        assertEquals(before, versions());
        assertEquals(20002, sessions.authenticate(desktop));
        assertEquals(20002, sessions.authenticate(mobile));

        assertTrue(employees.updateDisableFlag(20002L).getOk());
        assertTrue(disabled(20002L));
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(desktop));
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(mobile));
        assertEquals(20005, sessions.authenticate(other));

        assertTrue(employees.updateDisableFlag(20002L).getOk());
        assertFalse(disabled(20002L));
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(desktop));
        assertEquals(20005, sessions.authenticate(other));
        assertOnlyChanged(before, 20002L);
    }

    private boolean disabled(long employeeId) {
        return db.queryForObject("SELECT disabled_flag FROM t_employee WHERE employee_id = ?", Boolean.class, employeeId);
    }

    @Test
    void batchDeletionRevokesOnlySelectedEmployees() {
        var before = versions();
        var ids = List.of(20002L, 20005L);
        var first = sessions.issue(20002, LoginDeviceEnum.PC);
        var second = sessions.issue(20005, LoginDeviceEnum.H5);
        var other = sessions.issue(20001, LoginDeviceEnum.PC);
        login(20001, false);
        assertThrows(AccessDeniedException.class, () -> employees.batchUpdateDeleteFlag(ids));
        login(20001, false, "system:employee:delete");
        assertTrue(employees.batchUpdateDeleteFlag(List.of()).getOk());
        assertTrue(employees.batchUpdateDeleteFlag(List.of(20999L)).getOk());
        assertEquals(before, versions());
        assertEquals(20002, sessions.authenticate(first));
        assertEquals(20005, sessions.authenticate(second));

        assertTrue(employees.batchUpdateDeleteFlag(ids).getOk());
        assertThat(db.queryForList("SELECT employee_id FROM t_employee WHERE deleted_flag", Long.class))
                .containsExactlyInAnyOrder(20002L, 20004L, 20005L);
        assertOnlyChanged(before, 20002L, 20005L);
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(first));
        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(second));
        assertEquals(20001, sessions.authenticate(other));
    }

    private void assertOnlyChanged(List<Map<String, Object>> before, Long... ids) {
        var unchanged = before.stream().filter(row -> row.get("role_id") != null
                || !List.of(ids).contains(row.get("employee_id"))).toList();
        assertThat(versions()).hasSize(before.size()).containsAll(unchanged);
    }

    private final ObjectMapper json = new ObjectMapper();

    // Use the filter chain and actual JSON projection for shared directory reads.
    private JsonNode read(String path, String body) throws Exception {
        var request = body == null ? get(path) : post(path).contentType(MediaType.APPLICATION_JSON).content(body);
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(30007))
                .andExpect(jsonPath("$.data").doesNotExist());
        request.header("Authorization", "Bearer " + sessions.issue(20001, LoginDeviceEnum.PC));
        var response = mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse();
        JsonNode data = json.readTree(response.getContentAsByteArray()).required("data");
        for (String field : List.of("loginPwd", "employeeUid", "avatar", "deletedFlag")) {
            assertTrue(data.findValues(field).isEmpty(), field);
        }
        if (path.startsWith("/employee/")) assertTrue(data.findValues("remark").isEmpty());
        return data;
    }

    @Test
    void departmentDirectoryPreservesHierarchy() throws Exception {
        var departments = read("/department/listAll", null);
        assertThat(departments.findValuesAsText("departmentId")).containsExactly("21003", "21002", "21001", "1");
        assertEquals("Name 20005", departments.get(1).path("managerName").asText());
        assertEquals(21001L, departments.get(1).path("parentId").asLong());
        var tree = read("/department/treeList", null);
        assertEquals(3, tree.size());
        var north = tree.get(1);
        assertEquals(21001L, north.path("departmentId").asLong());
        assertEquals(21002L, north.at("/children/0/departmentId").asLong());
        assertThat(north.findValuesAsText("departmentId")).containsExactly("21001", "21002");
    }

    @Test
    void employeePageIncludesChildrenAndExcludesDeleted() throws Exception {
        var page = read("/employee/query", """
                {"pageNum":1,"pageSize":10,"departmentId":21001,"deletedFlag":true}
                """);
        assertEquals(3, page.path("total").asInt());
        assertThat(page.findValuesAsText("employeeId")).containsExactlyInAnyOrder("20002", "20003", "20005");
        var child = page.path("list").findParents("employeeId").stream()
                .filter(row -> row.get("employeeId").asLong() == 20005L).findFirst().orElseThrow();
        assertEquals("North/Child", child.path("departmentName").asText());
        assertEquals("Analyst", child.path("positionName").asText());
        assertFalse(child.has("roleNameList"));
        assertFalse(child.has("roleIdList"));
    }

    @Test
    void employeeRoleFieldsFollowTheCurrentGrant() throws Exception {
        String query = """
                {"pageNum":1,"pageSize":10,"departmentId":21002}
                """;
        db.update("INSERT INTO t_role_menu (role_id, menu_id) VALUES (23001,274)");
        var plain = read("/employee/query", query).required("list").get(0);
        assertFalse(plain.has("roleNameList"));
        assertFalse(plain.has("roleIdList"));
        db.update("INSERT INTO t_role_menu (role_id, menu_id) VALUES (23001,275)");
        var allowed = read("/employee/query", query).required("list").get(0);
        assertEquals("Assignable", allowed.at("/roleNameList/0").asText());
        assertEquals(23002, allowed.at("/roleIdList/0").asLong());
        db.update("DELETE FROM t_role_menu WHERE role_id=23001 AND menu_id=275");
        var revoked = read("/employee/query", query).required("list").get(0);
        assertFalse(revoked.has("roleIdList"));
        assertFalse(revoked.has("roleNameList"));
        db.update("UPDATE t_employee SET administrator_flag=true WHERE employee_id=20001");
        assertEquals(23002, read("/employee/query", query).at("/list/0/roleIdList/0").asLong());
    }

    @Test
    void employeeDirectoryFiltersStatus() throws Exception {
        assertThat(read("/employee/queryAll", null).findValuesAsText("employeeId"))
                .containsExactlyInAnyOrder("20001", "20002", "20003", "20005");
        assertThat(read("/employee/queryAll?disabledFlag=false", null).findValuesAsText("employeeId"))
                .containsExactlyInAnyOrder("20001", "20002", "20005");
        assertThat(read("/employee/queryAll?disabledFlag=true", null).findValuesAsText("employeeId"))
                .containsExactly("20003");
    }

    @Test
    void employeeDepartmentListsOnlyDirectMembers() throws Exception {
        var direct = read("/employee/getAllEmployeeByDepartmentId/21001", null);
        assertThat(direct.findValuesAsText("employeeId")).containsExactlyInAnyOrder("20002", "20003");
        assertThat(direct.findValuesAsText("departmentName")).containsExactly("North", "North");
        assertEquals(0, read("/employee/getAllEmployeeByDepartmentId/21999", null).size());
    }

    @Test
    void passwordComplexityReturnsOnlyTheFlag() throws Exception {
        var value = read("/employee/getPasswordComplexityEnabled", null);
        assertTrue(value.isBoolean());
        assertTrue(value.booleanValue());
    }

    @Test
    void positionOptionsExcludeDeleted() throws Exception {
        assertThat(read("/position/queryList", null).findValuesAsText("positionId"))
                .containsExactlyInAnyOrder("22001", "22002");
    }

    @Test
    void positionPageRequiresAdministrator() throws Exception {
        String path = "/position/queryPage";
        String body = """
                {"pageNum":1,"pageSize":10,"keywords":"analyst","deletedFlag":true}
                """;
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + sessions.issue(20001, LoginDeviceEnum.PC)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(30005))
                .andExpect(jsonPath("$.data").doesNotExist());
        db.update("UPDATE t_employee SET administrator_flag = true WHERE employee_id = 20001");
        var page = read(path, body);
        assertEquals(1, page.path("total").asInt());
        assertThat(page.findValuesAsText("positionId")).containsExactly("22001");
    }
}
