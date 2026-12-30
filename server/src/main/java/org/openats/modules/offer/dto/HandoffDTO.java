package org.openats.modules.offer.dto;

import jakarta.validation.constraints.*;

public record HandoffDTO(@Positive @NotNull Long companyId,
        @NotBlank @Pattern(regexp="MANUAL|RECEIVED|EXPORT|PREVIEW|IMPORT") String operation,
        @Positive Long offerId,@Positive Long version,
        @Size(max=200) String evidence,@Size(max=20000) String csv,
        @Size(max=64) String token,@Positive Integer line) {}
