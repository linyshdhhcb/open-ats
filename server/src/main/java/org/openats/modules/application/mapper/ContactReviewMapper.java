package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface ContactReviewMapper {
    record Case(Long accessId, Long companyId, Long applicationId, Long departmentId, Long owner,
                Long actor, Long reviewer, String state, long version, String address, String proof,
                boolean live, String basis) {}
    String COLUMNS = """
        SELECT p.access_id,p.company_id,p.application_id,j.department_id,j.owner_assignment_id AS owner,
               p.review_actor AS actor,p.review_reviewer AS reviewer,p.review_state AS state,
               p.review_version AS version,p.review_email AS address,p.review_proof_hash AS proof,
               coalesce(p.review_until>clock_timestamp(),false) AS live,
               p.review_history->-1->>'basis' AS basis
        FROM t_portal_access p JOIN t_application a USING(company_id,application_id)
        JOIN t_opening j USING(company_id,opening_id)
        WHERE p.privacy_state='ACTIVE' AND a.privacy_state='ACTIVE' AND NOT j.confidential
          AND a.terminal_at IS NULL
        """;
    @Update("""
        UPDATE t_portal_access SET review_email=NULL, review_ticket_hash=NULL, review_proof_hash=NULL,
          review_state='INVALID',review_version=review_version+1
        WHERE access_id IN (SELECT access_id FROM t_portal_access WHERE review_state IN ('PENDING','APPROVED')
              AND review_until<=clock_timestamp() ORDER BY access_id LIMIT 100 FOR UPDATE SKIP LOCKED)
        """)
    int expire();

    @Select(COLUMNS+" AND p.application_id=#{id} FOR UPDATE")
    Case lock(Long id);

    @Select(COLUMNS+"""
         AND p.company_id=#{company} AND p.review_state='PENDING' AND p.review_until>clock_timestamp()
         AND p.review_owner=j.owner_assignment_id ORDER BY p.review_until
        """)
    List<Case> queue(Long company);

    @Select(COLUMNS+"""
         AND p.review_ticket_hash=#{ticket} AND p.review_owner=j.owner_assignment_id
         AND p.review_state='APPROVED' AND p.review_until>clock_timestamp() FOR UPDATE
        """)
    Case ticket(String ticket);

    @Update("""
        UPDATE t_portal_access SET review_state='PENDING', review_email=#{email}, review_actor=#{actor},
          review_owner=#{owner}, review_reviewer=NULL, review_version=review_version+1,
          review_ticket_hash=#{ticket},review_proof_hash=NULL,review_until=clock_timestamp()+interval '24 hours',
          review_history=review_history || jsonb_build_array(jsonb_build_object('actor',CAST(#{actor} AS bigint),
            'basis',CAST(#{basis} AS text),'action','START','at',clock_timestamp(),'contact',contact_version))
        WHERE access_id=#{id} AND lower(email)<>lower(#{email})
          AND (review_state IS NULL OR review_state NOT IN ('PENDING','APPROVED')
               OR review_until<=clock_timestamp() OR review_owner<>#{owner})
        """)
    int start(Long id,Long actor,Long owner,String email,String ticket,String basis);

    @Update("""
        UPDATE t_portal_access SET review_state=CASE WHEN #{approve} THEN 'APPROVED' ELSE 'REJECTED' END,
          review_reviewer=#{reviewer},review_version=review_version+1,
          review_email=CASE WHEN #{approve} THEN review_email END,
          review_ticket_hash=CASE WHEN #{approve} THEN review_ticket_hash END,
          review_history=review_history || jsonb_build_array(jsonb_build_object('actor',CAST(#{reviewer} AS bigint),
            'action',CASE WHEN #{approve} THEN 'APPROVE' ELSE 'REJECT' END,'at',clock_timestamp()))
        WHERE access_id=#{row.accessId} AND review_state='PENDING' AND review_actor<>#{reviewer}
          AND review_owner=#{row.owner} AND review_version=#{row.version} AND review_until>clock_timestamp()
        """)
    int decide(Case row,Long reviewer,boolean approve);

    @Update("""
        UPDATE t_portal_access SET review_proof_hash=#{proof},
          review_until=least(review_until,clock_timestamp()+interval '10 minutes')
        WHERE access_id=#{id} AND review_state='APPROVED' AND review_until>clock_timestamp()
        """)
    int challenge(Long id,String proof);

    @Update("""
        UPDATE t_portal_access SET pending_email=review_email,proof_hash=review_proof_hash,
          new_proof_hash=review_proof_hash,proof_until=review_until,review_state='COMPLETED',
          review_history=review_history || jsonb_build_array(jsonb_build_object('action','COMPLETE','at',clock_timestamp()))
        WHERE access_id=#{id} AND review_state='APPROVED' AND review_until>clock_timestamp()
        """)
    int prepare(Long id);

    @Select("SELECT * FROM t_portal_access WHERE access_id=#{id}")
    org.openats.modules.application.entity.PortalAccessEntity access(Long id);
}
