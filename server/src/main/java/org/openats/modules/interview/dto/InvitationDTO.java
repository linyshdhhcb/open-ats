package org.openats.modules.interview.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public interface InvitationDTO {
    @JsonAnySetter
    default void rejectUnknown(String field, Object value) {
        throw new IllegalArgumentException("不支持的邀约请求字段");
    }

    record Preview(@NotNull @Positive Long companyId,
                   @NotEmpty @Size(max=100) List<@NotNull @Positive Long> interviewIds) implements InvitationDTO {}

    record Selection(@NotNull @Positive Long interviewId,
                     @Pattern(regexp="[a-f0-9]{64}") String snapshot) implements InvitationDTO {}

    record Submit(@NotNull @Positive Long companyId, @NotBlank @Size(max=64) String requestId,
                  @NotBlank @Size(max=24) String templateVersion,
                  @NotEmpty @Size(max=100) List<@Valid @NotNull Selection> items) implements InvitationDTO {}

    record Detail(@NotNull @Positive Long companyId, @NotNull @Positive Long batchId) implements InvitationDTO {}

    record Query(@NotNull @Positive Long companyId, @NotNull @Min(1) @Max(1000000) Integer pageNum,
                 @NotNull @Min(1) @Max(100) Integer pageSize) implements InvitationDTO {}

    record Retry(@NotNull @Positive Long companyId, @NotNull @Positive Long batchId,
                 @NotNull @Positive Long itemId, @NotNull @Positive Integer attempt) implements InvitationDTO {}

    record Bounce(@NotNull @Positive Long companyId, @NotNull @Positive Long batchId,
                  @NotNull @Positive Long itemId, @NotNull @Positive Integer attempt,
                  @NotNull @jakarta.validation.constraints.Pattern(regexp="ADDRESS|MAILBOX|POLICY|OTHER") String reason)
            implements InvitationDTO {}
}
