package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface AccountMapper {
    record Account(Long id, String email) {}
    record Item(Long accessId, Long applicationId, String title, String stage, Long publicationId) {}

    @Delete("DELETE FROM t_portal_account WHERE verified_at IS NULL AND proof_until < now()-interval '1 day'")
    void clean();

    @Insert("""
        INSERT INTO t_portal_account(email,proof_hash,proof_until) VALUES(#{email},#{hash},now()+interval '10 minutes')
        ON CONFLICT(email) DO UPDATE SET proof_hash=excluded.proof_hash,proof_until=excluded.proof_until
        """)
    void challenge(String email,String hash);

    @Update("UPDATE t_portal_account SET proof_hash=NULL,proof_until=NULL WHERE email=#{email} AND proof_hash=#{hash}")
    void invalidate(String email, String hash);

    @Update("""
        UPDATE t_portal_account SET proof_hash=NULL,proof_until=NULL,verified_at=clock_timestamp(),
            personal_hash=#{personal},credential_version=credential_version+CASE WHEN #{enroll} THEN 1 ELSE 0 END,
            session_hash=#{session},session_until=clock_timestamp()+interval '30 minutes'
        WHERE email=#{email} AND proof_hash=#{hash} AND proof_until>clock_timestamp()
          AND ((personal_hash IS NULL AND #{enroll}) OR (personal_hash=#{personal} AND NOT #{enroll}))
        """)
    int verify(String email,String hash,String session,String personal,boolean enroll);

    @Select("""
        SELECT account_id AS id,email FROM t_portal_account
        WHERE session_hash=#{hash} AND session_until>clock_timestamp() FOR UPDATE
        """)
    Account current(String hash);

    @Update("UPDATE t_portal_account SET session_hash=NULL,session_until=NULL WHERE account_id=#{id}")
    void logout(Long id);

    @Select("""
        SELECT a.access_id,a.application_id,coalesce(p.content->>'title','应聘') title,
            CASE WHEN a.application_id IS NULL THEN '草稿' WHEN t.stage='ARRIVED' THEN '已到岗'
                 WHEN t.terminal_at IS NOT NULL THEN '已结束' ELSE '进行中' END stage, p.publication_id
        FROM t_portal_access a LEFT JOIN t_application t USING(company_id,application_id)
        LEFT JOIN t_portal_intake i ON i.access_id=a.access_id AND i.company_id=a.company_id
        LEFT JOIN t_opening_publication p ON p.publication_id=coalesce(a.publication_id,i.publication_id) AND p.company_id=a.company_id
        WHERE a.account_id=#{id} AND a.privacy_state='ACTIVE' AND (a.application_id IS NULL OR t.privacy_state='ACTIVE')
          AND (a.expires_at IS NULL OR a.expires_at>clock_timestamp())
        ORDER BY a.access_id DESC
        """)
    List<Item> items(Long id);

    @Update("UPDATE t_portal_access SET account_id=#{id} WHERE access_id=#{access} AND privacy_state='ACTIVE' AND account_id IS NULL AND lower(email)=#{email}")
    int bind(Long id,Long access,String email);

    @Update("""
        UPDATE t_portal_access SET session_hash=#{session},verified_at=clock_timestamp(),
          session_until=(SELECT session_until FROM t_portal_account WHERE account_id=#{id}),
          proof_hash=NULL,proof_until=NULL,pending_email=NULL,new_proof_hash=NULL
        WHERE account_id=#{id} AND access_id=#{access} AND privacy_state='ACTIVE' AND (expires_at IS NULL OR expires_at>clock_timestamp())
        """)
    int open(Long id,Long access,String session);

    @Update("UPDATE t_portal_access SET session_hash=NULL,session_until=NULL WHERE account_id=#{id}")
    void closeAll(Long id);
}
