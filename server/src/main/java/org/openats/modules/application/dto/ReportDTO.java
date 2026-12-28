package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record ReportDTO(@NotNull @Positive Long company, @Positive Long department,
                        @NotEmpty @Size(max=500) List<@NotNull @Positive Long> openings,
                        @NotNull LocalDate start, @NotNull LocalDate end) {}
