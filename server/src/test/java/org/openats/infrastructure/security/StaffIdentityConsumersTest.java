package org.openats.infrastructure.security;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadPoolExecutor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.IpAddressUtils;
import org.openats.infrastructure.config.RepeatSubmitConfig;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.infrastructure.security.duplicate.ticket.AbstractRepeatSubmitTicket;
import org.openats.modules.audit.operation.annotation.OperateLog;
import org.openats.modules.audit.operation.aspect.OperateLogAspect;
import org.openats.modules.audit.operation.config.OperateLogAspectConfig;
import org.openats.modules.audit.operation.config.OperateLogConfig;
import org.openats.modules.audit.operation.entity.OperateLogEntity;
import org.openats.modules.audit.operation.mapper.OperateLogMapper;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.permission.menu.controller.MenuController;
import org.openats.modules.permission.menu.dto.MenuCreateDTO;
import org.openats.modules.permission.menu.dto.MenuUpdateDTO;
import org.openats.modules.permission.menu.service.MenuService;
import org.openats.modules.permission.scope.enums.DataScopeTypeEnum;
import org.openats.modules.permission.scope.enums.DataScopeViewTypeEnum;
import org.openats.modules.permission.scope.model.DataScopeSqlConfig;
import org.openats.modules.permission.scope.service.DataScopeSqlConfigService;
import org.openats.modules.permission.scope.service.DataScopeViewService;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.ReflectionTestUtils.getField;
import static org.springframework.test.util.ReflectionTestUtils.setField;

class StaffIdentityConsumersTest {
    private final PermissionChecker identity = new PermissionChecker();

    @AfterEach
    void clear() {
        StaffTestIdentity.clear();
    }

    @Test
    void menuWritesUseTheCurrentActorInsteadOfSubmittedIds() {
        var service = mock(MenuService.class);
        var controller = new MenuController();
        setField(controller, "menuService", service);
        setField(controller, "identity", identity);
        var create = new MenuCreateDTO();
        create.setCreateUserId(999L);
        var update = new MenuUpdateDTO();
        update.setUpdateUserId(999L);

        StaffTestIdentity.login(31, false, null, "system:menu:add");
        controller.addMenu(create);
        StaffTestIdentity.login(32, true, null);
        controller.updateMenu(update);
        controller.batchDeleteMenu(List.of(7L));

        verify(service).addMenu(argThat(form -> Long.valueOf(31).equals(form.getCreateUserId())));
        verify(service).updateMenu(argThat(form -> Long.valueOf(32).equals(form.getUpdateUserId())));
        verify(service).batchDeleteMenu(List.of(7L), 32L);
    }

    @Test
    void duplicateSubmissionTicketsAreScopedToBothActorAndPath() {
        var config = new RepeatSubmitConfig();
        setField(config, "identity", identity);
        var tickets = assertInstanceOf(AbstractRepeatSubmitTicket.class,
                getField(config.repeatSubmitAspect(), "repeatSubmitTicket"));
        var request = new MockHttpServletRequest();
        request.setServletPath("/support/tableColumn/update");
        StaffTestIdentity.login(31, false, null);
        assertEquals("/support/tableColumn/update_31", tickets.generateTicket(request));
        StaffTestIdentity.login(32, false, null);
        assertEquals("/support/tableColumn/update_32", tickets.generateTicket(request));
        request.setServletPath("/support/tableColumn/delete/7");
        assertEquals("/support/tableColumn/delete/7_32", tickets.generateTicket(request));
        StaffTestIdentity.clear();
        assertEquals("", tickets.generateTicket(request));
    }

    @Test
    void personalScopeReadsTheCurrentEmployeeAndStopsAfterCleanup() {
        var scopes = mock(DataScopeViewService.class);
        var service = new DataScopeSqlConfigService();
        setField(service, "identity", identity);
        setField(service, "dataScopeViewService", scopes);
        var config = new DataScopeSqlConfig();
        config.setDataScopeType(DataScopeTypeEnum.NOTICE);
        when(scopes.getEmployeeDataScopeViewType(DataScopeTypeEnum.NOTICE, 31L)).thenReturn(DataScopeViewTypeEnum.ME);
        StaffTestIdentity.login(31, false, null);
        assertEquals("create_user_id = 31", service.getJoinSql(Map.of(), config));
        StaffTestIdentity.clear();
        assertEquals("", service.getJoinSql(Map.of(), config));
        verify(scopes).getEmployeeDataScopeViewType(DataScopeTypeEnum.NOTICE, 31L);
        verifyNoMoreInteractions(scopes);
    }

    private record SavedLog(OperateLogEntity log, Thread thread, Authentication auth) {}

