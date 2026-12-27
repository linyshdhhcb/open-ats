package org.openats.modules.permission.role.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.common.util.EnumUtils;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.permission.api.MenuItem;
import org.openats.modules.permission.menu.entity.MenuEntity;
import org.openats.modules.permission.role.entity.RoleDataScopeEntity;
import org.openats.modules.permission.role.mapper.RoleDataScopeMapper;
import org.openats.modules.permission.role.mapper.RoleEmployeeMapper;
import org.openats.modules.permission.role.mapper.RoleMapper;
import org.openats.modules.permission.role.mapper.RoleMenuMapper;
import org.openats.modules.permission.scope.enums.DataScopeTypeEnum;
import org.openats.modules.permission.scope.enums.DataScopeViewTypeEnum;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.PatternMatchUtils;

@Service
@RequiredArgsConstructor
public class RoleGrantGuard {
    public static final String ADD_MEMBER = "system:role:employee:add";
    public static final String REMOVE_MEMBER = "system:role:employee:delete";
    public static final String UPDATE_MENUS = "system:role:menu:update";
    public static final String UPDATE_SCOPE = "system:role:dataScope:update";

    private final RoleEmployeeMapper memberships;
    private final RoleMenuMapper menus;
    private final RoleDataScopeMapper scopes;
    private final RoleMapper roles;
    private final PermissionChecker permission;
    private final EmployeeDirectory directory;

    /** Caller holds the write transaction through both authorization and persistence. */
    public void lock() {
        actor();
        memberships.lockGrantChanges();
    }

    private StaffPrincipal actor() {
        var actor = permission.currentStaff();
        if (actor == null) {
            throw new AccessDeniedException("role");
        }
        return actor;
    }

    public boolean isAdministrator() {
        return Boolean.TRUE.equals(actor().getAdministratorFlag());
    }

    public Set<Long> actorRoleIds() {
        return new HashSet<>(memberships.selectRoleIdByEmployeeId(actor().getUserId()));
    }

    private List<MenuEntity> actorMenus() {
        var roleIds = actorRoleIds();
        return roleIds.isEmpty() ? List.of() : menus.selectMenuListByRoleIdList(List.copyOf(roleIds), false);
    }

    public Set<Long> actorMenuIds() {
        return actorMenus().stream().map(MenuEntity::getMenuId).collect(Collectors.toSet());
    }

    public void requireAction(String action) {
        if (isAdministrator()) return;
        // Re-read grants under the write lock. The request snapshot may predate a revocation.
        boolean granted = actorMenus().stream()
                .flatMap(menu -> MenuItem.declaredActions(menu.getPermsType(), menu.getApiPerms()).stream())
                .anyMatch(pattern -> PatternMatchUtils.simpleMatch(pattern, action));
        if (!granted) {
            throw new AccessDeniedException(action);
        }
    }

    /** 员工编辑先写员工行，再锁角色关联。批量添加沿用相同顺序，避免交叉等待。 */
    public Set<Long> lockNewMembers(Long roleId, Set<Long> requested) {
        actor();
        var active = directory.lockActiveEmployeeIds(requested);
        memberships.lockGrantChanges();
        var added = new HashSet<>(requested);
        added.removeAll(memberships.selectEmployeeIdByRoleIdList(List.of(roleId)));
        if (added.isEmpty()) {
            requireAction(ADD_MEMBER);
        } else {
            requireAddMembers(added, List.of(roleId), active);
        }
        return added;
    }

    /** 员工新增或编辑时已在同一事务中写入目标行，按写入后的状态判断。 */
    public void requireAddMembers(Collection<Long> employeeIds, Collection<Long> roleIds) {
        requireAddMembers(employeeIds, roleIds, directory.lockActiveEmployeeIds(employeeIds));
    }

