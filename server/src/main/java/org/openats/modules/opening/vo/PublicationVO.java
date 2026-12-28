package org.openats.modules.opening.vo;

import java.time.Instant;
import lombok.Data;

@Data
public class PublicationVO {
    private Long publicationId;
    private String companyName;
    private Integer revisionNo;
    private Instant startsAt;
    private Instant endsAt;
    private String content;
}
