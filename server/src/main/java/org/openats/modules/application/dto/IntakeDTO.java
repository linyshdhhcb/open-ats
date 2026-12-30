package org.openats.modules.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public final class IntakeDTO {
    private IntakeDTO() {}

    public record Answers(@Size(max=80) String name, @Size(max=32) @Pattern(regexp="[0-9+() -]*") String phone,
            @Size(max=2000) String EDUCATION, @Size(max=4000) String EXPERIENCE,
            @Size(max=500) @Pattern(regexp="https?://[^\\s/]+.*|") String PORTFOLIO,
            @Size(max=10000) String resumeText, @Pattern(regexp="[0-9a-f-]{36}") String assetId) {
        public String field(String id) {
            return switch (id) {
                case "EDUCATION" -> EDUCATION;
                case "EXPERIENCE" -> EXPERIENCE;
                case "PORTFOLIO" -> PORTFOLIO;
                default -> null;
            };
        }
    }
    public record Save(@NotNull @Positive Long publicationId, @NotNull @PositiveOrZero Long revision,
                       boolean confirmVersion, boolean intentConfirmed, @NotNull @Valid Answers answers,
                       @Positive Long formRevisionId, @Positive Integer noticeVersion,
                       com.fasterxml.jackson.databind.JsonNode formAnswers,
                       @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String requestId) {}
    public record Supplement(@NotNull java.util.UUID requestId, @Size(max=10000) String resumeText,
                             @Pattern(regexp="[0-9a-f-]{36}") String assetId) {}
    public record File(@NotBlank @Size(max=180) String name, @NotBlank @Size(max=13981016) String pdf) {}
    public record Decision(@NotNull @Positive Long openingId, @NotNull @Positive Long accessId, @NotNull Boolean accept) {}
}
