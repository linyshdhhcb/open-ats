package org.openats.infrastructure.security;

import jakarta.servlet.Filter;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.Set;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.common.enums.SystemEnvironmentEnum;
import org.openats.common.model.SystemEnvironment;
import org.openats.infrastructure.security.session.IsolatedRedis;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.organization.api.EmployeeChanged;
import org.openats.modules.organization.api.EmployeeDirectory;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.EmployeeAccess;
import org.openats.modules.system.api.SecurityPolicy;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StaffSecurityRedisIntegrationTest {
    @Test
    void liveRedisTracksDeviceChangesGrantsAndCommittedRevocation(@TempDir Path temp) throws Exception {
        var directory = mock(EmployeeDirectory.class);
        var employee = new EmployeeProfile();
        employee.setEmployeeId(7L);
        employee.setDisabledFlag(false);
        employee.setDeletedFlag(false);
        when(directory.findById(7L)).thenReturn(employee);
        var access = mock(EmployeeAccess.class);
        var editor = new EmployeeAccess.Grants(Set.of(), List.of(), Set.of("system:employee:update"));
        var reader = new EmployeeAccess.Grants(Set.of(), List.of(), Set.of());
        when(access.authorities(employee)).thenReturn(editor);
        var policy = mock(SecurityPolicy.class);
        when(policy.getLoginActiveTimeoutSeconds()).thenReturn(1800);
        var dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenAnswer(invocation -> mock(Connection.class));
        var tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));

        try (var redis = IsolatedRedis.start(temp)) {
            new WebApplicationContextRunner()
                    .withPropertyValues("spring.profiles.active=test", "access-control-allow-origin=http://localhost:8081")
                    .withUserConfiguration(StaffSecurityWebTest.Setup.class, TransactionalEventListenerFactory.class)
                    .withInitializer(ctx -> ctx.getBeanFactory().registerSingleton("stringRedisTemplate", redis.template()))
                    .withBean(SystemEnvironment.class, () -> new SystemEnvironment(false, "openats", SystemEnvironmentEnum.TEST))
                    .withBean(EmployeeDirectory.class, () -> directory)
                    .withBean(EmployeeAccess.class, () -> access)
                    .withBean(SecurityPolicy.class, () -> policy)
                    .run(ctx -> {
                        assertEquals(1, ctx.getBeansOfType(SecurityFilterChain.class).size());
                        var mvc = MockMvcBuilders.webAppContextSetup(ctx.getSourceApplicationContext())
                                .addFilters(ctx.getBean("springSecurityFilterChain", Filter.class)).build();
                        var sessions = ctx.getBean(StaffSessions.class);
                        String oldPc = sessions.issue(7, LoginDeviceEnum.PC);
                        String phone = sessions.issue(7, LoginDeviceEnum.ANDROID);
                        String pc = sessions.issue(7, LoginDeviceEnum.PC);
                        edit(mvc, oldPc, 30007);
                        edit(mvc, pc, 0);
                        edit(mvc, phone, 0);
                        when(access.authorities(employee)).thenReturn(reader);
                        edit(mvc, pc, 30005);
                        when(access.authorities(employee)).thenReturn(editor);
                        ctx.publishEvent(new EmployeeChanged(7L, false));
                        edit(mvc, pc, 0);

                        tx.executeWithoutResult(status -> {
                            ctx.publishEvent(new EmployeeChanged(7L, true));
                            status.setRollbackOnly();
                        });
                        edit(mvc, pc, 0);
                        tx.executeWithoutResult(status -> {
                            ctx.publishEvent(new EmployeeChanged(7L, true));
                            assertEquals(7, sessions.authenticate(pc));
                        });
                        edit(mvc, pc, 30007);
                        edit(mvc, phone, 30007);
                        String replacement = sessions.issue(7, LoginDeviceEnum.H5);
                        sessions.logout(replacement);
                        edit(mvc, replacement, 30007);
                        String disabled = sessions.issue(7, LoginDeviceEnum.PC);
                        employee.setDisabledFlag(true);
                        edit(mvc, disabled, 30008);
                        assertThrows(BadCredentialsException.class, () -> sessions.authenticate(disabled));
                        verify(policy, atLeastOnce()).getLoginActiveTimeoutSeconds();
                        assertTrue(redis.template().keys("openats:test:staff-session:*").isEmpty());
                    });
        }
    }

    private void edit(MockMvc mvc, String token, int expected) throws Exception {
        mvc.perform(post("/fixture/edit").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(expected));

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        SecurityContextHolder.clearContext();
    }
}
