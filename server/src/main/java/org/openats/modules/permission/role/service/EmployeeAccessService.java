package org.openats.modules.permission.role.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.permission.api.MenuItem;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.mapper.RoleMenuMapper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmployeeAccessService implements EmployeeAccess {
    private static final Grants EMPTY = new Grants(Set.of(), List.of(), Set.of());
    private final RoleEmployeeMapper roles;
    private final RoleMenuMapper menus;

    @Override
    public Grants authorities(EmployeeProfile account) {
        return load(account, false);
    }

    @Override
    public Grants withMenus(EmployeeProfile account) {
        return load(account, true);
    }

    private Grants load(EmployeeProfile account, boolean includeMenus) {
        if (account == null || account.getEmployeeId() == null || account.getEmployeeId() <= 0
                || !Boolean.FALSE.equals(account.getDisabledFlag())
                || !Boolean.FALSE.equals(account.getDeletedFlag())) {
            return EMPTY;
        }

        boolean admin = Boolean.TRUE.equals(account.getAdministratorFlag());
        var roleCodes = new HashSet<String>();
        var roleIds = new ArrayList<Long>();
        for (var role : roles.selectRoleByEmployeeId(account.getEmployeeId())) {
            if (role == null || role.getRoleId() == null) continue;
            if (role.getRoleCode() != null && !role.getRoleCode().isBlank()) roleCodes.add(role.getRoleCode());
            if (!admin) roleIds.add(role.getRoleId());
        }
        // Both menu queries treat an empty role list as unrestricted. Only administrators may pass it.
        if (!admin && roleIds.isEmpty()) return EMPTY;

        var permissions = new HashSet<String>();
        if (!includeMenus) {
            for (var action : menus.selectActionsByRoleIdList(roleIds)) {
                permissions.addAll(MenuItem.declaredActions(action.permsType(), action.apiPerms()));
            }
            return new Grants(roleCodes, List.of(), permissions);
        }
        var items = BeanCopyUtils.copyList(menus.selectMenuListByRoleIdList(roleIds, false), MenuItem.class);
        for (var item : items) {
            permissions.addAll(MenuItem.declaredActions(item.getPermsType(), item.getApiPerms()));
        }
        return new Grants(roleCodes, items, permissions);
    }
}
