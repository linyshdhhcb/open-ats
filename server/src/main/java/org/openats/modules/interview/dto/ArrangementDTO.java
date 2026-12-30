package org.openats.modules.interview.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ArrangementDTO extends InterviewInput {
    @NotNull @Positive private Long participationId;
    @NotNull @Positive private Long expectedVersion;
    @NotNull private Action action;
    @Size(max=80) private String zoneId;
    @Size(max=19) private String startLocal;
    @Pattern(regexp="[+-][0-9]{2}:[0-9]{2}") private String startOffset;

    public enum Action { RESCHEDULE, CANCEL }
}
