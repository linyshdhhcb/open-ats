package org.openats.modules.application.entity;

import java.time.Instant;
import lombok.Data;

@Data
public class IntakeEntity {
    private Long accessId;
    private Long companyId;
    private Long openingId;
    private Long publicationId;
    private Long revision;
    private String answers;
    private Long originalFormRevisionId;
    private Long formRevisionId;
    private Integer noticeVersion;
    private String formAnswers;
    private String priorFormAnswers;
    private String formRequests;
    private String assetId;
    private Instant submittedAt;
    private String digest;
    private String status;
    private String email;
}