    @OperateLog
    @Test
    void delayedAuditWritesKeepEachOriginalActorWithoutTransferringAuthentication(TestInfo info) throws Exception {
        var saved = new ArrayList<SavedLog>();
        var config = OperateLogConfig.builder().corePoolSize(1).queueCapacity(8)
                .saveFunction(row -> saved.add(new SavedLog(row, Thread.currentThread(),
                        SecurityContextHolder.getContext().getAuthentication())))
                .build();
        var aspect = new OperateLogAspect(identity, config);
        var pool = assertInstanceOf(ThreadPoolTaskExecutor.class, getField(aspect, "taskExecutor"));
        var context = new AnnotationConfigApplicationContext();
        var release = new CompletableFuture<Void>();
        var previous = RequestContextHolder.getRequestAttributes();
        var attributes = new ServletRequestAttributes(new MockHttpServletRequest("POST", "/fixture"));
        try (var regions = mockStatic(IpAddressUtils.class)) {
            context.registerBean(OperateLogAspect.class, () -> aspect);
            context.refresh();
            var executor = pool.getThreadPoolExecutor();
            assertEquals(8, executor.getQueue().remainingCapacity());
            assertInstanceOf(ThreadPoolExecutor.CallerRunsPolicy.class, executor.getRejectedExecutionHandler());
            var point = mock(JoinPoint.class);
            var signature = mock(MethodSignature.class);
            when(point.getTarget()).thenReturn(this);
            when(point.getSignature()).thenReturn(signature);
            var method = info.getTestMethod().orElseThrow();
            when(signature.getMethod()).thenReturn(method);
            RequestContextHolder.setRequestAttributes(attributes);
            // Keep both writes queued until the request thread has discarded its identity.
            StaffTestIdentity.login(31, false, null);
            pool.execute(release::join);
            aspect.doAfterReturning(point, ApiResponse.ok("fixture"));
            StaffTestIdentity.login(32, true, null);
            aspect.doAfterThrowing(point, new IllegalStateException("fixture"));
            StaffTestIdentity.clear();
            aspect.doAfterReturning(point, ApiResponse.ok());
            RequestContextHolder.resetRequestAttributes();
            release.complete(null);
            pool.submit(() -> {}).get(5, TimeUnit.SECONDS);

            assertEquals(2, saved.size());
            for (var entry : saved) {
                assertNotSame(Thread.currentThread(), entry.thread());
                assertNull(entry.auth());
                assertEquals("/fixture", entry.log().getUrl());
            }
            var success = saved.get(0).log();
            assertEquals(31L, success.getOperateUserId());
            assertTrue(success.getSuccessFlag());
            assertEquals("{\"code\":0}", success.getResponse());
            var failure = saved.get(1).log();
            assertEquals(32L, failure.getOperateUserId());
            assertFalse(failure.getSuccessFlag());
            assertEquals("IllegalStateException", failure.getFailReason());
        } finally {
            release.complete(null);
            RequestContextHolder.setRequestAttributes(previous);
            attributes.requestCompleted();
            context.close();
        }
        assertTrue(pool.getThreadPoolExecutor().isShutdown());
    }

    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class AuditProxies {}

    static class ExampleOperation {
        @OperateLog
        public ApiResponse<String> save(String value) {
            return ApiResponse.ok(value);
        }

        public void ignored() {}
    }

    @Test
    void productionAuditWiringUsesBoundedQueueAndRunsOverflowOnCaller() throws Exception {
        var mapper = mock(OperateLogMapper.class);
        var saved = new ArrayList<SavedLog>();
        when(mapper.insert(any(OperateLogEntity.class))).thenAnswer(invocation -> {
            saved.add(new SavedLog(invocation.getArgument(0), Thread.currentThread(),
                    SecurityContextHolder.getContext().getAuthentication()));
            return 1;
        });
        var previous = RequestContextHolder.getRequestAttributes();
        var attributes = new ServletRequestAttributes(new MockHttpServletRequest("POST", "/fixture"));
        var release = new CompletableFuture<Void>();
        ThreadPoolExecutor executor;
        try (var context = new AnnotationConfigApplicationContext(); var regions = mockStatic(IpAddressUtils.class)) {
            context.registerBean(PermissionChecker.class, () -> identity);
            context.registerBean(OperateLogMapper.class, () -> mapper);
            context.register(AuditProxies.class, OperateLogAspectConfig.class, ExampleOperation.class);
            context.refresh();
            var service = context.getBean(ExampleOperation.class);
            var aspect = context.getBean(OperateLogAspect.class);
            var pool = assertInstanceOf(ThreadPoolTaskExecutor.class, getField(aspect, "taskExecutor"));
            executor = pool.getThreadPoolExecutor();
            assertEquals(1, executor.getCorePoolSize());
            assertEquals(2, executor.getMaximumPoolSize());
            assertEquals(10_000, executor.getQueue().remainingCapacity());
            assertInstanceOf(ThreadPoolExecutor.CallerRunsPolicy.class, executor.getRejectedExecutionHandler());

            try {
                RequestContextHolder.setRequestAttributes(attributes);
                StaffTestIdentity.login(31, false, null);
                service.ignored();
                service.save("queued");
                pool.submit(() -> {}).get(5, TimeUnit.SECONDS);
                assertEquals(1, saved.size());
                assertNull(saved.get(0).auth());
                assertTrue(saved.get(0).thread().getName().startsWith("openats-audit-"));
                assertEquals(31L, saved.get(0).log().getOperateUserId());

                // Occupy both workers and fill the bounded queue without generating 10,000 log records.
                pool.execute(release::join);
                for (int i = 0; i < 10_000; i++) pool.execute(() -> {});
                pool.execute(release::join);
                assertEquals(0, executor.getQueue().remainingCapacity());
                StaffTestIdentity.login(32, true, null);
                var authentication = SecurityContextHolder.getContext().getAuthentication();
                assertTrue(service.save("private-input").getOk());
                assertEquals(2, saved.size());
                var overflow = saved.get(1);
                assertSame(Thread.currentThread(), overflow.thread());
                assertSame(authentication, SecurityContextHolder.getContext().getAuthentication());
                assertEquals(32L, overflow.log().getOperateUserId());
                assertNull(overflow.log().getParam());
                assertEquals("{\"code\":0}", overflow.log().getResponse());
            } finally {
                release.complete(null);
                RequestContextHolder.setRequestAttributes(previous);
                attributes.requestCompleted();
            }
        }
        assertTrue(executor.isTerminated());
        assertEquals(2, saved.size());
    }
}
