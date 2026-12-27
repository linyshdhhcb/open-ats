package org.openats.infrastructure.security.authorization;

import org.springframework.security.core.GrantedAuthority;

/** Keep role codes separate from menu actions, even if their text is identical. */
public record StaffAuthority(Kind kind, String code) implements GrantedAuthority {
    public enum Kind { PERMISSION, ROLE }

    public StaffAuthority {
        if (kind == null || code == null || code.isBlank()) {
            throw new IllegalArgumentException("Invalid staff authority");
        }
    }

    @Override
    public String getAuthority() {
        return kind.name() + "_" + code;
    }
}
