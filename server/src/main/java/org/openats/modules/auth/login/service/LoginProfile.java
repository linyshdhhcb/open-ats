package org.openats.modules.auth.login.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.openats.modules.organization.api.EmployeeProfile;
import org.openats.modules.permission.api.MenuItem;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/** Only the profile endpoint needs navigation. No profile or menu state enters the session. */
public record LoginProfile(StaffPrincipal principal, EmployeeProfile account, List<MenuItem> menus) {
    public static final String PATH = "/login/getLoginInfo";
    private static final String ATTRIBUTE = LoginProfile.class.getName();
    private static final RequestMatcher ROUTE = PathPatternRequestMatcher.withDefaults().matcher(PATH);

    static boolean matches(HttpServletRequest request) {
        // MVC also routes HEAD to a GET handler. This only selects the projection, never the access rule.
        return ("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod())) && ROUTE.matches(request);
    }

    void attach(HttpServletRequest request) {
        request.setAttribute(ATTRIBUTE, this);
    }

    public static LoginProfile take(HttpServletRequest request) {
        Object value = request.getAttribute(ATTRIBUTE);
        request.removeAttribute(ATTRIBUTE);
        return value instanceof LoginProfile profile ? profile : null;
    }
}
