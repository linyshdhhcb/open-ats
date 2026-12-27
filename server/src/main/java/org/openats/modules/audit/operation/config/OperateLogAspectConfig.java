package org.openats.modules.audit.operation.config;

import org.openats.common.model.CurrentStaff;
import org.openats.modules.audit.operation.aspect.OperateLogAspect;
import org.openats.modules.audit.operation.mapper.OperateLogMapper;
import org.springframework.context.annotation.Bean;
import org.openats.modules.audit.api.AuditedAction;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.context.annotation.Configuration;

/**
 * 操作日志切面 配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Configuration(proxyBeanMethods = false)
public class OperateLogAspectConfig {

    @Bean
    public OperateLogAspect operateLogAspect(CurrentStaff identity, OperateLogMapper mapper) {
        var config = OperateLogConfig.builder()
                .corePoolSize(1)
                .queueCapacity(10_000)
                .saveFunction(mapper::insert)
                .build();
        return new OperateLogAspect(identity, config);
    }

    @Bean
    public WebMvcConfigurer auditBindingFailures(OperateLogAspect audit) {
        return new WebMvcConfigurer() {
            @Override
            public void extendHandlerExceptionResolvers(java.util.List<HandlerExceptionResolver> resolvers) {
                resolvers.add(0, (request, response, handler, failure) -> {
                    if (handler instanceof HandlerMethod method && method.getBeanType().isAnnotationPresent(AuditedAction.class)
                            && !response.containsHeader("X-Audit-Id")
                            && (failure instanceof org.springframework.http.converter.HttpMessageNotReadableException
                                || failure instanceof org.springframework.validation.BindException
                                || failure instanceof org.springframework.beans.TypeMismatchException)) {
                        audit.bindingFailure(method.getMethod(), failure);
                    }
                    return null; // Leave response handling to the existing exception resolvers.
                });
            }
        };
    }
}
