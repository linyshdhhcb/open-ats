package org.openats.modules.candidate.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResumeEntity {
    private Long candidateId;
    private Long resumeId;
    private Integer resumeVersion;
    private String name;
    private String phone;
    private String email;
    private String resumeText;
    private String bodyFormat;
    private Boolean attached;
}
