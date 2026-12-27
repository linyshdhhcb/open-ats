package org.openats.modules.audit.operation.aspect;

import com.alibaba.fastjson.JSON;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.openats.common.model.CurrentStaff;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.IpAddressUtils;
import org.openats.modules.audit.operation.config.OperateLogConfig;
import org.openats.modules.audit.operation.entity.OperateLogEntity;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 操作日志记录处理,对所有OperateLog注解的Controller进行操作日志监控
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Aspect
@org.springframework.core.annotation.Order(0) // Observe method-security denials as well as controller results.
public final class OperateLogAspect {

    private static final String POINT_CUT = "@within(org.openats.modules.audit.operation.annotation.OperateLog)"
            + " || @annotation(org.openats.modules.audit.operation.annotation.OperateLog)"
            + " || @within(org.openats.modules.audit.api.AuditedAction)";

    private final CurrentStaff identity;
    private final Consumer<OperateLogEntity> writer;
    private final ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();

    public OperateLogAspect(CurrentStaff identity, OperateLogConfig config) {
        this.identity = identity;
        this.writer = config.saveFunction();
        taskExecutor.setCorePoolSize(config.corePoolSize());
        taskExecutor.setMaxPoolSize(Math.multiplyExact(config.corePoolSize(), 2));
        taskExecutor.setQueueCapacity(config.queueCapacity());
        taskExecutor.setThreadNamePrefix("openats-audit-");
        taskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        taskExecutor.setWaitForTasksToCompleteOnShutdown(true);
        taskExecutor.setAwaitTerminationSeconds(5);
        taskExecutor.initialize();
    }

    @PreDestroy
    private void shutdownExecutor() {
        taskExecutor.shutdown();
    }

    @AfterReturning(pointcut = POINT_CUT, returning = "response")
    public void doAfterReturning(JoinPoint joinPoint, Object response) {
        handleLog(joinPoint, null, response);
    }

    @AfterThrowing(pointcut = POINT_CUT, throwing = "failure")
    public void doAfterThrowing(JoinPoint joinPoint, Exception failure) {
        handleLog(joinPoint, failure, null);
    }

    private void handleLog(JoinPoint joinPoint, Exception failure, Object response) {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        capture(method, joinPoint.getTarget().getClass(), joinPoint.getArgs(), failure, response);
    }

    public void bindingFailure(Method method, Exception failure) {
        capture(method, method.getDeclaringClass(), new Object[0], failure, null);
    }

    private void capture(Method method, Class<?> target, Object[] args, Exception failure, Object response) {
        try {
            RequestUser actor = identity.currentStaff();
            if (actor == null || !(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
                return;
            }
            var entry = createEntry(method, target, actor, attributes.getRequest(), failure, response);
            if (method.getDeclaringClass().isAnnotationPresent(org.openats.modules.audit.api.AuditedAction.class)) {
                AuditReferences.attach(entry, attributes, args, response);
            }
            // The task retains only the writer and record, never the join point or request context.
            Consumer<OperateLogEntity> save = writer;
            taskExecutor.execute(() -> write(save, entry));
        } catch (Exception error) {
            log.error("生成操作日志失败，异常类型 {}", error.getClass().getSimpleName());
        }
    }

    private static OperateLogEntity createEntry(Method method, Class<?> target, RequestUser actor, HttpServletRequest request,
                                                 Exception failure, Object response) {
        var entry = OperateLogEntity.builder()
                .operateUserId(actor.getUserId())
                .operateUserType(actor.getUserType().getValue())
                .operateUserName(actor.getUserName())
                .url(request.getRequestURI())
                .method(target.getName() + "." + method.getName())
                .ip(actor.getIp())
                .ipRegion(IpAddressUtils.getRegion(actor.getIp()))
                .userAgent(actor.getUserAgent())
                .failReason(failure == null ? null : failure.getClass().getSimpleName())
                .successFlag(failure == null)
                .build();

        Operation operation = method.getAnnotation(Operation.class);
        if (operation != null) entry.setContent(operation.summary());
        Tag tag = AnnotationUtils.findAnnotation(method.getDeclaringClass(), Tag.class);
        if (tag != null) entry.setModule(tag.name());
        if (response instanceof ApiResponse<?> result) {
            entry.setSuccessFlag(Boolean.TRUE.equals(result.getOk()));
            entry.setResponse(JSON.toJSONString(Collections.singletonMap("code", result.getCode())));
        }
        return entry;
    }

    private static void write(Consumer<OperateLogEntity> save, OperateLogEntity entry) {
        try {
            save.accept(entry);
        } catch (Exception error) {
            // Keep writer failures out of the business response, including under CallerRunsPolicy.
            log.error("保存操作日志失败，异常类型 {}", error.getClass().getSimpleName());
        }
    }
}
