package org.openats.modules.application.mapper;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.*;
import org.openats.modules.application.entity.PrivacyEntity;
import org.openats.modules.application.dto.PrivacyDTO;

@Mapper
public interface PrivacyMapper {
    record Target(Long id, Long department, boolean confidential, String state, Long opening) {}
    record Handler(Long assignment, Long employee) {}
    record Event(Long actor, String operation, String result,
                 @com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) Instant time) {}
    record Receipt(Long id, Long version, String status, String digest) {}

    List<Target> targets(Long company, Long department, String target, Long id);
    List<Handler> handlers(Long company);
    PrivacyEntity find(Long company, Long id, boolean lock);
    List<PrivacyEntity> requests(Long company, Long id);
    int create(PrivacyEntity row);
    int update(PrivacyEntity row);
    List<Event> history(Long company, Long id);
    Receipt prior(Long company, Long actor, String operation, String key);
    void event(PrivacyEntity row, Long actor, Long assignment, String operation, String result,
               String objectType, String objectId, String basis, String key, String digest);
    @Select("""
        SELECT access_id FROM t_portal_access WHERE company_id=#{companyId}
          AND (application_id=#{applicationId} OR access_id=#{accessId}) FOR UPDATE
        """)
    Long lockAccess(PrivacyEntity row);
    @Select("SELECT application_id FROM t_application WHERE company_id=#{company} AND application_id=#{id} FOR UPDATE")
    Long lockApplication(Long company, Long id);
    @Select("SELECT candidate_id FROM t_candidate WHERE company_id=#{company} AND candidate_id=#{id} FOR UPDATE")
    Long lockCandidate(Long company, Long id);
    int correct(PrivacyEntity row, PrivacyDTO.Execution input, Long actor, Long assignment, String asset);
}
