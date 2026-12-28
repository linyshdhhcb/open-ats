package org.openats.modules.opening.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviseJdDTO extends OpeningInput {
    @NotNull @Positive private Long openingId;
    @NotNull @Positive private Long expectedVersion;
    @Positive private Long templateId;
    @Positive private Integer templateRevisionNo;
    @NotNull @Pattern(regexp = "PLAIN|MARKDOWN") private String bodyFormat;
    @NotBlank @Size(max = 20000) private String responsibilities;
    @NotBlank @Size(max = 20000) private String requirements;
    @NotBlank @Size(max = 64) private String requestId;
}
