package org.openats.modules.recruiting.dto;

import jakarta.validation.constraints.*;

public record TransferDTO(@NotNull @Positive Long companyId, @NotNull @Positive Long assignmentId) {
    public record Create(@NotNull @Positive Long companyId, @NotNull @Positive Long assignmentId,
                         @NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,64}") String recipient,
                         @NotBlank @Pattern(regexp="COMPANY_WITH_ORIGINALS") String scope,
                         @NotBlank @Size(max=64) String requestId) {}
    public record Receipt(@NotNull @Positive Long companyId, @NotNull @Positive Long assignmentId,
                          @NotBlank @Size(max=64) String recipient,
                          @NotBlank @Pattern(regexp="[0-9a-f-]{36}") String packageId,
                          @NotBlank @Pattern(regexp="[0-9a-f]{64}") String digest) {}
    public record Delivery(@NotNull @Positive Long companyId, @NotNull @Positive Long assignmentId,
                           @NotBlank @Size(max=64) String recipient,
                           @NotBlank @Pattern(regexp="[0-9a-f-]{36}") String packageId) {}
}