    private void requireAddMembers(Collection<Long> employeeIds, Collection<Long> roleIds, Set<Long> active) {
        requireAction(ADD_MEMBER);
        if (employeeIds.contains(actor().getUserId()) || !active.containsAll(employeeIds)) {
            throw new AccessDeniedException(ADD_MEMBER);
        }
        boolean admin = isAdministrator();
        Set<Long> availableMenus = admin ? Set.of() : actorMenuIds();
        Map<Integer, Integer> availableLevels = admin ? Map.of() : actorScopeLevels();
        for (Long roleId : roleIds) {
            if (roleId == null || roles.selectById(roleId) == null) throw new AccessDeniedException(ADD_MEMBER);
            if (admin) continue;
            if (!availableMenus.containsAll(menus.queryMenuIdByRoleId(roleId))) throw new AccessDeniedException(ADD_MEMBER);
            for (var scope : scopes.listByRoleId(roleId)) {
                if (!coversScope(availableLevels, scope)) throw new AccessDeniedException(ADD_MEMBER);
            }
        }
    }

    /** 批量读取选项的委派上限。实际写入仍须在授权锁内复核操作人、目标员工和角色。 */
    Predicate<Long> assignableRoles() {
        if (isAdministrator()) return id -> true;
        var ownRoles = actorRoleIds();
        if (ownRoles.isEmpty()) return id -> false;
        var ownMenus = menus.selectMenuListByRoleIdList(List.copyOf(ownRoles), false);
        var availableMenus = ownMenus.stream().map(MenuEntity::getMenuId).collect(Collectors.toSet());
        var excluded = new HashSet<Long>();
        for (var entry : menus.queryAllRoleMenu()) {
            if (!availableMenus.contains(entry.getMenuId())) excluded.add(entry.getRoleId());
        }
        var allScopes = scopes.selectList(null);
        var availableLevels = levels(allScopes.stream().filter(scope -> ownRoles.contains(scope.getRoleId())).toList());
        for (var scope : allScopes) {
            if (!coversScope(availableLevels, scope)) excluded.add(scope.getRoleId());
        }
        return id -> !excluded.contains(id);
    }

    private static boolean coversScope(Map<Integer, Integer> available, RoleDataScopeEntity scope) {
        var view = EnumUtils.getEnumByValue(scope.getViewType(), DataScopeViewTypeEnum.class);
        return view != null && EnumUtils.checkEnum(scope.getDataScopeType(), DataScopeTypeEnum.class)
                && view.getLevel() <= available.getOrDefault(scope.getDataScopeType(), 0);
    }

    public void requireMenuChange(Long roleId, Collection<Long> requested) {
        requireAction(UPDATE_MENUS);
        Set<Long> added = new HashSet<>(requested);
        added.removeAll(menus.queryMenuIdByRoleId(roleId));
        if (!added.isEmpty() && (actorRoleIds().contains(roleId) || (!isAdministrator() && !actorMenuIds().containsAll(added)))) {
            throw new AccessDeniedException(UPDATE_MENUS);
        }
    }

    public void requireScopeChange(Long roleId, List<RoleDataScopeEntity> requested) {
        requireAction(UPDATE_SCOPE);
        if (roles.selectById(roleId) == null) throw new AccessDeniedException(UPDATE_SCOPE);
        var current = levels(scopes.listByRoleId(roleId));
        boolean ownRole = actorRoleIds().contains(roleId);
        boolean admin = isAdministrator();
        var available = admin ? Map.<Integer, Integer>of() : actorScopeLevels();
        for (var entry : levels(requested).entrySet()) {
            int before = current.getOrDefault(entry.getKey(), 0);
            if (entry.getValue() > before && (ownRole || (!admin && entry.getValue() > available.getOrDefault(entry.getKey(), 0)))) {
                throw new AccessDeniedException(UPDATE_SCOPE);
            }
        }
    }

    private Map<Integer, Integer> actorScopeLevels() {
        var ids = actorRoleIds();
        return ids.isEmpty() ? Map.of() : levels(scopes.listByRoleIdList(List.copyOf(ids)));
    }

    private Map<Integer, Integer> levels(List<RoleDataScopeEntity> grants) {
        Map<Integer, Integer> result = new HashMap<>();
        for (var grant : grants) {
            var level = EnumUtils.getEnumByValue(grant.getViewType(), DataScopeViewTypeEnum.class);
            if (level == null || !EnumUtils.checkEnum(grant.getDataScopeType(), DataScopeTypeEnum.class)) {
                throw new AccessDeniedException(UPDATE_SCOPE);
            }
            result.merge(grant.getDataScopeType(), level.getLevel(), Math::max);
        }
        return result;
    }
}
