package org.openats.modules.workbench.mapper;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReminderMapper {
    @Select("""
            SELECT d.company_id FROM t_work_deadline d JOIN t_stage_visit v USING(visit_id,company_id)
              WHERE d.paused_at IS NULL AND d.due_at <= #{now} AND v.exited_at IS NULL
            UNION
            SELECT company_id FROM t_retention_rule WHERE enabled
            UNION
            SELECT company_id FROM t_privacy_request
              WHERE status NOT IN ('DENIED','DONE') AND coalesce(recheck_at,due_at) <= #{now}
            UNION
            SELECT o.company_id FROM t_onboarding n JOIN t_offer o USING(offer_id)
              WHERE n.verified_at IS NULL AND n.planned_date < timezone('Asia/Shanghai',CAST(#{now} AS timestamptz))::date
            """)
    List<Long> dueCompanies(Instant now);

    @Select("SELECT DISTINCT employee_id FROM t_recruiting_assignment WHERE company_id=#{company} AND revoked_at IS NULL")
    List<Long> owners(Long company);
}
