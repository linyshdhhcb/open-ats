package org.openats.modules.workbench.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record WorkReminderDTO(@NotNull @Positive Long companyId, @NotNull @Positive Long ownerId,
        @NotBlank @Pattern(regexp="[A-Z]+-[0-9]{1,19}") String itemKey,
        @NotBlank @Pattern(regexp="(?i)[a-f0-9]{32}|[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}") String requestId) {
    public UUID request() {
        if (requestId.length()!=32) return UUID.fromString(requestId);
        return UUID.fromString(requestId.substring(0,8)+"-"+requestId.substring(8,12)+"-"+requestId.substring(12,16)
                +"-"+requestId.substring(16,20)+"-"+requestId.substring(20));
    }
}
