package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.openats.modules.application.entity.IntakeEntity;

@Mapper
public interface IntakeMapper {
    record Subject(Long applicationId, Long openingId, Long candidateId, Long resumeId) {}
    Subject activeSubject(Long company, Long application);
    String supplementDigest(Long application, String requestId);
    void rememberSupplement(Long company, Long application, Long candidate, Long resume, String requestId, String digest);
    IntakeEntity find(Long access);
    record Publication(Long publicationId, Long formRevisionId) {}
    Publication publication(Long company, Long publication, boolean lock);
    int save(IntakeEntity row);
    int renew(IntakeEntity row);
    int convert(Long access, Long application);
    List<IntakeEntity> pending(Long company, Long opening);
    IntakeEntity lockPending(Long company, Long opening, Long access);
    int decide(Long access, Long actor, String status);
    boolean unlinked(Long company, Long opening, List<Long> ids);
    boolean existing(Long company, Long opening, String email);
    String snapshot(Long company, Long application);
}
