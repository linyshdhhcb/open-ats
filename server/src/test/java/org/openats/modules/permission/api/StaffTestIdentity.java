package org.openats.modules.permission.api;

import java.util.Arrays;
import org.openats.infrastructure.security.authorization.StaffAuthority;
import org.openats.infrastructure.security.authorization.StaffPrincipal;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** Synthetic employee for service tests that exercise the real permission checker. */
public final class StaffTestIdentity {
    private StaffTestIdentity() {}

    public static StaffPrincipal login(long id, boolean administrator, String avatar, String... actions) {
        var staff = new StaffPrincipal(id, "Example", avatar, administrator, "192.0.2.1", "fixture");
        var grants = Arrays.stream(actions)
                .map(code -> new StaffAuthority(StaffAuthority.Kind.PERMISSION, code)).toList();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(staff, null, grants));
        SecurityContextHolder.setContext(context);
        return staff;
    }

    public static void clear() {
        SecurityContextHolder.clearContext();
    }
}
