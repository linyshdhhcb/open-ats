package org.openats.infrastructure.security;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.servlet.Filter;
import java.util.List;
import org.aopalliance.intercept.MethodInterceptor;
import org.openats.OpenAtsApplication;
import org.openats.infrastructure.handler.GlobalExceptionHandler;
import org.openats.modules.auth.config.StaffAuthenticationConfiguration;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ImportSelector;
import org.springframework.context.annotation.Role;
import org.springframework.core.MethodParameter;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

/** Real application handlers and security, without a database, parameter binding or business execution. */
@EnableWebMvc
@Import({StaffAuthenticationConfiguration.class, GlobalExceptionHandler.class, AuthorizationMvc.ApplicationControllers.class})
class AuthorizationMvc {
    static final String REACHED = AuthorizationMvc.class.getName() + ".reached";

    // Discover application controllers independently of the matrix. Exclude test-only fixtures.
    static class ApplicationControllers implements ImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata metadata) {
            return new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPackages(OpenAtsApplication.COMPONENT_SCAN).stream()
                    .filter(type -> type.isAnnotatedWith(Controller.class) || type.isMetaAnnotatedWith(Controller.class))
                    .map(type -> type.getName()).toArray(String[]::new);
        }
    }

    // Last advisor, after both method security checks. Never proceed to a business implementation.
    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor controllerBoundary() {
        return new DefaultPointcutAdvisor(new AnnotationMatchingPointcut(Controller.class, true),
                (MethodInterceptor) invocation -> {
                    var request = RequestContextHolder.currentRequestAttributes();
                    request.setAttribute(REACHED, invocation.getMethod(), RequestAttributes.SCOPE_REQUEST);
                    return null;
                });
    }

    static MockMvc build(WebApplicationContext context) {
        // This slice checks only identity and actions. DTO validation must not mask method authorization.
        context.getBean(RequestMappingHandlerAdapter.class).setArgumentResolvers(List.of(new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return true;
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer model,
                                          NativeWebRequest request, WebDataBinderFactory binder) {
                return null;
            }
        }));
        return MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }
}
