package org.openats.modules.application.api;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public interface Joining {
    record Plan(Long offerId,Long version,
                @com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) LocalDate plannedDate,
                @com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) LocalDate requestedDate,
                boolean planConfirmed,int materialRevision,boolean materialVerified) {}
    record Command(@NotNull @Positive Long offerId,@NotNull @Positive Long version,
                   @NotBlank @Pattern(regexp="CONFIRM|DELAY|ABANDON|UPLOAD|APPROVE|DECLINE|VERIFY|DOWNLOAD|PLAN") String operation,
                   @NotBlank @Size(max=200) String reason,LocalDate date,@Positive Integer revision,
                   @Size(max=13981016) String pdf) {}
    Plan plan(Long application);
    boolean apply(Long company,Long application,Long access,Command command);
}
