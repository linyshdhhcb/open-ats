package org.openats.common.util;

import jakarta.validation.Validation;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openats.common.exception.BusinessException;
import org.openats.common.model.PageQueryDTO;
import org.openats.common.model.PageQueryDTO.SortItem;
import org.openats.modules.audit.operation.dto.OperateLogQueryDTO;
import org.openats.modules.auth.history.dto.LoginLogQueryDTO;
import org.openats.modules.auth.security.dto.LoginFailQueryDTO;
import org.openats.modules.file.dto.FileQueryDTO;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.organization.employee.dto.EmployeeQueryDTO;
import org.openats.modules.organization.position.dto.PositionQueryDTO;
import org.openats.modules.permission.role.dto.RoleEmployeeQueryDTO;
import org.openats.modules.system.config.dto.ConfigQueryDTO;
import org.openats.modules.system.dictionary.dto.DictionaryQueryDTO;
import org.openats.modules.system.health.dto.HeartbeatRecordQueryDTO;

import static org.junit.jupiter.api.Assertions.*;

class PageQueryUtilsTest {

    private record Example(PageQueryDTO query, String qualified, String unqualified) {}

    private static List<Example> examples() {
        var members = new RoleEmployeeQueryDTO();
        members.setRoleId("42");
        return List.of(
                new Example(new OperateLogQueryDTO(), "t_operate_log.success_flag", "operate_log_id"),
                new Example(new LoginLogQueryDTO(), "t_login_log.login_result", "login_log_id"),
                new Example(new LoginFailQueryDTO(), "t_login_fail.login_lock_begin_time", "login_fail_count"),
                new Example(new FileQueryDTO(), "t_file.file_size", "file_name"),
                new Example(new MessageQueryDTO(), "t_message.message_id", "read_time"),
                new Example(new EmployeeQueryDTO(), "t_department.department_name", "employee_id"),
                new Example(new PositionQueryDTO(), "t_position.position_level", "sort"),
                new Example(members, "t_employee.employee_id", "actual_name"),
                new Example(new ConfigQueryDTO(), "t_config.config_key", "config_name"),
                new Example(new DictionaryQueryDTO(), "t_dict.dict_code", "dict_id"),
                new Example(new HeartbeatRecordQueryDTO(), "t_heart_beat_record.heart_beat_time", "process_no"));
    }

    private static SortItem order(String column, Boolean ascending) {
        var item = new SortItem();
        item.setColumn(column);
        item.setIsAsc(ascending);
        return item;
    }

    @Test
    void retainsPaginationAndSortOrderForEachQuery() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            for (var example : examples()) {
                var query = example.query();
                query.setPageNum(501L);
                query.setPageSize(500L);
                query.setSearchCount(false);
                assertTrue(PageQueryUtils.convert2PageQuery(query).orders().isEmpty());
                query.setSortItemList(List.of(order(example.qualified(), false), order(example.unqualified(), true)));
                assertTrue(factory.getValidator().validate(query).isEmpty(), example.qualified());
                var page = PageQueryUtils.convert2PageQuery(query);
                assertEquals(501, page.getCurrent());
                assertEquals(500, page.getSize());
                assertFalse(page.searchCount());
                assertEquals(2, page.orders().size());
                assertEquals(example.qualified(), page.orders().get(0).getColumn());
                assertFalse(page.orders().get(0).isAsc());
                assertEquals(example.unqualified(), page.orders().get(1).getColumn());
                assertTrue(page.orders().get(1).isAsc());
            }
        }
    }

    @Test
    void residualMembershipSupportsOnlyIdentifierOrdering() {
        var members = new RoleEmployeeQueryDTO();
        members.setRoleId("42");
        members.setPageNum(1L);
        members.setPageSize(10L);
        members.setResidual(true);
        members.setSortItemList(List.of(order("t_role_employee.employee_id", true)));
        assertEquals(1, PageQueryUtils.convert2PageQuery(members).orders().size());
        members.setSortItemList(List.of(order("actual_name", true)));
        assertThrows(BusinessException.class, () -> PageQueryUtils.convert2PageQuery(members));
    }

    @Test
    void rejectsUnknownAndCrossQueryColumnsWithoutEchoingInput() {
        for (var example : examples()) {
            var query = example.query();
            query.setPageNum(1L);
            query.setPageSize(1L);
            for (String column : List.of("unknown_field", "t_employee.login_pwd", "other.create_time",
                    "some name", "t_department.employee_id", "  ", "create_time desc")) {
                query.setSortItemList(List.of(order(example.unqualified(), true), order(column, false)));
                var error = assertThrows(BusinessException.class, () -> PageQueryUtils.convert2PageQuery(query));
                assertFalse(error.getMessage().contains(column));
            }
        }
        var members = new RoleEmployeeQueryDTO();
        members.setPageNum(1L);
        members.setPageSize(1L);
        members.setSortItemList(List.of(order("t_employee.email", true)));
        assertThrows(BusinessException.class, () -> PageQueryUtils.convert2PageQuery(members));
    }

    @Test
    void enforcesBoundsAndItemValidationInsideAndOutsideMvc() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var query = new FileQueryDTO();
            for (Long[] pair : List.of(new Long[]{0L, 1L}, new Long[]{-1L, 1L}, new Long[]{1L, 0L},
                    new Long[]{1L, -1L}, new Long[]{1L, 501L}, new Long[]{null, 1L}, new Long[]{1L, null})) {
                query.setPageNum(pair[0]);
                query.setPageSize(pair[1]);
                assertFalse(validator.validate(query).isEmpty());
                assertThrows(BusinessException.class, () -> PageQueryUtils.convert2PageQuery(query));
            }
            query.setPageNum(1L);
            query.setPageSize(1L);
            for (var items : List.of(Collections.<SortItem>singletonList(null), List.of(order("file_name", null)),
                    List.of(order(null, true)), Collections.nCopies(11, order("file_name", true)))) {
                query.setSortItemList(items);
                assertFalse(validator.validate(query).isEmpty());
                assertThrows(BusinessException.class, () -> PageQueryUtils.convert2PageQuery(query));
            }
        }
    }
}
