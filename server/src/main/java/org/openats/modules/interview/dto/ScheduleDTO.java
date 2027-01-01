package org.openats.modules.interview.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleDTO extends InterviewInput {
    @Size(max=8) private java.util.List<@NotBlank @Size(max=19) String> alternatives;
    private boolean peerSharing;
    @Positive private Integer roundNo;
    @Size(max=16) private java.util.List<@NotNull @Positive Long> additionalScorers;
    @Size(max=16) private java.util.List<@NotNull @Positive Long> observers;
    @NotNull @Positive private Long applicationId;
    @NotNull @Positive private Long visitId;
    @NotNull @Positive private Integer flowVersion;
    @NotNull @Positive private Long expectedVersion;
    @NotNull @Positive private Long interviewerEmployeeId;
    @NotBlank @Size(max = 19) private String startLocal;
    @NotBlank @Size(max = 19) private String endLocal;
    @NotBlank @Size(max = 80) private String zoneId;
    @Pattern(regexp = "[+-][0-9]{2}:[0-9]{2}") private String startOffset;
    @Pattern(regexp = "[+-][0-9]{2}:[0-9]{2}") private String endOffset;
    @NotBlank @Size(max = 120) private String location;
    @NotBlank @Size(max = 64) private String requestId;
}
