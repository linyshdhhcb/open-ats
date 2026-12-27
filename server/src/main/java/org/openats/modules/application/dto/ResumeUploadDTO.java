package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResumeUploadDTO extends ApplicationInput {
    @NotNull @Positive private Long openingId;
    @NotBlank @Size(max=180) private String name;
    @NotBlank @Size(max=13981016) private String pdf;
}
