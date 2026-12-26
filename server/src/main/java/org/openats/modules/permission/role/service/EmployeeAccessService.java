package org.openats.modules.permission.role.service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.api.MenuItem;
import org.openats.modules.permission.role.vo.RoleVO;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmployeeAccessService implements EmployeeAccess {
    private final EmployeeDirectory directory;
    private final RoleEmployeeService roles;
    private final RoleMenuService menus;

    @Override
    public Grants forEmployee(Long employeeId) {
        var account = directory.findById(employeeId);
        if (account == null || !Boolean.FALSE.equals(account.getDisabledFlag())
                || !Boolean.FALSE.equals(account.getDeletedFlag())) {
            return new Grants(Set.of(), List.of(), Set.of());
        }
        var assigned = roles.getRoleIdList(employeeId);
        var ids = assigned.stream().map(RoleVO::getRoleId).toList();
        var items = BeanCopyUtils.copyList(menus.getMenuList(ids, Boolean.TRUE.equals(account.getAdministratorFlag())), MenuItem.class);
        var permissions = new HashSet<String>();
        for (var item : items) {
            if (item.getPermsType() != null && item.getApiPerms() != null && !item.getApiPerms().isEmpty()) {
                permissions.addAll(Arrays.asList(item.getApiPerms().split(",")));
            }
        }
        return new Grants(assigned.stream().map(RoleVO::getRoleCode).collect(Collectors.toSet()), items, permissions);
    }
}
