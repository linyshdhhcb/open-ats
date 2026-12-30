package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface BrandMapper {
    @Select("""
        <script>SELECT config_value FROM t_config WHERE lower(btrim(config_key))='careers_site'
        LIMIT 2 <if test="lock">FOR UPDATE</if></script>
        """)
    List<String> values(@Param("lock") boolean lock);

    @Select("SELECT min(company_id) FROM t_recruiting_company HAVING count(*)=1")
    Long soleCompany();

    @Insert("INSERT INTO t_config(config_key,config_name,config_value) VALUES ('careers_site','招聘官网品牌与内容',#{value})")
    int add(String value);

    @Update("UPDATE t_config SET config_value=#{value} WHERE lower(btrim(config_key))='careers_site'")
    int update(String value);

    @Select("""
        SELECT content_digest FROM t_recruiting_receipt
        WHERE company_id=#{company} AND actor_id=#{actor} AND command='BRAND_CONFIG' AND request_id=#{request}
        """)
    String receipt(long company, long actor, String request);

    @Insert("""
        INSERT INTO t_recruiting_receipt(company_id,actor_id,command,request_id,content_digest,assignment_id,version)
        VALUES (#{company},#{actor},'BRAND_CONFIG',#{request},#{digest},#{grant},1)
        """)
    void remember(long company, long actor, String request, String digest, long grant);
}
