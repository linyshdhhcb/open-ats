package org.openats.modules.application.mapper;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.*;
import org.openats.modules.application.dto.PrivacyDTO.Policy;
import org.openats.modules.application.entity.PrivacyEntity;

@Mapper
public interface PrivacyDataMapper {
    record Rule(Long id, String purpose, String outcome, String anchor, Integer revision, Integer days,
                Integer recoveryDays, boolean enabled) {}
    record Period(Long rule, Instant expires, Integer recovery, boolean enabled) {}
    record Existing(Long id, String digest) {}
    record Due(Long application, Long department, boolean confidential, Long rule, String purpose,
               @com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) Instant expires) {}

    List<Due> due(Long company, Instant now);
    @Update("""
        UPDATE t_candidate SET privacy_state=#{state},
            name=CASE WHEN #{state}='ERASED' THEN NULL ELSE name END,
            phone=CASE WHEN #{state}='ERASED' THEN NULL ELSE phone END,
            email=CASE WHEN #{state}='ERASED' THEN NULL ELSE email END
        WHERE company_id=#{row.companyId} AND candidate_id=#{row.candidateId} AND privacy_state!='ERASED'
        """)
    int master(PrivacyEntity row, String state);
    @Select("""
        SELECT EXISTS(SELECT FROM t_application WHERE company_id=#{companyId} AND candidate_id=#{candidateId}
                     AND (terminal_at IS NULL OR stage='ARRIVED'))
        """)
    boolean activeProfile(PrivacyEntity row);
    void erasePurpose(PrivacyEntity row);
    boolean otherRetention(PrivacyEntity row);
    @Select("""
        SELECT EXISTS(SELECT FROM t_privacy_request r WHERE r.company_id=#{companyId} AND r.request_id!=#{requestId}
            AND r.status NOT IN ('DONE','DENIED') AND r.purpose=#{purpose}
            AND (r.application_id=#{applicationId} OR r.candidate_id=#{candidateId} OR r.access_id=#{accessId})
            AND r.request_type IN ('ERASE','RESTRICT'))
        """)
    boolean competingRestriction(PrivacyEntity row);

    @Select("""
        SELECT rule_id,purpose,outcome,anchor,revision,days,recovery_days,enabled FROM t_retention_rule
        WHERE company_id=#{company} ORDER BY purpose,outcome,revision DESC
        """)
    List<Rule> rules(Long company);
    @Select("SELECT min(department_id) FROM t_recruiting_department WHERE company_id=#{company}")
    Long department(Long company);
    @Select("""
        SELECT rule_id,command_digest FROM t_retention_rule
        WHERE company_id=#{company} AND actor_id=#{actor} AND command_id=#{key}
        """)
    Existing prior(Long company, Long actor, String key);
    @Update("""
        UPDATE t_retention_rule SET enabled=false
        WHERE company_id=#{companyId} AND purpose=#{purpose} AND outcome=#{outcome} AND enabled
        """)
    int disable(Policy input);
    Long publish(Policy input, Long actor, Long assignment, String digest);
    Period period(PrivacyEntity row);
    @Select("""
        SELECT coalesce(max(event_id),0) FROM t_portal_event
        WHERE company_id=#{companyId} AND application_id=#{applicationId} AND purpose=#{purpose}
        """)
    long latest(PrivacyEntity row);
    @Insert("""
        INSERT INTO t_portal_event(company_id,application_id,assignment_id,source,action,purpose,notice_version,basis_ref)
        VALUES(#{row.companyId},#{row.applicationId},#{assignment},'OFFLINE',#{action},#{purpose},#{notice},#{basis})
        """)
    int choice(PrivacyEntity row, Long assignment, String action, String purpose, String notice, String basis);
    @Select("""
        SELECT purpose FROM (SELECT DISTINCT ON (purpose) purpose,action FROM t_portal_event
             WHERE company_id=#{companyId} AND application_id=#{applicationId} AND purpose IS NOT NULL
             ORDER BY purpose,event_id DESC) decisions WHERE action='GRANT'
        """)
    List<String> activePurposes(PrivacyEntity row);
    @Select("""
        SELECT EXISTS(SELECT FROM t_interview_invite_item WHERE application_id=#{id} AND status IN ('SENDING','UNKNOWN'))
        """)
    boolean unknown(Long id);
    @Select("SELECT candidate_id FROM t_application WHERE application_id=#{id}")
    Long candidate(Long id);
    String personalCopy(PrivacyEntity row);
    boolean blocked(PrivacyEntity row);
    boolean deliveredExternally(PrivacyEntity row);
    boolean restorable(PrivacyEntity row);
    void restrict(PrivacyEntity row, String state, String reference);
    void invalidateCopies(PrivacyEntity row);
    List<Long> resumes(PrivacyEntity row);
    @Select(value="SELECT openats_erase_resume(#{company},#{resume})", affectData=true)
    @Options(flushCache=Options.FlushCachePolicy.TRUE,useCache=false)
    String eraseResume(Long company, Long resume);
    List<Long> documents(PrivacyEntity row);
    @Update("UPDATE t_onboarding_event SET document=NULL,reason='ERASED' WHERE event_id=#{id} AND document IS NOT NULL")
    int eraseDocument(Long id);
    void detachIntake(PrivacyEntity row);
    void eraseDetails(PrivacyEntity row);
    @Select("""
        SELECT * FROM t_privacy_request WHERE status='READY' AND available_until<=clock_timestamp()
        ORDER BY available_until LIMIT 50 FOR UPDATE SKIP LOCKED
        """)
    List<PrivacyEntity> expired();
    @Update("""
        UPDATE t_privacy_request SET status='RECHECK',version=version+1,recheck_at=clock_timestamp(),
            copy_digest=NULL,recipient_ref=NULL,available_until=NULL WHERE request_id=#{id} AND status='READY'
        """)
    int expire(Long id);
}
