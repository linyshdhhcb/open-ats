package org.openats.modules.application.mapper;

import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.*;
import org.openats.modules.application.dto.FormDTO.*;

@Mapper
public interface FormMapper {
    record Row(long formRevisionId, String kind, String code, int revision, long version, String status,
               Long sourceRevisionId, String definition) {}
    record Prior(long formRevisionId, int revision, String digest, long assignmentId) {}

    String ROW = "SELECT form_revision_id,kind,code,revision,version,status,source_revision_id,definition::text FROM t_form_revision ";
    @Select(ROW + """
        WHERE company_id=#{companyId} AND kind=#{kind} AND code=#{code}
          AND (CAST(#{before} AS integer) IS NULL OR revision<#{before}) ORDER BY revision DESC LIMIT 20
        """)
    List<Row> history(History query);

    @Select(ROW + "WHERE company_id=#{company} AND form_revision_id=#{id}")
    Row find(Long company, Long id);

    @Select("<script>"+ROW+"""
        WHERE company_id=#{company} AND kind=#{kind} AND status!='DRAFT' AND form_revision_id IN
        <foreach collection="ids" item="id" separator="," open="(" close=")">#{id}</foreach>
        </script>""")
    List<Row> snapshots(Long company,String kind,Collection<Long> ids);

    @Select("""
        SELECT COALESCE(max(revision),0) FROM t_form_revision
        WHERE company_id=#{company} AND kind=#{kind} AND code=#{code}
        """)
    int latest(Long company,String kind,String code);

    @Select("""
        SELECT EXISTS (SELECT 1 FROM (
            SELECT jsonb_array_elements(definition->'fields') AS field FROM t_form_revision
            WHERE company_id=#{q.companyId} AND kind=#{q.kind} AND code=#{q.code}) prior
            JOIN (SELECT jsonb_array_elements(CAST(#{definition} AS jsonb)->'fields') AS field) current_form
              ON current_form.field->>'key'=prior.field->>'key'
            WHERE current_form.field->>'type'<>prior.field->>'type')
        """)
    boolean typeChanged(Save q,String definition);

    @Select("""
        SELECT form_revision_id,revision,save_digest AS digest,created_assignment_id AS assignment_id
        FROM t_form_revision WHERE company_id=#{companyId} AND created_by=#{actor} AND save_request=#{request}
        """)
    Prior saved(Long companyId,Long actor,String request);

    @Select("""
        SELECT form_revision_id,revision,publish_digest AS digest,published_assignment_id AS assignment_id
        FROM t_form_revision WHERE company_id=#{companyId} AND published_by=#{actor} AND publish_request=#{request}
        """)
    Prior published(Long companyId,Long actor,String request);

    @Select(value="""
        INSERT INTO t_form_revision(company_id,kind,code,revision,definition,source_revision_id,created_by,
            created_assignment_id,save_request,save_digest)
        VALUES(#{q.companyId},#{q.kind},#{q.code},#{q.expectedRevision}+1,CAST(#{definition} AS jsonb),
            #{q.sourceRevisionId},#{actor},#{grant},#{q.requestId},#{digest}) RETURNING form_revision_id
        """,affectData=true)
    @Options(flushCache=Options.FlushCachePolicy.TRUE,useCache=false)
    long save(Save q,Long actor,Long grant,String definition,String digest);

    @Update("""
        UPDATE t_form_revision SET status='RETIRED',version=version+1
        WHERE company_id=#{company} AND kind=#{kind} AND code=#{code} AND status='PUBLISHED'
        """)
    int retire(Long company,String kind,String code);

    @Update("""
        UPDATE t_form_revision SET status='PUBLISHED',version=version+1,published_by=#{actor},
            published_assignment_id=#{grant},published_at=statement_timestamp(),publish_request=#{q.requestId},
            publish_digest=#{digest} WHERE company_id=#{q.companyId} AND form_revision_id=#{q.formRevisionId}
            AND version=#{q.expectedVersion} AND status='DRAFT'
        """)
    int publish(Publish q,Long actor,Long grant,String digest);

    @Update("""
        UPDATE t_opening_publication SET form_revision_id=#{id}
        WHERE company_id=#{company} AND withdrawn_at IS NULL AND content->>'category'=#{code}
        """)
    int bindPublications(Long company,String code,Long id);
}
