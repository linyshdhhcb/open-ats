package org.openats.modules.permission.menu.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openats.modules.permission.menu.dto.MenuCreateDTO;
import org.openats.modules.permission.menu.dto.MenuUpdateDTO;
import org.openats.modules.permission.menu.entity.MenuEntity;
import org.openats.modules.permission.menu.mapper.MenuMapper;
import org.openats.modules.permission.role.service.RoleGrantGuard;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;

class MenuServiceTest {
    private static final String VIEW = "/permission/menu/menu-list.vue";
    private final MenuService service = new MenuService();
    private final MenuMapper mapper = mock(MenuMapper.class);

    @BeforeEach
    void prepare() {
        setField(service, "menuMapper", mapper);
        setField(service, "grants", mock(RoleGrantGuard.class));
    }

    @Test
    void createRejectsMissingViewsAndAliasesBeforeWriting() {
        var input = new MenuCreateDTO();
        input.setMenuType(2);
        input.setFrameFlag(false);
        for (String component : new String[]{null, "/authorization/menu/menu-list.vue", "/unknown.vue",
                VIEW.substring(1), "/permission/menu/Menu-List.vue"}) {
            input.setComponent(component);
            assertNotEquals(0, service.addMenu(input).getCode());
        }
        verifyNoInteractions(mapper);
        input.setComponent(VIEW);
        assertEquals(0, service.addMenu(input).getCode());
        verify(mapper).insert(any(MenuEntity.class));
    }

    @Test
    void updateChecksTheEffectiveValueAndKeepsGroupsIndependent() {
        var stored = new MenuEntity();
        stored.setDeletedFlag(false);
        stored.setComponent(VIEW);
        when(mapper.selectById(26L)).thenReturn(stored);
        var edit = new MenuUpdateDTO();
        edit.setMenuId(26L);
        edit.setMenuType(2);
        edit.setFrameFlag(false);
        edit.setComponent("/retired.vue");
        assertNotEquals(0, service.updateMenu(edit).getCode());
        verify(mapper, never()).updateById(any(MenuEntity.class));
        edit.setComponent(null);
        assertEquals(0, service.updateMenu(edit).getCode());
        edit.setMenuType(1);
        assertEquals(0, service.updateMenu(edit).getCode());
        verify(mapper, times(2)).updateById(any(MenuEntity.class));
    }
}
