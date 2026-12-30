package org.openats.modules.system.config.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.system.config.dto.ConfigQueryDTO;
import org.openats.modules.system.config.dto.ConfigUpdateDTO;
import org.openats.modules.system.config.entity.ConfigEntity;
import org.openats.modules.system.config.mapper.ConfigMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfigAccessTest {
    private static final String POLICY = "level3_protect_config";
    @Mock ConfigMapper mapper;
    @Spy PermissionChecker permission = new PermissionChecker();
    @InjectMocks ConfigService config;

    @AfterEach
    void clear() {
        StaffTestIdentity.clear();
    }

    private void login(boolean admin) {
        StaffTestIdentity.login(42L, admin, null);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void policyVisibilityAlsoAppliesToGenericConfigQueries(boolean admin) {
        login(admin);
        assertEquals(admin, config.queryByKey("LEVEL3_PROTECT_CONFIG").getOk());
        assertTrue(config.queryByKey("example").getOk());
        var page = new ConfigQueryDTO();
        page.setPageSize(10L);
        page.setPageNum(1L);
        assertTrue(config.queryConfigPage(page).getOk());
        verify(mapper).queryByPage(any(), same(page), eq(admin ? null : POLICY));
    }

    @Test
    void mapperBindsExclusionBeforePaginationAndOmitsItForAdministrator() throws Exception {
        var configuration = new Configuration();
        var path = Path.of("src/main/resources/mapper/system/config/ConfigMapper.xml");
        try (var stream = Files.newInputStream(path)) {
            new XMLMapperBuilder(stream, configuration, path.toString(), configuration.getSqlFragments()).parse();
        }
        var statement = configuration.getMappedStatement(ConfigMapper.class.getName() + ".queryByPage");
        var parameters = new HashMap<String, Object>();
        parameters.put("query", new ConfigQueryDTO());
        parameters.put("excludedKey", POLICY);
        var staffSql = statement.getBoundSql(parameters);
        assertTrue(staffSql.getSql().contains("LOWER(config_key) != LOWER(?)"));
        assertEquals("excludedKey", staffSql.getParameterMappings().get(0).getProperty());
        assertFalse(staffSql.getSql().contains(POLICY));
        parameters.put("excludedKey", null);
        String adminSql = statement.getBoundSql(parameters).getSql();
        assertFalse(adminSql.contains("LOWER(config_key) != LOWER(?)"));
        assertTrue(adminSql.contains("LOWER(BTRIM(config_key)) != 'careers_site'"));
        assertTrue(staffSql.getSql().contains("LOWER(BTRIM(config_key)) != 'careers_site'"));
    }

    @Test
    void reservedKeyCannotBeCreatedOverwrittenOrRenamedByNonAdministrator() {
        login(false);
        var form = new ConfigUpdateDTO();
        form.setConfigId(5L);
        form.setConfigKey("LEVEL3_PROTECT_CONFIG");
        assertFalse(config.add(form).getOk());
        verifyNoInteractions(mapper);
        var row = new ConfigEntity();
        row.setConfigKey("ordinary");
        when(mapper.selectById(5L)).thenReturn(row);
        assertFalse(config.updateConfig(form).getOk());
        row.setConfigKey(POLICY);
        form.setConfigKey("ordinary");
        assertFalse(config.updateConfig(form).getOk());
        verify(mapper, times(2)).selectById(5L);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void ordinaryConfigUpdateRemainsAvailableAndChecksWriteCount() {
        login(false);
        var form = new ConfigUpdateDTO();
        form.setConfigId(5L);
        form.setConfigKey("ordinary");
        var row = new ConfigEntity();
        row.setConfigId(5L);
        row.setConfigKey("ordinary");
        when(mapper.selectById(5L)).thenReturn(row);
        when(mapper.update(any(ConfigEntity.class), any())).thenReturn(0, 1);
        assertFalse(config.updateConfig(form).getOk());
        assertTrue(config.updateConfig(form).getOk());
    }
}
