package org.openats.modules.application.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.mapper.PortalMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class PortalAvailability implements WebMvcConfigurer, HandlerInterceptor, ApplicationRunner {
    private static final Set<String> ALWAYS = Set.of("/portal/account/site","/portal/logout","/portal/account/logout");
    private static final Set<String> DRAFT = Set.of("/portal/intake","/portal/save","/portal/submit","/portal/upload");
    @Value("${openats.portal.enabled:true}") private boolean enabled = true;
    @Value("${openats.portal.mail-enabled:true}") private boolean mailEnabled = true;
    private final PortalMapper mapper;
    private final org.openats.modules.application.mapper.ContactReviewMapper reviews;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/portal/**");
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        reviews.expire();
        if (!enabled || !mailEnabled) {
            mapper.clearProofs(!enabled);
            mapper.clearAccountProofs(!enabled);
            mapper.stopInvitations();
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler) throws IOException {
        String path=String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        String session=request.getHeader("X-Portal-Session");
        if (enabled || ALWAYS.contains(path) || path.startsWith("/portal/guest/")
                || DRAFT.contains(path) && session!=null && session.startsWith("g.")) return true;
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control","no-store");
        new ObjectMapper().writeValue(response.getOutputStream(),ApiResponse.userErrorParam("自助已停用，请联系招聘人员"));
        return false;
    }
}
