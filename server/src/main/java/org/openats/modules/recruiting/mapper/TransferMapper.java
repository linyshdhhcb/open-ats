package org.openats.modules.recruiting.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import org.openats.modules.recruiting.vo.TransferVO;

@Mapper
public interface TransferMapper {
    String PROJECTION = """
        SELECT b.package_id::text,b.scope,b.recipient,b.valid_until,
               CASE WHEN b.status IN ('REQUESTED','READY','CLAIMED') AND
                    (b.valid_until<=clock_timestamp() OR b.position<>h.version) THEN 'REVOKED' ELSE b.status END AS status,
               b.delivered_at
        FROM t_transfer_batch b JOIN t_recovery_change h ON h.position=0 AND h.source=b.source
        WHERE b.direction='EXPORT' AND b.company_id=#{company} AND b.actor_id=#{actor}
        """;

    @Select(PROJECTION + " AND b.assignment_id=#{grant} ORDER BY b.created_at DESC LIMIT 50")
    List<TransferVO> list(long company,long actor,long grant);

    @Select(PROJECTION + " AND b.assignment_id=#{grant} AND b.request_id=#{request}")
    TransferVO previous(long company,long actor,long grant,String request);

    @Select("""
        SELECT openats_transfer_allowed()
        """)
    boolean canTransfer();

    @Insert("""
        INSERT INTO t_transfer_batch(package_id,direction,source,company_id,actor_id,assignment_id,recipient,
            scope,purpose,request_id,valid_until,position,status)
        SELECT gen_random_uuid(),'EXPORT',h.source,a.company_id,a.employee_id,a.assignment_id,#{recipient},
            'COMPANY_WITH_ORIGINALS','OFFLINE_RELOCATION',#{request},a.valid_until,h.version,'REQUESTED'
        FROM t_recruiting_assignment a CROSS JOIN t_recovery_change h
        WHERE h.position=0 AND a.company_id=#{company} AND a.assignment_id=#{grant} AND a.employee_id=#{actor}
          AND a.department_id IS NULL AND a.valid_until>clock_timestamp() AND a.revoked_at IS NULL
        ON CONFLICT DO NOTHING
        """)
    int request(long company,long actor,long grant,String recipient,String request);

    String READY = """
        WHERE b.company_id=#{company} AND b.assignment_id=#{grant} AND b.actor_id=#{actor} AND b.direction='EXPORT'
          AND b.package_id::text=#{id} AND b.status='READY' AND b.valid_until>clock_timestamp()
          AND (b.source,b.position)=(SELECT source,version FROM t_recovery_change WHERE position=0)
        """;
    @Select("SELECT digest FROM t_transfer_batch b "+READY)
    String ready(long company,long actor,long grant,String id);

    @Update("UPDATE t_transfer_batch b SET status='CLAIMED' "+READY
            + " AND b.digest=#{digest} AND b.recipient=#{recipient} AND openats_transfer_allowed()")
    int claim(long company,long actor,long grant,String id,String digest,String recipient);

    String CLAIMED = """
        WHERE b.company_id=#{company} AND b.assignment_id=#{grant} AND b.actor_id=#{actor} AND b.direction='EXPORT'
          AND b.package_id::text=#{id} AND b.status IN ('CLAIMED','DELIVERED') AND b.valid_until>clock_timestamp()
          AND (b.source,b.position)=(SELECT source,version FROM t_recovery_change WHERE position=0)
          AND openats_transfer_allowed()
        """;
    @Update("UPDATE t_transfer_batch b SET status='DELIVERED',delivered_at=coalesce(delivered_at,clock_timestamp()) "+CLAIMED
            + " AND b.digest=#{digest} AND b.recipient=#{recipient}")
    int deliver(long company,long actor,long grant,String id,String digest,String recipient);
}
