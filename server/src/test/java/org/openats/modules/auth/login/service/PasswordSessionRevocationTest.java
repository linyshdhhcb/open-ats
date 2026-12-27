package org.openats.modules.auth.login.service;

import java.nio.file.Path;
import java.sql.Connection;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openats.common.enums.LoginDeviceEnum;
import org.openats.infrastructure.security.session.IsolatedRedis;
import org.openats.infrastructure.security.session.RedisStaffSessions;
import org.openats.infrastructure.security.session.StaffSessions;
import org.openats.modules.organization.api.EmployeeChanged;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordSessionRevocationTest {
    private static TransactionTemplate transactions() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenAnswer(invocation -> mock(Connection.class));
        return new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    private static AnnotationConfigApplicationContext listeners(StaffSessions sessions) {
        var spring = new AnnotationConfigApplicationContext();
        spring.getBeanFactory().registerSingleton("staffSessionRevocation", new StaffSessionRevocation(sessions));
        spring.register(TransactionalEventListenerFactory.class);
        spring.refresh();
        return spring;
    }

    @Test
    void changesOutsideTransactionsRevokeOnlyTheAffectedEmployeesImmediately() {
        var sessions = mock(StaffSessions.class);
        try (var spring = listeners(sessions)) {
            spring.publishEvent(new EmployeeChanged(7L, false));
            verifyNoInteractions(sessions);
            for (long id : new long[] {7L, 42L}) {
                spring.publishEvent(new EmployeeChanged(id, true));
                verify(sessions).revokeAll(id);
            }
            verifyNoMoreInteractions(sessions);
        }
    }

    @Test
    void failedRevocationAfterCommitBlocksOldSessionsAndRecoversBeforeReLogin(@TempDir Path dir) throws Exception {
        try (var redis = IsolatedRedis.start(dir)) {
            var template = spy(redis.template());
            var sessions = new RedisStaffSessions(template, "test", Duration.ofMinutes(5), () -> -1);
            try (var spring = listeners(sessions)) {
                String first = sessions.issue(7, LoginDeviceEnum.PC);
                String phone = sessions.issue(7, LoginDeviceEnum.H5);
                String other = sessions.issue(42, LoginDeviceEnum.PC);
                // Only fail revocation, leaving ordinary Redis reads and writes available.
                doThrow(new RedisConnectionFailureException("fixture")).when(template).execute(
                        any(RedisScript.class),
                        argThat(keys -> keys != null && keys.size() == LoginDeviceEnum.values().length),
                        any(Object[].class));
                transactions().executeWithoutResult(status -> spring.publishEvent(new EmployeeChanged(7L, true)));
                assertThrows(RedisConnectionFailureException.class, () -> sessions.authenticate(first));
                assertThrows(RedisConnectionFailureException.class, () -> sessions.issue(7, LoginDeviceEnum.PC));
                assertEquals(42, sessions.authenticate(other));
                reset(template);
                String replacement = sessions.issue(7, LoginDeviceEnum.PC);
                assertThrows(BadCredentialsException.class, () -> sessions.authenticate(first));
                assertThrows(BadCredentialsException.class, () -> sessions.authenticate(phone));
                assertEquals(7, sessions.authenticate(replacement));
                assertEquals(42, sessions.authenticate(other));
            }
        }
    }

    @Test
    void oldRedisResultCannotOutliveCompletedRevocationOrRevokeTheReplacement(@TempDir Path dir) throws Exception {
        try (var redis = IsolatedRedis.start(dir)) {
            var template = spy(redis.template());
            var sessions = new RedisStaffSessions(template, "test", Duration.ofMinutes(5), () -> -1);
            String previous = sessions.issue(7, LoginDeviceEnum.PC);
            var checked = new CountDownLatch(1);
            var release = new CountDownLatch(1);
            doAnswer(invocation -> {
                Object result = invocation.callRealMethod();
                checked.countDown();
                assertTrue(release.await(10, TimeUnit.SECONDS));
                return result;
            }).when(template).execute(any(RedisScript.class), argThat(keys -> keys != null && keys.size() == 1),
                    any(Object[].class));
            var late = CompletableFuture.runAsync(() ->
                    assertThrows(BadCredentialsException.class, () -> sessions.authenticate(previous)));
            String replacement;
            try {
                assertTrue(checked.await(10, TimeUnit.SECONDS));
                sessions.revokeAll(7);
                replacement = sessions.issue(7, LoginDeviceEnum.PC);
            } finally {
                release.countDown();
            }
            late.get(10, TimeUnit.SECONDS);
            assertEquals(7, sessions.authenticate(replacement));
        }
    }

    @Test
    void profileChangesPreserveSessionsAndPasswordChangesRevokeOnlyOnceAfterCommit() throws Exception {
        var sessions = mock(StaffSessions.class);
        try (var spring = listeners(sessions)) {
            var tx = transactions();
            tx.executeWithoutResult(status -> spring.publishEvent(new EmployeeChanged(7L, false)));
            verifyNoInteractions(sessions);
            tx.executeWithoutResult(status -> {
                spring.publishEvent(new EmployeeChanged(7L, true));
                status.setRollbackOnly();
            });
            verifyNoInteractions(sessions);
            tx.executeWithoutResult(status -> {
                spring.publishEvent(new EmployeeChanged(7L, true));
                verifyNoInteractions(sessions);
            });
            verify(sessions).revokeAll(7L);
            verifyNoMoreInteractions(sessions);
        }
    }

    @Test
    void rollbackPreservesTokensAndCommitRevokesEveryTokenOfOnlyTheAffectedEmployee(@TempDir Path dir) throws Exception {
        try (var redis = IsolatedRedis.start(dir)) {
            var sessions = new RedisStaffSessions(redis.template(), "test", Duration.ofMinutes(5), () -> -1);
            try (var spring = listeners(sessions)) {
                var tx = transactions();
                String first = sessions.issue(7, LoginDeviceEnum.PC);
                String second = sessions.issue(7, LoginDeviceEnum.H5);
                String unrelated = sessions.issue(42, LoginDeviceEnum.PC);
                tx.executeWithoutResult(status -> {
                    spring.publishEvent(new EmployeeChanged(7L, true));
                    status.setRollbackOnly();
                });
                assertEquals(7, sessions.authenticate(first));
                assertEquals(7, sessions.authenticate(second));
                tx.executeWithoutResult(status -> {
                    spring.publishEvent(new EmployeeChanged(7L, true));
                    assertEquals(7, sessions.authenticate(first));
                });
                assertThrows(BadCredentialsException.class, () -> sessions.authenticate(first));
                assertThrows(BadCredentialsException.class, () -> sessions.authenticate(second));
                assertEquals(42, sessions.authenticate(unrelated));
            }
        }
    }
}
